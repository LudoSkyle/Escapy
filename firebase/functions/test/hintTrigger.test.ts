import { signInAnonymously } from "firebase/auth";
import { Timestamp } from "firebase-admin/firestore";
import { afterEach, beforeEach, describe, expect, test } from "vitest";
import { HintTrigger, hintVerdict, isTriggerDue, triggerWithout, validateHintTrigger } from "../src/game/hintTrigger";
import { adminFirestore, clearEmulators, failureOf, makePremium, newClient, TestClient } from "./support/emulators";

interface Created {
  gameId: string;
  joinCode: string;
}

const MINUTE = 60 * 1000;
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

describe("hint triggers", () => {
  describe("isTriggerDue", () => {
    const NOW = 1_000_000_000;
    const running = (endsInMinutes: number, addedMinutes = 0) => ({
      status: "RUNNING",
      durationMinutes: 45,
      addedMinutes,
      endsAt: Timestamp.fromMillis(NOW + endsInMinutes * MINUTE),
    });
    const afterPlay: HintTrigger = { type: "AFTER_PLAY", minutes: 10 };
    const beforeEnd: HintTrigger = { type: "BEFORE_END", minutes: 5 };

    test("counts the minutes of play from the time the game had and has left", () => {
      expect(isTriggerDue(afterPlay, running(36), [], NOW)).toBe(false);
      expect(isTriggerDue(afterPlay, running(35), [], NOW)).toBe(true);
    });

    test("leaves the minutes of play as they are when time is added and moves the end", () => {
      // 10 minutes added: 45 left out of 55 is 10 minutes played
      expect(isTriggerDue(afterPlay, running(45, 10), [], NOW)).toBe(true);
      expect(isTriggerDue(beforeEnd, running(5), [], NOW)).toBe(true);
      expect(isTriggerDue(beforeEnd, running(15, 10), [], NOW)).toBe(false);
    });

    test("freezes both triggers of time while paused", () => {
      const paused = { status: "PAUSED", durationMinutes: 45, addedMinutes: 0, remainingMs: 36 * MINUTE };
      expect(isTriggerDue(afterPlay, paused, [], NOW + 60 * MINUTE)).toBe(false);
      expect(isTriggerDue(beforeEnd, paused, [], NOW + 60 * MINUTE)).toBe(false);
    });

    test("follows the state of its mission", () => {
      const trigger: HintTrigger = { type: "AFTER_MISSION", missionId: "safe" };
      expect(isTriggerDue(trigger, running(30), [{ id: "safe", data: { state: "ACTIVE" } }], NOW)).toBe(false);
      expect(isTriggerDue(trigger, running(30), [{ id: "safe", data: { state: "SOLVED" } }], NOW)).toBe(true);
      expect(isTriggerDue(trigger, running(30), [], NOW)).toBe(false);
    });
  });

  describe("hintVerdict", () => {
    const NOW = 1_000_000_000;
    const game = { status: "RUNNING", durationMinutes: 45, addedMinutes: 0, endsAt: Timestamp.fromMillis(NOW + 30 * MINUTE) };
    const safe = (state: string) => [{ id: "safe", data: { state } }];
    const afterPlay = { type: "AFTER_PLAY", minutes: 10, unlessMissionId: "safe" };

    test("a hint whose condition is met never goes and one whose condition is not met goes on time", () => {
      expect(hintVerdict({ trigger: afterPlay }, game, safe("SOLVED"), NOW)).toBe("NEVER");
      expect(hintVerdict({ trigger: afterPlay }, game, safe("ACTIVE"), NOW)).toBe("SEND");
      expect(hintVerdict({ trigger: { ...afterPlay, minutes: 20 } }, game, safe("ACTIVE"), NOW)).toBe("WAIT");
      // The mission of the condition deleted in the game is never solved
      expect(hintVerdict({ trigger: afterPlay }, game, [], NOW)).toBe("SEND");
    });

    test("a hint cancelled or without trigger never goes and one after a mission deleted neither", () => {
      expect(hintVerdict({ trigger: afterPlay, triggerCancelled: true }, game, safe("ACTIVE"), NOW)).toBe("NEVER");
      expect(hintVerdict({ trigger: null }, game, [], NOW)).toBe("NEVER");
      expect(hintVerdict({ trigger: { type: "AFTER_MISSION", missionId: "safe" } }, game, [], NOW)).toBe("NEVER");
      expect(hintVerdict({ trigger: { type: "AFTER_MISSION", missionId: "safe" } }, game, safe("ACTIVE"), NOW)).toBe("WAIT");
    });
  });

  describe("triggerWithout", () => {
    test("a mission deleted takes the trigger that follows it and the condition on it", () => {
      expect(triggerWithout({ type: "AFTER_MISSION", missionId: "safe" }, "safe")).toBeNull();
      expect(triggerWithout({ type: "AFTER_MISSION", missionId: "door" }, "safe")).toEqual({ type: "AFTER_MISSION", missionId: "door" });
      expect(triggerWithout({ type: "BEFORE_END", minutes: 5, unlessMissionId: "safe" }, "safe")).toEqual({ type: "BEFORE_END", minutes: 5 });
      expect(triggerWithout({ type: "BEFORE_END", minutes: 5, unlessMissionId: "door" }, "safe")).toEqual({
        type: "BEFORE_END",
        minutes: 5,
        unlessMissionId: "door",
      });
    });
  });

  describe("validateHintTrigger", () => {
    test("keeps a trigger in range or none and refuses the others", () => {
      expect(validateHintTrigger(null, [])).toBeNull();
      expect(validateHintTrigger({ type: "AFTER_PLAY", minutes: 10, extra: 1 }, [])).toEqual({ type: "AFTER_PLAY", minutes: 10 });
      expect(validateHintTrigger({ type: "AFTER_MISSION", missionId: "safe" }, ["safe"])).toEqual({ type: "AFTER_MISSION", missionId: "safe" });
      expect(validateHintTrigger({ type: "AFTER_PLAY", minutes: 10, unlessMissionId: "safe" }, ["safe"])).toEqual({
        type: "AFTER_PLAY",
        minutes: 10,
        unlessMissionId: "safe",
      });
      expect(validateHintTrigger({ type: "BEFORE_END", minutes: 5, unlessMissionId: null, missionId: null }, [])).toEqual({ type: "BEFORE_END", minutes: 5 });
      for (const raw of [
        { type: "BEFORE_END", minutes: 0 },
        { type: "BEFORE_END", minutes: 181 },
        { type: "AFTER_PLAY", minutes: 2.5 },
        { type: "AFTER_MISSION", missionId: "other" },
        { type: "AFTER_PLAY", minutes: 10, unlessMissionId: "other" },
        { type: "LATER" },
        "AFTER_PLAY",
      ]) {
        expect(() => validateHintTrigger(raw, ["safe"])).toThrow();
      }
    });
  });

  describe("in games", () => {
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

    async function sentHintIds(gameId: string): Promise<string[]> {
      return (await game(gameId).collection("hints").get()).docs.map((document) => document.id).sort();
    }

    /** Sets the time a running game has left, as if it had run until now. */
    async function endsIn(gameId: string, minutes: number) {
      await game(gameId).update({ endsAt: Timestamp.fromMillis(Date.now() + minutes * MINUTE) });
    }

    /**
     * A scenario of [owner] with the missions "safe" and "final" (final, after "safe"), and a hint for
     * each trigger: [triggers] by hint id.
     */
    async function scenario(owner: TestClient, triggers: Record<string, unknown>) {
      await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO });
      await owner.call("saveScenarioMission", { scenarioId: "manor", ...mission("safe") });
      await owner.call("saveScenarioMission", {
        scenarioId: "manor",
        ...mission("final", { trigger: { type: "AFTER_MISSION", missionId: "safe" }, answers: ["9999"], isFinal: true }),
      });
      for (const [hintId, trigger] of Object.entries(triggers)) {
        await owner.call("saveScenarioHint", { scenarioId: "manor", hintId, text: `Indice ${hintId}`, hasImage: false });
        await owner.call("saveScenarioHintSettings", { scenarioId: "manor", hintId, trigger });
      }
    }

    /** A game made from the scenario of [owner], joined by [player], started. */
    async function startedGame(owner: TestClient, player: TestClient): Promise<string> {
      const created = await owner.call<Created>("createGame", { title: "Le manoir", durationMinutes: 45, scenarioId: "manor" });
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

    test("a scenario sets the trigger of a hint, which its game copies, and a mission deleted takes the trigger that follows it", async () => {
      // Given
      const owner = await user();
      // Several games at once: a premium game master
      await makePremium(owner.uid);
      const other = await user();
      await scenario(owner, { carpet: { type: "AFTER_PLAY", minutes: 10 }, clock: { type: "AFTER_MISSION", missionId: "safe" } });

      // When
      const unknownHint = await failureOf(owner.call("saveScenarioHintSettings", { scenarioId: "manor", hintId: "none", trigger: null }));
      const unknownMission = await failureOf(
        owner.call("saveScenarioHintSettings", { scenarioId: "manor", hintId: "carpet", trigger: { type: "AFTER_MISSION", missionId: "none" } }),
      );
      const byOther = await failureOf(other.call("saveScenarioHintSettings", { scenarioId: "manor", hintId: "carpet", trigger: null }));
      const created = await owner.call<Created>("createGame", { title: "Le manoir", durationMinutes: 45, scenarioId: "manor" });
      await owner.call("deleteScenarioMission", { scenarioId: "manor", missionId: "safe" });
      const plain = await owner.call<Created>("createGame", { title: "Sans scénario", durationMinutes: 45 });

      // Then
      expect(unknownHint).toEqual({ code: "functions/not-found", reason: "HINT_NOT_FOUND" });
      expect(unknownMission).toEqual({ code: "functions/invalid-argument", reason: "HINT_INVALID" });
      expect(byOther).toEqual({ code: "functions/not-found", reason: "SCENARIO_NOT_FOUND" });
      const prepared = await game(created.gameId).collection("preparedHints").orderBy("createdAt").get();
      expect(prepared.docs.map((document) => document.data().trigger)).toEqual([
        { type: "AFTER_PLAY", minutes: 10 },
        { type: "AFTER_MISSION", missionId: "safe" },
      ]);
      expect((await game(created.gameId).get()).data()!.hintTriggersPending).toBe(true);
      expect((await game(plain.gameId).get()).data()!.hintTriggersPending).toBeUndefined();
      const hints = (await adminFirestore().collection("scenarios").doc("manor").get()).data()!.hints;
      expect(hints).toEqual([
        { id: "carpet", text: "Indice carpet", hasImage: false, missionId: null, trigger: { type: "AFTER_PLAY", minutes: 10 } },
        { id: "clock", text: "Indice clock", hasImage: false, missionId: null, trigger: null },
      ]);
    });

    test("a hint helps with a mission of the scenario, which its game copies, until the mission is deleted", async () => {
      // Given
      const owner = await user();
      await scenario(owner, { carpet: null, clock: null });
      await owner.call("saveScenarioHintSettings", { scenarioId: "manor", hintId: "carpet", missionId: "safe", trigger: null });
      await owner.call("saveScenarioHintSettings", { scenarioId: "manor", hintId: "clock", missionId: "final", trigger: { type: "BEFORE_END", minutes: 5 } });

      // When
      const unknown = await failureOf(
        owner.call("saveScenarioHintSettings", { scenarioId: "manor", hintId: "carpet", missionId: "none", trigger: null }),
      );
      const created = await owner.call<Created>("createGame", { title: "Le manoir", durationMinutes: 45, scenarioId: "manor" });
      await owner.call("deleteScenarioMission", { scenarioId: "manor", missionId: "safe" });

      // Then
      expect(unknown).toEqual({ code: "functions/invalid-argument", reason: "HINT_INVALID" });
      const prepared = await game(created.gameId).collection("preparedHints").orderBy("createdAt").get();
      expect(prepared.docs.map((document) => document.data().missionId)).toEqual(["safe", "final"]);
      const hints = (await adminFirestore().collection("scenarios").doc("manor").get()).data()!.hints;
      expect(hints.map((hint: { missionId: unknown }) => hint.missionId)).toEqual([null, "final"]);
    });

    test("a mission solved sends the hint it triggers once, and the victory sends none", async () => {
      // Given
      const owner = await user();
      const player = await user();
      await scenario(owner, {
        clock: { type: "AFTER_MISSION", missionId: "safe" },
        late: { type: "AFTER_MISSION", missionId: "final" },
      });
      const gameId = await startedGame(owner, player);

      // When
      await player.call("submitAnswer", { gameId, missionId: "safe", answer: "0427" });
      const afterSafe = await sentHintIds(gameId);
      await player.call("submitAnswer", { gameId, missionId: "safe", answer: "0427" });
      await player.call("submitAnswer", { gameId, missionId: "final", answer: "9999" });

      // Then
      expect(afterSafe).toEqual(["clock"]);
      expect(await sentHintIds(gameId)).toEqual(["clock"]);
      const data = (await game(gameId).get()).data()!;
      expect(data.status).toBe("FINISHED");
      expect(data.hintCount).toBe(1);
      expect((await game(gameId).collection("hints").doc("clock").get()).data()).toMatchObject({ type: "TEXT", text: "Indice clock", imagePath: null });
    });

    test("a mission validated in a pause sends its hint, and a hint sent by hand goes no more", async () => {
      // Given
      const owner = await user();
      const player = await user();
      await scenario(owner, {
        clock: { type: "AFTER_MISSION", missionId: "safe" },
        carpet: { type: "AFTER_MISSION", missionId: "safe" },
      });
      const gameId = await startedGame(owner, player);
      await owner.call("sendPreparedHint", { gameId, hintId: "carpet" });
      await owner.call("pauseGame", { gameId });

      // When
      await owner.call("validateMission", { gameId, missionId: "safe" });

      // Then
      expect(await sentHintIds(gameId)).toEqual(["carpet", "clock"]);
      const data = (await game(gameId).get()).data()!;
      expect(data.hintCount).toBe(2);
      // Neither hint may go any more: the planned function leaves the game
      expect(data.hintTriggersPending).toBe(false);
    });

    test("a trigger of time sends its hint once come by the server's clock, once, for the game master only", async () => {
      // Given
      const owner = await user();
      const player = await user();
      await scenario(owner, { carpet: { type: "AFTER_PLAY", minutes: 10 }, clock: { type: "BEFORE_END", minutes: 5 } });
      const gameId = await startedGame(owner, player);
      await endsIn(gameId, 36);

      // When
      const early = await owner.call<{ sentHintIds: string[] }>("sendDueHints", { gameId });
      const byPlayer = await failureOf(player.call("sendDueHints", { gameId }));
      await endsIn(gameId, 34);
      const [first, second] = await Promise.all([
        owner.call<{ sentHintIds: string[] }>("sendDueHints", { gameId }),
        owner.call<{ sentHintIds: string[] }>("sendDueHints", { gameId }),
      ]);
      const pendingAfterFirst = (await game(gameId).get()).data()!.hintTriggersPending;
      await endsIn(gameId, 4);
      const last = await owner.call<{ sentHintIds: string[] }>("sendDueHints", { gameId });

      // Then
      expect(early.sentHintIds).toEqual([]);
      expect(byPlayer).toEqual({ code: "functions/permission-denied", reason: "NOT_GAME_MASTER" });
      expect([...first.sentHintIds, ...second.sentHintIds]).toEqual(["carpet"]);
      expect(pendingAfterFirst).toBe(true);
      expect(last.sentHintIds).toEqual(["clock"]);
      const data = (await game(gameId).get()).data()!;
      expect(data.hintCount).toBe(2);
      expect(data.hintTriggersPending).toBe(false);
    });

    test("a hint whose image is missing is left out and the others go", async () => {
      // Given
      const owner = await user();
      const player = await user();
      await scenario(owner, {
        photo: { type: "AFTER_MISSION", missionId: "safe" },
        clock: { type: "AFTER_MISSION", missionId: "safe" },
      });
      const gameId = await startedGame(owner, player);
      // As if the copy of its image had failed
      await game(gameId).collection("preparedHints").doc("photo").update({ hasImage: true });

      // When
      await player.call("submitAnswer", { gameId, missionId: "safe", answer: "0427" });

      // Then
      expect(await sentHintIds(gameId)).toEqual(["clock"]);
      const data = (await game(gameId).get()).data()!;
      expect(data.hintCount).toBe(1);
      expect(data.hintTriggersPending).toBe(false);
    });

    test("a mission deleted in the game and a game full of hints leave nothing to wait for", async () => {
      // Given
      const owner = await user();
      const player = await user();
      await scenario(owner, { late: { type: "AFTER_MISSION", missionId: "final" }, carpet: { type: "AFTER_PLAY", minutes: 10 } });
      const gameId = await startedGame(owner, player);
      await owner.call("deleteMission", { gameId, missionId: "final" });
      await game(gameId).update({ hintCount: 100 });
      await endsIn(gameId, 30);

      // When
      const sent = await owner.call<{ sentHintIds: string[] }>("sendDueHints", { gameId });

      // Then
      expect(sent.sentHintIds).toEqual([]);
      expect(await sentHintIds(gameId)).toEqual([]);
      expect((await game(gameId).get()).data()!.hintTriggersPending).toBe(false);
    });

    test("a hint held back by a mission solved never goes and a condition deleted with its mission leaves the trigger", async () => {
      // Given
      const owner = await user();
      const player = await user();
      await scenario(owner, {
        carpet: { type: "AFTER_PLAY", minutes: 10, unlessMissionId: "safe" },
        clock: { type: "AFTER_PLAY", minutes: 10, unlessMissionId: "final" },
      });
      const gameId = await startedGame(owner, player);
      const prepared = await game(gameId).collection("preparedHints").doc("carpet").get();

      // When
      await player.call("submitAnswer", { gameId, missionId: "safe", answer: "0427" });
      await endsIn(gameId, 30);
      const sent = await owner.call<{ sentHintIds: string[] }>("sendDueHints", { gameId });
      await owner.call("deleteScenarioMission", { scenarioId: "manor", missionId: "final" });

      // Then
      expect(prepared.data()!.trigger).toEqual({ type: "AFTER_PLAY", minutes: 10, unlessMissionId: "safe" });
      expect(sent.sentHintIds).toEqual(["clock"]);
      expect((await game(gameId).get()).data()!.hintTriggersPending).toBe(false);
      const hints = (await adminFirestore().collection("scenarios").doc("manor").get()).data()!.hints;
      expect(hints.map((hint: { trigger: unknown }) => hint.trigger)).toEqual([
        { type: "AFTER_PLAY", minutes: 10, unlessMissionId: "safe" },
        { type: "AFTER_PLAY", minutes: 10 },
      ]);
    });

    test("the game master cancels the sending on its own of a hint which then goes by hand only", async () => {
      // Given
      const owner = await user();
      const player = await user();
      await scenario(owner, { clock: { type: "BEFORE_END", minutes: 5 }, door: { type: "AFTER_MISSION", missionId: "safe" } });
      const gameId = await startedGame(owner, player);

      // When
      const byPlayer = await failureOf(player.call("cancelHintTrigger", { gameId, hintId: "clock" }));
      const unknown = await failureOf(owner.call("cancelHintTrigger", { gameId, hintId: "none" }));
      await owner.call("cancelHintTrigger", { gameId, hintId: "clock" });
      await owner.call("cancelHintTrigger", { gameId, hintId: "clock" });
      await owner.call("cancelHintTrigger", { gameId, hintId: "door" });
      await player.call("submitAnswer", { gameId, missionId: "safe", answer: "0427" });
      await endsIn(gameId, 4);
      const sent = await owner.call<{ sentHintIds: string[] }>("sendDueHints", { gameId });
      const pending = (await game(gameId).get()).data()!.hintTriggersPending;
      await owner.call("sendPreparedHint", { gameId, hintId: "door" });

      // Then
      expect(byPlayer).toEqual({ code: "functions/permission-denied", reason: "NOT_GAME_MASTER" });
      expect(unknown).toEqual({ code: "functions/not-found", reason: "HINT_NOT_FOUND" });
      expect(sent.sentHintIds).toEqual([]);
      expect(pending).toBe(false);
      expect(await sentHintIds(gameId)).toEqual(["door"]);
      const clock = (await game(gameId).collection("preparedHints").doc("clock").get()).data()!;
      expect(clock).toMatchObject({ trigger: { type: "BEFORE_END", minutes: 5 }, triggerCancelled: true, sentAt: null });
    });

    test("a hint whose minutes before the end are more than the game has goes at the start", async () => {
      // Given
      const owner = await user();
      const player = await user();
      await scenario(owner, { clock: { type: "BEFORE_END", minutes: 60 } });

      // When
      const gameId = await startedGame(owner, player);

      // Then
      expect(await sentHintIds(gameId)).toEqual(["clock"]);
    });

    test("a game whose time is up is finished and sends nothing", async () => {
      // Given
      const owner = await user();
      const player = await user();
      await scenario(owner, { clock: { type: "BEFORE_END", minutes: 5 } });
      const gameId = await startedGame(owner, player);
      await endsIn(gameId, -1);

      // When
      const sent = await owner.call<{ sentHintIds: string[] }>("sendDueHints", { gameId });

      // Then
      expect(sent.sentHintIds).toEqual([]);
      expect(await sentHintIds(gameId)).toEqual([]);
      expect((await game(gameId).get()).data()).toMatchObject({ status: "FINISHED", result: "TIME_UP" });
    });

    test("the planned function sends the hints come in the running games and leaves the paused ones", async () => {
      // Given
      const owner = await user();
      // Several games at once: a premium game master
      await makePremium(owner.uid);
      // A player plays one game at a time
      const player = await user();
      const otherPlayer = await user();
      await scenario(owner, { carpet: { type: "AFTER_PLAY", minutes: 10 } });
      const running = await startedGame(owner, player);
      const paused = await startedGame(owner, otherPlayer);
      await endsIn(running, 30);
      await endsIn(paused, 30);
      await owner.call("pauseGame", { gameId: paused });
      const { gamesWithPendingTriggers, sendDueHints } = await import("../src/game/hintTrigger");

      // When
      const games = await gamesWithPendingTriggers(200);
      for (const found of games) await sendDueHints(found);

      // Then
      expect(games.map((found) => found.id)).toEqual([running]);
      expect(await sentHintIds(running)).toEqual(["carpet"]);
      expect(await sentHintIds(paused)).toEqual([]);
      expect(await gamesWithPendingTriggers(200)).toEqual([]);
    });
  });
});
