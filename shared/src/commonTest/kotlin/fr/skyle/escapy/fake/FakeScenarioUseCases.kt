package fr.skyle.escapy.fake

import fr.skyle.escapy.domain.model.KeptScenarios
import fr.skyle.escapy.domain.model.HintTrigger
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioHintSettingsUseCase
import fr.skyle.escapy.domain.model.MissionDraft
import fr.skyle.escapy.domain.model.ImportedScenario
import fr.skyle.escapy.domain.model.Scenario
import fr.skyle.escapy.domain.model.ScenarioExport
import fr.skyle.escapy.domain.model.ScenarioDraft
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioMissionUseCase
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.ExportScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.ImportScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioMissionUseCase
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.WatchScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.WatchScenariosUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import fr.skyle.escapy.domain.model.PreparedHint
import fr.skyle.escapy.domain.usecase.scenario.AddScenarioHintUseCase
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioHintUseCase
import kotlin.time.Instant

class FakeWatchScenariosUseCase : WatchScenariosUseCase {
    val kept = MutableSharedFlow<KeptScenarios>()
    override fun invoke(): Flow<KeptScenarios> = kept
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

class FakeAddScenarioHintUseCase : AddScenarioHintUseCase {
    val calls = mutableListOf<String>()
    override fun invoke(scenarioId: String, text: String, jpeg: ByteArray?): Flow<Float?> = flow {
        calls += "$scenarioId:$text:${jpeg?.size}"
        if (jpeg != null) emit(0.5f)
    }
}

class FakeSaveScenarioHintSettingsUseCase : FakeAction(), SaveScenarioHintSettingsUseCase {
    override suspend fun invoke(scenarioId: String, hintId: String, missionId: String?, trigger: HintTrigger?) =
        record("$scenarioId:$hintId:$missionId:$trigger")
}

class FakeDeleteScenarioHintUseCase : FakeAction(), DeleteScenarioHintUseCase {
    override suspend fun invoke(scenarioId: String, hintId: String) = record("$scenarioId:$hintId")
}

/** Exports [export], or fails with [failure], and records each scenario exported. */
class FakeExportScenarioUseCase : FakeAction(), ExportScenarioUseCase {
    var export = ScenarioExport(fileName = "Le manoir.zip", bytes = byteArrayOf(1, 2, 3))
    override suspend fun invoke(scenarioId: String): ScenarioExport {
        record(scenarioId)
        return export
    }
}

/** Imports as [imported], or fails with [failure], and records the size of each archive. */
class FakeImportScenarioUseCase : FakeAction(), ImportScenarioUseCase {
    var imported = ImportedScenario(scenarioId = "imported", droppedImageCount = 0)
    override suspend fun invoke(archive: ByteArray): ImportedScenario {
        record(archive.size.toString())
        return imported
    }
}

fun scenario(
    id: String,
    expiresAtMs: Long = 2_000_000_000L,
    missionIds: List<String> = listOf("safe"),
    hints: List<PreparedHint> = emptyList(),
): Scenario =
    Scenario(
        id = id,
        title = "Le manoir",
        durationMinutes = 45,
        intro = "Minuit sonne.",
        missions = missionIds.map { missionId -> mission(id = missionId) },
        hints = hints,
        expiresAt = Instant.fromEpochMilliseconds(expiresAtMs),
    )
