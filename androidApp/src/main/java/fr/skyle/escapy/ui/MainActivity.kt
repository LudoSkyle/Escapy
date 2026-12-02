package fr.skyle.escapy.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import fr.skyle.escapy.BuildConfig
import fr.skyle.escapy.EscapyApp
import fr.skyle.escapy.EscapyDesignSystemCatalog
import fr.skyle.escapy.platform.archive.SimulatedArchive
import fr.skyle.escapy.platform.camera.SimulatedQrCode
import fr.skyle.escapy.ui.main.link.openGameLink

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // The icon of the app while it starts, on every version of Android
        installSplashScreen()
        // Light icons on the system bars: the app is dark only
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        // A debug build started with --ez catalog true shows the design system instead of the app
        val showsCatalog = BuildConfig.DEBUG && intent.getBooleanExtra(EXTRA_CATALOG, false)
        // A debug build started with --es simulatedQr <content> reads it as if the camera saw it
        // and with --es simulatedArchive <path>, picking an archive reads that file
        if (BuildConfig.DEBUG) {
            SimulatedQrCode.content = intent.getStringExtra(EXTRA_SIMULATED_QR)
            SimulatedArchive.path = intent.getStringExtra(EXTRA_SIMULATED_ARCHIVE)
        }

        // A link of a game that opened the app; not again when the activity is recreated
        if (savedInstanceState == null) {
            intent.data?.let { link -> openGameLink(url = link.toString()) }
        }

        setContent {
            if (showsCatalog) {
                EscapyDesignSystemCatalog()
            } else {
                EscapyApp()
            }
        }
    }

    // The app already open: singleTask brings it back with the link
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.let { link -> openGameLink(url = link.toString()) }
    }

    private companion object {
        const val EXTRA_CATALOG = "catalog"
        const val EXTRA_SIMULATED_QR = "simulatedQr"
        const val EXTRA_SIMULATED_ARCHIVE = "simulatedArchive"
    }
}
