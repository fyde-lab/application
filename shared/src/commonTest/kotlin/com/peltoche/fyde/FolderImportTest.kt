package com.peltoche.fyde

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FolderImportTest {
    private val isPdf: (String) -> Boolean = { it.endsWith(".pdf", ignoreCase = true) }

    private fun file(path: String, size: Long = 10): ImportSource {
        val parts = path.split('/')
        return LocalImportSource("/disk/$path", parts.dropLast(1), size, parts.last())
    }

    private fun folderOf(vararg paths: String) = pickedFolderOf("Housing", paths.map { file(it) })

    private fun folder(id: String, name: String, parentId: String? = null) = FydeFolder(id = id, parentId = parentId, name = name, appearance = null)

    private val vault = VaultFolders(listOf(folder("housing", "Housing"), folder("energy", "Énergie", parentId = "housing")))

    private fun summary(review: FolderImportReview, folders: VaultFolders = VaultFolders()) =
        summarizeFolderImport(review, folders, isPdf)!!

    @Test
    fun hiddenAndSystemFilesAreDroppedAsTheFolderIsBuilt() {
        val picked = folderOf("bill.pdf", ".DS_Store", "Thumbs.db", ".git/config.pdf", "Energy/._bill.pdf", "Energy/edf.pdf")
        assertEquals(listOf("bill.pdf", "edf.pdf"), picked.files.map { it.name })
    }

    @Test
    fun nothingIsSummarizedWhileTheFolderIsListed() {
        assertNull(summarizeFolderImport(FolderImportReview("Housing"), VaultFolders(), isPdf))
    }

    @Test
    fun splitsWhatTheSdkTakesFromWhatItLeavesOut() {
        val result = summary(FolderImportReview("Housing", folderOf("a.pdf", "b.PDF", "c.jpg", "d.jpg", "e.docx", "f", "g.txt")))
        assertEquals(listOf("a.pdf", "b.PDF"), result.imported.map { it.name })
        assertEquals(5, result.leftOut.size)
        assertEquals(20, result.totalBytes)
        // The two most common kinds by name, then the rest (no extension included) as one.
        assertEquals(listOf(LeftOutKind("JPG", 2), LeftOutKind("DOCX", 1), LeftOutKind(null, 2)), result.leftOutKinds)
    }

    @Test
    fun subfoldersCanBeLeftOutOfTheImport() {
        val picked = folderOf("a.pdf", "Energy/b.pdf", "Energy/2025/c.pdf", "Insurance/d.jpg")
        val all = summary(FolderImportReview("Housing", picked))
        assertEquals(3, all.subfolderCount)
        assertEquals(3, all.imported.size)
        assertEquals(3, all.folderCount)
        val top = summary(FolderImportReview("Housing", picked, includeSubfolders = false))
        assertEquals(listOf("a.pdf"), top.imported.map { it.name })
        assertTrue(top.leftOut.isEmpty())
        assertEquals(3, top.subfolderCount)
    }

    @Test
    fun theTreeFillsFoldersOfTheSameNameAndMarksTheRestNew() {
        val picked = folderOf("rent.pdf", "energie/edf.pdf", "Insurance/policy.pdf", "Insurance/photo.jpg")
        val tree = summary(FolderImportReview("Housing", picked, option = FolderImportOption.KeepFolders(null)), vault).tree
        assertEquals(listOf(listOf("Housing"), listOf("Housing", "energie"), listOf("Housing", "Insurance")), tree.map { it.path })
        assertEquals(listOf("housing", "energy", null), tree.map { it.existingId })
        assertEquals(listOf(1, 1, 1), tree.map { it.count })
    }

    @Test
    fun aFolderOnlyHoldingSubfoldersIsStillInTheTree() {
        val tree = summary(FolderImportReview("Housing", folderOf("2024/Q1/a.pdf"))).tree
        assertEquals(listOf(listOf("Housing"), listOf("Housing", "2024"), listOf("Housing", "2024", "Q1")), tree.map { it.path })
        assertEquals(listOf(0, 0, 1), tree.map { it.count })
    }

    @Test
    fun belowANewFolderNothingExistsYet() {
        // "Energy" exists below Housing, but Keep its folders makes Housing again inside Work.
        val folders = VaultFolders(vault.all + folder("work", "Work"))
        val tree = summary(FolderImportReview("Housing", folderOf("Énergie/edf.pdf"), option = FolderImportOption.KeepFolders("work")), folders).tree
        assertEquals(listOf(null, null), tree.map { it.existingId })
    }

    @Test
    fun thePreviewShowsThreeLevelsAndCountsTheRest() {
        val result = summary(FolderImportReview("Housing", folderOf("a/b/c/d.pdf", "a/b/c/e/f.pdf")))
        assertEquals(3, result.shownTree.size)
        assertEquals(2, result.hiddenTreeCount)
    }

    @Test
    fun importNeedsSomethingToImportAndForOneFolderAFolder() {
        val picked = folderOf("a.pdf")
        val review = FolderImportReview("Housing", picked)
        assertTrue(review.canImport(summary(review)))
        assertFalse(review.canImport(null))
        val photos = FolderImportReview("Housing", folderOf("a.jpg"))
        assertFalse(photos.canImport(summary(photos)))
        val unpicked = review.copy(option = FolderImportOption.OneFolder(null))
        assertFalse(unpicked.canImport(summary(unpicked)))
        val picked2 = review.copy(option = FolderImportOption.OneFolder("housing"))
        assertTrue(picked2.canImport(summary(picked2)))
    }

    @Test
    fun aFolderPageIsWhereKeepingAndFilingStart() {
        val review = FolderImportReview("Housing", folderOf("a.pdf"), destination = "housing")
        assertEquals(FolderImportOption.KeepFolders("housing"), review.option)
    }

    @Test
    fun warnsOnlyAboveThePlansRoom() {
        val result = summary(FolderImportReview("Housing", folderOf("a.pdf", "b.pdf")))
        assertTrue(result.exceeds(roomBytes = 19))
        assertFalse(result.exceeds(roomBytes = 20))
        assertFalse(result.exceeds(roomBytes = null))
    }

    @Test
    fun keepingFoldersPlansEachFolderParentsFirstAndTargetsEachFile() {
        val imported = listOf(file("Energy/2025/a.pdf"), file("b.pdf"), file("Energy/c.pdf"))
        val batch = ImportBatch().addingFolder("Housing", imported, emptyList(), FolderImportOption.KeepFolders("home"), firstId = 0, planId = 7)
        val plan = batch.plans.single()
        assertEquals("home", plan.parentId)
        assertEquals(listOf(listOf("Housing"), listOf("Housing", "Energy"), listOf("Housing", "Energy", "2025")), plan.paths)
        assertEquals(
            listOf(listOf("Housing", "Energy", "2025"), listOf("Housing"), listOf("Housing", "Energy")),
            batch.files.map { (it.target as ImportTarget.Planned).path },
        )
        assertEquals(listOf(ImportOrigin.Folder("Housing")), batch.origins)
    }

    @Test
    fun filingOptionsTargetEachFileWithoutAPlan() {
        val imported = listOf(file("a.pdf"))
        val automatic = ImportBatch().addingFolder("Housing", imported, emptyList(), FolderImportOption.Automatic("housing"), 0, 0)
        assertEquals(ImportTarget.Within("housing"), automatic.files.single().target)
        assertTrue(automatic.plans.isEmpty())
        val one = ImportBatch().addingFolder("Housing", imported, emptyList(), FolderImportOption.OneFolder("energy"), 0, 0)
        assertEquals(ImportTarget.Into("energy"), one.files.single().target)
    }

    @Test
    fun noFileUploadsWhileAPlansFoldersAreMade() {
        val batch = ImportBatch()
            .addingFolder("Housing", listOf(file("a.pdf")), emptyList(), FolderImportOption.KeepFolders(null), 0, 0)
            .planning(0, FolderPlanState.Creating)
        assertNull(batch.next)
        assertEquals(0L, batch.creating?.id)
    }

    @Test
    fun retryingAFileWhoseFoldersFailedTriesThemAgain() {
        val batch = ImportBatch()
            .addingFolder("Housing", listOf(file("a.pdf")), emptyList(), FolderImportOption.KeepFolders(null), 0, 0)
            .planning(0, FolderPlanState.Failed("Name taken"))
            .finishing(0, ImportFileState.Failed("Name taken", retryable = true))
            .retrying(0)
        assertEquals(FolderPlanState.Pending, batch.plans.single().state)
        assertEquals(ImportFileState.Queued, batch.files.single().state)
    }

    @Test
    fun leftOutFilesAreOneRowThatKeepsTheBatchOpenUntilDismissed() {
        val batch = ImportBatch()
            .addingFolder("Housing", listOf(file("a.pdf")), listOf(file("b.jpg"), file("c.jpg")), FolderImportOption.Automatic(null), 0, 0)
            .finishing(0, ImportFileState.Added)
        assertTrue(batch.isFinished)
        assertTrue(batch.showsLeftOut)
        assertEquals(1, batch.needingLook)
        val dismissed = batch.dismissingLeftOut()
        assertEquals(0, dismissed.needingLook)
        assertEquals(2, dismissed.leftOut.size)
    }

    @Test
    fun originsCountLooseFilesTogetherAndEachFolder() {
        val batch = ImportBatch()
            .addingFiles(listOf(file("a.pdf")), ImportTarget.Within(null), 0)
            .addingFiles(listOf(file("b.pdf"), file("c.pdf")), ImportTarget.Within(null), 1)
            .addingFolder("Housing", listOf(file("d.pdf")), emptyList(), FolderImportOption.Automatic(null), 3, 0)
        assertEquals(listOf(ImportOrigin.Files(3), ImportOrigin.Folder("Housing")), batch.origins)
    }

    @Test
    fun childNamedIgnoresCaseAndAccents() {
        assertEquals("energy", vault.childNamed("housing", "ENERGIE")?.id)
        assertNull(vault.childNamed(null, "Energie"))
    }
}
