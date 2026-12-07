package fr.skyle.escapy.domain.mapper

import fr.skyle.escapy.data.model.StoredJournalEntry
import fr.skyle.escapy.domain.model.JournalEntry
import fr.skyle.escapy.domain.model.JournalEvent
import fr.skyle.escapy.domain.model.JournalUser
import fr.skyle.escapy.domain.model.UnlockCause

/** The entry as the game master reads it; null for a kind of entry this version does not know. */
internal fun StoredJournalEntry.toJournalEntry(currentUserId: String): JournalEntry? {
    val user = userId?.let { id -> JournalUser(userId = id, username = username.orEmpty(), isCurrentUser = id == currentUserId) }
    val event = when (type) {
        "ANSWER" -> user?.let { author -> JournalEvent.Answer(user = author, answer = answer.orEmpty(), isCorrect = correct == true) }
        "MISSION_VALIDATED" -> user?.let { master -> JournalEvent.Validated(user = master) }
        "QR_SCANNED" -> user?.let { scanner -> JournalEvent.QrScanned(user = scanner) }
        "MISSION_CLOSED" -> JournalEvent.Closed
        "MISSION_UNLOCKED" -> when (cause) {
            "ON_START" -> UnlockCause.OnStart
            "AFTER_MISSION" -> UnlockCause.AfterMission(missionTitle = afterMissionTitle.orEmpty())
            "MANUAL" -> UnlockCause.Manual
            "CHAT_KEYWORD" -> user?.let { author -> UnlockCause.ChatKeyword(user = author, keyword = keyword.orEmpty()) }
            "QR_SCAN" -> user?.let { scanner -> UnlockCause.QrScan(user = scanner) }
            else -> null
        }?.let { unlockCause -> JournalEvent.Unlocked(cause = unlockCause) }
        else -> null
    } ?: return null
    return JournalEntry(id = id, atMs = atMs, missionId = missionId, missionTitle = missionTitle, event = event)
}
