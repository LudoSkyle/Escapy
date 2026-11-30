package fr.skyle.escapy.platform.motion

/**
 * Whether the user asked the system for less motion, for an animation Compose does not reduce on its
 * own: Android scales or removes the animations of Compose with its animator setting, iOS does not
 * follow "Reduce Motion".
 */
internal expect fun isReduceMotionRequested(): Boolean
