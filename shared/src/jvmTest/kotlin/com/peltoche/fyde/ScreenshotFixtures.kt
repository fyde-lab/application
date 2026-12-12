package com.peltoche.fyde

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.peltoche.fyde.theme.AppColors
import com.peltoche.fyde.theme.AppSpacing
import java.io.ByteArrayOutputStream
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts

/**
 * The screens [ScreenshotsJvmTest] renders, each in a fixed state from fake data,
 * written in English like the UI they're rendered in. Also the source of
 * `design/current/screens/`: a new screen or state belongs here.
 */
internal object ScreenshotFixtures {

    // 2026-03-14T10:00:00Z and earlier: fixed, so dates render the same on every run.
    private const val T0 = 1_773_482_400L
    private const val DAY = 86_400L

    private val edf = script("edf", "EDF", "Electricity bills", listOf("edf.fr"))
    private val ameli = script("ameli", "Ameli", "Health refunds", listOf("ameli.fr"))
    private val impots = script("impots", "Impôts", "Tax notices", listOf("impots.gouv.fr"))
    private val free = script("free", "Free", "Internet and mobile bills", listOf("free.fr"))
    private val scripts = listOf(ameli, edf, free, impots)

    private val housingFolder = folder("housing", "Housing", FydeFolderAppearance(FydeFolderColor.SAND, FydeFolderIcon.HOME))
    private val folders = VaultFolders(
        listOf(
            housingFolder,
            folder("energy", "Energy", parentId = "housing"),
            folder("water", "Water", parentId = "housing"),
            folder("rent", "Rent", parentId = "housing"),
            folder("health", "Health", FydeFolderAppearance(FydeFolderColor.ROSE, FydeFolderIcon.HEART)),
            folder("health_insurance", "Health insurance", parentId = "health"),
            folder("work", "Work", FydeFolderAppearance(FydeFolderColor.TEAL, FydeFolderIcon.BRIEFCASE)),
            folder("payslips", "Payslips", parentId = "work"),
            folder("taxes", "Taxes", FydeFolderAppearance(FydeFolderColor.BRICK, FydeFolderIcon.LANDMARK)),
            folder("pets", "Pets", FydeFolderAppearance(FydeFolderColor.RUST, FydeFolderIcon.PAW)),
            folder("income_tax", "Income tax", parentId = "taxes"),
        ),
    )

    private val invoice = document(
        "d1", "EDF bill March 2026", "energy", FydeDocumentType.INVOICE, T0,
        mapOf("issuer" to FydeAttribute.Text("EDF"), "total_amount" to FydeAttribute.Amount(8_423, "EUR")),
    )
    private val water = document("d2", "Water bill February", "water", FydeDocumentType.INVOICE, T0 - 20 * DAY)
    private val payslip = document("d3", "Payslip February 2026", "payslips", FydeDocumentType.PAYSLIP, T0 - 12 * DAY)
    private val refund = document("d4", "Refund statement", "health_insurance", FydeDocumentType.REIMBURSEMENT_STATEMENT, T0 - 3 * DAY)
    private val tax = document("d5", "Tax notice 2025", "income_tax", FydeDocumentType.TAX_NOTICE, T0 - 200 * DAY)
    private val rent = document("d6", "Rent receipt January", "rent", FydeDocumentType.RECEIPT, T0 - 60 * DAY)
    private val unfiled = document("d7", "Scan 2026-03-02", null, null, T0 - DAY)
    private val housing = listOf(invoice, water, rent)

    // The invoice's similar documents (V6c, V16, D11), most similar first.
    private val invoiceCopy = document("d8", "EDF bill March 2026 (2)", null, FydeDocumentType.INVOICE, T0 - DAY)
    private val invoiceFebruary = document(
        "d9", "EDF bill February 2026", "energy", FydeDocumentType.INVOICE, T0 - 28 * DAY,
        mapOf("issuer" to FydeAttribute.Text("EDF"), "total_amount" to FydeAttribute.Amount(7_963, "EUR")),
    )
    private val invoiceJanuary = document("d10", "EDF bill January 2026", "energy", FydeDocumentType.INVOICE, T0 - 59 * DAY)
    private val schedule = document("d11", "EDF payment schedule 2026-2027", "energy", FydeDocumentType.STATEMENT, T0 - 70 * DAY)
    private val similarToInvoice = listOf(
        FydeSimilarDocument(invoiceCopy, 0.995f),
        FydeSimilarDocument(invoiceFebruary, 0.96f),
        FydeSimilarDocument(invoiceJanuary, 0.93f),
        FydeSimilarDocument(schedule, 0.62f),
        FydeSimilarDocument(water, 0.41f),
    )
    private val invoiceSimilar = VaultSimilarContents("d1", similarToInvoice)

    // What the SDK answers the similar page at a minimum match of [min] %.
    private fun similarAt(min: Int) =
        VaultSimilarContents("d1", similarToInvoice.filter { similarityPercent(it.confidence) >= min }, min)

