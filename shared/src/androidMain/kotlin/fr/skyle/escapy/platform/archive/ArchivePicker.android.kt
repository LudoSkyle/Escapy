package fr.skyle.escapy.platform.archive

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import co.touchlab.kermit.Logger
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
actual fun rememberArchivePicker(
    onPicked: (bytes: ByteArray) -> Unit,
    onFailed: () -> Unit,
): ArchivePicker {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnPicked by rememberUpdatedState(onPicked)
    val currentOnFailed by rememberUpdatedState(onFailed)
    fun deliver(read: suspend () -> ByteArray?) {
        scope.launch {
            val bytes = withContext(Dispatchers.IO) { read() }
            if (bytes != null) currentOnPicked(bytes) else currentOnFailed()
        }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) deliver { context.readArchive(uri) }
    }
    return remember(launcher) {
        object : ArchivePicker {
            override fun pick() {
                val simulated = SimulatedArchive.path
                if (simulated != null) {
                    deliver { readFile(simulated) }
                } else {
                    // Some file apps tell a zip archive as bytes of no known kind
                    launcher.launch(ARCHIVE_TYPES)
                }
            }
        }
    }
}

private fun Context.readArchive(uri: Uri): ByteArray? =
    try {
        contentResolver.openInputStream(uri)?.use { stream -> stream.readUpTo(ARCHIVE_MAX_BYTES) }
    } catch (exception: Exception) {
        Logger.w(throwable = exception) { "Failed to read an archive" }
        null
    }

private fun readFile(path: String): ByteArray? =
    try {
        File(path).inputStream().use { stream -> stream.readUpTo(ARCHIVE_MAX_BYTES) }
    } catch (exception: Exception) {
        Logger.w(throwable = exception) { "Failed to read the simulated archive" }
        null
    }

// Null past [max] bytes: the file is no archive of a scenario
private fun InputStream.readUpTo(max: Int): ByteArray? {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(BUFFER_SIZE)
    while (true) {
        val count = read(buffer)
        if (count < 0) return output.toByteArray()
        output.write(buffer, 0, count)
        if (output.size() > max) return null
    }
}

private const val BUFFER_SIZE = 64 * 1024

private val ARCHIVE_TYPES = arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
