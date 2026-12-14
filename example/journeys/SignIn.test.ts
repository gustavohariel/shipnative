import { expect, test } from "bun:test";
import { type BehaviorSession, createBehaviorSession, fixture } from "./sdk";

async function signIn(session: BehaviorSession) {
  await session.do({
    action: "SetEmail",
    payload: { email: "ana@example.com" },
    expectation: ({ state }) => expect(state.email).toBe("ana@example.com"),
  });
  await session.do({
    action: "SetPassword",
    payload: { password: "hunter2" },
    expectation: ({ state }) => expect(state.passwordLength).toBe(7),
  });
}

test("signing in lands on the list, and the session lasts until sign out, across relaunches", async () => {
  await using session = createBehaviorSession({ fixtures: [fixture("SignIn.succeeds")] });
  await session.precondition("SignIn", ({ state }) => expect(state.status).toBe("editing"));
  await signIn(session);

  await session.do({
    action: "Submit",
    expectation: ({ name, state }) => {
      expect(name).toBe("InventoryList");
      expect(state.status).toBe("loaded");
    },
  });

  await session.relaunch();
  await session.precondition("InventoryList");

  await session.do({
    action: "selectTab",
    payload: { tab: "settings" },
    expectation: ({ name, state }) => {
      expect(name).toBe("Settings");
      expect(state.email).toBe("ana@example.com");
    },
  });
  await session.do({
    action: "SignOut",
    expectation: ({ name, state }) => {
      expect(name).toBe("SignIn");
      expect(state.email).toBe("");
    },
  });

  await session.relaunch();
  await session.precondition("SignIn");
});

test("given sign in fails, the user stays on SignIn and sees the failure", async () => {
  await using session = createBehaviorSession({ fixtures: [fixture("SignIn.fails")] });
  await session.precondition("SignIn");
  await signIn(session);

  await session.do({
    action: "Submit",
    expectation: ({ name, state }) => {
      expect(name).toBe("SignIn");
      expect(state.status).toBe("failed");
    },
  });
});
