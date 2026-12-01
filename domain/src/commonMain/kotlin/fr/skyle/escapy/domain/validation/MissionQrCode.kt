package fr.skyle.escapy.domain.validation

/**
 * What the QR code of a mission holds: a prefix, then the token the server drew for it. It names no
 * game: printed once, the codes of a scenario serve each game made from it. The server decides what
 * a token does; the app only tells a code of a mission from anything else.
 */
object MissionQrCode {

    private const val PREFIX = "ESCAPY-MISSION:"

    /** The content of the QR code of [token]. */
    fun contentOf(token: String): String = PREFIX + token

    /** Whether [content], as scanned, is a QR code of a mission, the only kind sent to the server. */
    fun isMissionQrCode(content: String): Boolean = content.trim().startsWith(PREFIX)
}
