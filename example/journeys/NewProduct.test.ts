import { expect, test } from "bun:test";
import { createBehaviorSession, fixture, type Node } from "./sdk";

const productNames = ({ state }: Node) => state.products.map((product: { name: string }) => product.name);

test("an added product shows in the list; dismissing creates nothing", async () => {
  await using session = createBehaviorSession({
    fixtures: [fixture("Inventory.stockCount2"), fixture("NewProduct.createSucceeds")],
  });
  await session.precondition("InventoryList", (node) => expect(productNames(node)).toHaveLength(3));

  await session.do({
    action: "AddProduct",
    expectation: ({ name, state }) => {
      expect(name).toBe("NewProduct");
      expect(state.status).toBe("editing");
    },
  });

  // Create is always listed; the ViewModel decides it does nothing without a name
  await session.do({
    action: "Create",
    expectation: ({ name, state }) => {
      expect(name).toBe("NewProduct");
      expect(state.status).toBe("editing");
    },
  });

  // the tabs are under the modal, so like a user the CLI cannot reach them
  await expect(session.do({ action: "selectTab", payload: { tab: "settings" } })).rejects.toThrow(
    'Unknown action "selectTab" on NewProduct',
  );

  await session.do({
    action: "dismiss",
    expectation: (node) => {
      expect(node.name).toBe("InventoryList");
      expect(productNames(node)).toHaveLength(3);
    },
  });

  await session.do({
    action: "AddProduct",
    expectation: ({ name }) => expect(name).toBe("NewProduct"),
  });
  await session.do({
    action: "SetName",
    payload: { name: "Chai syrup" },
    expectation: ({ state }) => expect(state.name).toBe("Chai syrup"),
  });
  await session.do({
    action: "Create",
    expectation: (node) => {
      expect(node.name).toBe("InventoryList");
      expect(productNames(node)).toContain("Chai syrup");
    },
  });
});

test("given create fails, the form stays open and shows the failure", async () => {
  await using session = createBehaviorSession({
    fixtures: [fixture("Inventory.stockCount2"), fixture("NewProduct.createFails")],
  });
  await session.precondition("InventoryList");

  await session.do({
    action: "AddProduct",
    expectation: ({ name }) => expect(name).toBe("NewProduct"),
  });
  await session.do({
    action: "SetName",
    payload: { name: "Chai syrup" },
    expectation: ({ state }) => expect(state.name).toBe("Chai syrup"),
  });
  await session.do({
    action: "Create",
    expectation: ({ name, state }) => {
      expect(name).toBe("NewProduct");
      expect(state.status).toBe("failed");
    },
  });
});
