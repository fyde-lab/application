package com.peltoche.fyde

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import com.peltoche.fyde.components.action.AppBackButton
import com.peltoche.fyde.components.action.AppButton
import com.peltoche.fyde.components.action.AppButtonVariant
import com.peltoche.fyde.components.action.AppTextButton
import com.peltoche.fyde.components.content.AppBadge
import com.peltoche.fyde.components.content.AppBadgeVariant
import com.peltoche.fyde.components.content.AppDivider
import com.peltoche.fyde.components.content.AppGroup
import com.peltoche.fyde.components.content.AppGroupCard
import com.peltoche.fyde.components.content.AppGroupRow
import com.peltoche.fyde.components.content.AppSectionTitle
import com.peltoche.fyde.components.content.FolderFillTile
import com.peltoche.fyde.components.feedback.AppErrorNote
import com.peltoche.fyde.components.feedback.AppNote
import com.peltoche.fyde.components.feedback.AppNoteKind
import com.peltoche.fyde.components.feedback.AppPlanQuota
import com.peltoche.fyde.components.feedback.SourceStatus
import com.peltoche.fyde.components.feedback.SourceStatusKind
import com.peltoche.fyde.components.form.AppCheckbox
import com.peltoche.fyde.components.form.AppTextField
import com.peltoche.fyde.icons.FolderGlyph
import com.peltoche.fyde.icons.InfoGlyph
import com.peltoche.fyde.icons.LockGlyph
import com.peltoche.fyde.icons.SparkleGlyph
import com.peltoche.fyde.layout.AppWindowSizeClass
import com.peltoche.fyde.layout.CenteredScrollColumn
import com.peltoche.fyde.layout.LocalAppWindowSizeClass
import com.peltoche.fyde.resources.Res
import com.peltoche.fyde.resources.cancel
import com.peltoche.fyde.resources.deselect_all
import com.peltoche.fyde.resources.import_done_continue
import com.peltoche.fyde.resources.import_done_fetch
import com.peltoche.fyde.resources.import_done_imported
import com.peltoche.fyde.resources.import_done_intro
import com.peltoche.fyde.resources.import_done_intro_no_folder
import com.peltoche.fyde.resources.import_done_later
import com.peltoche.fyde.resources.import_done_later_note
import com.peltoche.fyde.resources.import_done_not_imported
import com.peltoche.fyde.resources.import_done_question
import com.peltoche.fyde.resources.import_done_question_text
import com.peltoche.fyde.resources.import_done_title
import com.peltoche.fyde.resources.import_done_title_partial
import com.peltoche.fyde.resources.import_fetching_intro
import com.peltoche.fyde.resources.import_fetching_note
import com.peltoche.fyde.resources.import_fetching_title
import com.peltoche.fyde.resources.import_review_accounts
import com.peltoche.fyde.resources.import_review_already_installed
import com.peltoche.fyde.resources.import_review_folders_note
import com.peltoche.fyde.resources.import_review_in_vault
import com.peltoche.fyde.resources.import_review_intro
import com.peltoche.fyde.resources.import_review_new_folder
import com.peltoche.fyde.resources.import_review_no_longer_offered
import com.peltoche.fyde.resources.import_review_password_to_enter
import com.peltoche.fyde.resources.import_review_submit
import com.peltoche.fyde.resources.import_review_submitting
import com.peltoche.fyde.resources.import_review_title
import com.peltoche.fyde.resources.import_sources_row
import com.peltoche.fyde.resources.import_sources_row_subtitle
import com.peltoche.fyde.resources.import_unlock_change
import com.peltoche.fyde.resources.import_unlock_file
import com.peltoche.fyde.resources.import_unlock_intro
import com.peltoche.fyde.resources.import_unlock_local_computer
import com.peltoche.fyde.resources.import_unlock_local_device
import com.peltoche.fyde.resources.import_unlock_password
import com.peltoche.fyde.resources.import_unlock_password_help
import com.peltoche.fyde.resources.import_unlock_submit
import com.peltoche.fyde.resources.import_unlock_submitting
import com.peltoche.fyde.resources.import_unlock_title
import com.peltoche.fyde.resources.plan_quota_description
import com.peltoche.fyde.resources.plan_quota_wide
import com.peltoche.fyde.resources.plan_quota_wide_full
import com.peltoche.fyde.resources.retry
import com.peltoche.fyde.resources.select_all
import com.peltoche.fyde.resources.source_folder_automatic
import com.peltoche.fyde.theme.AppColors
import com.peltoche.fyde.theme.AppDimensions
import com.peltoche.fyde.theme.AppIconSize
import com.peltoche.fyde.theme.AppRadius
import com.peltoche.fyde.theme.AppShapes
import com.peltoche.fyde.theme.AppSpacing
import com.peltoche.fyde.theme.AppTypography
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The sources step's other way through (proposal 001's
 * `onboarding-sources`): a row outlined in `primary` above the plan counter,
 * opening the platform's file picker; [onPicked] gets the file chosen.
 */
