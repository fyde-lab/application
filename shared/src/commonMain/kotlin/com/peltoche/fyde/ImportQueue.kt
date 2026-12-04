package com.peltoche.fyde

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.peltoche.fyde.resources.Res
import com.peltoche.fyde.resources.uploads_succeeded
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getPluralString

/** Where one picked file is in an [ImportBatch]. */
sealed interface ImportFileState {
    /** Waiting for its turn (files are uploaded one at a time). */
    data object Queued : ImportFileState

    /** Being uploaded now: read, checked, transcribed, classified, published. */
    data object Importing : ImportFileState

    /** In the vault (it shows up in the lists once synced). */
    data object Added : ImportFileState

    /**
     * Refused because the vault already holds the same file (fyde-sdk's
     * `DuplicateDocument`): never an error, and never retried.
     */
    data object Duplicate : ImportFileState

    /**
     * Failed, [message] being fyde-sdk's wording; [retryable] unless the file
     * itself is refused (a type it can't add, or too large), which no retry
     * changes.
     */
    data class Failed(val message: String, val retryable: Boolean) : ImportFileState
}

/** One picked file: [name] is its file name, shown in the panel; [dismissed] once its row was closed. */
data class ImportFile(
    val id: Long,
    val path: String,
    val name: String,
    val state: ImportFileState,
    val dismissed: Boolean = false,
) {
    val isProcessed: Boolean get() = state != ImportFileState.Queued && state != ImportFileState.Importing

    /** A duplicate or a failure: what the panel lists until it's dismissed. */
    val needsLook: Boolean get() = (state == ImportFileState.Duplicate || state is ImportFileState.Failed) && !dismissed
}

/**
 * The files picked since the import panel last closed, and where each one
 * is: the import panel's whole state (design proposal 001, the panel's
 * counts and rows), as pure transitions [ImportQueue] applies. Files are
 * processed in the order they were added, one at a time; [stopped] holds the
 * ones not started yet until [resuming].
 */
data class ImportBatch(
    val files: List<ImportFile> = emptyList(),
    val stopped: Boolean = false,
) {
    val total: Int get() = files.size
    val processed: Int get() = files.count { it.isProcessed }
    val remaining: Int get() = total - processed
    val added: Int get() = files.count { it.state == ImportFileState.Added }
    val duplicates: Int get() = files.count { it.state == ImportFileState.Duplicate }
    val errors: Int get() = files.count { it.state is ImportFileState.Failed }

    /** The file being uploaded, if any. */
    val current: ImportFile? get() = files.firstOrNull { it.state == ImportFileState.Importing }

    /** Every file is processed: nothing queued, nothing in progress. */
    val isFinished: Boolean get() = remaining == 0

    /** The file to upload next: none while one is in progress, or once [stopped]. */
    val next: ImportFile?
        get() = if (stopped || current != null) null else files.firstOrNull { it.state == ImportFileState.Queued }

    /** The panel's rows: the file in progress first, then every duplicate and failure not dismissed. */
    val rows: List<ImportFile> get() = listOfNotNull(current) + files.filter { it.needsLook }

    /** How many rows need the user: duplicates and failures not dismissed. */
    val needingLook: Int get() = files.count { it.needsLook }

    /** [paths] queued after the files already there, numbered from [firstId]. */
    fun adding(paths: List<String>, firstId: Long): ImportBatch = copy(
        files = files + paths.mapIndexed { i, path -> ImportFile(firstId + i, path, fileNameOf(path), ImportFileState.Queued) },
    )

    fun starting(id: Long): ImportBatch = update(id) { it.copy(state = ImportFileState.Importing) }

    fun finishing(id: Long, state: ImportFileState): ImportBatch = update(id) { it.copy(state = state) }

    /** Holds the files not started yet; the one in progress finishes. */
    fun stopping(): ImportBatch = copy(stopped = true)

    fun resuming(): ImportBatch = copy(stopped = false)

    /** A failed file back in the queue, its row shown again once it's processed. */
    fun retrying(id: Long): ImportBatch = update(id) {
        if (it.state is ImportFileState.Failed) it.copy(state = ImportFileState.Queued, dismissed = false) else it
    }

    fun dismissing(id: Long): ImportBatch = update(id) { it.copy(dismissed = true) }

    private fun update(id: Long, transform: (ImportFile) -> ImportFile): ImportBatch =
        copy(files = files.map { if (it.id == id) transform(it) else it })
}

