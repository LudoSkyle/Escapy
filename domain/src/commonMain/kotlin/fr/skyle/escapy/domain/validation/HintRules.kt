package fr.skyle.escapy.domain.validation

/**
 * The rules of a hint, the same the server checks (functions/src/game/hint.ts): the app checks them
 * to help the game master, the server decides.
 */
object HintRules {

    const val TEXT_MAX_LENGTH = 1000

    /** The largest image the Storage rules take; the app sends it compressed, far smaller. */
    const val IMAGE_MAX_BYTES = 3 * 1024 * 1024

    /** 1 to 1000 characters once trimmed, counted as the server counts them: by code point. */
    fun isValidText(text: String): Boolean {
        val trimmed = text.trim()
        return trimmed.isNotEmpty() && trimmed.codePointCount() <= TEXT_MAX_LENGTH
    }

    /** The caption of an image: 1000 characters at most, and may be empty. */
    fun isValidCaption(text: String): Boolean = text.trim().codePointCount() <= TEXT_MAX_LENGTH

    // An emoji outside the basic plane is two Chars and one code point
    private fun String.codePointCount(): Int =
        length - indices.count { index -> this[index].isLowSurrogate() && index > 0 && this[index - 1].isHighSurrogate() }
}
