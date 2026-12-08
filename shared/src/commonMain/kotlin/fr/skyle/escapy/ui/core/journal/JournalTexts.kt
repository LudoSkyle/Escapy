package fr.skyle.escapy.ui.core.journal

import androidx.compose.runtime.Composable
import fr.skyle.escapy.domain.model.JournalEntry
import fr.skyle.escapy.domain.model.JournalEvent
import fr.skyle.escapy.domain.model.JournalUser
import fr.skyle.escapy.domain.model.UnlockCause
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.journal_answer
import fr.skyle.escapy.resources.journal_closed
import fr.skyle.escapy.resources.journal_qr_scanned
import fr.skyle.escapy.resources.journal_unlocked_after
import fr.skyle.escapy.resources.journal_unlocked_keyword
import fr.skyle.escapy.resources.journal_unlocked_manual
import fr.skyle.escapy.resources.journal_unlocked_qr
import fr.skyle.escapy.resources.journal_unlocked_start
import fr.skyle.escapy.resources.journal_validated
import fr.skyle.escapy.resources.waiting_room_you
import fr.skyle.escapy.ui.core.game.memberName
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/** What an entry of the journal tells, in a sentence. */
@Composable
fun journalEntryText(entry: JournalEntry): String =
    when (val event = entry.event) {
        is JournalEvent.Answer -> stringResource(Res.string.journal_answer, userName(event.user), event.answer, entry.missionTitle)
        is JournalEvent.Validated -> stringResource(Res.string.journal_validated, entry.missionTitle, userName(event.user))
        is JournalEvent.QrScanned -> stringResource(Res.string.journal_qr_scanned, entry.missionTitle, userName(event.user))
        JournalEvent.Closed -> stringResource(Res.string.journal_closed, entry.missionTitle)
        is JournalEvent.Unlocked -> when (val cause = event.cause) {
            UnlockCause.OnStart -> stringResource(Res.string.journal_unlocked_start, entry.missionTitle)
            UnlockCause.Manual -> stringResource(Res.string.journal_unlocked_manual, entry.missionTitle)
            is UnlockCause.AfterMission -> stringResource(Res.string.journal_unlocked_after, entry.missionTitle, cause.missionTitle)
            is UnlockCause.ChatKeyword -> stringResource(Res.string.journal_unlocked_keyword, entry.missionTitle, userName(cause.user), cause.keyword)
            is UnlockCause.QrScan -> stringResource(Res.string.journal_unlocked_qr, entry.missionTitle, userName(cause.user))
        }
    }

@Composable
private fun userName(user: JournalUser): String =
    if (user.isCurrentUser) stringResource(Res.string.waiting_room_you, user.username) else memberName(username = user.username)

/**
 * The time of day of a server time, on the clock of the device: 21:04:37 in the journal, where the
 * order of the answers counts, 21:04 for a hint, as a clock shows it.
 */
fun timeOfDay(atMs: Long, timeZone: TimeZone = TimeZone.currentSystemDefault(), withSeconds: Boolean = true): String {
    val time = Instant.fromEpochMilliseconds(atMs).toLocalDateTime(timeZone).time
    val parts = if (withSeconds) listOf(time.hour, time.minute, time.second) else listOf(time.hour, time.minute)
    return parts.joinToString(":") { part -> part.toString().padStart(2, '0') }
}
