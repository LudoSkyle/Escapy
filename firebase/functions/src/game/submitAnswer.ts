import { Action } from "../core/actions";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { PLAYERS } from "../core/firestore";
import { ANSWERS_PER_MINUTE, isCorrectAnswer, SUBMITTED_ANSWER_MAX_LENGTH, validateMissionId } from "./mission";
import { TriggeringEvent } from "./hintTrigger";
import { Journal } from "./journal";
import {
  afterClosing,
  answersInLastMinute,
  closedChange,
  countedAnswer,
  hasNoAttemptLeft,
  masterMissionOf,
  readMissions,
  solve,
  visibleMissionOf,
} from "./missionData";
import { onGame, playedMsAt, requireStarted } from "./timer";

export interface SubmitAnswerResponse {
  correct: boolean;
}

/**
 * Checks the answer of a member to an active mission of a running game, by the server only: the
 * answer is right or wrong, nothing more. A right answer solves the mission, with what follows. The
 * answers to one mission are limited over the last minute, all the players together, against
 * guessing. A wrong answer is an answer, not a failure: it counts, and the one that uses the last
 * attempt of a mission with a limit closes it. A closed mission refuses any answer.
 */
export const submitAnswer: Action = async (request): Promise<SubmitAnswerResponse> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const missionId = validateMissionId(data.missionId);
  const answer = data.answer;
  if (typeof answer !== "string" || answer.length > SUBMITTED_ANSWER_MAX_LENGTH) {
    throw failure("invalid-argument", "INVALID_REQUEST", `An answer is a string of ${SUBMITTED_ANSWER_MAX_LENGTH} characters at most`);
  }

  // A right answer may send the hints its mission triggers, after the answer is recorded
  const triggering = new TriggeringEvent();
  const outcome = await onGame(uid, data.gameId, false, async ({ transaction, game, data: current, nowMs }) => {
    if (current.status === "FINISHED") return "FINISHED" as const;
    requireStarted(current);
    if (current.status === "PAUSED") {
      throw failure("failed-precondition", "GAME_PAUSED", "The game is paused: answers wait for it to go on");
    }
    // Reads first: the player's name, for who solved it, then the missions
    const player = current.masterId === uid ? null : await transaction.get(game.collection(PLAYERS).doc(uid));
    const missions = await readMissions(transaction, game);
    const mission = missions.find((candidate) => candidate.id === missionId);
    // A locked mission does not exist for the players: it reads as no mission at all
    if (!mission || mission.data.state === "LOCKED") {
      throw failure("not-found", "MISSION_NOT_FOUND", "No mission the players see has this id");
    }
    if (mission.data.state === "SOLVED") return true;
    if (mission.data.state === "CLOSED") {
      throw failure("failed-precondition", "MISSION_CLOSED", "The mission has no attempt left: it is closed");
    }
    if (mission.data.type === "QR") {
      throw failure("invalid-argument", "INVALID_REQUEST", "A QR code mission is solved by scanning its code, not by an answer");
    }
    if (answersInLastMinute(mission.data, nowMs) >= ANSWERS_PER_MINUTE) {
      throw failure("resource-exhausted", "TOO_MANY_ANSWERS", `${ANSWERS_PER_MINUTE} answers in the last minute at most`);
    }

    const counted = countedAnswer(mission.data, nowMs);
    const username = player === null
      ? (current.master as { username: string }).username
      : (player.data()?.username as string | undefined) ?? "";
    const user = { userId: uid, username };
    const correct = isCorrectAnswer(mission.data as { type: "CODE" | "TEXT"; answers: string[] }, answer);
    const journal = new Journal(transaction, game, nowMs);
    journal.add({ type: "ANSWER", missionId, missionTitle: mission.data.title, user, answer: answer.trim(), correct });
    if (!correct) {
      // Counted for the recap at the end, which the players read too
      const wrongAnswerCount = ((mission.data.wrongAnswerCount as number | undefined) ?? 0) + 1;
      const playedMs = playedMsAt(current, nowMs);
      const closing = hasNoAttemptLeft({ ...mission.data, wrongAnswerCount }) ? closedChange(nowMs, playedMs) : {};
      mission.data = { ...mission.data, wrongAnswerCount, ...closing };
      transaction.update(masterMissionOf(game, missionId), { ...counted, wrongAnswerCount, ...closing });
      transaction.update(visibleMissionOf(game, missionId), { wrongAnswerCount, ...closing });
      if (mission.data.state === "CLOSED") afterClosing(transaction, game, missions, mission, journal, playedMs);
      return false;
    }
    solve(transaction, game, current, missions, mission, user, nowMs, journal, counted);
    triggering.record(game, current);
    return true;
  });

  await triggering.sendHints();
  if (outcome === "FINISHED") {
    throw failure("failed-precondition", "GAME_FINISHED", "The game is over");
  }
  return { correct: outcome };
};
