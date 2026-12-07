package com.peltoche.fyde

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.window.LocalUIViewController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.Foundation.NSDirectoryEnumerator
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSFileType
import platform.Foundation.NSFileTypeDirectory
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTTypeFolder
import platform.darwin.NSObject

/**
 * The document picker, for a folder. Its files are listed inside the
 * folder's security scope (names, kinds and sizes only); each is copied out
 * only when its upload starts ([IosImportSource.open]), reopening that scope.
 *
 * Not verified against a real build: the iOS targets only compile on a
 * macOS host (see `../../CLAUDE.md`), which this change was made without.
 * Exercise it on a Mac/Xcode before shipping.
 */
@Composable
actual fun rememberFolderPicker(onScanning: (name: String) -> Unit, onPicked: (PickedFolder?) -> Unit): () -> Unit {
    val viewController = LocalUIViewController.current
    val scope = rememberCoroutineScope()
    val latestOnScanning by rememberUpdatedState(onScanning)
    val latestOnPicked by rememberUpdatedState(onPicked)

    val delegate = remember {
        object : NSObject(), UIDocumentPickerDelegateProtocol {
            override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
                val folder = didPickDocumentsAtURLs.filterIsInstance<NSURL>().firstOrNull()
                if (folder == null) {
                    latestOnPicked(null)
                    return
                }
                val name = folder.lastPathComponent ?: "Folder"
                latestOnScanning(name)
                scope.launch {
                    latestOnPicked(withContext(Dispatchers.IO) { runCatching { scanFolder(folder, name) }.getOrNull() })
                }
            }

            override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                latestOnPicked(null)
            }
        }
    }

    return remember {
        {
            val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeFolder))
            picker.allowsMultipleSelection = false
            picker.delegate = delegate
            viewController.presentViewController(picker, animated = true, completion = null)
        }
    }
}

/** Every file below [folder], hidden ones and hidden folders skipped. */
private fun scanFolder(folder: NSURL, name: String): PickedFolder? {
    val root = folder.path ?: return null
    if (!folder.startAccessingSecurityScopedResource()) return null
    try {
        val manager = NSFileManager.defaultManager
        val enumerator: NSDirectoryEnumerator = manager.enumeratorAtPath(root) ?: return null
        val files = mutableListOf<ImportSource>()
        while (true) {
            val relative = enumerator.nextObject() as? String ?: break
            val parts = relative.split('/').filter { it.isNotEmpty() }
            val attributes = manager.attributesOfItemAtPath("$root/$relative", null) ?: continue
            if (attributes[NSFileType] == NSFileTypeDirectory) {
                if (parts.lastOrNull()?.startsWith(".") == true) enumerator.skipDescendants()
                continue
            }
            val size = (attributes[NSFileSize] as? NSNumber)?.longLongValue ?: 0L
            files += IosImportSource(folder, relative, parts.last(), parts.dropLast(1), size)
        }
        return pickedFolderOf(name, files)
    } finally {
        folder.stopAccessingSecurityScopedResource()
    }
}

/**
 * A file of a picked folder, copied into `NSTemporaryDirectory` (in a
 * directory of its own, so its name stays as it is) only when its upload
 * starts, within the folder's security scope, and deleted once it's over.
 */
private class IosImportSource(
    private val folder: NSURL,
    private val relative: String,
    override val name: String,
    override val folderPath: List<String>,
    override val size: Long,
) : ImportSource {
    private var copy: String? = null

    override suspend fun open(): String = withContext(Dispatchers.IO) {
        val manager = NSFileManager.defaultManager
        val directory = NSTemporaryDirectory() + "import-${NSUUID().UUIDString}/"
        manager.createDirectoryAtPath(directory, true, null, null)
        copy = directory
        val destination = directory + name
        check(folder.startAccessingSecurityScopedResource()) { "Couldn't open $name" }
        try {
            check(manager.copyItemAtPath("${folder.path}/$relative", destination, null)) { "Couldn't read $name" }
        } finally {
            folder.stopAccessingSecurityScopedResource()
        }
        destination
    }

    override fun release() {
        copy?.let { NSFileManager.defaultManager.removeItemAtPath(it, null) }
        copy = null
    }
}

/** Dropping onto the window is desktop's (proposal 002 leaves the iPad for later). */
@Composable
actual fun Modifier.importDropTarget(onHover: (Offset?) -> Unit, onDrop: (DroppedImport, Offset) -> Unit): Modifier = this
