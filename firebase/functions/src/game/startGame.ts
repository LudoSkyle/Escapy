import { FieldValue, Timestamp } from "firebase-admin/firestore";
import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { TriggeringEvent } from "./hintTrigger";
import { Journal } from "./journal";
import { setupOf } from "./gameData";
import { readMissions, unlockOnStart } from "./missionData";
import { MINUTE_MS, onGame, setStatus, timerResponse, TimerResponse } from "./timer";

/**
 * Starts a waiting game, for its game master: the timer counts down from its duration, and the
 * missions of the start unlock. Safe to call again: a game already started is left as it is.
 */
export const startGame = onCall(async (request): Promise<TimerResponse> => {
  const uid = requireUid(request);
  // A hint whose minutes before the end are more than the game has goes at once
  const triggering = new TriggeringEvent();
  const response = await onGame(uid, requestData(request).gameId, true, async ({ transaction, game, data, nowMs }) => {
    if (data.status !== "WAITING") {
      return timerResponse(data, nowMs);
    }
    // Read before any write: the missions of the start go on with the timer, and the intro of a
    // game made from a scenario shows to the players now
    const missions = await readMissions(transaction, game);
    const intro = ((await transaction.get(setupOf(game))).data()?.intro as string | undefined) ?? null;
    const endsAt = Timestamp.fromMillis(nowMs + (data.durationMinutes as number) * MINUTE_MS);
    setStatus(transaction, game, data, "RUNNING", {
      startedAt: FieldValue.serverTimestamp(),
      endsAt,
      runningSince: Timestamp.fromMillis(nowMs),
      remainingMs: null,
      addedMinutes: 0,
      ...(intro ? { intro } : {}),
    });
    unlockOnStart(transaction, game, missions, new Journal(transaction, game, nowMs));
    triggering.record(game, data);
    return timerResponse({ ...data, status: "RUNNING", endsAt }, nowMs);
  });
  await triggering.sendHints();
  return response;
});
