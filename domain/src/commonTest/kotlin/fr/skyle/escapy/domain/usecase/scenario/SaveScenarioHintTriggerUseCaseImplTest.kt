package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.data.exception.FunctionFailureException
import fr.skyle.escapy.data.model.StoredHintTrigger
import fr.skyle.escapy.domain.exception.HintNotFoundException
import fr.skyle.escapy.domain.exception.InvalidHintException
import fr.skyle.escapy.domain.fake.FakeScenarioRepository
import fr.skyle.escapy.domain.model.HintTrigger
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SaveScenarioHintTriggerUseCaseImplTest {

    private val scenarioRepository = FakeScenarioRepository()

    private val saveScenarioHintTriggerUseCase = SaveScenarioHintTriggerUseCaseImpl(scenarioRepository = scenarioRepository)

    @Test
    fun `each trigger is saved as stored and none is saved as null`() = runTest {
        // When
        saveScenarioHintTriggerUseCase(scenarioId = "manor", hintId = "carpet", trigger = HintTrigger.AfterPlay(minutes = 10))
        saveScenarioHintTriggerUseCase(scenarioId = "manor", hintId = "clock", trigger = HintTrigger.BeforeEnd(minutes = 5, unlessMissionId = "safe"))
        saveScenarioHintTriggerUseCase(scenarioId = "manor", hintId = "safe", trigger = HintTrigger.AfterMission(missionId = "safe"))
        saveScenarioHintTriggerUseCase(scenarioId = "manor", hintId = "none", trigger = null)

        // Then
        assertEquals(
            expected = listOf(
                "saveHintTrigger:carpet:${StoredHintTrigger(type = "AFTER_PLAY", minutes = 10, missionId = null)}",
                "saveHintTrigger:clock:${StoredHintTrigger(type = "BEFORE_END", minutes = 5, missionId = null, unlessMissionId = "safe")}",
                "saveHintTrigger:safe:${StoredHintTrigger(type = "AFTER_MISSION", minutes = null, missionId = "safe")}",
                "saveHintTrigger:none:null",
            ),
            actual = scenarioRepository.calls,
        )
    }

    @Test
    fun `an unknown trigger is never sent and a refusal of the server is told`() = runTest {
        // When Then
        assertFailsWith<InvalidHintException> {
            saveScenarioHintTriggerUseCase(scenarioId = "manor", hintId = "carpet", trigger = HintTrigger.Unknown)
        }
        assertTrue(scenarioRepository.calls.isEmpty())
        scenarioRepository.failure = FunctionFailureException(reason = "HINT_NOT_FOUND")
        assertFailsWith<HintNotFoundException> { saveScenarioHintTriggerUseCase(scenarioId = "manor", hintId = "gone", trigger = null) }
    }
}