    // V16 as it opens: at 85%, every listed document ticked.
    private val ticked = listOf(invoiceCopy, invoiceFebruary, invoiceJanuary)
    private val similarPage = VaultPage.Similar(invoice, origin = VaultPage.Folder("housing"), ticked = ticked.mapTo(mutableSetOf()) { it.id })

    private val sessions = listOf(
        FydeOpenSession("s1", "Pierre's MacBook Pro", T0 - 40 * DAY, isCurrent = true),
        FydeOpenSession("s2", "Pixel 9", T0 - 10 * DAY),
    )
    private val usage = FydePlanUsage(
        planId = "free",
        maxScripts = 3,
        maxSessions = 3,
        maxSize = 1_073_741_824,
        enabledScripts = 2,
        openSessions = 2,
        totalSize = 314_572_800,
    )
    private val summary = SidebarSummary(
        total = 42,
        folders = folders,
        folderCounts = mapOf(
            "housing" to 18, "energy" to 8, "water" to 4, "rent" to 6,
            "health" to 9, "health_insurance" to 9,
            "work" to 12, "payslips" to 12,
            "taxes" to 3, "income_tax" to 3,
        ),
        unfiled = 1,
        sourceCount = 2,
        deviceCount = 2,
    )
    private val navigation = TopLevelNavigation(
        summary = summary,
        onOpenVault = {},
        onOpenFolder = {},
        onOpenScripts = {},
        onOpenSettings = {},
        onNewFolder = {},
    )
    private val home = VaultHome(
        folders = listOf(
            VaultFolderSummary(null, 1, unfiled),
            VaultFolderSummary(folders["pets"], 0),
            VaultFolderSummary(folders["taxes"], 3, tax),
            VaultFolderSummary(housingFolder, 18, invoice),
            VaultFolderSummary(folders["health"], 9, refund),
            VaultFolderSummary(folders["work"], 12, payslip),
        ),
        latest = listOf(unfiled, invoice, refund, payslip, water),
        counts = mapOf("housing" to 18L, "energy" to 8L, "water" to 4L, "rent" to 6L),
    )
    private val housingPage = VaultPage.Folder("housing")
    private val housingContents = VaultFolderContents(
        page = housingPage,
        subfolders = listOf(
            VaultFolderSummary(folders["water"], 4),
            VaultFolderSummary(folders["energy"], 8),
            VaultFolderSummary(folders["rent"], 6),
        ),
        count = 18,
        options = VaultFilterOptions(years = listOf(YearFilter.In(2026), YearFilter.In(2025))),
        documents = housing,
    )
    private val searchQuery = VaultQuery(text = "bill")
    private val searchContents = VaultSearchContents(
        query = searchQuery,
        options = VaultFilterOptions(
            folders = listOf(FydeFacetCount(FydeFolderFilter.Within("housing"), 3)),
            types = listOf(FydeFacetCount(FydeDocumentType.INVOICE, 3)),
        ),
        documents = housing,
    )
    private val vaultLoaded = VaultUiState.Loaded(
        folders = folders,
        home = home,
        folder = housingContents,
        search = searchContents,
        documentSimilar = invoiceSimilar,
        similar = similarAt(SIMILAR_DEFAULT_MATCH),
        deviceCount = 2,
    )
    private val unsupported = ImportFileState.Failed("This file type isn't supported. Only PDF files can be added.", retryable = false)
    private val importRunning = ImportBatch(
        listOf(
            importFile(0, "Payslip_January.pdf", ImportFileState.Added),
            importFile(1, "Rent_receipt_February.pdf", ImportFileState.Added),
            importFile(2, "Water_bill_January.pdf", ImportFileState.Added),
            importFile(3, "IMG_4087.jpg", unsupported),
            importFile(4, "EDF_bill_March_2026.pdf", ImportFileState.Duplicate),
            importFile(5, "Lease_scan_p2.pdf", ImportFileState.Importing),
            importFile(6, "Tax_notice_2025.pdf", ImportFileState.Queued),
            importFile(7, "Insurance_certificate.pdf", ImportFileState.Queued),
        ),
    )
    private val importDone = ImportBatch(
        listOf(
            importFile(0, "Payslip_January.pdf", ImportFileState.Added),
            importFile(1, "Rent_receipt_February.pdf", ImportFileState.Added),
            importFile(2, "Lease_scan_p2.pdf", ImportFileState.Added),
            importFile(3, "Insurance_certificate.pdf", ImportFileState.Added),
            importFile(4, "IMG_4087.jpg", unsupported),
            importFile(5, "Payslip_February.pdf", ImportFileState.Failed("Couldn't connect to the server. Check your internet connection.", retryable = true)),
            importFile(6, "EDF_bill_March_2026.pdf", ImportFileState.Duplicate),
            importFile(7, "Water_bill_February.pdf", ImportFileState.Duplicate),
        ),
    )
    /** A "Housing" folder on disk: PDFs at its top, in Energy/ and Insurance/, and the photos and documents an import leaves out. */
    private val housingOnDisk: PickedFolder by lazy {
        fun file(name: String, vararg folders: String, size: Long = 1_450_000) =
            LocalImportSource("/home/pierre/Documents/Housing/${(folders.toList() + name).joinToString("/")}", folders.toList(), size)
        val files = List(6) { file("Rent_receipt_2025_${it + 1}.pdf") } +
            List(14) { file("EDF_2025_${(it % 12 + 1).toString().padStart(2, '0')}${if (it >= 12) "_b" else ""}.pdf", "Energy") } +
            List(9) { file("Home_policy_${2017 + it}.pdf", "Insurance") } +
            List(8) { file("IMG_${4080 + it}.jpg", "Insurance") } +
            listOf(file("Inventory.docx"), file("Notes.txt"), file("Floor_plan.odg"))
        pickedFolderOf("Housing", files)
    }
    private val isPdf: (String) -> Boolean = { it.endsWith(".pdf", ignoreCase = true) }
    private val folderReview = FolderImportReview(
        folderName = "Housing",
        folder = housingOnDisk,
        newAppearance = FydeFolderAppearance(FydeFolderColor.SAND, FydeFolderIcon.FOLDER),
    )
    private val importFolderRunning: ImportBatch by lazy {
        val pdfs = housingOnDisk.files.filter { isPdf(it.name) }
        val leftOut = housingOnDisk.files.filterNot { isPdf(it.name) }
        // 29 PDFs: 15 added, one failed, one in progress (Energy's), one of Insurance's a duplicate, the rest queued.
        fun stateAt(i: Int): ImportFileState = when {
            i < 15 -> ImportFileState.Added
            i == 15 -> ImportFileState.Failed("Couldn't connect to the server. Check your internet connection.", retryable = true)
            i == 16 -> ImportFileState.Importing
            i == 20 -> ImportFileState.Duplicate
            else -> ImportFileState.Queued
        }
        val queued = ImportBatch().addingFolder("Housing", pdfs, leftOut, FolderImportOption.KeepFolders(null), firstId = 0, planId = 0)
        queued.copy(
            files = queued.files.mapIndexed { i, file -> file.copy(state = stateAt(i)) },
            plans = queued.plans.map { it.copy(state = FolderPlanState.Ready(emptyMap())) },
        )
    }
    private val creationSources = listOf(
        VaultSource("EDF", VaultSourceState.Connected),
        VaultSource("Ameli", VaultSourceState.Current),
        VaultSource("Impôts", VaultSourceState.Next),
    )
    // Ameli with two accounts (design-system.md § Accounts of a source).
    private val sourcesTab = SourcesTabUiState.Loaded(
        scripts = scripts,
        installations = listOf(
            FydeInstallation("edf-1", edf.id, "pierre@example.com", mapOf("username" to FydeScriptParameterValue.Text("pierre@example.com")), folderId = "energy"),
            FydeInstallation("ameli-pierre", ameli.id, "Pierre", emptyMap(), folderId = "health"),
            FydeInstallation("ameli-marie", ameli.id, "Marie", emptyMap()),
        ),
        quota = SourceQuota("free", 2, 3),
        folders = folders,
    )
    private val statuses = mapOf(
        "edf-1" to SourceFetchStatus.Succeeded(found = 12),
        "ameli-pierre" to SourceFetchStatus.Running(FydeScraperStep.DOWNLOADING_DOCUMENTS, FydeScraperProgress.Update(3, 10), 3),
        "ameli-marie" to SourceFetchStatus.Succeeded(found = 17),
    )

