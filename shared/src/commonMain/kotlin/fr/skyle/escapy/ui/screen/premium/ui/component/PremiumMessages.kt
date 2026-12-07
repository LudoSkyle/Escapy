package fr.skyle.escapy.ui.screen.premium.ui.component

import androidx.compose.runtime.Composable
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.error_network
import fr.skyle.escapy.resources.premium_already_purchased
import fr.skyle.escapy.resources.premium_failed
import fr.skyle.escapy.resources.premium_nothing_to_restore
import fr.skyle.escapy.resources.premium_pending
import fr.skyle.escapy.resources.premium_purchase_arriving
import fr.skyle.escapy.resources.premium_purchased
import fr.skyle.escapy.resources.premium_restore_arriving
import fr.skyle.escapy.resources.premium_restored
import fr.skyle.escapy.resources.premium_unavailable
import fr.skyle.escapy.ui.screen.premium.ui.model.PremiumMessage
import org.jetbrains.compose.resources.stringResource

/** The text of each message of the premium screen, read in the composition, for a snackbar shown from a coroutine. */
@Composable
fun premiumMessages(): Map<PremiumMessage, String> =
    PremiumMessage.entries.associateWith { message ->
        stringResource(
            when (message) {
                PremiumMessage.PURCHASED -> Res.string.premium_purchased
                PremiumMessage.PURCHASE_ARRIVING -> Res.string.premium_purchase_arriving
                PremiumMessage.RESTORED -> Res.string.premium_restored
                PremiumMessage.NOTHING_TO_RESTORE -> Res.string.premium_nothing_to_restore
                PremiumMessage.RESTORE_ARRIVING -> Res.string.premium_restore_arriving
                PremiumMessage.PENDING -> Res.string.premium_pending
                PremiumMessage.ALREADY_PURCHASED -> Res.string.premium_already_purchased
                PremiumMessage.UNAVAILABLE -> Res.string.premium_unavailable
                PremiumMessage.NETWORK -> Res.string.error_network
                PremiumMessage.FAILED -> Res.string.premium_failed
            },
        )
    }
