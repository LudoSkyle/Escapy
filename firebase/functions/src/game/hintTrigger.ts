import { DocumentData, DocumentReference, FieldValue } from "firebase-admin/firestore";
import { logger } from "firebase-functions/v2";
import { failure } from "../core/errors";
import { db, GAMES } from "../core/firestore";
import { bucket } from "../core/storage";
import { GAME_DURATION_MAX_MINUTES } from "./game";
import { HINT_LIMIT, hintImagePath, hintOf, HINTS_PER_GAME_LIMIT, HintType, PREPARED_HINTS, SENT_HINT_COUNT, sentHintCountOf } from "./hint";
import { MissionState } from "./mission";
import { readMissions, StoredMission } from "./missionData";
import { finish, isTimeUp, MINUTE_MS, playedMsOf, remainingMsOf } from "./timer";

/**
 * What sends a prepared hint on its own: minutes of play (pauses apart, added time apart), minutes
 * left before the end, or a mission solved. None: the game master sends it by hand only. A trigger of
 * time may hold a condition: unless a mission is solved by then, when the hint is no use any more.
 * Without a condition, the field is left out.
 */
export type HintTrigger =
  | { type: "AFTER_PLAY"; minutes: number; unlessMissionId?: string }
  | { type: "BEFORE_END"; minutes: number; unlessMissionId?: string }
  | { type: "AFTER_MISSION"; missionId: string };

/** The field of a prepared hint of a game whose sending on its own the game master cancelled. */
export const TRIGGER_CANCELLED = "triggerCancelled";

export const HINT_TRIGGER_MINUTES_MIN = 1;
export const HINT_TRIGGER_MINUTES_MAX = GAME_DURATION_MAX_MINUTES;

/**
 * The field of a game telling that a prepared hint may still go on its own: the planned function
 * reads the running games that have it. A boolean only: the players read the game, never what a
 * prepared hint holds, nor when it goes.
 */
export const HINT_TRIGGERS_PENDING = "hintTriggersPending";

/**
 * The trigger of a prepared hint as sent by the app, checked: none (null), or minutes in range, and
 * maybe a condition, or a mission; each mission among [missionIds]. A null field reads as none. The
 * minutes are not checked against a duration: a game chooses its own.
 */
export function validateHintTrigger(raw: unknown, missionIds: string[]): HintTrigger | null {
  if (raw === null || raw === undefined) return null;
  if (typeof raw !== "object") invalid("A trigger is an object");
  const trigger = raw as Record<string, unknown>;
  switch (trigger.type) {
    case "AFTER_PLAY":
    case "BEFORE_END": {
      const minutes = trigger.minutes;
      if (
        typeof minutes !== "number" ||
        !Number.isInteger(minutes) ||
        minutes < HINT_TRIGGER_MINUTES_MIN ||
        minutes > HINT_TRIGGER_MINUTES_MAX
      ) {
        invalid(`A trigger waits ${HINT_TRIGGER_MINUTES_MIN} to ${HINT_TRIGGER_MINUTES_MAX} minutes`);
      }
      const unlessMissionId = trigger.unlessMissionId;
      if (unlessMissionId === null || unlessMissionId === undefined) return { type: trigger.type, minutes };
      if (typeof unlessMissionId !== "string" || !missionIds.includes(unlessMissionId)) {
        invalid("A condition names a mission of the scenario");
      }
      return { type: trigger.type, minutes, unlessMissionId };
    }
    case "AFTER_MISSION": {
      const missionId = trigger.missionId;
      if (typeof missionId !== "string" || !missionIds.includes(missionId)) {
        invalid("A trigger follows a mission of the scenario");
      }
      return { type: "AFTER_MISSION", missionId };
    }
    default:
      invalid("Unknown trigger");
  }
}

function invalid(message: string): never {
  throw failure("invalid-argument", "HINT_INVALID", message);
}

/**
 * A trigger once the mission [missionId] is deleted: one that follows it goes, a condition on it goes
 * and its trigger stays, any other stays as it is.
 */
export function triggerWithout(trigger: HintTrigger | null | undefined, missionId: string): HintTrigger | null {
  if (trigger == null) return null;
  if (trigger.type === "AFTER_MISSION") return trigger.missionId === missionId ? null : trigger;
  if (trigger.unlessMissionId !== missionId) return trigger;
  return { type: trigger.type, minutes: trigger.minutes };
}

function stateOf(missions: StoredMission[], missionId: string): MissionState | null {
  return (missions.find((mission) => mission.id === missionId)?.data.state as MissionState | undefined) ?? null;
}

/**
 * Whether a trigger happened in a started game at [nowMs]: by the time the game had and has left, as
 * its timer counts them, frozen while paused; or by the state of its mission.
 */
export function isTriggerDue(trigger: HintTrigger, game: DocumentData, missions: StoredMission[], nowMs: number): boolean {
  const remainingMs = remainingMsOf(game, nowMs);
  switch (trigger.type) {
    case "AFTER_PLAY":
      return playedMsOf(game, remainingMs) >= trigger.minutes * MINUTE_MS;
    case "BEFORE_END":
      return remainingMs <= trigger.minutes * MINUTE_MS;
    case "AFTER_MISSION":
      return stateOf(missions, trigger.missionId) === "SOLVED";
  }
}

/** What becomes of a prepared hint not sent yet: it goes now, it waits, or it never goes on its own. */
export type HintVerdict = "SEND" | "WAIT" | "NEVER";

