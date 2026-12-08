import { Action } from "../core/actions";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { db, GAMES } from "../core/firestore";
import { validateGameId } from "./game";
import { removeFromHistory, removePlayer } from "./gameData";

/**
 * Takes the user who calls out of a game they play. A finished game is only taken out of their
 * history, where the others still see them (ADR-0008). Safe to call again: a game deleted or already
 * left is no error. The game master cancels their game instead.
 */
export const leaveGame: Action = async (request): Promise<{ left: true }> => {
  const uid = requireUid(request);
  const game = db().collection(GAMES).doc(validateGameId(requestData(request).gameId));

  const isFinished = await db().runTransaction(async (transaction) => {
    const snapshot = await transaction.get(game);
    if (!snapshot.exists) {
      return false;
    }
    const data = snapshot.data()!;
    if (data.masterId === uid) {
      throw failure("failed-precondition", "GAME_MASTER_CANNOT_LEAVE", "The game master cancels the game instead");
    }
    if (data.status === "FINISHED") {
      return true;
    }
    removePlayer(transaction, game, data, uid);
    return false;
  });
  if (isFinished) {
    await removeFromHistory(game, uid);
  }

  return { left: true };
};
