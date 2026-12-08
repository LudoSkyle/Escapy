import { signInAnonymously } from "firebase/auth";
import { Timestamp } from "firebase-admin/firestore";
import { afterEach, beforeEach, describe, expect, test } from "vitest";
import { ANSWERS_PER_MINUTE, isCorrectAnswer, keywordFound, MISSIONS_PER_GAME_LIMIT, normalizeText, validateMission } from "../src/game/mission";
import { answersInLastMinute, countedAnswer } from "../src/game/missionData";
import { adminFirestore, clearEmulators, failureOf, newClient, TestClient } from "./support/emulators";

interface Created {
  gameId: string;
  joinCode: string;
}

const NEW_GAME = { title: "Le manoir", durationMinutes: 60 };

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

describe("missions", () => {
  let clients: TestClient[] = [];

  async function user() {
    const client = newClient();
    const { user: signedIn } = await signInAnonymously(client.auth);
    await client.call("ensureProfile");
    clients.push(client);
    return Object.assign(client, { uid: signedIn.uid });
  }

  /** A game with one player, waiting: its game master writes missions before starting it. */
  async function waitingGame() {
    const master = await user();
    const player = await user();
    const created = await master.call<Created>("createGame", NEW_GAME);
    await player.call("joinGame", { code: created.joinCode });
    const save = (missionId: string, change: Record<string, unknown> = {}) =>
      master.call("saveMission", { gameId: created.gameId, ...mission(missionId, change) });
    return { master, player, gameId: created.gameId, save };
  }

  function game(gameId: string) {
    return adminFirestore().collection("games").doc(gameId);
  }

  async function masterMission(gameId: string, missionId: string) {
    return (await game(gameId).collection("masterMissions").doc(missionId).get()).data();
  }

  async function visibleMission(gameId: string, missionId: string) {
    return (await game(gameId).collection("missions").doc(missionId).get()).data();
  }

  /** The journal of a game, in its order, without the server times. */
  async function journal(gameId: string) {
    const snapshot = await game(gameId).collection("events").orderBy("at").get();
    return snapshot.docs.map((document) => {
      const { at, ...entry } = document.data();
      expect(at).toBeInstanceOf(Timestamp);
      return entry;
    });
  }

  /** A message of the chat, written as the rules let a member write it: the trigger runs after it. */
  async function say(gameId: string, author: { uid: string }, text: string) {
    const profile = (await adminFirestore().collection("users").doc(author.uid).get()).data()!;
    await game(gameId).collection("messages").add({
      authorId: author.uid,
      author: { username: profile.username, avatarId: profile.avatarId },
      text,
      sentAt: Timestamp.now(),
    });
  }

  /** Waits for what a trigger writes, a little after the write that runs it. */
  async function eventually<T>(read: () => Promise<T>, done: (value: T) => boolean): Promise<T> {
    const deadline = Date.now() + 10_000;
    for (;;) {
      const value = await read();
      if (done(value) || Date.now() > deadline) return value;
      await new Promise((resolve) => setTimeout(resolve, 200));
    }
  }

  async function usernameOf(uid: string) {
    return (await adminFirestore().collection("users").doc(uid).get()).data()!.username as string;
  }

  beforeEach(async () => {
    await clearEmulators();
    clients = [];
  });

  afterEach(async () => {
    await Promise.all(clients.map((client) => client.close()));
  });

  describe("saveMission", () => {
    test("writes a locked mission the players do not see, and creates nothing twice when sent again", async () => {
      // Given
      const { gameId, save } = await waitingGame();

      // When
      await save("safe");
      await save("safe", { title: "Le coffre" });

      // Then
      const stored = await masterMission(gameId, "safe");
      expect(stored).toMatchObject({ title: "Le coffre", type: "CODE", answers: ["0427"], codeLength: 4, state: "LOCKED" });
      expect(await visibleMission(gameId, "safe")).toBeUndefined();
      expect((await game(gameId).collection("masterMissions").get()).size).toBe(1);
    });

    test("refuses a player, a mission out of bounds, and one mission too many", async () => {
      // Given
      const { player, gameId, save } = await waitingGame();
      const batch = adminFirestore().batch();
      for (let index = 0; index < MISSIONS_PER_GAME_LIMIT; index++) {
        batch.set(game(gameId).collection("masterMissions").doc(`m${index}`), {
          ...mission(`m${index}`),
          state: "LOCKED",
          createdAt: Timestamp.now(),
        });
      }

      // When
      const byPlayer = await failureOf(player.call("saveMission", { gameId, ...mission("safe") }));
      const tooShort = await failureOf(save("safe", { answers: ["12"] }));
      await batch.commit();
      const tooMany = await failureOf(save("one-more"));

      // Then
      expect(byPlayer).toEqual({ code: "functions/permission-denied", reason: "NOT_GAME_MASTER" });
      expect(tooShort).toEqual({ code: "functions/invalid-argument", reason: "MISSION_INVALID" });
      expect(tooMany).toEqual({ code: "functions/resource-exhausted", reason: "TOO_MANY_MISSIONS" });
    });

    test("while the game runs, a mission due already goes on at once, and a change shows to the players", async () => {
      // Given
      const { master, gameId, save } = await waitingGame();
      await save("first");
      await master.call("startGame", { gameId });

      // When
      await save("improvised", { type: "TEXT", answers: ["Lumière"] });
      await save("first", { title: "Le coffre fort", answers: ["9999"] });

      // Then
      expect((await visibleMission(gameId, "improvised"))?.state).toBe("ACTIVE");
      expect((await visibleMission(gameId, "first"))?.title).toBe("Le coffre fort");
      expect((await masterMission(gameId, "first"))?.answers).toEqual(["9999"]);
    });
  });

  describe("startGame and the missions the players see", () => {
    test("the missions of the start unlock, with the words of the mission and never its answers", async () => {
      // Given
      const { master, gameId, save } = await waitingGame();
      await save("safe");
      await save("hidden", { trigger: { type: "MANUAL" } });

      // When
      await master.call("startGame", { gameId });

      // Then
      const visible = await visibleMission(gameId, "safe");
      expect(Object.keys(visible!).sort()).toEqual(
        [
          "closedAt", "closedPlayedMs", "codeLength", "createdAt", "isFinal", "maxAttempts", "solvedAt", "solvedBy",
          "solvedPlayedMs", "state", "statement", "title", "type", "unlockedAt", "unlockedPlayedMs", "wrongAnswerCount",
        ],
      );
      expect(visible).toMatchObject({ state: "ACTIVE", codeLength: 4, type: "CODE", solvedBy: null });
      expect(await visibleMission(gameId, "hidden")).toBeUndefined();
      expect((await masterMission(gameId, "hidden"))?.state).toBe("LOCKED");
    });
  });

  describe("submitAnswer", () => {
    async function runningGame() {
      const context = await waitingGame();
      await context.save("safe");
      await context.save("word", { type: "TEXT", answers: ["L’Œuvre d'été"], trigger: { type: "AFTER_MISSION", missionId: "safe" } });
      await context.master.call("startGame", { gameId: context.gameId });
      return context;
    }

    test("a wrong answer is told wrong and counts, a right one solves and unlocks what follows", async () => {
      // Given
      const { player, gameId } = await runningGame();

      // When
      const wrong = await player.call<{ correct: boolean }>("submitAnswer", { gameId, missionId: "safe", answer: "427" });
      const right = await player.call<{ correct: boolean }>("submitAnswer", { gameId, missionId: "safe", answer: "0427" });

      // Then: a code is compared as a string, its leading zero counts
      expect(wrong).toEqual({ correct: false });
      expect(right).toEqual({ correct: true });
      const solved = await visibleMission(gameId, "safe");
      const profile = (await adminFirestore().collection("users").doc(player.uid).get()).data()!;
      expect(solved).toMatchObject({ state: "SOLVED", solvedBy: { userId: player.uid, username: profile.username } });
      expect((await visibleMission(gameId, "word"))?.state).toBe("ACTIVE");
      expect((await masterMission(gameId, "safe"))?.recentAnswerTimes).toHaveLength(2);
    });

    test("the recap counts the wrong answers on both sides and keeps the time played, pauses left out", async () => {
      // Given: two wrong answers, then a change of the mission while the game is played
      const { master, player, gameId, save } = await runningGame();
      await save("hidden", { trigger: { type: "MANUAL" } });
      await player.call("submitAnswer", { gameId, missionId: "safe", answer: "1111" });
      await player.call("submitAnswer", { gameId, missionId: "safe", answer: "2222" });
      await save("safe", { statement: "Le coffre du salon." });

      // When: 10 minutes played, written during a pause, then the right answer and a validation
      await master.call("pauseGame", { gameId });
      await game(gameId).update({ remainingMs: 50 * 60 * 1000 });
      await master.call("resumeGame", { gameId });
      await player.call("submitAnswer", { gameId, missionId: "safe", answer: "0427" });
      await master.call("validateMission", { gameId, missionId: "hidden" });

      // Then
      const safe = await visibleMission(gameId, "safe");
      expect(safe).toMatchObject({ state: "SOLVED", wrongAnswerCount: 2, unlockedPlayedMs: 0 });
      expect((await masterMission(gameId, "safe"))?.wrongAnswerCount).toBe(2);
      expect(safe!.solvedPlayedMs).toBeGreaterThanOrEqual(10 * 60 * 1000);
      expect(safe!.solvedPlayedMs).toBeLessThan(10 * 60 * 1000 + 10_000);
      // What it unlocked starts when it was solved; a mission validated while locked took no time
      expect((await visibleMission(gameId, "word"))).toMatchObject({ unlockedPlayedMs: safe!.solvedPlayedMs, wrongAnswerCount: 0 });
      const hidden = await visibleMission(gameId, "hidden");
      expect(hidden!.unlockedPlayedMs).toBe(hidden!.solvedPlayedMs);
    });

    test("a text is compared without case, accents, typographic apostrophes nor extra spaces", async () => {
      // Given
      const { player, gameId } = await runningGame();
      await player.call("submitAnswer", { gameId, missionId: "safe", answer: "0427" });

      // When
      const result = await player.call<{ correct: boolean }>("submitAnswer", { gameId, missionId: "word", answer: "  l'oeuvre   D'ETE " });

      // Then
      expect(result).toEqual({ correct: true });
    });

    test("a locked mission reads as no mission, and answers wait while the game is paused or not started", async () => {
      // Given
      const { master, player, gameId, save } = await waitingGame();
      await save("safe");
      const notStarted = await failureOf(player.call("submitAnswer", { gameId, missionId: "safe", answer: "0427" }));
      await save("hidden", { trigger: { type: "MANUAL" } });
      await master.call("startGame", { gameId });

      // When
      const locked = await failureOf(player.call("submitAnswer", { gameId, missionId: "hidden", answer: "0427" }));
      await master.call("pauseGame", { gameId });
      const paused = await failureOf(player.call("submitAnswer", { gameId, missionId: "safe", answer: "0427" }));

      // Then
      expect(notStarted).toEqual({ code: "functions/failed-precondition", reason: "GAME_NOT_STARTED" });
      expect(locked).toEqual({ code: "functions/not-found", reason: "MISSION_NOT_FOUND" });
      expect(paused).toEqual({ code: "functions/failed-precondition", reason: "GAME_PAUSED" });
    });

    test("answers are limited over the last minute for a mission, all the players together", async () => {
      // Given
      const { player, gameId } = await runningGame();
      await game(gameId).collection("masterMissions").doc("safe").update({
        recentAnswerTimes: Array.from({ length: ANSWERS_PER_MINUTE }, () => Timestamp.now()),
      });

      // When
      const result = await failureOf(player.call("submitAnswer", { gameId, missionId: "safe", answer: "0427" }));

      // Then
      expect(result).toEqual({ code: "functions/resource-exhausted", reason: "TOO_MANY_ANSWERS" });
    });

    test("an answer once the time is up is refused, and the game is recorded over on time", async () => {
      // Given
      const { player, gameId } = await runningGame();
      await game(gameId).update({ endsAt: Timestamp.fromMillis(Date.now() - 1000) });

      // When
      const result = await failureOf(player.call("submitAnswer", { gameId, missionId: "safe", answer: "0427" }));

      // Then
      expect(result).toEqual({ code: "functions/failed-precondition", reason: "GAME_FINISHED" });
      expect((await game(gameId).get()).data()).toMatchObject({ status: "FINISHED", result: "TIME_UP" });
    });

    test("solving every final mission wins the game", async () => {
      // Given
      const { master, player, gameId, save } = await waitingGame();
      await save("first", { isFinal: true });
      await save("second", { isFinal: true, answers: ["1111"] });
      await master.call("startGame", { gameId });

      // When
      await player.call("submitAnswer", { gameId, missionId: "first", answer: "0427" });
      const afterOne = (await game(gameId).get()).data()!.status;
      await player.call("submitAnswer", { gameId, missionId: "second", answer: "1111" });

      // Then
      expect(afterOne).toBe("RUNNING");
      expect((await game(gameId).get()).data()).toMatchObject({ status: "FINISHED", result: "WON" });
    });
  });

  describe("the limit of attempts", () => {
    /** A running game whose "side" mission allows [maxAttempts] wrong answers, with "next" after it. */
    async function limitedGame(maxAttempts: number) {
      const context = await waitingGame();
      await context.save("side", { maxAttempts });
      await context.save("next", { type: "TEXT", answers: ["Lumière"], trigger: { type: "AFTER_MISSION", missionId: "side" } });
      await context.master.call("startGame", { gameId: context.gameId });
      return context;
    }

    test("the last wrong answer closes the mission, what follows unlocks, and no answer is taken after", async () => {
      // Given
      const { player, gameId } = await limitedGame(2);
      await player.call("submitAnswer", { gameId, missionId: "side", answer: "1111" });
      const stillActive = await visibleMission(gameId, "side");

      // When
      const last = await player.call<{ correct: boolean }>("submitAnswer", { gameId, missionId: "side", answer: "2222" });
      const afterwards = await failureOf(player.call("submitAnswer", { gameId, missionId: "side", answer: "0427" }));

      // Then
      expect(stillActive).toMatchObject({ state: "ACTIVE", maxAttempts: 2, wrongAnswerCount: 1, closedAt: null });
      expect(last).toEqual({ correct: false });
      expect(afterwards).toEqual({ code: "functions/failed-precondition", reason: "MISSION_CLOSED" });
      const closed = await visibleMission(gameId, "side");
      expect(closed).toMatchObject({ state: "CLOSED", wrongAnswerCount: 2, solvedBy: null });
      expect(closed!.closedAt).toBeInstanceOf(Timestamp);
      expect((await masterMission(gameId, "side"))?.state).toBe("CLOSED");
      expect((await visibleMission(gameId, "next"))?.state).toBe("ACTIVE");
      const entries = await journal(gameId);
      expect(entries.slice(-3)).toMatchObject([
        { type: "ANSWER", missionId: "side", answer: "2222", correct: false },
        { type: "MISSION_CLOSED", missionId: "side", missionTitle: "Mission side" },
        { type: "MISSION_UNLOCKED", missionId: "next", cause: "AFTER_MISSION", afterMissionTitle: "Mission side" },
      ]);
      expect(entries.filter((entry) => entry.type === "ANSWER")).toHaveLength(2);
    });

    test("a right answer before the last attempt solves the mission as any other", async () => {
      // Given
      const { player, gameId } = await limitedGame(1);

      // When
      const right = await player.call<{ correct: boolean }>("submitAnswer", { gameId, missionId: "side", answer: "0427" });

      // Then
      expect(right).toEqual({ correct: true });
      expect((await visibleMission(gameId, "side"))).toMatchObject({ state: "SOLVED", closedAt: null });
    });

    test("the game master validates a closed mission, or gives it attempts again, and a lower limit closes one", async () => {
      // Given
      const { master, player, gameId, save } = await limitedGame(1);
      await save("other", { maxAttempts: 3 });
      await player.call("submitAnswer", { gameId, missionId: "side", answer: "1111" });
      await player.call("submitAnswer", { gameId, missionId: "other", answer: "1111" });

      // When: more attempts for the closed one, then fewer for the other
      await save("side", { maxAttempts: 2 });
      const reopened = await visibleMission(gameId, "side");
      await save("other", { maxAttempts: 1 });
      const lowered = await visibleMission(gameId, "other");
      await master.call("validateMission", { gameId, missionId: "other" });

      // Then
      expect(reopened).toMatchObject({ state: "ACTIVE", maxAttempts: 2, wrongAnswerCount: 1, closedAt: null });
      expect(lowered).toMatchObject({ state: "CLOSED", maxAttempts: 1 });
      expect((await visibleMission(gameId, "other"))).toMatchObject({ state: "SOLVED", solvedBy: { userId: master.uid } });
      const closings = (await journal(gameId)).filter((entry) => entry.type === "MISSION_CLOSED").map((entry) => entry.missionId);
      expect(closings).toEqual(["side", "other"]);
    });

    test("a mission added while the game runs after a closed one unlocks at once", async () => {
      // Given
      const { player, gameId, save } = await limitedGame(1);
      await player.call("submitAnswer", { gameId, missionId: "side", answer: "1111" });

      // When
      await save("later", { trigger: { type: "AFTER_MISSION", missionId: "side" } });

      // Then
      expect((await visibleMission(gameId, "later"))?.state).toBe("ACTIVE");
    });

    test("a limit is refused on a final mission, on a QR code mission, and out of bounds", async () => {
      // Given
      const { save } = await waitingGame();

      // When
      const onFinal = await failureOf(save("final", { maxAttempts: 3, isFinal: true }));
      const onQr = await failureOf(save("qr", { type: "QR", answers: [], maxAttempts: 3 }));
      const tooMany = await failureOf(save("many", { maxAttempts: 11 }));
      const none = await failureOf(save("none", { maxAttempts: 0 }));
      await save("free", { maxAttempts: null });

      // Then
      for (const refused of [onFinal, onQr, tooMany, none]) {
        expect(refused).toEqual({ code: "functions/invalid-argument", reason: "MISSION_INVALID" });
      }
    });
  });

  describe("unlockMission, validateMission and deleteMission", () => {
    test("the game master unlocks a mission by hand, and validates one in the place of the players", async () => {
      // Given
      const { master, gameId, save } = await waitingGame();
      await save("hidden", { trigger: { type: "MANUAL" } });
      await save("other", { trigger: { type: "MANUAL" } });
      await save("next", { trigger: { type: "AFTER_MISSION", missionId: "other" } });
      await master.call("startGame", { gameId });

      // When
      await master.call("unlockMission", { gameId, missionId: "hidden" });
      await master.call("validateMission", { gameId, missionId: "other" });

      // Then: a locked mission validated is solved, and what follows unlocks
      expect((await visibleMission(gameId, "hidden"))?.state).toBe("ACTIVE");
      expect((await visibleMission(gameId, "other"))).toMatchObject({ state: "SOLVED", solvedBy: { userId: master.uid } });
      expect((await visibleMission(gameId, "next"))?.state).toBe("ACTIVE");
    });

    test("a player neither unlocks nor validates, and a game not started unlocks nothing", async () => {
      // Given
      const { master, player, gameId, save } = await waitingGame();
      await save("hidden", { trigger: { type: "MANUAL" } });

      // When
      const notStarted = await failureOf(master.call("unlockMission", { gameId, missionId: "hidden" }));
      await master.call("startGame", { gameId });
      const unlockByPlayer = await failureOf(player.call("unlockMission", { gameId, missionId: "hidden" }));
      const validateByPlayer = await failureOf(player.call("validateMission", { gameId, missionId: "hidden" }));

      // Then
      expect(notStarted).toEqual({ code: "functions/failed-precondition", reason: "GAME_NOT_STARTED" });
      expect(unlockByPlayer).toEqual({ code: "functions/permission-denied", reason: "NOT_GAME_MASTER" });
      expect(validateByPlayer).toEqual({ code: "functions/permission-denied", reason: "NOT_GAME_MASTER" });
    });

    test("deleting a mission frees the ones after it to be unlocked by hand, and never wins the game", async () => {
      // Given
      const { master, player, gameId, save } = await waitingGame();
      await save("first", { isFinal: true });
      await save("second", { isFinal: true, answers: ["1111"], trigger: { type: "AFTER_MISSION", missionId: "first" } });
      await save("third", { trigger: { type: "AFTER_MISSION", missionId: "second" } });
      await master.call("startGame", { gameId });
      await player.call("submitAnswer", { gameId, missionId: "first", answer: "0427" });

      // When
      await master.call("deleteMission", { gameId, missionId: "second" });
      await master.call("deleteMission", { gameId, missionId: "second" });

      // Then
      expect(await masterMission(gameId, "second")).toBeUndefined();
      expect(await visibleMission(gameId, "second")).toBeUndefined();
      expect((await masterMission(gameId, "third"))?.trigger).toEqual({ type: "MANUAL" });
      expect((await game(gameId).get()).data()!.status).toBe("RUNNING");
    });
  });

  describe("the keywords of the chat", () => {
    test("a player who writes a keyword unlocks its mission, once, with who and which word in the journal", async () => {
      // Given
      const { master, player, gameId, save } = await waitingGame();
      await save("stairs", { trigger: { type: "CHAT_KEYWORD", keywords: ["escalier", "cave"] } });
      await save("other", { trigger: { type: "CHAT_KEYWORD", keywords: ["grenier"] } });
      await master.call("startGame", { gameId });

      // When
      await say(gameId, player, "On a vu une trappe sous l'escalier");
      const unlocked = await eventually(() => visibleMission(gameId, "stairs"), (mission) => mission !== undefined);
      await say(gameId, player, "et la cave, l'escalier encore");

      // Then: the other mission waits for its own word
      expect(unlocked?.state).toBe("ACTIVE");
      expect(await visibleMission(gameId, "other")).toBeUndefined();
      await say(gameId, player, "le grenier");
      await eventually(() => visibleMission(gameId, "other"), (mission) => mission !== undefined);
      const entries = await journal(gameId);
      expect(entries.filter((entry) => entry.missionId === "stairs")).toEqual([
        {
          type: "MISSION_UNLOCKED", missionId: "stairs", missionTitle: "Mission stairs", cause: "CHAT_KEYWORD",
          user: { userId: player.uid, username: await usernameOf(player.uid) }, keyword: "escalier",
        },
      ]);
    });

    test("neither the game master's words nor a paused game unlock a mission", async () => {
      // Given
      const { master, player, gameId, save } = await waitingGame();
      await save("stairs", { trigger: { type: "CHAT_KEYWORD", keywords: ["escalier"] } });
      await save("probe", { trigger: { type: "CHAT_KEYWORD", keywords: ["sonde"] } });
      await master.call("startGame", { gameId });

      // When: the game master writes it, then a player while paused
      await say(gameId, master, "Cherchez près de l'escalier");
      await master.call("pauseGame", { gameId });
      await say(gameId, player, "l'escalier ?");
      await master.call("resumeGame", { gameId });
      // A word that does unlock, written last: once it shows, the messages before it were handled
      await say(gameId, player, "une sonde");
      await eventually(() => visibleMission(gameId, "probe"), (mission) => mission !== undefined);

      // Then
      expect(await visibleMission(gameId, "stairs")).toBeUndefined();
      expect((await masterMission(gameId, "stairs"))?.state).toBe("LOCKED");
    });
  });

  describe("QR codes", () => {
    /** A running game with a QR code mission, a mission its own QR code unlocks, and a locked QR code mission. */
    async function qrGame() {
      const context = await waitingGame();
      await context.save("poster", { type: "QR", answers: [] });
      await context.save("cellar", { trigger: { type: "QR_SCAN" } });
      await context.save("attic", { type: "QR", answers: [], trigger: { type: "MANUAL" } });
      const codeOf = async (missionId: string, field: "solveQrToken" | "unlockQrToken") =>
        `ESCAPY-MISSION:${(await masterMission(context.gameId, missionId))![field]}`;
      await context.master.call("startGame", { gameId: context.gameId });
      return { ...context, codeOf };
    }

    test("the server gives each code once, kept across changes, and never to the players", async () => {
      // Given
      const { gameId, save } = await waitingGame();
      await save("poster", { type: "QR", answers: [], trigger: { type: "QR_SCAN" } });
      const before = (await masterMission(gameId, "poster"))!;

      // When
      await save("poster", { type: "QR", answers: [], trigger: { type: "QR_SCAN" }, title: "L'affiche" });
      await save("safe");

      // Then
      const after = (await masterMission(gameId, "poster"))!;
      expect(before.solveQrToken).toMatch(/^[A-Z2-7]{16}$/);
      expect(before.unlockQrToken).toMatch(/^[A-Z2-7]{16}$/);
      expect(before.solveQrToken).not.toBe(before.unlockQrToken);
      expect(after).toMatchObject({ title: "L'affiche", solveQrToken: before.solveQrToken, unlockQrToken: before.unlockQrToken });
      expect(await masterMission(gameId, "safe")).toMatchObject({ solveQrToken: null, unlockQrToken: null });
      expect(await failureOf(save("bad", { type: "QR", answers: ["0427"] }))).toMatchObject({ reason: "MISSION_INVALID" });
    });

    test("scanning the code of a QR code mission solves it, once, and what follows unlocks", async () => {
      // Given
      const { master, player, gameId, save, codeOf } = await qrGame();
      await save("next", { trigger: { type: "AFTER_MISSION", missionId: "poster" } });
      const code = await codeOf("poster", "solveQrToken");

      // When
      const answered = await failureOf(player.call("submitAnswer", { gameId, missionId: "poster", answer: "affiche" }));
      const first = await player.call<{ result: string; missionId: string }>("scanQrCode", { gameId, code });
      const again = await master.call<{ result: string; missionId: string }>("scanQrCode", { gameId, code });

      // Then
      // A QR mission takes no answer: only its scan solves it
      expect(answered).toMatchObject({ reason: "INVALID_REQUEST" });
      expect(first).toEqual({ result: "SOLVED", missionId: "poster", missionTitle: "Mission poster" });
      expect(again).toEqual({ result: "ALREADY_SOLVED", missionId: "poster", missionTitle: "Mission poster" });
      expect(await visibleMission(gameId, "poster")).toMatchObject({ state: "SOLVED", type: "QR", solvedBy: { userId: player.uid } });
      expect(Object.keys((await visibleMission(gameId, "poster"))!)).not.toContain("solveQrToken");
      expect((await visibleMission(gameId, "next"))?.state).toBe("ACTIVE");
      const locked = await failureOf(player.call("submitAnswer", { gameId, missionId: "attic", answer: "x" }));
      expect(locked).toMatchObject({ reason: "MISSION_NOT_FOUND" });
    });

    test("scanning the code that triggers a locked mission unlocks it, with who scanned in the journal", async () => {
      // Given
      const { player, gameId, codeOf } = await qrGame();
      const code = await codeOf("cellar", "unlockQrToken");

      // When
      const first = await player.call<{ result: string }>("scanQrCode", { gameId, code });
      const again = await player.call<{ result: string }>("scanQrCode", { gameId, code });

      // Then
      expect(first).toEqual({ result: "UNLOCKED", missionId: "cellar", missionTitle: "Mission cellar" });
      expect(again).toEqual({ result: "ALREADY_UNLOCKED", missionId: "cellar", missionTitle: "Mission cellar" });
      expect((await visibleMission(gameId, "cellar"))?.state).toBe("ACTIVE");
      const playerUser = { userId: player.uid, username: await usernameOf(player.uid) };
      expect((await journal(gameId)).filter((entry) => entry.missionId === "cellar")).toEqual([
        { type: "MISSION_UNLOCKED", missionId: "cellar", missionTitle: "Mission cellar", cause: "QR_SCAN", user: playerUser },
      ]);
    });

    test("the code of a locked mission, of another game, or no code of a mission reads the same: unknown", async () => {
      // Given
      const { player, gameId, codeOf } = await qrGame();
      const other = await qrGame();
      const otherCode = await other.codeOf("poster", "solveQrToken");

      // When
      const locked = await failureOf(player.call("scanQrCode", { gameId, code: await codeOf("attic", "solveQrToken") }));
      const ofOther = await failureOf(player.call("scanQrCode", { gameId, code: otherCode }));
      const join = await failureOf(player.call("scanQrCode", { gameId, code: "ABC234" }));
      const forged = await failureOf(player.call("scanQrCode", { gameId, code: "ESCAPY-MISSION:AAAAAAAAAAAAAAAA" }));

      // Then
      for (const refused of [locked, ofOther, join, forged]) {
        expect(refused).toEqual({ code: "functions/not-found", reason: "QR_CODE_UNKNOWN" });
      }
      expect((await masterMission(gameId, "attic"))?.state).toBe("LOCKED");
    });

    test("a scan waits for the game to start and to go on, and only a member scans", async () => {
      // Given
      const { master, player, gameId, save } = await waitingGame();
      await save("poster", { type: "QR", answers: [] });
      const code = `ESCAPY-MISSION:${(await masterMission(gameId, "poster"))!.solveQrToken}`;
      const stranger = await user();

      // When
      const waiting = await failureOf(player.call("scanQrCode", { gameId, code }));
      await master.call("startGame", { gameId });
      await master.call("pauseGame", { gameId });
      const paused = await failureOf(player.call("scanQrCode", { gameId, code }));
      const byStranger = await failureOf(stranger.call("scanQrCode", { gameId, code }));

      // Then
      expect(waiting).toMatchObject({ reason: "GAME_NOT_STARTED" });
      expect(paused).toMatchObject({ reason: "GAME_PAUSED" });
      expect(byStranger).toMatchObject({ reason: "NOT_GAME_MEMBER" });
    });
  });

  describe("the journal", () => {
    test("it holds the answers, right or wrong, the missions unlocked and why, and the validations", async () => {
      // Given
      const { master, player, gameId, save } = await waitingGame();
      await save("safe");
      await save("next", { trigger: { type: "AFTER_MISSION", missionId: "safe" } });
      await save("hidden", { trigger: { type: "MANUAL" } });
      await master.call("startGame", { gameId });

      // When
      await player.call("submitAnswer", { gameId, missionId: "safe", answer: " 1234 " });
      await player.call("submitAnswer", { gameId, missionId: "safe", answer: "0427" });
      await master.call("unlockMission", { gameId, missionId: "hidden" });
      await master.call("validateMission", { gameId, missionId: "hidden" });
      await master.call("validateMission", { gameId, missionId: "hidden" });

      // Then
      const playerUser = { userId: player.uid, username: await usernameOf(player.uid) };
      const masterUser = { userId: master.uid, username: await usernameOf(master.uid) };
      expect(await journal(gameId)).toEqual([
        { type: "MISSION_UNLOCKED", missionId: "safe", missionTitle: "Mission safe", cause: "ON_START" },
        { type: "ANSWER", missionId: "safe", missionTitle: "Mission safe", user: playerUser, answer: "1234", correct: false },
        { type: "ANSWER", missionId: "safe", missionTitle: "Mission safe", user: playerUser, answer: "0427", correct: true },
        { type: "MISSION_UNLOCKED", missionId: "next", missionTitle: "Mission next", cause: "AFTER_MISSION", afterMissionTitle: "Mission safe" },
        { type: "MISSION_UNLOCKED", missionId: "hidden", missionTitle: "Mission hidden", cause: "MANUAL" },
        { type: "MISSION_VALIDATED", missionId: "hidden", missionTitle: "Mission hidden", user: masterUser },
      ]);
    });

    test("a mission added while the game runs, already due, unlocks with its cause in the journal", async () => {
      // Given
      const { master, gameId, save } = await waitingGame();
      await master.call("startGame", { gameId });

      // When
      await save("late");

      // Then
      expect(await journal(gameId)).toEqual([
        { type: "MISSION_UNLOCKED", missionId: "late", missionTitle: "Mission late", cause: "ON_START" },
      ]);
    });
  });
});

