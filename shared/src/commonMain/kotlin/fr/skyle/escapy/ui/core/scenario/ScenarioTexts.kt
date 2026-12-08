package fr.skyle.escapy.ui.core.scenario

import androidx.compose.runtime.Composable
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.scenario_expires_in
import fr.skyle.escapy.resources.scenario_expires_soon
import fr.skyle.escapy.resources.scenario_kept_while_premium
import kotlin.time.Instant
import org.jetbrains.compose.resources.stringResource

/** The hours a scenario is still kept at [now], rounded up; 0 within its last hour. */
fun hoursLeft(expiresAt: Instant?, now: Instant): Int? {
    val minutes = ((expiresAt ?: return null) - now).inWholeMinutes
    return if (minutes < MINUTES_PER_HOUR) 0 else ((minutes + MINUTES_PER_HOUR - 1) / MINUTES_PER_HOUR).toInt()
}

private const val MINUTES_PER_HOUR = 60L

/**
 * How long a scenario is still kept, or that it is kept while its owner is premium: by the clock of the
 * device, shown only, the server deciding.
 */
@Composable
fun expiryText(hoursLeft: Int?, isKeptWhilePremium: Boolean): String? =
    when {
        isKeptWhilePremium -> stringResource(Res.string.scenario_kept_while_premium)
        hoursLeft == null -> null
        hoursLeft <= 0 -> stringResource(Res.string.scenario_expires_soon)
        else -> stringResource(Res.string.scenario_expires_in, hoursLeft.toString())
    }
