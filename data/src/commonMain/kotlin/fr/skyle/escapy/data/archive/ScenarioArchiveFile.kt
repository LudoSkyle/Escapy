package fr.skyle.escapy.data.archive

import kotlinx.serialization.Serializable

/**
 * The scenario.json of an archive of a scenario, written for a person to read and edit: the settings,
 * the missions and the hints of the scenario, in their order, the image of a hint by its path in the
 * archive. Neither the owner nor the dates: an archive imported makes a new scenario. A key this
 * version does not know is ignored; a newer [version] is refused.
 */
@Serializable
internal data class ScenarioArchiveFile(
    val format: String = "",
    val version: Int = 0,
    val title: String = "",
    val durationMinutes: Int = 0,
    // The hints a game made from it may send at most, null for none
    val hintLimit: Int? = null,
    val intro: String = "",
    // A sound of the app: GONG, SUSPENSE, BELLS, or null
    val introSound: String? = null,
    val epilogueWon: String = "",
    val epilogueLost: String = "",
    val character: ArchiveCharacter? = null,
    val missions: List<ArchiveMission> = emptyList(),
    val hints: List<ArchiveHint> = emptyList(),
)

@Serializable
internal data class ArchiveCharacter(
    val name: String = "",
    val avatarId: Int = 1,
)

/**
 * A mission: its [type] CODE (digits), TEXT (a word) or QR (a printed code), and what makes it visible.
 * The codes of its QR codes, kept so that printed ones still work once imported again.
 */
@Serializable
internal data class ArchiveMission(
    val id: String = "",
    val title: String = "",
    val statement: String = "",
    val type: String = "",
    val answers: List<String> = emptyList(),
    val trigger: ArchiveMissionTrigger = ArchiveMissionTrigger(),
    val isFinal: Boolean = false,
    // The wrong answers it takes at most before it closes, left out for no limit
    val maxAttempts: Int? = null,
    val solveQrToken: String? = null,
    val unlockQrToken: String? = null,
)

/** MANUAL, ON_START, AFTER_MISSION (with [missionId]), CHAT_KEYWORD (with [keywords]) or QR_SCAN. */
@Serializable
internal data class ArchiveMissionTrigger(
    val type: String = "MANUAL",
    val missionId: String? = null,
    val keywords: List<String>? = null,
)

/** A prepared hint: a text, or the image at [image] in the archive with a caption that may be empty. */
@Serializable
internal data class ArchiveHint(
    val id: String = "",
    val text: String = "",
    val image: String? = null,
    val missionId: String? = null,
    val trigger: ArchiveHintTrigger? = null,
)

/** AFTER_PLAY or BEFORE_END (with [minutes], maybe [unlessMissionId]), or AFTER_MISSION (with [missionId]). */
@Serializable
internal data class ArchiveHintTrigger(
    val type: String = "",
    val minutes: Int? = null,
    val missionId: String? = null,
    val unlessMissionId: String? = null,
)
