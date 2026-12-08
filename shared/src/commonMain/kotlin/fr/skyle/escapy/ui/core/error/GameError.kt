package fr.skyle.escapy.ui.core.error

import androidx.compose.runtime.Composable
import fr.skyle.escapy.domain.exception.AlreadyMasteringException
import fr.skyle.escapy.domain.exception.AlreadyPlayingException
import fr.skyle.escapy.domain.exception.ExcludedFromGameException
import fr.skyle.escapy.domain.exception.GameFinishedException
import fr.skyle.escapy.domain.exception.GameFullException
import fr.skyle.escapy.domain.exception.GameNotFoundException
import fr.skyle.escapy.domain.exception.GameNotJoinableException
import fr.skyle.escapy.domain.exception.GameNotStartedException
import fr.skyle.escapy.domain.exception.GamePausedException
import fr.skyle.escapy.domain.exception.HintImageFailedException
import fr.skyle.escapy.domain.exception.HintLimitReachedException
import fr.skyle.escapy.domain.exception.HintNotFoundException
import fr.skyle.escapy.domain.exception.InvalidAddedTimeException
import fr.skyle.escapy.domain.exception.InvalidGameTitleException
import fr.skyle.escapy.domain.exception.InvalidHintException
import fr.skyle.escapy.domain.exception.InvalidJoinCodeException
import fr.skyle.escapy.domain.exception.InvalidMessageException
import fr.skyle.escapy.domain.exception.InvalidMissionException
import fr.skyle.escapy.domain.exception.InvalidScenarioArchiveException
import fr.skyle.escapy.domain.exception.InvalidScenarioException
import fr.skyle.escapy.domain.exception.MessageRefusedException
import fr.skyle.escapy.domain.exception.MissionClosedException
import fr.skyle.escapy.domain.exception.MissionNotFoundException
import fr.skyle.escapy.domain.exception.NetworkUnavailableException
import fr.skyle.escapy.domain.exception.QrCodeUnknownException
import fr.skyle.escapy.domain.exception.ScenarioArchiveTooNewException
import fr.skyle.escapy.domain.exception.ScenarioNotFoundException
import fr.skyle.escapy.domain.exception.TooManyAnswersException
import fr.skyle.escapy.domain.exception.TooManyAttemptsException
import fr.skyle.escapy.domain.exception.TooManyGamesException
import fr.skyle.escapy.domain.exception.TooManyHintsException
import fr.skyle.escapy.domain.exception.TooManyMissionsException
import fr.skyle.escapy.domain.exception.TooManyScenariosException
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.edit_mission_unknown
import fr.skyle.escapy.resources.error_added_time_invalid
import fr.skyle.escapy.resources.error_already_mastering
import fr.skyle.escapy.resources.error_already_playing
import fr.skyle.escapy.resources.error_archive_unreadable
import fr.skyle.escapy.resources.error_excluded_from_game
import fr.skyle.escapy.resources.error_game_finished
import fr.skyle.escapy.resources.error_game_full
import fr.skyle.escapy.resources.error_game_not_found
import fr.skyle.escapy.resources.error_game_not_joinable
import fr.skyle.escapy.resources.error_game_not_started
import fr.skyle.escapy.resources.error_game_paused
import fr.skyle.escapy.resources.error_game_qr_code_in_game
import fr.skyle.escapy.resources.error_game_title_invalid
import fr.skyle.escapy.resources.error_hint_image
import fr.skyle.escapy.resources.error_hint_invalid
import fr.skyle.escapy.resources.error_hint_limit_reached
import fr.skyle.escapy.resources.error_hint_settings_invalid
import fr.skyle.escapy.resources.error_hint_not_found
import fr.skyle.escapy.resources.error_join_code_invalid
import fr.skyle.escapy.resources.error_message_invalid
import fr.skyle.escapy.resources.error_message_refused
import fr.skyle.escapy.resources.error_mission_answer_missing
import fr.skyle.escapy.resources.error_mission_closed
import fr.skyle.escapy.resources.error_mission_invalid
import fr.skyle.escapy.resources.error_mission_not_found
import fr.skyle.escapy.resources.error_mission_qr_code_at_home
import fr.skyle.escapy.resources.error_mission_title_invalid
import fr.skyle.escapy.resources.error_network
import fr.skyle.escapy.resources.error_not_a_game_qr_code
import fr.skyle.escapy.resources.error_not_a_mission_qr_code
import fr.skyle.escapy.resources.error_qr_code_unknown
import fr.skyle.escapy.resources.error_scenario_archive_invalid
import fr.skyle.escapy.resources.error_scenario_archive_too_new
import fr.skyle.escapy.resources.error_scenario_invalid
import fr.skyle.escapy.resources.error_scenario_not_found
import fr.skyle.escapy.resources.error_too_many_answers
import fr.skyle.escapy.resources.error_too_many_attempts
import fr.skyle.escapy.resources.error_too_many_games
import fr.skyle.escapy.resources.error_too_many_hints
import fr.skyle.escapy.resources.error_too_many_missions
import fr.skyle.escapy.resources.error_too_many_scenarios
import fr.skyle.escapy.resources.error_unknown
import org.jetbrains.compose.resources.stringResource

