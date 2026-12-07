package com.peltoche.fyde

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset

/**
 * One file chosen for import (design proposal 002), read only when its turn
 * comes: [name] is its file name, [folderPath] the folders it sat in below
 * the picked folder (empty for a file picked on its own, or at the picked
 * folder's top), [size] its size in bytes (0 when unknown).
 */
interface ImportSource {
    val name: String
    val folderPath: List<String>
    val size: Long

    /**
     * A local path [FydeSdk.uploadDocument] can read. Where the platform
     * only hands out a handle (Android's `content://` documents, iOS's
     * security-scoped URLs), the file is copied into the cache first, here,
     * just before its upload: a folder of hundreds of files is never copied
     * up front.
     */
    suspend fun open(): String

    /** Deletes what [open] copied, if anything; called once its upload is over. */
    fun release() {}
}

/** A file that already has a local path: desktop's, and the files pickers copy as they hand them over. */
class LocalImportSource(
    private val path: String,
    override val folderPath: List<String> = emptyList(),
    override val size: Long = 0,
    override val name: String = fileNameOf(path),
) : ImportSource {
    override suspend fun open(): String = path
}

/**
 * A folder picked or dropped for import: its [name] and every file found in
 * it, its subfolders' included, hidden and system files left out (see
 * [isIgnoredImportFile]). Built through [pickedFolderOf].
 */
class PickedFolder internal constructor(val name: String, val files: List<ImportSource>)

/** [files] found in the folder [name], hidden and system files dropped. */
fun pickedFolderOf(name: String, files: List<ImportSource>): PickedFolder =
    PickedFolder(name, files.filterNot { isIgnoredImportFile(it.name, it.folderPath) })

/**
 * Whether a file found while walking a folder is one nobody means to
 * import: a hidden file or one in a hidden folder (`.git/…`, `.DS_Store`,
 * macOS's `._` resource forks), or the thumbnails databases Windows leaves
 * behind. They aren't counted, nor listed as left out.
 */
internal fun isIgnoredImportFile(name: String, folderPath: List<String>): Boolean =
    name.startsWith(".") || name.lowercase() in IGNORED_FILES || folderPath.any { it.startsWith(".") }

private val IGNORED_FILES = setOf("thumbs.db", "desktop.ini", "ehthumbs.db")

/** What was dropped on the window: loose [files], and [folders] to review one at a time. */
class DroppedImport(val files: List<ImportSource>, val folders: List<PickedFolder>)

/**
 * Returns a launcher that opens the platform's folder picker. [onScanning]
 * gets the folder's name once one is picked, while its files are listed
 * (Android's documents can take a few seconds); [onPicked] then gets the
 * folder, or `null` if the user cancelled or it couldn't be read. Web,
 * which has no SDK, never picks one.
 */
@Composable
expect fun rememberFolderPicker(onScanning: (name: String) -> Unit, onPicked: (PickedFolder?) -> Unit): () -> Unit

/**
 * Takes files and folders dragged onto it from outside the app (desktop
 * only; elsewhere it's [Modifier] as is): [onHover] gets the pointer's
 * position in root coordinates while something droppable is over it, then
 * `null` once it leaves, is dropped or the drag ends; [onDrop] gets what was
 * dropped, folders already walked, and the position it was dropped at.
 */
@Composable
expect fun Modifier.importDropTarget(onHover: (Offset?) -> Unit, onDrop: (DroppedImport, Offset) -> Unit): Modifier
