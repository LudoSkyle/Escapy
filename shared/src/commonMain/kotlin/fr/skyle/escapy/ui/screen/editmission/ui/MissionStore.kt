package fr.skyle.escapy.ui.screen.editmission.ui

import fr.skyle.escapy.domain.model.Mission
import fr.skyle.escapy.domain.model.MissionDraft
import fr.skyle.escapy.domain.usecase.mission.DeleteMissionUseCase
import fr.skyle.escapy.domain.usecase.mission.SaveMissionUseCase
import fr.skyle.escapy.domain.usecase.mission.WatchMissionsUseCase
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioMissionUseCase
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioMissionUseCase
import fr.skyle.escapy.domain.usecase.scenario.WatchScenarioUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The missions the editor writes into: those of a game, or of a scenario. */
interface MissionStore {

    /** Whether the missions are those of a scenario, whose games take their QR codes. */
    val isScenario: Boolean

    /** Every mission, answers and triggers included, in their order, then each change. */
    fun watchMissions(): Flow<List<Mission>>

    /** Creates or changes a mission; returns its id. */
    suspend fun saveMission(draft: MissionDraft): String

    suspend fun deleteMission(missionId: String)
}

/** The missions of a game, for its game master. */
class GameMissionStore(
    private val gameId: String,
    private val watchMissionsUseCase: WatchMissionsUseCase,
    private val saveMissionUseCase: SaveMissionUseCase,
    private val deleteMissionUseCase: DeleteMissionUseCase,
) : MissionStore {

    override val isScenario: Boolean = false

    override fun watchMissions(): Flow<List<Mission>> = watchMissionsUseCase(gameId = gameId, isMaster = true)

    override suspend fun saveMission(draft: MissionDraft): String = saveMissionUseCase(gameId = gameId, draft = draft)

    override suspend fun deleteMission(missionId: String) = deleteMissionUseCase(gameId = gameId, missionId = missionId)
}

/** The missions of a scenario of the user; a scenario gone has none. */
class ScenarioMissionStore(
    private val scenarioId: String,
    private val watchScenarioUseCase: WatchScenarioUseCase,
    private val saveScenarioMissionUseCase: SaveScenarioMissionUseCase,
    private val deleteScenarioMissionUseCase: DeleteScenarioMissionUseCase,
) : MissionStore {

    override val isScenario: Boolean = true

    override fun watchMissions(): Flow<List<Mission>> =
        watchScenarioUseCase(scenarioId = scenarioId).map { scenario -> scenario?.missions.orEmpty() }

    override suspend fun saveMission(draft: MissionDraft): String =
        saveScenarioMissionUseCase(scenarioId = scenarioId, draft = draft)

    override suspend fun deleteMission(missionId: String) =
        deleteScenarioMissionUseCase(scenarioId = scenarioId, missionId = missionId)
}
