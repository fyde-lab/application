package com.peltoche.fyde

/**
 * Importing a sources file (proposal 001), as `App.kt` holds it: the file
 * picked, then each step of [SourcesImportScreen]. The SDK opens the file and
 * says what each account is ([FydeSdk.openSourcesFile]); the rules here only
 * decide what the review ticks and dims.
 */
data class SourcesImportFile(val path: String, val name: String)

/** The import's current step. */
sealed interface SourcesImportStep {
    /** Asking for [file]'s password; [failures] counts refused attempts, each emptying the field. */
    data class Unlock(
        val file: SourcesImportFile,
        val isOpening: Boolean = false,
        val error: String? = null,
        val failures: Int = 0,
    ) : SourcesImportStep

    /** The file's [accounts], those [ticked] (by index) to import. */
    data class Review(
        val file: SourcesImportFile,
        val accounts: List<FydeImportAccount>,
        val ticked: Set<Int>,
        val isImporting: Boolean = false,
        val error: String? = null,
    ) : SourcesImportStep

    /** The accounts imported, each with its outcome, and the question whether to fetch now. */
    data class Done(val rows: List<ImportedAccount>, val createdFolders: Int) : SourcesImportStep

    /** The imported accounts' first runs, side by side. */
    data class Fetching(val rows: List<ImportedAccount>) : SourcesImportStep
}

/**
 * The accounts imported without a password being connected one at a time
 * through [ConnectSourceScreen]: [queue] holds their indices into
 * [SourcesImportStep.Done.rows], [position] the one up.
 */
data class ImportConnect(
    val queue: List<Int>,
    val position: Int,
    val isSubmitting: Boolean = false,
    val error: String? = null,
)

/**
 * One ticked account and what importing did with it; [isRetrying] while
 * Retry runs it again. [connectedFolderId] is the folder it was connected
 * into through [ConnectSourceScreen] (where the file had no password), so
 * coming back to its form starts from there.
 */
data class ImportedAccount(
    val account: FydeImportAccount,
    val outcome: FydeImportOutcome,
    val isRetrying: Boolean = false,
    val connectedFolderId: String? = null,
) {
    val installationId: String? get() = (outcome as? FydeImportOutcome.Installed)?.installationId
}

/** Whether [FydeSdk.importSources] does anything for this account. */
internal val FydeImportAccount.isImportable: Boolean
    get() = status == FydeImportAccountStatus.READY || status == FydeImportAccountStatus.MISSING_PARAMETERS

/** Whether account [index] can be ticked: never one that can't be imported. */
internal fun canTickImport(accounts: List<FydeImportAccount>, index: Int): Boolean =
    accounts.getOrNull(index)?.isImportable == true

/** The review's first ticks: every importable account. */
internal fun initialImportTicks(accounts: List<FydeImportAccount>): Set<Int> =
    accounts.indices.filter { canTickImport(accounts, it) }.toSet()

/**
 * The folders importing [ticked] creates, each as its path from the top
 * (top-level first), in the file's order, once each: every level of an
 * account's folder past those the vault has, matched ignoring case as the
 * SDK does.
 */
internal fun foldersToCreate(accounts: List<FydeImportAccount>, ticked: Set<Int>): List<List<String>> {
    val created = LinkedHashMap<List<String>, List<String>>()
    accounts.forEachIndexed { index, account ->
        if (index !in ticked || !account.isImportable) return@forEachIndexed
        val folder = account.folder ?: return@forEachIndexed
        for (depth in folder.existingLevels until folder.path.size) {
            val path = folder.path.take(depth + 1)
            created.getOrPut(path.map { it.lowercase() }) { path }
        }
    }
    return created.values.toList()
}

/** Whether the file holds several accounts of [account]'s source, which is when rows name the account too. */
internal fun List<FydeImportAccount>.sharesSource(account: FydeImportAccount): Boolean =
    count { it.scriptId == account.scriptId } > 1

/** "Ameli · Marie" when [shared], else "Ameli". */
internal fun FydeImportAccount.displayName(shared: Boolean): String =
    if (shared) "$scriptName$ACCOUNT_SEPARATOR$label" else scriptName
