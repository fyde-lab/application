package com.peltoche.fyde

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import com.peltoche.fyde.components.feedback.ImportButton
import com.peltoche.fyde.components.feedback.ImportPanel
import com.peltoche.fyde.components.feedback.ImportPanelAction
import com.peltoche.fyde.components.feedback.ImportPanelCount
import com.peltoche.fyde.components.feedback.ImportPanelRow
import com.peltoche.fyde.components.feedback.ImportPanelRowKind
import com.peltoche.fyde.components.feedback.ImportPanelTone
import com.peltoche.fyde.components.navigation.SystemBackHandler
import com.peltoche.fyde.layout.AppWindowSizeClass
import com.peltoche.fyde.resources.Res
import com.peltoche.fyde.resources.import_added
import com.peltoche.fyde.resources.import_button_done
import com.peltoche.fyde.resources.import_button_running
import com.peltoche.fyde.resources.import_close
import com.peltoche.fyde.resources.import_dismiss
import com.peltoche.fyde.resources.import_done
import com.peltoche.fyde.resources.import_duplicate
import com.peltoche.fyde.resources.import_duplicates
import com.peltoche.fyde.resources.import_errors
import com.peltoche.fyde.resources.import_in_progress
import com.peltoche.fyde.resources.import_left_out
import com.peltoche.fyde.resources.import_left_out_hide
import com.peltoche.fyde.resources.import_left_out_line
import com.peltoche.fyde.resources.import_left_out_row
import com.peltoche.fyde.resources.import_left_out_show
import com.peltoche.fyde.resources.import_preparing_folders
import com.peltoche.fyde.resources.import_source_both
import com.peltoche.fyde.resources.import_source_files
import com.peltoche.fyde.resources.import_source_folder
import com.peltoche.fyde.resources.import_source_folders
import com.peltoche.fyde.resources.import_progress
import com.peltoche.fyde.resources.import_reduce
import com.peltoche.fyde.resources.import_resume
import com.peltoche.fyde.resources.import_stop
import com.peltoche.fyde.resources.import_stopped
import com.peltoche.fyde.resources.retry
import com.peltoche.fyde.theme.AppDimensions
import com.peltoche.fyde.theme.AppSpacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * [queue]'s batch as the import panel, or its button once reduced; nothing
 * while no batch is open. Shown by [TopLevelScaffold] in its floating
 * action slot, so it sits above the bottom bar at Compact and the snackbar
 * stacks above it. [windowSizeClass] is the window's own (not the
 * content's): at Compact the panel spans the window less its margins,
 * wider it's [AppDimensions.importPanelWidth], kept as far from the content's
 * corner as the screen margin. While it's open, the system back gesture
 * reduces it.
 */
@Composable
internal fun ImportPanelHost(queue: ImportQueue, windowSizeClass: AppWindowSizeClass) {
    val batch = queue.batch ?: return
    // The slot already keeps 16dp from the edges; the rest of the screen margin.
    val inset: Dp = when (windowSizeClass) {
        AppWindowSizeClass.Compact -> Dp(0f)
        AppWindowSizeClass.Medium -> AppSpacing.space7 - AppSpacing.space5
        AppWindowSizeClass.Expanded -> AppSpacing.space8 - AppSpacing.space5
    }
    val placement = Modifier.padding(end = inset, bottom = inset)
    val progress = if (batch.total == 0) 0f else batch.processed.toFloat() / batch.total
    if (!queue.expanded) {
        ImportButton(
            progress = if (batch.isFinished) null else progress,
            count = if (batch.isFinished) batch.needingLook else batch.remaining,
            isError = batch.isFinished,
            contentDescription = if (batch.isFinished) {
                pluralStringResource(Res.plurals.import_button_done, batch.needingLook, batch.needingLook)
            } else {
                stringResource(Res.string.import_button_running, batch.remaining, batch.processed, batch.total)
            },
            onClick = { queue.expanded = true },
            modifier = placement,
        )
        return
    }
    SystemBackHandler { queue.expanded = false }
    val width = when (windowSizeClass) {
        AppWindowSizeClass.Compact -> LocalWindowInfo.current.containerDpSize.width - AppSpacing.space5 * 2
        else -> AppDimensions.importPanelWidth
    }
    val stopped = batch.stopped && !batch.isFinished
    ImportPanel(
        title = when {
            batch.isFinished -> stringResource(Res.string.import_done, batch.processed, batch.total)
            stopped -> stringResource(Res.string.import_stopped, batch.processed, batch.total)
            else -> stringResource(Res.string.import_progress, batch.remaining, batch.processed, batch.total)
        },
        counts = listOf(
            ImportPanelCount(stringResource(Res.string.import_added), batch.added, ImportPanelTone.Success),
            ImportPanelCount(stringResource(Res.string.import_duplicates), batch.duplicates, ImportPanelTone.Warning),
            ImportPanelCount(stringResource(Res.string.import_errors), batch.errors, ImportPanelTone.Error),
        ) + listOfNotNull(
            ImportPanelCount(stringResource(Res.string.import_left_out), batch.leftOut.size, ImportPanelTone.Neutral)
                .takeIf { batch.leftOut.isNotEmpty() },
        ),
        progress = progress,
        rows = listOfNotNull(batch.creating?.let { creatingRow(it, batch) }) +
            batch.rows.map { file -> rowOf(file, queue) } +
            listOfNotNull(leftOutRow(batch, queue).takeIf { batch.showsLeftOut }),
        source = sourceLabel(batch.origins),
        reduceDescription = stringResource(Res.string.import_reduce),
        onReduce = { queue.expanded = false },
        retryDescription = stringResource(Res.string.retry),
        dismissDescription = stringResource(Res.string.import_dismiss),
        action = when {
            batch.isFinished -> null
            stopped -> ImportPanelAction(stringResource(Res.string.import_resume), queue::resume)
            else -> ImportPanelAction(stringResource(Res.string.import_stop), queue::stop)
        },
        // Closing drops what isn't started, so it's offered only once nothing is in progress.
        closeDescription = stringResource(Res.string.import_close),
        onClose = if (batch.current == null && (batch.isFinished || batch.stopped)) queue::close else null,
        modifier = placement.width(width),
    )
}

