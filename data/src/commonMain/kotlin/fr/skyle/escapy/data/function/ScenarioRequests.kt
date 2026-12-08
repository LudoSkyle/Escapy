package fr.skyle.escapy.data.function

import kotlinx.serialization.Serializable

/** The data of saveScenario: its id chosen by the app. */
@Serializable
internal data class SaveScenarioRequest(
    val scenarioId: String,
    val title: String,
    val durationMinutes: Int,
    val intro: String,
    // The hints a game made from it may send at most, null for none
    val hintLimit: Int?,
    // The sound of its intro, as read when not changed: the server keeps one it already holds, even unknown to it
    val introSound: String?,
    val epilogueWon: String,
    val epilogueLost: String,
    // Null for none
    val character: CharacterRequest?,
)

/** The character of a scenario, in saveScenario. */
@Serializable
internal data class CharacterRequest(
    val name: String,
    val avatarId: Int,
)

/** The data of deleteScenario. */
@Serializable
internal data class ScenarioRequest(
    val scenarioId: String,
)

/** The data of saveScenarioMission: a mission as the game master writes it, in a scenario. */
@Serializable
internal data class SaveScenarioMissionRequest(
    val scenarioId: String,
    val missionId: String,
    val title: String,
    val statement: String,
    val type: String,
    val answers: List<String>,
    val trigger: TriggerRequest,
    val isFinal: Boolean,
    // Null for no limit
    val maxAttempts: Int?,
)

/** The data of deleteScenarioMission. */
@Serializable
internal data class ScenarioMissionRequest(
    val scenarioId: String,
    val missionId: String,
)

/** The data of importScenario: a whole scenario, its id chosen by the app. */
@Serializable
internal data class ImportScenarioRequest(
    val scenarioId: String,
    val title: String,
    val durationMinutes: Int,
    val hintLimit: Int?,
    val intro: String,
    val introSound: String?,
    val epilogueWon: String,
    val epilogueLost: String,
    val character: CharacterRequest?,
    val missions: List<ImportMissionRequest>,
    val hints: List<ImportHintRequest>,
)

@Serializable
internal data class ImportMissionRequest(
    val id: String,
    val title: String,
    val statement: String,
    val type: String,
    val answers: List<String>,
    val trigger: TriggerRequest,
    val isFinal: Boolean,
    val maxAttempts: Int?,
    val solveQrToken: String?,
    val unlockQrToken: String?,
)

@Serializable
internal data class ImportHintRequest(
    val id: String,
    val text: String,
    val hasImage: Boolean,
    val missionId: String?,
    val trigger: HintTriggerRequest?,
)

/** The answer of completeScenarioImport: the image hints dropped, their image never sent. */
@Serializable
internal data class CompleteScenarioImportResponse(
    val scenarioId: String = "",
    val missingHintIds: List<String> = emptyList(),
)
