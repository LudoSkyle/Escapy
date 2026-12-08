import { signInAnonymously } from "firebase/auth";
import { Timestamp } from "firebase-admin/firestore";
import { afterEach, beforeEach, describe, expect, test } from "vitest";
import { FREE_SCENARIOS_PER_USER, SCENARIO_LIFETIME_MS } from "../src/scenario/scenario";
import { adminBucket, adminFirestore, clearEmulators, failureOf, makePremium, newClient, TestClient } from "./support/emulators";

interface Created {
  gameId: string;
  joinCode: string;
}

const SCENARIO = { title: "Le manoir", durationMinutes: 45, intro: "Minuit sonne au manoir.\nLa porte claque." };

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

describe("scenarios", () => {
  let clients: TestClient[] = [];

  async function user() {
    const client = newClient();
    const { user: signedIn } = await signInAnonymously(client.auth);
    await client.call("ensureProfile");
    clients.push(client);
    return Object.assign(client, { uid: signedIn.uid });
  }

  function scenario(scenarioId: string) {
    return adminFirestore().collection("scenarios").doc(scenarioId);
  }

  function game(gameId: string) {
    return adminFirestore().collection("games").doc(gameId);
  }

  async function expire(scenarioId: string) {
    await scenario(scenarioId).update({ expiresAt: Timestamp.fromMillis(Date.now() - 1000) });
  }

  beforeEach(async () => {
    await clearEmulators();
    clients = [];
  });

  afterEach(async () => {
    await Promise.all(clients.map((client) => client.close()));
  });

  test("a user creates a scenario, once even when sent again, kept 48 hours after each change", async () => {
    // Given
    const owner = await user();
    const before = Date.now();

    // When
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO });
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, title: "  Le   manoir hanté " });

    // Then
    const data = (await scenario("manor").get()).data()!;
    expect(data).toMatchObject({ ownerId: owner.uid, title: "Le manoir hanté", durationMinutes: 45, intro: SCENARIO.intro, missions: [] });
    const expiresAt = (data.expiresAt as Timestamp).toMillis();
    expect(expiresAt).toBeGreaterThanOrEqual(before + SCENARIO_LIFETIME_MS);
    expect(expiresAt).toBeLessThanOrEqual(Date.now() + SCENARIO_LIFETIME_MS);
  });

  test("another user's scenario, or an expired one, reads as none and is never changed", async () => {
    // Given
    const owner = await user();
    const other = await user();
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO });

    // When
    const byOther = await failureOf(other.call("saveScenario", { scenarioId: "manor", ...SCENARIO }));
    const missionByOther = await failureOf(other.call("saveScenarioMission", { scenarioId: "manor", ...mission("safe") }));
    await other.call("deleteScenario", { scenarioId: "manor" });
    await expire("manor");
    const expired = await failureOf(owner.call("saveScenarioMission", { scenarioId: "manor", ...mission("safe") }));
    const expiredMeta = await failureOf(owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO }));

    // Then
    for (const refusal of [byOther, missionByOther, expired, expiredMeta]) {
      expect(refusal).toEqual({ code: "functions/not-found", reason: "SCENARIO_NOT_FOUND" });
    }
    expect((await scenario("manor").get()).exists).toBe(true);
  });

  test("a free user keeps their scenarios at most, the expired ones apart", async () => {
    // Given
    const owner = await user();
    for (let index = 0; index < FREE_SCENARIOS_PER_USER; index++) {
      await owner.call("saveScenario", { scenarioId: `s${index}`, ...SCENARIO });
    }

    // When
    const eleventh = await failureOf(owner.call("saveScenario", { scenarioId: "more", ...SCENARIO }));
    await expire("s0");
    await owner.call("saveScenario", { scenarioId: "more", ...SCENARIO });

    // Then
    expect(eleventh).toEqual({ code: "functions/resource-exhausted", reason: "TOO_MANY_SCENARIOS" });
    expect((await scenario("more").get()).exists).toBe(true);
  });

  test("the missions of a scenario keep their order; a change keeps its place, a deletion frees those after it", async () => {
    // Given
    const owner = await user();
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO });
    await owner.call("saveScenarioMission", { scenarioId: "manor", ...mission("a") });
    await owner.call("saveScenarioMission", { scenarioId: "manor", ...mission("b", { trigger: { type: "AFTER_MISSION", missionId: "a" } }) });
    await owner.call("saveScenarioMission", { scenarioId: "manor", ...mission("c", { type: "TEXT", answers: ["Lumière"] }) });

    // When
    await owner.call("saveScenarioMission", { scenarioId: "manor", ...mission("a", { title: "Le coffre" }) });
    const circle = await failureOf(
      owner.call("saveScenarioMission", { scenarioId: "manor", ...mission("a", { trigger: { type: "AFTER_MISSION", missionId: "b" } }) }),
    );
    await owner.call("deleteScenarioMission", { scenarioId: "manor", missionId: "a" });
    await owner.call("deleteScenarioMission", { scenarioId: "manor", missionId: "a" });

    // Then
    expect(circle).toEqual({ code: "functions/invalid-argument", reason: "MISSION_INVALID" });
    const missions = (await scenario("manor").get()).data()!.missions as Array<{ id: string; trigger: unknown }>;
    expect(missions.map((saved) => saved.id)).toEqual(["b", "c"]);
    expect(missions[0].trigger).toEqual({ type: "MANUAL" });
  });

  test("a game created from a scenario plays a copy of it, its intro shown at the start only", async () => {
    // Given
    const owner = await user();
    const player = await user();
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO });
    await owner.call("saveScenarioMission", { scenarioId: "manor", ...mission("safe") });
    await owner.call("saveScenarioMission", { scenarioId: "manor", ...mission("word", { type: "TEXT", answers: ["Lumière"], trigger: { type: "AFTER_MISSION", missionId: "safe" }, isFinal: true }) });
    await owner.call("saveScenarioMission", { scenarioId: "manor", ...mission("stairs", { trigger: { type: "CHAT_KEYWORD", keywords: ["escalier"] } }) });

    // When
    const created = await owner.call<Created>("createGame", { title: "Le manoir", durationMinutes: 45, scenarioId: "manor" });
    await player.call("joinGame", { code: created.joinCode });
    const introBeforeStart = (await game(created.gameId).get()).data()!.intro;
    // A change of the scenario after the creation leaves the game as it is
    await owner.call("saveScenarioMission", { scenarioId: "manor", ...mission("late") });
    await owner.call("startGame", { gameId: created.gameId });
    await player.call("submitAnswer", { gameId: created.gameId, missionId: "safe", answer: "0427" });
    await player.call("submitAnswer", { gameId: created.gameId, missionId: "word", answer: "lumiere" });

    // Then
    const master = await game(created.gameId).collection("masterMissions").orderBy("createdAt").get();
    expect(master.docs.map((document) => document.id)).toEqual(["safe", "word", "stairs"]);
    expect(master.docs[2].data()).toMatchObject({ state: "LOCKED", trigger: { type: "CHAT_KEYWORD", keywords: ["escalier"] } });
    expect(introBeforeStart).toBeUndefined();
    const played = (await game(created.gameId).get()).data()!;
    expect(played).toMatchObject({ intro: SCENARIO.intro, status: "FINISHED", result: "WON" });
  });

  test("the limit of attempts of a scenario's mission goes into its games, and a mission written before has none", async () => {
    // Given
    const owner = await user();
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO });
    await owner.call("saveScenarioMission", { scenarioId: "manor", ...mission("safe", { maxAttempts: 3 }) });
    await owner.call("saveScenarioMission", { scenarioId: "manor", ...mission("door") });
    const missions = (await scenario("manor").get()).data()!.missions as Array<Record<string, unknown>>;
    await scenario("manor").update({ missions: missions.map(({ maxAttempts: _, ...before }) => (before.id === "door" ? before : { ...before, maxAttempts: 3 })) });

    // When
    const created = await owner.call<Created>("createGame", { title: "Le manoir", durationMinutes: 45, scenarioId: "manor" });
    await owner.call("startGame", { gameId: created.gameId });

    // Then
    const visible = game(created.gameId).collection("missions");
    expect((await visible.doc("safe").get()).data()).toMatchObject({ maxAttempts: 3, wrongAnswerCount: 0, closedAt: null });
    expect((await visible.doc("door").get()).data()?.maxAttempts).toBeNull();
  });

  test("the QR codes of a scenario's missions stay across its changes, and its games keep them", async () => {
    // Given
    const owner = await user();
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO });
    const poster = mission("poster", { type: "QR", answers: [], trigger: { type: "QR_SCAN" } });
    await owner.call("saveScenarioMission", { scenarioId: "manor", ...poster });
    const before = (await scenario("manor").get()).data()!.missions[0];

    // When
    await owner.call("saveScenarioMission", { scenarioId: "manor", ...poster, title: "L'affiche" });
    const created = await owner.call<Created>("createGame", { title: "Le manoir", durationMinutes: 45, scenarioId: "manor" });

    // Then
    expect(before.solveQrToken).toMatch(/^[A-Z2-7]{16}$/);
    expect(before.unlockQrToken).toMatch(/^[A-Z2-7]{16}$/);
    expect((await scenario("manor").get()).data()!.missions[0]).toMatchObject({
      title: "L'affiche", solveQrToken: before.solveQrToken, unlockQrToken: before.unlockQrToken,
    });
    const copied = (await game(created.gameId).collection("masterMissions").doc("poster").get()).data();
    expect(copied).toMatchObject({ solveQrToken: before.solveQrToken, unlockQrToken: before.unlockQrToken, state: "LOCKED" });
  });

  test("a game is created from none of another user's scenarios, nor from an expired one", async () => {
    // Given
    const owner = await user();
    const other = await user();
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO });

    // When
    const byOther = await failureOf(other.call("createGame", { title: "Le manoir", durationMinutes: 45, scenarioId: "manor" }));
    await expire("manor");
    const expired = await failureOf(owner.call("createGame", { title: "Le manoir", durationMinutes: 45, scenarioId: "manor" }));

    // Then
    expect(byOther).toEqual({ code: "functions/not-found", reason: "SCENARIO_NOT_FOUND" });
    expect(expired).toEqual({ code: "functions/not-found", reason: "SCENARIO_NOT_FOUND" });
    expect((await adminFirestore().collection("games").get()).size).toBe(0);
  });

  test("deleting a scenario, or the account of its owner, deletes it", async () => {
    // Given
    const owner = await user();
    await owner.call("saveScenario", { scenarioId: "kept", ...SCENARIO });
    await owner.call("saveScenario", { scenarioId: "gone", ...SCENARIO });

    // When
    await owner.call("deleteScenario", { scenarioId: "gone" });
    await owner.call("deleteScenario", { scenarioId: "gone" });
    const afterDeletion = (await scenario("kept").get()).exists;
    await owner.call("deleteAccount");

    // Then
    expect(afterDeletion).toBe(true);
    expect((await adminFirestore().collection("scenarios").get()).size).toBe(0);
  });

  test("a scenario chooses the sound of its intro, keeps it when an app leaves them out, and its games take them", async () => {
    // Given
    const owner = await user();
    // Several games at once: a premium game master
    await makePremium(owner.uid);

    // When
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, introSound: "GONG" });
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, title: "Le grand manoir" });
    const leftOut = (await scenario("manor").get()).data()!;
    const unknown = await failureOf(owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, introSound: "RAIN" }));
    // A sound of a newer version, sent back as read, stays
    await scenario("manor").update({ introSound: "THUNDER" });
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, introSound: "THUNDER" });
    const created = await owner.call<Created>("createGame", { title: "Le manoir", durationMinutes: 45, scenarioId: "manor" });
    await owner.call("saveScenario", { scenarioId: "other", ...SCENARIO, introSound: "BELLS" });
    await owner.call("saveScenario", { scenarioId: "other", ...SCENARIO, introSound: null });
    const plain = await owner.call<Created>("createGame", { title: "Sans scénario", durationMinutes: 45 });

    // Then
    expect(leftOut).toMatchObject({ title: "Le grand manoir", introSound: "GONG" });
    expect(unknown).toEqual({ code: "functions/invalid-argument", reason: "SCENARIO_INVALID" });
    expect((await scenario("manor").get()).data()).toMatchObject({ title: SCENARIO.title, introSound: "THUNDER" });
    expect((await game(created.gameId).get()).data()).toMatchObject({ introSound: "THUNDER" });
    expect((await scenario("other").get()).data()!.introSound).toBeNull();
    expect((await game(plain.gameId).get()).data()!.introSound).toBeUndefined();
  });

  test("a scenario keeps its epilogues and its character when an app leaves them out, and refuses a wrong one", async () => {
    // Given
    const owner = await user();
    const character = { name: "  Le   Professeur ", avatarId: 7 };

    // When
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, epilogueWon: " Le jour se lève. ", epilogueLost: "La nuit tombe.", character });
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, title: "Le grand manoir" });
    const leftOut = (await scenario("manor").get()).data()!;
    const tooLong = await failureOf(owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, epilogueWon: "a".repeat(3001) }));
    const noName = await failureOf(owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, character: { name: "  ", avatarId: 7 } }));
    const longName = await failureOf(owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, character: { name: "a".repeat(31), avatarId: 7 } }));
    const noAvatar = await failureOf(owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, character: { name: "Le Professeur", avatarId: 51 } }));
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, epilogueLost: "", character: null });

    // Then
    expect(leftOut).toMatchObject({
      title: "Le grand manoir", epilogueWon: "Le jour se lève.", epilogueLost: "La nuit tombe.", character: { name: "Le Professeur", avatarId: 7 },
    });
    for (const refused of [tooLong, noName, longName, noAvatar]) {
      expect(refused).toEqual({ code: "functions/invalid-argument", reason: "SCENARIO_INVALID" });
    }
    expect((await scenario("manor").get()).data()).toMatchObject({ epilogueWon: "Le jour se lève.", epilogueLost: "", character: null });
  });

  test("a game takes the character of its scenario at once, and keeps its epilogues apart for the end", async () => {
    // Given
    const owner = await user();
    // Several games at once: a premium game master
    await makePremium(owner.uid);
    const character = { name: "Le Professeur", avatarId: 7 };
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, epilogueWon: "Le jour se lève.", epilogueLost: "", character });
    await owner.call("saveScenario", { scenarioId: "plain", ...SCENARIO });

    // When
    const created = await owner.call<Created>("createGame", { title: "Le manoir", durationMinutes: 45, scenarioId: "manor" });
    const fromPlain = await owner.call<Created>("createGame", { title: "Sans histoire", durationMinutes: 45, scenarioId: "plain" });
    const withoutScenario = await owner.call<Created>("createGame", { title: "Sans scénario", durationMinutes: 45 });

    // Then
    const played = (await game(created.gameId).get()).data()!;
    expect(played.character).toEqual(character);
    expect(played.epilogueWon).toBeUndefined();
    expect((await game(created.gameId).collection("story").doc("epilogue").get()).data()).toEqual({ won: "Le jour se lève.", lost: "" });
    expect((await game(fromPlain.gameId).get()).data()!.character).toBeNull();
    expect((await game(fromPlain.gameId).collection("story").doc("epilogue").get()).exists).toBe(false);
    expect((await game(withoutScenario.gameId).get()).data()!.character).toBeUndefined();
  });

  describe("import", () => {
    const TOKEN_A = "ABCDEFGHIJKLMNOP";
    const TOKEN_B = "QRSTUVWXYZ234567";

    function imported(change: Record<string, unknown> = {}) {
      return {
        scenarioId: "imported",
        ...SCENARIO,
        durationMinutes: 120,
        introSound: "GONG",
        epilogueWon: "Le jour se lève.",
        epilogueLost: "La nuit tombe.",
        character: { name: "Le gardien", avatarId: 12 },
        missions: [
          // Follows a mission written after it: an archive keeps the order of the scenario
          { id: "door", title: "La porte", statement: "", type: "CODE", answers: ["1234"], trigger: { type: "AFTER_MISSION", missionId: "safe" }, isFinal: true },
          { id: "safe", title: "Le coffre", statement: "", type: "CODE", answers: ["0427"], trigger: { type: "ON_START" }, isFinal: false },
          { id: "poster", title: "L'affiche", statement: "", type: "QR", answers: [], trigger: { type: "QR_SCAN" }, isFinal: false, solveQrToken: TOKEN_A, unlockQrToken: TOKEN_B },
          // The same code twice, and one malformed: each gets a new one
          { id: "attic", title: "Le grenier", statement: "", type: "QR", answers: [], trigger: { type: "QR_SCAN" }, isFinal: false, solveQrToken: TOKEN_A, unlockQrToken: "short" },
        ],
        hints: [
          { id: "first", text: "Sous le tapis", hasImage: false, missionId: "safe", trigger: { type: "AFTER_PLAY", minutes: 10 } },
          { id: "map", text: "", hasImage: true, missionId: null, trigger: { type: "AFTER_MISSION", missionId: "safe" } },
          { id: "lost", text: "Une photo", hasImage: true },
        ],
        ...change,
      };
    }

    test("a whole scenario is imported in its order, its QR codes kept once each, and sent again creates nothing twice", async () => {
      // Given
      const owner = await user();

      // When
      await owner.call("importScenario", imported());
      await owner.call("importScenario", imported({ title: "Un autre" }));

      // Then
      const saved = (await scenario("imported").get()).data()!;
      expect(saved).toMatchObject({
        ownerId: owner.uid,
        title: SCENARIO.title,
        durationMinutes: 120,
        introSound: "GONG",
        epilogueWon: "Le jour se lève.",
        character: { name: "Le gardien", avatarId: 12 },
        pendingHintImages: ["map", "lost"],
      });
      const missions = saved.missions as Array<Record<string, unknown>>;
      expect(missions.map((mission) => mission.id)).toEqual(["door", "safe", "poster", "attic"]);
      expect(missions[0].trigger).toEqual({ type: "AFTER_MISSION", missionId: "safe" });
      expect(missions[2]).toMatchObject({ solveQrToken: TOKEN_A, unlockQrToken: TOKEN_B });
      expect(missions[3].solveQrToken).toMatch(/^[A-Z2-7]{16}$/);
      expect(missions[3].solveQrToken).not.toBe(TOKEN_A);
      expect(missions[3].unlockQrToken).toMatch(/^[A-Z2-7]{16}$/);
      expect(saved.hints).toEqual([
        { id: "first", text: "Sous le tapis", hasImage: false, missionId: "safe", trigger: { type: "AFTER_PLAY", minutes: 10 } },
        { id: "map", text: "", hasImage: true, missionId: null, trigger: { type: "AFTER_MISSION", missionId: "safe" } },
        { id: "lost", text: "Une photo", hasImage: true, missionId: null, trigger: null },
      ]);
    });

    test("an imported scenario is refused whole for a circle, a hint of no mission, an id twice or too many hints", async () => {
      // Given
      const owner = await user();
      const base = imported();
      const missions = base.missions as Array<Record<string, unknown>>;

      // When
      const circle = await failureOf(owner.call("importScenario", imported({
        missions: [missions[0], { ...missions[1], trigger: { type: "AFTER_MISSION", missionId: "door" } }],
        hints: [],
      })));
      const noMission = await failureOf(owner.call("importScenario", imported({ hints: [{ id: "first", text: "Ici", missionId: "gone" }] })));
      const twice = await failureOf(owner.call("importScenario", imported({ missions: [missions[1], missions[1]], hints: [] })));
      const tooMany = await failureOf(owner.call("importScenario", imported({
        hints: Array.from({ length: 21 }, (_, index) => ({ id: `h${index}`, text: "Ici" })),
      })));

      // Then
      expect(circle).toEqual({ code: "functions/invalid-argument", reason: "MISSION_INVALID" });
      expect(noMission).toEqual({ code: "functions/invalid-argument", reason: "HINT_INVALID" });
      expect(twice).toEqual({ code: "functions/invalid-argument", reason: "SCENARIO_INVALID" });
      expect(tooMany).toEqual({ code: "functions/resource-exhausted", reason: "TOO_MANY_HINTS" });
      expect((await scenario("imported").get()).exists).toBe(false);
    });

    test("the import ends with the images sent, and drops a hint whose image never came", async () => {
      // Given
      const owner = await user();
      await owner.call("importScenario", imported());
      await adminBucket().file("scenarios/imported/hints/map.jpg").save(Buffer.from([0xff, 0xd8, 0xff, 0xd9]), { contentType: "image/jpeg" });

      // When
      const result = await owner.call<{ missingHintIds: string[] }>("completeScenarioImport", { scenarioId: "imported" });
      const again = await owner.call<{ missingHintIds: string[] }>("completeScenarioImport", { scenarioId: "imported" });

      // Then
      expect(result.missingHintIds).toEqual(["lost"]);
      expect(again.missingHintIds).toEqual([]);
      const saved = (await scenario("imported").get()).data()!;
      expect((saved.hints as Array<{ id: string }>).map((hint) => hint.id)).toEqual(["first", "map"]);
      expect(saved.pendingHintImages).toEqual([]);
    });

    test("nobody imports over the scenario of another user, and a game is made from an imported scenario", async () => {
      // Given
      const owner = await user();
      const other = await user();
      await owner.call("importScenario", imported({ hints: [] }));

      // When
      const over = await failureOf(other.call("importScenario", imported({ hints: [] })));
      const created = await owner.call<Created>("createGame", { title: "Le manoir", durationMinutes: 120, scenarioId: "imported" });

      // Then
      expect(over).toEqual({ code: "functions/not-found", reason: "SCENARIO_NOT_FOUND" });
      const copied = await game(created.gameId).collection("masterMissions").orderBy("createdAt").get();
      expect(copied.docs.map((document) => document.id)).toEqual(["door", "safe", "poster", "attic"]);
      expect(copied.docs[2].data()).toMatchObject({ solveQrToken: TOKEN_A, unlockQrToken: TOKEN_B });
    });
  });
});
