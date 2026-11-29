package fr.skyle.escapy.ui.screen.scenarios

import fr.skyle.escapy.fake.FakeWatchScenariosUseCase
import fr.skyle.escapy.fake.scenario
import fr.skyle.escapy.test.MainDispatcherTest
import fr.skyle.escapy.ui.screen.scenarios.ui.ScenariosViewModel
import fr.skyle.escapy.ui.screen.scenarios.ui.ScenariosViewModel.ScenarioItem
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class ScenariosViewModelTest : MainDispatcherTest() {

    private val watchScenariosUseCase = FakeWatchScenariosUseCase()

    private val clock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(NOW_MS)
    }

    @Test
    fun `each scenario shows its missions and the hours it is still kept rounded up`() = runTest {
        // Given
        val viewModel = ScenariosViewModel(watchScenariosUseCase = watchScenariosUseCase, clock = clock)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()

        // When: 30 h 10 min, then 20 min left
        watchScenariosUseCase.scenarios.emit(
            listOf(
                scenario(id = "long", expiresAtMs = NOW_MS + (30 * 60 + 10) * 60_000L, missionIds = listOf("a", "b")),
                scenario(id = "soon", expiresAtMs = NOW_MS + 20 * 60_000L),
            ),
        )

        // Then
        assertEquals(
            expected = listOf(
                ScenarioItem(id = "long", title = "Le manoir", missionCount = 2, hoursLeft = 31),
                ScenarioItem(id = "soon", title = "Le manoir", missionCount = 1, hoursLeft = 0),
            ),
            actual = viewModel.uiState.value.scenarios,
        )
    }

    private companion object {
        const val NOW_MS = 1_000_000_000L
    }
}
