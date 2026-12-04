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
        ),
        progress = progress,
        rows = batch.rows.map { file -> rowOf(file, queue) },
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

@Composable
private fun rowOf(file: ImportFile, queue: ImportQueue): ImportPanelRow = when (val state = file.state) {
    ImportFileState.Duplicate -> ImportPanelRow(
        key = file.id,
        name = file.name,
        line = stringResource(Res.string.import_duplicate),
        kind = ImportPanelRowKind.Duplicate,
        onDismiss = { queue.dismiss(file.id) },
    )
    is ImportFileState.Failed -> ImportPanelRow(
        key = file.id,
        name = file.name,
        line = state.message,
        kind = ImportPanelRowKind.Failed,
        onRetry = if (state.retryable) ({ queue.retry(file.id) }) else null,
        onDismiss = { queue.dismiss(file.id) },
    )
    else -> ImportPanelRow(
        key = file.id,
        name = file.name,
        line = stringResource(Res.string.import_in_progress),
        kind = ImportPanelRowKind.InProgress,
    )
}
