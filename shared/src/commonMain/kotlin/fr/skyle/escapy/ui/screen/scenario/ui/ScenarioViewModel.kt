package fr.skyle.escapy.ui.screen.scenario.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.model.HintTrigger
import fr.skyle.escapy.domain.model.IntroSound
import fr.skyle.escapy.domain.model.Mission
import fr.skyle.escapy.domain.model.PreparedHint
import fr.skyle.escapy.domain.model.Scenario
import fr.skyle.escapy.domain.model.ScenarioDraft
import fr.skyle.escapy.domain.model.StoryCharacter
import fr.skyle.escapy.domain.usecase.hint.LoadHintImageUseCase
import fr.skyle.escapy.domain.usecase.scenario.AddScenarioHintUseCase
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioHintUseCase
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.ExportScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioHintSettingsUseCase
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.WatchScenarioUseCase
import fr.skyle.escapy.domain.validation.GameRules
import fr.skyle.escapy.domain.validation.HintRules
import fr.skyle.escapy.domain.validation.ScenarioRules
import fr.skyle.escapy.platform.share.ShareSheet
import fr.skyle.escapy.platform.sound.SoundPlayer
import fr.skyle.escapy.platform.sound.sound
import fr.skyle.escapy.ui.core.error.GameError
import fr.skyle.escapy.ui.core.error.toGameError
import fr.skyle.escapy.ui.core.hint.lowerHintLimit
import fr.skyle.escapy.ui.core.hint.raiseHintLimit
import fr.skyle.escapy.ui.core.scenario.hoursLeft
import kotlin.time.Clock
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
 * A scenario of the user, new ([scenarioId] null) or to change: its title, its duration, its intro
 * and the sound of its intro, heard once chosen, then, once created, its missions and the games made
 * from it.
 */
