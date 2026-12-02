package fr.skyle.escapy.domain.mapper

import fr.skyle.escapy.data.model.StoredHintTrigger
import fr.skyle.escapy.data.model.StoredPreparedHint
import fr.skyle.escapy.data.model.StoredScenario
import fr.skyle.escapy.domain.model.HintTrigger
import fr.skyle.escapy.domain.model.MissionDraft
import fr.skyle.escapy.domain.model.MissionTrigger
import fr.skyle.escapy.domain.model.PreparedHint
import fr.skyle.escapy.domain.model.Scenario
import fr.skyle.escapy.domain.validation.MissionRules
import kotlin.time.Instant

internal fun StoredScenario.toScenario(currentUserId: String): Scenario =
    Scenario(
        id = id,
        title = title,
        durationMinutes = durationMinutes,
        hintLimit = hintLimit,
        introSound = introSound,
        intro = intro,
        epilogueWon = epilogueWon,
        epilogueLost = epilogueLost,
        character = character?.toStoryCharacter(),
        missions = missions.map { mission -> mission.toMission(currentUserId = currentUserId) },
        hints = hints.map { hint -> hint.toPreparedHint() },
        expiresAt = expiresAtMs?.let { millis -> Instant.fromEpochMilliseconds(millis) },
    )

/** The trigger of a mission as the server reads it: its type, the mission it follows, its keywords. */
internal val MissionDraft.triggerType: String
    get() = when (trigger) {
        MissionTrigger.Manual -> "MANUAL"
        MissionTrigger.OnStart -> "ON_START"
        is MissionTrigger.AfterMission -> "AFTER_MISSION"
        is MissionTrigger.ChatKeyword -> "CHAT_KEYWORD"
        MissionTrigger.QrScan -> "QR_SCAN"
        // MissionRules never lets one be sent
        MissionTrigger.Unknown -> error("A trigger of a newer version is never saved")
    }

internal val MissionDraft.triggerMissionId: String?
    get() = (trigger as? MissionTrigger.AfterMission)?.missionId

internal val MissionDraft.triggerKeywords: List<String>
    get() = (trigger as? MissionTrigger.ChatKeyword)?.let { chat -> MissionRules.cleanAnswers(chat.keywords) }.orEmpty()

internal fun StoredPreparedHint.toPreparedHint(): PreparedHint =
    PreparedHint(
        id = id,
        text = text,
        imagePath = imagePath,
        isSent = isSent,
        missionId = missionId,
        trigger = trigger?.toHintTrigger(),
        isTriggerCancelled = isTriggerCancelled,
    )

/** A trigger as stored: one whose type or values this version does not know reads as unknown. */
internal fun StoredHintTrigger.toHintTrigger(): HintTrigger {
    val minutes = minutes
    val missionId = missionId
    return when {
        type == AFTER_PLAY && minutes != null -> HintTrigger.AfterPlay(minutes = minutes, unlessMissionId = unlessMissionId)
        type == BEFORE_END && minutes != null -> HintTrigger.BeforeEnd(minutes = minutes, unlessMissionId = unlessMissionId)
        type == AFTER_MISSION && missionId != null -> HintTrigger.AfterMission(missionId = missionId)
        else -> HintTrigger.Unknown
    }
}

/** A trigger as stored; an unknown one is never saved. */
internal fun HintTrigger.toStoredHintTrigger(): StoredHintTrigger =
    when (this) {
        is HintTrigger.AfterPlay -> StoredHintTrigger(type = AFTER_PLAY, minutes = minutes, missionId = null, unlessMissionId = unlessMissionId)
        is HintTrigger.BeforeEnd -> StoredHintTrigger(type = BEFORE_END, minutes = minutes, missionId = null, unlessMissionId = unlessMissionId)
        is HintTrigger.AfterMission -> StoredHintTrigger(type = AFTER_MISSION, minutes = null, missionId = missionId)
        HintTrigger.Unknown -> throw IllegalArgumentException("An unknown trigger is never saved")
    }

private const val AFTER_PLAY = "AFTER_PLAY"
private const val BEFORE_END = "BEFORE_END"
private const val AFTER_MISSION = "AFTER_MISSION"
