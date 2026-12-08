import { DocumentData, DocumentReference, Timestamp, Transaction } from "firebase-admin/firestore";
import { Journal, UnlockCause } from "./journal";
import { ANSWERS_PER_MINUTE, MissionDefinition, MissionState } from "./mission";
import { finish, MINUTE_MS, playedMsAt } from "./timer";

/** The missions as the game master wrote them, answers included: read by the game master only. */
export const MASTER_MISSIONS = "masterMissions";
/** The missions the players see, created when unlocked: never an answer. */
export const MISSIONS = "missions";

/** The state of a mission the players do not see yet. */
export const MISSION_STATE_LOCKED: MissionState = "LOCKED";

/** A mission of a game, read in a transaction: its definition and its state, which it holds. */
export interface StoredMission {
  id: string;
  data: DocumentData;
}

/** Who solved a mission, as the players see it: a player, or the game master in their place. */
export interface Solver {
  userId: string;
  username: string;
}

export function masterMissionOf(game: DocumentReference, missionId: string): DocumentReference {
  return game.collection(MASTER_MISSIONS).doc(missionId);
}

export function visibleMissionOf(game: DocumentReference, missionId: string): DocumentReference {
  return game.collection(MISSIONS).doc(missionId);
}

/** Every mission of a game, in the order they were created: read once per transaction. */
export async function readMissions(transaction: Transaction, game: DocumentReference): Promise<StoredMission[]> {
  const snapshot = await transaction.get(game.collection(MASTER_MISSIONS).orderBy("createdAt"));
  return snapshot.docs.map((document) => ({ id: document.id, data: document.data() }));
}

/** What the players see of a mission: its words and its state, never its answers. */
export function visibleMissionData(mission: DocumentData): DocumentData {
  return {
    title: mission.title,
    statement: mission.statement,
    type: mission.type,
    codeLength: mission.codeLength,
    isFinal: mission.isFinal,
    state: mission.state,
    createdAt: mission.createdAt,
    unlockedAt: mission.unlockedAt ?? null,
    solvedAt: mission.solvedAt ?? null,
    solvedBy: mission.solvedBy ?? null,
    // For the recap at the end: the time played when it unlocked and when it was solved, pauses
    // left out, and the wrong answers sent to it (missing in a game played before)
    unlockedPlayedMs: mission.unlockedPlayedMs ?? null,
    solvedPlayedMs: mission.solvedPlayedMs ?? null,
    wrongAnswerCount: mission.wrongAnswerCount ?? 0,
    // The wrong answers it takes at most before it closes, null for no limit, and when it closed,
    // at what time played
    maxAttempts: mission.maxAttempts ?? null,
    closedAt: mission.closedAt ?? null,
    closedPlayedMs: mission.closedPlayedMs ?? null,
  };
}

/** The definition of a mission, as stored next to its state. */
export function definitionData(definition: MissionDefinition): DocumentData {
  return { ...definition };
}

/**
 * Unlocks a locked mission: active for the game master, and created for the players, with why in the
 * journal, at [playedMs] of the game. The mission read is updated too, for what follows in the same
 * transaction.
 */
export function unlock(
  transaction: Transaction,
  game: DocumentReference,
  mission: StoredMission,
  journal: Journal,
  cause: UnlockCause,
  playedMs: number,
): void {
  if (mission.data.state !== "LOCKED") return;
  const change = { state: "ACTIVE" as MissionState, unlockedAt: Timestamp.now(), unlockedPlayedMs: playedMs };
  mission.data = { ...mission.data, ...change };
  transaction.update(masterMissionOf(game, mission.id), change);
  transaction.set(visibleMissionOf(game, mission.id), visibleMissionData(mission.data));
  journal.add({ type: "MISSION_UNLOCKED", missionId: mission.id, missionTitle: mission.data.title, ...cause });
}

/** Unlocks the locked missions of the start, when the game starts. */
export function unlockOnStart(
  transaction: Transaction,
  game: DocumentReference,
  missions: StoredMission[],
  journal: Journal,
): void {
  for (const mission of missions) {
    if (mission.data.trigger?.type === "ON_START") {
      unlock(transaction, game, mission, journal, { cause: "ON_START" }, 0);
    }
  }
}

/**
 * Whether the trigger of a locked mission of a started game already happened: at the start, or after
 * a mission already solved. A mission added or changed while the game is played goes on at once,
 * rather than waiting for an event already past.
 */
export function isDue(missions: StoredMission[], trigger: DocumentData | undefined): boolean {
  if (trigger?.type === "ON_START") return true;
  if (trigger?.type !== "AFTER_MISSION") return false;
  const state = missions.find((other) => other.id === trigger.missionId)?.data.state;
  return state === "SOLVED" || state === "CLOSED";
}

