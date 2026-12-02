package fr.skyle.escapy.data.document

import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable

/** games/{gameId}, as the Cloud Functions write it (see docs/Backend/README.md). */
@Serializable
internal data class GameDocument(
    val title: String = "",
    val durationMinutes: Int = 0,
    val maxPlayers: Int? = null,
    val status: String = "",
    val masterId: String = "",
    val master: MemberDocument = MemberDocument(),
    val playerCount: Int = 0,
    val joinCode: String = "",
    // The timer: endsAt while the game runs, remainingMs while it is paused or once it is over
    val endsAt: Timestamp? = null,
    val remainingMs: Long? = null,
    val addedMinutes: Int = 0,
    // Once the game is over
    val result: String? = null,
    // The intro of the scenario the game was made from, once the game started
    val intro: String? = null,
    val playedMs: Long? = null,
    // The hints the game may send at most, none by default, and those it sent and kept
    val hintLimit: Int? = null,
    val sentHintCount: Int = 0,
    // The sound of the intro of its scenario, which the phones of the players play: an id of the app, maybe unknown
    val introSound: String? = null,
    // The character of its scenario, who speaks in place of the game master, if any
    val character: CharacterDocument? = null,
)

/** A member of a game as the others see them: copied from their profile. */
@Serializable
internal data class MemberDocument(
    val username: String = "",
    val avatarId: Int = 1,
)