@Composable
internal fun ImportSourcesFileRow(onPicked: (SourcesImportFile) -> Unit, modifier: Modifier = Modifier) {
    val picker = rememberDocumentPicker { paths -> paths.firstOrNull()?.let { onPicked(importFileAt(it)) } }
    // Outlined in `primary`, so it reads as the other way through this step rather than one more source.
    AppGroup(modifier = modifier.border(AppDimensions.borderFocus, AppColors.primary, AppRadius.lg)) {
        AppGroupRow(onClick = picker) {
            FolderFillTile(size = AppDimensions.iconTile, color = null.colors(), shape = AppShapes.iconTile, iconSize = AppIconSize.md) { tint ->
                FolderGlyph(tint = tint)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.import_sources_row), style = AppTypography.bodyEmphasis, color = AppColors.primary)
                Text(stringResource(Res.string.import_sources_row_subtitle), style = AppTypography.caption, color = AppColors.textMuted)
            }
        }
    }
}

/** The file at [path], named as its last path segment. */
internal fun importFileAt(path: String): SourcesImportFile =
    SourcesImportFile(path = path, name = path.substringAfterLast('/').substringAfterLast('\\'))

/**
 * Importing a sources file during vault creation (proposal 001): [step]'s
 * page, presentation only (`App.kt` opens and imports through the SDK).
 * Unlock (`onboarding-import-unlock`), Review (`onboarding-import-review`),
 * Done with the run question (`onboarding-import-done`) and Fetching
 * (`onboarding-import-fetching`). Each is a column at Compact with its
 * actions pinned at the foot, and at Medium and Expanded the
 * [VaultCreationSplitLayout] beside a centred column (440dp to unlock, 600dp
 * after), the brand panel listing the imported accounts.
 *
 * [scripts] gives each source's icon (by script id), [quota] and
 * [enabledScriptIds] the plan's limit, [fetchStatus] each imported
 * account's run.
 */
