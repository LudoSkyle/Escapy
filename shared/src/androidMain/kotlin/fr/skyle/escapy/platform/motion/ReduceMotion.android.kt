package fr.skyle.escapy.platform.motion

// Compose already follows the animator duration scale of Android: animations off, they end at once
internal actual fun isReduceMotionRequested(): Boolean = false
