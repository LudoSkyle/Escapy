package fr.skyle.escapy.platform.share

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import co.touchlab.kermit.Logger
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.writeToURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

/**
 * The share sheet of iOS. An image is written as a PNG in the temporary directory, under its name,
 * and handed as a file: printing, saving to the photos or the files, sending. A text goes as is.
 */
internal class IosShareSheet : ShareSheet {

    override suspend fun sharePng(image: ImageBitmap, fileName: String) {
        val url = withContext(Dispatchers.Default) { writePng(image = image, fileName = fileName) }
        if (url == null) {
            Logger.w { "Failed to write a PNG to share" }
            return
        }
        withContext(Dispatchers.Main) {
            val sheet = UIActivityViewController(activityItems = listOf(url), applicationActivities = null)
            topViewController()?.presentViewController(sheet, animated = true, completion = null)
        }
    }

    override suspend fun shareFile(bytes: ByteArray, fileName: String, mimeType: String) {
        val url = withContext(Dispatchers.Default) {
            val url = NSURL.fileURLWithPath(NSTemporaryDirectory() + fileName)
            if (bytes.toNSData().writeToURL(url, atomically = true)) url else null
        }
        if (url == null) {
            Logger.w { "Failed to write a file to share" }
            return
        }
        withContext(Dispatchers.Main) {
            val sheet = UIActivityViewController(activityItems = listOf(url), applicationActivities = null)
            topViewController()?.presentViewController(sheet, animated = true, completion = null)
        }
    }

    override suspend fun shareText(text: String) {
        withContext(Dispatchers.Main) {
            val sheet = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
            topViewController()?.presentViewController(sheet, animated = true, completion = null)
        }
    }

    private fun writePng(image: ImageBitmap, fileName: String): NSURL? {
        val bytes = Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)?.bytes ?: return null
        val url = NSURL.fileURLWithPath(NSTemporaryDirectory() + fileName)
        return if (bytes.toNSData().writeToURL(url, atomically = true)) url else null
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun ByteArray.toNSData(): NSData =
        usePinned { pinned -> NSData.create(bytes = pinned.addressOf(0), length = size.toULong()) }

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
