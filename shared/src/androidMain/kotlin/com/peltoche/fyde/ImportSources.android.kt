package com.peltoche.fyde

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * The Storage Access Framework's folder picker (`OpenDocumentTree`). The
 * tree is walked through [DocumentsContract] (names, kinds and sizes only,
 * off the UI thread); nothing is copied until each file's turn to upload
 * ([AndroidImportSource.open]).
 */
@Composable
actual fun rememberFolderPicker(onScanning: (name: String) -> Unit, onPicked: (PickedFolder?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestOnScanning by rememberUpdatedState(onScanning)
    val latestOnPicked by rememberUpdatedState(onPicked)

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree: Uri? ->
        if (tree == null) {
            latestOnPicked(null)
            return@rememberLauncherForActivityResult
        }
        val rootId = DocumentsContract.getTreeDocumentId(tree)
        val name = queryName(context, DocumentsContract.buildDocumentUriUsingTree(tree, rootId)) ?: rootId.substringAfterLast('/')
        latestOnScanning(name)
        scope.launch {
            latestOnPicked(withContext(Dispatchers.IO) { runCatching { scanTree(context, tree, rootId, name) }.getOrNull() })
        }
    }

    return remember { { launcher.launch(null) } }
}

/** Every document in the tree [tree], from its root [rootId] down; hidden folders aren't entered. */
private fun scanTree(context: Context, tree: Uri, rootId: String, name: String): PickedFolder {
    val files = mutableListOf<ImportSource>()
    val pending = ArrayDeque(listOf(rootId to emptyList<String>()))
    while (pending.isNotEmpty()) {
        val (documentId, path) = pending.removeFirst()
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, documentId)
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
        )
        context.contentResolver.query(children, columns, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0) ?: continue
                val childName = cursor.getString(1) ?: continue
                val size = if (cursor.isNull(3)) 0L else cursor.getLong(3)
                if (cursor.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR) {
                    if (!childName.startsWith(".") && path.size < MAX_DEPTH) pending += id to path + childName
                } else {
                    files += AndroidImportSource(context, DocumentsContract.buildDocumentUriUsingTree(tree, id), childName, path, size)
                }
            }
        }
    }
    return pickedFolderOf(name, files)
}

private const val MAX_DEPTH = 32

private fun queryName(context: Context, document: Uri): String? =
    context.contentResolver.query(document, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }

/**
 * A document of a picked tree, copied into the app's cache only when its
 * upload starts (the SDK needs a real path), into a directory of its own so
 * its name stays as it is (`fyde-sdk` names the document after it), and
 * deleted once that upload is over.
 */
private class AndroidImportSource(
    private val context: Context,
    private val document: Uri,
    override val name: String,
    override val folderPath: List<String>,
    override val size: Long,
) : ImportSource {
    private var copy: File? = null

    override suspend fun open(): String = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "import-${UUID.randomUUID()}").apply { mkdirs() }
        copy = directory
        val target = File(directory, name)
        val input = context.contentResolver.openInputStream(document) ?: error("Couldn't read $name")
        input.use { source -> target.outputStream().use { source.copyTo(it) } }
        target.absolutePath
    }

    override fun release() {
        copy?.deleteRecursively()
        copy = null
    }
}

/** Dropping onto the window is desktop's (proposal 002 leaves Android tablets for later). */
@Composable
actual fun Modifier.importDropTarget(onHover: (Offset?) -> Unit, onDrop: (DroppedImport, Offset) -> Unit): Modifier = this
