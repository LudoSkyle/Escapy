import { FieldValue, Timestamp } from "firebase-admin/firestore";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { db, USERS } from "../core/firestore";
import { PREMIUM } from "../core/premium";
import { KEPT_WHILE_PREMIUM, SCENARIO_LIFETIME_MS, SCENARIOS } from "../scenario/scenario";

/** The premiums ended by one sweep at most: the next sweep takes the rest. */
const BATCH_SIZE = 100;

/**
 * How long past its time a premium waits before the sweep ends it: a renewal reaches the server a
 * little after the store took it, RevenueCat retrying its notification for more than an hour.
 */
export const PREMIUM_SWEEP_MARGIN_MS = 6 * 60 * 60 * 1000;

/**
 * Gives [uid] a premium until [untilMs], or ends theirs ([untilMs] null or past) (ADR-0007). A premium
 * keeps every scenario of the user still kept; one that ends lets each of them count down 48 hours
 * from now, as if changed now. Games are left as they are. Writes nothing for a user without a
 * profile: the account is gone, or was never set up. Safe to run again.
 */
export async function setPremium(uid: string, untilMs: number | null): Promise<void> {
  await db().runTransaction(async (transaction) => {
    const nowMs = Date.now();
    const profile = db().collection(USERS).doc(uid);
    const scenarios = db().collection(SCENARIOS).where("ownerId", "==", uid);
    const [snapshot, owned] = await Promise.all([transaction.get(profile), transaction.get(scenarios)]);
    if (!snapshot.exists) return;

    const premium = untilMs !== null && untilMs > nowMs;
    transaction.update(profile, {
      [PREMIUM]: premium ? { until: Timestamp.fromMillis(untilMs), updatedAt: FieldValue.serverTimestamp() } : FieldValue.delete(),
    });
    for (const scenario of owned.docs) {
      const expiresAt = scenario.data().expiresAt as Timestamp | undefined;
      if (!expiresAt) continue;
      if (premium && expiresAt.toMillis() > nowMs && !expiresAt.isEqual(KEPT_WHILE_PREMIUM)) {
        transaction.update(scenario.ref, { expiresAt: KEPT_WHILE_PREMIUM });
      } else if (!premium && expiresAt.isEqual(KEPT_WHILE_PREMIUM)) {
        transaction.update(scenario.ref, { expiresAt: Timestamp.fromMillis(nowMs + SCENARIO_LIFETIME_MS) });
      }
    }
  });
}

/**
 * Ends the premiums whose time is past at [before]: a renewal, or its end, that never reached the
 * server. Returns how many were ended.
 */
export async function endPremiumsBefore(before: Timestamp): Promise<number> {
  const ended = await db().collection(USERS).where(`${PREMIUM}.until`, "<=", before).limit(BATCH_SIZE).get();
  for (const profile of ended.docs) {
    await setPremium(profile.id, null);
  }
  return ended.size;
}

export const endPremiums = onSchedule("every 60 minutes", async () => {
  await endPremiumsBefore(Timestamp.fromMillis(Date.now() - PREMIUM_SWEEP_MARGIN_MS));
});
