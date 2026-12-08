package fr.skyle.escapy.domain.validation

/**
 * The link of a game, which its QR code holds and its game master shares, and how a scanned QR code
 * or a link that opened the app is read. The link opens the app where it is installed (App Links on
 * Android), and otherwise a page of the site of the project, which shows the code.
 */
object JoinCodeQr {

    /** The site of the links: the default domain of Firebase Hosting of the project. */
    const val HOST = "escapy-6bbda.web.app"

    /** The scheme of the app, which the page of a link opens on a tap where App Links do not. */
    const val SCHEME = "escapy"

    /** The link of the game of [joinCode], which its QR code holds. */
    fun contentOf(joinCode: String): String = "https://$HOST/join/$joinCode"

    /**
     * The code a scanned QR code or a link holds: a code alone, an http(s) link whose path ends with a
     * code, or a link of the scheme of the app (`escapy://join/<code>`). Null for anything else, which
     * is not the QR code of a game and is never sent to the server.
     */
    fun joinCodeOf(content: String): String? {
        val trimmed = content.trim()
        val scheme = SCHEMES.firstOrNull { scheme -> trimmed.startsWith(scheme, ignoreCase = true) }
        val candidate = if (scheme == null) {
            trimmed
        } else {
            val segments = trimmed.substring(scheme.length)
                .substringBefore('?')
                .substringBefore('#')
                .split('/')
                .filter { segment -> segment.isNotEmpty() }
            // The host, then at least one segment: the code is the last one
            if (segments.size < 2) return null
            segments.last()
        }
        return GameRules.cleanJoinCode(candidate).takeIf(GameRules::isJoinCode)
    }

    private val SCHEMES = listOf("https://", "http://", "$SCHEME://")
}
