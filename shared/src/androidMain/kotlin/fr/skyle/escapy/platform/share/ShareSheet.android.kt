package fr.skyle.escapy.platform.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The chooser of Android. An image is written as a PNG in the cache (shared_images/), given by the
 * FileProvider of the app, which the receiving app reads once; each share writes over the one before.
 * A file goes the same way (shared_files/). A text goes as plain text.
 */
internal class AndroidShareSheet(
    private val context: Context,
) : ShareSheet {

    override suspend fun sharePng(image: ImageBitmap, fileName: String) {
        val file = withContext(Dispatchers.IO) {
            val directory = File(context.cacheDir, DIRECTORY).apply {
                deleteRecursively()
                mkdirs()
            }
            File(directory, fileName).apply {
                outputStream().use { stream -> image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, stream) }
            }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = PNG_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            // Also as the clip: the share sheet reads it too, for its preview
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(send, null).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
        )
    }

    override suspend fun shareFile(bytes: ByteArray, fileName: String, mimeType: String) {
        val file = withContext(Dispatchers.IO) {
            val directory = File(context.cacheDir, FILES_DIRECTORY).apply {
                deleteRecursively()
                mkdirs()
            }
            File(directory, fileName).apply { writeBytes(bytes) }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(send, null).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
        )
    }

    override suspend fun shareText(text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = TEXT_TYPE
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(send, null).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }

    private companion object {
        const val TEXT_TYPE = "text/plain"
        const val DIRECTORY = "shared_images"
        const val FILES_DIRECTORY = "shared_files"
        const val PNG_TYPE = "image/png"
        // The authority of the FileProvider of the app, declared in its manifest
        const val AUTHORITY_SUFFIX = ".hintphotos"
    }
}
