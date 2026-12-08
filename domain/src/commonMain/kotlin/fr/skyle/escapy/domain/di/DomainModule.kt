package fr.skyle.escapy.domain.di

import fr.skyle.escapy.data.di.FIREBASE_EMULATOR_PROPERTY as DATA_FIREBASE_EMULATOR_PROPERTY
import fr.skyle.escapy.data.di.PURCHASES_KEY_PROPERTY as DATA_PURCHASES_KEY_PROPERTY
import fr.skyle.escapy.data.di.dataModule
import fr.skyle.escapy.domain.usecase.account.ChangeEmailUseCase
import fr.skyle.escapy.domain.usecase.account.ChangeEmailUseCaseImpl
import fr.skyle.escapy.domain.usecase.account.ChangePasswordUseCase
import fr.skyle.escapy.domain.usecase.account.ChangePasswordUseCaseImpl
import fr.skyle.escapy.domain.usecase.account.DeleteAccountUseCase
import fr.skyle.escapy.domain.usecase.account.DeleteAccountUseCaseImpl
import fr.skyle.escapy.domain.usecase.account.LinkGuestAccountUseCase
import fr.skyle.escapy.domain.usecase.premium.BuyPremiumUseCase
import fr.skyle.escapy.domain.usecase.premium.BuyPremiumUseCaseImpl
import fr.skyle.escapy.domain.usecase.premium.GetPremiumOffersUseCase
import fr.skyle.escapy.domain.usecase.premium.GetPremiumOffersUseCaseImpl
import fr.skyle.escapy.domain.usecase.premium.RefreshPremiumUseCase
import fr.skyle.escapy.domain.usecase.premium.RefreshPremiumUseCaseImpl
import fr.skyle.escapy.domain.usecase.premium.RestorePurchasesUseCase
import fr.skyle.escapy.domain.usecase.premium.RestorePurchasesUseCaseImpl
import fr.skyle.escapy.domain.usecase.premium.WatchPremiumUseCase
import fr.skyle.escapy.domain.usecase.premium.WatchPremiumUseCaseImpl
import fr.skyle.escapy.domain.usecase.account.LinkGuestAccountUseCaseImpl
import fr.skyle.escapy.domain.usecase.account.LinkGuestWithGoogleUseCase
import fr.skyle.escapy.domain.usecase.account.LinkGuestWithGoogleUseCaseImpl
import fr.skyle.escapy.domain.usecase.account.SignOutGuestUseCase
import fr.skyle.escapy.domain.usecase.account.SignOutGuestUseCaseImpl
import fr.skyle.escapy.domain.usecase.auth.SendPasswordResetUseCase
import fr.skyle.escapy.domain.usecase.auth.SendPasswordResetUseCaseImpl
import fr.skyle.escapy.domain.usecase.auth.SignInAsGuestUseCase
import fr.skyle.escapy.domain.usecase.auth.SignInAsGuestUseCaseImpl
import fr.skyle.escapy.domain.usecase.auth.SignInWithEmailUseCase
import fr.skyle.escapy.domain.usecase.auth.SignInWithEmailUseCaseImpl
import fr.skyle.escapy.domain.usecase.auth.SignInWithGoogleUseCase
import fr.skyle.escapy.domain.usecase.auth.SignInWithGoogleUseCaseImpl
import fr.skyle.escapy.domain.usecase.auth.SignOutUseCase
import fr.skyle.escapy.domain.usecase.auth.SignOutUseCaseImpl
import fr.skyle.escapy.domain.usecase.auth.SignUpWithEmailUseCase
import fr.skyle.escapy.domain.usecase.auth.SignUpWithEmailUseCaseImpl
import fr.skyle.escapy.domain.usecase.chat.CountMessagesUseCase
import fr.skyle.escapy.domain.usecase.chat.CountMessagesUseCaseImpl
import fr.skyle.escapy.domain.usecase.chat.SendMessageUseCase
import fr.skyle.escapy.domain.usecase.chat.SendMessageUseCaseImpl
import fr.skyle.escapy.domain.usecase.chat.WatchMessagesUseCase
import fr.skyle.escapy.domain.usecase.chat.WatchMessagesUseCaseImpl
import fr.skyle.escapy.domain.usecase.clock.EstimateServerClockOffsetUseCase
import fr.skyle.escapy.domain.usecase.clock.EstimateServerClockOffsetUseCaseImpl
import fr.skyle.escapy.domain.usecase.game.AddTimeUseCase
import fr.skyle.escapy.domain.usecase.game.AddTimeUseCaseImpl
import fr.skyle.escapy.domain.usecase.game.CancelGameUseCase
import fr.skyle.escapy.domain.usecase.game.CancelGameUseCaseImpl
import fr.skyle.escapy.domain.usecase.game.CreateGameUseCase
import fr.skyle.escapy.domain.usecase.game.CreateGameUseCaseImpl
import fr.skyle.escapy.domain.usecase.game.EndGameUseCase
import fr.skyle.escapy.domain.usecase.game.EndGameUseCaseImpl
import fr.skyle.escapy.domain.usecase.game.ExpireGameUseCase
import fr.skyle.escapy.domain.usecase.game.ExpireGameUseCaseImpl
import fr.skyle.escapy.domain.usecase.game.GetEpilogueUseCase
import fr.skyle.escapy.domain.usecase.game.GetEpilogueUseCaseImpl
import fr.skyle.escapy.domain.usecase.game.JoinGameUseCase
import fr.skyle.escapy.domain.usecase.game.JoinGameUseCaseImpl
import fr.skyle.escapy.domain.usecase.game.KickPlayerUseCase
import fr.skyle.escapy.domain.usecase.game.KickPlayerUseCaseImpl
import fr.skyle.escapy.domain.usecase.game.LeaveGameUseCase
import fr.skyle.escapy.domain.usecase.game.LeaveGameUseCaseImpl
import fr.skyle.escapy.domain.usecase.game.PauseGameUseCase
import fr.skyle.escapy.domain.usecase.game.PauseGameUseCaseImpl
import fr.skyle.escapy.domain.usecase.game.ResumeGameUseCase
import fr.skyle.escapy.domain.usecase.game.ResumeGameUseCaseImpl
import fr.skyle.escapy.domain.usecase.game.StartGameUseCase
import fr.skyle.escapy.domain.usecase.game.StartGameUseCaseImpl
import fr.skyle.escapy.domain.usecase.game.WatchGameUseCase
import fr.skyle.escapy.domain.usecase.game.WatchGameUseCaseImpl
import fr.skyle.escapy.domain.usecase.game.WatchMyGamesUseCase
import fr.skyle.escapy.domain.usecase.game.WatchMyGamesUseCaseImpl
import fr.skyle.escapy.domain.usecase.hint.CancelHintTriggerUseCase
import fr.skyle.escapy.domain.usecase.hint.CancelHintTriggerUseCaseImpl
import fr.skyle.escapy.domain.usecase.hint.DeleteHintUseCase
import fr.skyle.escapy.domain.usecase.hint.DeleteHintUseCaseImpl
import fr.skyle.escapy.domain.usecase.hint.LoadHintImageUseCase
import fr.skyle.escapy.domain.usecase.hint.LoadHintImageUseCaseImpl
import fr.skyle.escapy.domain.usecase.hint.SendDueHintsUseCase
import fr.skyle.escapy.domain.usecase.hint.SendDueHintsUseCaseImpl
import fr.skyle.escapy.domain.usecase.hint.SendHintUseCase
import fr.skyle.escapy.domain.usecase.hint.SendHintUseCaseImpl
import fr.skyle.escapy.domain.usecase.hint.SendImageHintUseCase
import fr.skyle.escapy.domain.usecase.hint.SendImageHintUseCaseImpl
import fr.skyle.escapy.domain.usecase.hint.SendPreparedHintUseCase
import fr.skyle.escapy.domain.usecase.hint.SendPreparedHintUseCaseImpl
import fr.skyle.escapy.domain.usecase.hint.WatchHintsUseCase
import fr.skyle.escapy.domain.usecase.hint.WatchHintsUseCaseImpl
import fr.skyle.escapy.domain.usecase.hint.WatchPreparedHintsUseCase
import fr.skyle.escapy.domain.usecase.hint.WatchPreparedHintsUseCaseImpl
import fr.skyle.escapy.domain.usecase.journal.WatchJournalUseCase
import fr.skyle.escapy.domain.usecase.journal.WatchJournalUseCaseImpl
import fr.skyle.escapy.domain.usecase.mission.DeleteMissionUseCase
import fr.skyle.escapy.domain.usecase.mission.DeleteMissionUseCaseImpl
import fr.skyle.escapy.domain.usecase.mission.SaveMissionUseCase
import fr.skyle.escapy.domain.usecase.mission.SaveMissionUseCaseImpl
import fr.skyle.escapy.domain.usecase.mission.ScanMissionQrCodeUseCase
import fr.skyle.escapy.domain.usecase.mission.ScanMissionQrCodeUseCaseImpl
import fr.skyle.escapy.domain.usecase.mission.SubmitAnswerUseCase
import fr.skyle.escapy.domain.usecase.mission.SubmitAnswerUseCaseImpl
import fr.skyle.escapy.domain.usecase.mission.UnlockMissionUseCase
import fr.skyle.escapy.domain.usecase.mission.UnlockMissionUseCaseImpl
import fr.skyle.escapy.domain.usecase.mission.ValidateMissionUseCase
import fr.skyle.escapy.domain.usecase.mission.ValidateMissionUseCaseImpl
import fr.skyle.escapy.domain.usecase.mission.WatchMissionsUseCase
import fr.skyle.escapy.domain.usecase.mission.WatchMissionsUseCaseImpl
import fr.skyle.escapy.domain.usecase.profile.EnsureProfileUseCase
import fr.skyle.escapy.domain.usecase.profile.EnsureProfileUseCaseImpl
import fr.skyle.escapy.domain.usecase.profile.UpdateAvatarUseCase
import fr.skyle.escapy.domain.usecase.profile.UpdateAvatarUseCaseImpl
import fr.skyle.escapy.domain.usecase.profile.UpdateUsernameUseCase
import fr.skyle.escapy.domain.usecase.profile.UpdateUsernameUseCaseImpl
import fr.skyle.escapy.domain.usecase.profile.WatchProfileUseCase
import fr.skyle.escapy.domain.usecase.profile.WatchProfileUseCaseImpl
import fr.skyle.escapy.domain.usecase.scenario.AddScenarioHintUseCase
import fr.skyle.escapy.domain.usecase.scenario.AddScenarioHintUseCaseImpl
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioHintUseCase
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioHintUseCaseImpl
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioMissionUseCase
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioMissionUseCaseImpl
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.DeleteScenarioUseCaseImpl
import fr.skyle.escapy.domain.usecase.scenario.ExportScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.ExportScenarioUseCaseImpl
import fr.skyle.escapy.domain.usecase.scenario.ImportScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.ImportScenarioUseCaseImpl
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioHintSettingsUseCase
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioHintSettingsUseCaseImpl
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioMissionUseCase
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioMissionUseCaseImpl
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.SaveScenarioUseCaseImpl
import fr.skyle.escapy.domain.usecase.scenario.WatchScenarioUseCase
import fr.skyle.escapy.domain.usecase.scenario.WatchScenarioUseCaseImpl
import fr.skyle.escapy.domain.usecase.scenario.WatchScenariosUseCase
import fr.skyle.escapy.domain.usecase.scenario.WatchScenariosUseCaseImpl
import fr.skyle.escapy.domain.usecase.session.IsSessionRevokedUseCase
import fr.skyle.escapy.domain.usecase.session.IsSessionRevokedUseCaseImpl
import fr.skyle.escapy.domain.usecase.session.WatchSessionUseCase
import fr.skyle.escapy.domain.usecase.session.WatchSessionUseCaseImpl
import kotlin.time.Clock
import kotlin.time.TimeSource
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

