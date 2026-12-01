package fr.skyle.escapy.data.function

import kotlinx.serialization.Serializable

/** The data of sendHint: the hint, its id chosen by the app. */
@Serializable
internal data class SendHintRequest(
    val gameId: String,
    val hintId: String,
    val text: String,
    // The image was sent to Storage under the reserved id of the hint
    val hasImage: Boolean,
)

/** The data of saveScenarioHint: the hint, its id chosen by the app; its image sent first. */
@Serializable
internal data class SaveScenarioHintRequest(
    val scenarioId: String,
    val hintId: String,
    val text: String,
    val hasImage: Boolean,
)

/** The data of saveScenarioHintSettings: the mission of a hint of a scenario and its trigger, each maybe none. */
@Serializable
internal data class SaveScenarioHintSettingsRequest(
    val scenarioId: String,
    val hintId: String,
    val missionId: String?,
    val trigger: HintTriggerRequest?,
)

@Serializable
internal data class HintTriggerRequest(
    val type: String,
    val minutes: Int? = null,
    val missionId: String? = null,
    val unlessMissionId: String? = null,
)

/** The answer of sendDueHints: the hints the server sent. */
@Serializable
internal data class SendDueHintsResponse(
    val sentHintIds: List<String> = emptyList(),
)

/** The data of reserveScenarioHintImage and deleteScenarioHint. */
@Serializable
internal data class ScenarioHintRequest(
    val scenarioId: String,
    val hintId: String,
)

/** The data of deleteHint, reserveHintImage, sendPreparedHint and cancelHintTrigger. */
@Serializable
internal data class HintRequest(
    val gameId: String,
    val hintId: String,
)
