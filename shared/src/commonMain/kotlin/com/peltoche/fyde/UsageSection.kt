package com.peltoche.fyde

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.peltoche.fyde.components.action.AppRetryButton
import com.peltoche.fyde.components.content.AppGroupCard
import com.peltoche.fyde.components.feedback.AppErrorNote
import com.peltoche.fyde.components.feedback.AppProgressBar
import com.peltoche.fyde.components.feedback.AppSkeleton
import com.peltoche.fyde.resources.Res
import com.peltoche.fyde.resources.usage_at_limit
import com.peltoche.fyde.resources.usage_devices_label
import com.peltoche.fyde.resources.usage_fraction
import com.peltoche.fyde.resources.usage_over_limit
import com.peltoche.fyde.resources.usage_scripts_label
import com.peltoche.fyde.resources.usage_storage_label
import com.peltoche.fyde.theme.AppColors
import com.peltoche.fyde.theme.AppDimensions
import com.peltoche.fyde.theme.AppSpacing
import com.peltoche.fyde.theme.AppTypography
import org.jetbrains.compose.resources.stringResource

/**
 * What [SettingsScreen]'s usage section shows. The caller (see `App.kt`'s
 * `Screen.Settings` branch) owns the [FydeSdk.getUsage] call and maps its
 * result into this state, same split as [SourcesTabUiState]. Fetched every time
 * Settings opens rather than cached: the user's other devices move these
 * figures too.
 */
sealed interface UsageUiState {
    data object Loading : UsageUiState

    data class Failed(val message: String, val onRetry: () -> Unit) : UsageUiState

    data class Loaded(val usage: FydeUsage) : UsageUiState
}

/**
 * How close one figure is to its limit, deciding its meter's color:
 * `primary` while there's room, `warning` from [NEAR_LIMIT_RATIO] and at the
 * limit, `error` past it — which only happens after an admin lowered the
 * limit (see [FydeUsage]).
 */
internal enum class UsageLevel { NORMAL, NEAR, FULL, OVER }

private const val NEAR_LIMIT_RATIO = 0.9

internal fun usageLevel(used: Long, limit: Long): UsageLevel = when {
    used > limit -> UsageLevel.OVER
    used == limit -> UsageLevel.FULL
    used >= limit * NEAR_LIMIT_RATIO -> UsageLevel.NEAR
    else -> UsageLevel.NORMAL
}

/** The filled share of a meter, clamped to the bar: an over-limit figure draws it full. */
internal fun usageFraction(used: Long, limit: Long): Float =
    if (limit <= 0) 1f else (used.toDouble() / limit).coerceIn(0.0, 1.0).toFloat()

/**
 * M6, Usage: one meter per limit, on a card. The limits are the user's own,
 * set by admins outside the app: nothing here changes them.
 */
@Composable
internal fun UsageSection(state: UsageUiState) {
    when (state) {
        UsageUiState.Loading -> UsageSkeleton()
        is UsageUiState.Failed -> {
            AppErrorNote(state.message)
            AppRetryButton(onClick = state.onRetry)
        }
        is UsageUiState.Loaded -> {
            val usage = state.usage
            AppGroupCard {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.space6)) {
                    UsageMeter(
                        label = stringResource(Res.string.usage_storage_label),
                        used = usage.totalSize,
                        limit = usage.maxSize,
                        format = { localizedSize(it) },
                    )
                    UsageMeter(
                        label = stringResource(Res.string.usage_devices_label),
                        used = usage.openSessions.toLong(),
                        limit = usage.maxSessions.toLong(),
                    )
                    UsageMeter(
                        label = stringResource(Res.string.usage_scripts_label),
                        used = usage.enabledScripts.toLong(),
                        limit = usage.maxScripts.toLong(),
                    )
                }
            }
        }
    }
}

/** Shaped like the loaded page (three meters), so it doesn't jump on load. */
@Composable
private fun UsageSkeleton() {
    AppGroupCard {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.space6)) {
            repeat(3) {
                Column {
                    AppSkeleton(Modifier.fillMaxWidth().height(16.dp))
                    Spacer(Modifier.height(AppSpacing.space3))
                    AppSkeleton(Modifier.fillMaxWidth().height(AppDimensions.progressBarHeight))
                }
            }
        }
    }
}

/**
 * One limit: its [label] and "used / limit" on one line, a bar under them,
 * and — once the limit is reached — a caption saying so, so the state never
 * relies on the bar's color alone.
 */
@Composable
private fun UsageMeter(
    label: String,
    used: Long,
    limit: Long,
    format: @Composable (Long) -> String = { it.toString() },
) {
    val level = usageLevel(used, limit)
    val fraction = usageFraction(used, limit)
    val color = when (level) {
        UsageLevel.NORMAL -> AppColors.primary
        UsageLevel.NEAR, UsageLevel.FULL -> AppColors.warning
        UsageLevel.OVER -> AppColors.error
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = AppTypography.bodyEmphasis,
                color = AppColors.text,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(Res.string.usage_fraction, format(used), format(limit)),
                style = AppTypography.data,
                color = AppColors.textMuted,
            )
        }
        Spacer(Modifier.height(AppSpacing.space3))
        AppProgressBar(progress = fraction, color = color, modifier = Modifier.fillMaxWidth())
        when (level) {
            UsageLevel.FULL -> MeterCaption(stringResource(Res.string.usage_at_limit), AppColors.warning)
            UsageLevel.OVER -> MeterCaption(stringResource(Res.string.usage_over_limit), AppColors.error)
            UsageLevel.NORMAL, UsageLevel.NEAR -> Unit
        }
    }
}

@Composable
private fun MeterCaption(text: String, color: Color) {
    Text(
        text = text,
        style = AppTypography.caption,
        color = color,
        modifier = Modifier.padding(top = AppSpacing.space2),
    )
}
