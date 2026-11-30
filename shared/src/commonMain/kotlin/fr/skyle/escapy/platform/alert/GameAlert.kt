package fr.skyle.escapy.platform.alert

/**
 * Tells a member that something arrived in their game, while the game screen's ViewModel listens,
 * the chat open over it or the app in the background included. A silenced phone keeps quiet.
 */
interface GameAlert {

    /** A hint, for a player: the notification sound of the device and a vibration. */
    fun hintReceived()

    /** A message of the chat, from another member: the sound alone, lighter than a hint. */
    fun messageReceived()
}