@Composable
fun SourcesImportScreen(
    step: SourcesImportStep,
    scripts: Map<String, FydeScript>,
    quota: SourceQuota?,
    fetchStatus: (installationId: String) -> SourceFetchStatus,
    onOpen: (password: String) -> Unit,
    onChangeFile: (SourcesImportFile) -> Unit,
    onToggle: (index: Int) -> Unit,
    onTickAll: (Boolean) -> Unit,
    onImport: () -> Unit,
    onRetry: (index: Int) -> Unit,
    onFetchNow: () -> Unit,
    onLater: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    enabledScriptIds: Set<String> = emptySet(),
) {
    val wide = LocalAppWindowSizeClass.current != AppWindowSizeClass.Compact
    val back = when (step) {
        is SourcesImportStep.Unlock -> onBack.takeUnless { step.isOpening }
        is SourcesImportStep.Review -> onBack.takeUnless { step.isImporting }
        else -> null
    }
    val page = ImportPage(
        back = back,
        columnWidth = if (step is SourcesImportStep.Unlock) AppDimensions.authFormColumn else AppDimensions.authFormColumnWide,
    )
    val content: @Composable ColumnScope.() -> Unit
    val actions: @Composable ColumnScope.() -> Unit
    when (step) {
        is SourcesImportStep.Unlock -> {
            var password by remember(step.failures) { mutableStateOf("") }
            val submit = { if (password.isNotEmpty() && !step.isOpening) onOpen(password) }
            content = { UnlockContent(step, password, { password = it }, submit, onChangeFile) }
            actions = {
                AppButton(
                    text = stringResource(Res.string.import_unlock_submit),
                    onClick = submit,
                    enabled = password.isNotEmpty() && !step.isOpening,
                    loading = step.isOpening,
                    loadingText = stringResource(Res.string.import_unlock_submitting),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        is SourcesImportStep.Review -> {
            content = { ReviewContent(step, scripts, quota, enabledScriptIds, onToggle, onTickAll) }
            actions = {
                val submit: @Composable (Modifier) -> Unit = { buttonModifier ->
                    AppButton(
                        text = pluralStringResource(Res.plurals.import_review_submit, step.ticked.size, step.ticked.size),
                        onClick = onImport,
                        enabled = step.ticked.isNotEmpty() && !step.isImporting,
                        loading = step.isImporting,
                        loadingText = stringResource(Res.string.import_review_submitting),
                        modifier = buttonModifier,
                    )
                }
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.space4), verticalAlignment = Alignment.CenterVertically) {
                        AppTextButton(
                            text = stringResource(Res.string.cancel),
                            onClick = onBack,
                            enabled = !step.isImporting,
                            modifier = Modifier.weight(1f),
                        )
                        submit(Modifier.weight(2f))
                    }
                } else {
                    submit(Modifier.fillMaxWidth())
                }
            }
        }
        is SourcesImportStep.Done -> {
            val installed = step.rows.count { it.installationId != null }
            content = { DoneContent(step, installed, scripts, onRetry, wide) }
            actions = {
                if (installed > 0) {
                    AppButton(
                        text = pluralStringResource(Res.plurals.import_done_fetch, installed, installed),
                        onClick = onFetchNow,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(AppSpacing.space3))
                    AppTextButton(text = stringResource(Res.string.import_done_later), onClick = onLater, modifier = Modifier.fillMaxWidth())
                } else {
                    AppButton(text = stringResource(Res.string.import_done_continue), onClick = onLater, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        is SourcesImportStep.Fetching -> {
            content = { FetchingContent(step, scripts, fetchStatus) }
            actions = {
                AppButton(text = stringResource(Res.string.import_done_continue), onClick = onLater, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    if (wide) {
        VaultCreationSplitLayout(
            currentStep = VaultCreationStep.Sources,
            sources = brandPanelSources(step, fetchStatus),
            modifier = modifier,
        ) { paneModifier -> WideImportPane(page, content, actions, paneModifier) }
    } else {
        CompactImportPage(page, content, actions, modifier)
    }
}

/** How a step's page is laid out: whether it has a back button, and its column's width when wide. */
private class ImportPage(val back: (() -> Unit)?, val columnWidth: Dp)

@Composable
private fun CompactImportPage(
    page: ImportPage,
    content: @Composable ColumnScope.() -> Unit,
    actions: @Composable ColumnScope.() -> Unit,
    modifier: Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize().background(AppColors.background).safeContentPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(modifier = Modifier.widthIn(max = AppDimensions.maxWidthDetail).fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.space6)
                    .padding(top = AppSpacing.space2)
                    .heightIn(min = AppDimensions.backButton),
            ) {
                val back = page.back
                if (back != null) {
                    AppBackButton(onClick = back, modifier = Modifier.align(Alignment.CenterStart))
                } else {
                    VaultStepDots(VaultCreationStep.Sources, modifier = Modifier.align(Alignment.Center))
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppSpacing.space6),
            ) {
                Spacer(Modifier.height(AppSpacing.space4))
                content()
                Spacer(Modifier.height(AppSpacing.space6))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.space6)
                    .padding(top = AppSpacing.space4, bottom = AppSpacing.space5),
                content = actions,
            )
        }
    }
}

@Composable
private fun WideImportPane(
    page: ImportPage,
    content: @Composable ColumnScope.() -> Unit,
    actions: @Composable ColumnScope.() -> Unit,
    modifier: Modifier,
) {
    Box(modifier = modifier.background(AppColors.background).safeContentPadding()) {
        CenteredScrollColumn(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                modifier = Modifier
                    .widthIn(max = page.columnWidth)
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.space7, vertical = AppSpacing.space10 + AppSpacing.space8),
            ) {
                content()
                Spacer(Modifier.height(AppSpacing.space6))
                actions()
            }
        }
        page.back?.let { back ->
            AppBackButton(
                onClick = back,
                modifier = Modifier.align(Alignment.TopStart).padding(start = AppSpacing.space9, top = AppSpacing.space8),
            )
        }
    }
}

@Composable
private fun ImportHeading(title: String, intro: String) {
    Text(title, style = AppTypography.display, color = AppColors.text, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(AppSpacing.space3))
    Text(intro, style = AppTypography.body, color = AppColors.textMuted)
}

/** `onboarding-import-unlock`: the file with Change, its password, where it's opened. */
@Composable
private fun UnlockContent(
    step: SourcesImportStep.Unlock,
    password: String,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onChangeFile: (SourcesImportFile) -> Unit,
) {
    val picker = rememberDocumentPicker { paths -> paths.firstOrNull()?.let { onChangeFile(importFileAt(it)) } }
    val focus = remember { FocusRequester() }
    LaunchedEffect(step.failures) { focus.requestFocus() }
    ImportHeading(stringResource(Res.string.import_unlock_title), stringResource(Res.string.import_unlock_intro))
    step.error?.let {
        Spacer(Modifier.height(AppSpacing.space5))
        AppErrorNote(it)
    }
    Spacer(Modifier.height(AppSpacing.space6))
    Text(stringResource(Res.string.import_unlock_file), style = AppTypography.label, color = AppColors.text)
    Spacer(Modifier.height(AppSpacing.space2))
    AppGroup {
        AppGroupRow(minHeight = AppDimensions.rowHeightCompact) {
            FolderGlyph(modifier = Modifier.size(AppIconSize.md), tint = AppColors.textMuted)
            Text(step.file.name, style = AppTypography.body, color = AppColors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            AppTextButton(text = stringResource(Res.string.import_unlock_change), onClick = picker, enabled = !step.isOpening)
        }
    }
    Spacer(Modifier.height(AppSpacing.space5))
    AppTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = stringResource(Res.string.import_unlock_password),
        supportingText = stringResource(Res.string.import_unlock_password_help),
        enabled = !step.isOpening,
        isPassword = true,
        modifier = Modifier.focusRequester(focus),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { onSubmit() }),
    )
    Spacer(Modifier.height(AppSpacing.space5))
    AppNote(
        message = stringResource(
            if (getPlatform().isDesktop) Res.string.import_unlock_local_computer else Res.string.import_unlock_local_device,
        ),
        kind = AppNoteKind.Ok,
        icon = { tint -> LockGlyph(modifier = Modifier.size(AppIconSize.md), tint = tint) },
    )
}

/** `onboarding-import-review`: the plan counter, a row per account, the folders to create. */
@Composable
private fun ReviewContent(
    step: SourcesImportStep.Review,
    scripts: Map<String, FydeScript>,
    quota: SourceQuota?,
    enabledScriptIds: Set<String>,
    onToggle: (Int) -> Unit,
    onTickAll: (Boolean) -> Unit,
) {
    val accounts = step.accounts
    ImportHeading(
        stringResource(Res.string.import_review_title),
        pluralStringResource(Res.plurals.import_review_intro, accounts.size, accounts.size, step.file.name),
    )
    quota?.let {
        Spacer(Modifier.height(AppSpacing.space5))
        val used = it.used(importSlotsTaken(accounts, step.ticked, enabledScriptIds))
        val plan = planName(it.planId)
        AppPlanQuota(
            label = buildAnnotatedString {
                append(
                    if (used >= it.max) {
                        stringResource(Res.string.plan_quota_wide_full, plan)
                    } else {
                        pluralStringResource(Res.plurals.plan_quota_wide, it.max, plan, it.max)
                    },
                )
            },
            used = used,
            max = it.max,
            description = stringResource(Res.string.plan_quota_description, used, it.max),
        )
    }
    step.error?.let {
        Spacer(Modifier.height(AppSpacing.space5))
        AppErrorNote(it)
    }
    val importable = accounts.indices.filter { accounts[it].isImportable }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        AppSectionTitle(stringResource(Res.string.import_review_accounts), modifier = Modifier.weight(1f))
        if (importable.isNotEmpty()) {
            val anyTicked = step.ticked.isNotEmpty()
            AppTextButton(
                text = stringResource(if (anyTicked) Res.string.deselect_all else Res.string.select_all),
                onClick = { onTickAll(!anyTicked) },
                enabled = !step.isImporting,
            )
        }
    }
    val wide = LocalAppWindowSizeClass.current != AppWindowSizeClass.Compact
    AppGroup {
        accounts.forEachIndexed { index, account ->
            if (index > 0) AppDivider()
            val checked = index in step.ticked
            val enabled = !step.isImporting && canTickImport(accounts, step.ticked, index, quota, enabledScriptIds)
            ImportAccountRow(
                account = account,
                name = account.displayName(accounts.sharesSource(account)),
                icon = scripts[account.scriptId]?.icon ?: ByteArray(0),
                checked = checked,
                enabled = enabled,
                onToggle = { onToggle(index) },
                wide = wide,
            )
        }
    }
    val created = foldersToCreate(accounts, step.ticked)
    if (created.isNotEmpty()) {
        Spacer(Modifier.height(AppSpacing.space5))
        val listed = buildAnnotatedString {
            created.forEachIndexed { index, path ->
                if (index > 0) append(", ")
                val label = path.joinToString(FOLDER_PATH_SEPARATOR)
                if (path.size == 1) withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(label) } else append(label)
            }
        }
        val template = pluralStringResource(Res.plurals.import_review_folders_note, created.size, created.size, "\u0000")
        AppNote(
            message = buildAnnotatedString {
                append(template.substringBefore('\u0000'))
                append(listed)
                append(template.substringAfter('\u0000'))
            },
            kind = AppNoteKind.Info,
            icon = { tint -> FolderGlyph(modifier = Modifier.size(AppIconSize.md), tint = tint) },
        )
    }
}

