import { DocumentData, DocumentReference, FieldValue, Transaction } from "firebase-admin/firestore";
import { failure } from "../core/errors";
import { db, GAMES, isNotFound, JOIN_CODES, PLAYERS, USER_GAMES, USERS } from "../core/firestore";
import { bucket } from "../core/storage";
import { GameMember, HEAVY_DATA_EXPIRES_AT } from "./game";
import { gameFilesPrefix, HINTS, PENDING_HINT_IMAGES, PREPARED_HINTS } from "./hint";

/** Where a game keeps what no client reads: the players its game master excluded. */
export function accessOf(game: DocumentReference): DocumentReference {
  return game.collection("private").doc("access");
}

/**
 * What a game created from a scenario keeps for its start, read by no client: the intro, which the
 * players read once the game starts, not in the waiting room.
 */
export function setupOf(game: DocumentReference): DocumentReference {
  return game.collection("private").doc("setup");
}

/**
 * What the story of a game created from a scenario tells at its end (games/{gameId}/story/epilogue):
 * the epilogue of a victory (`won`) and of a defeat (`lost`). Its game master reads it at any time,
 * its players once the game is over, as the rules allow: no function has to copy it at the end.
 */
export function epilogueOf(game: DocumentReference): DocumentReference {
  return game.collection("story").doc("epilogue");
}

/**
 * The entry of a game in the list of a user (users/{uid}/games/{gameId}): what their home screen
 * shows, from documents they always read. A list made by a query on the games would keep a game the
 * user lost access to, which the Android SDK leaves in its cache (see docs/Backend/README.md).
 */
export function userGameOf(uid: string, gameId: string): DocumentReference {
  return db().collection(USERS).doc(uid).collection(USER_GAMES).doc(gameId);
}

/**
 * The entry of a game for one of its members, from the game as stored, with [playerCount] players:
 * the home screen shows how many, kept up to date by whoever changes the count.
 */
export function userGameData(game: DocumentData, isMaster: boolean, playerCount: number): DocumentData {
  return {
    title: game.title,
    isMaster,
    master: game.master,
    status: game.status,
    durationMinutes: game.durationMinutes,
    playerCount,
    createdAt: game.createdAt,
  };
}

/** Writes the count of players into the entry of each of [memberIds]. */
export function setEntriesPlayerCount(
  transaction: Transaction,
  gameId: string,
  memberIds: string[],
  playerCount: number,
): void {
  for (const memberId of memberIds) {
    transaction.set(userGameOf(memberId, gameId), { playerCount }, { merge: true });
  }
}

/** The name and avatar of a user, copied into the games they join. */
export async function readMember(uid: string, transaction?: Transaction): Promise<GameMember> {
  const reference = db().collection(USERS).doc(uid);
  const snapshot = transaction ? await transaction.get(reference) : await reference.get();
  if (!snapshot.exists) {
    throw failure("not-found", "PROFILE_NOT_FOUND", "Call ensureProfile first");
  }
  const data = snapshot.data()!;
  return { username: data.username, avatarId: data.avatarId };
}

/**
 * Takes a player out of a game, in a transaction that already read the game ([data]): their
 * document, their entry, their place in memberIds, and the count, in the entries of the others too.
 * Nothing happens to a user who is not in the game.
 */
export function removePlayer(
  transaction: Transaction,
  game: DocumentReference,
  data: DocumentData,
  playerId: string,
): void {
  const memberIds = data.memberIds as string[];
  if (!memberIds.includes(playerId)) {
    return;
  }
  transaction.delete(game.collection(PLAYERS).doc(playerId));
  transaction.delete(userGameOf(playerId, game.id));
  setEntriesPlayerCount(
    transaction,
    game.id,
    memberIds.filter((memberId) => memberId !== playerId),
    Math.max(0, (data.playerCount as number) - 1),
  );
  transaction.update(game, {
    memberIds: FieldValue.arrayRemove(playerId),
    playerCount: FieldValue.increment(-1),
    updatedAt: FieldValue.serverTimestamp(),
  });
}

/**
 * Deletes a game, its code, its entries in the lists of its members, then its subcollections and its
 * files. Safe to
 * run again. One transaction for the game and what points to it: a player joining meanwhile is either
 * among the members whose entry goes, or finds no game.
 */
