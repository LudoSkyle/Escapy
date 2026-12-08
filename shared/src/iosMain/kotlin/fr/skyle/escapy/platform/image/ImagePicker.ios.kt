package fr.skyle.escapy.platform.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import co.touchlab.kermit.Logger
import kotlin.math.max
import kotlin.math.min
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy

@Composable
actual fun rememberImagePicker(
    onImagePicked: (jpeg: ByteArray) -> Unit,
    onFailed: (ImagePickerFailure) -> Unit,
): ImagePicker {
    val scope = rememberCoroutineScope()
    val currentOnImagePicked by rememberUpdatedState(onImagePicked)
    val currentOnFailed by rememberUpdatedState(onFailed)
    return remember(scope) {
        IosImagePicker(
            scope = scope,
            onImagePicked = { jpeg -> currentOnImagePicked(jpeg) },
            onFailed = { failure -> currentOnFailed(failure) },
        )
    }
}

private class IosImagePicker(
    private val scope: CoroutineScope,
    private val onImagePicked: (ByteArray) -> Unit,
    private val onFailed: (ImagePickerFailure) -> Unit,
) : ImagePicker {

    // UIKit keeps its delegates weakly: they live here while their picker shows
    private var galleryDelegate: GalleryDelegate? = null
    private var cameraDelegate: CameraDelegate? = null

    override val canTakePhoto: Boolean =
        UIImagePickerController.isSourceTypeAvailable(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera)

    override fun pickFromGallery() {
        val configuration = PHPickerConfiguration()
        configuration.filter = PHPickerFilter.imagesFilter
        configuration.selectionLimit = 1
        val picker = PHPickerViewController(configuration = configuration)
        val delegate = GalleryDelegate(onImage = ::encode)
        galleryDelegate = delegate
        picker.delegate = delegate
        topViewController()?.presentViewController(picker, animated = true, completion = null)
    }

    override fun takePhoto() {
        when (AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)) {
            AVAuthorizationStatusAuthorized -> presentCamera()
            AVAuthorizationStatusNotDetermined -> AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { isGranted ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (isGranted) presentCamera() else onFailed(ImagePickerFailure.CAMERA_DENIED)
                }
            }
            else -> onFailed(ImagePickerFailure.CAMERA_DENIED)
        }
    }

    private fun presentCamera() {
        val picker = UIImagePickerController()
        picker.sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
        val delegate = CameraDelegate(onImage = ::encode)
        cameraDelegate = delegate
        picker.delegate = delegate
        topViewController()?.presentViewController(picker, animated = true, completion = null)
    }

    // A null image is the user cancelling: nothing to say
    private fun encode(image: UIImage?, isFailure: Boolean) {
        galleryDelegate = null
        cameraDelegate = null
        if (image == null) {
            if (isFailure) onFailed(ImagePickerFailure.UNREADABLE)
            return
        }
        scope.launch {
            val jpeg = withContext(Dispatchers.Default) { image.hintJpeg() }
            if (jpeg != null) onImagePicked(jpeg) else onFailed(ImagePickerFailure.UNREADABLE)
        }
    }

    // Looked up at the moment of the action, never during the composition
    private fun topViewController(): UIViewController? {
        val window = UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }
            .firstOrNull { window -> window.isKeyWindow() }
        var controller = window?.rootViewController
        while (controller?.presentedViewController != null) {
            controller = controller.presentedViewController
        }
        return controller
    }
}

private class GalleryDelegate(
    private val onImage: (image: UIImage?, isFailure: Boolean) -> Unit,
) : NSObject(), PHPickerViewControllerDelegateProtocol {

    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val provider = (didFinishPicking.firstOrNull() as? PHPickerResult)?.itemProvider
        when {
            provider == null -> onImage(null, false)
            !provider.hasItemConformingToTypeIdentifier(IMAGE_TYPE) -> onImage(null, true)
            // The bytes of the image, whatever its format (HEIC, JPEG, PNG), which UIImage reads
            else -> provider.loadDataRepresentationForTypeIdentifier(IMAGE_TYPE) { data, error ->
                val picked = data?.let { bytes -> UIImage(data = bytes) }
                dispatch_async(dispatch_get_main_queue()) {
                    if (error != null) Logger.w { "Failed to load the image of a hint: ${error.localizedDescription}" }
                    onImage(picked, picked == null)
                }
            }
        }
    }
}

// Any image, as the Uniform Type Identifiers name it
private const val IMAGE_TYPE = "public.image"

private class CameraDelegate(
    private val onImage: (image: UIImage?, isFailure: Boolean) -> Unit,
) : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {

    override fun imagePickerController(picker: UIImagePickerController, didFinishPickingMediaWithInfo: Map<Any?, *>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
        onImage(image, image == null)
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        picker.dismissViewControllerAnimated(true, completion = null)
        onImage(null, false)
    }
}

/**
 * The image as the JPEG of a hint: drawn again upright at its size, scaled down, then encoded, which
 * keeps no metadata. Null when it cannot be encoded.
 */
@OptIn(ExperimentalForeignApi::class)
internal fun UIImage.hintJpeg(): ByteArray? {
    val (width, height) = size.useContents { width * scale to height * scale }
    val longest = max(width, height)
    if (longest <= 0.0) return null
    val ratio = min(1.0, HINT_IMAGE_MAX_SIDE / longest)
    val targetWidth = max(1.0, (width * ratio).toLong().toDouble())
    val targetHeight = max(1.0, (height * ratio).toLong().toDouble())
    val format = UIGraphicsImageRendererFormat()
    format.scale = 1.0
    val renderer = UIGraphicsImageRenderer(size = CGSizeMake(targetWidth, targetHeight), format = format)
    val drawn = renderer.imageWithActions { _ -> drawInRect(CGRectMake(0.0, 0.0, targetWidth, targetHeight)) }
    val data = UIImageJPEGRepresentation(drawn, HINT_IMAGE_QUALITY / 100.0) ?: return null
    val length = data.length.toInt()
    if (length == 0) return null
    return ByteArray(length).apply {
        usePinned { pinned -> memcpy(pinned.addressOf(0), data.bytes, data.length) }
    }
}