    val screens: List<Pair<String, @Composable () -> Unit>> = listOf(
        shot("welcome") { WelcomeScreen(serverName = "doc.halium.fr", onCreateVault = {}, onOpenVault = {}) },
        shot("welcome-deleted") {
            WelcomeScreen(serverName = "doc.halium.fr", onCreateVault = {}, onOpenVault = {}, accountDeleted = true)
        },
        shot("login") { LoginScreen(onLogIn = { _, _ -> }, onNavigateToRegister = {}, onBack = {}) },
        shot("login-error") {
            LoginScreen(
                onLogIn = { _, _ -> },
                onNavigateToRegister = {},
                onBack = {},
                noticeMessage = "Your session has expired.",
                errorMessage = "Incorrect username or password.",
            )
        },
        shot("register") { RegisterScreen(onRegister = { _, _ -> }, onNavigateToLogin = {}, onBack = {}) },
        shot("register-error") { RegisterScreen(onRegister = { _, _ -> }, onNavigateToLogin = {}, onBack = {}, errorMessage = "This username is already taken.") },
        shot("onboarding-sources") {
            SourcesScreen(
                state = SourcesUiState.Loaded(scripts, SourceQuota("free", 0, 3)),
                selected = setOf(edf.id),
                onToggle = {},
                query = "",
                onQueryChange = {},
                onConnect = {},
                onSkip = {},
                onImportFile = {},
            )
        },
        shot("onboarding-import-unlock") { sourcesImport(SourcesImportStep.Unlock(importFile)) },
        shot("onboarding-import-unlock-error") {
            sourcesImport(SourcesImportStep.Unlock(importFile, error = "This password doesn’t open this file. Check it, or ask whoever exported it.", failures = 1))
        },
        shot("onboarding-import-review") {
            sourcesImport(SourcesImportStep.Review(importFile, importAccounts, initialImportTicks(importAccounts, SourceQuota("free", 0, 3))))
        },
        shot("onboarding-import-done") { sourcesImport(SourcesImportStep.Done(importedRows, createdFolders = 5)) },
        shot("onboarding-import-fetching") { sourcesImport(SourcesImportStep.Fetching(importedRows)) },
        shot("onboarding-sources-loading") {
            SourcesScreen(state = SourcesUiState.Loading, selected = emptySet(), onToggle = {}, query = "", onQueryChange = {}, onConnect = {}, onSkip = {})
        },
        shot("connect-source") { connectSource(folders) },
        // S3c / DO7b: a new vault has no folder yet; DO7i over it.
        shot("connect-source-empty-vault") { connectSource(VaultFolders()) },
        shot("connect-source-folder-new") {
            connectSource(VaultFolders())
            CompositionLocalProvider(LocalVaultFolders provides VaultFolders()) {
                SourceFolderSheets(
                    sheet = SourceFolderSheet.Create(parentId = null, fromPicker = false),
                    onSheetChange = {},
                    accountName = ameli.name,
                    sourceName = ameli.name,
                    current = null,
                    onChoose = {},
                    createFolder = { _, _ -> FolderCreation.Refused("") },
                )
            }
        },
        shot("source-fetching") {
            SourceFetchingScreen(
                script = ameli,
                position = 2,
                count = 3,
                sources = creationSources,
                status = statuses.getValue("ameli-pierre"),
                isLast = false,
                isWaiting = false,
                onWait = {},
                onRetry = {},
                onNext = {},
            )
        },
        shot("source-fetching-failed") {
            SourceFetchingScreen(
                script = ameli,
                position = 2,
                count = 3,
                sources = creationSources,
                status = SourceFetchStatus.Failed("The site isn't responding.", FydeScraperStep.LOGGING_IN, null),
                isLast = true,
                isWaiting = false,
                onWait = {},
                onRetry = {},
                onNext = {},
            )
        },
        shot("session-limit") { SessionLimitScreen(maxSessions = 2, sessions = sessions.map { it.copy(isCurrent = false) }, onReplace = {}, onCancel = {}) },
        shot("opening") { OpeningScreen(progress = FydeSyncProgress(consumed = 142, total = 214, caughtUp = false), onBrowse = {}) },
        shot("opening-uncounted") { OpeningScreen(progress = FydeSyncProgress(consumed = 12, total = null, caughtUp = false), onBrowse = {}) },
        shot("opening-done") { OpeningScreen(progress = FydeSyncProgress(consumed = 214, total = 214, caughtUp = true), onBrowse = {}) },
        shot("insecure-storage") { InsecureStorageSheet(isRegistration = true, onContinue = {}, onRetry = {}, onDismiss = {}) },
        shot("already-running") { AlreadyRunningScreen(message = "Fyde is already open on this device.", onRetry = {}) },
        shot("vault-loading") { vault(VaultUiState.Loaded(deviceCount = 2), VaultFocus()) },
        shot("vault-home") { vault(vaultLoaded, VaultFocus()) },
        shot("vault-folder") { vault(vaultLoaded, VaultFocus(page = housingPage)) },
        shot("vault-folder-loading") { vault(VaultUiState.Loaded(folders = folders, home = home), VaultFocus(page = housingPage)) },
        shot("vault-folder-actions") { vault(vaultLoaded.copy(folderSheet = FolderSheetState(FolderSheet.Actions("housing"))), VaultFocus(page = housingPage)) },
        shot("vault-folder-new") { vault(vaultLoaded.copy(folderSheet = FolderSheetState(FolderSheet.Create(null))), VaultFocus()) },
        shot("vault-subfolder-edit") { vault(vaultLoaded.copy(folderSheet = FolderSheetState(FolderSheet.Edit("energy"))), VaultFocus(page = housingPage)) },
        shot("vault-folder-move") { vault(vaultLoaded.copy(folderSheet = FolderSheetState(FolderSheet.Move("energy"))), VaultFocus(page = housingPage)) },
        shot("vault-folder-delete") { vault(vaultLoaded.copy(folderSheet = FolderSheetState(FolderSheet.Delete("housing"))), VaultFocus(page = housingPage)) },
        shot("vault-document-move") { vault(vaultLoaded.copy(documentMove = DocumentMove(invoice)), VaultFocus(page = housingPage, document = invoice)) },
        shot("vault-search") { vault(vaultLoaded, VaultFocus(page = VaultPage.Search(searchQuery, VaultPage.Home))) },
        shot("vault-document") { vault(vaultLoaded, VaultFocus(page = housingPage, document = invoice)) },
        shot("vault-document-delete") {
            vault(vaultLoaded.copy(deletion = DocumentDeletion(invoice)), VaultFocus(page = housingPage, document = invoice))
        },
        shot("vault-document-delete-failed") {
            vault(
                vaultLoaded.copy(deletion = DocumentDeletion(invoice, error = "Deleting documents isn't available yet.")),
                VaultFocus(page = housingPage, document = invoice),
            )
        },
        shot("vault-similar") { vault(vaultLoaded, VaultFocus(page = similarPage)) },
        shot("vault-similar-loading") { vault(vaultLoaded.copy(similar = null), VaultFocus(page = similarPage.copy(ticked = emptySet()))) },
        shot("vault-similar-raised") {
            vault(vaultLoaded.copy(similar = similarAt(95)), VaultFocus(page = similarPage.copy(minMatch = 95, ticked = setOf("d8", "d9"))))
        },
        shot("vault-similar-unticked") { vault(vaultLoaded, VaultFocus(page = similarPage.copy(ticked = setOf("d8", "d9")))) },
        shot("vault-similar-none") {
            vault(vaultLoaded.copy(similar = similarAt(100)), VaultFocus(page = similarPage.copy(minMatch = 100, ticked = emptySet())))
        },
        shot("vault-similar-beside") { vault(vaultLoaded, VaultFocus(page = similarPage, document = invoice)) },
        shot("vault-documents-move") { vault(vaultLoaded.copy(documentMove = DocumentMove(ticked)), VaultFocus(page = similarPage)) },
        shot("vault-documents-delete") {
            vault(vaultLoaded.copy(deletion = DocumentDeletion(listOf(invoice) + ticked)), VaultFocus(page = similarPage.copy(ticked = setOf("d1", "d8", "d9", "d10"))))
        },
        shot("vault-documents-delete-failed") {
            vault(
                vaultLoaded.copy(deletion = DocumentDeletion(listOf(invoiceCopy), error = "1 of 3 couldn't be deleted: the server can't be reached.")),
                VaultFocus(page = similarPage),
            )
        },
        // The import panel (design proposal 001) over the vault's home.
        shot("vault-import") { importing(importRunning, expanded = true) },
        shot("vault-import-reduced") { importing(importRunning, expanded = false) },
        shot("vault-import-done") { importing(importDone, expanded = true) },
        shot("vault-import-done-reduced") { importing(importDone, expanded = false) },
        shot("vault-import-menu") { vault(vaultLoaded.copy(importMenuOpen = true), VaultFocus()) },
        shot("vault-folder-import-menu") { vault(vaultLoaded.copy(importMenuOpen = true), VaultFocus(page = housingPage)) },
        shot("vault-import-folder-review") { vault(vaultLoaded.copy(folderImport = folderReview), VaultFocus()) },
        shot("vault-import-folder-scanning") {
            vault(vaultLoaded.copy(folderImport = folderReview.copy(folder = null)), VaultFocus())
        },
        shot("vault-import-folder-automatic") {
            vault(vaultLoaded.copy(folderImport = folderReview.copy(option = FolderImportOption.Automatic(null))), VaultFocus())
        },
        shot("vault-folder-import-drop") { vault(vaultLoaded, VaultFocus(page = housingPage), previewDropping = true) },
        shot("vault-import-folder") { importing(importFolderRunning, expanded = true) },
        shot("vault-failed") { vault(VaultUiState.ConnectFailed("The server can't be reached.", onRetry = {}), VaultFocus()) },
        shot("sources-tab") { sourcesTab(sourcesTab, null) },
        shot("sources-tab-loading") { sourcesTab(SourcesTabUiState.Loaded(scripts = null), null) },
        shot("sources-tab-detail") { sourcesTab(sourcesTab, SourceFocus.Detail("edf-1")) },
        shot("sources-tab-account-detail") { sourcesTab(sourcesTab, SourceFocus.Detail("ameli-marie")) },
        shot("sources-tab-fetching") { sourcesTab(sourcesTab, SourceFocus.Fetching("ameli-pierre")) },
        shot("sources-tab-connect") { sourcesTab(sourcesTab, SourceFocus.Connect(free.id)) },
        shot("sources-tab-connect-another") { sourcesTab(sourcesTab, SourceFocus.Connect(ameli.id)) },
        shot("sources-tab-catalogue") { sourcesTab(sourcesTab, null, catalogueOpen = true) },
        // A source's folder (S3c, S9 / D12, S9b): the sheets drawn over the account they're for.
        shot("sources-tab-connect-empty-vault") { sourcesTab(sourcesTab.copy(folders = VaultFolders()), SourceFocus.Connect(free.id)) },
        shot("sources-tab-folder-pick") { sourceFolderSheet(SourceFolderSheet.Pick, current = "health") },
        shot("sources-tab-folder-pick-automatic") { sourceFolderSheet(SourceFolderSheet.Pick, current = null) },
        shot("sources-tab-folder-new") { sourceFolderSheet(SourceFolderSheet.Create(parentId = null, fromPicker = true), current = null) },
        shot("settings-menu") { settings(null) },
        shot("settings-loading") {
            settings(SettingsSection.Devices, planUsage = PlanUsageUiState.Loading, sessions = SessionsUiState.Loading)
        },
        shot("settings-plan-loading") { settings(SettingsSection.Plan, planUsage = PlanUsageUiState.Loading) },
        shot("settings-security-no-kit") { settings(SettingsSection.Security, recoveryKeyStatus = RecoveryKeyStatus.Missing) },
        shot("settings-recoverykit-missing") { settings(SettingsSection.RecoveryKit, recoveryKeyStatus = RecoveryKeyStatus.Missing) },
        shot("settings-recoverykit-ready") {
            settings(SettingsSection.RecoveryKit, recoveryKit = RecoveryKitUiState.Ready(List(24) { "word${it + 1}" }))
        },
        shot("settings-plan-failed") { settings(SettingsSection.Plan, planUsage = PlanUsageUiState.Failed("Couldn't load the plan.", onRetry = {})) },
        shot("settings-mcp-running") { settings(SettingsSection.Mcp, mcpServer = McpServerUiState.Loaded(mcpServer)) },
        shot("settings-mcp-stopped") { settings(SettingsSection.Mcp, mcpServer = McpServerUiState.Loaded(mcpServer.copy(running = false))) },
        shot("settings-mcp-port-taken") {
            settings(
                SettingsSection.Mcp,
                mcpServer = McpServerUiState.Loaded(
                    server = null,
                    error = McpServerError(
                        "The local MCP server couldn't start: another application is already using its port. Choose another port.",
                        portUnavailable = true,
                    ),
                ),
            )
        },
        // Delete my account (proposal 003): under way, refused, and for an administrator.
        shot("settings-deleteaccount-deleting") {
            settings(SettingsSection.DeleteAccount, deleteAccount = deleteAccountFigures.copy(isDeleting = true))
        },
        shot("settings-deleteaccount-wrongpassword") {
            settings(SettingsSection.DeleteAccount, deleteAccount = deleteAccountFigures.copy(wrongPasswordAttempt = 1))
        },
        shot("settings-deleteaccount-failed") {
            settings(
                SettingsSection.DeleteAccount,
                deleteAccount = deleteAccountFigures.copy(error = "Nothing was erased. The server can't be reached: check your connection."),
            )
        },
        shot("settings-deleteaccount-admin") {
            settings(SettingsSection.DeleteAccount, deleteAccount = deleteAccountFigures.copy(isAdmin = true))
        },
    ) + SettingsSection.entries.map { section -> shot("settings-${section.name.lowercase()}") { settings(section) } } +
        listOf(
            shot("design-system") { DesignSystemScreen(onBack = {}) },
            // Shown only once a password is typed, so rendered on its own.
            shot("password-meter") {
                Column(Modifier.background(AppColors.background).padding(AppSpacing.space5)) {
                    PasswordStrength.entries.forEach { strength ->
                        PasswordStrengthMeter(strength, length = 12)
                        Spacer(Modifier.height(AppSpacing.space5))
                    }
                }
            },
        )