export async function deleteGame(game: DocumentReference): Promise<void> {
  await db().runTransaction(async (transaction) => {
    const snapshot = await transaction.get(game);
    if (!snapshot.exists) {
      return;
    }
    const data = snapshot.data()!;
    const code = await transaction.get(db().collection(JOIN_CODES).doc(data.joinCode as string));
    // A finished game frees its code: another game may have it since
    if (code.exists && code.data()!.gameId === game.id) {
      transaction.delete(code.ref);
    }
    for (const memberId of data.memberIds as string[]) {
      transaction.delete(userGameOf(memberId, game.id));
    }
    transaction.delete(game);
  });
  // The players and the excluded players, once nothing reaches them any more; then the images of its
  // hints, which no Firestore deletion reaches. Run again, both go on where they stopped
  await db().recursiveDelete(game);
  await bucket().deleteFiles({ prefix: gameFilesPrefix(game.id) });
}

/**
 * Takes away from a finished game what weighs, once its end screen no longer needs it (ADR-0008): its
 * hints and their images, its prepared hints, what prepared it, and its code, free for another game.
 * Keeps its history: the chat, the journal, the missions, who played and the story. Safe to run
 * again: the due date goes last, so a run that stops is taken up by the next.
 */
export async function trimGame(game: DocumentReference): Promise<void> {
  await db().recursiveDelete(game.collection(HINTS));
  await db().recursiveDelete(game.collection(PREPARED_HINTS));
  await db().recursiveDelete(game.collection("private"));
  await bucket().deleteFiles({ prefix: gameFilesPrefix(game.id) });
  await db().runTransaction(async (transaction) => {
    const snapshot = await transaction.get(game);
    if (!snapshot.exists) return;
    const code = await transaction.get(db().collection(JOIN_CODES).doc(snapshot.data()!.joinCode as string));
    if (code.exists && code.data()!.gameId === game.id) {
      transaction.delete(code.ref);
    }
    transaction.update(game, { [HEAVY_DATA_EXPIRES_AT]: FieldValue.delete(), [PENDING_HINT_IMAGES]: FieldValue.delete() });
  });
}

/**
 * Takes a finished game out of the history of [uid], and only theirs (ADR-0008): their entry and
 * their place in memberIds go, what they wrote and their player document stay for the others. The
 * game is deleted once nobody keeps it. Nothing happens to a user who is not in the game.
 */
export async function removeFromHistory(game: DocumentReference, uid: string): Promise<void> {
  const isLeftToNobody = await db().runTransaction(async (transaction) => {
    const snapshot = await transaction.get(game);
    if (!snapshot.exists) return false;
    const memberIds = snapshot.data()!.memberIds as string[];
    if (!memberIds.includes(uid)) return false;
    transaction.delete(userGameOf(uid, game.id));
    transaction.update(game, { memberIds: FieldValue.arrayRemove(uid) });
    return memberIds.length === 1;
  });
  if (isLeftToNobody) {
    await deleteGame(game);
  }
}

/**
 * Takes a user out of every game, before their account is deleted: the games they run are deleted
 * for everyone, they leave the others.
 */
export async function removeUserFromGames(uid: string): Promise<void> {
  const games = await db().collection(GAMES).where("memberIds", "array-contains", uid).get();
  for (const game of games.docs) {
    if (game.data().masterId === uid) {
      await deleteGame(game.ref);
    } else {
      await db().runTransaction(async (transaction) => {
        const current = await transaction.get(game.ref);
        if (current.exists) {
          removePlayer(transaction, game.ref, current.data()!, uid);
        }
      });
    }
  }
}

/**
 * Copies a changed name or avatar into every game of the user, where the others see it: the game and
 * the entries of its members for a game master, their player document for a player.
 */
export async function copyMemberToGames(uid: string, member: GameMember): Promise<void> {
  const games = await db().collection(GAMES).where("memberIds", "array-contains", uid).get();
  for (const game of games.docs) {
    const data = game.data();
    const targets: [DocumentReference, DocumentData][] = data.masterId === uid
      ? [
        [game.ref, { master: member }],
        ...(data.memberIds as string[]).map((memberId): [DocumentReference, DocumentData] => [
          userGameOf(memberId, game.id),
          { master: member },
        ]),
      ]
      : [[game.ref.collection(PLAYERS).doc(uid), { ...member }]];
    for (const [target, change] of targets) {
      await updateIfExists(target, change);
    }
  }
}

// update(), not set(): a game deleted or left meanwhile must not come back
async function updateIfExists(target: DocumentReference, change: DocumentData): Promise<void> {
  try {
    await target.update(change);
  } catch (error) {
    if (!isNotFound(error)) {
      throw error;
    }
  }
}
