package fr.skyle.escapy.domain.usecase.mission

import fr.skyle.escapy.data.exception.AccessDeniedException
import fr.skyle.escapy.data.model.StoredSession
import fr.skyle.escapy.domain.fake.FakeMissionRepository
import fr.skyle.escapy.domain.fake.FakeSessionRepository
import fr.skyle.escapy.domain.fake.storedMission
import fr.skyle.escapy.domain.model.MissionState
import fr.skyle.escapy.domain.model.MissionTrigger
import fr.skyle.escapy.domain.model.MissionType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class WatchMissionsUseCaseImplTest {

    private val missionRepository = FakeMissionRepository()

    private val watchMissionsUseCase = WatchMissionsUseCaseImpl(
        sessionRepository = FakeSessionRepository().apply {
            sessions = flowOf(StoredSession.SignedIn(userId = "player", isAnonymous = true, email = null, hasPassword = false))
        },
        missionRepository = missionRepository,
    )

    @Test
    fun `a player reads the missions they see and never the full ones`() = runTest {
        // Given
        missionRepository.missions = flowOf(listOf(storedMission(id = "safe", state = "SOLVED", solverId = "player")))

        // When
        val missions = watchMissionsUseCase(gameId = "game", isMaster = false).toList().single()

        // Then
        assertEquals(expected = listOf("watchMissions"), actual = missionRepository.calls)
        assertEquals(expected = MissionType.CODE, actual = missions.single().type)
        assertEquals(expected = MissionState.SOLVED, actual = missions.single().state)
        assertTrue(missions.single().solver!!.isCurrentUser)
        assertNull(missions.single().trigger)
    }

    @Test
    fun `the game master reads every mission with its trigger`() = runTest {
        // Given
        missionRepository.masterMissions = flowOf(
            listOf(
                storedMission(id = "next", state = "LOCKED", triggerType = "AFTER_MISSION", triggerMissionId = "safe"),
                storedMission(id = "stairs", state = "LOCKED", triggerType = "CHAT_KEYWORD", triggerKeywords = listOf("escalier")),
            ),
        )

        // When
        val missions = watchMissionsUseCase(gameId = "game", isMaster = true).toList().single()

        // Then
        assertEquals(expected = listOf("watchMasterMissions"), actual = missionRepository.calls)
        assertEquals(
            expected = listOf(MissionTrigger.AfterMission(missionId = "safe"), MissionTrigger.ChatKeyword(keywords = listOf("escalier"))),
            actual = missions.map { mission -> mission.trigger },
        )
        assertEquals(expected = listOf("0427"), actual = missions.first().answers)
    }

    @Test
    fun `the game master reads the QR codes of a mission and a type or trigger of a newer version as unknown`() = runTest {
        // Given
        missionRepository.masterMissions = flowOf(
            listOf(
                storedMission(id = "poster", state = "LOCKED", triggerType = "QR_SCAN")
                    .copy(type = "QR", solveQrToken = "ABCDEFGH23456789", unlockQrToken = "BCDEFGH234567892"),
                storedMission(id = "later", state = "LOCKED", triggerType = "SOMETHING_NEW").copy(type = "PHOTO"),
            ),
        )

        // When
        val missions = watchMissionsUseCase(gameId = "game", isMaster = true).toList().single()

        // Then
        val poster = missions.first()
        assertEquals(expected = MissionType.QR, actual = poster.type)
        assertEquals(expected = MissionTrigger.QrScan, actual = poster.trigger)
        assertEquals(expected = "ESCAPY-MISSION:ABCDEFGH23456789", actual = poster.solveQrCode)
        assertEquals(expected = "ESCAPY-MISSION:BCDEFGH234567892", actual = poster.unlockQrCode)
        assertEquals(expected = MissionType.UNKNOWN, actual = missions.last().type)
        assertEquals(expected = MissionTrigger.Unknown, actual = missions.last().trigger)
        assertNull(missions.last().solveQrCode)
    }

    @Test
    fun `a player reads the attempts left of a mission with a limit and a closed one`() = runTest {
        // Given
        missionRepository.missions = flowOf(
            listOf(
                storedMission(id = "drawer", wrongAnswerCount = 2, maxAttempts = 3),
                storedMission(id = "side", state = "CLOSED", wrongAnswerCount = 2, maxAttempts = 2),
                storedMission(id = "safe", wrongAnswerCount = 5),
            ),
        )

        // When
        val missions = watchMissionsUseCase(gameId = "game", isMaster = false).toList().single()

        // Then
        assertEquals(expected = listOf(1, 0, null), actual = missions.map { mission -> mission.attemptsLeft })
        assertEquals(expected = MissionState.CLOSED, actual = missions[1].state)
    }

    @Test
    fun `missions that can no longer be read end without an error`() = runTest {
        // Given
        missionRepository.missions = flow {
            emit(listOf(storedMission(id = "safe")))
            throw AccessDeniedException()
        }

        // When
        val emissions = watchMissionsUseCase(gameId = "game", isMaster = false).toList()

        // Then
        assertEquals(expected = 1, actual = emissions.size)
    }
}
