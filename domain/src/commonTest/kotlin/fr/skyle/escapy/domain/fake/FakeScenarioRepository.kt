package fr.skyle.escapy.domain.fake

import fr.skyle.escapy.data.model.StoredScenario
import fr.skyle.escapy.data.repository.scenario.api.ScenarioRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class FakeScenarioRepository : ScenarioRepository {

    var scenarios: Flow<List<StoredScenario>> = emptyFlow()
    var scenario: Flow<StoredScenario?> = emptyFlow()
    var failure: Exception? = null
    val calls = mutableListOf<String>()

    override fun watchScenarios(ownerId: String): Flow<List<StoredScenario>> {
        calls += "watchScenarios:$ownerId"
        return scenarios
    }

    override fun watchScenario(scenarioId: String): Flow<StoredScenario?> = scenario

    override suspend fun saveScenario(scenarioId: String, title: String, durationMinutes: Int, intro: String) =
        record("save:$scenarioId:$title:$durationMinutes:$intro")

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
    ) = record("saveMission:$scenarioId:$missionId:$title:$type:${answers.joinToString("|")}:$triggerType:$triggerMissionId:$isFinal")

    override suspend fun deleteScenarioMission(scenarioId: String, missionId: String) = record("deleteMission:$scenarioId:$missionId")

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
        expiresAtMs = expiresAtMs,
    )
