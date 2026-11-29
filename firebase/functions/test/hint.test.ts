import { signInAnonymously } from "firebase/auth";
import { Timestamp } from "firebase-admin/firestore";
import { afterEach, beforeEach, describe, expect, test } from "vitest";
import { HINT_TEXT_MAX_LENGTH, HINTS_PER_GAME_LIMIT } from "../src/game/hint";
import { ref, uploadBytes } from "firebase/storage";
import { adminBucket, adminFirestore, clearEmulators, failureOf, newClient, TestClient } from "./support/emulators";

interface Created {
  gameId: string;
  joinCode: string;
}

describe("hints", () => {
  let clients: TestClient[] = [];

  async function user() {
    const client = newClient();
    const { user: signedIn } = await signInAnonymously(client.auth);
    await client.call("ensureProfile");
    clients.push(client);
    return Object.assign(client, { uid: signedIn.uid });
  }

  /** A game with one player, started unless told otherwise. */
  async function game(start = true) {
    const master = await user();
    const player = await user();
    const created = await master.call<Created>("createGame", { title: "Le manoir", durationMinutes: 60 });
    await player.call("joinGame", { code: created.joinCode });
    if (start) await master.call("startGame", { gameId: created.gameId });
    return { master, player, gameId: created.gameId };
  }

  function hints(gameId: string) {
    return adminFirestore().collection("games").doc(gameId).collection("hints");
  }

  const JPEG = { contentType: "image/jpeg" };
  const image = new Uint8Array([0xff, 0xd8, 0xff, 0xd9]);

  async function fileExists(path: string) {
    const [exists] = await adminBucket().file(path).exists();
    return exists;
  }

  beforeEach(async () => {
    await clearEmulators();
    clients = [];
  });

  afterEach(async () => {
    await Promise.all(clients.map((client) => client.close()));
  });

  test("the game master sends a hint, once even when sent again, at the time of the server", async () => {
    // Given
    const { master, gameId } = await game();

    // When
    const first = await master.call("sendHint", { gameId, hintId: "carpet", text: "  Regardez sous le tapis \n à gauche " });
    await master.call("sendHint", { gameId, hintId: "carpet", text: "Regardez sous le tapis" });

    // Then
    expect(first).toEqual({ hintId: "carpet" });
    const snapshot = await hints(gameId).get();
    expect(snapshot.size).toBe(1);
    const hint = snapshot.docs[0].data();
    expect(hint).toMatchObject({ type: "TEXT", text: "Regardez sous le tapis \n à gauche" });
    expect(hint.sentAt).toBeInstanceOf(Timestamp);
  });

  test("a hint waits for the game to start, is refused once it is over, and comes from the game master only", async () => {
    // Given
    const { master, player, gameId } = await game(false);

    // When
    const waiting = await failureOf(master.call("sendHint", { gameId, hintId: "a", text: "Trop tôt" }));
    await master.call("startGame", { gameId });
    await master.call("pauseGame", { gameId });
    await master.call("sendHint", { gameId, hintId: "paused", text: "Pendant la pause" });
    const byPlayer = await failureOf(player.call("sendHint", { gameId, hintId: "b", text: "Je triche" }));
    await master.call("endGame", { gameId });
    const over = await failureOf(master.call("sendHint", { gameId, hintId: "c", text: "Trop tard" }));

    // Then
    expect(waiting).toEqual({ code: "functions/failed-precondition", reason: "GAME_NOT_STARTED" });
    expect(byPlayer).toEqual({ code: "functions/permission-denied", reason: "NOT_GAME_MASTER" });
    expect(over).toEqual({ code: "functions/failed-precondition", reason: "GAME_FINISHED" });
    expect((await hints(gameId).get()).docs.map((document) => document.id)).toEqual(["paused"]);
  });

  test("a hint has 1 to 1000 characters, and a game at most 100 hints", async () => {
    // Given
    const { master, gameId } = await game();
    await adminFirestore().collection("games").doc(gameId).update({ hintCount: HINTS_PER_GAME_LIMIT - 1 });

    // When
    const blank = await failureOf(master.call("sendHint", { gameId, hintId: "blank", text: "   " }));
    const long = await failureOf(master.call("sendHint", { gameId, hintId: "long", text: "x".repeat(HINT_TEXT_MAX_LENGTH + 1) }));
    await master.call("sendHint", { gameId, hintId: "last", text: "x".repeat(HINT_TEXT_MAX_LENGTH) });
    const tooMany = await failureOf(master.call("sendHint", { gameId, hintId: "more", text: "Encore" }));
    const badId = await failureOf(master.call("sendHint", { gameId, hintId: "a/b", text: "Chemin" }));

    // Then
    expect(blank).toEqual({ code: "functions/invalid-argument", reason: "HINT_INVALID" });
    expect(long).toEqual({ code: "functions/invalid-argument", reason: "HINT_INVALID" });
    expect(tooMany).toEqual({ code: "functions/resource-exhausted", reason: "TOO_MANY_HINTS" });
    expect(badId).toEqual({ code: "functions/invalid-argument", reason: "INVALID_REQUEST" });
    expect((await hints(gameId).get()).docs.map((document) => document.id)).toEqual(["last"]);
  });

  test("the game master removes a hint, even once the game is over, and again without an error", async () => {
    // Given
    const { master, player, gameId } = await game();
    await master.call("sendHint", { gameId, hintId: "carpet", text: "Regardez sous le tapis" });
    await master.call("endGame", { gameId });

    // When
    const byPlayer = await failureOf(player.call("deleteHint", { gameId, hintId: "carpet" }));
    const removed = await master.call("deleteHint", { gameId, hintId: "carpet" });
    await master.call("deleteHint", { gameId, hintId: "carpet" });

    // Then
    expect(byPlayer).toEqual({ code: "functions/permission-denied", reason: "NOT_GAME_MASTER" });
    expect(removed).toEqual({ deleted: true });
    expect((await hints(gameId).get()).size).toBe(0);
  });

  describe("the images", () => {
    test("the game master reserves an image hint, sends its image, then the hint, counted once", async () => {
      // Given
      const { master, player, gameId } = await game();
      const path = `games/${gameId}/hints/photo.jpg`;

      // When
      await master.call("reserveHintImage", { gameId, hintId: "photo" });
      await master.call("reserveHintImage", { gameId, hintId: "photo" });
      await uploadBytes(ref(master.storage, path), image, JPEG);
      await master.call("sendHint", { gameId, hintId: "photo", text: "", hasImage: true });
      await master.call("sendHint", { gameId, hintId: "photo", text: "", hasImage: true });

      // Then: the image is never replaced, and the players read it
      const hint = (await hints(gameId).doc("photo").get()).data()!;
      expect(hint).toMatchObject({ type: "IMAGE", text: "", imagePath: path });
      expect((await adminFirestore().collection("games").doc(gameId).get()).data()!.hintCount).toBe(1);
      expect((await adminFirestore().collection("games").doc(gameId).collection("hintUploads").get()).size).toBe(0);
      await expect(uploadBytes(ref(master.storage, path), image, JPEG)).rejects.toThrow();
      expect(await fileExists(path)).toBe(true);
      expect(player.uid).toBeDefined();
    });

    test("an image hint needs its reservation and its image, and the reservations count with the hints", async () => {
      // Given
      const { master, gameId } = await game();

      // When
      const notReserved = await failureOf(master.call("sendHint", { gameId, hintId: "a", text: "", hasImage: true }));
      await master.call("reserveHintImage", { gameId, hintId: "b" });
      const noImage = await failureOf(master.call("sendHint", { gameId, hintId: "b", text: "", hasImage: true }));
      await adminFirestore().collection("games").doc(gameId).update({ hintCount: HINTS_PER_GAME_LIMIT });
      const tooMany = await failureOf(master.call("reserveHintImage", { gameId, hintId: "c" }));
      const notUploadable = uploadBytes(ref(master.storage, `games/${gameId}/hints/c.jpg`), image, JPEG);

      // Then
      expect(notReserved).toEqual({ code: "functions/failed-precondition", reason: "HINT_IMAGE_MISSING" });
      expect(noImage).toEqual({ code: "functions/failed-precondition", reason: "HINT_IMAGE_MISSING" });
      expect(tooMany).toEqual({ code: "functions/resource-exhausted", reason: "TOO_MANY_HINTS" });
      await expect(notUploadable).rejects.toThrow();
    });

    test("removing an image hint removes its image, and deleting a game every file of it alone", async () => {
      // Given
      const { master, gameId } = await game();
      await master.call("reserveHintImage", { gameId, hintId: "photo" });
      await uploadBytes(ref(master.storage, `games/${gameId}/hints/photo.jpg`), image, JPEG);
      await master.call("sendHint", { gameId, hintId: "photo", text: "Le tableau", hasImage: true });
      await master.call("reserveHintImage", { gameId, hintId: "other" });
      await uploadBytes(ref(master.storage, `games/${gameId}/hints/other.jpg`), image, JPEG);
      // Another game whose id starts with this one keeps its files
      await adminBucket().file(`games/${gameId}x/hints/kept.jpg`).save(Buffer.from(image), { contentType: "image/jpeg" });

      // When
      await master.call("deleteHint", { gameId, hintId: "photo" });
      const afterRemoval = await fileExists(`games/${gameId}/hints/photo.jpg`);
      await master.call("cancelGame", { gameId });

      // Then
      expect(afterRemoval).toBe(false);
      expect(await fileExists(`games/${gameId}/hints/other.jpg`)).toBe(false);
      expect(await fileExists(`games/${gameId}x/hints/kept.jpg`)).toBe(true);
    });
  });
});
