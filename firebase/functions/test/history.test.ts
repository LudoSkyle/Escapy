import { signInAnonymously } from "firebase/auth";
import { Timestamp } from "firebase-admin/firestore";
import { afterEach, beforeEach, describe, expect, test } from "vitest";
import {
  deleteGamesFinishedBefore,
  settleGamesIdleSince,
  trimGamesDueBefore,
} from "../src/game/deleteStaleGames";
import { FINISHED_GAME_DAYS, HEAVY_DATA_HOURS } from "../src/game/game";
import { anonymousIdOf, DELETED_MEMBER } from "../src/game/gameData";
import { adminBucket, adminFirestore, clearEmulators, newClient, TestClient } from "./support/emulators";

interface Created {
  gameId: string;
  joinCode: string;
}

const NEW_GAME = { title: "Le manoir", durationMinutes: 60 };
const HOUR_MS = 60 * 60 * 1000;
const DAY_MS = 24 * HOUR_MS;

function game(gameId: string) {
  return adminFirestore().collection("games").doc(gameId);
}

async function stored(gameId: string) {
  return (await game(gameId).get()).data();
}

async function userGame(uid: string, gameId: string) {
  return (await adminFirestore().collection("users").doc(uid).collection("games").doc(gameId).get()).data();
}

async function joinCode(code: string) {
  return (await adminFirestore().collection("joinCodes").doc(code).get()).data();
}

