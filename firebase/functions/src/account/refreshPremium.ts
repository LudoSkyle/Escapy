import { logger } from "firebase-functions/v2";
import { Action } from "../core/actions";
import { requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { refreshPremiumOf } from "./revenueCat";

/**
 * Reads the purchases of the user who calls from RevenueCat and gives them their premium: called by
 * the app after a purchase or a restoration, and when the premium is shown, without waiting for the
 * notification of RevenueCat. A guest is not refused: the app asks them to link an account before
 * buying, and the server never keeps from anyone a premium they paid for. RevenueCat out of reach
 * is refused as `PURCHASES_UNAVAILABLE`: the app asks to try again, the premium left as it was.
 */
export const refreshPremium: Action = async (request): Promise<{ premiumUntilMs: number | null }> => {
  const uid = requireUid(request);
  try {
    return { premiumUntilMs: await refreshPremiumOf(uid) };
  } catch (error) {
    logger.error("The purchases of a user could not be read", { error });
    throw failure("unavailable", "PURCHASES_UNAVAILABLE", "RevenueCat could not be reached");
  }
};
