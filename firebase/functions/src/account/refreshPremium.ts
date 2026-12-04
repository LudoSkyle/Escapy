import { Action } from "../core/actions";
import { requireUid } from "../core/auth";
import { refreshPremiumOf } from "./revenueCat";

/**
 * Reads the purchases of the user who calls from RevenueCat and gives them their premium: called by
 * the app after a purchase or a restoration, and when the premium is shown, without waiting for the
 * notification of RevenueCat. A guest is not refused: the app asks them to link an account before
 * buying, and the server never keeps from anyone a premium they paid for.
 */
export const refreshPremium: Action = async (request): Promise<{ premiumUntilMs: number | null }> => {
  const uid = requireUid(request);
  return { premiumUntilMs: await refreshPremiumOf(uid) };
};
