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

class SaveScenarioHintSettingsUseCaseImplTest {

    private val scenarioRepository = FakeScenarioRepository()

    private val saveScenarioHintSettingsUseCase = SaveScenarioHintSettingsUseCaseImpl(scenarioRepository = scenarioRepository)

    @Test
    fun `each trigger is saved as stored and none is saved as null`() = runTest {
        // When
        saveScenarioHintSettingsUseCase(scenarioId = "manor", hintId = "carpet", missionId = null, trigger = HintTrigger.AfterPlay(minutes = 10))
        saveScenarioHintSettingsUseCase(scenarioId = "manor", hintId = "clock", missionId = null, trigger = HintTrigger.BeforeEnd(minutes = 5, unlessMissionId = "safe"))
        saveScenarioHintSettingsUseCase(scenarioId = "manor", hintId = "safe", missionId = "safe", trigger = HintTrigger.AfterMission(missionId = "safe"))
        saveScenarioHintSettingsUseCase(scenarioId = "manor", hintId = "none", missionId = null, trigger = null)

        // Then
        assertEquals(
            expected = listOf(
                "saveHintSettings:carpet:null:${StoredHintTrigger(type = "AFTER_PLAY", minutes = 10, missionId = null)}",
                "saveHintSettings:clock:null:${StoredHintTrigger(type = "BEFORE_END", minutes = 5, missionId = null, unlessMissionId = "safe")}",
                "saveHintSettings:safe:safe:${StoredHintTrigger(type = "AFTER_MISSION", minutes = null, missionId = "safe")}",
                "saveHintSettings:none:null:null",
            ),
            actual = scenarioRepository.calls,
        )
    }

    @Test
    fun `an unknown trigger is never sent and a refusal of the server is told`() = runTest {
        // When Then
        assertFailsWith<InvalidHintException> {
            saveScenarioHintSettingsUseCase(scenarioId = "manor", hintId = "carpet", missionId = null, trigger = HintTrigger.Unknown)
        }
        assertTrue(scenarioRepository.calls.isEmpty())
        scenarioRepository.failure = FunctionFailureException(reason = "HINT_NOT_FOUND")
        assertFailsWith<HintNotFoundException> { saveScenarioHintSettingsUseCase(scenarioId = "manor", hintId = "gone", missionId = null, trigger = null) }
    }
}
