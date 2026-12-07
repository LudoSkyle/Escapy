package fr.skyle.escapy

import android.app.Application
import co.touchlab.crashkios.crashlytics.enableCrashlytics
import co.touchlab.kermit.ExperimentalKermitApi
import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.crashlytics.CrashlyticsLogWriter
import co.touchlab.kermit.platformLogWriter
import com.google.firebase.FirebaseApp
import fr.skyle.escapy.di.startEscapyKoin
import org.koin.android.ext.koin.androidContext

class EscapyApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        Logger.setLogWriters(logWriters())

        startEscapyKoin(
            useFirebaseEmulator = BuildConfig.USE_FIREBASE_EMULATOR,
            appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            purchasesKey = BuildConfig.REVENUECAT_KEY,
        ) {
            androidContext(this@EscapyApplication)
        }
    }

    // Logcat in debug; Crashlytics in release, when Firebase starts: a build without the Firebase
    // file of the private submodule has none
    @OptIn(ExperimentalKermitApi::class)
    private fun logWriters(): List<LogWriter> =
        when {
            BuildConfig.DEBUG -> listOf(platformLogWriter())
            FirebaseApp.getApps(this).isNotEmpty() -> {
                // Without it, the writer below sends nothing: CrashKiOS starts with empty calls
                enableCrashlytics()
                listOf(
                    CrashlyticsLogWriter(
                        // The warnings go with the next report, as its last steps; an error is
                        // reported on its own. The expected failures (offline, a wrong password)
                        // are warnings
                        minSeverity = Severity.Warn,
                        minCrashSeverity = Severity.Error,
                    ),
                )
            }
            else -> emptyList()
        }
}
