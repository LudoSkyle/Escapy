import { db, JOIN_ATTEMPTS, USERS } from "../core/firestore";
import { SCENARIOS } from "../scenario/scenario";
import { removeUserFromGames } from "../game/gameData";
import { deleteRevenueCatCustomer } from "./revenueCat";

/**
 * Deletes everything that belongs to a user, before their account. Safe to run again after a
 * failure. Each new kind of data of a user (games they run or play, scenarios, files) adds its
 * deletion here, in the lot that creates it.
 */
export async function deleteUserData(uid: string): Promise<void> {
  // The games first: they show the name of the user, read from the profile
  await removeUserFromGames(uid);
  // delete() succeeds when the document is already gone
  await db().collection(JOIN_ATTEMPTS).doc(uid).delete();
  // Their scenarios, expired ones included: nothing else points to them
  const scenarios = await db().collection(SCENARIOS).where("ownerId", "==", uid).get();
  await Promise.all(scenarios.docs.map((scenario) => scenario.ref.delete()));
  // Their customer of the premium, at RevenueCat: the store keeps their purchases, and a subscription
  // keeps billing until they cancel it there
  await deleteRevenueCatCustomer(uid);
  // The profile with its subcollections, such as the list of their games
  await db().recursiveDelete(db().collection(USERS).doc(uid));
}
