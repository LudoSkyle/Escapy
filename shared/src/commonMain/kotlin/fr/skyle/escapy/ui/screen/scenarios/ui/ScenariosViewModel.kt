package fr.skyle.escapy.ui.screen.scenarios.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.usecase.scenario.ImportScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.WatchScenariosUseCase
import fr.skyle.escapy.ui.core.error.GameError
import fr.skyle.escapy.ui.core.error.toGameError
import fr.skyle.escapy.ui.core.scenario.hoursLeft
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The scenarios the user keeps, the latest changed first, the places they take, and the import of one
 * from a zip archive, which then opens. Without a place left, creating or importing one waits for a
 * scenario deleted or exported (ADR-0007); the server refuses it anyway.
 */
class ScenariosViewModel(
    watchScenariosUseCase: WatchScenariosUseCase,
    private val importScenarioUseCase: ImportScenarioUseCase,
    clock: Clock,
) : ViewModel() {

    private val isImporting = MutableStateFlow(false)

    private val _event = Channel<ScenariosEvent>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()

    private val kept = watchScenariosUseCase()
        .catch { exception ->
            Logger.e(throwable = exception) { "Failed to read the scenarios" }
        }

    val uiState: StateFlow<ScenariosUIState> = combine(kept, isImporting) { kept, importing ->
        val now = clock.now()
        ScenariosUIState(
            scenarios = kept.scenarios.map { scenario ->
                ScenarioItem(
                    id = scenario.id,
                    title = scenario.title,
                    missionCount = scenario.missions.size,
                    hoursLeft = hoursLeft(expiresAt = scenario.expiresAt, now = now),
                    isKeptWhilePremium = scenario.isKeptWhilePremium,
                )
            },
            limit = kept.limit,
            isFull = kept.isFull,
            isOverLimit = kept.isOverLimit,
            isPremium = kept.isPremium,
            isImporting = importing,
        )
    }
        // Only while shown, read again when the screen comes back
        .stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(), initialValue = ScenariosUIState())

    /**
     * A new scenario, never refused by a disabled button: at the limit, a free user is shown the
     * premium, which keeps more, and a premium user is told why.
     */
    fun onNewScenarioClicked() = whenRoomLeft(event = ScenariosEvent.OpenNewScenario)

    /** An archive to import, at the limit as a new scenario is. */
    fun onImportClicked() = whenRoomLeft(event = ScenariosEvent.PickArchive)

    private fun whenRoomLeft(event: ScenariosEvent) {
        val uiState = uiState.value
        viewModelScope.launch {
            _event.send(
                when {
                    !uiState.isFull -> event
                    uiState.isPremium -> ScenariosEvent.ShowError(error = GameError.TOO_MANY_SCENARIOS)
                    else -> ScenariosEvent.OpenPremium
                },
            )
        }
    }

    /** Imports the archive picked, once at a time. */
    fun onArchivePicked(archive: ByteArray) {
        if (!isImporting.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                val imported = importScenarioUseCase(archive = archive)
                _event.send(ScenariosEvent.Imported(scenarioId = imported.scenarioId, hasDroppedImages = imported.droppedImageCount > 0))
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.e(throwable = exception) { "Failed to import a scenario" }
                _event.send(ScenariosEvent.ShowError(error = exception.toGameError()))
            } finally {
                isImporting.value = false
            }
        }
    }

    fun onArchiveUnreadable() {
        viewModelScope.launch { _event.send(ScenariosEvent.ShowError(error = GameError.ARCHIVE_UNREADABLE)) }
    }

    data class ScenariosUIState(
        // Null until read
        val scenarios: List<ScenarioItem>? = null,
        // The scenarios the user keeps at most, null until read
        val limit: Int? = null,
        // No place left to create or import one
        val isFull: Boolean = false,
        // More than the limit, from a premium that ended
        val isOverLimit: Boolean = false,
        val isPremium: Boolean = false,
        val isImporting: Boolean = false,
    )

    sealed interface ScenariosEvent {
        // Some image hints were left out, their image not sent
        data class Imported(val scenarioId: String, val hasDroppedImages: Boolean) : ScenariosEvent
        data class ShowError(val error: GameError) : ScenariosEvent
        data object OpenNewScenario : ScenariosEvent
        data object PickArchive : ScenariosEvent
        data object OpenPremium : ScenariosEvent
    }

    data class ScenarioItem(
        val id: String,
        val title: String,
        val missionCount: Int,
        val hoursLeft: Int?,
        val isKeptWhilePremium: Boolean = false,
    )
}
