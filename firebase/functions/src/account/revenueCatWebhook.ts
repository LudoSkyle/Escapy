import { timingSafeEqual } from "node:crypto";
import { logger } from "firebase-functions/v2";
import { defineSecret } from "firebase-functions/params";
import { onRequest } from "firebase-functions/v2/https";
import { refreshPremiumOf, REVENUECAT_SECRET_KEY } from "./revenueCat";

/**
 * The value RevenueCat sends in the `Authorization` header of each notification, chosen by the user
 * in its dashboard and set with `firebase functions:secrets:set`.
 */
export const REVENUECAT_WEBHOOK_AUTH = defineSecret("REVENUECAT_WEBHOOK_AUTH");

/** A notification of RevenueCat: only the users it is about. */
interface WebhookEvent {
  type?: unknown;
  app_user_id?: unknown;
  original_app_user_id?: unknown;
  aliases?: unknown;
  transferred_from?: unknown;
  transferred_to?: unknown;
}

/** An id RevenueCat made up for a purchase before the app signed in: no user of the app. */
function isAppUser(id: unknown): id is string {
  return typeof id === "string" && id.length > 0 && !id.startsWith("$RCAnonymousID:");
}

/** The users a notification is about: all of them read again, a transfer moving a premium between two. */
export function usersOf(event: WebhookEvent): string[] {
  const lists = [event.aliases, event.transferred_from, event.transferred_to].map((list) => (Array.isArray(list) ? list : []));
  return [...new Set([event.app_user_id, event.original_app_user_id, ...lists.flat()].filter(isAppUser))];
}

function isAuthorized(header: string | undefined, expected: string): boolean {
  if (!header) return false;
  const given = Buffer.from(header);
  const wanted = Buffer.from(expected);
  return given.length === wanted.length && timingSafeEqual(given, wanted);
}

/**
 * Receives the notifications of RevenueCat (a purchase, a renewal, a refund, an end, a transfer) and
 * reads the purchases of each user they are about again, from RevenueCat: a notification only says
 * that something changed, never in which order. Done before answering, since a function may stop
 * once it answered; a failure answers 500, and RevenueCat sends it again later.
 */
export const revenueCatWebhook = onRequest({ secrets: [REVENUECAT_SECRET_KEY, REVENUECAT_WEBHOOK_AUTH] }, async (request, response) => {
  if (request.method !== "POST") {
    response.status(405).send("POST only");
    return;
  }
  if (!isAuthorized(request.get("Authorization"), REVENUECAT_WEBHOOK_AUTH.value())) {
    response.status(401).send("Unauthorized");
    return;
  }
  const event = (request.body as { event?: WebhookEvent } | undefined)?.event;
  if (!event || typeof event !== "object") {
    response.status(400).send("No event");
    return;
  }
  try {
    for (const uid of usersOf(event)) {
      await refreshPremiumOf(uid);
    }
    response.status(200).send("OK");
  } catch (error) {
    logger.error("A notification of RevenueCat failed", { type: event.type, error });
    response.status(500).send("Try again");
  }
});
