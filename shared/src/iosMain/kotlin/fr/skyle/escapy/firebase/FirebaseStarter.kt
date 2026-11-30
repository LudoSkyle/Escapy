package fr.skyle.escapy.firebase

import co.touchlab.crashkios.crashlytics.enableCrashlytics
import co.touchlab.crashkios.crashlytics.setCrashlyticsUnhandledExceptionHook
import co.touchlab.kermit.ExperimentalKermitApi
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.crashlytics.CrashlyticsLogWriter
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.initialize
import kotlin.experimental.ExperimentalNativeApi
import platform.Foundation.NSBundle

/**
 * Starts Firebase, before Koin, when the Firebase file of the private submodule was copied into
 * the app. Without it (a fork, the CI), the app launches signed out and never calls Firebase:
 * configuring Firebase without its file would stop the app. A release build then sends its crash
 * reports to Crashlytics.
 */
@OptIn(ExperimentalNativeApi::class)
fun startFirebase() {
    if (NSBundle.mainBundle.pathForResource(name = "GoogleService-Info", ofType = "plist") != null) {
        Firebase.initialize()
        if (!Platform.isDebugBinary) {
            startCrashReporting()
        }
    }
}

/**
 * The warnings and the errors of Kotlin to Crashlytics, as on Android: the warnings go with the next
 * report, as its last steps, an error is reported on its own. A debug build keeps the logs of the
 * console, and Crashlytics collects nothing (FirebaseCrashlyticsCollectionEnabled of the Info.plist).
 */
@OptIn(ExperimentalKermitApi::class)
private fun startCrashReporting() {
    enableCrashlytics()
    Logger.setLogWriters(
        CrashlyticsLogWriter(
            minSeverity = Severity.Warn,
            minCrashSeverity = Severity.Error,
        ),
    )
    // An uncaught Kotlin exception reaches Crashlytics with its Kotlin stack, before the app stops
    setCrashlyticsUnhandledExceptionHook()
}
