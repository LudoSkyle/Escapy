package fr.skyle.escapy.domain.usecase.mission

import fr.skyle.escapy.data.exception.FunctionFailureException
import fr.skyle.escapy.data.model.StoredQrScan
import fr.skyle.escapy.domain.exception.QrCodeUnknownException
import fr.skyle.escapy.domain.fake.FakeMissionRepository
import fr.skyle.escapy.domain.model.QrScan
import fr.skyle.escapy.domain.model.QrScanResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ScanMissionQrCodeUseCaseImplTest {

    private val missionRepository = FakeMissionRepository()

    private val scanMissionQrCodeUseCase = ScanMissionQrCodeUseCaseImpl(missionRepository = missionRepository)

    @Test
    fun `a code of a mission is sent trimmed and tells what it did`() = runTest {
        // Given
        missionRepository.qrScan = StoredQrScan(result = "UNLOCKED", missionId = "cellar", missionTitle = "La cave")

        // When
        val scan = scanMissionQrCodeUseCase(gameId = "game", content = " ESCAPY-MISSION:ABCDEFGH23456789\n")

        // Then
        assertEquals(expected = listOf("scan:ESCAPY-MISSION:ABCDEFGH23456789"), actual = missionRepository.calls)
        assertEquals(expected = QrScan(result = QrScanResult.UNLOCKED, missionId = "cellar", missionTitle = "La cave"), actual = scan)
    }

    @Test
    fun `anything else is unknown and never sent`() = runTest {
        // When
        assertFailsWith<QrCodeUnknownException> { scanMissionQrCodeUseCase(gameId = "game", content = "ABC234") }

        // Then
        assertTrue(missionRepository.calls.isEmpty())
    }

    @Test
    fun `a code the server does not know is told unknown`() = runTest {
        // Given
        missionRepository.failure = FunctionFailureException(reason = "QR_CODE_UNKNOWN")

        // When / Then
        assertFailsWith<QrCodeUnknownException> { scanMissionQrCodeUseCase(gameId = "game", content = "ESCAPY-MISSION:AAAAAAAAAAAAAAAA") }
    }
}
