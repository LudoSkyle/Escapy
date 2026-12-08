import { getAuth, UserRecord } from "firebase-admin/auth";
import { logger } from "firebase-functions/v2";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { deleteAccountOf } from "./deleteAccount";
import { REVENUECAT_SECRET_KEY } from "./revenueCat";

/** A guest who has not opened the app for this long is deleted, with their data. */
export const GUEST_IDLE_DAYS = 30;
const GUEST_IDLE_MS = GUEST_IDLE_DAYS * 24 * 60 * 60 * 1000;

/** The guests deleted by one run at most: the next run takes the rest. */
const BATCH_SIZE = 100;

/** The accounts read from Firebase Auth at once, its most. */
const PAGE_SIZE = 1000;

/**
 * When [user] last used the app, in milliseconds: the last refresh of their token, which the app does
 * about every hour while open, else their last sign-in, else the creation of their account.
 */
export function lastActiveMs(user: UserRecord): number {
  const { lastRefreshTime, lastSignInTime, creationTime } = user.metadata;
  return Date.parse(lastRefreshTime ?? lastSignInTime ?? creationTime);
}

/** Whether [user] is a guest, signed in without an email nor Google, idle since before [beforeMs]. */
export function isIdleGuest(user: UserRecord, beforeMs: number): boolean {
  return user.providerData.length === 0 && lastActiveMs(user) < beforeMs;
}

/**
 * Deletes the guests idle since before [beforeMs], with their data, as if they had signed out (their
 * games run deleted, the others left). A guest whose deletion fails is left for the next run, without
 * stopping the others. Returns how many were deleted.
 */
export async function deleteGuestsIdleSince(beforeMs: number): Promise<number> {
  let deleted = 0;
  let pageToken: string | undefined;
  do {
    const page = await getAuth().listUsers(PAGE_SIZE, pageToken);
    for (const user of page.users) {
      if (deleted >= BATCH_SIZE) return deleted;
      if (!isIdleGuest(user, beforeMs)) continue;
      try {
        await deleteAccountOf(user.uid);
        deleted++;
      } catch (error) {
        logger.error("An idle guest could not be deleted", { uid: user.uid, error });
      }
    }
    pageToken = page.pageToken;
  } while (pageToken);
  return deleted;
}

/** Each day, the guests who have not opened the app for 30 days (see the privacy policy). */
export const deleteIdleGuests = onSchedule(
  // Their data may include a customer of RevenueCat, deleted with it
  { schedule: "every 24 hours", secrets: [REVENUECAT_SECRET_KEY], timeoutSeconds: 540 },
  async () => {
    await deleteGuestsIdleSince(Date.now() - GUEST_IDLE_MS);
  },
);
