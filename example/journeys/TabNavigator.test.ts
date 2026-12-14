import { expect, test } from "bun:test";
import { createBehaviorSession, fixture } from "./sdk";

test("each tab keeps its own stack, and a tab that does not exist is refused", async () => {
  await using session = createBehaviorSession({ fixtures: [fixture("Inventory.stockCount2")] });
  await session.precondition("InventoryList");

  await session.do({
    action: "SelectProduct",
    payload: { id: "2" },
    expectation: ({ name, state }) => {
      expect(name).toBe("InventoryDetail");
      expect(state.productId).toBe("2");
    },
  });

  await session.do({
    action: "selectTab",
    payload: { tab: "settings" },
    expectation: ({ name }) => expect(name).toBe("Settings"),
  });

  // the inventory tab comes back on the screen it was left on
  await session.do({
    action: "selectTab",
    payload: { tab: "inventory" },
    expectation: ({ name, state }) => {
      expect(name).toBe("InventoryDetail");
      expect(state.productId).toBe("2");
    },
  });

  await expect(session.do({ action: "selectTab", payload: { tab: "orders" } })).rejects.toThrow(
    'selectTab expects {"tab":"string"}, got {"tab":"orders"}',
  );
});
