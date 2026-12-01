package fr.skyle.escapy.di

import fr.skyle.escapy.domain.usecase.mission.DeleteMissionUseCase
import fr.skyle.escapy.domain.usecase.mission.SaveMissionUseCase
import fr.skyle.escapy.domain.usecase.mission.WatchMissionsUseCase
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioMissionUseCase
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioMissionUseCase
import fr.skyle.escapy.domain.usecase.scenario.WatchScenarioUseCase
import fr.skyle.escapy.fake.FakeDeleteMissionUseCase
import fr.skyle.escapy.fake.FakeDeleteScenarioMissionUseCase
import fr.skyle.escapy.fake.FakeImageSharer
import fr.skyle.escapy.fake.FakeSoundPlayer
import fr.skyle.escapy.fake.FakeSaveMissionUseCase
import fr.skyle.escapy.fake.FakeSaveScenarioMissionUseCase
import fr.skyle.escapy.fake.FakeWatchMissionsUseCase
import fr.skyle.escapy.fake.FakeWatchScenarioUseCase
import fr.skyle.escapy.platform.share.ImageSharer
import fr.skyle.escapy.platform.sound.SoundPlayer
import fr.skyle.escapy.test.MainDispatcherTest
import fr.skyle.escapy.ui.main.navigation.MissionTarget
import fr.skyle.escapy.ui.screen.editmission.ui.EditMissionViewModel
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class SharedModuleTest : MainDispatcherTest() {

    private val koin = koinApplication {
        allowOverride(true)
        modules(
            sharedModule,
            module {
                single<WatchMissionsUseCase> { FakeWatchMissionsUseCase() }
                single<SaveMissionUseCase> { FakeSaveMissionUseCase() }
                single<DeleteMissionUseCase> { FakeDeleteMissionUseCase() }
                single<WatchScenarioUseCase> { FakeWatchScenarioUseCase() }
                single<SaveScenarioMissionUseCase> { FakeSaveScenarioMissionUseCase() }
                single<DeleteScenarioMissionUseCase> { FakeDeleteScenarioMissionUseCase() }
                single<ImageSharer> { FakeImageSharer() }
                single<SoundPlayer> { FakeSoundPlayer() }
            },
        )
    }.koin

    @Test
    fun `the mission editor opened without a mission creates one`() {
        // When
        val viewModel = koin.get<EditMissionViewModel> { parametersOf(MissionTarget.Game(gameId = "game"), null) }

        // Then
        assertTrue(viewModel.uiState.value.isNew)
    }

    @Test
    fun `the mission editor opened on a mission of a scenario changes it`() {
        // When
        val viewModel = koin.get<EditMissionViewModel> { parametersOf(MissionTarget.Scenario(scenarioId = "manor"), "safe") }

        // Then
        assertFalse(viewModel.uiState.value.isNew)
    }
}