/**
 * Solves a mission, active or locked (the game master validates one the players found "for real"):
 * the missions after it unlock, and the game is won once every final mission is solved. Only a
 * mission solved wins a game: neither a change nor a deletion does. [extra] goes in the same write
 * of the mission: each document is written once per transaction. The missions unlocked go in the
 * journal; the answer or the validation that solved it, the caller writes.
 */
export function solve(
  transaction: Transaction,
  game: DocumentReference,
  gameData: DocumentData,
  missions: StoredMission[],
  mission: StoredMission,
  solver: Solver,
  nowMs: number,
  journal: Journal,
  extra: DocumentData = {},
): void {
  if (mission.data.state === "SOLVED") return;
  const solvedAt = Timestamp.fromMillis(nowMs);
  const solvedPlayedMs = playedMsAt(gameData, nowMs);
  const state: MissionState = "SOLVED";
  // A mission solved while locked (validated by the game master) unlocked as it was solved; one
  // unlocked before the recap existed keeps no time
  const unlockedPlayedMs = mission.data.unlockedAt ? (mission.data.unlockedPlayedMs ?? null) : solvedPlayedMs;
  const change = {
    ...extra,
    state,
    solvedAt,
    solvedBy: solver,
    unlockedAt: mission.data.unlockedAt ?? solvedAt,
    unlockedPlayedMs,
    solvedPlayedMs,
  };
  mission.data = { ...mission.data, ...change };
  transaction.update(masterMissionOf(game, mission.id), change);
  transaction.set(visibleMissionOf(game, mission.id), visibleMissionData(mission.data));

  unlockFollowers(transaction, game, missions, mission, journal, solvedPlayedMs);

  const finals = missions.filter((candidate) => candidate.data.isFinal === true);
  if (finals.length > 0 && finals.every((final) => final.data.state === "SOLVED")) {
    finish(transaction, game, gameData, "WON", nowMs);
  }
}

/** Unlocks the missions after [mission], now solved or closed. */
function unlockFollowers(
  transaction: Transaction,
  game: DocumentReference,
  missions: StoredMission[],
  mission: StoredMission,
  journal: Journal,
  playedMs: number,
): void {
  for (const next of missions) {
    if (next.data.trigger?.type === "AFTER_MISSION" && next.data.trigger.missionId === mission.id) {
      unlock(transaction, game, next, journal, { cause: "AFTER_MISSION", afterMissionTitle: mission.data.title }, playedMs);
    }
  }
}

/** Whether a mission has no attempt left: its wrong answers reached its limit, when it has one. */
export function hasNoAttemptLeft(mission: DocumentData): boolean {
  const maxAttempts = mission.maxAttempts as number | null | undefined;
  return maxAttempts != null && ((mission.wrongAnswerCount as number | undefined) ?? 0) >= maxAttempts;
}

/** The change that closes a mission, at [nowMs] and [playedMs] of the game. */
export function closedChange(nowMs: number, playedMs: number): DocumentData {
  const state: MissionState = "CLOSED";
  return { state, closedAt: Timestamp.fromMillis(nowMs), closedPlayedMs: playedMs };
}

/** The change that opens again a closed mission, given more attempts by its game master. */
export function reopenedChange(): DocumentData {
  const state: MissionState = "ACTIVE";
  return { state, closedAt: null, closedPlayedMs: null };
}

/**
 * What follows the closing of a mission, once its change is written by the caller: the journal says
 * it, and the missions after it unlock, as after a mission solved, for the story to go on without it.
 */
export function afterClosing(
  transaction: Transaction,
  game: DocumentReference,
  missions: StoredMission[],
  mission: StoredMission,
  journal: Journal,
  playedMs: number,
): void {
  journal.add({ type: "MISSION_CLOSED", missionId: mission.id, missionTitle: mission.data.title });
  unlockFollowers(transaction, game, missions, mission, journal, playedMs);
}

/** The times of the answers sent to a mission in the minute before [nowMs], the oldest first. */
function answerTimesInLastMinute(mission: DocumentData, nowMs: number): Timestamp[] {
  const times = (mission.recentAnswerTimes as Timestamp[] | undefined) ?? [];
  return times.filter((time) => time.toMillis() > nowMs - MINUTE_MS);
}

/**
 * The change that records an answer sent at [nowMs]: the times of the last answers, as many as the
 * limit counts, over a minute that slides with each answer.
 */
export function countedAnswer(mission: DocumentData, nowMs: number): DocumentData {
  const times = [...answerTimesInLastMinute(mission, nowMs), Timestamp.fromMillis(nowMs)];
  return { recentAnswerTimes: times.slice(-ANSWERS_PER_MINUTE) };
}

/** The answers sent to a mission in the minute before [nowMs]. */
export function answersInLastMinute(mission: DocumentData, nowMs: number): number {
  return answerTimesInLastMinute(mission, nowMs).length;
}

