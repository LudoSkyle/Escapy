package fr.skyle.escapy.platform.image

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import co.touchlab.kermit.Logger
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
actual fun rememberImagePicker(
    onImagePicked: (jpeg: ByteArray) -> Unit,
    onFailed: (ImagePickerFailure) -> Unit,
): ImagePicker {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnImagePicked by rememberUpdatedState(onImagePicked)
    val currentOnFailed by rememberUpdatedState(onFailed)
    // The photo being taken, kept if the activity is recreated behind the camera
    var photoUri by rememberSaveable { mutableStateOf<String?>(null) }

    fun read(uri: Uri) {
        scope.launch {
            val jpeg = withContext(Dispatchers.Default) { context.hintJpegOf(uri) }
            if (jpeg != null) currentOnImagePicked(jpeg) else currentOnFailed(ImagePickerFailure.UNREADABLE)
        }
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(::read)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { isTaken ->
        val uri = photoUri
        if (isTaken && uri != null) read(Uri.parse(uri))
    }

    fun launchCamera() {
        // The app declares the camera, for the QR code: the capture app needs it granted too
        val uri = context.newPhotoUri()
        photoUri = uri.toString()
        camera.launch(uri)
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) launchCamera() else currentOnFailed(ImagePickerFailure.CAMERA_DENIED)
    }

    return remember(gallery, camera, permission) {
        object : ImagePicker {
            override val canTakePhoto: Boolean =
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

            override fun pickFromGallery() {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }

            override fun takePhoto() {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    launchCamera()
                } else {
                    permission.launch(Manifest.permission.CAMERA)
                }
            }
        }
    }
}

/** A file of the cache for the camera to write to, shared through the FileProvider of the app. */
private fun Context.newPhotoUri(): Uri {
    val directory = File(cacheDir, PHOTOS_DIRECTORY).apply { mkdirs() }
    val file = File(directory, PHOTO_FILE)
    return FileProvider.getUriForFile(this, "$packageName$PROVIDER_SUFFIX", file)
}

/**
 * The image of [uri] as the JPEG of a hint: decoded at a size close to the target, turned upright by
 * its EXIF orientation, scaled down, then encoded again, which writes no metadata. Null when it
 * cannot be read.
 */
internal fun Context.hintJpegOf(uri: Uri): ByteArray? = hintJpegFrom { contentResolver.openInputStream(uri) }

/** The JPEG [bytes], from an archive, made as the JPEG of a hint, as one picked. */
internal fun hintJpegOf(bytes: ByteArray): ByteArray? = hintJpegFrom { ByteArrayInputStream(bytes) }

// Opened three times: for its size, its pixels and its orientation
private fun hintJpegFrom(open: () -> InputStream?): ByteArray? =
    try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { stream -> BitmapFactory.decodeStream(stream, null, bounds) }
        val longest = max(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) {
            null
        } else {
            var sample = 1
            while (longest / (sample * 2) >= HINT_IMAGE_MAX_SIDE) sample *= 2
            val decoded = open()?.use { stream ->
                BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
            val orientation = open()?.use { stream ->
                ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
            decoded?.let { bitmap -> bitmap.upright(orientation).scaledDown().toJpeg() }
        }
    } catch (exception: Exception) {
        Logger.w(throwable = exception) { "Failed to read the image of a hint" }
        null
    }

private fun Bitmap.upright(orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> matrix.apply { postRotate(90f); postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_TRANSVERSE -> matrix.apply { postRotate(270f); postScale(-1f, 1f) }
        else -> return this
    }
    return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
}

private fun Bitmap.scaledDown(): Bitmap {
    val longest = max(width, height)
    if (longest <= HINT_IMAGE_MAX_SIDE) return this
    val ratio = HINT_IMAGE_MAX_SIDE.toFloat() / longest
    return Bitmap.createScaledBitmap(this, (width * ratio).toInt().coerceAtLeast(1), (height * ratio).toInt().coerceAtLeast(1), true)
}

private fun Bitmap.toJpeg(): ByteArray =
    ByteArrayOutputStream().use { output ->
        compress(Bitmap.CompressFormat.JPEG, HINT_IMAGE_QUALITY, output)
        output.toByteArray()
    }

private const val PHOTOS_DIRECTORY = "hint_photos"
private const val PHOTO_FILE = "photo.jpg"
// Declared by the manifest of androidApp, after the application id: the debug build has its own
private const val PROVIDER_SUFFIX = ".hintphotos"
