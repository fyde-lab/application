package com.peltoche.fyde.components.feedback

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.peltoche.fyde.components.action.AppIconButton
import com.peltoche.fyde.components.action.AppTextButton
import com.peltoche.fyde.components.content.AppDivider
import com.peltoche.fyde.icons.AlertCircleGlyph
import com.peltoche.fyde.icons.AlertTriangleGlyph
import com.peltoche.fyde.icons.CloseGlyph
import com.peltoche.fyde.icons.FolderGlyph
import com.peltoche.fyde.icons.InfoGlyph
import com.peltoche.fyde.icons.MinimizeGlyph
import com.peltoche.fyde.icons.RepeatGlyph
import com.peltoche.fyde.icons.UploadGlyph
import com.peltoche.fyde.theme.AppColors
import com.peltoche.fyde.theme.AppDimensions
import com.peltoche.fyde.theme.AppIconSize
import com.peltoche.fyde.theme.AppShapes
import com.peltoche.fyde.theme.AppSpacing
import com.peltoche.fyde.theme.AppTypography

/** The colour an [ImportPanelCount]'s figure is drawn in: [Neutral] (`text`) for what isn't an outcome, the files left out. */
enum class ImportPanelTone { Success, Warning, Error, Neutral }

/** One of the import panel's outcomes ("Added 3"): its [label] carries the meaning, the [tone] colours [value]. */
@Immutable
data class ImportPanelCount(val label: String, val value: Int, val tone: ImportPanelTone)

/** What an [ImportPanelRow] stands for, which picks its mark and its line's colour. */
enum class ImportPanelRowKind { InProgress, Duplicate, Failed, LeftOut }

/**
 * One file in the import panel's list: [name] (after [folder], the folders
 * it sat in, in `textMuted`), the [line] under it (what's happening, or the
 * SDK's wording), and the actions it offers, each left out when `null`:
 * a text [action] (the files left out's Show), Retry and Dismiss. [details]
 * are listed under it, scrolling with the rest (the files left out, shown).
 */
@Immutable
data class ImportPanelRow(
    val key: Any,
    val name: String,
    val line: String,
    val kind: ImportPanelRowKind,
    val folder: String? = null,
    val action: ImportPanelAction? = null,
    val onRetry: (() -> Unit)? = null,
    val onDismiss: (() -> Unit)? = null,
    val details: List<String> = emptyList(),
)

/** A text action in the import panel's header: Stop while importing, Resume once stopped. */
@Immutable
data class ImportPanelAction(val label: String, val onClick: () -> Unit)

/**
 * The import panel (design proposals 001 and 002): what it imports
 * ([source], "Housing folder", above the title when given), [title] ("3
 * remaining · 5 of 8 processed", announced as it changes), the [counts]
 * under it, a progress bar at [progress], then the [rows] needing a look in
 * a group that scrolls past about four rows. Its header holds [action],
 * Reduce ([onReduce]) and, when given, Close ([onClose]). `surfaceElevated`
 * at `AppShapes.dialog` with the snackbar's elevation; the caller sizes and
 * places it.
 */
