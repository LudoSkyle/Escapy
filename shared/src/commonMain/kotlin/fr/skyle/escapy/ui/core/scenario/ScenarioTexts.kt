package fr.skyle.escapy.ui.core.scenario

import androidx.compose.runtime.Composable
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.scenario_expires_in
import fr.skyle.escapy.resources.scenario_expires_soon
import kotlin.time.Instant
import org.jetbrains.compose.resources.stringResource

/** The hours a scenario is still kept at [now], rounded up; 0 within its last hour. */
fun hoursLeft(expiresAt: Instant?, now: Instant): Int? {
    val minutes = ((expiresAt ?: return null) - now).inWholeMinutes
    return if (minutes < MINUTES_PER_HOUR) 0 else ((minutes + MINUTES_PER_HOUR - 1) / MINUTES_PER_HOUR).toInt()
}

private const val MINUTES_PER_HOUR = 60L

/** How long a scenario is still kept: by the clock of the device, shown only, the server deciding. */
@Composable
fun expiryText(hoursLeft: Int?): String? =
    when {
        hoursLeft == null -> null
        hoursLeft <= 0 -> stringResource(Res.string.scenario_expires_soon)
        else -> stringResource(Res.string.scenario_expires_in, hoursLeft.toString())
    }
