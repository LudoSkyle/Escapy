package fr.skyle.escapy.data.document

import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable

/** scenarios/{scenarioId}: a game prepared ahead, missions and answers included, read by its owner only. */
@Serializable
internal data class ScenarioDocument(
    val ownerId: String = "",
    val title: String = "",
    val durationMinutes: Int = 0,
    val intro: String = "",
    // The hints a game made from it may send at most, null for none
    val hintLimit: Int? = null,
    // The ambience of its games and the sound of their intro: ids of the app, maybe unknown
    val ambience: String? = null,
    val introSound: String? = null,
    // In their order
    val missions: List<ScenarioMissionDocument> = emptyList(),
    // The hints prepared, in their order
    val hints: List<ScenarioHintDocument> = emptyList(),
    // Pushed back 48 hours by each change; the TTL deletes the scenario some time after
    val expiresAt: Timestamp? = null,
)

/**
 * A hint prepared in a scenario: a text, or an image (scenarios/{id}/hints/{hintId}.jpg) with a caption,
 * and what sends it on its own in a game, if anything.
 */
@Serializable
internal data class ScenarioHintDocument(
    val id: String = "",
    val text: String = "",
    val hasImage: Boolean = false,
    // The mission it helps with, if any: the hints of a mission are its tiers, in their order
    val missionId: String? = null,
    val trigger: HintTriggerDocument? = null,
)

/** A mission of a scenario: the mission of a game as written, before any game. */
@Serializable
internal data class ScenarioMissionDocument(
    val id: String = "",
    val title: String = "",
    val statement: String = "",
    val type: String = "",
    val answers: List<String> = emptyList(),
    val codeLength: Int? = null,
    val trigger: TriggerDocument = TriggerDocument(),
    val isFinal: Boolean = false,
    val solveQrToken: String? = null,
    val unlockQrToken: String? = null,
)
