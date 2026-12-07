package com.peltoche.fyde

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragData
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.ui.draganddrop.dragData
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Window
import java.awt.dnd.DropTargetDragEvent
import java.awt.dnd.DropTargetDropEvent
import java.io.File
import java.net.URI
import javax.swing.JFileChooser

/**
 * The desktop's folder picker. AWT's [FileDialog] only picks folders on
 * macOS (behind `apple.awt.fileDialogForDirectories`); elsewhere Swing's
 * [JFileChooser] does, which also stays off GTK on Linux (see `main.kt`:
 * GTK belongs to the scrapers' webview there). The folder is walked off the
 * UI thread.
 */
@Composable
actual fun rememberFolderPicker(onScanning: (name: String) -> Unit, onPicked: (PickedFolder?) -> Unit): () -> Unit {
    val latestOnScanning by rememberUpdatedState(onScanning)
    val latestOnPicked by rememberUpdatedState(onPicked)
    val window by rememberUpdatedState(LocalAppWindow.current)
    val scope = rememberCoroutineScope()
    return remember {
        {
            val directory = chooseDirectory(window)
            if (directory == null) {
                latestOnPicked(null)
            } else {
                latestOnScanning(directory.name)
                scope.launch {
                    latestOnPicked(withContext(Dispatchers.IO) { runCatching { scanDirectory(directory) }.getOrNull() })
                }
            }
        }
    }
}

private fun chooseDirectory(owner: Window?): File? {
    if (System.getProperty("os.name").startsWith("Mac")) {
        System.setProperty("apple.awt.fileDialogForDirectories", "true")
        try {
            val dialog = ownedFileDialog(owner, "Select a folder to import", FileDialog.LOAD)
            dialog.isVisible = true
            return dialog.files.firstOrNull()?.takeIf { it.isDirectory }
        } finally {
            System.setProperty("apple.awt.fileDialogForDirectories", "false")
        }
    }
    val chooser = JFileChooser().apply {
        dialogTitle = "Select a folder to import"
        fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        isAcceptAllFileFilterUsed = false
    }
    return if (chooser.showOpenDialog(owner) == JFileChooser.APPROVE_OPTION) chooser.selectedFile?.takeIf { it.isDirectory } else null
}

/**
 * Every file in [directory] and below it, hidden folders not entered. Stops
 * [MAX_DEPTH] levels down, so a symbolic link looping back up can't walk forever.
 */
internal fun scanDirectory(directory: File): PickedFolder {
    val files = directory.walkTopDown()
        .maxDepth(MAX_DEPTH)
        .onEnter { it == directory || !it.name.startsWith(".") }
        .filter { it.isFile }
        .map { file ->
            val relative = file.parentFile.relativeTo(directory).path
            LocalImportSource(
                path = file.absolutePath,
                folderPath = relative.split(File.separatorChar).filter { it.isNotEmpty() },
                size = file.length(),
            )
        }
        .toList()
    return pickedFolderOf(directory.name, files)
}

private const val MAX_DEPTH = 32

/**
 * Files and folders dragged onto the window from the system: Compose's
 * desktop drag and drop, taking any list of files. They come as `file:` URIs
 * (or plain paths); folders are walked off the UI thread before [onDrop].
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun Modifier.importDropTarget(onHover: (Offset?) -> Unit, onDrop: (DroppedImport, Offset) -> Unit): Modifier {
    val latestOnHover by rememberUpdatedState(onHover)
    val latestOnDrop by rememberUpdatedState(onDrop)
    val density by rememberUpdatedState(LocalDensity.current.density)
    val scope = rememberCoroutineScope()
    val target = remember {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) = latestOnHover(event.positionIn(density))

            override fun onMoved(event: DragAndDropEvent) = latestOnHover(event.positionIn(density))

            override fun onExited(event: DragAndDropEvent) = latestOnHover(null)

            override fun onEnded(event: DragAndDropEvent) = latestOnHover(null)

            override fun onDrop(event: DragAndDropEvent): Boolean {
                latestOnHover(null)
                val paths = (event.dragData() as? DragData.FilesList)?.readFiles() ?: return false
                val position = event.positionIn(density) ?: return false
                scope.launch {
                    val dropped = withContext(Dispatchers.IO) { droppedImportOf(paths) }
                    latestOnDrop(dropped, position)
                }
                return true
            }
        }
    }
    return dragAndDropTarget(shouldStartDragAndDrop = { it.dragData() is DragData.FilesList }, target = target)
}

/**
 * Where the pointer is, in the window's root coordinates: Compose keeps
 * `DragAndDropEvent.positionInRoot` internal, so this reads the AWT event's
 * location (relative to the Compose canvas, in AWT's logical pixels) and
 * scales it by the window's [density].
 */
@OptIn(ExperimentalComposeUiApi::class)
private fun DragAndDropEvent.positionIn(density: Float): Offset? {
    val location = when (val native = nativeEvent) {
        is DropTargetDragEvent -> native.location
        is DropTargetDropEvent -> native.location
        else -> return null
    }
    return Offset(location.x * density, location.y * density)
}

private fun droppedImportOf(paths: List<String>): DroppedImport {
    val entries = paths.map { path -> runCatching { File(URI(path)) }.getOrElse { File(path) } }
    return DroppedImport(
        files = entries.filter { it.isFile }.map { LocalImportSource(it.absolutePath, size = it.length()) },
        folders = entries.filter { it.isDirectory }.map(::scanDirectory),
    )
}
