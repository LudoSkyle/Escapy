package fr.skyle.escapy.platform.archive

import androidx.compose.runtime.Composable

/** Picks the zip archive of a scenario among the files of the device. */
interface ArchivePicker {
    fun pick()
}

/**
 * Debug tool, never in a release build: the path of a file the picker gives at once instead of opening
 * the files, for an import to be tested where the files are out of reach (the iOS simulator). Set by
 * the host of a debug build (see docs/KMP/03_CODE_PLATEFORME.md); null otherwise.
 */
object SimulatedArchive {
    var path: String? = null
}

/** The largest file the picker reads: past it, no archive of a scenario fits. */
const val ARCHIVE_MAX_BYTES = 64 * 1024 * 1024

/**
 * The file picker of the platform, for zip archives. The file comes back read whole; one that cannot
 * be read, or is too large, is a failure. Cancelling is no failure.
 */
@Composable
expect fun rememberArchivePicker(
    onPicked: (bytes: ByteArray) -> Unit,
    onFailed: () -> Unit,
): ArchivePicker
