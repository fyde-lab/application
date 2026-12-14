package com.peltoche.fyde

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.peltoche.fyde.components.action.AppButton
import com.peltoche.fyde.components.action.AppCircleButton
import com.peltoche.fyde.components.action.AppTextButton
import com.peltoche.fyde.components.content.AppBadge
import com.peltoche.fyde.components.content.AppBadgeVariant
import com.peltoche.fyde.components.content.AppDivider
import com.peltoche.fyde.components.content.AppGroup
import com.peltoche.fyde.components.content.AppGroupRow
import com.peltoche.fyde.components.content.FolderFillTile
import com.peltoche.fyde.components.feedback.AppEmptyState
import com.peltoche.fyde.components.feedback.AppNote
import com.peltoche.fyde.components.feedback.AppNoteKind
import com.peltoche.fyde.components.form.AppCheckbox
import com.peltoche.fyde.components.form.AppRadio
import com.peltoche.fyde.components.overlay.AppBottomSheet
import com.peltoche.fyde.components.overlay.AppDropdownMenu
import com.peltoche.fyde.components.overlay.AppDropdownMenuItem
import com.peltoche.fyde.icons.AlertTriangleGlyph
import com.peltoche.fyde.icons.DocumentGlyph
import com.peltoche.fyde.icons.FolderGlyph
import com.peltoche.fyde.icons.FolderUploadGlyph
import com.peltoche.fyde.icons.InfoGlyph
import com.peltoche.fyde.icons.PlusGlyph
import com.peltoche.fyde.icons.UploadGlyph
import com.peltoche.fyde.layout.AppWindowSizeClass
import com.peltoche.fyde.layout.LocalAppWindowSizeClass
import com.peltoche.fyde.resources.Res
import com.peltoche.fyde.resources.folder_import_automatic
import com.peltoche.fyde.resources.folder_import_automatic_detail
import com.peltoche.fyde.resources.folder_import_automatic_within
import com.peltoche.fyde.resources.folder_import_change
import com.peltoche.fyde.resources.folder_import_counts
import com.peltoche.fyde.resources.folder_import_duplicates_note
import com.peltoche.fyde.resources.folder_import_failed
import com.peltoche.fyde.resources.folder_import_folders
import com.peltoche.fyde.resources.folder_import_include
import com.peltoche.fyde.resources.folder_import_keep
import com.peltoche.fyde.resources.folder_import_keep_detail
import com.peltoche.fyde.resources.folder_import_keep_in
import com.peltoche.fyde.resources.folder_import_keep_root
import com.peltoche.fyde.resources.folder_import_kind
import com.peltoche.fyde.resources.folder_import_kind_other
import com.peltoche.fyde.resources.folder_import_left_out
import com.peltoche.fyde.resources.folder_import_more_folders
import com.peltoche.fyde.resources.folder_import_none
import com.peltoche.fyde.resources.folder_import_one
import com.peltoche.fyde.resources.folder_import_one_detail
import com.peltoche.fyde.resources.folder_import_over_quota
import com.peltoche.fyde.resources.folder_import_pdfs
import com.peltoche.fyde.resources.folder_import_pick_confirm
import com.peltoche.fyde.resources.folder_import_pick_one
import com.peltoche.fyde.resources.folder_import_pick_parent
import com.peltoche.fyde.resources.folder_import_scanning
import com.peltoche.fyde.resources.folder_import_submit
import com.peltoche.fyde.resources.folder_import_title
import com.peltoche.fyde.resources.folder_import_where
import com.peltoche.fyde.resources.import_drop_detail
import com.peltoche.fyde.resources.import_drop_into
import com.peltoche.fyde.resources.import_drop_vault
import com.peltoche.fyde.resources.import_menu_drop_hint
import com.peltoche.fyde.resources.import_menu_files
import com.peltoche.fyde.resources.import_menu_files_detail
import com.peltoche.fyde.resources.import_menu_folder
import com.peltoche.fyde.resources.import_menu_folder_detail
import com.peltoche.fyde.resources.import_review_in_vault
import com.peltoche.fyde.resources.import_review_new_folder
import com.peltoche.fyde.resources.vault_add
import com.peltoche.fyde.resources.vault_import
import com.peltoche.fyde.theme.AppColors
import com.peltoche.fyde.theme.AppDimensions
import com.peltoche.fyde.theme.AppIconSize
import com.peltoche.fyde.theme.AppShapes
import com.peltoche.fyde.theme.AppSpacing
import com.peltoche.fyde.theme.AppTypography
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * What the vault's Import asks `App.kt` for (design proposal 002): picking
 * files or a folder, the folder review's changes and its Import, and what
 * was dropped on the window ([destination] being the folder it was dropped
 * on, or the open page's). [isSupported] is the SDK's rule for which files
 * it takes ([FydeSdk.isSupportedDocument]), for the review's counts.
 */
class ImportCallbacks(
    val onMenuOpenChange: (Boolean) -> Unit = {},
    val onPickFiles: () -> Unit = {},
    val onPickFolder: () -> Unit = {},
    val onReviewChange: (FolderImportReview?) -> Unit = {},
    val onImportFolder: (FolderImportReview, FolderImportSummary) -> Unit = { _, _ -> },
    val onDrop: (dropped: DroppedImport, destination: String?) -> Unit = { _, _ -> },
    val isSupported: (name: String) -> Boolean = { false },
)

/**
 * Import: a "+" circle on phones, a labelled button wider up, opening the
 * menu of what to import (files, or a folder). Paused while offline. The
 * menu's open state is the container's ([VaultUiState.Loaded.importMenuOpen]).
 */
@Composable
internal fun ImportAction(vault: Vault) {
    Box {
        if (LocalAppWindowSizeClass.current == AppWindowSizeClass.Compact) {
            AppCircleButton(
                onClick = { vault.imports.onMenuOpenChange(true) },
                contentDescription = stringResource(Res.string.vault_add),
                enabled = vault.canUpload,
            ) {
                PlusGlyph(modifier = Modifier.size(AppIconSize.md), tint = if (vault.canUpload) AppColors.text else AppColors.textMuted)
            }
        } else {
            AppButton(
                text = stringResource(Res.string.vault_import),
                onClick = { vault.imports.onMenuOpenChange(true) },
                enabled = vault.canUpload,
                leadingIcon = { PlusGlyph(modifier = Modifier.size(AppIconSize.sm), tint = AppColors.onPrimary) },
            )
        }
        ImportMenu(vault, expanded = vault.state.importMenuOpen && vault.canUpload, onDismiss = { vault.imports.onMenuOpenChange(false) })
    }
}

/** An empty state ("No documents yet", "Empty folder") whose Import opens the same menu, under it. */
@Composable
internal fun ImportEmptyState(vault: Vault, title: String, description: String, modifier: Modifier = Modifier, icon: (@Composable () -> Unit)? = null) {
    var open by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        AppEmptyState(
            title = title,
            description = description,
            icon = icon,
            actionLabel = stringResource(Res.string.vault_import).takeIf { vault.canUpload },
            onAction = { open = true }.takeIf { vault.canUpload },
        )
        ImportMenu(vault, expanded = open && vault.canUpload, onDismiss = { open = false })
    }
}