describe("mission values", () => {
  test("the limit of answers counts the last minute, which slides with each answer", () => {
    const nowMs = Date.now();
    const secondsAgo = (seconds: number) => Timestamp.fromMillis(nowMs - seconds * 1000);
    const mission = { recentAnswerTimes: [secondsAgo(61), ...Array.from({ length: 9 }, () => secondsAgo(30))] };

    // The answer of 61 s ago has left the minute: one more is let through
    expect(answersInLastMinute(mission, nowMs)).toBe(9);
    const times = countedAnswer(mission, nowMs).recentAnswerTimes as Timestamp[];
    expect(times).toHaveLength(ANSWERS_PER_MINUTE);
    expect(times.at(-1)!.toMillis()).toBe(nowMs);
    expect(answersInLastMinute({ recentAnswerTimes: times }, nowMs)).toBe(ANSWERS_PER_MINUTE);
    // 31 s later, the nine answers of 30 s ago have left it too
    expect(answersInLastMinute({ recentAnswerTimes: times }, nowMs + 31_000)).toBe(1);
    // A mission of a game played before has no times yet
    expect(answersInLastMinute({}, nowMs)).toBe(0);
  });

  test("a keyword is found as whole words, apostrophes and hyphens apart, without case nor accents", () => {
    expect(keywordFound("Regardez sous l'escalier !", ["escalier"])).toBe("escalier");
    expect(keywordFound("C'est l’ÉTÉ", ["été"])).toBe("été");
    expect(keywordFound("Peu importe", ["porte"])).toBeNull();
    expect(keywordFound("la porte-fenêtre", ["fenêtre"])).toBe("fenêtre");
    expect(keywordFound("on a trouvé la clé rouillée", ["clé rouillée", "clé"])).toBe("clé rouillée");
    expect(keywordFound("rouillée la clé", ["clé rouillée"])).toBeNull();
    // What phone keyboards put around a word
    for (const message of ["escalier…", "“escalier”", "escalier — vite", "escalier/cave", "escalier#1", "l’escalier"]) {
      expect(keywordFound(message, ["escalier"])).toBe("escalier");
    }
  });

  test("a chat trigger has 1 to 10 keywords, each with a letter or a digit, kept once", () => {
    const base = { title: "Coffre", type: "CODE", answers: ["123"], isFinal: false };
    const none = new Map();
    expect(validateMission({ ...base, trigger: { type: "CHAT_KEYWORD", keywords: [" Escalier ", "Escalier"] } }, "c", none).trigger)
      .toEqual({ type: "CHAT_KEYWORD", keywords: ["Escalier"] });
    expect(() => validateMission({ ...base, trigger: { type: "CHAT_KEYWORD", keywords: [] } }, "c", none)).toThrow();
    expect(() => validateMission({ ...base, trigger: { type: "CHAT_KEYWORD", keywords: ["?!"] } }, "c", none)).toThrow();
    expect(() => validateMission({ ...base, trigger: { type: "CHAT_KEYWORD", keywords: ["x".repeat(51)] } }, "c", none)).toThrow();
    expect(() => validateMission({ ...base, trigger: { type: "CHAT_KEYWORD", keywords: Array(11).fill("a") } }, "c", none)).toThrow();
  });

  test("a text is normalized: case, accents, ligatures, apostrophes, punctuation and spaces", () => {
    expect(normalizeText("  L’Œuvre  d'Été !")).toBe("l'oeuvre d'ete");
    expect(normalizeText("Ça, c'est « LÀ »")).toBe("ca c'est la");
  });

  test("a code is compared exactly, as a string", () => {
    expect(isCorrectAnswer({ type: "CODE", answers: ["0427"] }, "0427")).toBe(true);
    expect(isCorrectAnswer({ type: "CODE", answers: ["0427"] }, "427")).toBe(false);
    expect(isCorrectAnswer({ type: "TEXT", answers: ["Clé"] }, "   ")).toBe(false);
  });

  test("a mission has a title, codes of one length of 3 to 6 digits, and a trigger without a circle", () => {
    const triggers = new Map<string, { type: "MANUAL" } | { type: "AFTER_MISSION"; missionId: string }>([
      ["a", { type: "AFTER_MISSION", missionId: "b" }],
      ["b", { type: "MANUAL" }],
    ]);
    const base = { title: "Coffre", type: "CODE", answers: ["123"], trigger: { type: "MANUAL" }, isFinal: false };
    expect(validateMission(base, "c", triggers).codeLength).toBe(3);
    expect(() => validateMission({ ...base, title: " " }, "c", triggers)).toThrow();
    expect(() => validateMission({ ...base, answers: ["123", "1234"] }, "c", triggers)).toThrow();
    expect(() => validateMission({ ...base, answers: ["12a"] }, "c", triggers)).toThrow();
    expect(validateMission({ ...base, answers: ["123456"] }, "c", triggers).codeLength).toBe(6);
    expect(() => validateMission({ ...base, answers: ["1234567"] }, "c", triggers)).toThrow();
    expect(() => validateMission({ ...base, trigger: { type: "AFTER_MISSION", missionId: "zzz" } }, "c", triggers)).toThrow();
    // b after a, while a is after b: a circle nobody unlocks
    expect(() => validateMission({ ...base, trigger: { type: "AFTER_MISSION", missionId: "a" } }, "b", triggers)).toThrow();
  });

  test("a limit of attempts is none or 1 to 10 whole attempts, left out reading as none", () => {
    const base = { title: "Coffre", type: "CODE", answers: ["123"], trigger: { type: "MANUAL" }, isFinal: false };
    const none = new Map();
    expect(validateMission(base, "c", none).maxAttempts).toBeNull();
    expect(validateMission({ ...base, maxAttempts: null }, "c", none).maxAttempts).toBeNull();
    expect(validateMission({ ...base, maxAttempts: 1 }, "c", none).maxAttempts).toBe(1);
    expect(validateMission({ ...base, type: "TEXT", answers: ["Clé"], maxAttempts: 10 }, "c", none).maxAttempts).toBe(10);
    expect(() => validateMission({ ...base, maxAttempts: 2.5 }, "c", none)).toThrow();
    expect(() => validateMission({ ...base, maxAttempts: "3" }, "c", none)).toThrow();
  });
});
