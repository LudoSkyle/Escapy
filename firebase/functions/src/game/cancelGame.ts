import { Action } from "../core/actions";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { db, GAMES } from "../core/firestore";
import { validateGameId } from "./game";
import { deleteGame, removeFromHistory } from "./gameData";

/**
 * Deletes a game for everyone, for its game master only, and frees its code. A finished game is only
 * taken out of their history, kept for the others (ADR-0008). Safe to call again: a game already
 * deleted is no error.
 */
export const cancelGame: Action = async (request): Promise<{ cancelled: true }> => {
  const uid = requireUid(request);
  const game = db().collection(GAMES).doc(validateGameId(requestData(request).gameId));

  const snapshot = await game.get();
  if (!snapshot.exists) {
    return { cancelled: true };
  }
  if (snapshot.data()!.masterId !== uid) {
    throw failure("permission-denied", "NOT_GAME_MASTER", "Only the game master cancels the game");
  }
  if (snapshot.data()!.status === "FINISHED") {
    await removeFromHistory(game, uid);
  } else {
    await deleteGame(game);
  }

  return { cancelled: true };
};
