import { logger } from "firebase-functions/v2";
import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { db, GAMES } from "../core/firestore";
import { validateGameId } from "./game";
import { preparedHintOf, validateHintId } from "./hint";
import { sendDueHints, TRIGGER_CANCELLED } from "./hintTrigger";
import { onGame } from "./timer";

/**
 * Cancels the sending on its own of a prepared hint of a game, for its game master, before or during
 * the game: the hint stays, sent by hand only. For good: a trigger cancelled never comes back. Safe to
 * call again; a hint already sent, or without trigger, is left as it is.
 */
export const cancelHintTrigger = onCall(async (request): Promise<{ hintId: string }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const gameId = validateGameId(data.gameId);
  const hintId = validateHintId(data.hintId);

  const outcome = await onGame(uid, gameId, true, async ({ transaction, game, data: current }) => {
    if (current.status === "FINISHED") return "FINISHED";
    const prepared = preparedHintOf(game, hintId);
    const snapshot = await transaction.get(prepared);
    const hint = snapshot.data();
    if (!hint) {
      throw failure("not-found", "HINT_NOT_FOUND", "No hint of this game is prepared with this id");
    }
    if (hint.sentAt == null && hint.trigger != null && hint[TRIGGER_CANCELLED] !== true) {
      transaction.update(prepared, { [TRIGGER_CANCELLED]: true });
    }
    return "CANCELLED";
  });

  if (outcome === "FINISHED") {
    throw failure("failed-precondition", "GAME_FINISHED", "The game is over");
  }
  // Tells again whether a hint may still go on its own, for the planned function; what fails here,
  // the planned function or the next call does again
  try {
    await sendDueHints(db().collection(GAMES).doc(gameId));
  } catch (error) {
    logger.warn("Failed to tell whether the hints of a game may still go", { gameId, error });
  }
  return { hintId };
});
