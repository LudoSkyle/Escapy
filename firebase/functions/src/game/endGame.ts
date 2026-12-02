import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { GameResult } from "./game";
import { finish, onGame, requireStarted, timerResponse, TimerResponse } from "./timer";

/** The ends the game master chooses between. */
const MASTER_RESULTS: GameResult[] = ["WON", "LOST"];

/**
 * Ends a running or paused game for good, for its game master, as a victory or a defeat (a call
 * without a result, from an older app, ends it as a defeat). Safe to call again: a finished game is
 * left as it is, and a game whose time was up stays over on time.
 */
export const endGame = onCall(async (request): Promise<TimerResponse> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const result = validateMasterResult(data.result);
  return onGame(uid, data.gameId, true, ({ transaction, game, data: gameData, nowMs }) => {
    requireStarted(gameData);
    if (gameData.status === "FINISHED") {
      return timerResponse(gameData, nowMs);
    }
    finish(transaction, game, gameData, result, nowMs);
    return { status: "FINISHED", remainingMs: 0 };
  });
});

function validateMasterResult(raw: unknown): GameResult {
  if (raw === undefined || raw === null) {
    return "LOST";
  }
  if (typeof raw !== "string" || !MASTER_RESULTS.includes(raw as GameResult)) {
    throw failure("invalid-argument", "INVALID_REQUEST", `The result is one of ${MASTER_RESULTS.join(", ")}`);
  }
  return raw as GameResult;
}