/** The last segment of [path], on either separator (a Windows path or a Unix one). */
internal fun fileNameOf(path: String): String = path.substringAfterLast('/').substringAfterLast('\\').ifEmpty { path }

/** How a finished upload of one file reads in its [ImportBatch]. */
internal suspend fun importFileStateOf(result: Result<String>): ImportFileState {
    val error = result.exceptionOrNull() ?: return ImportFileState.Added
    if (error is CancellationException) throw error
    val sdkError = error as? FydeSdkException
    if (sdkError?.isDuplicateDocument == true) return ImportFileState.Duplicate
    return ImportFileState.Failed(error.userMessage(), retryable = sdkError?.isFileRefused != true)
}

/**
 * Every import in progress: the files picked through Import (or the phone's
 * "+"), uploaded one at a time through [upload] ([FydeSdk.uploadDocument]: one
 * `FydeClient`, so no concurrent calls into it), as [batch] for the import
 * panel. Owned by `App`, above every screen, with an app-lifetime [scope],
 * so imports go on (and the panel stays) while the user moves between the
 * vault, Sources and Settings. Provided to the shell as [LocalImportQueue].
 *
 * Files added while it runs join the same batch. When the last one is
 * processed with nothing left to look at, the batch closes itself and a
 * snackbar says how many were added; with duplicates or failures, it stays
 * until each is dismissed or the panel is closed. [initial] is for
 * screenshots: a batch shown as is, nothing uploaded until a file is added.
 */
@Stable
class ImportQueue(
    private val scope: CoroutineScope,
    private val snackbarHostState: SnackbarHostState,
    private val upload: suspend (String) -> Result<String>,
    initial: ImportBatch? = null,
    initialExpanded: Boolean = true,
) {
    /** The open batch, `null` while the panel is closed. */
    var batch by mutableStateOf(initial)
        private set

    /** Whether the panel is open, rather than reduced to its button. */
    var expanded by mutableStateOf(initialExpanded)

    private var nextId = (initial?.files?.maxOfOrNull { it.id } ?: -1) + 1
    private var worker: Job? = null

    /** Queues [paths] and opens the panel. */
    fun add(paths: List<String>) {
        if (paths.isEmpty()) return
        batch = (batch ?: ImportBatch()).adding(paths, nextId)
        nextId += paths.size
        expanded = true
        run()
    }

    fun stop() {
        batch = batch?.stopping()
    }

    fun resume() {
        batch = batch?.resuming()
        run()
    }

    fun retry(id: Long) {
        batch = batch?.retrying(id)
        run()
    }

    /** Hides a duplicate's or a failure's row; the last one gone closes a finished batch. */
    fun dismiss(id: Long) {
        val dismissed = batch?.dismissing(id) ?: return
        batch = dismissed
        if (dismissed.isFinished && dismissed.rows.isEmpty()) close()
    }

    /** Closes the panel, dropping what isn't started (offered once nothing is in progress). */
    fun close() {
        batch = null
        expanded = true
    }

    /** Drops everything, the upload in progress included: the session ended. */
    fun clear() {
        worker?.cancel()
        worker = null
        close()
    }

    private fun run() {
        if (worker?.isActive == true) return
        worker = scope.launch {
            while (true) {
                val file = batch?.next ?: break
                batch = batch?.starting(file.id)
                val state = importFileStateOf(upload(file.path))
                batch = batch?.finishing(file.id, state)
            }
            onIdle()
        }
    }

    // Not suspending: the snackbar gets its own coroutine, so the worker has
    // ended by the time files added meanwhile call run().
    private fun onIdle() {
        val done = batch ?: return
        if (!done.isFinished || done.rows.isNotEmpty()) return
        close()
        if (done.added > 0) {
            scope.launch { snackbarHostState.showSnackbar(getPluralString(Res.plurals.uploads_succeeded, done.added, done.added)) }
        }
    }
}

/** The app's [ImportQueue], for the shell's import panel; `null` outside a session. */
val LocalImportQueue = staticCompositionLocalOf<ImportQueue?> { null }
