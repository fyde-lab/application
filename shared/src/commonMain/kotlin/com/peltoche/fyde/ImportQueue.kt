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

/**
 * Where an [ImportFile] goes (design proposal 002): picked from a folder
 * page, within that folder; from a picked folder, as its review said.
 */
sealed interface ImportTarget {
    /** Automatic filing, within [folderId] (and the folders below it) when set, else across the vault. */
    data class Within(val folderId: String?) : ImportTarget

    /** Exactly into [folderId] (All in one folder). */
    data class Into(val folderId: String) : ImportTarget

    /** Into the folder at [path] of the [FolderPlan] [planId] (Keep its folders), found or made before its first upload. */
    data class Planned(val planId: Long, val path: List<String>) : ImportTarget
}

/** Where a [FolderPlan] is: its folders not looked for yet, being found or made, ready, or failed. */
sealed interface FolderPlanState {
    data object Pending : FolderPlanState
    data object Creating : FolderPlanState

    /** Each of the plan's paths to its folder's id. */
    data class Ready(val ids: Map<List<String>, String>) : FolderPlanState

    /** Couldn't be made, [message] being the SDK's wording: its files fail with it, and Retry tries again. */
    data class Failed(val message: String) : FolderPlanState
}

/**
 * The folders a Keep its folders import fills: [paths] below [parentId]
 * (`null`: the top level), each parent before the folders in it. Each is
 * found by name there, or made, before the first upload into it.
 */
data class FolderPlan(
    val id: Long,
    val parentId: String?,
    val paths: List<List<String>>,
    /** The picked folder's appearance, if it's made at the top level. */
    val appearance: FydeFolderAppearance? = null,
    val state: FolderPlanState = FolderPlanState.Pending,
)

/** What a batch holds, for the panel's line above its title: a picked or dropped folder, or loose files. */
sealed interface ImportOrigin {
    data class Folder(val name: String) : ImportOrigin
    data class Files(val count: Int) : ImportOrigin
}

/** One picked file, read from [source] when its turn comes; [dismissed] once its row was closed. */
data class ImportFile(
    val id: Long,
    val source: ImportSource,
    val state: ImportFileState,
    val target: ImportTarget = ImportTarget.Within(null),
    val dismissed: Boolean = false,
) {
    /** Its file name, shown in the panel. */
    val name: String get() = source.name

    /** The folders it sat in below a picked folder, shown before its name ("Energy › …"). */
    val folderPath: List<String> get() = source.folderPath

    val isProcessed: Boolean get() = state != ImportFileState.Queued && state != ImportFileState.Importing

    /** A duplicate or a failure: what the panel lists until it's dismissed. */
    val needsLook: Boolean get() = (state == ImportFileState.Duplicate || state is ImportFileState.Failed) && !dismissed
}

/**
 * The files picked since the import panel last closed, and where each one
 * is: the import panel's whole state (design proposals 001 and 002, the
 * panel's counts and rows), as pure transitions [ImportQueue] applies. Files
 * are processed in the order they were added, one at a time; [stopped] holds
 * the ones not started yet until [resuming]. [plans] are the folders Keep its
 * folders imports fill; [leftOut] the files picked folders held that the SDK
 * won't take, listed as one row until it's dismissed.
 */
