package fr.skyle.escapy.ui.screen.scenarios.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.usecase.scenario.WatchScenariosUseCase
import fr.skyle.escapy.ui.core.scenario.hoursLeft
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock

/** The scenarios the user keeps, the latest changed first. */
class ScenariosViewModel(
    watchScenariosUseCase: WatchScenariosUseCase,
    clock: Clock,
) : ViewModel() {

    val uiState: StateFlow<ScenariosUIState> = watchScenariosUseCase()
        .map { scenarios ->
            val now = clock.now()
            ScenariosUIState(
                scenarios = scenarios.map { scenario ->
                    ScenarioItem(
                        id = scenario.id,
                        title = scenario.title,
                        missionCount = scenario.missions.size,
                        hoursLeft = hoursLeft(expiresAt = scenario.expiresAt, now = now),
                    )
                },
            )
        }
        .catch { exception ->
            Logger.e(throwable = exception) { "Failed to read the scenarios" }
        }
        // Only while shown, read again when the screen comes back
        .stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(), initialValue = ScenariosUIState())

    data class ScenariosUIState(
        // Null until read
        val scenarios: List<ScenarioItem>? = null,
    )

    data class ScenarioItem(
        val id: String,
        val title: String,
        val missionCount: Int,
        val hoursLeft: Int?,
    )
}
