package fr.skyle.escapy.platform.image

import androidx.compose.runtime.Composable

/** The longest side of the image of a hint, in pixels, once picked: sharp on a phone, light to send. */
const val HINT_IMAGE_MAX_SIDE = 1600

/** The quality of the JPEG of a hint, from 0 to 100. */
const val HINT_IMAGE_QUALITY = 80

/** Why no image came back, other than the user cancelling, which is no failure. */
enum class ImagePickerFailure {
    // The image could not be read or encoded
    UNREADABLE,
    // The user refused the camera
    CAMERA_DENIED,
}

/** Picks the image of a hint from the photos of the device, or takes one with its camera. */
interface ImagePicker {

    // False on a device without a camera, such as the iOS simulator
    val canTakePhoto: Boolean

    fun pickFromGallery()

    fun takePhoto()
}

/**
 * The image picker of the platform. The image comes back as a JPEG, turned upright, its longest side
 * at most HINT_IMAGE_MAX_SIDE, re-encoded from its pixels: neither the place nor the date of the photo
 * stays (iOS writes only technical fields: the size, the color space).
 */
@Composable
expect fun rememberImagePicker(
    onImagePicked: (jpeg: ByteArray) -> Unit,
    onFailed: (ImagePickerFailure) -> Unit,
): ImagePicker