    /** A one-page EDF bill, so open documents preview a real page. */
    private val invoicePdf: ByteArray by lazy {
        PDDocument().use { pdf ->
            val page = PDPage(PDRectangle.A4).also(pdf::addPage)
            val regular = PDType1Font(Standard14Fonts.FontName.HELVETICA)
            val bold = PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD)
            PDPageContentStream(pdf, page).use { out ->
                fun text(x: Float, y: Float, size: Float, value: String, font: PDType1Font = regular) {
                    out.beginText()
                    out.setFont(font, size)
                    out.newLineAtOffset(x, y)
                    out.showText(value)
                    out.endText()
                }
                out.setNonStrokingColor(0.0f, 0.36f, 0.66f)
                out.addRect(0f, 782f, 595f, 60f)
                out.fill()
                out.setNonStrokingColor(1f, 1f, 1f)
                text(48f, 805f, 24f, "EDF", bold)
                text(400f, 808f, 11f, "Electricity bill")
                out.setNonStrokingColor(0.13f, 0.12f, 0.1f)
                text(48f, 730f, 11f, "Bill no. 1024 5568 31  -  14 March 2026")
                text(48f, 712f, 11f, "Pierre Martin, 12 rue des Lilas, 69003 Lyon")
                text(48f, 650f, 16f, "Amount due", bold)
                text(48f, 612f, 34f, "EUR 84.23", bold)
                text(48f, 590f, 11f, "Direct debit on 27 March 2026")
                val rows = listOf(
                    "Subscription (9 kVA)" to "EUR 16.41",
                    "Consumption, 412 kWh" to "EUR 55.62",
                    "Taxes and contributions" to "EUR 12.20",
                )
                rows.forEachIndexed { i, (label, amount) ->
                    val y = 520f - i * 28f
                    text(48f, y, 12f, label)
                    text(460f, y, 12f, amount)
                    out.setStrokingColor(0.85f, 0.84f, 0.82f)
                    out.moveTo(48f, y - 10f)
                    out.lineTo(547f, y - 10f)
                    out.stroke()
                }
                text(48f, 420f, 12f, "Total incl. tax", bold)
                text(460f, 420f, 12f, "EUR 84.23", bold)
                text(48f, 120f, 9f, "Sample document rendered for Fyde's design screenshots.")
            }
            ByteArrayOutputStream().also(pdf::save).toByteArray()
        }
    }

    private fun shot(name: String, content: @Composable () -> Unit): Pair<String, @Composable () -> Unit> = name to content

    @Composable
    private fun vault(state: VaultUiState, focus: VaultFocus, previewDropping: Boolean = false) {
        VaultScreen(
            state = state,
            focus = focus,
            onFocusChange = {},
            imports = ImportCallbacks(isSupported = isPdf),
            previewDropping = previewDropping,
            onSave = {},
            loadContent = { Result.success(invoicePdf) },
            onRetryLoad = {},
            onDeletionChange = {},
            onDelete = {},
            navigation = navigation,
        )
    }

    /** The vault's home under the import panel showing [batch]; nothing is uploaded. */
    @Composable
    private fun importing(batch: ImportBatch, expanded: Boolean) {
        val scope = rememberCoroutineScope()
        val queue = remember {
            ImportQueue(scope, SnackbarHostState(), upload = { _, _ -> Result.success("") }, initial = batch, initialExpanded = expanded)
        }
        CompositionLocalProvider(LocalImportQueue provides queue) { vault(vaultLoaded, VaultFocus()) }
    }

    private fun importFile(id: Long, name: String, state: ImportFileState) = ImportFile(id, LocalImportSource("/home/pierre/Documents/$name"), state)

    @Composable
    private fun sourcesTab(state: SourcesTabUiState, focus: SourceFocus?, catalogueOpen: Boolean = false) {
        SourcesTabScreen(
            state = state,
            statuses = statuses,
            runningIds = setOf(ameli.id),
            stoppingIds = emptySet(),
            focus = focus,
            onFocusChange = {},
            catalogueOpen = catalogueOpen,
            onCatalogueOpenChange = {},
            query = "",
            onQueryChange = {},
            onConnect = { _, _, _, _ -> },
            onUpdate = { _, _, _, _ -> },
            onChangeFolder = { _, _ -> },
            createFolder = { _, _ -> FolderCreation.Refused("") },
            onRun = {},
            onStop = {},
            onRemove = {},
            onOpenPlan = {},
            navigation = navigation,
        )
    }

    @Composable
    private fun connectSource(folders: VaultFolders) {
        ConnectSourceScreen(
            script = ameli,
            position = 2,
            count = 3,
            sources = creationSources,
            folders = folders,
            onConnect = { _, _ -> },
            createFolder = { _, _ -> FolderCreation.Refused("") },
            onSkip = {},
            onBack = {},
        )
    }

    /** [sheet] over Ameli · Pierre's page, its folder [current]. */
    @Composable
    private fun sourceFolderSheet(sheet: SourceFolderSheet, current: String?) {
        sourcesTab(sourcesTab, SourceFocus.Detail("ameli-pierre"))
        CompositionLocalProvider(LocalVaultFolders provides folders) {
            SourceFolderSheets(
                sheet = sheet,
                onSheetChange = {},
                accountName = "Ameli · Pierre",
                sourceName = ameli.name,
                current = current,
                onChoose = {},
                createFolder = { _, _ -> FolderCreation.Refused("") },
            )
        }
    }

    private val importFile = SourcesImportFile("/tmp/fyde-sources-2026-03-14.fydesources", "fyde-sources-2026-03-14.fydesources")
    private val healthLook = FydeFolderAppearance(FydeFolderColor.ROSE, FydeFolderIcon.HEART)
    private val housingLook = FydeFolderAppearance(FydeFolderColor.SAND, FydeFolderIcon.HOME)

    // A file exported from another vault: past the Free plan's three sources, Impôts dims; Pajemploi is gone.
    private val importAccounts = listOf(
        importAccount(ameli, "Marie", "marie.durand@example.com", FydeImportFolder(listOf("Health", "Marie"), healthLook, 0)),
        importAccount(ameli, "Pierre", "pierre.durand@example.com", FydeImportFolder(listOf("Health", "Pierre"), healthLook, 0)),
        importAccount(edf, "Pierre", "pierre.durand@example.com", FydeImportFolder(listOf("Housing", "Energy"), housingLook, 0)),
        importAccount(free, "0612345678", "0612345678", null),
        importAccount(impots, "123 45 678 901 234", "123 45 678 901 234", FydeImportFolder(listOf("Taxes"), FydeFolderAppearance(FydeFolderColor.BRICK, FydeFolderIcon.LANDMARK), 0)),
        FydeImportAccount("pajemploi", "Pajemploi", null, "Pajemploi", null, emptyMap(), null, FydeImportAccountStatus.NO_LONGER_OFFERED),
    )

    private val importedRows = importAccounts.take(4).mapIndexed { index, account ->
        ImportedAccount(account, FydeImportOutcome.Installed("imported-$index"))
    }

    private fun importAccount(script: FydeScript, label: String, username: String, folder: FydeImportFolder?) = FydeImportAccount(
        scriptId = script.id,
        scriptName = script.name,
        iconId = null,
        label = label,
        identifier = username,
        parameters = mapOf("username" to FydeScriptParameterValue.Text(username), "password" to FydeScriptParameterValue.Text("secret")),
        folder = folder,
        status = FydeImportAccountStatus.READY,
    )

    @Composable
    private fun sourcesImport(step: SourcesImportStep) {
        SourcesImportScreen(
            step = step,
            scripts = scripts.associateBy { it.id },
            quota = SourceQuota("free", 0, 3),
            fetchStatus = { id ->
                when (id) {
                    "imported-0" -> SourceFetchStatus.Running(FydeScraperStep.DOWNLOADING_DOCUMENTS, FydeScraperProgress.Update(3, 10), 10)
                    "imported-1" -> SourceFetchStatus.Running(FydeScraperStep.WAITING_FOR_VERIFICATION_CODE, null, null)
                    "imported-2" -> SourceFetchStatus.Succeeded(12)
                    else -> SourceFetchStatus.Running(FydeScraperStep.LOGGING_IN, null, null)
                }
            },
            onOpen = {},
            onChangeFile = {},
            onToggle = {},
            onTickAll = {},
            onImport = {},
            onRetry = {},
            onFetchNow = {},
            onLater = {},
            onBack = {},
        )
    }

    @Composable
    private fun settings(
        section: SettingsSection?,
        planUsage: PlanUsageUiState = PlanUsageUiState.Loaded(usage),
        sessions: SessionsUiState = SessionsUiState.Loaded(this.sessions),
        recoveryKeyStatus: RecoveryKeyStatus = RecoveryKeyStatus.Created(T0),
        recoveryKit: RecoveryKitUiState = RecoveryKitUiState.Idle,
        exportSources: ExportSourcesUiState = ExportSourcesUiState.Loaded(exportAccounts, folders),
        mcpServer: McpServerUiState = McpServerUiState.Loaded(null),
        deleteAccount: DeleteAccountUiState = deleteAccountFigures,
    ) {
        SettingsScreen(
            openSection = section,
            onOpenSectionChange = {},
            currentLanguage = "en",
            onLanguageChange = {},
            navigation = navigation,
            planUsage = planUsage,
            sessions = sessions,
            recoveryKeyStatus = recoveryKeyStatus,
            recoveryKit = recoveryKit,
            exportSourcesState = exportSources,
            mcpServer = mcpServer,
            mcpDefaultPort = 40052,
            deleteAccount = deleteAccount,
        )
    }

    // Delete my account's own figures: the vault's documents, its top-level folders and its accounts.
    private val deleteAccountFigures by lazy {
        DeleteAccountUiState(
            documentCount = 42,
            folderNames = folders.all.filter { it.parentId == null }.map { it.name }.sorted(),
            accountCount = exportAccounts.size,
        )
    }

    // The local MCP server running on its default port.
    private val mcpServer = FydeMcpServer(
        url = "http://127.0.0.1:40052/mcp",
        port = 40052,
        token = "3f9a1c7e5b2d4086a1e9c3b7d5f20e48c6a4b2d0e8f61a3c5e7b9d1f3a5c7e9b",
        running = true,
    )

    // Export my sources' accounts: two of Ameli, one of EDF and of Free.
    private val exportAccounts = listOf(
        exportAccount("i1", ameli, "Marie", "marie.durand@example.com", "health_insurance", shared = true),
        exportAccount("i2", ameli, "Pierre", "pierre.durand@example.com", "health_insurance", shared = true),
        exportAccount("i3", edf, "pierre.durand@example.com", "pierre.durand@example.com", "energy"),
        exportAccount("i4", free, "0612345678", "0612345678", null),
    )

    private fun exportAccount(id: String, script: FydeScript, label: String, username: String, folderId: String?, shared: Boolean = false) =
        SourceAccount(
            installationId = id,
            script = script,
            label = label,
            parameters = mapOf("username" to FydeScriptParameterValue.Text(username)),
            shared = shared,
            folderId = folderId,
        )

    private fun script(id: String, name: String, summary: String, domains: List<String>) = FydeScript(
        id = id,
        name = name,
        description = summary,
        shortDescription = summary,
        isPublic = true,
        icon = ByteArray(0),
        allowedDomains = domains,
        version = 1,
        lastUpdated = T0,
        parameters = mapOf(
            "username" to FydeScriptParameter("Username", "you@example.com", FydeScriptParameterType.STRING, required = true, secret = false),
            "password" to FydeScriptParameter("Password", "", FydeScriptParameterType.STRING, required = true, secret = true),
        ),
        type = FydeScriptType.SCRAPER,
    )

    private fun document(
        id: String,
        name: String,
        folderId: String?,
        type: FydeDocumentType?,
        createdAt: Long,
        attributes: Map<String, FydeAttribute> = emptyMap(),
    ) = FydeDocument(
        id = id,
        name = name,
        contentType = "application/pdf",
        createdAt = createdAt,
        size = 182_000,
        documentType = type,
        folderId = folderId,
        attributes = attributes,
    )

    private fun folder(
        id: String,
        name: String,
        appearance: FydeFolderAppearance? = null,
        parentId: String? = null,
    ) = FydeFolder(id = id, parentId = parentId, name = name, appearance = appearance)
}
