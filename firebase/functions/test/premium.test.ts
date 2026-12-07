import { signInAnonymously } from "firebase/auth";
import { Timestamp } from "firebase-admin/firestore";
import { afterEach, beforeEach, describe, expect, test } from "vitest";
import { endPremiumsBefore } from "../src/account/endPremiums";
import { setPremium } from "../src/account/premium";
import { FREE_ACTIVE_GAMES, PREMIUM_ACTIVE_GAMES } from "../src/game/game";
import {
  expiresAtFrom,
  FREE_SCENARIOS_PER_USER,
  KEPT_WHILE_PREMIUM,
  PREMIUM_SCENARIOS_PER_USER,
  SCENARIO_LIFETIME_MS,
} from "../src/scenario/scenario";
import { adminFirestore, clearEmulators, failureOf, newClient, TestClient } from "./support/emulators";
import { failRevenueCat, givePurchases, resetRevenueCat } from "./support/revenueCat";

const SCENARIO = { title: "Le manoir", durationMinutes: 45, intro: "Minuit sonne au manoir." };
const NEW_GAME = { title: "Le manoir", durationMinutes: 60 };
const DAY_MS = 24 * 60 * 60 * 1000;

describe("premium", () => {
  let clients: TestClient[] = [];

  async function user() {
    const client = newClient();
    const { user: signedIn } = await signInAnonymously(client.auth);
    await client.call("ensureProfile");
    clients.push(client);
    return Object.assign(client, { uid: signedIn.uid });
  }

  function profile(uid: string) {
    return adminFirestore().collection("users").doc(uid);
  }

  function scenario(scenarioId: string) {
    return adminFirestore().collection("scenarios").doc(scenarioId);
  }

  async function expiresAtOf(scenarioId: string): Promise<number> {
    return ((await scenario(scenarioId).get()).data()!.expiresAt as Timestamp).toMillis();
  }

  /** Expects [actual] to be [lifetime] after a moment between [before] and now. */
  function expectFrom(actual: number, before: number) {
    expect(actual).toBeGreaterThanOrEqual(before + SCENARIO_LIFETIME_MS);
    expect(actual).toBeLessThanOrEqual(Date.now() + SCENARIO_LIFETIME_MS);
  }

  beforeEach(async () => {
    await clearEmulators();
    clients = [];
    // The code under test runs here, on the Admin SDK of the tests, and asks the stub of RevenueCat
    adminFirestore();
    process.env.REVENUECAT_API_URL = "http://127.0.0.1:9996";
    process.env.REVENUECAT_SECRET_KEY = "test-revenuecat-secret";
    await resetRevenueCat();
  });

  afterEach(async () => {
    await Promise.all(clients.map((client) => client.close()));
  });

  test("a premium user keeps their scenarios while premium, then 48 hours after it ends", async () => {
    // Given
    const owner = await user();
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO });

    // When
    await setPremium(owner.uid, Date.now() + 30 * DAY_MS);
    const whilePremium = await expiresAtOf("manor");
    await owner.call("saveScenario", { scenarioId: "attic", ...SCENARIO });
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, title: "Le manoir hanté" });
    const afterChange = await expiresAtOf("manor");
    const before = Date.now();
    await setPremium(owner.uid, null);

    // Then
    expect(whilePremium).toBe(KEPT_WHILE_PREMIUM.toMillis());
    expect(afterChange).toBe(KEPT_WHILE_PREMIUM.toMillis());
    expectFrom(await expiresAtOf("manor"), before);
    expectFrom(await expiresAtOf("attic"), before);
    expect((await profile(owner.uid).get()).data()!.premium).toBeUndefined();
  });

  test("a premium that starts keeps the scenarios still kept, never one already expired nor another user's", async () => {
    // Given
    const owner = await user();
    const other = await user();
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO });
    await owner.call("saveScenario", { scenarioId: "attic", ...SCENARIO });
    await other.call("saveScenario", { scenarioId: "cellar", ...SCENARIO });
    const expired = Timestamp.fromMillis(Date.now() - 1000);
    await scenario("attic").update({ expiresAt: expired });
    const cellarBefore = await expiresAtOf("cellar");

    // When
    await setPremium(owner.uid, Date.now() + 30 * DAY_MS);

    // Then
    expect(await expiresAtOf("manor")).toBe(KEPT_WHILE_PREMIUM.toMillis());
    expect(await expiresAtOf("attic")).toBe(expired.toMillis());
    expect(await expiresAtOf("cellar")).toBe(cellarBefore);
  });

  test("a premium whose time is past ends as it is swept and its scenarios start counting down", async () => {
    // Given
    const ended = await user();
    const current = await user();
    await ended.call("saveScenario", { scenarioId: "manor", ...SCENARIO });
    await current.call("saveScenario", { scenarioId: "attic", ...SCENARIO });
    await setPremium(ended.uid, Date.now() + 30 * DAY_MS);
    await setPremium(current.uid, Date.now() + 30 * DAY_MS);
    // The renewal that never came: the time of the premium is past
    await profile(ended.uid).update({ "premium.until": Timestamp.fromMillis(Date.now() - 1000) });

    // When
    const before = Date.now();
    const count = await endPremiumsBefore(Timestamp.now());

    // Then
    expect(count).toBe(1);
    expectFrom(await expiresAtOf("manor"), before);
    expect((await profile(ended.uid).get()).data()!.premium).toBeUndefined();
    expect(await expiresAtOf("attic")).toBe(KEPT_WHILE_PREMIUM.toMillis());
    expect((await profile(current.uid).get()).data()!.premium).toBeDefined();
  });

  test("a premium renewed by the store without notice is renewed as it is swept", async () => {
    // Given
    const owner = await user();
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO });
    await setPremium(owner.uid, Date.now() + 30 * DAY_MS);
    await profile(owner.uid).update({ "premium.until": Timestamp.fromMillis(Date.now() - 1000) });
    const renewedUntil = Date.now() + 30 * DAY_MS;
    await givePurchases(owner.uid, { subscriptions: { "premium:monthly": { expires_date: new Date(renewedUntil).toISOString() } } });

    // When
    await endPremiumsBefore(Timestamp.now());

    // Then
    expect(((await profile(owner.uid).get()).data()!.premium.until as Timestamp).toMillis()).toBe(renewedUntil);
    expect(await expiresAtOf("manor")).toBe(KEPT_WHILE_PREMIUM.toMillis());
  });

  test("a past premium RevenueCat cannot be asked about waits for the next sweep then ends days later", async () => {
    // Given
    const recent = await user();
    const old = await user();
    await setPremium(recent.uid, Date.now() + 30 * DAY_MS);
    await setPremium(old.uid, Date.now() + 30 * DAY_MS);
    await profile(recent.uid).update({ "premium.until": Timestamp.fromMillis(Date.now() - 1000) });
    await profile(old.uid).update({ "premium.until": Timestamp.fromMillis(Date.now() - 4 * DAY_MS) });
    await failRevenueCat(2);

    // When
    await endPremiumsBefore(Timestamp.now());

    // Then
    expect((await profile(recent.uid).get()).data()!.premium).toBeDefined();
    expect((await profile(old.uid).get()).data()!.premium).toBeUndefined();
  });

  test("a premium renewed after its time passed unswept keeps again a scenario changed meanwhile", async () => {
    // Given
    const owner = await user();
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO });
    await setPremium(owner.uid, Date.now() + 30 * DAY_MS);
    // The renewal is late: the time of the premium is past, the sweep has not ended it yet
    await profile(owner.uid).update({ "premium.until": Timestamp.fromMillis(Date.now() - 1000) });
    await owner.call("saveScenario", { scenarioId: "manor", ...SCENARIO, title: "Le manoir hanté" });
    const meanwhile = await expiresAtOf("manor");

    // When
    await setPremium(owner.uid, Date.now() + 30 * DAY_MS);

    // Then
    expect(meanwhile).toBeLessThan(KEPT_WHILE_PREMIUM.toMillis());
    expect(await expiresAtOf("manor")).toBe(KEPT_WHILE_PREMIUM.toMillis());
  });

  test("a premium for an account without a profile writes nothing", async () => {
    // When
    await setPremium("ghost", Date.now() + 30 * DAY_MS);

    // Then
    expect((await profile("ghost").get()).exists).toBe(false);
  });

  test("a free user keeps their scenarios, a premium one more, and a deletion frees a place at once", async () => {
    // Given
    const owner = await user();
    for (let index = 0; index < FREE_SCENARIOS_PER_USER; index++) {
      await owner.call("saveScenario", { scenarioId: `s${index}`, ...SCENARIO });
    }

    // When
    const overFree = await failureOf(owner.call("saveScenario", { scenarioId: "more", ...SCENARIO }));
    const importOverFree = await failureOf(owner.call("importScenario", { scenarioId: "imported", ...SCENARIO, missions: [], hints: [] }));
    await owner.call("deleteScenario", { scenarioId: "s0" });
    await owner.call("saveScenario", { scenarioId: "more", ...SCENARIO });
    await setPremium(owner.uid, Date.now() + 30 * DAY_MS);
    for (let index = FREE_SCENARIOS_PER_USER; index < PREMIUM_SCENARIOS_PER_USER; index++) {
      await owner.call("saveScenario", { scenarioId: `p${index}`, ...SCENARIO });
    }
    const overPremium = await failureOf(owner.call("saveScenario", { scenarioId: "last", ...SCENARIO }));

    // Then
    for (const refusal of [overFree, importOverFree, overPremium]) {
      expect(refusal).toEqual({ code: "functions/resource-exhausted", reason: "TOO_MANY_SCENARIOS" });
    }
    expect((await scenario("more").get()).exists).toBe(true);
    expect((await scenario("imported").get()).exists).toBe(false);
  });

  test("a free game master runs their games at once, a premium one more", async () => {
    // Given
    const master = await user();
    for (let index = 0; index < FREE_ACTIVE_GAMES; index++) {
      await master.call("createGame", NEW_GAME);
    }

    // When
    const overFree = await failureOf(master.call("createGame", NEW_GAME));
    await setPremium(master.uid, Date.now() + 30 * DAY_MS);
    for (let index = FREE_ACTIVE_GAMES; index < PREMIUM_ACTIVE_GAMES; index++) {
      await master.call("createGame", NEW_GAME);
    }
    const overPremium = await failureOf(master.call("createGame", NEW_GAME));

    // Then
    for (const refusal of [overFree, overPremium]) {
      expect(refusal).toEqual({ code: "functions/resource-exhausted", reason: "TOO_MANY_GAMES" });
    }
  });

  test("a free user over the limit after a premium still changes a scenario and starts a game from it", async () => {
    // Given
    const owner = await user();
    await setPremium(owner.uid, Date.now() + 30 * DAY_MS);
    for (let index = 0; index <= FREE_SCENARIOS_PER_USER; index++) {
      await owner.call("saveScenario", { scenarioId: `s${index}`, ...SCENARIO });
    }
    await setPremium(owner.uid, null);

    // When
    await owner.call("saveScenario", { scenarioId: "s0", ...SCENARIO, title: "Le manoir hanté" });
    const { gameId } = await owner.call<{ gameId: string }>("createGame", { ...NEW_GAME, scenarioId: "s0" });

    // Then
    expect((await scenario("s0").get()).data()!.title).toBe("Le manoir hanté");
    expect((await adminFirestore().collection("games").doc(gameId).get()).exists).toBe(true);
  });

  test("a premium that ends leaves the games of its game master as they are", async () => {
    // Given
    const master = await user();
    await setPremium(master.uid, Date.now() + 30 * DAY_MS);
    const { gameId } = await master.call<{ gameId: string }>("createGame", NEW_GAME);
    await master.call("startGame", { gameId });

    // When
    await setPremium(master.uid, null);

    // Then
    expect((await adminFirestore().collection("games").doc(gameId).get()).data()!.status).toBe("RUNNING");
  });
});