/** One account of the review: its checkbox, source, who it signs in as and where it files. */
@Composable
private fun ImportAccountRow(
    account: FydeImportAccount,
    name: String,
    icon: ByteArray,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    wide: Boolean,
) {
    val reason = when (account.status) {
        FydeImportAccountStatus.NO_LONGER_OFFERED -> stringResource(Res.string.import_review_no_longer_offered)
        FydeImportAccountStatus.ALREADY_INSTALLED -> stringResource(Res.string.import_review_already_installed)
        else -> null
    }
    AppGroupRow(onClick = onToggle, enabled = enabled) {
        AppCheckbox(checked = checked, onCheckedChange = { onToggle() }, enabled = enabled)
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.space4),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).alpha(if (enabled || checked) 1f else DIMMED_ALPHA),
        ) {
            ScriptIcon(icon = icon)
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = AppTypography.bodyEmphasis, color = AppColors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val supporting = reason ?: if (wide) account.identifier else importFolderLabel(account.folder)
                supporting?.let { Text(it, style = AppTypography.caption, color = AppColors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            if (reason == null) {
                if (wide) ImportFolderTag(account.folder)
                ImportBadge(account, checked)
            }
        }
    }
}

/** The folder [folder] names, or Automatic filing. */
@Composable
private fun importFolderLabel(folder: FydeImportFolder?): String =
    folder?.path?.joinToString(FOLDER_PATH_SEPARATOR) ?: stringResource(Res.string.source_folder_automatic)

