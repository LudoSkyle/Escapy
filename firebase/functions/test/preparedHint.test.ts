import { signInAnonymously } from "firebase/auth";
import { getBytes, ref, uploadBytes } from "firebase/storage";
import { afterEach, beforeEach, describe, expect, test } from "vitest";
import { SCENARIO_HINTS_LIMIT } from "../src/scenario/scenario";
import { adminBucket, adminFirestore, clearEmulators, failureOf, newClient, TestClient } from "./support/emulators";

interface Created {
  gameId: string;
  joinCode: string;
}

const SCENARIO = { title: "Le manoir", durationMinutes: 45, intro: "" };
const JPEG = { contentType: "image/jpeg" };
const image = new Uint8Array([0xff, 0xd8, 0xff, 0xd9]);

describe("prepared hints", () => {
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

  async function fileExists(path: string) {
    const [exists] = await adminBucket().file(path).exists();
    return exists;
  }

  async function eventually<T>(read: () => Promise<T>, done: (value: T) => boolean): Promise<T> {
    const deadline = Date.now() + 10_000;
    for (;;) {
      const value = await read();
      if (done(value) || Date.now() > deadline) return value;
      await new Promise((resolve) => setTimeout(resolve, 200));
    }
  }

  /** A scenario of [owner] with a text hint and an image hint, in this order. */
  async function scenarioWithHints(owner: TestClient & { uid: string }) {
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO });
    await owner.call("saveScenarioHint", { scenarioId: "manor", hintId: "carpet", text: "Sous le tapis", hasImage: false });
    await owner.call("reserveScenarioHintImage", { scenarioId: "manor", hintId: "photo" });
    await uploadBytes(ref(owner.storage, "scenarios/manor/hints/photo.jpg"), image, JPEG);
    await owner.call("saveScenarioHint", { scenarioId: "manor", hintId: "photo", text: "", hasImage: true });
  }

  beforeEach(async () => {
    await clearEmulators();
    clients = [];
  });

  afterEach(async () => {
    await Promise.all(clients.map((client) => client.close()));
  });

  test("a scenario prepares text and image hints in their order, its images reserved and sent once", async () => {
    // Given
    const owner = await user();

    // When
    await scenarioWithHints(owner);
    await owner.call("saveScenarioHint", { scenarioId: "manor", hintId: "carpet", text: "Sous le tapis rouge", hasImage: false });
    const notReserved = await failureOf(owner.call("saveScenarioHint", { scenarioId: "manor", hintId: "other", text: "", hasImage: true }));

    // Then
    const data = (await scenario("manor").get()).data()!;
    expect(data.hints).toEqual([
      { id: "carpet", text: "Sous le tapis rouge", hasImage: false },
      { id: "photo", text: "", hasImage: true },
    ]);
    expect(data.pendingHintImages).toEqual([]);
    expect(notReserved).toEqual({ code: "functions/failed-precondition", reason: "HINT_IMAGE_MISSING" });
  });

  test("a scenario prepares 20 hints at most, reserved images included, and a hint removed takes its image", async () => {
    // Given
    const owner = await user();
    await scenarioWithHints(owner);
    for (let index = 2; index < SCENARIO_HINTS_LIMIT - 1; index++) {
      await owner.call("saveScenarioHint", { scenarioId: "manor", hintId: `h${index}`, text: "Indice", hasImage: false });
    }
    await owner.call("reserveScenarioHintImage", { scenarioId: "manor", hintId: "last" });

    // When
    const tooMany = await failureOf(owner.call("saveScenarioHint", { scenarioId: "manor", hintId: "more", text: "Encore", hasImage: false }));
    await owner.call("deleteScenarioHint", { scenarioId: "manor", hintId: "photo" });
    await owner.call("deleteScenarioHint", { scenarioId: "manor", hintId: "photo" });

    // Then
    expect(tooMany).toEqual({ code: "functions/resource-exhausted", reason: "TOO_MANY_HINTS" });
    expect(await fileExists("scenarios/manor/hints/photo.jpg")).toBe(false);
    expect(((await scenario("manor").get()).data()!.hints as Array<{ id: string }>).some((hint) => hint.id === "photo")).toBe(false);
  });

  test("a game made from a scenario sends its hints in one gesture, once, and its image reads only once sent", async () => {
    // Given
    const owner = await user();
    const player = await user();
    await scenarioWithHints(owner);
    const created = await owner.call<Created>("createGame", { title: "Le manoir", durationMinutes: 45, scenarioId: "manor" });
    await player.call("joinGame", { code: created.joinCode });
    const gameId = created.gameId;
    // The scenario can go: the game keeps its copy
    await owner.call("deleteScenario", { scenarioId: "manor" });
    const scenarioFilesGone = await eventually(() => fileExists("scenarios/manor/hints/photo.jpg"), (exists) => !exists);
    const notStarted = await failureOf(owner.call("sendPreparedHint", { gameId, hintId: "photo" }));
    await owner.call("startGame", { gameId });
    const readBeforeSent = getBytes(ref(player.storage, `games/${gameId}/hints/photo.jpg`));
    await expect(readBeforeSent).rejects.toThrow();

    // When
    const byPlayer = await failureOf(player.call("sendPreparedHint", { gameId, hintId: "photo" }));
    const unknown = await failureOf(owner.call("sendPreparedHint", { gameId, hintId: "nothing" }));
    await owner.call("sendPreparedHint", { gameId, hintId: "photo" });
    await owner.call("sendPreparedHint", { gameId, hintId: "photo" });

    // Then
    expect(scenarioFilesGone).toBe(false);
    expect(notStarted).toEqual({ code: "functions/failed-precondition", reason: "GAME_NOT_STARTED" });
    expect(byPlayer).toEqual({ code: "functions/permission-denied", reason: "NOT_GAME_MASTER" });
    expect(unknown).toEqual({ code: "functions/not-found", reason: "HINT_NOT_FOUND" });
    const game = adminFirestore().collection("games").doc(gameId);
    const prepared = await game.collection("preparedHints").orderBy("createdAt").get();
    expect(prepared.docs.map((document) => document.id)).toEqual(["carpet", "photo"]);
    expect(prepared.docs[0].data().sentAt).toBeNull();
    expect(prepared.docs[1].data().sentAt).not.toBeNull();
    expect((await game.collection("hints").doc("photo").get()).data()).toMatchObject({ type: "IMAGE", imagePath: `games/${gameId}/hints/photo.jpg` });
    expect((await game.get()).data()!.hintCount).toBe(1);
    expect(await getBytes(ref(player.storage, `games/${gameId}/hints/photo.jpg`))).toBeInstanceOf(ArrayBuffer);
  });
});
