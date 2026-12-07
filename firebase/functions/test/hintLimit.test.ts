import { signInAnonymously } from "firebase/auth";
import { afterEach, beforeEach, describe, expect, test } from "vitest";
import { adminFirestore, clearEmulators, failureOf, makePremium, newClient, TestClient } from "./support/emulators";

interface Created {
  gameId: string;
  joinCode: string;
}

const SCENARIO = { title: "Le manoir", durationMinutes: 45, intro: "" };

function mission(missionId: string, change: Record<string, unknown> = {}) {
  return {
    missionId,
    title: `Mission ${missionId}`,
    statement: "Trouvez le code du coffre.",
    type: "CODE",
    answers: ["0427"],
    trigger: { type: "ON_START" },
    isFinal: false,
    ...change,
  };
}

describe("the limit of hints", () => {
  let clients: TestClient[] = [];

  async function user() {
    const client = newClient();
    const { user: signedIn } = await signInAnonymously(client.auth);
    await client.call("ensureProfile");
    clients.push(client);
    return Object.assign(client, { uid: signedIn.uid });
  }

  function game(gameId: string) {
    return adminFirestore().collection("games").doc(gameId);
  }

  /** A scenario of [owner] with the mission "safe" and the prepared hints [hints], each maybe after "safe". */
  async function scenario(owner: TestClient, hints: Record<string, unknown>, hintLimit?: number | null) {
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, ...(hintLimit === undefined ? {} : { hintLimit }) });
    await owner.call("saveScenarioMission", { scenarioId: "manor", ...mission("safe") });
    await owner.call("saveScenarioMission", { scenarioId: "manor", ...mission("final", { trigger: { type: "AFTER_MISSION", missionId: "safe" }, isFinal: true }) });
    for (const [hintId, trigger] of Object.entries(hints)) {
      await owner.call("saveScenarioHint", { scenarioId: "manor", hintId, text: `Indice ${hintId}`, hasImage: false });
      await owner.call("saveScenarioHintSettings", { scenarioId: "manor", hintId, missionId: null, trigger });
    }
  }

  /** A game made from the scenario of [owner], with [hintLimit], joined by [player], started. */
  async function startedGame(owner: TestClient, player: TestClient, hintLimit: number | null): Promise<string> {
    const created = await owner.call<Created>("createGame", { title: "Le manoir", durationMinutes: 45, scenarioId: "manor", hintLimit });
    await player.call("joinGame", { code: created.joinCode });
    await owner.call("startGame", { gameId: created.gameId });
    return created.gameId;
  }

  beforeEach(async () => {
    await clearEmulators();
    clients = [];
  });

  afterEach(async () => {
    await Promise.all(clients.map((client) => client.close()));
  });

  test("a scenario keeps its limit when an app leaves it out and a game takes the one sent", async () => {
    // Given
    const owner = await user();
    // Several games at once: a premium game master
    await makePremium(owner.uid);

    // When
    await scenario(owner, {}, 3);
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, title: "Le grand manoir" });
    const invalid = await failureOf(owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, hintLimit: 21 }));
    const limited = await owner.call<Created>("createGame", { title: "Le manoir", durationMinutes: 45, hintLimit: 2 });
    const free = await owner.call<Created>("createGame", { title: "Le manoir", durationMinutes: 45 });
    const zero = await failureOf(owner.call("createGame", { title: "Le manoir", durationMinutes: 45, hintLimit: 0 }));

    // Then
    expect((await adminFirestore().collection("scenarios").doc("manor").get()).data()).toMatchObject({ title: "Le grand manoir", hintLimit: 3 });
    expect(invalid).toEqual({ code: "functions/invalid-argument", reason: "HINT_INVALID" });
    expect((await game(limited.gameId).get()).data()).toMatchObject({ hintLimit: 2, sentHintCount: 0 });
    expect((await game(free.gameId).get()).data()).toMatchObject({ hintLimit: null, sentHintCount: 0 });
    expect(zero).toEqual({ code: "functions/invalid-argument", reason: "HINT_INVALID" });
  });

  test("a game sends hints by hand or prepared up to its limit and a hint removed is given back", async () => {
    // Given
    const owner = await user();
    const player = await user();
    await scenario(owner, { carpet: null });
    const gameId = await startedGame(owner, player, 2);

    // When
    await owner.call("sendHint", { gameId, hintId: "first", text: "Regardez le tableau", hasImage: false });
    await owner.call("sendPreparedHint", { gameId, hintId: "carpet" });
    const third = await failureOf(owner.call("sendHint", { gameId, hintId: "third", text: "Encore", hasImage: false }));
    const image = await failureOf(owner.call("reserveHintImage", { gameId, hintId: "photo" }));
    const again = await owner.call<{ hintId: string }>("sendHint", { gameId, hintId: "first", text: "Regardez le tableau", hasImage: false });
    await owner.call("deleteHint", { gameId, hintId: "first" });
    await owner.call("deleteHint", { gameId, hintId: "first" });
    await owner.call("sendHint", { gameId, hintId: "third", text: "Encore", hasImage: false });

    // Then
    expect(third).toEqual({ code: "functions/failed-precondition", reason: "HINT_LIMIT_REACHED" });
    expect(image).toEqual({ code: "functions/failed-precondition", reason: "HINT_LIMIT_REACHED" });
    expect(again).toEqual({ hintId: "first" });
    expect((await game(gameId).get()).data()!.sentHintCount).toBe(2);
    const hints = (await game(gameId).collection("hints").get()).docs.map((document) => document.id).sort();
    expect(hints).toEqual(["carpet", "third"]);
  });

  test("the hints on their own count and stop at the limit", async () => {
    // Given
    const owner = await user();
    const player = await user();
    await scenario(owner, {
      clock: { type: "AFTER_MISSION", missionId: "safe" },
      door: { type: "AFTER_MISSION", missionId: "safe" },
    });
    const gameId = await startedGame(owner, player, 1);

    // When
    await player.call("submitAnswer", { gameId, missionId: "safe", answer: "0427" });

    // Then
    const data = (await game(gameId).get()).data()!;
    expect(data.sentHintCount).toBe(1);
    expect(data.hintTriggersPending).toBe(false);
    expect((await game(gameId).collection("hints").get()).size).toBe(1);
  });
});
