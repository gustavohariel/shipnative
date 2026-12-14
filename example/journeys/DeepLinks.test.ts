import { expect, test } from "bun:test";
import { createBehaviorSession, fixture } from "./sdk";

test("links open a product or settings from anywhere, and anything else changes nothing", async () => {
  await using session = createBehaviorSession({ fixtures: [fixture("Inventory.stockCount2")] });
  await session.precondition("InventoryList");

  await session.do({
    action: "SelectProduct",
    payload: { id: "2" },
    expectation: ({ state }) => expect(state.productId).toBe("2"),
  });
  await session.do({
    action: "selectTab",
    payload: { tab: "settings" },
    expectation: ({ name }) => expect(name).toBe("Settings"),
  });

  // from another tab: back on inventory, with the product on top of the list
  await session.do({
    action: "openLink",
    payload: { url: "inventory://products/1" },
    expectation: ({ name, state }) => {
      expect(name).toBe("InventoryDetail");
      expect(state.productId).toBe("1");
    },
  });
  await session.do({
    action: "goBack",
    expectation: ({ name }) => expect(name).toBe("InventoryList"),
  });

  // with a modal open: the modal is dismissed
  await session.do({
    action: "AddProduct",
    expectation: ({ name }) => expect(name).toBe("NewProduct"),
  });
  await session.do({
    action: "openLink",
    payload: { url: "inventory://products/3" },
    expectation: ({ name, state }) => {
      expect(name).toBe("InventoryDetail");
      expect(state.productId).toBe("3");
    },
  });

  await session.do({
    action: "openLink",
    payload: { url: "inventory://settings" },
    expectation: ({ name }) => expect(name).toBe("Settings"),
  });

  // not a link the app knows
  await session.do({
    action: "openLink",
    payload: { url: "https://example.com/products/1" },
    expectation: ({ name }) => expect(name).toBe("Settings"),
  });

  // a product that does not exist leaves the user on the list
  await session.do({
    action: "openLink",
    payload: { url: "inventory://products/99" },
    expectation: ({ name }) => expect(name).toBe("InventoryList"),
  });
});

test("given the list failed to load, a product link loads it again and opens the product", async () => {
  await using session = createBehaviorSession({ fixtures: [fixture("Inventory.listFailsOnce")] });
  await session.precondition("InventoryList", ({ state }) => expect(state.status).toBe("failed"));

  await session.do({
    action: "openLink",
    payload: { url: "inventory://products/3" },
    expectation: ({ name, state }) => {
      expect(name).toBe("InventoryDetail");
      expect(state.productId).toBe("3");
    },
  });
});

test("a link opened while signed out is followed after sign in", async () => {
  await using session = createBehaviorSession({ fixtures: [fixture("SignIn.succeeds")] });
  await session.precondition("SignIn");

  await session.do({
    action: "openLink",
    payload: { url: "inventory://products/2" },
    expectation: ({ name }) => expect(name).toBe("SignIn"),
  });
  await session.do({
    action: "SetEmail",
    payload: { email: "ana@example.com" },
    expectation: ({ state }) => expect(state.email).toBe("ana@example.com"),
  });

  // the list is still loading when sign in completes; the product opens once it has loaded
  await session.do({
    action: "Submit",
    expectation: ({ name, state }) => {
      expect(name).toBe("InventoryDetail");
      expect(state.productId).toBe("2");
    },
  });
});