/**
 * What becomes of a prepared hint not sent yet ([prepared], its document) in a started game at
 * [nowMs]: never on its own without a trigger, once cancelled, once the mission of its condition is
 * solved, or once the mission it follows is deleted; otherwise it goes once its trigger happened. A
 * mission of a condition deleted in the game is never solved: the hint goes.
 */
export function hintVerdict(prepared: DocumentData, game: DocumentData, missions: StoredMission[], nowMs: number): HintVerdict {
  const trigger = prepared.trigger as HintTrigger | null | undefined;
  if (trigger == null || prepared[TRIGGER_CANCELLED] === true) return "NEVER";
  if (trigger.type === "AFTER_MISSION") {
    const state = stateOf(missions, trigger.missionId);
    if (state === null) return "NEVER";
    return state === "SOLVED" ? "SEND" : "WAIT";
  }
  if (trigger.unlessMissionId != null && stateOf(missions, trigger.unlessMissionId) === "SOLVED") return "NEVER";
  return isTriggerDue(trigger, game, missions, nowMs) ? "SEND" : "WAIT";
}

/** Whether the prepared hints of a scenario hold a trigger, for the game made from it. */
export function hasTriggers(hints: DocumentData[]): boolean {
  return hints.some((hint) => hint.trigger != null);
}

/**
 * Sends the prepared hints of a game whose trigger happened and which nobody sent yet, as the game
 * master would by hand: counted with the hints of the game, never past their limit nor past the
 * limit its game master chose. A game running or
 * paused only; a game whose time is up is finished first. A hint that never goes on its own (see
 * hintVerdict) is left out, and neither a hint whose image is missing fails the others. Then tells, on the game, whether
 * a hint may still go. Safe to call again and at once: a hint goes once. Returns the hints sent.
 */
export async function sendDueHints(game: DocumentReference): Promise<string[]> {
  return db().runTransaction(async (transaction) => {
    const snapshot = await transaction.get(game);
    const data = snapshot.data();
    if (!data) return [];
    const wasPending = data[HINT_TRIGGERS_PENDING] === true;
    const nowMs = Date.now();
    // Over, the game leaves the planned function, which reads the running games only
    if (isTimeUp(data, nowMs)) {
      finish(transaction, game, data, "TIME_UP", nowMs);
      return [];
    }
    if (data.status !== "RUNNING" && data.status !== "PAUSED") return [];

    // Reads first: the missions, then the prepared hints not sent yet, and their images
    const missions = await readMissions(transaction, game);
    const unsent = await transaction.get(game.collection(PREPARED_HINTS).where("sentAt", "==", null));
    let count = (data.hintCount as number | undefined) ?? 0;
    // The limit of hints the game master chose: hints on their own count, and stop there
    let sentCount = sentHintCountOf(data);
    const limit = (data[HINT_LIMIT] as number | null | undefined) ?? HINTS_PER_GAME_LIMIT;
    const sent: string[] = [];
    let pending = false;
    for (const prepared of unsent.docs) {
      const verdict = hintVerdict(prepared.data(), data, missions, nowMs);
      if (verdict === "NEVER") continue;
      if (verdict === "WAIT") {
        pending = true;
        continue;
      }
      if (count >= HINTS_PER_GAME_LIMIT || sentCount >= limit) continue;
      const imagePath = prepared.data().hasImage === true ? hintImagePath(game.id, prepared.id) : null;
      if (imagePath !== null && !(await bucket().file(imagePath).exists())[0]) {
        logger.warn("The image of a triggered hint is not in Storage", { gameId: game.id, hintId: prepared.id });
        continue;
      }
      sent.push(prepared.id);
      count += 1;
      sentCount += 1;
      const type: HintType = imagePath === null ? "TEXT" : "IMAGE";
      transaction.create(hintOf(game, prepared.id), {
        type,
        text: prepared.data().text ?? "",
        imagePath,
        sentAt: FieldValue.serverTimestamp(),
      });
      transaction.update(prepared.ref, { sentAt: FieldValue.serverTimestamp() });
    }
    // Past a limit, nothing goes any more
    pending &&= count < HINTS_PER_GAME_LIMIT && sentCount < limit;

    const change: DocumentData = {};
    if (sent.length > 0) {
      change.hintCount = count;
      change[SENT_HINT_COUNT] = sentCount;
    }
    if (pending !== wasPending) change[HINT_TRIGGERS_PENDING] = pending;
    if (Object.keys(change).length > 0) transaction.update(game, change);
    return sent;
  });
}

/**
 * The event of a call that may trigger hints (a mission solved, the start), recorded in its
 * transaction: the hints go after it, so that the call answers as before, whatever happens to them.
 * Only for a game that has any to wait for. The planned function sends what this misses.
 */
export class TriggeringEvent {
  private game: DocumentReference | null = null;

  /** Records the event in [game], as read by the transaction ([gameData]). */
  record(game: DocumentReference, gameData: DocumentData): void {
    if (gameData[HINT_TRIGGERS_PENDING] === true) this.game = game;
  }

  /** Sends the hints the event triggered, once the transaction is over. */
  async sendHints(): Promise<void> {
    if (this.game === null) return;
    try {
      await sendDueHints(this.game);
    } catch (error) {
      logger.warn("Failed to send the hints a call triggered", { gameId: this.game.id, error });
    }
  }
}

/** The running games a prepared hint may still go in, by the planned function. */
export async function gamesWithPendingTriggers(limit: number): Promise<DocumentReference[]> {
  const games = await db()
    .collection(GAMES)
    .where("status", "==", "RUNNING")
    .where(HINT_TRIGGERS_PENDING, "==", true)
    .limit(limit)
    .get();
  return games.docs.map((game) => game.ref);
}
