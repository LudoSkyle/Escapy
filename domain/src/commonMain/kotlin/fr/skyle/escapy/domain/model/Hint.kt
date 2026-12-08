package fr.skyle.escapy.domain.model

/** A hint the game master sent to the players of a game: a text, or an image with a caption. */
data class Hint(
    val id: String,
    // For an image, a caption that may be empty
    val text: String,
    // Where the image is, for an image hint: read through LoadHintImageUseCase
    val imagePath: String?,
    // The time of the server
    val sentAtMs: Long?,
)

/** A hint prepared ahead: in a scenario, or in a game made from one, which its game master sends in one gesture. */
data class PreparedHint(
    val id: String,
    // For an image, a caption that may be empty
    val text: String,
    // Where the image is, for an image hint: read through LoadHintImageUseCase
    val imagePath: String?,
    // In a game: whether the game master sent it, or its trigger
    val isSent: Boolean,
    // The mission it helps with, if any: the hints of a mission are its tiers, in their order
    val missionId: String? = null,
    // What sends it on its own; null: the game master sends it by hand only
    val trigger: HintTrigger? = null,
    // In a game: whether its game master cancelled its sending on its own, for good
    val isTriggerCancelled: Boolean = false,
)

/** What sends a prepared hint on its own, in a game made from its scenario. */
sealed interface HintTrigger {
    /** A trigger of time, held back once the mission [unlessMissionId] is solved, if any. */
    sealed interface Timed : HintTrigger {
        val minutes: Int
        val unlessMissionId: String?
    }

    /** After [minutes] of play, pauses and added time apart. */
    data class AfterPlay(override val minutes: Int, override val unlessMissionId: String? = null) : Timed

    /** When [minutes] are left before the end. */
    data class BeforeEnd(override val minutes: Int, override val unlessMissionId: String? = null) : Timed

    /** Once the mission [missionId] is solved. */
    data class AfterMission(val missionId: String) : HintTrigger

    /** A trigger of a newer version of the app: shown as unknown, never saved. */
    data object Unknown : HintTrigger
}
