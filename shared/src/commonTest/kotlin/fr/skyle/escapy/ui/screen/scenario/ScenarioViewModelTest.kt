package fr.skyle.escapy.ui.screen.scenario

import fr.skyle.escapy.domain.exception.HintImageFailedException
import fr.skyle.escapy.domain.exception.HintNotFoundException
import fr.skyle.escapy.domain.exception.TooManyScenariosException
import fr.skyle.escapy.domain.model.HintTrigger
import fr.skyle.escapy.domain.model.IntroSound
import fr.skyle.escapy.domain.model.StoryCharacter
import fr.skyle.escapy.domain.validation.ScenarioRules
import fr.skyle.escapy.fake.FakeAddScenarioHintUseCase
import fr.skyle.escapy.fake.FakeDeleteScenarioHintUseCase
import fr.skyle.escapy.fake.FakeDeleteScenarioUseCase
import fr.skyle.escapy.fake.FakeExportScenarioUseCase
import fr.skyle.escapy.fake.FakeShareSheet
import fr.skyle.escapy.fake.FakeLoadHintImageUseCase
import fr.skyle.escapy.fake.FakeSaveScenarioHintSettingsUseCase
import fr.skyle.escapy.fake.FakeSaveScenarioUseCase
import fr.skyle.escapy.fake.FakeSoundPlayer
import fr.skyle.escapy.fake.FakeWatchScenarioUseCase
import fr.skyle.escapy.fake.preparedHint
import fr.skyle.escapy.fake.scenario
import fr.skyle.escapy.platform.sound.GameSound
import fr.skyle.escapy.test.MainDispatcherTest
import fr.skyle.escapy.ui.core.error.GameError
import fr.skyle.escapy.ui.screen.scenario.ui.ScenarioViewModel
import fr.skyle.escapy.ui.screen.scenario.ui.ScenarioViewModel.ScenarioEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class ScenarioViewModelTest : MainDispatcherTest() {

    private val watchScenarioUseCase = FakeWatchScenarioUseCase()
    private val saveScenarioUseCase = FakeSaveScenarioUseCase()
    private val deleteScenarioUseCase = FakeDeleteScenarioUseCase()
    private val addScenarioHintUseCase = FakeAddScenarioHintUseCase()
    private val saveScenarioHintSettingsUseCase = FakeSaveScenarioHintSettingsUseCase()
    private val deleteScenarioHintUseCase = FakeDeleteScenarioHintUseCase()
    private val loadHintImageUseCase = FakeLoadHintImageUseCase()
    private val soundPlayer = FakeSoundPlayer()
    private val exportScenarioUseCase = FakeExportScenarioUseCase()
    private val shareSheet = FakeShareSheet()

    private val clock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(1_000_000_000L)
    }

    private fun viewModel(scenarioId: String?) =
        ScenarioViewModel(
            scenarioId = scenarioId,
            watchScenarioUseCase = watchScenarioUseCase,
            saveScenarioUseCase = saveScenarioUseCase,
            deleteScenarioUseCase = deleteScenarioUseCase,
            addScenarioHintUseCase = addScenarioHintUseCase,
            saveScenarioHintSettingsUseCase = saveScenarioHintSettingsUseCase,
            deleteScenarioHintUseCase = deleteScenarioHintUseCase,
            loadHintImageUseCase = loadHintImageUseCase,
            exportScenarioUseCase = exportScenarioUseCase,
            shareSheet = shareSheet,
            soundPlayer = soundPlayer,
            clock = clock,
        )

    @Test
    fun `a new scenario is created once valid and opens again by its id`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = null)
        val canSaveEmpty = viewModel.uiState.value.canSave

        // When
        viewModel.onTitleChanged("Le manoir")
        viewModel.onIntroChanged("Minuit sonne.")
        viewModel.onDurationDecreased()
        viewModel.onSaveClicked()

        // Then
        assertFalse(canSaveEmpty)
        assertEquals(expected = 55, actual = saveScenarioUseCase.drafts.single().durationMinutes)
        assertEquals(expected = ScenarioEvent.Created(scenarioId = "new"), actual = viewModel.event.first())
    }

    @Test
    fun `a title too short is told under it until it changes and nothing is saved`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = null)

        // When
        viewModel.onTitleChanged("Le")
        viewModel.onSaveClicked()
        val told = viewModel.uiState.value.titleError
        viewModel.onTitleChanged("Le manoir")

        // Then
        assertEquals(expected = GameError.INVALID_GAME_TITLE, actual = told)
        assertEquals(expected = null, actual = viewModel.uiState.value.titleError)
        assertTrue(saveScenarioUseCase.drafts.isEmpty())
    }

    @Test
    fun `an intro too long is told by a message and nothing is saved`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = null)
        viewModel.onTitleChanged("Le manoir")
        viewModel.onIntroChanged("a".repeat(n = ScenarioRules.INTRO_MAX_LENGTH + 1))

        // When
        viewModel.onSaveClicked()

        // Then
        assertEquals(expected = ScenarioEvent.ShowError(error = GameError.INVALID_SCENARIO), actual = viewModel.event.first())
        assertTrue(saveScenarioUseCase.drafts.isEmpty())
    }

    @Test
    fun `a prepared hint without text is told under it until the text changes`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")
        watchScenarioUseCase.scenario.emit(scenario(id = "manor"))

        // When
        viewModel.onHintAddClicked(text = " ")
        val told = viewModel.uiState.value.hintTextError
        viewModel.onHintDraftEdited()
        val edited = viewModel.uiState.value.hintTextError
        viewModel.onHintAddClicked(text = " ")
        viewModel.onHintImagePicked(jpeg = ByteArray(10))

        // Then
        assertEquals(expected = GameError.INVALID_HINT, actual = told)
        assertEquals(expected = null, actual = edited)
        assertEquals(expected = null, actual = viewModel.uiState.value.hintTextError)
        assertTrue(addScenarioHintUseCase.calls.isEmpty())
    }

    @Test
    fun `a scenario fills its limit of hints which goes down to none and is saved`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")
        watchScenarioUseCase.scenario.emit(scenario(id = "manor").copy(hintLimit = 2))
        val filled = viewModel.uiState.value.hintLimit

        // When
        repeat(3) { viewModel.onHintLimitDecreased() }
        viewModel.onSaveClicked()

        // Then
        assertEquals(expected = 2, actual = filled)
        assertEquals(expected = null, actual = saveScenarioUseCase.drafts.single().hintLimit)
    }

    @Test
    fun `a sound of the intro chosen is heard and saved and one of a newer version is saved as it is`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")
        watchScenarioUseCase.scenario.emit(scenario(id = "manor").copy(introSound = "RAIN"))
        val filled = viewModel.uiState.value.introSound

        // When
        viewModel.onSaveClicked()
        viewModel.onIntroSoundChosen(IntroSound.BELLS)
        viewModel.onSaveClicked()
        viewModel.onIntroSoundChosen(null)
        viewModel.onSaveClicked()

        // Then
        assertEquals(expected = "RAIN", actual = filled)
        assertEquals(expected = listOf(GameSound.INTRO_BELLS), actual = soundPlayer.played)
        assertEquals(expected = listOf("RAIN", "BELLS", null), actual = saveScenarioUseCase.drafts.map { draft -> draft.introSound })
    }

    @Test
    fun `a scenario fills its epilogues and its character and an empty name saves none`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")
        watchScenarioUseCase.scenario.emit(
            scenario(id = "manor").copy(
                epilogueWon = "Le jour se lève.",
                epilogueLost = "La nuit tombe.",
                character = StoryCharacter(name = "Le Professeur", avatarId = 7),
            ),
        )
        val filled = viewModel.uiState.value

        // When
        viewModel.onEpilogueLostChanged("Le manoir vous garde.")
        viewModel.onCharacterAvatarChosen(avatarId = 12)
        viewModel.onSaveClicked()
        viewModel.onCharacterNameChanged("  ")
        viewModel.onSaveClicked()

        // Then
        assertEquals(expected = "Le jour se lève.", actual = filled.epilogueWon)
        assertEquals(expected = "Le Professeur", actual = filled.characterName)
        assertEquals(expected = 7, actual = filled.characterAvatarId)
        val (changed, withoutCharacter) = saveScenarioUseCase.drafts
        assertEquals(expected = "Le manoir vous garde.", actual = changed.epilogueLost)
        assertEquals(expected = StoryCharacter(name = "Le Professeur", avatarId = 12), actual = changed.character)
        assertEquals(expected = null, actual = withoutCharacter.character)
    }

    @Test
    fun `a scenario fills the form once and shows its missions as they change`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")

        // When
        watchScenarioUseCase.scenario.emit(scenario(id = "manor", missionIds = listOf("safe")))
        viewModel.onTitleChanged("Le manoir hanté")
        watchScenarioUseCase.scenario.emit(scenario(id = "manor", missionIds = listOf("safe", "word")))
        viewModel.onSaveClicked()

        // Then
        assertEquals(expected = "Le manoir hanté", actual = viewModel.uiState.value.title)
        assertEquals(expected = listOf("safe", "word"), actual = viewModel.uiState.value.missions.map { mission -> mission.id })
        assertEquals(expected = ScenarioEvent.Saved, actual = viewModel.event.first())
    }

    @Test
    fun `a refusal is told and a scenario gone shows missing`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")
        watchScenarioUseCase.scenario.emit(scenario(id = "manor"))
        saveScenarioUseCase.failure = TooManyScenariosException()

        // When
        viewModel.onSaveClicked()
        val refusal = viewModel.event.first()
        watchScenarioUseCase.scenario.emit(null)

        // Then
        assertEquals(expected = ScenarioEvent.ShowError(error = GameError.TOO_MANY_SCENARIOS), actual = refusal)
        assertTrue(viewModel.uiState.value.isMissing)
    }

    @Test
    fun `a hint is prepared with its picked image then removed and its images read once`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")
        watchScenarioUseCase.scenario.emit(
            scenario(id = "manor", hints = listOf(preparedHint(id = "photo", imagePath = "scenarios/manor/hints/photo.jpg"))),
        )
        viewModel.onHintImagePicked(jpeg = ByteArray(10))

        // When
        viewModel.onHintAddClicked(text = "Le tableau")
        val added = viewModel.event.first()
        viewModel.onHintRemoveConfirmed(hintId = "photo")

        // Then
        assertEquals(expected = listOf("manor:Le tableau:10"), actual = addScenarioHintUseCase.calls)
        assertEquals(expected = ScenarioEvent.HintAdded, actual = added)
        assertEquals(expected = null, actual = viewModel.uiState.value.hintImage)
        assertEquals(expected = listOf("manor:photo"), actual = deleteScenarioHintUseCase.calls)
        assertEquals(expected = listOf("scenarios/manor/hints/photo.jpg"), actual = loadHintImageUseCase.calls)
        assertEquals(expected = setOf("photo"), actual = viewModel.uiState.value.hintImages.keys)
    }

    @Test
    fun `an image picked for a prepared hint does not come back when its sheet opens again`() = runTest {
        // Given: an image picked, then its sheet closed without adding it
        val viewModel = viewModel(scenarioId = "manor")
        watchScenarioUseCase.scenario.emit(scenario(id = "manor"))
        viewModel.onHintImagePicked(jpeg = ByteArray(10))

        // When
        viewModel.onHintSheetOpened()

        // Then
        assertEquals(expected = null, actual = viewModel.uiState.value.hintImage)
    }

    @Test
    fun `a trigger of time keeps its minutes from one kind to the other and stays under the duration`() = runTest {
        // Given: a scenario of 45 minutes
        val viewModel = viewModel(scenarioId = "manor")
        watchScenarioUseCase.scenario.emit(scenario(id = "manor", hints = listOf(preparedHint(id = "carpet"))))
        viewModel.onHintTriggerClicked(hintId = "carpet")

        // When
        viewModel.onTriggerAfterPlayChosen()
        val chosen = viewModel.uiState.value.triggerEditor?.trigger
        repeat(3) { viewModel.onTriggerMinutesIncreased() }
        viewModel.onTriggerBeforeEndChosen()
        val switched = viewModel.uiState.value.triggerEditor?.trigger
        repeat(10) { viewModel.onTriggerMinutesIncreased() }

        // Then
        assertEquals(expected = HintTrigger.AfterPlay(minutes = 10), actual = chosen)
        assertEquals(expected = HintTrigger.BeforeEnd(minutes = 25), actual = switched)
        assertEquals(expected = HintTrigger.BeforeEnd(minutes = 44), actual = viewModel.uiState.value.triggerEditor?.trigger)
    }

    @Test
    fun `a trigger is saved and its sheet closes and a failure keeps it open and an unknown one is never saved as is`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")
        watchScenarioUseCase.scenario.emit(
            scenario(id = "manor", hints = listOf(preparedHint(id = "carpet", trigger = HintTrigger.Unknown), preparedHint(id = "clock"))),
        )

        // When
        viewModel.onHintTriggerClicked(hintId = "carpet")
        val unknownKept = viewModel.uiState.value.triggerEditor?.trigger
        val canSaveUnknown = viewModel.uiState.value.canSaveTrigger
        viewModel.onTriggerMissionChosen(missionId = "safe")
        viewModel.onTriggerConfirmed()
        val afterSave = viewModel.uiState.value.triggerEditor
        saveScenarioHintSettingsUseCase.failure = HintNotFoundException()
        viewModel.onHintTriggerClicked(hintId = "clock")
        viewModel.onTriggerConfirmed()

        // Then
        assertEquals(expected = HintTrigger.Unknown, actual = unknownKept)
        assertFalse(canSaveUnknown)
        assertEquals(expected = null, actual = afterSave)
        assertEquals(expected = listOf("manor:carpet:null:${HintTrigger.AfterMission(missionId = "safe")}", "manor:clock:null:null"), actual = saveScenarioHintSettingsUseCase.calls)
        assertEquals(expected = "clock", actual = viewModel.uiState.value.triggerEditor?.hintId)
        assertFalse(viewModel.uiState.value.triggerEditor!!.isSaving)
        assertTrue(viewModel.event.first() is ScenarioEvent.ShowError)
    }

    @Test
    fun `a condition stays from one trigger of time to the other and is saved`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")
        watchScenarioUseCase.scenario.emit(scenario(id = "manor", hints = listOf(preparedHint(id = "carpet"))))
        viewModel.onHintTriggerClicked(hintId = "carpet")

        // When
        viewModel.onTriggerAfterPlayChosen()
        viewModel.onTriggerConditionChosen(missionId = "safe")
        viewModel.onTriggerBeforeEndChosen()
        val switched = viewModel.uiState.value.triggerEditor?.trigger
        viewModel.onTriggerMinutesIncreased()
        viewModel.onTriggerConfirmed()

        // Then
        assertEquals(expected = HintTrigger.BeforeEnd(minutes = 10, unlessMissionId = "safe"), actual = switched)
        assertEquals(
            expected = listOf("manor:carpet:null:${HintTrigger.BeforeEnd(minutes = 15, unlessMissionId = "safe")}"),
            actual = saveScenarioHintSettingsUseCase.calls,
        )
    }

    @Test
    fun `a hint is attached to a mission of the scenario and saved with its trigger as they were`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")
        watchScenarioUseCase.scenario.emit(
            scenario(id = "manor", hints = listOf(preparedHint(id = "carpet", trigger = HintTrigger.BeforeEnd(minutes = 5)))),
        )
        viewModel.onHintTriggerClicked(hintId = "carpet")

        // When
        viewModel.onHintMissionChosen(missionId = "gone")
        val canSaveGone = viewModel.uiState.value.canSaveTrigger
        viewModel.onHintMissionChosen(missionId = "safe")
        viewModel.onTriggerConfirmed()

        // Then
        assertFalse(canSaveGone)
        assertEquals(expected = listOf("manor:carpet:safe:${HintTrigger.BeforeEnd(minutes = 5)}"), actual = saveScenarioHintSettingsUseCase.calls)
    }

    @Test
    fun `a condition on a mission not in the scenario cannot be saved`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")
        watchScenarioUseCase.scenario.emit(scenario(id = "manor", hints = listOf(preparedHint(id = "carpet"))))
        viewModel.onHintTriggerClicked(hintId = "carpet")

        // When
        viewModel.onTriggerAfterPlayChosen()
        viewModel.onTriggerConditionChosen(missionId = "gone")

        // Then
        assertFalse(viewModel.uiState.value.canSaveTrigger)
    }

    @Test
    fun `a trigger of a mission not in the scenario cannot be saved`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")
        watchScenarioUseCase.scenario.emit(scenario(id = "manor", hints = listOf(preparedHint(id = "carpet"))))
        viewModel.onHintTriggerClicked(hintId = "carpet")

        // When
        viewModel.onTriggerMissionChosen(missionId = "gone")
        viewModel.onTriggerConfirmed()
        val canSave = viewModel.uiState.value.canSaveTrigger
        val told = viewModel.uiState.value.triggerEditor?.error
        viewModel.onTriggerManualChosen()

        // Then
        assertFalse(canSave)
        assertTrue(saveScenarioHintSettingsUseCase.calls.isEmpty())
        assertEquals(expected = GameError.INVALID_HINT_SETTINGS, actual = told)
        assertEquals(expected = null, actual = viewModel.uiState.value.triggerEditor?.error)
    }

    @Test
    fun `a scenario is shared as a zip archive and a failure is told`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")

        // When
        viewModel.onExportClicked()
        exportScenarioUseCase.failure = HintImageFailedException()
        viewModel.onExportClicked()

        // Then
        assertEquals(expected = listOf("manor", "manor"), actual = exportScenarioUseCase.calls)
        assertEquals(expected = setOf("Le manoir.zip"), actual = shareSheet.files.keys)
        assertEquals(expected = ScenarioEvent.ShowError(error = GameError.HINT_IMAGE_FAILED), actual = viewModel.event.first())
        assertFalse(viewModel.uiState.value.isExporting)
    }

    @Test
    fun `a scenario deleted closes the screen`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")

        // When
        viewModel.onDeleteConfirmed()

        // Then
        assertEquals(expected = listOf("manor"), actual = deleteScenarioUseCase.calls)
        assertEquals(expected = ScenarioEvent.Closed, actual = viewModel.event.first())
    }
}
