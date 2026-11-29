package fr.skyle.escapy.ui.screen.scenario.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.model.Mission
import fr.skyle.escapy.domain.model.PreparedHint
import fr.skyle.escapy.domain.usecase.hint.LoadHintImageUseCase
import fr.skyle.escapy.domain.usecase.scenario.AddScenarioHintUseCase
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioHintUseCase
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
    private val addScenarioHintUseCase: AddScenarioHintUseCase,
    private val deleteScenarioHintUseCase: DeleteScenarioHintUseCase,
    private val loadHintImageUseCase: LoadHintImageUseCase,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScenarioUIState(isNew = scenarioId == null, isLoaded = scenarioId == null))
    val uiState: StateFlow<ScenarioUIState> = _uiState.asStateFlow()

    private val _event = Channel<ScenarioEvent>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()

    // The form is filled from the scenario once: later changes, such as a mission saved, do not erase the typing
    private var isFilled = scenarioId == null

    // The images of the hints being read, so that each is read once at a time
    private val loadingHintImageIds = mutableSetOf<String>()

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
                            hints = scenario?.hints.orEmpty(),
                            hoursLeft = hoursLeft(expiresAt = scenario?.expiresAt, now = clock.now()),
                        )
                    }
                    if (scenario != null) isFilled = true
                    loadHintImages()
                }
        }
    }

    // Each image is read once, then kept by the Repository; a failure waits for the user to retry
    private fun loadHintImages() {
        val uiState = _uiState.value
        uiState.hints.forEach { hint ->
            val path = hint.imagePath ?: return@forEach
            if (hint.id in uiState.hintImages || hint.id in uiState.failedHintImageIds || !loadingHintImageIds.add(hint.id)) return@forEach
            viewModelScope.launch {
                try {
                    val jpeg = loadHintImageUseCase(imagePath = path)
                    _uiState.update { current -> current.copy(hintImages = current.hintImages + (hint.id to jpeg)) }
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    Logger.w(throwable = exception) { "Failed to read the image of a prepared hint" }
                    _uiState.update { current -> current.copy(failedHintImageIds = current.failedHintImageIds + hint.id) }
                } finally {
                    loadingHintImageIds.remove(hint.id)
                }
            }
        }
    }

    fun onHintImageRetried(hintId: String) {
        _uiState.update { uiState -> uiState.copy(failedHintImageIds = uiState.failedHintImageIds - hintId) }
        loadHintImages()
    }

    /** The image picked for the hint being prepared, as a JPEG. */
    fun onHintImagePicked(jpeg: ByteArray) = _uiState.update { uiState -> uiState.copy(hintImage = jpeg) }

    fun onHintImageRemoved() = _uiState.update { uiState -> uiState.copy(hintImage = null) }

    /** Prepares a hint in the scenario: the picked image with [text] as its caption, or [text] alone. */
    fun onHintAddClicked(text: String) {
        val id = scenarioId ?: return
        val uiState = _uiState.value
        val image = uiState.hintImage
        if (uiState.isAddingHint || (image == null && text.isBlank())) return
        viewModelScope.launch {
            _uiState.update { current -> current.copy(isAddingHint = true) }
            try {
                addScenarioHintUseCase(scenarioId = id, text = text, jpeg = image).collect { progress ->
                    _uiState.update { current -> current.copy(hintUploadProgress = progress ?: 0f) }
                }
                _uiState.update { current -> current.copy(hintImage = null) }

                _event.send(ScenarioEvent.HintAdded)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to prepare a hint" }

                _event.send(ScenarioEvent.ShowError(error = exception.toGameError()))
                _event.send(ScenarioEvent.ActionFinished)
            } finally {
                _uiState.update { current -> current.copy(isAddingHint = false, hintUploadProgress = null) }
            }
        }
    }

    /** Removes a prepared hint, and its image. */
    fun onHintRemoveConfirmed(hintId: String) {
        val id = scenarioId ?: return
        if (_uiState.value.removingHintId != null) return
        viewModelScope.launch {
            _uiState.update { current -> current.copy(removingHintId = hintId) }
            try {
                deleteScenarioHintUseCase(scenarioId = id, hintId = hintId)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to remove a prepared hint" }

                _event.send(ScenarioEvent.ShowError(error = exception.toGameError()))
            } finally {
                _uiState.update { current -> current.copy(removingHintId = null) }
                _event.send(ScenarioEvent.ActionFinished)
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
        // The hints prepared, their images read, and those that failed
        val hints: List<PreparedHint> = emptyList(),
        val hintImages: Map<String, ByteArray> = emptyMap(),
        val failedHintImageIds: Set<String> = emptySet(),
        // The image picked for the hint being prepared, the part of it sent, and the hint being removed
        val hintImage: ByteArray? = null,
        val hintUploadProgress: Float? = null,
        val isAddingHint: Boolean = false,
        val removingHintId: String? = null,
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

        /** The hint is prepared: its dialog empties and closes. */
        data object HintAdded : ScenarioEvent

        data object Closed : ScenarioEvent

        /** A deletion is over, done or failed: its dialog closes. */
        data object ActionFinished : ScenarioEvent

        data class ShowError(val error: GameError) : ScenarioEvent
    }
}
