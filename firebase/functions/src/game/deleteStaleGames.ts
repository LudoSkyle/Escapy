import { DocumentReference, QuerySnapshot, Timestamp } from "firebase-admin/firestore";
import { logger } from "firebase-functions/v2";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { db, GAMES } from "../core/firestore";
import { FINISHED_GAME_DAYS, HEAVY_DATA_EXPIRES_AT, STALE_GAME_HOURS } from "./game";
import { deleteGame, trimGame } from "./gameData";
import { finish } from "./timer";

/** The games one run handles at most, for each of its steps: the next run takes the rest. */
const BATCH_SIZE = 100;

const HOUR_MS = 60 * 60 * 1000;
const DAY_MS = 24 * HOUR_MS;

/** Runs [step] on each game, one failing left for the next run without stopping the others. */
async function eachGame(games: QuerySnapshot, what: string, step: (game: DocumentReference) => Promise<void>): Promise<void> {
  for (const game of games.docs) {
    try {
      await step(game.ref);
    } catch (error) {
      logger.error(`A game could not be ${what}`, { gameId: game.id, error });
    }
  }
}

/**
 * Deletes the waiting games nobody started, created before [before], with their codes. Returns how
 * many were deleted.
 */
export async function deleteGamesWaitingSince(before: Timestamp): Promise<number> {
  const stale = await db()
    .collection(GAMES)
    .where("status", "==", "WAITING")
    .where("createdAt", "<", before)
    .limit(BATCH_SIZE)
    .get();
  await eachGame(stale, "deleted", deleteGame);
  return stale.size;
}

/**
 * Settles the started games left untouched since [before], whose longest timer is far shorter: a game
 * left running is finished on time, and kept in the history of its members; a game left paused is
 * deleted. Returns how many were settled.
 */
export async function settleGamesIdleSince(before: Timestamp): Promise<number> {
  const stale = await db()
    .collection(GAMES)
    .where("status", "in", ["RUNNING", "PAUSED"])
    .where("updatedAt", "<", before)
    .limit(BATCH_SIZE)
    .get();
  await eachGame(stale, "settled", async (game) => {
    const isPaused = await db().runTransaction(async (transaction) => {
      const snapshot = await transaction.get(game);
      const data = snapshot.data();
      // Read again: the game may have moved on since the query
      if (!data || (data.updatedAt as Timestamp).toMillis() >= before.toMillis()) return false;
      if (data.status === "RUNNING") {
        finish(transaction, game, data, "TIME_UP", Date.now());
        return false;
      }
      return data.status === "PAUSED";
    });
    if (isPaused) {
      await deleteGame(game);
    }
  });
  return stale.size;
}

/**
 * Takes away what weighs from the finished games whose end screen no longer needs it at [now].
 * Returns how many were trimmed.
 */
export async function trimGamesDueBefore(now: Timestamp): Promise<number> {
  const due = await db().collection(GAMES).where(HEAVY_DATA_EXPIRES_AT, "<=", now).limit(BATCH_SIZE).get();
  await eachGame(due, "trimmed", trimGame);
  return due.size;
}

/** Deletes the games finished before [before]. Returns how many were deleted. */
export async function deleteGamesFinishedBefore(before: Timestamp): Promise<number> {
  // Only a finished game has finishedAt
  const old = await db().collection(GAMES).where("finishedAt", "<", before).limit(BATCH_SIZE).get();
  await eachGame(old, "deleted", deleteGame);
  return old.size;
}

export const deleteStaleGames = onSchedule({ schedule: "every 60 minutes", timeoutSeconds: 540 }, async () => {
  const nowMs = Date.now();
  const before = Timestamp.fromMillis(nowMs - STALE_GAME_HOURS * HOUR_MS);
  await deleteGamesWaitingSince(before);
  await settleGamesIdleSince(before);
  await trimGamesDueBefore(Timestamp.fromMillis(nowMs));
  await deleteGamesFinishedBefore(Timestamp.fromMillis(nowMs - FINISHED_GAME_DAYS * DAY_MS));
});