class ScenarioViewModel(
    private val scenarioId: String?,
    private val watchScenarioUseCase: WatchScenarioUseCase,
    private val saveScenarioUseCase: SaveScenarioUseCase,
    private val deleteScenarioUseCase: DeleteScenarioUseCase,
    private val addScenarioHintUseCase: AddScenarioHintUseCase,
    private val saveScenarioHintSettingsUseCase: SaveScenarioHintSettingsUseCase,
    private val deleteScenarioHintUseCase: DeleteScenarioHintUseCase,
    private val loadHintImageUseCase: LoadHintImageUseCase,
    private val exportScenarioUseCase: ExportScenarioUseCase,
    private val shareSheet: ShareSheet,
    private val soundPlayer: SoundPlayer,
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
                            isKeptWhilePremium = scenario?.isKeptWhilePremium ?: false,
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
    /** The sheet of a hint opens empty: nothing picked for a hint before, added or not, comes back. */
    fun onHintSheetOpened() = _uiState.update { uiState -> uiState.copy(hintImage = null, hintTextError = null) }

    /** The text of the hint changed: its error no longer applies. */
    fun onHintDraftEdited() = _uiState.update { uiState -> uiState.copy(hintTextError = null) }

    // With or without an image, the rule of the text changes: its error no longer applies
    fun onHintImagePicked(jpeg: ByteArray) = _uiState.update { uiState -> uiState.copy(hintImage = jpeg, hintTextError = null) }

    fun onHintImageRemoved() = _uiState.update { uiState -> uiState.copy(hintImage = null, hintTextError = null) }

    /** Prepares a hint in the scenario: the picked image with [text] as its caption, or [text] alone. */
    fun onHintAddClicked(text: String) {
        val id = scenarioId ?: return
        val uiState = _uiState.value
        val image = uiState.hintImage
        if (uiState.isAddingHint) return
        // A text is needed alone, a caption may be empty: what breaks the rule is told under it
        if (if (image == null) !HintRules.isValidText(text) else !HintRules.isValidCaption(text)) {
            _uiState.update { current -> current.copy(hintTextError = GameError.INVALID_HINT) }
            return
        }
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

    /**
     * Opens what sends a prepared hint, to change it. A trigger of a newer version stays as it is, no
     * choice ticked, until the user makes one: a tap on save never erases it.
     */
    fun onHintTriggerClicked(hintId: String) {
        val hint = _uiState.value.hints.find { candidate -> candidate.id == hintId } ?: return
        _uiState.update { uiState ->
            uiState.copy(triggerEditor = HintTriggerEditor(hintId = hintId, missionId = hint.missionId, trigger = hint.trigger))
        }
    }

    /** The mission the hint helps with, whose hints are its tiers, or none. */
    fun onHintMissionChosen(missionId: String?) = _uiState.update { uiState ->
        val editor = uiState.triggerEditor ?: return@update uiState
        if (editor.isSaving) uiState else uiState.copy(triggerEditor = editor.copy(missionId = missionId, error = null))
    }

    fun onTriggerManualChosen() = updateTrigger { null }

    /** After a time of play: the minutes and the condition chosen before, if any, or ten minutes. */
    fun onTriggerAfterPlayChosen() = updateTrigger { trigger ->
        HintTrigger.AfterPlay(
            minutes = (trigger as? HintTrigger.Timed)?.minutes ?: DEFAULT_AFTER_PLAY_MINUTES.coerceAtMost(_uiState.value.triggerMinutesMax),
            unlessMissionId = (trigger as? HintTrigger.Timed)?.unlessMissionId,
        )
    }

    /** Before the end: the minutes and the condition chosen before, if any, or five minutes. */
    fun onTriggerBeforeEndChosen() = updateTrigger { trigger ->
        HintTrigger.BeforeEnd(
            minutes = (trigger as? HintTrigger.Timed)?.minutes ?: DEFAULT_BEFORE_END_MINUTES.coerceAtMost(_uiState.value.triggerMinutesMax),
            unlessMissionId = (trigger as? HintTrigger.Timed)?.unlessMissionId,
        )
    }

    /** The mission that holds back a trigger of time once solved, or none. */
    fun onTriggerConditionChosen(missionId: String?) = updateTrigger { trigger ->
        when (trigger) {
            is HintTrigger.AfterPlay -> trigger.copy(unlessMissionId = missionId)
            is HintTrigger.BeforeEnd -> trigger.copy(unlessMissionId = missionId)
            else -> trigger
        }
    }

    fun onTriggerMissionChosen(missionId: String) = updateTrigger { HintTrigger.AfterMission(missionId = missionId) }

    // By the minute up to ten, then by five
    fun onTriggerMinutesDecreased() = updateMinutes { minutes -> if (minutes <= MINUTE_STEP_LIMIT) minutes - 1 else minutes - LARGE_MINUTE_STEP }

    fun onTriggerMinutesIncreased() = updateMinutes { minutes -> if (minutes < MINUTE_STEP_LIMIT) minutes + 1 else minutes + LARGE_MINUTE_STEP }

    fun onTriggerDismissed() = _uiState.update { uiState ->
        if (uiState.triggerEditor?.isSaving == true) uiState else uiState.copy(triggerEditor = null)
    }

    /** Saves what sends the hint: the sheet closes once saved, stays open on a failure. */
    fun onTriggerConfirmed() {
        val id = scenarioId ?: return
        val uiState = _uiState.value
        val editor = uiState.triggerEditor ?: return
        if (editor.isSaving) return
        // A mission gone since, or a trigger of a newer version: told in the sheet, to choose again
        if (!uiState.canSaveTrigger) {
            _uiState.update { current -> current.copy(triggerEditor = current.triggerEditor?.copy(error = GameError.INVALID_HINT_SETTINGS)) }
            return
        }
        viewModelScope.launch {
            _uiState.update { current -> current.copy(triggerEditor = current.triggerEditor?.copy(isSaving = true)) }
            try {
                saveScenarioHintSettingsUseCase(scenarioId = id, hintId = editor.hintId, missionId = editor.missionId, trigger = editor.trigger)

                _uiState.update { current -> current.copy(triggerEditor = null) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to save what sends a hint" }

                _uiState.update { current -> current.copy(triggerEditor = current.triggerEditor?.copy(isSaving = false)) }
                _event.send(ScenarioEvent.ShowError(error = exception.toGameError()))
            }
        }
    }

    private fun updateTrigger(change: (HintTrigger?) -> HintTrigger?) = _uiState.update { uiState ->
        val editor = uiState.triggerEditor ?: return@update uiState
        if (editor.isSaving) uiState else uiState.copy(triggerEditor = editor.copy(trigger = change(editor.trigger), error = null))
    }

    private fun updateMinutes(change: (Int) -> Int) = updateTrigger { trigger ->
        val max = _uiState.value.triggerMinutesMax
        when (trigger) {
            is HintTrigger.AfterPlay -> trigger.copy(minutes = change(trigger.minutes).coerceIn(HintRules.TRIGGER_MINUTES_MIN, max))
            is HintTrigger.BeforeEnd -> trigger.copy(minutes = change(trigger.minutes).coerceIn(HintRules.TRIGGER_MINUTES_MIN, max))
            else -> trigger
        }
    }

    fun onTitleChanged(title: String) = _uiState.update { uiState ->
        uiState.copy(title = title.take(GameRules.TITLE_MAX_LENGTH), titleError = null)
    }

    fun onIntroChanged(intro: String) = _uiState.update { uiState -> uiState.copy(intro = intro) }

    fun onEpilogueWonChanged(epilogue: String) = _uiState.update { uiState -> uiState.copy(epilogueWon = epilogue) }

    fun onEpilogueLostChanged(epilogue: String) = _uiState.update { uiState -> uiState.copy(epilogueLost = epilogue) }

    /** The name of the character; an empty one leaves the scenario without. */
    fun onCharacterNameChanged(name: String) =
        _uiState.update { uiState -> uiState.copy(characterName = name.take(ScenarioRules.CHARACTER_NAME_MAX_LENGTH)) }

    fun onCharacterAvatarChosen(avatarId: Int) = _uiState.update { uiState -> uiState.copy(characterAvatarId = avatarId) }

    /** The sound of the intro of the games made from the scenario, or none: heard at once. */
    fun onIntroSoundChosen(introSound: IntroSound?) {
        _uiState.update { uiState -> uiState.copy(introSound = introSound?.name) }
        introSound?.let { sound -> soundPlayer.play(sound.sound) }
    }

    fun onHintLimitDecreased() = _uiState.update { uiState -> uiState.copy(hintLimit = lowerHintLimit(uiState.hintLimit)) }

    fun onHintLimitIncreased() = _uiState.update { uiState -> uiState.copy(hintLimit = raiseHintLimit(uiState.hintLimit)) }

    fun onDurationDecreased() = _uiState.update { uiState ->
        uiState.copy(durationMinutes = (uiState.durationMinutes - GameRules.DURATION_STEP_MINUTES).coerceAtLeast(GameRules.DURATION_MIN_MINUTES))
    }

    fun onDurationIncreased() = _uiState.update { uiState ->
        uiState.copy(durationMinutes = (uiState.durationMinutes + GameRules.DURATION_STEP_MINUTES).coerceAtMost(GameRules.DURATION_MAX_MINUTES))
    }

    /**
     * Shares the scenario as saved, as a zip archive: to keep it past its 48 hours, or give it. Changes
     * not saved yet are not in it.
     */
    fun onExportClicked() {
        if (scenarioId == null || _uiState.value.isExporting) return
        viewModelScope.launch {
            _uiState.update { uiState -> uiState.copy(isExporting = true) }
            try {
                val export = exportScenarioUseCase(scenarioId = scenarioId)
                shareSheet.shareFile(bytes = export.bytes, fileName = export.fileName, mimeType = ZIP_MIME_TYPE)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.e(throwable = exception) { "Failed to export the scenario" }
                _event.send(ScenarioEvent.ShowError(error = exception.toGameError()))
            } finally {
                _uiState.update { uiState -> uiState.copy(isExporting = false) }
            }
        }
    }

    /** Creates the scenario, which then opens with its missions, or saves its changes. */
    // What breaks a rule is told rather than sent: the title under its field, the rest by a message
    fun onSaveClicked() {
        val uiState = _uiState.value
        if (!uiState.isLoaded || uiState.isSaving || uiState.isDeleting) return
        if (uiState.isMissing) {
            viewModelScope.launch {
                _event.send(ScenarioEvent.ShowError(error = GameError.SCENARIO_NOT_FOUND))
            }
            return
        }
        if (uiState.title.trim().length !in GameRules.TITLE_MIN_LENGTH..GameRules.TITLE_MAX_LENGTH) {
            _uiState.update { current -> current.copy(titleError = GameError.INVALID_GAME_TITLE) }
            return
        }
        if (!ScenarioRules.isValid(uiState.draft(scenarioId = null))) {
            viewModelScope.launch {
                _event.send(ScenarioEvent.ShowError(error = GameError.INVALID_SCENARIO))
            }
            return
        }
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
        // Shown under the title: one that breaks the rule, once saved
        val titleError: GameError? = null,
        val durationMinutes: Int = GameRules.DURATION_DEFAULT_MINUTES,
        val intro: String = "",
        val epilogueWon: String = "",
        val epilogueLost: String = "",
        // The character who speaks to the players, none while its name is empty
        val characterName: String = "",
        val characterAvatarId: Int = DEFAULT_CHARACTER_AVATAR_ID,
        // The hints a game made from it may send at most, null for none
        val hintLimit: Int? = null,
        // The sound of the intro of the games made from it, as stored: a name of a newer version stays as it is
        val introSound: String? = null,
        val missions: List<Mission> = emptyList(),
        // The hints prepared, their images read, and those that failed
        val hints: List<PreparedHint> = emptyList(),
        val hintImages: Map<String, ByteArray> = emptyMap(),
        val failedHintImageIds: Set<String> = emptySet(),
        // The image picked for the hint being prepared, the part of it sent, and the hint being removed
        val hintImage: ByteArray? = null,
        val hintUploadProgress: Float? = null,
        // What is wrong with the text of the hint being prepared, told under it when added
        val hintTextError: GameError? = null,
        val isAddingHint: Boolean = false,
        val removingHintId: String? = null,
        // What sends a prepared hint, being changed, or null when its sheet is closed
        val triggerEditor: HintTriggerEditor? = null,
        // The hours it is still kept, by the clock of the device
        val hoursLeft: Int? = null,
        // Kept while the user is premium, rather than for some hours
        val isKeptWhilePremium: Boolean = false,
        val isSaving: Boolean = false,
        val isDeleting: Boolean = false,
        val isExporting: Boolean = false,
    ) {
        fun draft(scenarioId: String?): ScenarioDraft =
            ScenarioDraft(
                scenarioId = scenarioId,
                title = title,
                durationMinutes = durationMinutes,
                intro = intro,
                hintLimit = hintLimit,
                introSound = introSound,
                epilogueWon = epilogueWon,
                epilogueLost = epilogueLost,
                character = characterName.takeIf { name -> name.isNotBlank() }?.let { name ->
                    StoryCharacter(name = name, avatarId = characterAvatarId)
                },
            )

        val canSave: Boolean
            get() = isLoaded && !isMissing && !isSaving && !isDeleting && ScenarioRules.isValid(draft(scenarioId = null))

        /**
         * The most minutes a trigger of time waits: less than the duration, past which it would go
         * at once, or never.
         */
        val triggerMinutesMax: Int
            get() = (durationMinutes - 1).coerceIn(HintRules.TRIGGER_MINUTES_MIN, HintRules.TRIGGER_MINUTES_MAX)

        val canSaveTrigger: Boolean
            get() = triggerEditor?.let { editor ->
                !editor.isSaving &&
                    (editor.missionId == null || missions.any { mission -> mission.id == editor.missionId }) &&
                    (editor.trigger == null || HintRules.isValidTrigger(trigger = editor.trigger, missionIds = missions.map { it.id }))
            } ?: false

        val canShorten: Boolean
            get() = durationMinutes > GameRules.DURATION_MIN_MINUTES

        val canLengthen: Boolean
            get() = durationMinutes < GameRules.DURATION_MAX_MINUTES

        fun filledWith(scenario: Scenario): ScenarioUIState =
            copy(
                title = scenario.title,
                durationMinutes = scenario.durationMinutes,
                intro = scenario.intro,
                hintLimit = scenario.hintLimit,
                introSound = scenario.introSound,
                epilogueWon = scenario.epilogueWon,
                epilogueLost = scenario.epilogueLost,
                characterName = scenario.character?.name.orEmpty(),
                characterAvatarId = scenario.character?.avatarId ?: DEFAULT_CHARACTER_AVATAR_ID,
            )
    }

    /**
     * The settings of the prepared hint [hintId], as chosen in its sheet: the mission it helps with,
     * if any, and what sends it; null: by hand only.
     */
    data class HintTriggerEditor(
        val hintId: String,
        val missionId: String?,
        val trigger: HintTrigger?,
        val isSaving: Boolean = false,
        // Told in the sheet when it cannot be saved: a mission gone since, or a trigger of a newer version
        val error: GameError? = null,
    )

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

    private companion object {
        const val DEFAULT_AFTER_PLAY_MINUTES = 10
        const val DEFAULT_BEFORE_END_MINUTES = 5
        const val MINUTE_STEP_LIMIT = 10
        const val LARGE_MINUTE_STEP = 5
    }
}

/** The avatar of a character until the user picks one. */
private const val DEFAULT_CHARACTER_AVATAR_ID = 1

private const val ZIP_MIME_TYPE = "application/zip"
