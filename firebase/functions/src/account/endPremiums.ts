import { Timestamp } from "firebase-admin/firestore";
import { logger } from "firebase-functions/v2";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { db, USERS } from "../core/firestore";
import { PREMIUM } from "../core/premium";
import { setPremium } from "./premium";
import { refreshPremiumOf, REVENUECAT_SECRET_KEY } from "./revenueCat";

/** The premiums ended by one sweep at most: the next sweep takes the rest. */
const BATCH_SIZE = 100;

/**
 * How long past its time a premium waits before the sweep ends it: a renewal reaches the server a
 * little after the store took it, RevenueCat retrying its notification for more than an hour.
 */
export const PREMIUM_SWEEP_MARGIN_MS = 6 * 60 * 60 * 1000;

/**
 * How long past its time a premium RevenueCat cannot be asked about is ended anyway, so that an
 * account it keeps failing on does not stay premium for good.
 */
export const PREMIUM_UNREAD_END_MS = 3 * 24 * 60 * 60 * 1000;

/**
 * Settles the premiums whose time is past at [before]: the store may have renewed one without
 * RevenueCat notifying the server, so each is read again from RevenueCat, which renews or ends it. One
 * RevenueCat cannot be asked about is left for the next sweep, then ended once its time is past by
 * [PREMIUM_UNREAD_END_MS]. Returns how many were settled.
 */
export async function endPremiumsBefore(before: Timestamp): Promise<number> {
  const past = await db().collection(USERS).where(`${PREMIUM}.until`, "<=", before).limit(BATCH_SIZE).get();
  for (const profile of past.docs) {
    try {
      await refreshPremiumOf(profile.id);
    } catch (error) {
      const until = profile.get(`${PREMIUM}.until`) as Timestamp;
      if (until.toMillis() <= Date.now() - PREMIUM_UNREAD_END_MS) {
        await setPremium(profile.id, null);
      } else {
        logger.error("A past premium could not be read again from RevenueCat", { uid: profile.id, error });
      }
    }
  }
  return past.size;
}

export const endPremiums = onSchedule({ schedule: "every 60 minutes", secrets: [REVENUECAT_SECRET_KEY] }, async () => {
  await endPremiumsBefore(Timestamp.fromMillis(Date.now() - PREMIUM_SWEEP_MARGIN_MS));
});
