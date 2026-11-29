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
    // In their order
    val missions: List<ScenarioMissionDocument> = emptyList(),
    // Pushed back 48 hours by each change; the TTL deletes the scenario some time after
    val expiresAt: Timestamp? = null,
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
)
