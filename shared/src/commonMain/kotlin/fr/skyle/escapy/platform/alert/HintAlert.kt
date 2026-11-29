package fr.skyle.escapy.platform.alert

/**
 * Tells a player that a hint arrived: the notification sound of the device and a vibration. A
 * silenced phone only vibrates. Called by the game screen's ViewModel, which keeps listening while
 * the player reads the chat.
 */
fun interface HintAlert {
    fun alert()
}
