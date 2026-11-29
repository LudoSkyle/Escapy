package fr.skyle.escapy.ui.screen.journal

import fr.skyle.escapy.fake.FakeWatchJournalUseCase
import fr.skyle.escapy.fake.answerEntry
import fr.skyle.escapy.test.MainDispatcherTest
import fr.skyle.escapy.ui.screen.journal.ui.JournalViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JournalViewModelTest : MainDispatcherTest() {

    private val watchJournalUseCase = FakeWatchJournalUseCase()

    @Test
    fun `the journal of the game shows once read with its newest entry first`() = runTest {
        // Given
        val viewModel = JournalViewModel(gameId = "game", watchJournalUseCase = watchJournalUseCase)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        val beforeRead = viewModel.uiState.value.entries

        // When
        watchJournalUseCase.journal.emit(listOf(answerEntry(id = "2", isCorrect = true), answerEntry(id = "1")))

        // Then
        assertNull(beforeRead)
        assertEquals(expected = listOf("game"), actual = watchJournalUseCase.calls)
        assertEquals(expected = listOf("2", "1"), actual = viewModel.uiState.value.entries?.map { entry -> entry.id })
    }
}
