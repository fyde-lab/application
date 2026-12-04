package com.peltoche.fyde.components.feedback

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.peltoche.fyde.components.action.AppIconButton
import com.peltoche.fyde.components.action.AppTextButton
import com.peltoche.fyde.icons.CloseGlyph
import com.peltoche.fyde.resources.Res
import com.peltoche.fyde.resources.snackbar_dismiss
import com.peltoche.fyde.theme.AppColors
import com.peltoche.fyde.theme.AppShapes
import org.jetbrains.compose.resources.stringResource

/**
 * Transient toast host. State is hoisted via [SnackbarHostState] — M3's own
 * mechanism, not a new one of ours — which the caller creates/remembers and
 * drives with `showSnackbar(...)`; this component only renders it, styled
 * to the theme.
 *
 * Every snackbar gets a close button, whatever its visuals'
 * `withDismissAction` says: otherwise a snackbar sits over the content until
 * it times out. A caller giving an `actionLabel` must also pass a finite
 * `duration`: M3 then defaults it to `Indefinite`, which never times out.
 */
@Composable
fun AppSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        val actionLabel = data.visuals.actionLabel
        Snackbar(
            action = actionLabel?.let { { AppTextButton(text = it, onClick = data::performAction) } },
            dismissAction = {
                AppIconButton(onClick = data::dismiss, contentDescription = stringResource(Res.string.snackbar_dismiss)) {
                    CloseGlyph(modifier = Modifier.size(14.dp))
                }
            },
            shape = AppShapes.dialog,
            containerColor = AppColors.surfaceElevated,
            contentColor = AppColors.text,
            actionContentColor = AppColors.primary,
            dismissActionContentColor = AppColors.textMuted,
        ) {
            Text(data.visuals.message)
        }
    }
}
