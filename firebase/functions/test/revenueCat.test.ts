import { signInAnonymously } from "firebase/auth";
import { Timestamp } from "firebase-admin/firestore";
import { afterEach, beforeEach, describe, expect, test } from "vitest";
import { PASS_DURATION_MS, premiumUntilOf } from "../src/account/revenueCat";
import { usersOf } from "../src/account/revenueCatWebhook";
import { KEPT_WHILE_PREMIUM } from "../src/scenario/scenario";
import { adminFirestore, clearEmulators, failureOf, FUNCTIONS_PORT, newClient, PROJECT_ID, REGION, TestClient } from "./support/emulators";
import { failRevenueCat, givePurchases, resetRevenueCat, revenueCatCalls } from "./support/revenueCat";

const DAY_MS = 24 * 60 * 60 * 1000;
const iso = (millis: number) => new Date(millis).toISOString();

describe("the premium bought", () => {
  const nowMs = Date.UTC(2026, 11, 4, 12);

  test("lasts until the latest expiry of a subscription, its grace period included", () => {
    const until = premiumUntilOf(
      {
        subscriptions: {
          "premium:monthly": { expires_date: iso(nowMs + 3 * DAY_MS), grace_period_expires_date: iso(nowMs + 5 * DAY_MS) },
          "fr.skyle.escapy.premium.yearly": { expires_date: iso(nowMs + 4 * DAY_MS) },
        },
      },
      false,
    );
    expect(until).toBe(nowMs + 5 * DAY_MS);
  });

  test("counts the pass of Google Play by its expiry, as a prepaid subscription", () => {
    expect(premiumUntilOf({ subscriptions: { "event_pass:week": { expires_date: iso(nowMs + 7 * DAY_MS) } } }, false)).toBe(nowMs + 7 * DAY_MS);
  });

  test("gives a week to each pass of the App Store, one bought before the end of another adding its week after it", () => {
    const pass = (purchasedAt: number) => ({ purchase_date: iso(purchasedAt) });
    const overlapping = premiumUntilOf({ non_subscriptions: { "fr.skyle.escapy.event_pass.week": [pass(nowMs + 2 * DAY_MS), pass(nowMs)] } }, false);
    const apart = premiumUntilOf({ non_subscriptions: { "fr.skyle.escapy.event_pass.week": [pass(nowMs), pass(nowMs + 20 * DAY_MS)] } }, false);
    expect(overlapping).toBe(nowMs + 2 * PASS_DURATION_MS);
    expect(apart).toBe(nowMs + 20 * DAY_MS + PASS_DURATION_MS);
  });

  test("leaves out a refunded purchase, a product the app does not sell, and a sandbox one unless it counts", () => {
    const subscriber = {
      subscriptions: {
        "premium:monthly": { expires_date: iso(nowMs + 3 * DAY_MS), refunded_at: iso(nowMs) },
        "other:monthly": { expires_date: iso(nowMs + 3 * DAY_MS) },
        "premium:yearly": { expires_date: iso(nowMs + 300 * DAY_MS), is_sandbox: true },
      },
      non_subscriptions: { "fr.skyle.escapy.other": [{ purchase_date: iso(nowMs) }] },
    };
    expect(premiumUntilOf(subscriber, false)).toBeNull();
    expect(premiumUntilOf(subscriber, true)).toBe(nowMs + 300 * DAY_MS);
    expect(premiumUntilOf({}, true)).toBeNull();
  });

  test("a notification is about each user it names, never twice, an anonymous id of RevenueCat apart", () => {
    expect(
      usersOf({
        app_user_id: "alice",
        original_app_user_id: "$RCAnonymousID:abc",
        aliases: ["alice", "$RCAnonymousID:abc"],
        transferred_from: ["bob"],
        transferred_to: ["alice"],
      }),
    ).toEqual(["alice", "bob"]);
  });
});

