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
    // What sends it on its own; null: the game master sends it by hand only
    val trigger: HintTrigger? = null,
)

/** What sends a prepared hint on its own, in a game made from its scenario. */
sealed interface HintTrigger {
    /** After [minutes] of play, pauses and added time apart. */
    data class AfterPlay(val minutes: Int) : HintTrigger

    /** When [minutes] are left before the end. */
    data class BeforeEnd(val minutes: Int) : HintTrigger

    /** Once the mission [missionId] is solved. */
    data class AfterMission(val missionId: String) : HintTrigger

    /** A trigger of a newer version of the app: shown as unknown, never saved. */
    data object Unknown : HintTrigger
}
