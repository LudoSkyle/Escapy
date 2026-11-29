package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.domain.exception.InvalidHintException
import fr.skyle.escapy.domain.fake.FakeScenarioRepository
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AddScenarioHintUseCaseImplTest {

    private val scenarioRepository = FakeScenarioRepository()

    private val addScenarioHintUseCase = AddScenarioHintUseCaseImpl(scenarioRepository = scenarioRepository)

    @Test
    fun `a text hint is added at once and an image hint is reserved then sent then added`() = runTest {
        // When
        val textProgress = addScenarioHintUseCase(scenarioId = "manor", text = " Sous le tapis ", jpeg = null).toList()
        val imageProgress = addScenarioHintUseCase(scenarioId = "manor", text = "", jpeg = ByteArray(10)).toList()

        // Then
        assertTrue(textProgress.isEmpty())
        assertEquals(expected = listOf(null, 1f), actual = imageProgress)
        val imageId = scenarioRepository.calls[1].removePrefix("reserveHint:")
        assertEquals(expected = "saveHint:", actual = scenarioRepository.calls[0].take(9))
        assertTrue(scenarioRepository.calls[0].endsWith(":Sous le tapis:false"))
        assertEquals(expected = listOf("uploadHint:$imageId:10", "saveHint:$imageId::true"), actual = scenarioRepository.calls.drop(2))
    }

    @Test
    fun `an empty text hint or an empty image is refused before any call`() = runTest {
        // When Then
        assertFailsWith<InvalidHintException> { addScenarioHintUseCase(scenarioId = "manor", text = "  ", jpeg = null).toList() }
        assertFailsWith<InvalidHintException> { addScenarioHintUseCase(scenarioId = "manor", text = "", jpeg = ByteArray(0)).toList() }
        assertTrue(scenarioRepository.calls.isEmpty())
    }
}
