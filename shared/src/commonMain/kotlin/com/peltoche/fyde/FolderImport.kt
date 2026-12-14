package com.peltoche.fyde

/**
 * Where a picked folder's files go (design proposal 002, the review's
 * "Where they go").
 */
sealed interface FolderImportOption {
    /**
     * Keep its folders: the picked folder made again in [parentId] (`null`:
     * the vault's top level), its subfolders below it. A folder already
     * there under the same name (ignoring case and accents) gets the files.
     */
    data class KeepFolders(val parentId: String?) : FolderImportOption

    /** Let Fyde file them: automatic filing, within [withinFolderId] when set. */
    data class Automatic(val withinFolderId: String?) : FolderImportOption

    /** All in one folder: [folderId], `null` until one is picked. */
    data class OneFolder(val folderId: String?) : FolderImportOption
}

/** What the review's folder picker is choosing, while it's open. */
enum class FolderImportPick { Parent, OneFolder }

/**
 * The folder review sheet's state (proposal 002), held by `App.kt`'s vault
 * container. [folder] is `null` while its files are listed. [destination] is
 * the open folder Import was started from (`null` from the home or À
 * classer): where Keep its folders starts and Let Fyde file them stays
 * within. [roomBytes] is what storage the user has left, `null` when unknown or
 * unlimited. [picking] opens the folder picker in its place.
 */
data class FolderImportReview(
    val folderName: String,
    val folder: PickedFolder? = null,
    val destination: String? = null,
    val includeSubfolders: Boolean = true,
    val option: FolderImportOption = FolderImportOption.KeepFolders(destination),
    val picking: FolderImportPick? = null,
    val roomBytes: Long? = null,
    /** The appearance Keep its folders gives the picked folder if it's made at the top level, as a new folder's sheet would. */
    val newAppearance: FydeFolderAppearance = randomNewAppearance(),
) {
    /** Whether Import can go: the folder listed, something to import, and a folder picked for All in one folder. */
    fun canImport(summary: FolderImportSummary?): Boolean {
        if (summary == null || summary.imported.isEmpty()) return false
        val option = option
        return option !is FolderImportOption.OneFolder || option.folderId != null
    }
}

/** One folder Keep its folders would fill: its [path] below the destination (the picked folder's name first). */
data class FolderImportNode(
    val path: List<String>,
    /** How many of the imported files sit directly in it. */
    val count: Int,
    /** The vault's folder of that name, when there's one: it gets the files rather than a new one. */
    val existingId: String?,
) {
    val name: String get() = path.last()
    val depth: Int get() = path.size - 1
}

/** A kind of file left out: its extension in capitals ("JPG"), or `null` for every other kind together. */
data class LeftOutKind(val extension: String?, val count: Int)

/** What a [FolderImportReview] would import, derived by [summarizeFolderImport]. */
data class FolderImportSummary(
    /** The files it would upload, in the order found. */
    val imported: List<ImportSource>,
    /** The files the SDK wouldn't take (see [FydeSdk.isSupportedDocument]). */
    val leftOut: List<ImportSource>,
    /** How many folders the picked one holds, at any depth, whether or not they're included. */
    val subfolderCount: Int,
    /** How many folders the imported files are spread across, the picked one included. */
    val folderCount: Int,
    val totalBytes: Long,
    /** The left-out files by kind: the [LEFT_OUT_KINDS] most common, then the rest as one. */
    val leftOutKinds: List<LeftOutKind>,
    /** Keep its folders' tree, depth first and by name: every folder holding an imported file, and those above it. */
    val tree: List<FolderImportNode>,
) {
    /** The tree's folders the preview shows ([TREE_DEPTH] levels), and how many deeper ones it doesn't. */
    val shownTree: List<FolderImportNode> get() = tree.filter { it.depth < TREE_DEPTH }
    val hiddenTreeCount: Int get() = tree.count { it.depth >= TREE_DEPTH }

    /** Whether the files are larger than what storage the user has left. */
    fun exceeds(roomBytes: Long?): Boolean = roomBytes != null && totalBytes > roomBytes

    companion object {
        const val LEFT_OUT_KINDS = 2
        const val TREE_DEPTH = 3
    }
}

/**
 * What [review] would import, `null` while its folder is listed: the files
 * in or (with [FolderImportReview.includeSubfolders]) below it, split by
 * [isSupported] into those imported and those left out, and the tree Keep
 * its folders would fill within [folders].
 */
fun summarizeFolderImport(
    review: FolderImportReview,
    folders: VaultFolders,
    isSupported: (name: String) -> Boolean,
): FolderImportSummary? {
    val folder = review.folder ?: return null
    val subfolders = folder.files.flatMap { file -> file.folderPath.indices.map { file.folderPath.subList(0, it + 1) } }.toSet()
    val included = folder.files.filter { review.includeSubfolders || it.folderPath.isEmpty() }
    val (imported, leftOut) = included.partition { isSupported(it.name) }
    val parentId = (review.option as? FolderImportOption.KeepFolders)?.parentId ?: review.destination
    return FolderImportSummary(
        imported = imported,
        leftOut = leftOut,
        subfolderCount = subfolders.size,
        folderCount = imported.map { it.folderPath }.toSet().size,
        totalBytes = imported.sumOf { it.size },
        leftOutKinds = leftOutKinds(leftOut),
        tree = folderTree(folder.name, imported, parentId, folders),
    )
}

/** Where a file of a Keep its folders import goes, below its destination: the picked folder's name, then its own folders. */
fun keptFolderPath(folderName: String, file: ImportSource): List<String> = listOf(folderName) + file.folderPath

private fun leftOutKinds(leftOut: List<ImportSource>): List<LeftOutKind> {
    val byExtension = leftOut.groupingBy { extensionOf(it.name) }.eachCount()
    val named = byExtension.filterKeys { it != null }.entries
        .sortedWith(compareByDescending<Map.Entry<String?, Int>> { it.value }.thenBy { it.key })
        .take(FolderImportSummary.LEFT_OUT_KINDS)
        .map { LeftOutKind(it.key, it.value) }
    val rest = leftOut.size - named.sumOf { it.count }
    return if (rest > 0) named + LeftOutKind(null, rest) else named
}

/** [name]'s extension in capitals, `null` without one. */
private fun extensionOf(name: String): String? =
    name.substringAfterLast('.', "").takeIf { it.isNotEmpty() && name.lastIndexOf('.') > 0 }?.uppercase()

private fun folderTree(folderName: String, imported: List<ImportSource>, parentId: String?, folders: VaultFolders): List<FolderImportNode> {
    val counts = imported.groupingBy { keptFolderPath(folderName, it) }.eachCount()
    val paths = counts.keys.flatMap { path -> path.indices.map { path.subList(0, it + 1) } }.toSet()
    val nodes = mutableListOf<FolderImportNode>()
    fun visit(path: List<String>, existingParent: String?, parentExists: Boolean) {
        val existing = if (parentExists) folders.childNamed(existingParent, path.last()) else null
        nodes += FolderImportNode(path, counts[path] ?: 0, existing?.id)
        paths.filter { it.size == path.size + 1 && it.subList(0, path.size) == path }
            .sortedBy { collationKey(it.last()) }
            .forEach { visit(it, existing?.id, existing != null) }
    }
    if (paths.isNotEmpty()) visit(listOf(folderName), parentId, parentExists = parentId == null || folders[parentId] != null)
    return nodes
}
