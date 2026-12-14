import { expect, test } from "bun:test";
import { createBehaviorSession, fixture, type Node } from "./sdk";

const productIds = ({ state }: Node) => state.products.map((product: { id: string }) => product.id);

test("given the list fails to load, Reload recovers", async () => {
  await using session = createBehaviorSession({
    fixtures: [fixture("Inventory.listFailsOnce")],
  });

  await session.precondition("InventoryList", ({ state }) => expect(state.status).toBe("failed"));

  await session.do({
    action: "Reload",
    expectation: (node) => {
      expect(node.state.status).toBe("loaded");
      expect(productIds(node)).toEqual(["2", "1", "3"]);
    },
  });
});

test("the sort order survives a relaunch", async () => {
  await using session = createBehaviorSession({
    fixtures: [fixture("Inventory.stockCount2"), fixture("Inventory.sortedByStock")],
  });

  // the stored sort applies from the first load
  await session.precondition("InventoryList", (node) => {
    expect(node.state.sort).toBe("stock");
    expect(productIds(node)).toEqual(["1", "3", "2"]);
  });

  await session.do({
    action: "ToggleSort",
    expectation: (node) => {
      expect(node.state.sort).toBe("name");
      expect(productIds(node)).toEqual(["2", "1", "3"]);
    },
  });

  await session.relaunch();
  await session.precondition("InventoryList", (node) => {
    expect(node.state.sort).toBe("name");
    expect(productIds(node)).toEqual(["2", "1", "3"]);
  });
});
