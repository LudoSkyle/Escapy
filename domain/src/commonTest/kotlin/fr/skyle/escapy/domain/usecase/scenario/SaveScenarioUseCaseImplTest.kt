package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.data.exception.FunctionFailureException
import fr.skyle.escapy.domain.exception.InvalidScenarioException
import fr.skyle.escapy.domain.exception.ScenarioNotFoundException
import fr.skyle.escapy.domain.exception.TooManyScenariosException
import fr.skyle.escapy.domain.fake.FakeScenarioRepository
import fr.skyle.escapy.domain.model.MissionDraft
import fr.skyle.escapy.domain.model.MissionTrigger
import fr.skyle.escapy.domain.model.MissionType
import fr.skyle.escapy.domain.model.ScenarioDraft
import fr.skyle.escapy.domain.model.StoryCharacter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class SaveScenarioUseCaseImplTest {

    private val scenarioRepository = FakeScenarioRepository()

    private val draft = ScenarioDraft(scenarioId = null, title = " Le manoir ", durationMinutes = 45, intro = " Minuit sonne. ")

    @Test
    fun `a new scenario gets an id and is sent trimmed`() = runTest {
        // When
        val scenarioId = SaveScenarioUseCaseImpl(scenarioRepository = scenarioRepository)(draft = draft)

        // Then
        assertTrue(scenarioId.matches(Regex("[A-Za-z0-9]{20}")))
        assertEquals(expected = listOf("save:$scenarioId:Le manoir:45:Minuit sonne."), actual = scenarioRepository.calls)
    }

    @Test
    fun `the limit of hints and the sound of the intro of a scenario are sent with it as read`() = runTest {
        // When
        SaveScenarioUseCaseImpl(scenarioRepository = scenarioRepository)(
            draft = draft.copy(scenarioId = "manor", hintLimit = 3, introSound = "THUNDER"),
        )

        // Then
        assertEquals(expected = listOf("save:manor:Le manoir:45:Minuit sonne.:3:THUNDER"), actual = scenarioRepository.calls)
    }

    @Test
    fun `the epilogues and the character of a scenario are sent trimmed`() = runTest {
        // When
        SaveScenarioUseCaseImpl(scenarioRepository = scenarioRepository)(
            draft = draft.copy(
                scenarioId = "manor",
                epilogueWon = " Le jour se lève. ",
                epilogueLost = "",
                character = StoryCharacter(name = "  Le   Professeur ", avatarId = 7),
            ),
        )

        // Then
        assertEquals(
            expected = listOf("save:manor:Le manoir:45:Minuit sonne.:Le jour se lève.|:Le Professeur@7"),
            actual = scenarioRepository.calls,
        )
    }

    @Test
    fun `an invalid scenario is refused before the server and its refusals are told`() = runTest {
        // Given
        val saveScenarioUseCase = SaveScenarioUseCaseImpl(scenarioRepository = scenarioRepository)

        // When Then
        assertFailsWith<InvalidScenarioException> { saveScenarioUseCase(draft = draft.copy(durationMinutes = 7)) }
        assertFailsWith<InvalidScenarioException> { saveScenarioUseCase(draft = draft.copy(intro = "x".repeat(3001))) }
        assertFailsWith<InvalidScenarioException> { saveScenarioUseCase(draft = draft.copy(hintLimit = 21)) }
        assertFailsWith<InvalidScenarioException> { saveScenarioUseCase(draft = draft.copy(epilogueLost = "x".repeat(3001))) }
        assertFailsWith<InvalidScenarioException> {
            saveScenarioUseCase(draft = draft.copy(character = StoryCharacter(name = "  ", avatarId = 7)))
        }
        assertFailsWith<InvalidScenarioException> {
            saveScenarioUseCase(draft = draft.copy(character = StoryCharacter(name = "x".repeat(31), avatarId = 7)))
        }
        assertTrue(scenarioRepository.calls.isEmpty())
        scenarioRepository.failure = FunctionFailureException(reason = "TOO_MANY_SCENARIOS")
        assertFailsWith<TooManyScenariosException> { saveScenarioUseCase(draft = draft) }
        scenarioRepository.failure = FunctionFailureException(reason = "SCENARIO_NOT_FOUND")
        assertFailsWith<ScenarioNotFoundException> { saveScenarioUseCase(draft = draft.copy(scenarioId = "gone")) }
    }

    @Test
    fun `a mission of a scenario is sent as the mission of a game`() = runTest {
        // When
        SaveScenarioMissionUseCaseImpl(scenarioRepository = scenarioRepository)(
            scenarioId = "manor",
            draft = MissionDraft(
                missionId = "word",
                title = " Le mot ",
                statement = "",
                type = MissionType.TEXT,
                answers = listOf(" Lumière ", ""),
                trigger = MissionTrigger.AfterMission(missionId = "safe"),
                isFinal = true,
            ),
        )

        // Then
        assertEquals(expected = listOf("saveMission:manor:word:Le mot:TEXT:Lumière:AFTER_MISSION:safe:true"), actual = scenarioRepository.calls)
    }

    @Test
    fun `a mission of a scenario is sent with its limit of attempts`() = runTest {
        // When
        SaveScenarioMissionUseCaseImpl(scenarioRepository = scenarioRepository)(
            scenarioId = "manor",
            draft = MissionDraft(
                missionId = "drawer",
                title = "Le tiroir",
                statement = "",
                type = MissionType.CODE,
                answers = listOf("427"),
                trigger = MissionTrigger.OnStart,
                isFinal = false,
                maxAttempts = 3,
            ),
        )

        // Then
        assertEquals(expected = listOf("saveMission:manor:drawer:Le tiroir:CODE:427:ON_START:null:false:attempts=3"), actual = scenarioRepository.calls)
    }
}
