import { FieldValue, Timestamp } from "firebase-admin/firestore";
import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { MISSIONS_PER_GAME_LIMIT, MissionState, validateMission, validateMissionId, withQrTokens } from "./mission";
import { Journal, UnlockCause } from "./journal";
import { isDue, masterMissionOf, readMissions, visibleMissionData, visibleMissionOf } from "./missionData";
import { onGame, playedMsAt } from "./timer";

/**
 * Creates or changes a mission of a game, for its game master, before the game starts or while it is
 * played. The app chooses the id: sent again, a creation creates nothing twice. While the game is
 * played, a mission whose trigger already happened goes on at once, and the players see a change of
 * an active mission at once.
 */
export const saveMission = onCall(async (request): Promise<{ missionId: string }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const missionId = validateMissionId(data.missionId);

  const outcome = await onGame(uid, data.gameId, true, async ({ transaction, game, data: current, nowMs }) => {
    // Finished, possibly just now on time: nothing more is read nor written
    if (current.status === "FINISHED") return "FINISHED";
    const missions = await readMissions(transaction, game);
    const existing = missions.find((mission) => mission.id === missionId);
    if (!existing && missions.length >= MISSIONS_PER_GAME_LIMIT) {
      throw failure("resource-exhausted", "TOO_MANY_MISSIONS", `A game has ${MISSIONS_PER_GAME_LIMIT} missions at most`);
    }
    const otherTriggers = new Map(
      missions.filter((mission) => mission.id !== missionId).map((mission) => [mission.id, mission.data.trigger]),
    );
    const definition = withQrTokens(validateMission(data, missionId, otherTriggers), existing?.data);

    const isStarted = current.status !== "WAITING";
    const state: MissionState = existing?.data.state ?? "LOCKED";
    const unlocksNow = isStarted && state === "LOCKED" && isDue(missions, definition.trigger);
    const unlocked = unlocksNow ? { state: "ACTIVE", unlockedAt: Timestamp.now(), unlockedPlayedMs: playedMsAt(current, nowMs) } : {};
    const stored = { ...(existing?.data ?? { state, createdAt: FieldValue.serverTimestamp() }), ...definition, ...unlocked };
    if (existing) {
      transaction.update(masterMissionOf(game, missionId), { ...definition, ...unlocked });
    } else {
      transaction.create(masterMissionOf(game, missionId), stored);
    }
    if (stored.state !== "LOCKED") {
      transaction.set(visibleMissionOf(game, missionId), visibleMissionData(stored));
    }
    if (unlocksNow) {
      const trigger = definition.trigger;
      const cause: UnlockCause = trigger.type === "AFTER_MISSION"
        ? { cause: "AFTER_MISSION", afterMissionTitle: missions.find((mission) => mission.id === trigger.missionId)?.data.title ?? "" }
        : { cause: "ON_START" };
      new Journal(transaction, game, nowMs).add({ type: "MISSION_UNLOCKED", missionId, missionTitle: definition.title, ...cause });
    }
    return "SAVED";
  });

  if (outcome === "FINISHED") {
    throw failure("failed-precondition", "GAME_FINISHED", "The game is over");
  }
  return { missionId };
});