@Composable
fun ImportPanel(
    title: String,
    counts: List<ImportPanelCount>,
    progress: Float,
    rows: List<ImportPanelRow>,
    reduceDescription: String,
    onReduce: () -> Unit,
    retryDescription: String,
    dismissDescription: String,
    modifier: Modifier = Modifier,
    action: ImportPanelAction? = null,
    closeDescription: String? = null,
    onClose: (() -> Unit)? = null,
    source: String? = null,
) {
    Surface(
        modifier = modifier,
        shape = AppShapes.dialog,
        color = AppColors.surfaceElevated,
        contentColor = AppColors.text,
        shadowElevation = 6.dp,
    ) {
        Column(modifier = Modifier.padding(AppSpacing.space5)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f).padding(end = AppSpacing.space3)) {
                    source?.let { ImportSourceLine(it) }
                    Text(
                        text = title,
                        style = AppTypography.bodyEmphasis,
                        color = AppColors.text,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    ImportCounts(counts)
                }
                Row(
                    modifier = Modifier.offset(x = AppSpacing.space3, y = -AppSpacing.space3),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    action?.let { AppTextButton(text = it.label, onClick = it.onClick) }
                    AppIconButton(onClick = onReduce, contentDescription = reduceDescription) {
                        MinimizeGlyph(modifier = Modifier.size(AppIconSize.md), tint = AppColors.textMuted)
                    }
                    if (onClose != null && closeDescription != null) {
                        AppIconButton(onClick = onClose, contentDescription = closeDescription) {
                            CloseGlyph(modifier = Modifier.size(AppIconSize.sm), tint = AppColors.textMuted)
                        }
                    }
                }
            }
            AppProgressBar(progress = progress, modifier = Modifier.padding(top = AppSpacing.space4).fillMaxWidth())
            if (rows.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .padding(top = AppSpacing.space4)
                        .fillMaxWidth()
                        .clip(AppShapes.card)
                        .background(AppColors.surface)
                        .border(AppDimensions.borderHairline, AppColors.border, AppShapes.card)
                        .heightIn(max = AppDimensions.importPanelListMaxHeight)
                        .verticalScroll(rememberScrollState()),
                ) {
                    rows.forEachIndexed { i, row ->
                        if (i > 0) AppDivider()
                        ImportRow(row, retryDescription, dismissDescription)
                    }
                }
            }
        }
    }
}

/** "Added 3 · Duplicates 1 · Errors 1": muted labels, each figure SemiBold in its tone; a pair never breaks across lines. */
@Composable
private fun ImportCounts(counts: List<ImportPanelCount>) {
    val colors = mapOf(
        ImportPanelTone.Success to AppColors.success,
        ImportPanelTone.Warning to AppColors.warning,
        ImportPanelTone.Error to AppColors.error,
        ImportPanelTone.Neutral to AppColors.text,
    )
    val text = buildAnnotatedString {
        counts.forEachIndexed { i, count ->
            if (i > 0) append(" · ")
            append(count.label)
            append(NO_BREAK_SPACE)
            withStyle(SpanStyle(color = colors.getValue(count.tone), fontWeight = FontWeight.SemiBold)) {
                append(count.value.toString())
            }
        }
    }
    Text(
        text = text,
        style = AppTypography.caption,
        color = AppColors.textMuted,
        modifier = Modifier.padding(top = AppSpacing.space1),
    )
}

