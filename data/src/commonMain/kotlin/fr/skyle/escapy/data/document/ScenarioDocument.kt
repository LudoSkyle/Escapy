package fr.skyle.escapy.data.document

import dev.gitlive.firebase.firestore.Timestamp
import fr.skyle.escapy.data.model.StoredCharacter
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
    // The sound of the intro of its games: an id of the app, maybe unknown
    val introSound: String? = null,
    // Shown at the end of its games, after a victory or a defeat; maybe empty
    val epilogueWon: String = "",
    val epilogueLost: String = "",
    // Who speaks to the players in place of the game master, if anyone
    val character: CharacterDocument? = null,
    // In their order
    val missions: List<ScenarioMissionDocument> = emptyList(),
    // The hints prepared, in their order
    val hints: List<ScenarioHintDocument> = emptyList(),
    // Pushed back 48 hours by each change; the TTL deletes the scenario some time after
    val expiresAt: Timestamp? = null,
)

/** The character of a scenario, copied into its games: a name and an avatar of the app. */
@Serializable
internal data class CharacterDocument(
    val name: String = "",
    val avatarId: Int = 1,
)

internal fun CharacterDocument.toStoredCharacter(): StoredCharacter =
    StoredCharacter(name = name, avatarId = avatarId)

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
    // The wrong answers it takes at most before it closes, null for no limit
    val maxAttempts: Int? = null,
    val solveQrToken: String? = null,
    val unlockQrToken: String? = null,
)
