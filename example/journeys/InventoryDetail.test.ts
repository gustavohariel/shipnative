import { expect, test } from "bun:test";
import { type BehaviorSession, createBehaviorSession, fixture } from "./sdk";

// Every journey starts on the list and opens one product.
async function openInventoryDetail(session: BehaviorSession, id = "1") {
  // wait until the focused node is "InventoryList" before doing anything
  await session.precondition("InventoryList");

  // run an action, then poll the focused node until the expectation passes
  await session.do({
    action: "SelectProduct",
    payload: { id },
    expectation: ({ name, state }) => {
      expect(name).toBe("InventoryDetail"); // we navigated...
      expect(state.productId).toBe(id); // ...to the right product
    },
  });
}

test("given save succeeds, the user can adjust the quantity and save it", async () => {
  // boots a headless core with canned responses; closes it when the test ends
  await using session = createBehaviorSession({
    fixtures: [fixture("Inventory.stockCount2")],
  });
  await openInventoryDetail(session);

  // decrement down to zero
  await session.do({
    action: "Decrement",
    expectation: ({ state }) => expect(state.stockCount).toBe(1),
  });
  await session.do({
    action: "Decrement",
    expectation: ({ state }) => expect(state.stockCount).toBe(0),
  });

  // Decrement is always listed; the ViewModel decides it does nothing at zero
  await session.do({
    action: "Decrement",
    expectation: ({ state }) => expect(state.stockCount).toBe(0),
  });

  // actions with an input take a JSON payload
  await session.do({
    action: "SetQuantity",
    payload: { quantity: 40 },
    expectation: ({ state }) => expect(state.stockCount).toBe(40),
  });

  await session.do({
    action: "Save",
    expectation: ({ state }) => expect(state.isSaved).toBe(true),
  });
});

test("given save fails, the quantity stays unsaved", async () => {
  await using session = createBehaviorSession({
    fixtures: [fixture("Inventory.saveFails")],
  });
  await openInventoryDetail(session);

  await session.do({
    action: "Save",
    expectation: ({ state }) => {
      expect(state.saveFailed).toBe(true);
      expect(state.isSaved).toBe(false);
    },
  });
});

test("goBack returns to the list, where the detail's actions are refused", async () => {
  await using session = createBehaviorSession({
    fixtures: [fixture("Inventory.stockCount2")],
  });
  await openInventoryDetail(session);

  await session.do({
    action: "goBack",
    expectation: ({ name }) => expect(name).toBe("InventoryList"),
  });

  // the list is the root, so goBack does nothing there
  await session.do({
    action: "goBack",
    expectation: ({ name }) => expect(name).toBe("InventoryList"),
  });

  // like a user, the CLI can only act on what is on screen; the refusal lists what is
  await expect(session.do({ action: "Increment" })).rejects.toThrow(
    'Unknown action "Increment" on InventoryList. Available: Reload, SelectProduct {id}, ToggleSort, AddProduct, goBack',
  );
});

test("after a save, the list shows the saved count", async () => {
  await using session = createBehaviorSession({
    fixtures: [fixture("Inventory.stockCount2"), fixture("Inventory.reloadAfterSave")],
  });
  await openInventoryDetail(session);

  await session.do({
    action: "SetQuantity",
    payload: { quantity: 40 },
    expectation: ({ state }) => expect(state.stockCount).toBe(40),
  });
  await session.do({
    action: "Save",
    expectation: ({ state }) => expect(state.isSaved).toBe(true),
  });

  await session.do({
    action: "goBack",
    expectation: ({ name, state }) => {
      expect(name).toBe("InventoryList");
      expect(state.products.find((product: { id: string }) => product.id === "1").stockCount).toBe(40);
    },
  });
});
