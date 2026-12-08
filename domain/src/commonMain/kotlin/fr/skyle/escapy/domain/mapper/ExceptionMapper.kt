package fr.skyle.escapy.domain.mapper

import fr.skyle.escapy.data.exception.AuthFailure
import fr.skyle.escapy.data.exception.AuthFailureException
import fr.skyle.escapy.data.exception.FirebaseUnavailableException
import fr.skyle.escapy.data.exception.FunctionFailureException
import fr.skyle.escapy.data.exception.NetworkUnavailableException as DataNetworkUnavailableException
import fr.skyle.escapy.data.exception.PurchaseFailure
import fr.skyle.escapy.data.exception.PurchaseFailureException
import fr.skyle.escapy.data.exception.StorageFailureException
import fr.skyle.escapy.domain.exception.AccountExistsWithPasswordException
import fr.skyle.escapy.domain.exception.AccountUnavailableException
import fr.skyle.escapy.domain.exception.AlreadyMasteringException
import fr.skyle.escapy.domain.exception.AlreadyPlayingException
import fr.skyle.escapy.domain.exception.AlreadyPurchasedException
import fr.skyle.escapy.domain.exception.EmailAlreadyInUseException
import fr.skyle.escapy.domain.exception.ExcludedFromGameException
import fr.skyle.escapy.domain.exception.GameFinishedException
import fr.skyle.escapy.domain.exception.GameFullException
import fr.skyle.escapy.domain.exception.GameNotFoundException
import fr.skyle.escapy.domain.exception.GameNotJoinableException
import fr.skyle.escapy.domain.exception.GameNotStartedException
import fr.skyle.escapy.domain.exception.GamePausedException
import fr.skyle.escapy.domain.exception.GoogleAccountAlreadyInUseException
import fr.skyle.escapy.domain.exception.HintImageFailedException
import fr.skyle.escapy.domain.exception.HintLimitReachedException
import fr.skyle.escapy.domain.exception.HintNotFoundException
import fr.skyle.escapy.domain.exception.InvalidAddedTimeException
import fr.skyle.escapy.domain.exception.InvalidCredentialsException
import fr.skyle.escapy.domain.exception.InvalidEmailException
import fr.skyle.escapy.domain.exception.InvalidGameTitleException
import fr.skyle.escapy.domain.exception.InvalidHintException
import fr.skyle.escapy.domain.exception.InvalidJoinCodeException
import fr.skyle.escapy.domain.exception.InvalidMissionException
import fr.skyle.escapy.domain.exception.InvalidScenarioException
import fr.skyle.escapy.domain.exception.InvalidUsernameException
import fr.skyle.escapy.domain.exception.MissionClosedException
import fr.skyle.escapy.domain.exception.MissionNotFoundException
import fr.skyle.escapy.domain.exception.NetworkUnavailableException
import fr.skyle.escapy.domain.exception.NotGameMasterException
import fr.skyle.escapy.domain.exception.PremiumRefreshFailedException
import fr.skyle.escapy.domain.exception.PurchaseCancelledException
import fr.skyle.escapy.domain.exception.PurchaseFailedException
import fr.skyle.escapy.domain.exception.PurchasePendingException
import fr.skyle.escapy.domain.exception.PurchasesUnavailableException
import fr.skyle.escapy.domain.exception.QrCodeUnknownException
import fr.skyle.escapy.domain.exception.RecentSignInRequiredException
import fr.skyle.escapy.domain.exception.ScenarioNotFoundException
import fr.skyle.escapy.domain.exception.TooManyAnswersException
import fr.skyle.escapy.domain.exception.TooManyAttemptsException
import fr.skyle.escapy.domain.exception.TooManyGamesException
import fr.skyle.escapy.domain.exception.TooManyHintsException
import fr.skyle.escapy.domain.exception.TooManyMissionsException
import fr.skyle.escapy.domain.exception.TooManyScenariosException
import fr.skyle.escapy.domain.exception.WeakPasswordException
import fr.skyle.escapy.domain.exception.WrongGoogleAccountException
import fr.skyle.escapy.domain.validation.PasswordRule
import kotlinx.coroutines.CancellationException

