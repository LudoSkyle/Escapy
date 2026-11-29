package fr.skyle.escapy.fake

import fr.skyle.escapy.domain.model.MissionDraft
import fr.skyle.escapy.domain.model.Scenario
import fr.skyle.escapy.domain.model.ScenarioDraft
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioMissionUseCase
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioMissionUseCase
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.WatchScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.WatchScenariosUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlin.time.Instant

class FakeWatchScenariosUseCase : WatchScenariosUseCase {
    val scenarios = MutableSharedFlow<List<Scenario>>()
    override fun invoke(): Flow<List<Scenario>> = scenarios
}

class FakeWatchScenarioUseCase : WatchScenarioUseCase {
    val scenario = MutableSharedFlow<Scenario?>()
    override fun invoke(scenarioId: String): Flow<Scenario?> = scenario
}

class FakeSaveScenarioUseCase : FakeAction(), SaveScenarioUseCase {
    val drafts = mutableListOf<ScenarioDraft>()
    override suspend fun invoke(draft: ScenarioDraft): String {
        drafts += draft
        record(draft.title)
        return draft.scenarioId ?: "new"
    }
}

class FakeDeleteScenarioUseCase : FakeAction(), DeleteScenarioUseCase {
    override suspend fun invoke(scenarioId: String) = record(scenarioId)
}

class FakeSaveScenarioMissionUseCase : FakeAction(), SaveScenarioMissionUseCase {
    override suspend fun invoke(scenarioId: String, draft: MissionDraft): String {
        record("$scenarioId:${draft.title}")
        return draft.missionId ?: "new"
    }
}

class FakeDeleteScenarioMissionUseCase : FakeAction(), DeleteScenarioMissionUseCase {
    override suspend fun invoke(scenarioId: String, missionId: String) = record("$scenarioId:$missionId")
}

fun scenario(id: String, expiresAtMs: Long = 2_000_000_000L, missionIds: List<String> = listOf("safe")): Scenario =
    Scenario(
        id = id,
        title = "Le manoir",
        durationMinutes = 45,
        intro = "Minuit sonne.",
        missions = missionIds.map { missionId -> mission(id = missionId) },
        expiresAt = Instant.fromEpochMilliseconds(expiresAtMs),
    )