/** The folder's tile and path, or Automatic filing's sparkle. */
@Composable
private fun ImportFolderTag(folder: FydeImportFolder?) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.space3), verticalAlignment = Alignment.CenterVertically) {
        FolderFillTile(
            size = AppIconSize.prominent,
            color = folder?.appearance.colors(),
            shape = AppShapes.iconTile,
            iconSize = AppIconSize.xs,
        ) { tint ->
            if (folder != null) FolderIconGlyph(folder.appearance.icon, tint) else SparkleGlyph(tint = tint)
        }
        Text(importFolderLabel(folder), style = AppTypography.body, color = AppColors.text, maxLines = 1)
    }
}

/** New folder / In your vault / Password to enter; nothing for an unticked account (nothing is created for it). */
@Composable
private fun ImportBadge(account: FydeImportAccount, checked: Boolean) {
    if (!checked) return
    when {
        account.status == FydeImportAccountStatus.MISSING_PARAMETERS ->
            AppBadge(stringResource(Res.string.import_review_password_to_enter), variant = AppBadgeVariant.Warning)
        account.folder == null -> Unit
        account.folder.exists -> AppBadge(stringResource(Res.string.import_review_in_vault), variant = AppBadgeVariant.Neutral)
        else -> AppBadge(stringResource(Res.string.import_review_new_folder), variant = AppBadgeVariant.Primary)
    }
}

