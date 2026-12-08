import { FieldValue, Timestamp } from "firebase-admin/firestore";
import { Action } from "../core/actions";
import { requestData, requireExistingAccount, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { db } from "../core/firestore";
import { validateDurationMinutes, validateGameTitle } from "../game/game";
import { validateHintLimit } from "../game/hint";
import {
  expiresAtFrom,
  INTRO_SOUNDS,
  isExpired,
  scenarioOf,
  readKeeping,
  scenarioLimitOf,
  validateCharacter,
  validateEpilogue,
  validateIntro,
  validateScenarioId,
  validateSound,
} from "./scenario";

/**
 * Creates or changes the title, the duration, the intro, the limit of hints (`hintLimit`, none or 1
 * to 20), the sound of the intro (`introSound`), the epilogues of a victory and of a defeat
 * (`epilogueWon`, `epilogueLost`) and the character (`character`, none or a name and an avatar) of a
 * scenario of the user who calls; each of the last five is left as it is when left out. The
 * app chooses the id: sent again, a creation creates nothing twice. Every change keeps the scenario
 * 48 hours more; an expired scenario is no longer changed, as if gone.
 */
export const saveScenario: Action = async (request): Promise<{ scenarioId: string }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const scenarioId = validateScenarioId(data.scenarioId);
  const title = validateGameTitle(data.title);
  const durationMinutes = validateDurationMinutes(data.durationMinutes);
  const intro = validateIntro(data.intro ?? "");
  // Left out by an app before the limit of hints: the scenario keeps its own
  const hintLimit = data.hintLimit === undefined ? undefined : validateHintLimit(data.hintLimit);
  // Left out by an app before the epilogues and the character: the scenario keeps its own
  const epilogueWon = data.epilogueWon === undefined ? undefined : validateEpilogue(data.epilogueWon);
  const epilogueLost = data.epilogueLost === undefined ? undefined : validateEpilogue(data.epilogueLost);
  const character = data.character === undefined ? undefined : validateCharacter(data.character);
  await requireExistingAccount(uid);

  await db().runTransaction(async (transaction) => {
    const nowMs = Date.now();
    const scenario = scenarioOf(scenarioId);
    const existing = (await transaction.get(scenario)).data();
    const keeping = await readKeeping(transaction, uid, nowMs);
    if (existing && (existing.ownerId !== uid || isExpired(existing, nowMs))) {
      throw failure("not-found", "SCENARIO_NOT_FOUND", "No scenario of this user has this id");
    }
    // Left out by an app before the sound of the intro: the scenario keeps its own
    const introSound = data.introSound === undefined ? undefined : validateSound(data.introSound, INTRO_SOUNDS, existing?.introSound);
    const change = {
      title,
      durationMinutes,
      intro,
      ...(hintLimit === undefined ? {} : { hintLimit }),
      ...(introSound === undefined ? {} : { introSound }),
      ...(epilogueWon === undefined ? {} : { epilogueWon }),
      ...(epilogueLost === undefined ? {} : { epilogueLost }),
      ...(character === undefined ? {} : { character }),
      updatedAt: FieldValue.serverTimestamp(),
      expiresAt: expiresAtFrom(nowMs, keeping, existing?.expiresAt as Timestamp | undefined),
    };
    if (existing) {
      transaction.update(scenario, change);
      return;
    }
    const limit = scenarioLimitOf(keeping);
    if (keeping.kept >= limit) {
      throw failure("resource-exhausted", "TOO_MANY_SCENARIOS", `This user keeps ${limit} scenarios at most`);
    }
    transaction.create(scenario, { ...change, ownerId: uid, missions: [], createdAt: FieldValue.serverTimestamp() });
  });
  return { scenarioId };
};