/** What went wrong with a game, as a screen tells it. */
enum class GameError {
    INVALID_GAME_TITLE,
    TOO_MANY_GAMES,
    ALREADY_PLAYING,
    ALREADY_MASTERING,
    INVALID_JOIN_CODE,
    GAME_NOT_FOUND,
    GAME_FULL,
    GAME_NOT_JOINABLE,
    EXCLUDED_FROM_GAME,
    TOO_MANY_ATTEMPTS,
    GAME_NOT_STARTED,
    GAME_FINISHED,
    INVALID_ADDED_TIME,
    INVALID_MESSAGE,
    GAME_PAUSED,
    INVALID_MISSION,
    MISSION_NOT_FOUND,
    MISSION_CLOSED,
    TOO_MANY_MISSIONS,
    TOO_MANY_ANSWERS,
    INVALID_HINT,
    TOO_MANY_HINTS,
    HINT_LIMIT_REACHED,
    HINT_IMAGE_FAILED,
    SCENARIO_NOT_FOUND,
    INVALID_SCENARIO,
    TOO_MANY_SCENARIOS,
    // A file that is no archive of a scenario, or whose content the server refuses
    INVALID_SCENARIO_ARCHIVE,
    // An archive made by a newer version of the app
    SCENARIO_ARCHIVE_TOO_NEW,
    // The file picked could not be read, or is too large
    ARCHIVE_UNREADABLE,
    HINT_NOT_FOUND,
    MESSAGE_REFUSED,
    // A QR code read by the camera that holds no code of a game: never sent to the server
    NOT_A_GAME_QR_CODE,
    // The QR code of a mission, read from the home screen: never sent to join a game
    MISSION_QR_CODE_AT_HOME,
    // No mission the players of the game see has this QR code, for now
    QR_CODE_UNKNOWN,
    // A QR code read in a game that is no code of Escapy: never sent to the server
    NOT_A_MISSION_QR_CODE,
    // The QR code of a game, read in a game: it joins one from the home screen
    GAME_QR_CODE_IN_GAME,
    // What a form lacks, told when it is sent rather than by a disabled button: never sent to the server
    MISSING_ANSWER,
    INVALID_MISSION_TITLE,
    // A mission written with a newer version, which this one does not save
    MISSION_TOO_NEW,
    // What sends a prepared hint names a mission gone, or comes from a newer version
    INVALID_HINT_SETTINGS,
    NETWORK,
    UNKNOWN;

    /** Whether the error is about the code typed, and shown under its field rather than in a message. */
    val isAboutJoinCode: Boolean
        get() = this in setOf(INVALID_JOIN_CODE, GAME_NOT_FOUND, GAME_FULL, GAME_NOT_JOINABLE, EXCLUDED_FROM_GAME, TOO_MANY_ATTEMPTS)
}

internal fun Throwable.toGameError(): GameError =
    when (this) {
        is InvalidGameTitleException -> GameError.INVALID_GAME_TITLE
        is TooManyGamesException -> GameError.TOO_MANY_GAMES
        is AlreadyPlayingException -> GameError.ALREADY_PLAYING
        is AlreadyMasteringException -> GameError.ALREADY_MASTERING
        is InvalidJoinCodeException -> GameError.INVALID_JOIN_CODE
        is GameNotFoundException -> GameError.GAME_NOT_FOUND
        is GameFullException -> GameError.GAME_FULL
        is GameNotJoinableException -> GameError.GAME_NOT_JOINABLE
        is ExcludedFromGameException -> GameError.EXCLUDED_FROM_GAME
        is TooManyAttemptsException -> GameError.TOO_MANY_ATTEMPTS
        is GameNotStartedException -> GameError.GAME_NOT_STARTED
        is GameFinishedException -> GameError.GAME_FINISHED
        is InvalidAddedTimeException -> GameError.INVALID_ADDED_TIME
        is InvalidMessageException -> GameError.INVALID_MESSAGE
        is GamePausedException -> GameError.GAME_PAUSED
        is InvalidMissionException -> GameError.INVALID_MISSION
        is MissionNotFoundException -> GameError.MISSION_NOT_FOUND
        is MissionClosedException -> GameError.MISSION_CLOSED
        is TooManyMissionsException -> GameError.TOO_MANY_MISSIONS
        is TooManyAnswersException -> GameError.TOO_MANY_ANSWERS
        is InvalidHintException -> GameError.INVALID_HINT
        is TooManyHintsException -> GameError.TOO_MANY_HINTS
        is HintLimitReachedException -> GameError.HINT_LIMIT_REACHED
        is HintImageFailedException -> GameError.HINT_IMAGE_FAILED
        is ScenarioNotFoundException -> GameError.SCENARIO_NOT_FOUND
        is InvalidScenarioException -> GameError.INVALID_SCENARIO
        is TooManyScenariosException -> GameError.TOO_MANY_SCENARIOS
        is InvalidScenarioArchiveException -> GameError.INVALID_SCENARIO_ARCHIVE
        is ScenarioArchiveTooNewException -> GameError.SCENARIO_ARCHIVE_TOO_NEW
        is HintNotFoundException -> GameError.HINT_NOT_FOUND
        is MessageRefusedException -> GameError.MESSAGE_REFUSED
        is QrCodeUnknownException -> GameError.QR_CODE_UNKNOWN
        is NetworkUnavailableException -> GameError.NETWORK
        else -> GameError.UNKNOWN
    }

