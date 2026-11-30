package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.data.exception.AccessDeniedException
import fr.skyle.escapy.domain.fake.FakeHintRepository
import fr.skyle.escapy.domain.fake.storedHint
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class WatchHintsUseCaseImplTest {

    private val hintRepository = FakeHintRepository()

    private val watchHintsUseCase = WatchHintsUseCaseImpl(hintRepository = hintRepository)

    @Test
    fun `the hints are read and a kind this version does not know is left out`() = runTest {
        // Given
        hintRepository.hints = flowOf(
            listOf(
                storedHint(id = "audio", type = "AUDIO"),
                storedHint(id = "photo", type = "IMAGE", text = "", imagePath = "games/game/hints/photo.jpg"),
                storedHint(id = "carpet"),
            ),
        )

        // When
        val hints = watchHintsUseCase(gameId = "game").toList().single()

        // Then
        assertEquals(expected = listOf("photo", "carpet"), actual = hints.map { hint -> hint.id })
        assertEquals(expected = listOf("games/game/hints/photo.jpg", null), actual = hints.map { hint -> hint.imagePath })
    }

    @Test
    fun `hints that can no longer be read end without an error`() = runTest {
        // Given
        hintRepository.hints = flow {
            emit(listOf(storedHint(id = "carpet")))
            throw AccessDeniedException()
        }

        // When
        val emissions = watchHintsUseCase(gameId = "game").toList()

        // Then
        assertEquals(expected = 1, actual = emissions.size)
    }
}
