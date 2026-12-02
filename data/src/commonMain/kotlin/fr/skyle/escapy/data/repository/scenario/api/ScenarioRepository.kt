package fr.skyle.escapy.data.repository.scenario.api

import fr.skyle.escapy.data.model.StoredCharacter
import fr.skyle.escapy.data.model.StoredHintTrigger
import fr.skyle.escapy.data.model.StoredScenario
import kotlinx.coroutines.flow.Flow

interface ScenarioRepository {

    /** The scenarios of [ownerId], the latest changed first, expired ones included: the TTL deletes them late. */
    fun watchScenarios(ownerId: String): Flow<List<StoredScenario>>

    /**
     * A scenario of the user, then each change; null once deleted. Throws AccessDeniedException for
     * the scenario of another user.
     */
    fun watchScenario(scenarioId: String): Flow<StoredScenario?>

    /** Creates or changes a scenario of the user; [scenarioId] is new for a creation. */
    suspend fun saveScenario(
        scenarioId: String,
        title: String,
        durationMinutes: Int,
        intro: String,
        hintLimit: Int?,
        introSound: String?,
        epilogueWon: String,
        epilogueLost: String,
        character: StoredCharacter?,
    )

    suspend fun deleteScenario(scenarioId: String)

    /** Creates or changes a mission of a scenario of the user; [missionId] is new for a creation. */
    suspend fun saveScenarioMission(
        scenarioId: String,
        missionId: String,
        title: String,
        statement: String,
        type: String,
        answers: List<String>,
        triggerType: String,
        triggerMissionId: String?,
        triggerKeywords: List<String>,
        isFinal: Boolean,
    )

    suspend fun deleteScenarioMission(scenarioId: String, missionId: String)

    /** Reserves the id of an image hint of a scenario, before its image is sent: the server counts it. */
    suspend fun reserveScenarioHintImage(scenarioId: String, hintId: String)

    /** Sends the image of a reserved hint of a scenario: the part sent, from 0 to 1, or null while unknown. */
    fun uploadScenarioHintImage(scenarioId: String, hintId: String, jpeg: ByteArray): Flow<Float?>

    /** Adds a hint to a scenario, its image sent first for [hasImage], or changes its text. */
    suspend fun saveScenarioHint(scenarioId: String, hintId: String, text: String, hasImage: Boolean)

    /**
     * Sets the settings of a hint of a scenario: the mission it helps with, and what sends it on its
     * own in its games; each maybe none.
     */
    suspend fun saveScenarioHintSettings(scenarioId: String, hintId: String, missionId: String?, trigger: StoredHintTrigger?)

    suspend fun deleteScenarioHint(scenarioId: String, hintId: String)
}
