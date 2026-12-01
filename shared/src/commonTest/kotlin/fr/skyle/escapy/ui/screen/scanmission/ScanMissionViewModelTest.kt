package fr.skyle.escapy.ui.screen.scanmission

import fr.skyle.escapy.domain.exception.NetworkUnavailableException
import fr.skyle.escapy.domain.exception.QrCodeUnknownException
import fr.skyle.escapy.domain.model.QrScan
import fr.skyle.escapy.domain.model.QrScanResult
import fr.skyle.escapy.fake.FakeScanMissionQrCodeUseCase
import fr.skyle.escapy.test.MainDispatcherTest
import fr.skyle.escapy.ui.core.error.GameError
import fr.skyle.escapy.ui.screen.scanmission.ui.ScanMissionViewModel
import fr.skyle.escapy.ui.screen.scanmission.ui.ScanMissionViewModel.ScanMissionEvent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ScanMissionViewModelTest : MainDispatcherTest() {

    private val scanMissionQrCodeUseCase = FakeScanMissionQrCodeUseCase()

    private val viewModel = ScanMissionViewModel(
        gameId = "game",
        scanMissionQrCodeUseCase = scanMissionQrCodeUseCase,
    )

    private val code = "ESCAPY-MISSION:ABCDEFGH23456789"

    @Test
    fun `a code that solves a mission shows it and stops reading until the player goes on`() = runTest {
        // When
        viewModel.onQrCodeRead(content = code)
        val event = viewModel.event.first()
        viewModel.onQrCodeRead(content = code)

        // Then
        assertEquals(expected = listOf("game:$code"), actual = scanMissionQrCodeUseCase.calls)
        assertEquals(expected = ScanMissionEvent.MissionChanged, actual = event)
        assertEquals(expected = scanMissionQrCodeUseCase.scan, actual = viewModel.uiState.value.scan)
        assertFalse(viewModel.uiState.value.isReading)
    }

    @Test
    fun `another code is read after the result and the same one is let be`() = runTest {
        // Given
        viewModel.onQrCodeRead(content = code)
        viewModel.event.first()

        // When
        viewModel.onScanAnotherClicked()
        viewModel.onQrCodeRead(content = code)
        viewModel.onQrCodeRead(content = "ESCAPY-MISSION:BCDEFGH234567892")

        // Then
        assertEquals(expected = listOf("game:$code", "game:ESCAPY-MISSION:BCDEFGH234567892"), actual = scanMissionQrCodeUseCase.calls)
    }

    @Test
    fun `reading pauses while a code is sent so the same code is sent once`() = runTest {
        // Given
        val gate = CompletableDeferred<Unit>()
        scanMissionQrCodeUseCase.gate = gate

        // When
        viewModel.onQrCodeRead(content = code)
        val isReadingWhileSending = viewModel.uiState.value.isReading
        viewModel.onQrCodeRead(content = code)
        gate.complete(Unit)

        // Then
        assertFalse(isReadingWhileSending)
        assertEquals(expected = 1, actual = scanMissionQrCodeUseCase.calls.size)
    }

    @Test
    fun `a code already used is told with its mission and the camera reads on`() = runTest {
        // Given
        val scan = QrScan(result = QrScanResult.ALREADY_UNLOCKED, missionId = "cellar", missionTitle = "La cave")
        scanMissionQrCodeUseCase.scan = scan

        // When
        viewModel.onQrCodeRead(content = code)

        // Then
        assertEquals(expected = ScanMissionEvent.ShowAlreadyUsed(scan = scan), actual = viewModel.event.first())
        assertNull(viewModel.uiState.value.scan)
        assertTrue(viewModel.uiState.value.isReading)
    }

    @Test
    fun `the code of a game or of something else is told and never sent`() = runTest {
        // When
        viewModel.onQrCodeRead(content = "ABC234")
        val gameCode = viewModel.event.first()
        viewModel.onQrCodeRead(content = "https://example.com/menu")
        val other = viewModel.event.first()

        // Then
        assertEquals(expected = ScanMissionEvent.ShowError(error = GameError.GAME_QR_CODE_IN_GAME), actual = gameCode)
        assertEquals(expected = ScanMissionEvent.ShowError(error = GameError.NOT_A_MISSION_QR_CODE), actual = other)
        assertTrue(scanMissionQrCodeUseCase.calls.isEmpty())
    }

    @Test
    fun `an unknown code is let be a while only since a locked mission may unlock`() = runTest {
        // Given
        scanMissionQrCodeUseCase.failure = QrCodeUnknownException()

        // When
        viewModel.onQrCodeRead(content = code)
        val event = viewModel.event.first()
        viewModel.onQrCodeRead(content = code)
        val callsWhileLetBe = scanMissionQrCodeUseCase.calls.size
        advanceTimeBy(6_000)
        viewModel.onQrCodeRead(content = code)

        // Then
        assertEquals(expected = ScanMissionEvent.ShowError(error = GameError.QR_CODE_UNKNOWN), actual = event)
        assertEquals(expected = 1, actual = callsWhileLetBe)
        assertEquals(expected = 2, actual = scanMissionQrCodeUseCase.calls.size)
    }

    @Test
    fun `a network failure is told and the camera reads on`() = runTest {
        // Given
        scanMissionQrCodeUseCase.failure = NetworkUnavailableException()

        // When
        viewModel.onQrCodeRead(content = code)

        // Then
        assertEquals(expected = ScanMissionEvent.ShowError(error = GameError.NETWORK), actual = viewModel.event.first())
        assertTrue(viewModel.uiState.value.isReading)
    }
}
