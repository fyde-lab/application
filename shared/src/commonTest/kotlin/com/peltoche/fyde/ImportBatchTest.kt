package com.peltoche.fyde

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImportBatchTest {
    private val failed = ImportFileState.Failed("Couldn't connect to the server.", retryable = true)

    private fun batchOf(vararg paths: String) = ImportBatch().adding(paths.toList(), firstId = 0)

    @Test
    fun filesAreQueuedInOrderAndNamedAfterTheirLastPathSegment() {
        val batch = batchOf("/home/me/Bill.pdf", "C:\\Users\\me\\Scan.pdf")
        assertEquals(listOf("Bill.pdf", "Scan.pdf"), batch.files.map { it.name })
        assertEquals(listOf(0L, 1L), batch.files.map { it.id })
        assertEquals(2, batch.remaining)
        assertEquals(0L, batch.next?.id)
    }

    @Test
    fun onlyOneFileIsUploadedAtATime() {
        val batch = batchOf("a.pdf", "b.pdf").starting(0)
        assertEquals(0L, batch.current?.id)
        assertNull(batch.next)
    }

    @Test
    fun countsEachOutcomeAndWhatsLeft() {
        val batch = batchOf("a.pdf", "b.pdf", "c.jpg", "d.pdf")
            .finishing(0, ImportFileState.Added)
            .finishing(1, ImportFileState.Duplicate)
            .finishing(2, failed)
            .starting(3)
        assertEquals(4, batch.total)
        assertEquals(3, batch.processed)
        assertEquals(1, batch.remaining)
        assertEquals(1, batch.added)
        assertEquals(1, batch.duplicates)
        assertEquals(1, batch.errors)
        assertEquals(false, batch.isFinished)
    }

    @Test
    fun rowsAreTheFileInProgressThenDuplicatesAndFailures() {
        val batch = batchOf("a.pdf", "b.pdf", "c.pdf", "d.pdf")
            .finishing(0, ImportFileState.Added)
            .finishing(1, failed)
            .finishing(2, ImportFileState.Duplicate)
            .starting(3)
        assertEquals(listOf(3L, 1L, 2L), batch.rows.map { it.id })
        assertEquals(2, batch.needingLook)
    }

    @Test
    fun aDismissedRowLeavesTheListButStillCounts() {
        val batch = batchOf("a.pdf").finishing(0, ImportFileState.Duplicate).dismissing(0)
        assertTrue(batch.rows.isEmpty())
        assertEquals(1, batch.duplicates)
    }

    @Test
    fun stoppingHoldsTheFilesNotStartedUntilResumed() {
        val stopped = batchOf("a.pdf", "b.pdf").starting(0).stopping().finishing(0, ImportFileState.Added)
        assertNull(stopped.next)
        assertEquals(1, stopped.remaining)
        assertEquals(1L, stopped.resuming().next?.id)
    }

    @Test
    fun retryingRequeuesAFailureAndShowsItsRowAgain() {
        val retried = batchOf("a.pdf").finishing(0, failed).dismissing(0).retrying(0)
        assertEquals(ImportFileState.Queued, retried.files.single().state)
        assertEquals(false, retried.files.single().dismissed)
        assertEquals(0L, retried.next?.id)
    }

    @Test
    fun onlyFailuresCanBeRetried() {
        val batch = batchOf("a.pdf").finishing(0, ImportFileState.Duplicate)
        assertEquals(ImportFileState.Duplicate, batch.retrying(0).files.single().state)
    }

    @Test
    fun filesAddedLaterJoinTheSameBatch() {
        val batch = batchOf("a.pdf").finishing(0, ImportFileState.Added).adding(listOf("b.pdf"), firstId = 1)
        assertEquals(2, batch.total)
        assertEquals(1, batch.processed)
        assertEquals(1L, batch.next?.id)
    }
}