describe("the premium read from RevenueCat", () => {
  let clients: TestClient[] = [];
  const webhookUrl = `http://127.0.0.1:${FUNCTIONS_PORT}/${PROJECT_ID}/${REGION}/revenueCatWebhook`;

  async function user() {
    const client = newClient();
    const { user: signedIn } = await signInAnonymously(client.auth);
    await client.call("ensureProfile");
    clients.push(client);
    return Object.assign(client, { uid: signedIn.uid });
  }

  async function premiumOf(uid: string): Promise<number | undefined> {
    const premium = (await adminFirestore().collection("users").doc(uid).get()).data()?.premium as { until?: Timestamp } | undefined;
    return premium?.until?.toMillis();
  }

  function notify(event: unknown, authorization = "test-webhook-auth") {
    return fetch(webhookUrl, {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: authorization },
      body: JSON.stringify({ api_version: "1.0", event }),
    });
  }

  const monthly = (untilMs: number) => ({ subscriptions: { "premium:monthly": { expires_date: iso(untilMs) } } });

  beforeEach(async () => {
    await clearEmulators();
    await resetRevenueCat();
    clients = [];
  });

  afterEach(async () => {
    await Promise.all(clients.map((client) => client.close()));
  });

  test("the app reads the premium after a purchase, and a refund ends it", async () => {
    // Given
    const buyer = await user();
    await buyer.call("saveScenario", { scenarioId: "manor", title: "Le manoir", durationMinutes: 45, intro: "" });
    const untilMs = Date.now() + 30 * DAY_MS;
    await givePurchases(buyer.uid, monthly(untilMs));

    // When
    const bought = await buyer.call<{ premiumUntilMs: number | null }>("refreshPremium");
    const whilePremium = await premiumOf(buyer.uid);
    const keptWhilePremium = (await adminFirestore().collection("scenarios").doc("manor").get()).data()!.expiresAt as Timestamp;
    await givePurchases(buyer.uid, { subscriptions: { "premium:monthly": { expires_date: iso(untilMs), refunded_at: iso(Date.now()) } } });
    const refunded = await buyer.call<{ premiumUntilMs: number | null }>("refreshPremium");

    // Then
    expect(bought.premiumUntilMs).toBe(untilMs);
    expect(whilePremium).toBe(untilMs);
    expect(keptWhilePremium.isEqual(KEPT_WHILE_PREMIUM)).toBe(true);
    expect(refunded.premiumUntilMs).toBeNull();
    expect(await premiumOf(buyer.uid)).toBeUndefined();
  });

  test("a notification reads again each user it names, a transfer moving the premium from one to the other", async () => {
    // Given
    const from = await user();
    const to = await user();
    const untilMs = Date.now() + 30 * DAY_MS;
    await givePurchases(from.uid, monthly(untilMs));
    await notify({ type: "INITIAL_PURCHASE", app_user_id: from.uid });
    const before = await premiumOf(from.uid);
    await givePurchases(from.uid, {});
    await givePurchases(to.uid, monthly(untilMs));

    // When
    const response = await notify({ type: "TRANSFER", app_user_id: to.uid, transferred_from: [from.uid], transferred_to: [to.uid] });

    // Then
    expect(response.status).toBe(200);
    expect(before).toBe(untilMs);
    expect(await premiumOf(from.uid)).toBeUndefined();
    expect(await premiumOf(to.uid)).toBe(untilMs);
  });

  test("a notification without the value of the dashboard is refused, and one that fails is asked again", async () => {
    // Given
    const buyer = await user();
    await givePurchases(buyer.uid, monthly(Date.now() + 30 * DAY_MS));

    // When
    const forged = await notify({ type: "INITIAL_PURCHASE", app_user_id: buyer.uid }, "not-the-value");
    const callsAfterForged = await revenueCatCalls();
    await failRevenueCat(1);
    const failed = await notify({ type: "INITIAL_PURCHASE", app_user_id: buyer.uid });

    // Then
    expect(forged.status).toBe(401);
    expect(callsAfterForged).toEqual([]);
    expect(failed.status).toBe(500);
    expect(await premiumOf(buyer.uid)).toBeUndefined();
  });

  test("a user without a profile is never read at RevenueCat, which would bring their customer back", async () => {
    // Given
    const deleted = await user();
    await deleted.call("deleteAccount");
    const neverSetUp = newClient();
    await signInAnonymously(neverSetUp.auth);
    clients.push(neverSetUp);
    await resetRevenueCat();

    // When
    const notified = await notify({ type: "TEST", app_user_id: deleted.uid });
    const madeUp = await notify({ type: "TEST", app_user_id: "a-user-of-the-dashboard" });
    const refreshed = await neverSetUp.call<{ premiumUntilMs: number | null }>("refreshPremium");

    // Then
    expect(notified.status).toBe(200);
    expect(madeUp.status).toBe(200);
    expect(refreshed.premiumUntilMs).toBeNull();
    expect(await revenueCatCalls()).toEqual([]);
  });

  test("the app is told to try again when RevenueCat cannot be reached, the premium left as it was", async () => {
    // Given
    const buyer = await user();
    const untilMs = Date.now() + 30 * DAY_MS;
    await givePurchases(buyer.uid, monthly(untilMs));
    await buyer.call("refreshPremium");
    await failRevenueCat(1);

    // When
    const failed = await failureOf(buyer.call("refreshPremium"));

    // Then
    expect(failed).toEqual({ code: "functions/unavailable", reason: "PURCHASES_UNAVAILABLE" });
    expect(await premiumOf(buyer.uid)).toBe(untilMs);
  });

  test("the deletion of an account deletes its customer at RevenueCat", async () => {
    // Given
    const buyer = await user();
    await givePurchases(buyer.uid, monthly(Date.now() + 30 * DAY_MS));

    // When
    await buyer.call("deleteAccount");

    // Then
    expect(await revenueCatCalls()).toContain(`DELETE ${buyer.uid}`);
  });
});