describe("the history of a finished game", () => {
  let clients: TestClient[] = [];

  async function user() {
    const client = newClient();
    const { user: signedIn } = await signInAnonymously(client.auth);
    await client.call("ensureProfile");
    clients.push(client);
    return Object.assign(client, { uid: signedIn.uid });
  }

  /** A game with one player, started by its game master, then ended by them when [isEnded]. */
  async function playedGame(isEnded = true) {
    const master = await user();
    const player = await user();
    const created = await master.call<Created>("createGame", NEW_GAME);
    await player.call("joinGame", { code: created.joinCode });
    await master.call("startGame", { gameId: created.gameId });
    if (isEnded) {
      await master.call("endGame", { gameId: created.gameId, result: "WON" });
    }
    return { master, player, ...created };
  }

  beforeEach(async () => {
    await clearEmulators();
    clients = [];
    // The sweeps run here, on the Admin SDK of the tests
    adminFirestore();
  });

  afterEach(async () => {
    await Promise.all(clients.map((client) => client.close()));
  });

  test("an ended game keeps who played, and its result shows in the history of each member", async () => {
    // Given
    const before = Date.now();

    // When
    const { master, player, gameId } = await playedGame();

    // Then
    const data = (await stored(gameId))!;
    expect(data.participantIds).toEqual([master.uid, player.uid]);
    expect((data.heavyDataExpiresAt as Timestamp).toMillis()).toBeGreaterThanOrEqual(before + HEAVY_DATA_HOURS * HOUR_MS);
    for (const uid of [master.uid, player.uid]) {
      const entry = (await userGame(uid, gameId))!;
      expect(entry.status).toBe("FINISHED");
      expect(entry.result).toBe("WON");
      expect(entry.finishedAt).toBeInstanceOf(Timestamp);
    }
  });

  test("a game left running is finished on time and kept, a game left paused is deleted", async () => {
    // Given
    const running = await playedGame(false);
    const paused = await playedGame(false);
    await paused.master.call("pauseGame", { gameId: paused.gameId });
    const recent = await playedGame(false);
    const longAgo = Timestamp.fromMillis(Date.now() - 25 * HOUR_MS);
    await game(running.gameId).update({ updatedAt: longAgo, endsAt: longAgo });
    await game(paused.gameId).update({ updatedAt: longAgo });

    // When
    const settled = await settleGamesIdleSince(Timestamp.fromMillis(Date.now() - 24 * HOUR_MS));

    // Then
    expect(settled).toBe(2);
    expect((await stored(running.gameId))!.status).toBe("FINISHED");
    expect((await stored(running.gameId))!.result).toBe("TIME_UP");
    expect((await userGame(running.player.uid, running.gameId))!.result).toBe("TIME_UP");
    expect(await stored(paused.gameId)).toBeUndefined();
    expect((await stored(recent.gameId))!.status).toBe("RUNNING");
  });

  test("a finished game idle for a day is kept", async () => {
    // Given
    const { gameId } = await playedGame();
    await game(gameId).update({ updatedAt: Timestamp.fromMillis(Date.now() - 25 * HOUR_MS) });

    // When
    await settleGamesIdleSince(Timestamp.fromMillis(Date.now() - 24 * HOUR_MS));

    // Then
    expect((await stored(gameId))!.status).toBe("FINISHED");
  });

  test("a finished game loses what weighs once its end screen is past and keeps its history", async () => {
    // Given
    const { master, player, gameId, joinCode: code } = await playedGame();
    const kept = await playedGame();
    const reference = game(gameId);
    await reference.collection("hints").doc("hint1").set({ type: "IMAGE", text: "", imagePath: `games/${gameId}/hints/hint1.jpg` });
    await adminBucket().file(`games/${gameId}/hints/hint1.jpg`).save(Buffer.from("image"));
    await reference.collection("preparedHints").doc("prepared1").set({ text: "Sous le tapis" });
    await reference.collection("private").doc("setup").set({ intro: "Minuit sonne." });
    await reference.collection("messages").doc("message1").set({ authorId: player.uid, text: "Trouvé !" });
    await reference.collection("events").doc("event1").set({ type: "SOLVED" });
    await reference.collection("masterMissions").doc("mission1").set({ title: "La clé" });
    await reference.update({ heavyDataExpiresAt: Timestamp.fromMillis(Date.now() - 1000) });

    // When
    const trimmed = await trimGamesDueBefore(Timestamp.now());

    // Then
    expect(trimmed).toBe(1);
    expect((await reference.collection("hints").get()).empty).toBe(true);
    expect((await reference.collection("preparedHints").get()).empty).toBe(true);
    expect((await reference.collection("private").get()).empty).toBe(true);
    expect((await adminBucket().getFiles({ prefix: `games/${gameId}/` }))[0]).toEqual([]);
    expect(await joinCode(code)).toBeUndefined();
    expect((await reference.collection("messages").get()).size).toBe(1);
    expect((await reference.collection("events").get()).size).toBe(1);
    expect((await reference.collection("masterMissions").get()).size).toBe(1);
    expect((await reference.collection("players").doc(player.uid).get()).exists).toBe(true);
    const data = (await stored(gameId))!;
    expect(data.heavyDataExpiresAt).toBeUndefined();
    expect(data.memberIds).toEqual([master.uid, player.uid]);
    expect((await stored(kept.gameId))!.heavyDataExpiresAt).toBeDefined();
  });

  test("a game finished a year ago is deleted without the code another game took since", async () => {
    // Given
    const old = await playedGame();
    const recent = await playedGame();
    await game(old.gameId).update({ finishedAt: Timestamp.fromMillis(Date.now() - (FINISHED_GAME_DAYS + 1) * DAY_MS) });
    await adminFirestore().collection("joinCodes").doc(old.joinCode).set({ gameId: "another" });

    // When
    const deleted = await deleteGamesFinishedBefore(Timestamp.fromMillis(Date.now() - FINISHED_GAME_DAYS * DAY_MS));

    // Then
    expect(deleted).toBe(1);
    expect(await stored(old.gameId)).toBeUndefined();
    expect(await userGame(old.player.uid, old.gameId)).toBeUndefined();
    expect(await joinCode(old.joinCode)).toEqual({ gameId: "another" });
    expect(await stored(recent.gameId)).toBeDefined();
  });

  test("the game master takes a finished game out of their history only, and it goes once nobody keeps it", async () => {
    // Given
    const { master, player, gameId } = await playedGame();

    // When
    await master.call("cancelGame", { gameId });
    const afterMaster = await stored(gameId);
    await player.call("leaveGame", { gameId });

    // Then
    expect(afterMaster!.memberIds).toEqual([player.uid]);
    expect(afterMaster!.participantIds).toEqual([master.uid, player.uid]);
    expect(await userGame(master.uid, gameId)).toBeUndefined();
    expect(await stored(gameId)).toBeUndefined();
  });

  test("a player takes a finished game out of their history and still shows among who played", async () => {
    // Given
    const { master, player, gameId } = await playedGame();

    // When
    await player.call("leaveGame", { gameId });

    // Then
    const data = (await stored(gameId))!;
    expect(data.memberIds).toEqual([master.uid]);
    expect(data.playerCount).toBe(1);
    expect((await game(gameId).collection("players").doc(player.uid).get()).exists).toBe(true);
    expect(await userGame(player.uid, gameId)).toBeUndefined();
    expect(await userGame(master.uid, gameId)).toBeDefined();
  });

  describe("once an account is deleted", () => {
    test("a player is anonymized wherever the game copied them, the same everywhere", async () => {
      // Given
      const { master, player, gameId } = await playedGame();
      const reference = game(gameId);
      const solver = { userId: player.uid, username: "Joueuse" };
      await reference.collection("messages").doc("byPlayer").set({ authorId: player.uid, author: { username: "Joueuse", avatarId: 4 }, text: "Trouvé !" });
      await reference.collection("messages").doc("byMaster").set({ authorId: master.uid, author: { username: "Maître", avatarId: 2 }, text: "Bravo" });
      await reference.collection("events").doc("answer").set({ type: "ANSWER", user: solver, answer: "1234" });
      await reference.collection("masterMissions").doc("key").set({ title: "La clé", solvedBy: solver });
      await reference.collection("missions").doc("key").set({ title: "La clé", solvedBy: solver });

      // When
      await player.call("deleteAccount");

      // Then
      const anonymousId = anonymousIdOf(gameId, player.uid);
      const anonymousUser = { userId: anonymousId, username: "" };
      expect((await reference.collection("messages").doc("byPlayer").get()).data()).toMatchObject({ authorId: anonymousId, author: DELETED_MEMBER, text: "Trouvé !" });
      expect((await reference.collection("messages").doc("byMaster").get()).data()!.authorId).toBe(master.uid);
      expect((await reference.collection("events").doc("answer").get()).data()!.user).toEqual(anonymousUser);
      expect((await reference.collection("masterMissions").doc("key").get()).data()!.solvedBy).toEqual(anonymousUser);
      expect((await reference.collection("missions").doc("key").get()).data()!.solvedBy).toEqual(anonymousUser);
      expect((await reference.collection("players").doc(player.uid).get()).exists).toBe(false);
      expect((await reference.collection("players").doc(anonymousId).get()).data()).toMatchObject(DELETED_MEMBER);
      const data = (await stored(gameId))!;
      expect(data.memberIds).toEqual([master.uid]);
      expect(data.participantIds).toEqual([master.uid, anonymousId]);
      expect(JSON.stringify(data)).not.toContain(player.uid);
    });

    test("a game master is anonymized as the game master, for the players too", async () => {
      // Given
      const { master, player, gameId } = await playedGame();
      await game(gameId).collection("messages").doc("byMaster").set({ authorId: master.uid, author: { username: "Maître", avatarId: 2 }, text: "Bravo" });

      // When
      await master.call("deleteAccount");

      // Then
      const anonymousId = anonymousIdOf(gameId, master.uid);
      const data = (await stored(gameId))!;
      expect(data.masterId).toBe(anonymousId);
      expect(data.master).toEqual(DELETED_MEMBER);
      expect(data.memberIds).toEqual([player.uid]);
      expect((await game(gameId).collection("messages").doc("byMaster").get()).data()!.authorId).toBe(anonymousId);
      expect((await userGame(player.uid, gameId))!.master).toEqual(DELETED_MEMBER);
    });

    test("a player who left a game before its end is anonymized in what they wrote", async () => {
      // Given
      const { player, gameId } = await playedGame(false);
      await game(gameId).collection("messages").doc("byPlayer").set({ authorId: player.uid, author: { username: "Joueuse", avatarId: 4 }, text: "Je dois partir" });
      await player.call("leaveGame", { gameId });

      // When
      await player.call("deleteAccount");

      // Then
      expect((await game(gameId).collection("messages").doc("byPlayer").get()).data()!.authorId).toBe(anonymousIdOf(gameId, player.uid));
      expect((await stored(gameId))!.status).toBe("RUNNING");
    });

    test("a finished game nobody keeps any more goes with the last account", async () => {
      // Given
      const { master, player, gameId } = await playedGame();
      await master.call("cancelGame", { gameId });

      // When
      await player.call("deleteAccount");

      // Then
      expect(await stored(gameId)).toBeUndefined();
    });
  });
});
