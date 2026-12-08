package fr.skyle.escapy.platform.archive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.dataWithContentsOfURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UniformTypeIdentifiers.UTTypeZIP
import platform.darwin.NSObject
import platform.posix.memcpy

@Composable
actual fun rememberArchivePicker(
    onPicked: (bytes: ByteArray) -> Unit,
    onFailed: () -> Unit,
): ArchivePicker {
    val scope = rememberCoroutineScope()
    val currentOnPicked by rememberUpdatedState(onPicked)
    val currentOnFailed by rememberUpdatedState(onFailed)
    return remember(scope) {
        IosArchivePicker(scope = scope, onPicked = { bytes -> currentOnPicked(bytes) }, onFailed = { currentOnFailed() })
    }
}

private class IosArchivePicker(
    private val scope: CoroutineScope,
    private val onPicked: (ByteArray) -> Unit,
    private val onFailed: () -> Unit,
) : ArchivePicker {

    // UIKit keeps its delegates weakly: it lives here while the picker shows
    private var delegate: DocumentDelegate? = null

    override fun pick() {
        val simulated = SimulatedArchive.path
        if (simulated != null) {
            deliver { NSData.dataWithContentsOfFile(simulated) }
            return
        }
        // A copy of the file, readable at once: no access to ask for, the original stays where it is
        val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeZIP), asCopy = true)
        val documentDelegate = DocumentDelegate { url ->
            delegate = null
            if (url != null) deliver { NSData.dataWithContentsOfURL(url) }
        }
        delegate = documentDelegate
        picker.delegate = documentDelegate
        topViewController()?.presentViewController(picker, animated = true, completion = null)
    }

    private fun deliver(read: () -> NSData?) {
        scope.launch {
            val bytes = withContext(Dispatchers.Default) { read()?.takeIf { data -> data.length.toLong() <= ARCHIVE_MAX_BYTES }?.toByteArray() }
            if (bytes != null) onPicked(bytes) else onFailed()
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

/** Tells the file picked, or null when the user cancels. */
private class DocumentDelegate(
    private val onDocument: (NSURL?) -> Unit,
) : NSObject(), UIDocumentPickerDelegateProtocol {

    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        onDocument(didPickDocumentsAtURLs.firstOrNull() as? NSURL)
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        onDocument(null)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    if (size == 0) return ByteArray(0)
    return ByteArray(size).apply { usePinned { pinned -> memcpy(pinned.addressOf(0), bytes, length) } }
}
