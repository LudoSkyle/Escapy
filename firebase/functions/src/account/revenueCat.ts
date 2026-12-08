import { defineSecret } from "firebase-functions/params";
import { db, USERS } from "../core/firestore";
import { setPremium } from "./premium";

/**
 * The secret key (v1) of the RevenueCat project, to read and delete a customer: set by the user with
 * `firebase functions:secrets:set`, never in the repo. On the emulators, `.secret.local` gives a
 * value of the tests.
 */
export const REVENUECAT_SECRET_KEY = defineSecret("REVENUECAT_SECRET_KEY");

/** The address of the RevenueCat API: a stub of the tests on the emulators (`.env.demo-escapy`). */
function apiUrl(): string {
  return process.env.REVENUECAT_API_URL ?? "https://api.revenuecat.com";
}

/**
 * Whether a purchase of a store sandbox (a tester of the Play Store or of TestFlight) gives the
 * premium: yes until the app is published (ADR-0007), so that testers can try the purchase end to
 * end.
 */
export const SANDBOX_GIVES_PREMIUM = true;

/** How long the event pass lasts after its purchase. */
export const PASS_DURATION_MS = 7 * 24 * 60 * 60 * 1000;

/**
 * The products that give the premium, by their id in RevenueCat, the part before `:` (a subscription
 * of Google Play reads `subscription:basePlan`): those that end on their own, with the expiry the
 * store gives (the subscriptions, and the pass on Google Play, a prepaid plan of a week); and the pass
 * bought once on the App Store, which the store gives no expiry, and whose week the server counts.
 */
const PRODUCTS_WITH_EXPIRY = new Set(["premium", "event_pass", "fr.skyle.escapy.premium.monthly", "fr.skyle.escapy.premium.yearly"]);
const PASSES_WITHOUT_EXPIRY = new Set(["fr.skyle.escapy.event_pass.week"]);

/** A customer of RevenueCat, as `GET /v1/subscribers/{id}` gives it: only what the premium needs. */
export interface Subscriber {
  subscriptions?: Record<string, SubscriptionPurchase | undefined>;
  non_subscriptions?: Record<string, OneTimePurchase[] | undefined>;
}

interface SubscriptionPurchase {
  expires_date?: string | null;
  grace_period_expires_date?: string | null;
  refunded_at?: string | null;
  is_sandbox?: boolean;
}

interface OneTimePurchase {
  purchase_date?: string | null;
  refunded_at?: string | null;
  is_sandbox?: boolean;
}

function productOf(id: string): string {
  return id.split(":")[0];
}

function millisOf(date: string | null | undefined): number | null {
  if (!date) return null;
  const millis = Date.parse(date);
  return Number.isNaN(millis) ? null : millis;
}

/**
 * Until when the purchases of [subscriber] give the premium, null for never: the latest expiry of a
 * product that gives it, its grace period included, while the store retries a payment; and the
 * passes of the App Store, a week each from their purchase, one bought before the end of another
 * adding its week after it. A refunded purchase gives nothing; one of a sandbox, only as long as
 * [sandboxGivesPremium]. A product the app does not sell is left out.
 */
export function premiumUntilOf(subscriber: Subscriber, sandboxGivesPremium: boolean): number | null {
  const counts = (purchase: { refunded_at?: string | null; is_sandbox?: boolean }) =>
    !purchase.refunded_at && (sandboxGivesPremium || purchase.is_sandbox !== true);
  let until: number | null = null;

  for (const [id, purchase] of Object.entries(subscriber.subscriptions ?? {})) {
    if (!purchase || !PRODUCTS_WITH_EXPIRY.has(productOf(id)) || !counts(purchase)) continue;
    const end = Math.max(millisOf(purchase.expires_date) ?? 0, millisOf(purchase.grace_period_expires_date) ?? 0);
    if (end > 0) until = Math.max(until ?? 0, end);
  }

  const passes = Object.entries(subscriber.non_subscriptions ?? {})
    .filter(([id]) => PASSES_WITHOUT_EXPIRY.has(productOf(id)))
    .flatMap(([, purchases]) => purchases ?? [])
    .filter(counts)
    .map((purchase) => millisOf(purchase.purchase_date))
    .filter((purchasedAt): purchasedAt is number => purchasedAt !== null)
    .sort((first, second) => first - second);
  let passEnd: number | null = null;
  for (const purchasedAt of passes) {
    passEnd = Math.max(passEnd ?? 0, purchasedAt) + PASS_DURATION_MS;
  }
  if (passEnd !== null) until = Math.max(until ?? 0, passEnd);

  return until;
}

async function call(method: "GET" | "DELETE", uid: string): Promise<Response> {
  return fetch(`${apiUrl()}/v1/subscribers/${encodeURIComponent(uid)}`, {
    method,
    headers: { Authorization: `Bearer ${REVENUECAT_SECRET_KEY.value()}`, Accept: "application/json" },
  });
}

/**
 * Reads the purchases of [uid] from RevenueCat and gives them the premium they pay for, or ends it.
 * RevenueCat creates the customer when it does not know them yet: only a user who bought, restored or
 * opened the premium is read, and never one without a profile (an account deleted, the test event of
 * the dashboard), whose customer would come back. Returns until when the premium lasts, null for none.
 */
export async function refreshPremiumOf(uid: string): Promise<number | null> {
  if (!(await db().collection(USERS).doc(uid).get()).exists) return null;
  const response = await call("GET", uid);
  if (!response.ok) {
    throw new Error(`RevenueCat answered ${response.status} for a subscriber`);
  }
  const { subscriber } = (await response.json()) as { subscriber?: Subscriber };
  const until = premiumUntilOf(subscriber ?? {}, SANDBOX_GIVES_PREMIUM);
  await setPremium(uid, until);
  return until !== null && until > Date.now() ? until : null;
}

/**
 * Deletes the customer [uid] from RevenueCat, with the account: their purchases stay with the store,
 * whose subscription keeps billing until the user cancels it there. Safe to call again: a customer
 * already gone is no error.
 */
export async function deleteRevenueCatCustomer(uid: string): Promise<void> {
  const response = await call("DELETE", uid);
  if (!response.ok && response.status !== 404) {
    throw new Error(`RevenueCat answered ${response.status} to a deletion`);
  }
}