@Composable
private fun ImportRow(row: ImportPanelRow, retryDescription: String, dismissDescription: String) {
    ImportRowLine(row, retryDescription, dismissDescription)
    if (row.details.isNotEmpty()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(
                start = AppSpacing.space4 + AppIconSize.md + AppSpacing.space4,
                end = AppSpacing.space4,
                bottom = AppSpacing.space3,
            ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.space1),
        ) {
            row.details.forEach { detail ->
                Text(text = detail, style = AppTypography.caption, color = AppColors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** "Housing folder": what the batch imports, with a folder glyph, above the panel's title. */
@Composable
private fun ImportSourceLine(source: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.space2),
        modifier = Modifier.padding(bottom = AppSpacing.space1),
    ) {
        FolderGlyph(modifier = Modifier.size(AppIconSize.sm), tint = AppColors.textMuted)
        Text(text = source, style = AppTypography.caption, color = AppColors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ImportRowLine(row: ImportPanelRow, retryDescription: String, dismissDescription: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppDimensions.rowHeightCompact)
            .padding(start = AppSpacing.space4, end = AppSpacing.space2, top = AppSpacing.space3, bottom = AppSpacing.space3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.space4),
    ) {
        Box(modifier = Modifier.size(AppIconSize.md), contentAlignment = Alignment.Center) {
            when (row.kind) {
                ImportPanelRowKind.InProgress -> CircularProgressIndicator(
                    modifier = Modifier.size(AppIconSize.md - 2.dp),
                    strokeWidth = 2.dp,
                    color = AppColors.primary,
                    trackColor = AppColors.border,
                )
                ImportPanelRowKind.Duplicate -> AlertTriangleGlyph(modifier = Modifier.fillMaxSize(), tint = AppColors.warning)
                ImportPanelRowKind.Failed -> AlertCircleGlyph(modifier = Modifier.fillMaxSize(), tint = AppColors.error)
                ImportPanelRowKind.LeftOut -> InfoGlyph(modifier = Modifier.fillMaxSize(), tint = AppColors.textMuted)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = buildAnnotatedString {
                    row.folder?.let { folder ->
                        withStyle(SpanStyle(color = AppColors.textMuted, fontWeight = FontWeight.Normal)) { append(folder + FOLDER_SEPARATOR) }
                    }
                    append(row.name)
                },
                style = AppTypography.bodyEmphasis,
                color = AppColors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = row.line,
                style = AppTypography.caption,
                color = if (row.kind == ImportPanelRowKind.Failed) AppColors.error else AppColors.textMuted,
            )
        }
        row.action?.let { AppTextButton(text = it.label, onClick = it.onClick) }
        row.onRetry?.let { onRetry ->
            AppIconButton(onClick = onRetry, contentDescription = retryDescription) {
                RepeatGlyph(modifier = Modifier.size(AppIconSize.md), tint = AppColors.textMuted)
            }
        }
        row.onDismiss?.let { onDismiss ->
            AppIconButton(onClick = onDismiss, contentDescription = dismissDescription) {
                CloseGlyph(modifier = Modifier.size(AppIconSize.sm), tint = AppColors.textMuted)
            }
        }
    }
}

/**
 * The import panel reduced (design proposal 001): a 56dp `surfaceElevated`
 * circle holding the upload glyph, a 3dp ring filling at [progress] (none
 * when `null`), and a count on its top-left, [count] in `primary`, or
 * `error` with [isError]. One button for screen readers, read as
 * [contentDescription].
 */
@Composable
fun ImportButton(
    progress: Float?,
    count: Int,
    isError: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ring = AppColors.primary
    val track = AppColors.border
    Box(
        modifier = modifier
            .size(AppDimensions.importButton)
            .clearAndSetSemantics {
                this.contentDescription = contentDescription
                role = Role.Button
            },
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            color = AppColors.surfaceElevated,
            shadowElevation = 6.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (progress != null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val width = 3.dp.toPx()
                        val inset = width / 2f
                        val arcSize = Size(size.width - width, size.height - width)
                        drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(width))
                        drawArc(ring, -90f, 360f * progress.coerceIn(0f, 1f), false, Offset(inset, inset), arcSize, style = Stroke(width, cap = StrokeCap.Butt))
                    }
                }
                UploadGlyph(modifier = Modifier.size(AppIconSize.prominent), tint = AppColors.primary)
            }
        }
        if (count > 0) {
            CountBadge(
                count = count,
                fill = if (isError) AppColors.error else AppColors.primary,
                ink = if (isError) AppColors.onError else AppColors.onPrimary,
                modifier = Modifier.align(Alignment.TopStart).offset(x = -AppSpacing.space2, y = -AppSpacing.space2),
            )
        }
    }
}

/** A filled count disc ringed in `background`, so it stands out over whatever the button floats on. */
@Composable
private fun CountBadge(count: Int, fill: Color, ink: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .sizeIn(minWidth = 22.dp, minHeight = 22.dp)
            .border(AppDimensions.borderFocus, AppColors.background, CircleShape)
            .padding(AppDimensions.borderFocus / 2)
            .background(fill, CircleShape)
            .padding(horizontal = AppSpacing.space2),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = count.toString(),
            style = AppTypography.micro.copy(fontWeight = FontWeight.SemiBold),
            color = ink,
            textAlign = TextAlign.Center,
        )
    }
}

private const val NO_BREAK_SPACE = '\u00A0'

/** Between a row's folders and its name, as the vault's paths read. */
private const val FOLDER_SEPARATOR = " › "
