package fr.skyle.escapy.ui.screen.scenario.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.model.Mission
import fr.skyle.escapy.domain.model.Scenario
import fr.skyle.escapy.domain.model.ScenarioDraft
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.WatchScenarioUseCase
import fr.skyle.escapy.domain.validation.GameRules
import fr.skyle.escapy.domain.validation.ScenarioRules
import fr.skyle.escapy.ui.core.error.GameError
import fr.skyle.escapy.ui.core.error.toGameError
import fr.skyle.escapy.ui.core.scenario.hoursLeft
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

/**
 * A scenario of the user, new ([scenarioId] null) or to change: its title, its duration and its
 * intro, then, once created, its missions and the games made from it.
 */
class ScenarioViewModel(
    private val scenarioId: String?,
    private val watchScenarioUseCase: WatchScenarioUseCase,
    private val saveScenarioUseCase: SaveScenarioUseCase,
    private val deleteScenarioUseCase: DeleteScenarioUseCase,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScenarioUIState(isNew = scenarioId == null, isLoaded = scenarioId == null))
    val uiState: StateFlow<ScenarioUIState> = _uiState.asStateFlow()

    private val _event = Channel<ScenarioEvent>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()

    // The form is filled from the scenario once: later changes, such as a mission saved, do not erase the typing
    private var isFilled = scenarioId == null

    init {
        if (scenarioId != null) watch(scenarioId = scenarioId)
    }

    private fun watch(scenarioId: String) {
        viewModelScope.launch {
            watchScenarioUseCase(scenarioId = scenarioId)
                .catch { exception ->
                    Logger.e(throwable = exception) { "Failed to read the scenario" }
                }
                .collect { scenario ->
                    _uiState.update { uiState ->
                        val filled = if (!isFilled && scenario != null) uiState.filledWith(scenario) else uiState
                        filled.copy(
                            isLoaded = true,
                            isMissing = scenario == null,
                            missions = scenario?.missions.orEmpty(),
                            hoursLeft = hoursLeft(expiresAt = scenario?.expiresAt, now = clock.now()),
                        )
                    }
                    if (scenario != null) isFilled = true
                }
        }
    }

    fun onTitleChanged(title: String) = _uiState.update { uiState -> uiState.copy(title = title.take(GameRules.TITLE_MAX_LENGTH)) }

    fun onIntroChanged(intro: String) = _uiState.update { uiState -> uiState.copy(intro = intro) }

    fun onDurationDecreased() = _uiState.update { uiState ->
        uiState.copy(durationMinutes = (uiState.durationMinutes - GameRules.DURATION_STEP_MINUTES).coerceAtLeast(GameRules.DURATION_MIN_MINUTES))
    }

    fun onDurationIncreased() = _uiState.update { uiState ->
        uiState.copy(durationMinutes = (uiState.durationMinutes + GameRules.DURATION_STEP_MINUTES).coerceAtMost(GameRules.DURATION_MAX_MINUTES))
    }

    /** Creates the scenario, which then opens with its missions, or saves its changes. */
    fun onSaveClicked() {
        val uiState = _uiState.value
        if (!uiState.canSave) return
        viewModelScope.launch {
            _uiState.update { current -> current.copy(isSaving = true) }
            try {
                val savedId = saveScenarioUseCase(draft = uiState.draft(scenarioId = scenarioId))

                _event.send(if (scenarioId == null) ScenarioEvent.Created(scenarioId = savedId) else ScenarioEvent.Saved)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to save a scenario" }

                _event.send(ScenarioEvent.ShowError(error = exception.toGameError()))
            } finally {
                _uiState.update { current -> current.copy(isSaving = false) }
            }
        }
    }

    fun onDeleteConfirmed() {
        val id = scenarioId ?: return
        if (_uiState.value.isDeleting) return
        viewModelScope.launch {
            _uiState.update { current -> current.copy(isDeleting = true) }
            try {
                deleteScenarioUseCase(scenarioId = id)

                _event.send(ScenarioEvent.Closed)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to delete a scenario" }

                _event.send(ScenarioEvent.ShowError(error = exception.toGameError()))
            } finally {
                _uiState.update { current -> current.copy(isDeleting = false) }
                _event.send(ScenarioEvent.ActionFinished)
            }
        }
    }

    data class ScenarioUIState(
        val isNew: Boolean,
        // False until the scenario is read
        val isLoaded: Boolean,
        // Deleted or expired meanwhile
        val isMissing: Boolean = false,
        val title: String = "",
        val durationMinutes: Int = GameRules.DURATION_DEFAULT_MINUTES,
        val intro: String = "",
        val missions: List<Mission> = emptyList(),
        // The hours it is still kept, by the clock of the device
        val hoursLeft: Int? = null,
        val isSaving: Boolean = false,
        val isDeleting: Boolean = false,
    ) {
        fun draft(scenarioId: String?): ScenarioDraft =
            ScenarioDraft(scenarioId = scenarioId, title = title, durationMinutes = durationMinutes, intro = intro)

        val canSave: Boolean
            get() = isLoaded && !isMissing && !isSaving && !isDeleting && ScenarioRules.isValid(draft(scenarioId = null))

        val canShorten: Boolean
            get() = durationMinutes > GameRules.DURATION_MIN_MINUTES

        val canLengthen: Boolean
            get() = durationMinutes < GameRules.DURATION_MAX_MINUTES

        fun filledWith(scenario: Scenario): ScenarioUIState =
            copy(title = scenario.title, durationMinutes = scenario.durationMinutes, intro = scenario.intro)
    }

    sealed interface ScenarioEvent {
        /** The new scenario exists: it opens again by its id, with its missions. */
        data class Created(val scenarioId: String) : ScenarioEvent

        data object Saved : ScenarioEvent

        data object Closed : ScenarioEvent

        /** The deletion is over, done or failed: its dialog closes. */
        data object ActionFinished : ScenarioEvent

        data class ShowError(val error: GameError) : ScenarioEvent
    }
}