/** `onboarding-import-done`: each account's outcome, then the run question. */
@Composable
private fun DoneContent(
    step: SourcesImportStep.Done,
    installed: Int,
    scripts: Map<String, FydeScript>,
    onRetry: (Int) -> Unit,
    wide: Boolean,
) {
    val total = step.rows.size
    ImportHeading(
        title = if (installed == total) {
            pluralStringResource(Res.plurals.import_done_title, installed, installed)
        } else {
            stringResource(Res.string.import_done_title_partial, installed, total)
        },
        intro = if (step.createdFolders > 0) {
            pluralStringResource(Res.plurals.import_done_intro, step.createdFolders, step.createdFolders)
        } else {
            stringResource(Res.string.import_done_intro_no_folder)
        },
    )
    Spacer(Modifier.height(AppSpacing.space6))
    val accounts = step.rows.map { it.account }
    AppGroup {
        step.rows.forEachIndexed { index, row ->
            if (index > 0) AppDivider()
            AppGroupRow {
                ScriptIcon(icon = scripts[row.account.scriptId]?.icon ?: ByteArray(0))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        row.account.displayName(accounts.sharesSource(row.account)),
                        style = AppTypography.bodyEmphasis,
                        color = AppColors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val failure = (row.outcome as? FydeImportOutcome.Failed)?.message
                    Text(
                        failure ?: importFolderLabel(row.account.folder),
                        style = AppTypography.caption,
                        color = if (failure != null) AppColors.error else AppColors.textMuted,
                    )
                }
                when (row.outcome) {
                    is FydeImportOutcome.Installed ->
                        SourceStatus(SourceStatusKind.UpToDate, stringResource(Res.string.import_done_imported))
                    is FydeImportOutcome.Failed -> AppButton(
                        text = stringResource(Res.string.retry),
                        onClick = { onRetry(index) },
                        variant = AppButtonVariant.Outlined,
                        loading = row.isRetrying,
                    )
                    else -> SourceStatus(SourceStatusKind.Stopped, stringResource(Res.string.import_done_not_imported))
                }
            }
        }
    }
    if (installed > 0) {
        Spacer(Modifier.height(AppSpacing.space5))
        AppGroupCard {
            Text(stringResource(Res.string.import_done_question), style = AppTypography.section, color = AppColors.text)
            Spacer(Modifier.height(AppSpacing.space3))
            Text(
                pluralStringResource(Res.plurals.import_done_question_text, installed, installed),
                style = AppTypography.body,
                color = AppColors.textMuted,
            )
        }
        if (wide) {
            Spacer(Modifier.height(AppSpacing.space3))
            Text(stringResource(Res.string.import_done_later_note), style = AppTypography.caption, color = AppColors.textMuted)
        }
    }
}

/** `onboarding-import-fetching`: one row per imported account with its run's status. */
@Composable
private fun FetchingContent(
    step: SourcesImportStep.Fetching,
    scripts: Map<String, FydeScript>,
    fetchStatus: (String) -> SourceFetchStatus,
) {
    val rows = step.rows.filter { it.installationId != null }
    ImportHeading(
        stringResource(Res.string.import_fetching_title),
        pluralStringResource(Res.plurals.import_fetching_intro, rows.size, rows.size),
    )
    Spacer(Modifier.height(AppSpacing.space6))
    val accounts = rows.map { it.account }
    AppGroup {
        rows.forEachIndexed { index, row ->
            if (index > 0) AppDivider()
            AppGroupRow {
                ScriptIcon(icon = scripts[row.account.scriptId]?.icon ?: ByteArray(0))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        row.account.displayName(accounts.sharesSource(row.account)),
                        style = AppTypography.bodyEmphasis,
                        color = AppColors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    SourceStatusLine(fetchStatus(row.installationId!!))
                }
            }
        }
    }
    Spacer(Modifier.height(AppSpacing.space5))
    AppNote(
        message = stringResource(Res.string.import_fetching_note),
        kind = AppNoteKind.Info,
        icon = { tint -> InfoGlyph(modifier = Modifier.size(AppIconSize.md), tint = tint) },
    )
}

/** The brand panel's list under Your sources: the imported accounts, once there are some. */
private fun brandPanelSources(step: SourcesImportStep, fetchStatus: (String) -> SourceFetchStatus): List<VaultSource> {
    val rows = when (step) {
        is SourcesImportStep.Done -> step.rows
        is SourcesImportStep.Fetching -> step.rows
        else -> return emptyList()
    }
    val accounts = rows.map { it.account }
    return rows.mapNotNull { row ->
        val id = row.installationId ?: return@mapNotNull null
        VaultSource(
            name = row.account.displayName(accounts.sharesSource(row.account)),
            state = when {
                step is SourcesImportStep.Fetching && fetchStatus(id).let { it is SourceFetchStatus.Running || it == SourceFetchStatus.Queued } ->
                    VaultSourceState.Running
                else -> VaultSourceState.Connected
            },
        )
    }
}

/** How faded a row that can't be ticked is. */
private const val DIMMED_ALPHA = 0.45f