/** The exception of the domain for an exception of data; any other is left as is. */
internal fun Throwable.toDomainException(): Throwable =
    when (this) {
        is AuthFailureException -> when (failure) {
            AuthFailure.INVALID_CREDENTIALS -> InvalidCredentialsException(cause = this)
            AuthFailure.EMAIL_ALREADY_IN_USE -> EmailAlreadyInUseException(cause = this)
            AuthFailure.INVALID_EMAIL -> InvalidEmailException(cause = this)
            // Firebase checks a length only: the rule it enforces is the length of the policy
            AuthFailure.WEAK_PASSWORD -> WeakPasswordException(missingRules = setOf(PasswordRule.MIN_LENGTH), cause = this)
            AuthFailure.TOO_MANY_REQUESTS -> TooManyAttemptsException(cause = this)
            AuthFailure.RECENT_SIGN_IN_REQUIRED -> RecentSignInRequiredException(cause = this)
            AuthFailure.CREDENTIAL_ALREADY_IN_USE -> GoogleAccountAlreadyInUseException(cause = this)
            AuthFailure.ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL -> AccountExistsWithPasswordException(cause = this)
            AuthFailure.USER_MISMATCH -> WrongGoogleAccountException(cause = this)
            AuthFailure.UNKNOWN -> AccountUnavailableException(cause = this)
        }
        is DataNetworkUnavailableException -> NetworkUnavailableException(cause = this)
        is StorageFailureException -> HintImageFailedException(cause = this)
        is FirebaseUnavailableException -> AccountUnavailableException(cause = this)
        is PurchaseFailureException -> when (failure) {
            PurchaseFailure.CANCELLED -> PurchaseCancelledException(cause = this)
            PurchaseFailure.UNAVAILABLE -> PurchasesUnavailableException(cause = this)
            PurchaseFailure.PENDING -> PurchasePendingException(cause = this)
            PurchaseFailure.ALREADY_OWNED -> AlreadyPurchasedException(cause = this)
            PurchaseFailure.NETWORK -> NetworkUnavailableException(cause = this)
            PurchaseFailure.UNKNOWN -> PurchaseFailedException(cause = this)
        }
        is FunctionFailureException -> when (reason) {
            "USERNAME_INVALID" -> InvalidUsernameException(cause = this)
            "RECENT_SIGN_IN_REQUIRED" -> RecentSignInRequiredException(cause = this)
            "GAME_TITLE_INVALID" -> InvalidGameTitleException(cause = this)
            "TOO_MANY_GAMES" -> TooManyGamesException(cause = this)
            "ALREADY_PLAYING" -> AlreadyPlayingException(cause = this)
            "ALREADY_MASTERING" -> AlreadyMasteringException(cause = this)
            "JOIN_CODE_INVALID" -> InvalidJoinCodeException(cause = this)
            "TOO_MANY_ATTEMPTS" -> TooManyAttemptsException(cause = this)
            "GAME_NOT_FOUND" -> GameNotFoundException(cause = this)
            "GAME_NOT_JOINABLE" -> GameNotJoinableException(cause = this)
            "GAME_FULL" -> GameFullException(cause = this)
            "PLAYER_EXCLUDED" -> ExcludedFromGameException(cause = this)
            "NOT_GAME_MASTER" -> NotGameMasterException(cause = this)
            // Only a former member reaches a game they know the id of: they were excluded
            "NOT_GAME_MEMBER" -> ExcludedFromGameException(cause = this)
            "GAME_NOT_STARTED" -> GameNotStartedException(cause = this)
            "GAME_FINISHED" -> GameFinishedException(cause = this)
            "ADDED_TIME_INVALID" -> InvalidAddedTimeException(cause = this)
            "GAME_PAUSED" -> GamePausedException(cause = this)
            "MISSION_INVALID" -> InvalidMissionException(cause = this)
            "MISSION_NOT_FOUND" -> MissionNotFoundException(cause = this)
            "MISSION_CLOSED" -> MissionClosedException(cause = this)
            "TOO_MANY_MISSIONS" -> TooManyMissionsException(cause = this)
            "TOO_MANY_ANSWERS" -> TooManyAnswersException(cause = this)
            "QR_CODE_UNKNOWN" -> QrCodeUnknownException(cause = this)
            "HINT_INVALID" -> InvalidHintException(cause = this)
            "TOO_MANY_HINTS" -> TooManyHintsException(cause = this)
            "HINT_LIMIT_REACHED" -> HintLimitReachedException(cause = this)
            // The image did not reach Storage before the hint was sent
            "HINT_IMAGE_MISSING" -> HintImageFailedException(cause = this)
            "SCENARIO_NOT_FOUND" -> ScenarioNotFoundException(cause = this)
            "SCENARIO_INVALID" -> InvalidScenarioException(cause = this)
            "TOO_MANY_SCENARIOS" -> TooManyScenariosException(cause = this)
            "HINT_NOT_FOUND" -> HintNotFoundException(cause = this)
            "PURCHASES_UNAVAILABLE" -> PremiumRefreshFailedException(cause = this)
            else -> AccountUnavailableException(cause = this)
        }
        else -> this
    }

/** Runs a call to data, its exceptions turned into those of the domain. */
internal suspend fun <T> withDomainExceptions(block: suspend () -> T): T =
    try {
        block()
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: Exception) {
        throw exception.toDomainException()
    }
