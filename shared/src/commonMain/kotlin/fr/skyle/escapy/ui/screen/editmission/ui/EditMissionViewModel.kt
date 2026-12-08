package fr.skyle.escapy.ui.screen.editmission.ui

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.model.Mission
import fr.skyle.escapy.domain.model.MissionDraft
import fr.skyle.escapy.domain.model.MissionTrigger
import fr.skyle.escapy.domain.model.MissionType
import fr.skyle.escapy.domain.validation.MissionRules
import fr.skyle.escapy.platform.share.ShareSheet
import fr.skyle.escapy.ui.core.error.GameError
import fr.skyle.escapy.ui.core.error.toGameError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * A mission as its game master writes it, new ([missionId] null) or to change: of a game, before it
 * starts or while it is played, or of a scenario, before any game ([store]). The other missions are
 * the ones it may follow.
 */
class EditMissionViewModel(
    private val missionId: String?,
    private val store: MissionStore,
    private val shareSheet: ShareSheet,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditMissionUIState(isNew = missionId == null, isScenario = store.isScenario))
    val uiState: StateFlow<EditMissionUIState> = _uiState.asStateFlow()

    private val _event = Channel<EditMissionEvent>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()

    // The form is filled from the mission once: later changes of the mission do not erase the typing
    private var isFilled = missionId == null

    init {
        viewModelScope.launch {
            store.watchMissions()
                .catch { exception ->
                    Logger.e(throwable = exception) { "Failed to read the missions" }
                }
                .collect { missions ->
                    val mission = missions.firstOrNull { candidate -> candidate.id == missionId }
                    _uiState.update { uiState ->
                        val filled = if (!isFilled && mission != null) uiState.filledWith(mission) else uiState
                        filled.copy(
                            isLoaded = true,
                            isMissing = missionId != null && mission == null,
                            followableMissions = followable(missions = missions),
                            // Drawn by the server at the first save, then kept: read from each change
                            solveQrCode = mission?.solveQrCode,
                            unlockQrCode = mission?.unlockQrCode,
                        )
                    }
                    if (mission != null) isFilled = true
                }
        }
    }

    // The missions this one may follow: never itself, nor one that follows it, even through others
    private fun followable(missions: List<Mission>): List<Mission> {
        val triggers = missions.associate { mission -> mission.id to mission.trigger }
        fun followsThis(id: String): Boolean {
            var current: String? = id
            val seen = mutableSetOf<String>()
            while (current != null && seen.add(current)) {
                if (current == missionId) return true
                current = (triggers[current] as? MissionTrigger.AfterMission)?.missionId
            }
            return false
        }
        return missions.filter { mission -> mission.id != missionId && !followsThis(mission.id) }
    }

    fun onTitleChanged(title: String) = _uiState.update { uiState -> uiState.copy(title = title, titleError = null) }

    fun onStatementChanged(statement: String) = _uiState.update { uiState -> uiState.copy(statement = statement) }

    fun onTypeChanged(type: MissionType) = _uiState.update { uiState -> uiState.copy(type = type) }

    // A code keeps its digits only, no more than the longest code: the field cannot go past it
    fun onAnswerChanged(index: Int, answer: String) = _uiState.update { uiState ->
        val cleaned = if (uiState.type == MissionType.CODE) {
            answer.filter { character -> character in '0'..'9' }.take(MissionRules.CODE_LENGTH_MAX)
        } else {
            answer
        }
        uiState.withAnswers(uiState.answers.mapIndexed { position, current -> if (position == index) cleaned else current })
    }

    fun onAnswerAdded() = _uiState.update { uiState ->
        if (uiState.answers.size >= MissionRules.ANSWERS_MAX) uiState else uiState.withAnswers(uiState.answers + "")
    }

    fun onAnswerRemoved(index: Int) = _uiState.update { uiState ->
        if (uiState.answers.size <= 1) uiState else uiState.withAnswers(uiState.answers.filterIndexed { position, _ -> position != index })
    }

    fun onTriggerChanged(trigger: MissionTrigger) = _uiState.update { uiState -> uiState.copy(trigger = trigger) }

    fun onKeywordChanged(index: Int, keyword: String) = _uiState.update { uiState ->
        uiState.copy(keywords = uiState.keywords.mapIndexed { position, current -> if (position == index) keyword else current })
    }

    fun onKeywordAdded() = _uiState.update { uiState ->
        if (uiState.keywords.size >= MissionRules.KEYWORDS_MAX) uiState else uiState.copy(keywords = uiState.keywords + "")
    }

    fun onKeywordRemoved(index: Int) = _uiState.update { uiState ->
        if (uiState.keywords.size <= 1) uiState else uiState.copy(keywords = uiState.keywords.filterIndexed { position, _ -> position != index })
    }

    fun onFinalChanged(isFinal: Boolean) = _uiState.update { uiState -> uiState.copy(isFinal = isFinal) }

    fun onMaxAttemptsDecreased() = _uiState.update { uiState ->
        uiState.copy(maxAttempts = MissionRules.lowerMaxAttempts(uiState.maxAttempts))
    }

    fun onMaxAttemptsIncreased() = _uiState.update { uiState ->
        uiState.copy(maxAttempts = MissionRules.raiseMaxAttempts(uiState.maxAttempts))
    }

    /** Hands the QR code of the mission, drawn as a page to print, to the share sheet of the phone. */
    fun onShareQrCodeClicked(image: ImageBitmap, fileName: String) {
        viewModelScope.launch {
            try {
                shareSheet.sharePng(image = image, fileName = fileName)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to share the QR code of a mission" }

                _event.send(EditMissionEvent.ShowError(error = GameError.UNKNOWN))
            }
        }
    }

    // What breaks a rule is told rather than sent: the title under its field, the rest by a message
    fun onSaveClicked() {
        val uiState = _uiState.value
        if (!uiState.isLoaded || uiState.isSaving || uiState.isDeleting) return
        val error = when {
            uiState.isMissing -> GameError.MISSION_NOT_FOUND
            uiState.isUnknown -> GameError.MISSION_TOO_NEW
            !MissionRules.isValidTitle(uiState.title) -> {
                _uiState.update { current -> current.copy(titleError = GameError.INVALID_MISSION_TITLE) }
                return
            }
            !MissionRules.isValid(uiState.draft(missionId = null)) -> GameError.INVALID_MISSION
            else -> null
        }
        if (error != null) {
            viewModelScope.launch {
                _event.send(EditMissionEvent.ShowError(error = error))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { current -> current.copy(isSaving = true) }
            try {
                store.saveMission(draft = uiState.draft(missionId = missionId))

                _event.send(EditMissionEvent.Closed)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to save a mission" }

                _event.send(EditMissionEvent.ShowError(error = exception.toGameError()))
            } finally {
                _uiState.update { current -> current.copy(isSaving = false) }
            }
        }
    }

    fun onDeleteConfirmed() {
        val id = missionId ?: return
        if (_uiState.value.isDeleting) return
        viewModelScope.launch {
            _uiState.update { current -> current.copy(isDeleting = true) }
            try {
                store.deleteMission(missionId = id)

                _event.send(EditMissionEvent.Closed)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to delete a mission" }

                _event.send(EditMissionEvent.ShowError(error = exception.toGameError()))
            } finally {
                _uiState.update { current -> current.copy(isDeleting = false) }
                _event.send(EditMissionEvent.ActionFinished)
            }
        }
    }

    data class EditMissionUIState(
        val isNew: Boolean,
        // A mission of a scenario: its QR codes serve each game made from it
        val isScenario: Boolean = false,
        // False until the missions of the game are read
        val isLoaded: Boolean = false,
        // The mission was deleted meanwhile
        val isMissing: Boolean = false,
        val title: String = "",
        // Shown under the title: one that breaks the rule, once saved
        val titleError: GameError? = null,
        val statement: String = "",
        val type: MissionType = MissionType.CODE,
        // The answers of each type, kept while the other type is tried: the chosen type's are saved
        val codeAnswers: List<String> = listOf(""),
        val textAnswers: List<String> = listOf(""),
        // A new mission shows at the start: the most usual. A chat trigger takes its words from [keywords]
        val trigger: MissionTrigger = MissionTrigger.OnStart,
        // The words of a chat trigger, kept while another trigger is chosen
        val keywords: List<String> = listOf(""),
        val isFinal: Boolean = false,
        // The wrong answers it takes at most before it closes, null for no limit: kept while the
        // mission is final or a QR one, which have none, and saved only for the others
        val maxAttempts: Int? = null,
        val followableMissions: List<Mission> = emptyList(),
        // What the QR codes of the mission hold, once saved: the one that solves a QR mission, and
        // the one that unlocks a mission its scan triggers
        val solveQrCode: String? = null,
        val unlockQrCode: String? = null,
        // Written with a newer version: shown, never saved here
        val isUnknown: Boolean = false,
        val isSaving: Boolean = false,
        val isDeleting: Boolean = false,
    ) {
        // The answers of the chosen type, the ones shown and saved
        val answers: List<String>
            get() = if (type == MissionType.CODE) codeAnswers else textAnswers

        // The story needs a final mission, and a scan is no attempt: neither has a limit
        val canLimitAttempts: Boolean
            get() = MissionRules.canLimitAttempts(type = type, isFinal = isFinal)

        fun withAnswers(answers: List<String>): EditMissionUIState =
            if (type == MissionType.CODE) copy(codeAnswers = answers) else copy(textAnswers = answers)

        fun draft(missionId: String?): MissionDraft =
            MissionDraft(
                missionId = missionId,
                title = title,
                statement = statement,
                type = type,
                answers = answers,
                trigger = if (trigger is MissionTrigger.ChatKeyword) MissionTrigger.ChatKeyword(keywords = keywords) else trigger,
                isFinal = isFinal,
                maxAttempts = maxAttempts,
            )

        val canSave: Boolean
            get() = isLoaded && !isMissing && !isUnknown && !isSaving && !isDeleting && MissionRules.isValid(draft(missionId = null))

        fun filledWith(mission: Mission): EditMissionUIState =
            copy(
                title = mission.title,
                statement = mission.statement,
                type = mission.type,
                codeAnswers = if (mission.type == MissionType.CODE) mission.answers.ifEmpty { listOf("") } else listOf(""),
                textAnswers = if (mission.type == MissionType.TEXT) mission.answers.ifEmpty { listOf("") } else listOf(""),
                trigger = mission.trigger ?: MissionTrigger.Manual,
                isUnknown = mission.type == MissionType.UNKNOWN || mission.trigger == MissionTrigger.Unknown,
                keywords = (mission.trigger as? MissionTrigger.ChatKeyword)?.keywords?.ifEmpty { null } ?: listOf(""),
                isFinal = mission.isFinal,
                maxAttempts = mission.maxAttempts,
            )
    }

    sealed interface EditMissionEvent {
        data object Closed : EditMissionEvent

        /** The deletion is over, done or failed: its dialog closes. */
        data object ActionFinished : EditMissionEvent

        data class ShowError(val error: GameError) : EditMissionEvent
    }
}
