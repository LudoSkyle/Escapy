import { Timestamp } from "firebase-admin/firestore";
import { onDocumentCreated } from "firebase-functions/v2/firestore";
import { db, GAMES } from "../core/firestore";
import { Journal } from "./journal";
import { keywordFound } from "./mission";
import { MASTER_MISSIONS, readMissions, unlock } from "./missionData";
import { isTimeUp, playedMsAt } from "./timer";

/**
 * Unlocks the missions whose keyword a player just wrote in the chat, while the game runs: neither
 * the game master's messages nor a paused game unlock anything. The trigger runs a little after the
 * message: a message written in a pause, handled after the game went on, is older than the game's
 * `runningSince`, and one handled once the game is paused again is skipped too. Called again for the
 * same message (a trigger may run twice), it finds the missions already unlocked and does nothing.
 */
export const detectChatKeywords = onDocumentCreated("games/{gameId}/messages/{messageId}", async (event) => {
  const message = event.data?.data();
  if (typeof message?.text !== "string" || typeof message.authorId !== "string") return;
  const text = message.text;
  const game = db().collection(GAMES).doc(event.params.gameId);

  // Most messages hold no keyword: a transaction opens only for one that does
  const candidates = await game
    .collection(MASTER_MISSIONS)
    .where("trigger.type", "==", "CHAT_KEYWORD")
    .where("state", "==", "LOCKED")
    .get();
  if (!candidates.docs.some((mission) => keywordFound(text, mission.data().trigger.keywords) !== null)) return;

  await db().runTransaction(async (transaction) => {
    const snapshot = await transaction.get(game);
    const data = snapshot.data();
    const nowMs = Date.now();
    if (!data || data.status !== "RUNNING" || isTimeUp(data, nowMs) || data.masterId === message.authorId) return;
    const sentAt = message.sentAt as Timestamp | undefined;
    const runningSince = data.runningSince as Timestamp | undefined;
    if (!sentAt || !runningSince || sentAt.toMillis() < runningSince.toMillis()) return;

    const missions = await readMissions(transaction, game);
    const journal = new Journal(transaction, game, nowMs);
    const user = { userId: message.authorId as string, username: (message.author?.username as string | undefined) ?? "" };
    for (const mission of missions) {
      if (mission.data.state !== "LOCKED" || mission.data.trigger?.type !== "CHAT_KEYWORD") continue;
      const keyword = keywordFound(text, mission.data.trigger.keywords);
      if (keyword !== null) {
        unlock(transaction, game, mission, journal, { cause: "CHAT_KEYWORD", user, keyword }, playedMsAt(data, nowMs));
      }
    }
  });
});