@Composable
internal fun GameError.message(): String =
    stringResource(
        when (this) {
            GameError.INVALID_GAME_TITLE -> Res.string.error_game_title_invalid
            GameError.TOO_MANY_GAMES -> Res.string.error_too_many_games
            GameError.ALREADY_PLAYING -> Res.string.error_already_playing
            GameError.ALREADY_MASTERING -> Res.string.error_already_mastering
            GameError.INVALID_JOIN_CODE -> Res.string.error_join_code_invalid
            GameError.GAME_NOT_FOUND -> Res.string.error_game_not_found
            GameError.GAME_FULL -> Res.string.error_game_full
            GameError.GAME_NOT_JOINABLE -> Res.string.error_game_not_joinable
            GameError.EXCLUDED_FROM_GAME -> Res.string.error_excluded_from_game
            GameError.TOO_MANY_ATTEMPTS -> Res.string.error_too_many_attempts
            GameError.GAME_NOT_STARTED -> Res.string.error_game_not_started
            GameError.GAME_FINISHED -> Res.string.error_game_finished
            GameError.INVALID_ADDED_TIME -> Res.string.error_added_time_invalid
            GameError.INVALID_MESSAGE -> Res.string.error_message_invalid
            GameError.GAME_PAUSED -> Res.string.error_game_paused
            GameError.INVALID_MISSION -> Res.string.error_mission_invalid
            GameError.MISSION_NOT_FOUND -> Res.string.error_mission_not_found
            GameError.MISSION_CLOSED -> Res.string.error_mission_closed
            GameError.TOO_MANY_MISSIONS -> Res.string.error_too_many_missions
            GameError.TOO_MANY_ANSWERS -> Res.string.error_too_many_answers
            GameError.INVALID_HINT -> Res.string.error_hint_invalid
            GameError.TOO_MANY_HINTS -> Res.string.error_too_many_hints
            GameError.HINT_LIMIT_REACHED -> Res.string.error_hint_limit_reached
            GameError.HINT_IMAGE_FAILED -> Res.string.error_hint_image
            GameError.SCENARIO_NOT_FOUND -> Res.string.error_scenario_not_found
            GameError.INVALID_SCENARIO -> Res.string.error_scenario_invalid
            GameError.TOO_MANY_SCENARIOS -> Res.string.error_too_many_scenarios
            GameError.INVALID_SCENARIO_ARCHIVE -> Res.string.error_scenario_archive_invalid
            GameError.SCENARIO_ARCHIVE_TOO_NEW -> Res.string.error_scenario_archive_too_new
            GameError.ARCHIVE_UNREADABLE -> Res.string.error_archive_unreadable
            GameError.HINT_NOT_FOUND -> Res.string.error_hint_not_found
            GameError.MESSAGE_REFUSED -> Res.string.error_message_refused
            GameError.NOT_A_GAME_QR_CODE -> Res.string.error_not_a_game_qr_code
            GameError.MISSION_QR_CODE_AT_HOME -> Res.string.error_mission_qr_code_at_home
            GameError.QR_CODE_UNKNOWN -> Res.string.error_qr_code_unknown
            GameError.NOT_A_MISSION_QR_CODE -> Res.string.error_not_a_mission_qr_code
            GameError.GAME_QR_CODE_IN_GAME -> Res.string.error_game_qr_code_in_game
            GameError.MISSING_ANSWER -> Res.string.error_mission_answer_missing
            GameError.INVALID_MISSION_TITLE -> Res.string.error_mission_title_invalid
            GameError.MISSION_TOO_NEW -> Res.string.edit_mission_unknown
            GameError.INVALID_HINT_SETTINGS -> Res.string.error_hint_settings_invalid
            GameError.NETWORK -> Res.string.error_network
            GameError.UNKNOWN -> Res.string.error_unknown
        },
    )

/** The message of each error, read in the composition, for a snackbar shown from a coroutine. */
@Composable
internal fun gameErrorMessages(): Map<GameError, String> =
    GameError.entries.associateWith { error -> error.message() }