val domainModule = module {
    includes(dataModule)

    // Time: injected, so that tests pass their own
    single<Clock> { Clock.System }
    single<TimeSource> { TimeSource.Monotonic }

    // Session
    factoryOf(::WatchSessionUseCaseImpl) bind WatchSessionUseCase::class
    factoryOf(::IsSessionRevokedUseCaseImpl) bind IsSessionRevokedUseCase::class

    // Authentication
    factoryOf(::SignInWithEmailUseCaseImpl) bind SignInWithEmailUseCase::class
    factoryOf(::SignUpWithEmailUseCaseImpl) bind SignUpWithEmailUseCase::class
    factoryOf(::SignInWithGoogleUseCaseImpl) bind SignInWithGoogleUseCase::class
    factoryOf(::SignInAsGuestUseCaseImpl) bind SignInAsGuestUseCase::class
    factoryOf(::SendPasswordResetUseCaseImpl) bind SendPasswordResetUseCase::class
    factoryOf(::SignOutUseCaseImpl) bind SignOutUseCase::class

    // Profile
    factoryOf(::WatchProfileUseCaseImpl) bind WatchProfileUseCase::class
    factoryOf(::EnsureProfileUseCaseImpl) bind EnsureProfileUseCase::class
    factoryOf(::UpdateUsernameUseCaseImpl) bind UpdateUsernameUseCase::class
    factoryOf(::UpdateAvatarUseCaseImpl) bind UpdateAvatarUseCase::class

    // Account
    factoryOf(::LinkGuestAccountUseCaseImpl) bind LinkGuestAccountUseCase::class
    factoryOf(::LinkGuestWithGoogleUseCaseImpl) bind LinkGuestWithGoogleUseCase::class
    factoryOf(::ChangeEmailUseCaseImpl) bind ChangeEmailUseCase::class
    factoryOf(::ChangePasswordUseCaseImpl) bind ChangePasswordUseCase::class
    factoryOf(::DeleteAccountUseCaseImpl) bind DeleteAccountUseCase::class
    factoryOf(::SignOutGuestUseCaseImpl) bind SignOutGuestUseCase::class

    // Games
    factoryOf(::WatchMyGamesUseCaseImpl) bind WatchMyGamesUseCase::class
    factoryOf(::WatchGameUseCaseImpl) bind WatchGameUseCase::class
    factoryOf(::CreateGameUseCaseImpl) bind CreateGameUseCase::class
    factoryOf(::JoinGameUseCaseImpl) bind JoinGameUseCase::class
    factoryOf(::LeaveGameUseCaseImpl) bind LeaveGameUseCase::class
    factoryOf(::KickPlayerUseCaseImpl) bind KickPlayerUseCase::class
    factoryOf(::CancelGameUseCaseImpl) bind CancelGameUseCase::class
    factoryOf(::StartGameUseCaseImpl) bind StartGameUseCase::class
    factoryOf(::PauseGameUseCaseImpl) bind PauseGameUseCase::class
    factoryOf(::ResumeGameUseCaseImpl) bind ResumeGameUseCase::class
    factoryOf(::AddTimeUseCaseImpl) bind AddTimeUseCase::class
    factoryOf(::EndGameUseCaseImpl) bind EndGameUseCase::class
    factoryOf(::GetEpilogueUseCaseImpl) bind GetEpilogueUseCase::class
    factoryOf(::ExpireGameUseCaseImpl) bind ExpireGameUseCase::class

    // Missions
    factoryOf(::DeleteMissionUseCaseImpl) bind DeleteMissionUseCase::class
    factoryOf(::SaveMissionUseCaseImpl) bind SaveMissionUseCase::class
    factoryOf(::ScanMissionQrCodeUseCaseImpl) bind ScanMissionQrCodeUseCase::class
    factoryOf(::SubmitAnswerUseCaseImpl) bind SubmitAnswerUseCase::class
    factoryOf(::UnlockMissionUseCaseImpl) bind UnlockMissionUseCase::class
    factoryOf(::ValidateMissionUseCaseImpl) bind ValidateMissionUseCase::class
    factoryOf(::WatchMissionsUseCaseImpl) bind WatchMissionsUseCase::class
    factoryOf(::WatchJournalUseCaseImpl) bind WatchJournalUseCase::class
    factoryOf(::AddScenarioHintUseCaseImpl) bind AddScenarioHintUseCase::class
    factoryOf(::SaveScenarioHintSettingsUseCaseImpl) bind SaveScenarioHintSettingsUseCase::class
    factoryOf(::DeleteScenarioHintUseCaseImpl) bind DeleteScenarioHintUseCase::class
    factoryOf(::WatchPreparedHintsUseCaseImpl) bind WatchPreparedHintsUseCase::class
    factoryOf(::SendPreparedHintUseCaseImpl) bind SendPreparedHintUseCase::class
    factoryOf(::SendDueHintsUseCaseImpl) bind SendDueHintsUseCase::class
    factoryOf(::CancelHintTriggerUseCaseImpl) bind CancelHintTriggerUseCase::class
    factoryOf(::WatchScenariosUseCaseImpl) bind WatchScenariosUseCase::class
    factoryOf(::WatchScenarioUseCaseImpl) bind WatchScenarioUseCase::class
    factoryOf(::SaveScenarioUseCaseImpl) bind SaveScenarioUseCase::class
    factoryOf(::DeleteScenarioUseCaseImpl) bind DeleteScenarioUseCase::class
    factoryOf(::ExportScenarioUseCaseImpl) bind ExportScenarioUseCase::class
    factoryOf(::ImportScenarioUseCaseImpl) bind ImportScenarioUseCase::class
    factoryOf(::SaveScenarioMissionUseCaseImpl) bind SaveScenarioMissionUseCase::class
    factoryOf(::DeleteScenarioMissionUseCaseImpl) bind DeleteScenarioMissionUseCase::class
    factoryOf(::WatchHintsUseCaseImpl) bind WatchHintsUseCase::class
    factoryOf(::SendHintUseCaseImpl) bind SendHintUseCase::class
    factoryOf(::DeleteHintUseCaseImpl) bind DeleteHintUseCase::class
    factoryOf(::SendImageHintUseCaseImpl) bind SendImageHintUseCase::class
    factoryOf(::LoadHintImageUseCaseImpl) bind LoadHintImageUseCase::class

    // Chat
    factoryOf(::WatchMessagesUseCaseImpl) bind WatchMessagesUseCase::class
    factoryOf(::SendMessageUseCaseImpl) bind SendMessageUseCase::class
    factoryOf(::CountMessagesUseCaseImpl) bind CountMessagesUseCase::class

    // Clock
    factoryOf(::EstimateServerClockOffsetUseCaseImpl) bind EstimateServerClockOffsetUseCase::class

    // Premium
    factoryOf(::GetPremiumOffersUseCaseImpl) bind GetPremiumOffersUseCase::class
    factoryOf(::BuyPremiumUseCaseImpl) bind BuyPremiumUseCase::class
    factoryOf(::RestorePurchasesUseCaseImpl) bind RestorePurchasesUseCase::class
    factoryOf(::RefreshPremiumUseCaseImpl) bind RefreshPremiumUseCase::class
    factoryOf(::WatchPremiumUseCaseImpl) bind WatchPremiumUseCase::class
}

/** The Koin property a debug host sets to "true" to use the Firebase emulators. */
const val FIREBASE_EMULATOR_PROPERTY = DATA_FIREBASE_EMULATOR_PROPERTY

/** The Koin property a host sets to the public key of RevenueCat for its store, to sell the premium. */
const val PURCHASES_KEY_PROPERTY = DATA_PURCHASES_KEY_PROPERTY