data class ImportBatch(
    val files: List<ImportFile> = emptyList(),
    val stopped: Boolean = false,
    val plans: List<FolderPlan> = emptyList(),
    val origins: List<ImportOrigin> = emptyList(),
    val leftOut: List<ImportSource> = emptyList(),
    val leftOutDismissed: Boolean = false,
    val leftOutShown: Boolean = false,
) {
    val total: Int get() = files.size
    val processed: Int get() = files.count { it.isProcessed }
    val remaining: Int get() = total - processed
    val added: Int get() = files.count { it.state == ImportFileState.Added }
    val duplicates: Int get() = files.count { it.state == ImportFileState.Duplicate }
    val errors: Int get() = files.count { it.state is ImportFileState.Failed }

    /** The file being uploaded, if any. */
    val current: ImportFile? get() = files.firstOrNull { it.state == ImportFileState.Importing }

    /** The plan whose folders are being found or made, if any: no file uploads meanwhile. */
    val creating: FolderPlan? get() = plans.firstOrNull { it.state == FolderPlanState.Creating }

    /** Every file is processed: nothing queued, nothing in progress. */
    val isFinished: Boolean get() = remaining == 0

    /** The file to upload next: none while one is in progress or folders are being made, or once [stopped]. */
    val next: ImportFile?
        get() = if (stopped || current != null || creating != null) null else files.firstOrNull { it.state == ImportFileState.Queued }

    /** The panel's file rows: the file in progress first, then every duplicate and failure not dismissed. */
    val rows: List<ImportFile> get() = listOfNotNull(current) + files.filter { it.needsLook }

    /** Whether the left-out files' row is listed. */
    val showsLeftOut: Boolean get() = leftOut.isNotEmpty() && !leftOutDismissed

    /** How many rows need the user: duplicates and failures not dismissed, and the left-out files' row. */
    val needingLook: Int get() = files.count { it.needsLook } + if (showsLeftOut) 1 else 0

    /** [paths] queued after the files already there, numbered from [firstId], filed automatically. */
    fun adding(paths: List<String>, firstId: Long): ImportBatch =
        addingFiles(paths.map(::LocalImportSource), ImportTarget.Within(null), firstId)

    /** [sources] queued after the files already there, numbered from [firstId], all going to [target]. */
    fun addingFiles(sources: List<ImportSource>, target: ImportTarget, firstId: Long): ImportBatch {
        val last = origins.lastOrNull()
        val origins = if (last is ImportOrigin.Files) origins.dropLast(1) + ImportOrigin.Files(last.count + sources.size) else origins + ImportOrigin.Files(sources.size)
        return copy(
            files = files + sources.mapIndexed { i, source -> ImportFile(firstId + i, source, ImportFileState.Queued, target) },
            origins = origins,
        )
    }

    /**
     * The folder [name]'s [imported] files queued after those already there
     * (numbered from [firstId]), going where [option] says, and its
     * [leftOut] files added to the row of those left out. Keep its folders
     * adds a [FolderPlan] numbered [planId].
     */
    fun addingFolder(
        name: String,
        imported: List<ImportSource>,
        leftOut: List<ImportSource>,
        option: FolderImportOption,
        firstId: Long,
        planId: Long,
        appearance: FydeFolderAppearance? = null,
    ): ImportBatch {
        val plan = (option as? FolderImportOption.KeepFolders)?.let { keep ->
            val paths = imported.map { keptFolderPath(name, it) }
                .flatMap { path -> path.indices.map { path.subList(0, it + 1) } }
                .distinct()
                .sortedBy { it.size }
            FolderPlan(planId, keep.parentId, paths, appearance.takeIf { keep.parentId == null })
        }
        fun targetOf(source: ImportSource): ImportTarget = when (option) {
            is FolderImportOption.KeepFolders -> ImportTarget.Planned(planId, keptFolderPath(name, source))
            is FolderImportOption.Automatic -> ImportTarget.Within(option.withinFolderId)
            is FolderImportOption.OneFolder -> option.folderId?.let(ImportTarget::Into) ?: ImportTarget.Within(null)
        }
        return copy(
            files = files + imported.mapIndexed { i, source -> ImportFile(firstId + i, source, ImportFileState.Queued, targetOf(source)) },
            plans = plans + listOfNotNull(plan),
            origins = origins + ImportOrigin.Folder(name),
            leftOut = this.leftOut + leftOut,
            leftOutDismissed = leftOutDismissed && leftOut.isEmpty(),
        )
    }

    fun starting(id: Long): ImportBatch = update(id) { it.copy(state = ImportFileState.Importing) }

    fun finishing(id: Long, state: ImportFileState): ImportBatch = update(id) { it.copy(state = state) }

    fun plan(id: Long): FolderPlan? = plans.firstOrNull { it.id == id }

    fun planning(id: Long, state: FolderPlanState): ImportBatch =
        copy(plans = plans.map { if (it.id == id) it.copy(state = state) else it })

    /** Holds the files not started yet; the one in progress finishes. */
    fun stopping(): ImportBatch = copy(stopped = true)

    fun resuming(): ImportBatch = copy(stopped = false)

    /**
     * A failed file back in the queue, its row shown again once it's
     * processed; its plan, if its folders couldn't be made, is tried again.
     */
    fun retrying(id: Long): ImportBatch {
        val file = files.firstOrNull { it.id == id } ?: return this
        if (file.state !is ImportFileState.Failed) return this
        val planId = (file.target as? ImportTarget.Planned)?.planId
        val replanned = planId?.takeIf { plan(it)?.state is FolderPlanState.Failed }?.let { planning(it, FolderPlanState.Pending) } ?: this
        return replanned.update(id) { it.copy(state = ImportFileState.Queued, dismissed = false) }
    }

    fun dismissing(id: Long): ImportBatch = update(id) { it.copy(dismissed = true) }

    fun dismissingLeftOut(): ImportBatch = copy(leftOutDismissed = true, leftOutShown = false)

    fun showingLeftOut(shown: Boolean): ImportBatch = copy(leftOutShown = shown)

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

/** Where [ImportQueue]'s upload files one: [folderId] exactly, else guessed within [withinFolderId], else across the vault. */
data class UploadDestination(val folderId: String? = null, val withinFolderId: String? = null)

/**
 * Every import in progress: the files and folders picked through Import (or
 * the phone's "+", or dropped), uploaded one at a time through [upload]
 * ([FydeSdk.uploadDocument]: one `FydeClient`, so no concurrent calls into
 * it), as [batch] for the import panel. A Keep its folders import's folders
 * are found or made by [createFolders] before the first upload into them.
 * Owned by `App`, above every screen, with an app-lifetime [scope], so
 * imports go on (and the panel stays) while the user moves between the
 * vault, Sources and Settings. Provided to the shell as [LocalImportQueue].
 *
 * Files added while it runs join the same batch. When the last one is
 * processed with nothing left to look at, the batch closes itself and a
 * snackbar says how many were added; with duplicates, failures or files
 * left out, it stays until each is dismissed or the panel is closed.
 * [initial] is for screenshots: a batch shown as is, nothing uploaded until
 * a file is added.
 */
@Stable
class ImportQueue(
    private val scope: CoroutineScope,
    private val snackbarHostState: SnackbarHostState,
    private val upload: suspend (path: String, destination: UploadDestination) -> Result<String>,
    private val createFolders: suspend (FolderPlan) -> Result<Map<List<String>, String>> = { Result.success(emptyMap()) },
    initial: ImportBatch? = null,
    initialExpanded: Boolean = true,
) {
    /** The open batch, `null` while the panel is closed. */
    var batch by mutableStateOf(initial)
        private set

    /** Whether the panel is open, rather than reduced to its button. */
    var expanded by mutableStateOf(initialExpanded)

    private var nextId = (initial?.files?.maxOfOrNull { it.id } ?: -1) + 1
    private var nextPlanId = (initial?.plans?.maxOfOrNull { it.id } ?: -1) + 1
    private var worker: Job? = null

    /** Queues the files at [paths], filed automatically, and opens the panel. */
    fun add(paths: List<String>) = addFiles(paths.map(::LocalImportSource), ImportTarget.Within(null))

    /** Queues [sources], all going to [target], and opens the panel. */
    fun addFiles(sources: List<ImportSource>, target: ImportTarget) {
        if (sources.isEmpty()) return
        batch = (batch ?: ImportBatch()).addingFiles(sources, target, nextId)
        nextId += sources.size
        expanded = true
        run()
    }

    /** Queues the folder [name]'s [imported] files where [option] says, [leftOut] listed as such, and opens the panel. */
    fun addFolder(
        name: String,
        imported: List<ImportSource>,
        leftOut: List<ImportSource>,
        option: FolderImportOption,
        appearance: FydeFolderAppearance? = null,
    ) {
        if (imported.isEmpty()) return
        batch = (batch ?: ImportBatch()).addingFolder(name, imported, leftOut, option, nextId, nextPlanId, appearance)
        nextId += imported.size
        nextPlanId++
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
    fun dismiss(id: Long) = closeWhenDone(batch?.dismissing(id))

    /** Hides the row of the files left out. */
    fun dismissLeftOut() = closeWhenDone(batch?.dismissingLeftOut())

    /** Lists the files left out under their row, or hides them again. */
    fun showLeftOut(shown: Boolean) {
        batch = batch?.showingLeftOut(shown)
    }

    private fun closeWhenDone(next: ImportBatch?) {
        batch = next ?: return
        if (next.isFinished && next.needingLook == 0) close()
    }

    /** Closes the panel, dropping what isn't started (offered once nothing is in progress). */
    fun close() {
        batch?.files?.filter { it.state == ImportFileState.Queued }?.forEach { it.source.release() }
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
                val destination = when (val target = file.target) {
                    is ImportTarget.Within -> UploadDestination(withinFolderId = target.folderId)
                    is ImportTarget.Into -> UploadDestination(folderId = target.folderId)
                    is ImportTarget.Planned -> {
                        val plan = batch?.plan(target.planId) ?: break
                        when (val state = plan.state) {
                            is FolderPlanState.Ready ->
                                state.ids[target.path]?.let { UploadDestination(folderId = it) } ?: UploadDestination(withinFolderId = plan.parentId)
                            is FolderPlanState.Failed -> {
                                batch = batch?.finishing(file.id, ImportFileState.Failed(state.message, retryable = true))
                                continue
                            }
                            else -> {
                                makeFolders(plan)
                                continue
                            }
                        }
                    }
                }
                batch = batch?.starting(file.id)
                val result = try {
                    upload(file.source.open(), destination)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Result.failure(error)
                } finally {
                    file.source.release()
                }
                batch = batch?.finishing(file.id, importFileStateOf(result))
            }
            onIdle()
        }
    }

    private suspend fun makeFolders(plan: FolderPlan) {
        batch = batch?.planning(plan.id, FolderPlanState.Creating)
        val result = createFolders(plan)
        val state = result.fold(
            onSuccess = { FolderPlanState.Ready(it) },
            onFailure = { error ->
                if (error is CancellationException) throw error
                FolderPlanState.Failed(error.userMessage())
            },
        )
        batch = batch?.planning(plan.id, state)
    }

    // Not suspending: the snackbar gets its own coroutine, so the worker has
    // ended by the time files added meanwhile call run().
    private fun onIdle() {
        val done = batch ?: return
        if (!done.isFinished || done.needingLook > 0) return
        close()
        if (done.added > 0) {
            scope.launch { snackbarHostState.showSnackbar(getPluralString(Res.plurals.uploads_succeeded, done.added, done.added)) }
        }
    }
}

/** The app's [ImportQueue], for the shell's import panel; `null` outside a session. */
val LocalImportQueue = staticCompositionLocalOf<ImportQueue?> { null }
