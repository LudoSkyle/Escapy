import { signInAnonymously } from "firebase/auth";
import { afterEach, beforeEach, describe, expect, test } from "vitest";
import { ACCOUNT_ACTIONS, GAME_ACTIONS, SCENARIO_ACTIONS } from "../src/themes";
import { clearEmulators, failureOf, newClient, TestClient } from "./support/emulators";

describe("the callables by theme", () => {
  let client: TestClient;

  beforeEach(async () => {
    await clearEmulators();
    client = newClient();
    await signInAnonymously(client.auth);
  });

  afterEach(async () => {
    await client.close();
  });

  test("an action runs through the callable of its theme, with its data", async () => {
    // When
    const time = await client.callRaw<{ nowMs: number }>("game", { action: "getServerTime" });
    const profile = await client.callRaw<{ username: string }>("account", { action: "ensureProfile", data: {} });

    // Then
    expect(Math.abs(time.nowMs - Date.now())).toBeLessThan(60_000);
    expect(profile.username).toMatch(/^Player_/);
  });

  test("an unknown action, one of another theme or a call without action is refused", async () => {
    // When
    const unknown = await failureOf(client.callRaw("game", { action: "openTheDoor" }));
    const otherTheme = await failureOf(client.callRaw("scenario", { action: "startGame", data: { gameId: "game" } }));
    const inherited = await failureOf(client.callRaw("account", { action: "toString" }));
    const missing = await failureOf(client.callRaw("account", { data: {} }));

    // Then
    for (const refused of [unknown, otherTheme, inherited, missing]) {
      expect(refused).toEqual({ code: "functions/invalid-argument", reason: "INVALID_REQUEST" });
    }
  });

  test("each action belongs to one theme only", () => {
    // Given
    const names = [ACCOUNT_ACTIONS, GAME_ACTIONS, SCENARIO_ACTIONS].flatMap((actions) => Object.keys(actions));

    // Then
    expect(new Set(names).size).toBe(names.length);
    expect(names.length).toBe(37);
  });
});
