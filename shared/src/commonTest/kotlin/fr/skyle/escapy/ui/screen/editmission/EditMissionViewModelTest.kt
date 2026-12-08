package fr.skyle.escapy.ui.screen.editmission

import fr.skyle.escapy.domain.exception.TooManyMissionsException
import fr.skyle.escapy.domain.model.MissionState
import fr.skyle.escapy.domain.model.MissionTrigger
import fr.skyle.escapy.domain.model.MissionType
import fr.skyle.escapy.domain.validation.MissionRules
import fr.skyle.escapy.fake.FakeDeleteMissionUseCase
import fr.skyle.escapy.fake.FakeDeleteScenarioMissionUseCase
import fr.skyle.escapy.fake.FakeImageBitmap
import fr.skyle.escapy.fake.FakeSaveMissionUseCase
import fr.skyle.escapy.fake.FakeSaveScenarioMissionUseCase
import fr.skyle.escapy.fake.FakeShareSheet
import fr.skyle.escapy.fake.FakeWatchMissionsUseCase
import fr.skyle.escapy.fake.FakeWatchScenarioUseCase
import fr.skyle.escapy.fake.mission
import fr.skyle.escapy.fake.scenario
import fr.skyle.escapy.test.MainDispatcherTest
import fr.skyle.escapy.ui.core.error.GameError
import fr.skyle.escapy.ui.screen.editmission.ui.EditMissionViewModel
import fr.skyle.escapy.ui.screen.editmission.ui.EditMissionViewModel.EditMissionEvent
import fr.skyle.escapy.ui.screen.editmission.ui.GameMissionStore
import fr.skyle.escapy.ui.screen.editmission.ui.ScenarioMissionStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class EditMissionViewModelTest : MainDispatcherTest() {

    private val watchMissionsUseCase = FakeWatchMissionsUseCase()
    private val saveMissionUseCase = FakeSaveMissionUseCase()
    private val deleteMissionUseCase = FakeDeleteMissionUseCase()
    private val shareSheet = FakeShareSheet()

    private fun viewModel(missionId: String?) =
        EditMissionViewModel(
            missionId = missionId,
            store = GameMissionStore(
                gameId = "game",
                watchMissionsUseCase = watchMissionsUseCase,
                saveMissionUseCase = saveMissionUseCase,
                deleteMissionUseCase = deleteMissionUseCase,
            ),
            shareSheet = shareSheet,
        )

    @Test
    fun `a mission of a scenario is saved into the scenario`() = runTest {
        // Given
        val watchScenarioUseCase = FakeWatchScenarioUseCase()
        val saveScenarioMissionUseCase = FakeSaveScenarioMissionUseCase()
        val viewModel = EditMissionViewModel(
            missionId = null,
            store = ScenarioMissionStore(
                scenarioId = "manor",
                watchScenarioUseCase = watchScenarioUseCase,
                saveScenarioMissionUseCase = saveScenarioMissionUseCase,
                deleteScenarioMissionUseCase = FakeDeleteScenarioMissionUseCase(),
            ),
            shareSheet = shareSheet,
        )
        watchScenarioUseCase.scenario.emit(scenario(id = "manor", missionIds = listOf("safe")))

        // When
        viewModel.onTitleChanged("Le mot")
        viewModel.onAnswerChanged(index = 0, answer = "0427")
        viewModel.onTriggerChanged(MissionTrigger.AfterMission(missionId = "safe"))
        viewModel.onSaveClicked()

        // Then
        assertEquals(expected = listOf("safe"), actual = viewModel.uiState.value.followableMissions.map { mission -> mission.id })
        assertEquals(expected = listOf("manor:Le mot"), actual = saveScenarioMissionUseCase.calls)
        assertEquals(expected = EditMissionEvent.Closed, actual = viewModel.event.first())
    }

    @Test
    fun `a mission to change fills the form once and later changes do not erase the typing`() = runTest {
        // Given
        val viewModel = viewModel(missionId = "safe")
        watchMissionsUseCase.missions.emit(listOf(mission(id = "safe", trigger = MissionTrigger.OnStart, answers = listOf("0427"))))

        // When
        viewModel.onTitleChanged("Le coffre")
        watchMissionsUseCase.missions.emit(listOf(mission(id = "safe", trigger = MissionTrigger.OnStart, answers = listOf("9999"))))

        // Then
        assertEquals(expected = true, actual = watchMissionsUseCase.asMaster.single())
        assertEquals(expected = "Le coffre", actual = viewModel.uiState.value.title)
        assertEquals(expected = listOf("0427"), actual = viewModel.uiState.value.answers)
        assertEquals(expected = MissionTrigger.OnStart, actual = viewModel.uiState.value.trigger)
    }

    @Test
    fun `a QR mission shows the codes the server drew and is saved without answers`() = runTest {
        // Given
        val viewModel = viewModel(missionId = "poster")
        val poster = mission(id = "poster", trigger = MissionTrigger.QrScan)
            .copy(type = MissionType.QR, solveQrCode = "ESCAPY-MISSION:ABCDEFGH23456789", unlockQrCode = "ESCAPY-MISSION:BCDEFGH234567892")

        // When
        watchMissionsUseCase.missions.emit(listOf(poster))

        // Then
        val uiState = viewModel.uiState.value
        assertEquals(expected = MissionType.QR, actual = uiState.type)
        assertEquals(expected = MissionTrigger.QrScan, actual = uiState.trigger)
        assertEquals(expected = "ESCAPY-MISSION:ABCDEFGH23456789", actual = uiState.solveQrCode)
        assertEquals(expected = "ESCAPY-MISSION:BCDEFGH234567892", actual = uiState.unlockQrCode)
        assertTrue(uiState.canSave)
    }

    @Test
    fun `a mission of a newer version is shown and never saved`() = runTest {
        // Given
        val viewModel = viewModel(missionId = "later")

        // When
        watchMissionsUseCase.missions.emit(listOf(mission(id = "later", trigger = MissionTrigger.Unknown).copy(type = MissionType.UNKNOWN)))
        viewModel.onSaveClicked()
        // Even turned into a mission this version knows: saving it would erase what the newer one wrote
        viewModel.onTypeChanged(MissionType.CODE)
        viewModel.onAnswerChanged(index = 0, answer = "0427")
        viewModel.onTriggerChanged(MissionTrigger.OnStart)
        viewModel.onSaveClicked()

        // Then
        assertTrue(viewModel.uiState.value.isUnknown)
        assertFalse(viewModel.uiState.value.canSave)
        assertTrue(saveMissionUseCase.calls.isEmpty())
        assertEquals(expected = EditMissionEvent.ShowError(error = GameError.MISSION_TOO_NEW), actual = viewModel.event.first())
    }

    @Test
    fun `a QR code is handed to the share sheet under its name`() = runTest {
        // Given
        val viewModel = viewModel(missionId = "poster")
        val image = FakeImageBitmap()

        // When
        viewModel.onShareQrCodeClicked(image = image, fileName = "L’affiche - Résout la mission.png")

        // Then
        assertEquals(expected = listOf("L’affiche - Résout la mission.png"), actual = shareSheet.calls)
    }

    @Test
    fun `a mission may follow neither itself nor one that follows it`() = runTest {
        // Given
        val viewModel = viewModel(missionId = "a")

        // When: b follows a, c follows b, d stands alone
        watchMissionsUseCase.missions.emit(
            listOf(
                mission(id = "a", trigger = MissionTrigger.OnStart),
                mission(id = "b", trigger = MissionTrigger.AfterMission(missionId = "a")),
                mission(id = "c", trigger = MissionTrigger.AfterMission(missionId = "b")),
                mission(id = "d", trigger = MissionTrigger.Manual),
            ),
        )

        // Then
        assertEquals(expected = listOf("d"), actual = viewModel.uiState.value.followableMissions.map { mission -> mission.id })
    }

    @Test
    fun `a new mission is saved once valid and the screen closes`() = runTest {
        // Given
        val viewModel = viewModel(missionId = null)
        watchMissionsUseCase.missions.emit(emptyList())
        val canSaveEmpty = viewModel.uiState.value.canSave

        // When
        viewModel.onTitleChanged("Le mot")
        viewModel.onTypeChanged(MissionType.TEXT)
        viewModel.onAnswerChanged(index = 0, answer = "Lumière")
        viewModel.onAnswerAdded()
        viewModel.onAnswerChanged(index = 1, answer = "Lampe")
        viewModel.onFinalChanged(true)
        viewModel.onSaveClicked()

        // Then
        assertFalse(canSaveEmpty)
        val draft = saveMissionUseCase.drafts.single()
        assertEquals(expected = null, actual = draft.missionId)
        assertEquals(expected = listOf("Lumière", "Lampe"), actual = draft.answers)
        assertTrue(draft.isFinal)
        assertEquals(expected = EditMissionEvent.Closed, actual = viewModel.event.first())
    }

    @Test
    fun `a mission without title is told under it until it changes and nothing is saved`() = runTest {
        // Given
        val viewModel = viewModel(missionId = null)
        watchMissionsUseCase.missions.emit(emptyList())

        // When
        viewModel.onSaveClicked()
        val told = viewModel.uiState.value.titleError
        viewModel.onTitleChanged("Le coffre")

        // Then
        assertEquals(expected = GameError.INVALID_MISSION_TITLE, actual = told)
        assertEquals(expected = null, actual = viewModel.uiState.value.titleError)
        assertTrue(saveMissionUseCase.calls.isEmpty())
    }

    @Test
    fun `a mission without answer is told by a message and nothing is saved`() = runTest {
        // Given
        val viewModel = viewModel(missionId = null)
        watchMissionsUseCase.missions.emit(emptyList())
        viewModel.onTitleChanged("Le coffre")

        // When
        viewModel.onSaveClicked()

        // Then
        assertEquals(expected = EditMissionEvent.ShowError(error = GameError.INVALID_MISSION), actual = viewModel.event.first())
        assertTrue(saveMissionUseCase.calls.isEmpty())
    }

    @Test
    fun `a limit of attempts steps up and down and is saved with the mission`() = runTest {
        // Given
        val viewModel = viewModel(missionId = null)
        watchMissionsUseCase.missions.emit(emptyList())
        viewModel.onTitleChanged("Le tiroir")
        viewModel.onAnswerChanged(index = 0, answer = "0427")

        // When
        viewModel.onMaxAttemptsDecreased()
        val none = viewModel.uiState.value.maxAttempts
        repeat(MissionRules.ATTEMPTS_MAX + 1) { viewModel.onMaxAttemptsIncreased() }
        val highest = viewModel.uiState.value.maxAttempts
        repeat(MissionRules.ATTEMPTS_MAX - 3) { viewModel.onMaxAttemptsDecreased() }
        viewModel.onSaveClicked()

        // Then
        assertNull(none)
        assertEquals(expected = MissionRules.ATTEMPTS_MAX, actual = highest)
        assertEquals(expected = 3, actual = saveMissionUseCase.drafts.single().maxAttempts)
    }

    @Test
    fun `neither a final mission nor a QR one offers a limit of attempts and a mission fills its own`() = runTest {
        // Given
        val viewModel = viewModel(missionId = "drawer")
        watchMissionsUseCase.missions.emit(listOf(mission(id = "drawer", answers = listOf("0427"), maxAttempts = 4)))
        val filled = viewModel.uiState.value

        // When
        viewModel.onFinalChanged(true)
        val final = viewModel.uiState.value.canLimitAttempts
        viewModel.onFinalChanged(false)
        viewModel.onTypeChanged(MissionType.QR)
        val qr = viewModel.uiState.value.canLimitAttempts
        viewModel.onTypeChanged(MissionType.TEXT)

        // Then
        assertEquals(expected = 4, actual = filled.maxAttempts)
        assertTrue(filled.canLimitAttempts)
        assertFalse(final)
        assertFalse(qr)
        assertTrue(viewModel.uiState.value.canLimitAttempts)
        assertEquals(expected = 4, actual = viewModel.uiState.value.maxAttempts)
    }

    @Test
    fun `the answers of each type stay while the other type is tried and the chosen one is saved`() = runTest {
        // Given
        val viewModel = viewModel(missionId = null)
        watchMissionsUseCase.missions.emit(emptyList())
        viewModel.onTitleChanged("Le coffre")
        viewModel.onAnswerChanged(index = 0, answer = "0427")

        // When
        viewModel.onTypeChanged(MissionType.TEXT)
        viewModel.onAnswerChanged(index = 0, answer = "Lumière")
        val textAnswers = viewModel.uiState.value.answers
        viewModel.onTypeChanged(MissionType.CODE)
        val codeAnswers = viewModel.uiState.value.answers
        viewModel.onSaveClicked()

        // Then
        assertEquals(expected = listOf("Lumière"), actual = textAnswers)
        assertEquals(expected = listOf("0427"), actual = codeAnswers)
        assertEquals(expected = listOf("0427"), actual = saveMissionUseCase.drafts.single().answers)
    }

    @Test
    fun `a code keeps its digits only and no more than the longest code`() = runTest {
        // Given
        val viewModel = viewModel(missionId = null)
        watchMissionsUseCase.missions.emit(emptyList())

        // When
        viewModel.onAnswerChanged(index = 0, answer = "12a34567")

        // Then
        assertEquals(expected = listOf("123456"), actual = viewModel.uiState.value.answers)
    }

    @Test
    fun `a chat trigger is saved with its keywords and they stay while another trigger is tried`() = runTest {
        // Given
        val viewModel = viewModel(missionId = null)
        watchMissionsUseCase.missions.emit(emptyList())
        viewModel.onTitleChanged("L'escalier")
        viewModel.onAnswerChanged(index = 0, answer = "0427")

        // When
        viewModel.onTriggerChanged(MissionTrigger.ChatKeyword(keywords = emptyList()))
        val canSaveWithoutKeyword = viewModel.uiState.value.canSave
        viewModel.onKeywordChanged(index = 0, keyword = "escalier")
        viewModel.onKeywordAdded()
        viewModel.onKeywordChanged(index = 1, keyword = "marches")
        viewModel.onTriggerChanged(MissionTrigger.Manual)
        viewModel.onTriggerChanged(MissionTrigger.ChatKeyword(keywords = emptyList()))
        viewModel.onSaveClicked()

        // Then
        assertFalse(canSaveWithoutKeyword)
        assertEquals(
            expected = MissionTrigger.ChatKeyword(keywords = listOf("escalier", "marches")),
            actual = saveMissionUseCase.drafts.single().trigger,
        )
    }

    @Test
    fun `a mission with a chat trigger fills its keywords`() = runTest {
        // Given
        val viewModel = viewModel(missionId = "stairs")

        // When
        watchMissionsUseCase.missions.emit(
            listOf(mission(id = "stairs", trigger = MissionTrigger.ChatKeyword(keywords = listOf("escalier")), answers = listOf("0427"))),
        )

        // Then
        assertEquals(expected = listOf("escalier"), actual = viewModel.uiState.value.keywords)
        assertTrue(viewModel.uiState.value.trigger is MissionTrigger.ChatKeyword)
    }

    @Test
    fun `a refusal of the server is told and keeps the screen`() = runTest {
        // Given
        val viewModel = viewModel(missionId = null)
        watchMissionsUseCase.missions.emit(emptyList())
        viewModel.onTitleChanged("Le coffre")
        viewModel.onAnswerChanged(index = 0, answer = "0427")
        saveMissionUseCase.failure = TooManyMissionsException()

        // When
        viewModel.onSaveClicked()

        // Then
        assertEquals(expected = EditMissionEvent.ShowError(error = GameError.TOO_MANY_MISSIONS), actual = viewModel.event.first())
        assertFalse(viewModel.uiState.value.isSaving)
    }

    @Test
    fun `a mission deleted closes the screen and one deleted elsewhere is told missing`() = runTest {
        // Given
        val viewModel = viewModel(missionId = "safe")
        watchMissionsUseCase.missions.emit(listOf(mission(id = "safe", state = MissionState.LOCKED)))

        // When
        viewModel.onDeleteConfirmed()
        watchMissionsUseCase.missions.emit(emptyList())

        // Then
        assertEquals(expected = listOf("safe"), actual = deleteMissionUseCase.calls)
        assertEquals(expected = EditMissionEvent.Closed, actual = viewModel.event.first())
        assertTrue(viewModel.uiState.value.isMissing)
    }
}