/**
 * Files… or A folder…, each with its line; at Expanded their shortcuts
 * ([VaultShortcuts]), and on desktop a note that dropping works too.
 */
@Composable
private fun ImportMenu(vault: Vault, expanded: Boolean, onDismiss: () -> Unit) {
    val wide = LocalAppWindowSizeClass.current == AppWindowSizeClass.Expanded
    val command = if (getPlatform().usesCommandKey) "⌘" else "Ctrl "
    AppDropdownMenu(expanded = expanded, onDismissRequest = onDismiss, modifier = Modifier.width(ImportMenuWidth)) {
        AppDropdownMenuItem(
            text = stringResource(Res.string.import_menu_files),
            supportingText = stringResource(Res.string.import_menu_files_detail),
            leadingIcon = { tint -> DocumentGlyph(modifier = Modifier.size(AppIconSize.md), tint = tint) },
            shortcut = "${command}O".takeIf { wide },
            onClick = {
                onDismiss()
                vault.imports.onPickFiles()
            },
        )
        AppDropdownMenuItem(
            text = stringResource(Res.string.import_menu_folder),
            supportingText = stringResource(Res.string.import_menu_folder_detail),
            leadingIcon = { tint -> FolderUploadGlyph(modifier = Modifier.size(AppIconSize.md), tint = tint) },
            shortcut = "$command⇧O".takeIf { wide },
            onClick = {
                onDismiss()
                vault.imports.onPickFolder()
            },
        )
        if (getPlatform().isDesktop) {
            AppDivider(modifier = Modifier.padding(vertical = AppSpacing.space2))
            Text(
                text = stringResource(Res.string.import_menu_drop_hint),
                style = AppTypography.caption,
                color = AppColors.textMuted,
                modifier = Modifier.padding(horizontal = AppSpacing.space4, vertical = AppSpacing.space2),
            )
        }
    }
}

private val ImportMenuWidth = 320.dp

