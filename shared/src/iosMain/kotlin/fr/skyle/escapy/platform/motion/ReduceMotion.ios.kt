package fr.skyle.escapy.platform.motion

import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

internal actual fun isReduceMotionRequested(): Boolean = UIAccessibilityIsReduceMotionEnabled()
