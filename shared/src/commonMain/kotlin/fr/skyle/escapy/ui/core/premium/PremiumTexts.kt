package fr.skyle.escapy.ui.core.premium

import androidx.compose.runtime.Composable
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.date_numeric
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** The day, the month and the year of [instant] on the calendar of the device, in two digits but the year. */
fun dateParts(instant: Instant, timeZone: TimeZone = TimeZone.currentSystemDefault()): List<String> {
    val date = instant.toLocalDateTime(timeZone).date
    return listOf(
        date.day.toString().padStart(2, '0'),
        date.month.number.toString().padStart(2, '0'),
        date.year.toString(),
    )
}

/** The date of [instant], written as the language of the app writes a date in numbers: 14/01/2027. */
@Composable
fun numericDate(instant: Instant): String {
    val (day, month, year) = dateParts(instant = instant)
    return stringResource(Res.string.date_numeric, day, month, year)
}
