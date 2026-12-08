import { FieldValue, Timestamp } from "firebase-admin/firestore";
import { db, USERS } from "../core/firestore";
import { PREMIUM } from "../core/premium";
import { KEPT_WHILE_PREMIUM, SCENARIO_LIFETIME_MS, SCENARIOS } from "../scenario/scenario";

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