describe("the expiry of a changed scenario", () => {
  const nowMs = Date.UTC(2026, 11, 4, 12);
  const later = Timestamp.fromMillis(nowMs + SCENARIO_LIFETIME_MS);
  const current = Timestamp.fromMillis(nowMs + 3 * 60 * 60 * 1000);

  test("is kept while premium", () => {
    expect(expiresAtFrom(nowMs, { premium: true, kept: PREMIUM_SCENARIOS_PER_USER }, current)).toEqual(KEPT_WHILE_PREMIUM);
  });

  test("moves 48 hours on for a free user within the limit, or a new scenario", () => {
    expect(expiresAtFrom(nowMs, { premium: false, kept: FREE_SCENARIOS_PER_USER }, current)).toEqual(later);
    expect(expiresAtFrom(nowMs, { premium: false, kept: FREE_SCENARIOS_PER_USER + 1 }, undefined)).toEqual(later);
  });

  test("stays as it is for a free user over the limit, once their premium ended", () => {
    expect(expiresAtFrom(nowMs, { premium: false, kept: FREE_SCENARIOS_PER_USER + 1 }, current)).toEqual(current);
  });

  test("starts counting down for a scenario still kept as premium, whose premium ended unswept", () => {
    expect(expiresAtFrom(nowMs, { premium: false, kept: FREE_SCENARIOS_PER_USER + 1 }, KEPT_WHILE_PREMIUM)).toEqual(later);
  });
});

