package fr.skyle.escapy.domain.usecase.mission

import fr.skyle.escapy.data.exception.FunctionFailureException
import fr.skyle.escapy.domain.exception.InvalidMissionException
import fr.skyle.escapy.domain.exception.TooManyMissionsException
import fr.skyle.escapy.domain.fake.FakeMissionRepository
import fr.skyle.escapy.domain.model.MissionDraft
import fr.skyle.escapy.domain.model.MissionTrigger
import fr.skyle.escapy.domain.model.MissionType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class SaveMissionUseCaseImplTest {

    private val missionRepository = FakeMissionRepository()

    private val saveMissionUseCase = SaveMissionUseCaseImpl(missionRepository = missionRepository)

    private val draft = MissionDraft(
        missionId = null,
        title = " Le mot ",
        statement = "",
        type = MissionType.TEXT,
        answers = listOf(" Lumière ", "", "Lumière"),
        trigger = MissionTrigger.AfterMission(missionId = "safe"),
        isFinal = true,
    )

    @Test
    fun `a new mission gets an id and is sent cleaned`() = runTest {
        // When
        val missionId = saveMissionUseCase(gameId = "game", draft = draft)

        // Then
        assertTrue(missionId.matches(Regex("[A-Za-z0-9]{20}")))
        assertEquals(expected = listOf("save:$missionId:Le mot:TEXT:Lumière:AFTER_MISSION:safe:true"), actual = missionRepository.calls)
    }

    @Test
    fun `a QR mission is sent without answers`() = runTest {
        // When
        saveMissionUseCase(gameId = "game", draft = draft.copy(missionId = "poster", type = MissionType.QR, trigger = MissionTrigger.QrScan))

        // Then
        assertEquals(expected = listOf("save:poster:Le mot:QR::QR_SCAN:null:true"), actual = missionRepository.calls)
    }

    @Test
    fun `a limit of attempts is sent for a mission that may have one and dropped for a final one`() = runTest {
        // When
        saveMissionUseCase(gameId = "game", draft = draft.copy(missionId = "drawer", isFinal = false, maxAttempts = 3))
        saveMissionUseCase(gameId = "game", draft = draft.copy(missionId = "word", maxAttempts = 3))

        // Then
        assertEquals(
            expected = listOf(
                "save:drawer:Le mot:TEXT:Lumière:AFTER_MISSION:safe:false:attempts=3",
                "save:word:Le mot:TEXT:Lumière:AFTER_MISSION:safe:true",
            ),
            actual = missionRepository.calls,
        )
    }

    @Test
    fun `a mission changed keeps its id`() = runTest {
        // When
        val missionId = saveMissionUseCase(gameId = "game", draft = draft.copy(missionId = "word", trigger = MissionTrigger.Manual))

        // Then
        assertEquals(expected = "word", actual = missionId)
        assertEquals(expected = listOf("save:word:Le mot:TEXT:Lumière:MANUAL:null:true"), actual = missionRepository.calls)
    }

    @Test
    fun `a chat trigger is sent with its keywords cleaned`() = runTest {
        // When
        saveMissionUseCase(
            gameId = "game",
            draft = draft.copy(missionId = "word", trigger = MissionTrigger.ChatKeyword(keywords = listOf(" escalier ", "", "escalier", "cave"))),
        )

        // Then
        assertEquals(expected = listOf("save:word:Le mot:TEXT:Lumière:CHAT_KEYWORD:null:true:escalier|cave"), actual = missionRepository.calls)
    }

    @Test
    fun `an invalid mission is refused before reaching the server and a game full of missions is told`() = runTest {
        // When Then
        assertFailsWith<InvalidMissionException> { saveMissionUseCase(gameId = "game", draft = draft.copy(title = "")) }
        assertTrue(missionRepository.calls.isEmpty())
        missionRepository.failure = FunctionFailureException(reason = "TOO_MANY_MISSIONS")
        assertFailsWith<TooManyMissionsException> { saveMissionUseCase(gameId = "game", draft = draft) }
    }
}
