package com.peltoche.fyde

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SourcesImportTest {
    private val housing = FydeFolderAppearance(FydeFolderColor.TEAL, FydeFolderIcon.HOME)

    private fun account(
        scriptId: String,
        status: FydeImportAccountStatus = FydeImportAccountStatus.READY,
        folder: FydeImportFolder? = null,
    ) = FydeImportAccount(
        scriptId = scriptId,
        scriptName = scriptId,
        iconId = null,
        label = "Marie",
        identifier = "marie",
        parameters = emptyMap(),
        folder = folder,
        status = status,
    )

    private fun folder(vararg path: String, existing: Int = 0) = FydeImportFolder(path.toList(), housing, existing)

    private val freePlan = SourceQuota(planId = "free", active = 0, max = 2)

    @Test
    fun initialTicksFillThePlanInTheFilesOrderCountingSourcesNotAccounts() {
        val accounts = listOf(
            account("ameli"),
            account("ameli"),
            account("edf"),
            account("free"),
            account("impots"),
        )

        assertEquals(setOf(0, 1, 2), initialImportTicks(accounts, freePlan))
    }

    @Test
    fun accountsThatCannotBeImportedAreNeverTicked() {
        val accounts = listOf(
            account("ameli", FydeImportAccountStatus.ALREADY_INSTALLED),
            account("edf", FydeImportAccountStatus.NO_LONGER_OFFERED),
            account("free", FydeImportAccountStatus.MISSING_PARAMETERS),
        )

        assertEquals(setOf(2), initialImportTicks(accounts, quota = null))
        assertFalse(canTickImport(accounts, emptySet(), 0, quota = null))
    }

    @Test
    fun atTheLimitOnlyAnotherAccountOfATickedSourceCanBeTicked() {
        val accounts = listOf(account("ameli"), account("edf"), account("free"), account("ameli"))
        val ticked = setOf(0, 1)

        assertFalse(canTickImport(accounts, ticked, 2, freePlan))
        assertTrue(canTickImport(accounts, ticked, 3, freePlan))
        assertTrue(canTickImport(accounts, ticked, 0, freePlan), "a ticked account can always be unticked")
    }

    @Test
    fun aSourceAlreadyEnabledTakesNoSlot() {
        val accounts = listOf(account("ameli"), account("edf"))
        val quota = SourceQuota(planId = "free", active = 1, max = 2)

        assertEquals(setOf(0, 1), initialImportTicks(accounts, quota, enabledScriptIds = setOf("ameli")))
        assertEquals(1, importSlotsTaken(accounts, setOf(0, 1), enabledScriptIds = setOf("ameli")))
    }

    @Test
    fun foldersToCreateListEachMissingLevelOnceIgnoringCase() {
        val accounts = listOf(
            account("ameli", folder = folder("Health", "Marie")),
            account("ameli", folder = folder("health", "Pierre")),
            account("edf", folder = folder("Housing", "Country house", existing = 1)),
            account("impots", folder = folder("Taxes", existing = 1)),
            account("free", folder = folder("Phone")),
        )

        assertEquals(
            listOf(
                listOf("Health"),
                listOf("Health", "Marie"),
                listOf("health", "Pierre"),
                listOf("Housing", "Country house"),
            ),
            foldersToCreate(accounts, ticked = setOf(0, 1, 2, 3)),
        )
    }

    @Test
    fun anImportFileIsNamedAfterItsLastPathSegment() {
        assertEquals("fyde-sources-2026-12-04.fydesources", importFileAt("/tmp/picked/fyde-sources-2026-12-04.fydesources").name)
        assertEquals("export.fydesources", importFileAt("C:\\Users\\marie\\export.fydesources").name)
    }
}