/**
 * The folder review (proposal 002): what the picked folder holds, what's
 * left out and where its files go, then Import; or, while [FolderImportReview.picking],
 * the folder picker in its place.
 */
@Composable
internal fun FolderImportSheet(vault: Vault) {
    val review = vault.state.folderImport ?: return
    val folders = LocalVaultFolders.current
    val summary = remember(review, folders) { summarizeFolderImport(review, folders, vault.imports.isSupported) }
    val change = vault.imports.onReviewChange
    val close = { change(null) }
    review.picking?.let { purpose ->
        FolderImportPickSheet(review, purpose, onPick = change, onBack = { change(review.copy(picking = null)) })
        return
    }
    AppBottomSheet(onDismissRequest = close) {
        Column(modifier = Modifier.padding(horizontal = AppSpacing.space5), verticalArrangement = Arrangement.spacedBy(AppSpacing.space4)) {
            SheetHeader(stringResource(Res.string.folder_import_title, review.folderName), close)
            AppGroup {
                AppGroupRow(minHeight = AppDimensions.rowHeightCompact) {
                    FolderFillTile(size = AppDimensions.iconTile, color = null.colors(), shape = AppShapes.iconTile, iconSize = AppIconSize.md) { tint ->
                        FolderGlyph(tint = tint)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = review.folderName, style = AppTypography.bodyEmphasis, color = AppColors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(text = folderCountsLine(review, summary), style = AppTypography.caption, color = AppColors.textMuted)
                    }
                    if (review.folder == null) {
                        CircularProgressIndicator(modifier = Modifier.size(AppIconSize.md), strokeWidth = 2.dp, color = AppColors.primary, trackColor = AppColors.border)
                    }
                }
                if (summary != null && summary.subfolderCount > 0) {
                    AppDivider()
                    AppGroupRow(minHeight = AppDimensions.rowHeightCompact) {
                        AppCheckbox(
                            checked = review.includeSubfolders,
                            onCheckedChange = { change(review.copy(includeSubfolders = it)) },
                            label = pluralStringResource(Res.plurals.folder_import_include, summary.subfolderCount, summary.subfolderCount),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            if (summary != null && summary.leftOut.isNotEmpty()) {
                AppNote(
                    message = pluralStringResource(Res.plurals.folder_import_left_out, summary.leftOut.size, summary.leftOut.size, leftOutKindsLabel(summary.leftOutKinds)),
                    kind = AppNoteKind.Info,
                    icon = { tint -> InfoGlyph(tint = tint) },
                )
            }
            if (summary != null && summary.exceeds(review.roomBytes)) {
                AppNote(
                    message = stringResource(Res.string.folder_import_over_quota, localizedSize(summary.totalBytes), localizedSize(review.roomBytes ?: 0)),
                    kind = AppNoteKind.Warning,
                    icon = { tint -> AlertTriangleGlyph(tint = tint) },
                )
            }
            Text(
                text = stringResource(Res.string.folder_import_where).uppercase(),
                style = AppTypography.overline,
                color = AppColors.textMuted,
                modifier = Modifier.padding(top = AppSpacing.space2),
            )
            AppGroup {
                val option = review.option
                OptionRow(
                    label = stringResource(Res.string.folder_import_keep),
                    detail = stringResource(Res.string.folder_import_keep_detail),
                    selected = option is FolderImportOption.KeepFolders,
                    onSelect = { change(review.copy(option = FolderImportOption.KeepFolders(review.destination))) },
                ) {
                    if (option is FolderImportOption.KeepFolders && summary != null) {
                        KeptFolderTree(review, summary, option.parentId)
                        PlaceLine(
                            text = option.parentId?.let { stringResource(Res.string.folder_import_keep_in, folderPathLabel(it)) }
                                ?: stringResource(Res.string.folder_import_keep_root),
                            onChange = { change(review.copy(picking = FolderImportPick.Parent)) },
                        )
                    }
                }
                AppDivider()
                OptionRow(
                    label = stringResource(Res.string.folder_import_automatic),
                    detail = review.destination?.let { stringResource(Res.string.folder_import_automatic_within, folderPathLabel(it)) }
                        ?: stringResource(Res.string.folder_import_automatic_detail),
                    selected = option is FolderImportOption.Automatic,
                    onSelect = { change(review.copy(option = FolderImportOption.Automatic(review.destination))) },
                )
                AppDivider()
                val oneFolder = (option as? FolderImportOption.OneFolder)?.folderId
                OptionRow(
                    label = stringResource(Res.string.folder_import_one),
                    detail = stringResource(Res.string.folder_import_one_detail).takeIf { oneFolder == null },
                    selected = option is FolderImportOption.OneFolder,
                    onSelect = {
                        change(review.copy(option = FolderImportOption.OneFolder(oneFolder), picking = FolderImportPick.OneFolder.takeIf { oneFolder == null }))
                    },
                ) {
                    if (oneFolder != null) {
                        PlaceLine(text = folderPathLabel(oneFolder), onChange = { change(review.copy(picking = FolderImportPick.OneFolder)) })
                    }
                }
            }
            Text(text = stringResource(Res.string.folder_import_duplicates_note), style = AppTypography.caption, color = AppColors.textMuted)
            val count = summary?.imported?.size ?: 0
            AppButton(
                text = when {
                    summary != null && count == 0 -> stringResource(Res.string.folder_import_none)
                    else -> pluralStringResource(Res.plurals.folder_import_submit, count, count)
                },
                onClick = { if (summary != null) vault.imports.onImportFolder(review, summary) },
                enabled = review.canImport(summary),
                loading = review.folder == null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** "29 PDFs in 3 folders · 41 MB", or "Looking through Housing…" while it's listed. */
@Composable
private fun folderCountsLine(review: FolderImportReview, summary: FolderImportSummary?): String {
    if (summary == null) return stringResource(Res.string.folder_import_scanning, review.folderName)
    val pdfs = summary.imported.size
    val folders = summary.folderCount.coerceAtLeast(1)
    return stringResource(
        Res.string.folder_import_counts,
        pluralStringResource(Res.plurals.folder_import_pdfs, pdfs, pdfs),
        pluralStringResource(Res.plurals.folder_import_folders, folders, folders),
        localizedSize(summary.totalBytes),
    )
}

/** "8 JPG, 3 other". */
@Composable
private fun leftOutKindsLabel(kinds: List<LeftOutKind>): String = kinds.map { kind ->
    kind.extension?.let { stringResource(Res.string.folder_import_kind, kind.count, it) }
        ?: pluralStringResource(Res.plurals.folder_import_kind_other, kind.count, kind.count)
}.joinToString(", ")

/** One of Where they go's choices: a radio, its label and line, then what it shows once picked. */
@Composable
private fun OptionRow(
    label: String,
    detail: String?,
    selected: Boolean,
    onSelect: () -> Unit,
    extra: @Composable () -> Unit = {},
) {
    AppGroupRow(onClick = onSelect, selected = selected, minHeight = AppDimensions.rowHeightCompact) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.space4), verticalAlignment = Alignment.Top) {
                AppRadio(selected = selected, modifier = Modifier.padding(top = 1.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppSpacing.space1)) {
                    Text(text = label, style = AppTypography.bodyEmphasis, color = AppColors.text)
                    detail?.let { Text(text = it, style = AppTypography.caption, color = AppColors.textMuted) }
                    extra()
                }
            }
        }
    }
}

/** Where an option's files go, and Change. */
@Composable
private fun PlaceLine(text: String, onChange: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(text = text, style = AppTypography.caption, color = AppColors.textMuted, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        AppTextButton(text = stringResource(Res.string.folder_import_change), onClick = onChange)
    }
}

/**
 * Keep its folders' preview: each folder it fills, indented by level, with
 * its count of PDFs and whether it's in the vault already or new. A new
 * top-level folder shows the appearance it'll get.
 */
@Composable
private fun KeptFolderTree(review: FolderImportReview, summary: FolderImportSummary, parentId: String?) {
    val folders = LocalVaultFolders.current
    val top = summary.tree.firstOrNull() ?: return
    val appearance = when {
        parentId != null -> folders.appearanceOf(parentId)
        top.existingId != null -> folders.appearanceOf(top.existingId)
        else -> review.newAppearance
    }
    Column(
        modifier = Modifier
            .padding(top = AppSpacing.space2)
            .fillMaxWidth()
            .background(AppColors.surface, AppShapes.card)
            .border(AppDimensions.borderHairline, AppColors.border, AppShapes.card)
            .padding(vertical = AppSpacing.space1),
    ) {
        summary.shownTree.forEach { node ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = AppSpacing.space3 + TreeIndent * node.depth, end = AppSpacing.space3, top = AppSpacing.space2, bottom = AppSpacing.space2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.space3),
            ) {
                FolderFillTile(size = 28.dp, color = appearance.colors(), shape = AppShapes.iconTile, iconSize = AppIconSize.sm) { tint ->
                    if (node.depth == 0 && parentId == null) FolderIconGlyph(appearance?.icon, tint) else FolderGlyph(tint = tint)
                }
                Text(text = node.name, style = AppTypography.body, color = AppColors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (node.count > 0) Text(text = node.count.toString(), style = AppTypography.caption, color = AppColors.textMuted)
                Box(modifier = Modifier.weight(1f))
                if (node.existingId != null) {
                    AppBadge(stringResource(Res.string.import_review_in_vault))
                } else {
                    AppBadge(stringResource(Res.string.import_review_new_folder), variant = AppBadgeVariant.Primary)
                }
            }
        }
        if (summary.hiddenTreeCount > 0) {
            Text(
                text = pluralStringResource(Res.plurals.folder_import_more_folders, summary.hiddenTreeCount, summary.hiddenTreeCount),
                style = AppTypography.caption,
                color = AppColors.textMuted,
                modifier = Modifier.padding(horizontal = AppSpacing.space3, vertical = AppSpacing.space2),
            )
        }
    }
}

private val TreeIndent = 22.dp

/**
 * The review's folder picker: where Keep its folders makes the picked
 * folder ([FolderImportPick.Parent], the top level allowed), or the one
 * folder every file goes into.
 */
@Composable
private fun FolderImportPickSheet(review: FolderImportReview, purpose: FolderImportPick, onPick: (FolderImportReview) -> Unit, onBack: () -> Unit) {
    val option = review.option
    val initial = when (purpose) {
        FolderImportPick.Parent -> FolderChoice((option as? FolderImportOption.KeepFolders)?.parentId)
        FolderImportPick.OneFolder -> (option as? FolderImportOption.OneFolder)?.folderId?.let(::FolderChoice)
    }
    var selected by remember(purpose) { mutableStateOf(initial) }
    AppBottomSheet(onDismissRequest = onBack) {
        Column(modifier = Modifier.padding(horizontal = AppSpacing.space5), verticalArrangement = Arrangement.spacedBy(AppSpacing.space4)) {
            SheetHeader(
                stringResource(if (purpose == FolderImportPick.Parent) Res.string.folder_import_pick_parent else Res.string.folder_import_pick_one),
                onBack,
            )
            FolderPicker(
                excluded = emptySet(),
                current = null,
                selected = selected,
                onSelect = { selected = it },
                startLevel = initial?.folderId?.let { LocalVaultFolders.current[it]?.parentId },
            )
            val choice = selected
            AppButton(
                text = stringResource(Res.string.folder_import_pick_confirm),
                onClick = {
                    if (choice == null) return@AppButton
                    onPick(
                        when (purpose) {
                            FolderImportPick.Parent -> review.copy(option = FolderImportOption.KeepFolders(choice.folderId), picking = null)
                            FolderImportPick.OneFolder -> review.copy(option = FolderImportOption.OneFolder(choice.folderId), picking = null)
                        },
                    )
                },
                // All in one folder needs a folder: the top level isn't one.
                enabled = choice != null && (purpose == FolderImportPick.Parent || choice.folderId != null),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Files or folders dragged over the window (desktop): the content outlined
 * in dashed `primary` on a `primary` wash, with a card saying where they'd
 * go. [folderName] is the open folder's, `null` for the vault.
 */
@Composable
internal fun ImportDropOverlay(folderName: String?, modifier: Modifier = Modifier) {
    val primary = AppColors.primary
    Box(
        modifier = modifier
            .padding(AppSpacing.space4)
            .background(AppColors.selectionSurface.copy(alpha = 0.86f), AppShapes.card)
            .drawBehind {
                val stroke = 2.dp.toPx()
                drawRoundRect(
                    color = primary,
                    style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(shape = AppShapes.dialog, color = AppColors.surfaceElevated, shadowElevation = 6.dp) {
            Column(
                modifier = Modifier.padding(horizontal = AppSpacing.space7, vertical = AppSpacing.space6),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.space2),
            ) {
                Box(
                    modifier = Modifier.size(AppDimensions.iconTileLarge).background(AppColors.selectionSurface, AppShapes.iconTile),
                    contentAlignment = Alignment.Center,
                ) {
                    UploadGlyph(modifier = Modifier.size(AppIconSize.prominent), tint = AppColors.primary)
                }
                Text(
                    text = folderName?.let { stringResource(Res.string.import_drop_into, it) } ?: stringResource(Res.string.import_drop_vault),
                    style = AppTypography.section,
                    color = AppColors.text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = AppSpacing.space2),
                )
                Text(text = stringResource(Res.string.import_drop_detail), style = AppTypography.caption, color = AppColors.textMuted, textAlign = TextAlign.Center)
            }
        }
    }
}
