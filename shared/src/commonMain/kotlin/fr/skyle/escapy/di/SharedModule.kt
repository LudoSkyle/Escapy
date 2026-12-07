package fr.skyle.escapy.di

import fr.skyle.escapy.domain.di.domainModule
import fr.skyle.escapy.platform.sound.SoundSettings
import fr.skyle.escapy.ui.core.game.GameEndViewModel
import fr.skyle.escapy.ui.core.mission.ScannedMissions
import fr.skyle.escapy.ui.main.MainViewModel
import fr.skyle.escapy.ui.main.link.OpenedGameLinks
import fr.skyle.escapy.ui.main.navigation.MissionTarget
import fr.skyle.escapy.ui.screen.about.ui.AboutViewModel
import fr.skyle.escapy.ui.screen.changeemail.ui.ChangeEmailViewModel
import fr.skyle.escapy.ui.screen.changepassword.ui.ChangePasswordViewModel
import fr.skyle.escapy.ui.screen.chat.ui.ChatViewModel
import fr.skyle.escapy.ui.screen.creategame.ui.CreateGameViewModel
import fr.skyle.escapy.ui.screen.deleteaccount.ui.DeleteAccountViewModel
import fr.skyle.escapy.ui.screen.editavatar.ui.EditAvatarViewModel
import fr.skyle.escapy.ui.screen.editmission.ui.EditMissionViewModel
import fr.skyle.escapy.ui.screen.editmission.ui.GameMissionStore
import fr.skyle.escapy.ui.screen.editmission.ui.ScenarioMissionStore
import fr.skyle.escapy.ui.screen.editusername.ui.EditUsernameViewModel
import fr.skyle.escapy.ui.screen.forgotpassword.ui.ForgotPasswordViewModel
import fr.skyle.escapy.ui.screen.history.ui.HistoryViewModel
import fr.skyle.escapy.ui.screen.home.ui.HomeViewModel
import fr.skyle.escapy.ui.screen.journal.ui.JournalViewModel
import fr.skyle.escapy.ui.screen.linkaccount.ui.LinkAccountViewModel
import fr.skyle.escapy.ui.screen.play.ui.PlayViewModel
import fr.skyle.escapy.ui.screen.premium.ui.PremiumViewModel
import fr.skyle.escapy.ui.screen.profile.ui.ProfileViewModel
import fr.skyle.escapy.ui.screen.scancode.ui.ScanCodeViewModel
import fr.skyle.escapy.ui.screen.scanmission.ui.ScanMissionViewModel
import fr.skyle.escapy.ui.screen.scenario.ui.ScenarioViewModel
import fr.skyle.escapy.ui.screen.scenarios.ui.ScenariosViewModel
import fr.skyle.escapy.ui.screen.signin.ui.SignInViewModel
import fr.skyle.escapy.ui.screen.signup.ui.SignUpViewModel
import fr.skyle.escapy.ui.screen.waitingroom.ui.WaitingRoomViewModel
import fr.skyle.escapy.ui.screen.welcome.ui.WelcomeViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val sharedModule = module {
    includes(domainModule, platformSharedModule)

    // The choice to mute the sounds of a game, for as long as the app runs
    single { SoundSettings() }

    // The link of a game that opened the app, until it is joined
    single { OpenedGameLinks() }
    single { ScannedMissions() }

    viewModelOf(::MainViewModel)
    viewModelOf(::WelcomeViewModel)
    viewModelOf(::SignInViewModel)
    viewModelOf(::SignUpViewModel)
    viewModelOf(::ForgotPasswordViewModel)
    viewModelOf(::ProfileViewModel)
    viewModelOf(::EditUsernameViewModel)
    viewModelOf(::EditAvatarViewModel)
    viewModelOf(::LinkAccountViewModel)
    viewModelOf(::ChangeEmailViewModel)
    viewModelOf(::ChangePasswordViewModel)
    viewModelOf(::DeleteAccountViewModel)
    viewModelOf(::PremiumViewModel)
    viewModelOf(::HistoryViewModel)
    viewModelOf(::HomeViewModel)
    viewModel { parameters ->
        CreateGameViewModel(
            scenarioId = parameters.values.getOrNull(0) as String?,
            createGameUseCase = get(),
            watchScenarioUseCase = get(),
        )
    }
    viewModelOf(::ScanCodeViewModel)
    // The game the screen opened, given by its route
    viewModel { parameters ->
        WaitingRoomViewModel(
            gameId = parameters.get(),
            watchGameUseCase = get(),
            leaveGameUseCase = get(),
            kickPlayerUseCase = get(),
            cancelGameUseCase = get(),
            startGameUseCase = get(),
            watchMissionsUseCase = get(),
            shareSheet = get(),
        )
    }
    viewModel { parameters ->
        EditMissionViewModel(
            // By position: getOrNull() looks for the first value of a type, which may be another one
            missionId = parameters.values.getOrNull(1) as String?,
            store = when (val target = parameters.get<MissionTarget>()) {
                is MissionTarget.Game -> GameMissionStore(
                    gameId = target.gameId,
                    watchMissionsUseCase = get(),
                    saveMissionUseCase = get(),
                    deleteMissionUseCase = get(),
                )
                is MissionTarget.Scenario -> ScenarioMissionStore(
                    scenarioId = target.scenarioId,
                    watchScenarioUseCase = get(),
                    saveScenarioMissionUseCase = get(),
                    deleteScenarioMissionUseCase = get(),
                )
            },
            shareSheet = get(),
        )
    }
    viewModelOf(::ScenariosViewModel)
    viewModel { parameters ->
        ScenarioViewModel(
            scenarioId = parameters.values.getOrNull(0) as String?,
            watchScenarioUseCase = get(),
            saveScenarioUseCase = get(),
            deleteScenarioUseCase = get(),
            addScenarioHintUseCase = get(),
            saveScenarioHintSettingsUseCase = get(),
            deleteScenarioHintUseCase = get(),
            loadHintImageUseCase = get(),
            exportScenarioUseCase = get(),
            shareSheet = get(),
            soundPlayer = get(),
            clock = get(),
        )
    }
    viewModel { parameters ->
        ScanMissionViewModel(
            gameId = parameters.get(),
            scanMissionQrCodeUseCase = get(),
            scannedMissions = get(),
        )
    }
    viewModel { parameters ->
        JournalViewModel(
            gameId = parameters.get(),
            watchJournalUseCase = get(),
        )
    }
    viewModel { parameters ->
        GameEndViewModel(
            gameId = parameters.get(),
            watchGameUseCase = get(),
        )
    }
    viewModel { parameters ->
        ChatViewModel(
            gameId = parameters.get(),
            watchGameUseCase = get(),
            watchMessagesUseCase = get(),
            sendMessageUseCase = get(),
            expireGameUseCase = get(),
            watchMissionsUseCase = get(),
        )
    }
    viewModel { parameters ->
        PlayViewModel(
            gameId = parameters.get(),
            watchGameUseCase = get(),
            watchMessagesUseCase = get(),
            estimateServerClockOffsetUseCase = get(),
            pauseGameUseCase = get(),
            resumeGameUseCase = get(),
            addTimeUseCase = get(),
            endGameUseCase = get(),
            expireGameUseCase = get(),
            kickPlayerUseCase = get(),
            leaveGameUseCase = get(),
            cancelGameUseCase = get(),
            watchMissionsUseCase = get(),
            submitAnswerUseCase = get(),
            unlockMissionUseCase = get(),
            validateMissionUseCase = get(),
            watchJournalUseCase = get(),
            watchHintsUseCase = get(),
            sendHintUseCase = get(),
            deleteHintUseCase = get(),
            sendImageHintUseCase = get(),
            loadHintImageUseCase = get(),
            watchPreparedHintsUseCase = get(),
            sendPreparedHintUseCase = get(),
            sendDueHintsUseCase = get(),
            cancelHintTriggerUseCase = get(),
            getEpilogueUseCase = get(),
            countMessagesUseCase = get(),
            gameAlert = get(),
            scannedMissions = get(),
            soundPlayer = get(),
            soundSettings = get(),
            clock = get(),
        )
    }
    // The version the host gave when it started
    viewModel { AboutViewModel(appVersion = getProperty(APP_VERSION_PROPERTY)) }
}

/** What only a platform provides, for the screens: the alert of a hint. */
internal expect val platformSharedModule: Module
