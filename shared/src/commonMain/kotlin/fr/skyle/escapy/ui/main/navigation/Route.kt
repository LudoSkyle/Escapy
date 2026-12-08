package fr.skyle.escapy.ui.main.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface Route : NavKey {

    /** The first screen without a session: sign in, sign up or play as a guest. */
    @Serializable
    data object Welcome : Route

    @Serializable
    data object SignIn : Route

    @Serializable
    data object SignUp : Route

    /** Opened from the sign-in screen, with the email already written there. */
    @Serializable
    data class ForgotPassword(val email: String) : Route

    /** The first screen with a session: join or create a game. */
    @Serializable
    data object Home : Route

    /** A new game, from scratch or from a scenario of the user. */
    @Serializable
    data class CreateGame(val scenarioId: String? = null) : Route

    /** The scenarios of the user, opened from home. */
    @Serializable
    data object Scenarios : Route

    /** A scenario of the user to write: [scenarioId] is null for a new one. */
    @Serializable
    data class Scenario(val scenarioId: String?) : Route

    /** The camera, to join a game by its QR code. */
    @Serializable
    data object ScanCode : Route

    /** A game before it starts, opened by its id: the screen reads the game from Firestore. */
    @Serializable
    data class WaitingRoom(val gameId: String) : Route

    /**
     * A started game, then its end: the timer, and the recap once it is over. [isLaunch] when opened
     * as the game starts, from the waiting room: its intro shows full screen then, not when reopened.
     */
    @Serializable
    data class Play(val gameId: String, val isLaunch: Boolean = false) : Route

    /** A mission of a game or of a scenario to write: [missionId] is null for a new one. */
    @Serializable
    data class EditMission(val target: MissionTarget, val missionId: String?) : Route

    /** The chat of a game, opened from the game screen. */
    @Serializable
    data class Chat(val gameId: String) : Route

    /** The scan of the QR codes of missions, in a game, opened from the game screen. */
    @Serializable
    data class ScanMission(val gameId: String) : Route

    /** The journal of a game, for its game master, opened from the game screen. */
    @Serializable
    data class Journal(val gameId: String) : Route

    @Serializable
    data object Profile : Route

    /** Opened from the profile, with the username shown there. */
    @Serializable
    data class EditUsername(val currentUsername: String) : Route

    @Serializable
    data object EditAvatar : Route

    @Serializable
    data object LinkAccount : Route

    @Serializable
    data object ChangeEmail : Route

    @Serializable
    data object ChangePassword : Route

    @Serializable
    data object DeleteAccount : Route

    @Serializable
    data object About : Route

    /** The premium: what it gives, its offers, and until when the user has it. */
    @Serializable
    data object Premium : Route

    /** The finished games of the user, kept a year (ADR-0008). */
    @Serializable
    data object History : Route
}