/**
 * What the batch imports, above the panel's title: "Housing folder" for one
 * folder, "2 folders and 3 files" for more; nothing for files alone, as
 * before folders could be imported.
 */
@Composable
private fun sourceLabel(origins: List<ImportOrigin>): String? {
    val folders = origins.filterIsInstance<ImportOrigin.Folder>()
    val files = origins.filterIsInstance<ImportOrigin.Files>().sumOf { it.count }
    return when {
        folders.isEmpty() -> null
        folders.size == 1 && files == 0 -> stringResource(Res.string.import_source_folder, folders.single().name)
        files == 0 -> pluralStringResource(Res.plurals.import_source_folders, folders.size, folders.size)
        else -> stringResource(
            Res.string.import_source_both,
            pluralStringResource(Res.plurals.import_source_folders, folders.size, folders.size),
            pluralStringResource(Res.plurals.import_source_files, files, files),
        )
    }
}

/** A Keep its folders import finding or making its folders, before its first upload. */
@Composable
private fun creatingRow(plan: FolderPlan, batch: ImportBatch): ImportPanelRow {
    val name = plan.paths.firstOrNull()?.firstOrNull()
        ?: batch.origins.filterIsInstance<ImportOrigin.Folder>().lastOrNull()?.name.orEmpty()
    return ImportPanelRow(
        key = "plan-${plan.id}",
        name = name,
        line = stringResource(Res.string.import_preparing_folders),
        kind = ImportPanelRowKind.InProgress,
    )
}

/** The files picked folders held that the SDK won't take, as one row; Show lists them under it. */
@Composable
private fun leftOutRow(batch: ImportBatch, queue: ImportQueue): ImportPanelRow {
    val count = batch.leftOut.size
    return ImportPanelRow(
        key = "left-out",
        name = pluralStringResource(Res.plurals.import_left_out_row, count, count),
        line = stringResource(Res.string.import_left_out_line),
        kind = ImportPanelRowKind.LeftOut,
        action = if (batch.leftOutShown) {
            ImportPanelAction(stringResource(Res.string.import_left_out_hide)) { queue.showLeftOut(false) }
        } else {
            ImportPanelAction(stringResource(Res.string.import_left_out_show)) { queue.showLeftOut(true) }
        },
        onDismiss = queue::dismissLeftOut,
        details = if (batch.leftOutShown) batch.leftOut.map { (it.folderPath + it.name).joinToString(FOLDER_PATH_SEPARATOR) } else emptyList(),
    )
}

/** "Energy › Insurance": the folders a file sat in below its picked folder, `null` for one at its top or picked alone. */
private fun folderOf(file: ImportFile): String? = file.folderPath.takeIf { it.isNotEmpty() }?.joinToString(FOLDER_PATH_SEPARATOR)

@Composable
private fun rowOf(file: ImportFile, queue: ImportQueue): ImportPanelRow = when (val state = file.state) {
    ImportFileState.Duplicate -> ImportPanelRow(
        key = file.id,
        name = file.name,
        folder = folderOf(file),
        line = stringResource(Res.string.import_duplicate),
        kind = ImportPanelRowKind.Duplicate,
        onDismiss = { queue.dismiss(file.id) },
    )
    is ImportFileState.Failed -> ImportPanelRow(
        key = file.id,
        name = file.name,
        folder = folderOf(file),
        line = state.message,
        kind = ImportPanelRowKind.Failed,
        onRetry = if (state.retryable) ({ queue.retry(file.id) }) else null,
        onDismiss = { queue.dismiss(file.id) },
    )
    else -> ImportPanelRow(
        key = file.id,
        name = file.name,
        folder = folderOf(file),
        line = stringResource(Res.string.import_in_progress),
        kind = ImportPanelRowKind.InProgress,
    )
}
