import { DocumentData, Timestamp, Transaction } from "firebase-admin/firestore";
import { db, USERS } from "./firestore";

/**
 * The premium of a user, in their profile (users/{uid}): `{ until }`, the time it lasts until. Only
 * the server writes it (ADR-0007); a premium whose time is past ends when it is swept
 * (`account/premium.ts`), which removes it.
 */
export const PREMIUM = "premium";

/** Whether the profile [profile] has a premium at [nowMs]. */
export function isPremium(profile: DocumentData | undefined, nowMs: number): boolean {
  const until = (profile?.[PREMIUM] as { until?: unknown } | undefined)?.until;
  return until instanceof Timestamp && until.toMillis() > nowMs;
}

/** Whether [uid] has a premium at [nowMs], read in [transaction] when one is given. */
export async function readPremium(uid: string, nowMs: number, transaction?: Transaction): Promise<boolean> {
  const profile = db().collection(USERS).doc(uid);
  const snapshot = transaction ? await transaction.get(profile) : await profile.get();
  return isPremium(snapshot.data(), nowMs);
}
