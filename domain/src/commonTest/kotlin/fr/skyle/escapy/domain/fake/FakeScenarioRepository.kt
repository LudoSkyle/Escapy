package fr.skyle.escapy.domain.fake

import fr.skyle.escapy.data.archive.ScenarioArchive
import fr.skyle.escapy.data.model.StoredCharacter
import fr.skyle.escapy.data.model.StoredHintTrigger
import fr.skyle.escapy.data.model.StoredScenario
import fr.skyle.escapy.data.model.StoredScenarioArchive
import fr.skyle.escapy.data.repository.scenario.api.ScenarioRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class FakeScenarioRepository : ScenarioRepository {

    var scenarios: Flow<List<StoredScenario>> = emptyFlow()
    var scenario: Flow<StoredScenario?> = emptyFlow()
    var failure: Exception? = null
    val calls = mutableListOf<String>()

    /** What exportScenario returns, and the archives importScenario received with the hints it drops. */
    var exported: StoredScenarioArchive? = null
    val imported = mutableListOf<ScenarioArchive>()
    var droppedHintIds: List<String> = emptyList()

    override suspend fun exportScenario(scenarioId: String): StoredScenarioArchive? {
        calls += "export:$scenarioId"
        failure?.let { exception -> throw exception }
        return exported
    }

    override suspend fun importScenario(scenarioId: String, archive: ScenarioArchive): List<String> {
        calls += "import:${archive.title}"
        failure?.let { exception -> throw exception }
        imported += archive
        return droppedHintIds
    }

    override fun watchScenarios(ownerId: String): Flow<List<StoredScenario>> {
        calls += "watchScenarios:$ownerId"
        return scenarios
    }

    override fun watchScenario(scenarioId: String): Flow<StoredScenario?> = scenario

    override suspend fun saveScenario(
        scenarioId: String,
        title: String,
        durationMinutes: Int,
        intro: String,
        hintLimit: Int?,
        introSound: String?,
        epilogueWon: String,
        epilogueLost: String,
        character: StoredCharacter?,
    ) = record(
        "save:$scenarioId:$title:$durationMinutes:$intro" + (if (hintLimit == null) "" else ":$hintLimit") +
            (if (introSound == null) "" else ":$introSound") +
            (if (epilogueWon.isEmpty() && epilogueLost.isEmpty()) "" else ":$epilogueWon|$epilogueLost") +
            (if (character == null) "" else ":${character.name}@${character.avatarId}"),
    )

    override suspend fun deleteScenario(scenarioId: String) = record("delete:$scenarioId")

    override suspend fun saveScenarioMission(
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
        maxAttempts: Int?,
    ) = record(
        "saveMission:$scenarioId:$missionId:$title:$type:${answers.joinToString("|")}:$triggerType:$triggerMissionId:$isFinal" +
            if (maxAttempts == null) "" else ":attempts=$maxAttempts",
    )

    override suspend fun deleteScenarioMission(scenarioId: String, missionId: String) = record("deleteMission:$scenarioId:$missionId")

    override suspend fun reserveScenarioHintImage(scenarioId: String, hintId: String) = record("reserveHint:$hintId")

    override fun uploadScenarioHintImage(scenarioId: String, hintId: String, jpeg: ByteArray): Flow<Float?> {
        calls += "uploadHint:$hintId:${jpeg.size}"
        return kotlinx.coroutines.flow.flowOf(null, 1f)
    }

    override suspend fun saveScenarioHint(scenarioId: String, hintId: String, text: String, hasImage: Boolean) =
        record("saveHint:$hintId:$text:$hasImage")

    override suspend fun saveScenarioHintSettings(scenarioId: String, hintId: String, missionId: String?, trigger: StoredHintTrigger?) =
        record("saveHintSettings:$hintId:$missionId:$trigger")

    override suspend fun deleteScenarioHint(scenarioId: String, hintId: String) = record("deleteHint:$scenarioId:$hintId")

    private fun record(call: String) {
        calls += call
        failure?.let { exception -> throw exception }
    }
}

fun storedScenario(id: String, expiresAtMs: Long?): StoredScenario =
    StoredScenario(
        id = id,
        title = "Le manoir",
        durationMinutes = 45,
        intro = "Minuit sonne.",
        missions = listOf(storedMission(id = "safe", state = "LOCKED", triggerType = "ON_START")),
        hints = emptyList(),
        expiresAtMs = expiresAtMs,
    )
