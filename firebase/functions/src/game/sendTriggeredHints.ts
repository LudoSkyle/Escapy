import { logger } from "firebase-functions/v2";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { gamesWithPendingTriggers, sendDueHints } from "./hintTrigger";

/** The games read by one run at most: the next run takes the rest. */
const BATCH_SIZE = 200;

/**
 * Sends, every minute, the prepared hints whose trigger happened in the running games: what the app
 * of the game master did not send, asleep or closed. A game that fails leaves the others to go.
 */
export const sendTriggeredHints = onSchedule("every 1 minutes", async () => {
  const games = await gamesWithPendingTriggers(BATCH_SIZE);
  await Promise.all(
    games.map(async (game) => {
      try {
        await sendDueHints(game);
      } catch (error) {
        logger.warn("Failed to send the triggered hints of a game", { gameId: game.id, error });
      }
    }),
  );
});
