package com.peltoche.fyde

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.peltoche.fyde.components.action.AppIconButton
import com.peltoche.fyde.components.action.AppTextButton
import com.peltoche.fyde.components.content.AppChip
import com.peltoche.fyde.components.content.AppDivider
import com.peltoche.fyde.components.content.AppGroup
import com.peltoche.fyde.components.content.AppGroupRow
import com.peltoche.fyde.components.content.AppSectionTitle
import com.peltoche.fyde.components.feedback.AppErrorNote
import com.peltoche.fyde.components.feedback.AppNote
import com.peltoche.fyde.components.feedback.AppNoteKind
import com.peltoche.fyde.components.form.AppSwitch
import com.peltoche.fyde.components.overlay.AppDialog
import com.peltoche.fyde.icons.AlertCircleGlyph
import com.peltoche.fyde.icons.AlertTriangleGlyph
import com.peltoche.fyde.icons.CheckGlyph
import com.peltoche.fyde.icons.CloseGlyph
import com.peltoche.fyde.icons.EyeGlyph
import com.peltoche.fyde.layout.AppWindowSizeClass
import com.peltoche.fyde.layout.LocalAppWindowSizeClass
import com.peltoche.fyde.resources.Res
import com.peltoche.fyde.resources.cancel
import com.peltoche.fyde.resources.mcp_can_documents
import com.peltoche.fyde.resources.mcp_can_folders
import com.peltoche.fyde.resources.mcp_can_search
import com.peltoche.fyde.resources.mcp_can_similar
import com.peltoche.fyde.resources.mcp_can_title
import com.peltoche.fyde.resources.mcp_cant_delete
import com.peltoche.fyde.resources.mcp_cant_remote
import com.peltoche.fyde.resources.mcp_cant_secrets
import com.peltoche.fyde.resources.mcp_cant_title
import com.peltoche.fyde.resources.mcp_confirm
import com.peltoche.fyde.resources.mcp_confirm_text
import com.peltoche.fyde.resources.mcp_confirm_title
import com.peltoche.fyde.resources.mcp_copied
import com.peltoche.fyde.resources.mcp_copy
import com.peltoche.fyde.resources.mcp_copy_address
import com.peltoche.fyde.resources.mcp_gets_title
import com.peltoche.fyde.resources.mcp_hide_key
import com.peltoche.fyde.resources.mcp_intro
import com.peltoche.fyde.resources.mcp_key_help
import com.peltoche.fyde.resources.mcp_key_new
import com.peltoche.fyde.resources.mcp_key_title
import com.peltoche.fyde.resources.mcp_not_running_lead
import com.peltoche.fyde.resources.mcp_not_running_rest
import com.peltoche.fyde.resources.mcp_other_port
import com.peltoche.fyde.resources.mcp_other_port_help
import com.peltoche.fyde.resources.mcp_running
import com.peltoche.fyde.resources.mcp_setup_claude_code_help
import com.peltoche.fyde.resources.mcp_setup_claude_desktop_help
import com.peltoche.fyde.resources.mcp_setup_cursor_help
import com.peltoche.fyde.resources.mcp_setup_other
import com.peltoche.fyde.resources.mcp_setup_other_help
import com.peltoche.fyde.resources.mcp_setup_title
import com.peltoche.fyde.resources.mcp_show_key
import com.peltoche.fyde.resources.mcp_starting
import com.peltoche.fyde.resources.mcp_switch
import com.peltoche.fyde.resources.mcp_switch_help
import com.peltoche.fyde.resources.mcp_value_off
import com.peltoche.fyde.resources.mcp_value_on
import com.peltoche.fyde.resources.mcp_value_stopped
import com.peltoche.fyde.resources.mcp_warning_lead
import com.peltoche.fyde.resources.mcp_warning_rest
import com.peltoche.fyde.resources.retry
import com.peltoche.fyde.theme.AppColors
import com.peltoche.fyde.theme.AppDimensions
import com.peltoche.fyde.theme.AppIconSize
import com.peltoche.fyde.theme.AppRadius
import com.peltoche.fyde.theme.AppShapes
import com.peltoche.fyde.theme.AppSpacing
import com.peltoche.fyde.theme.AppTypography
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * What Settings' AI assistants page (proposal 002, desktop only) and its menu
 * row show: the local MCP server's state, read by `App.kt` as Settings opens
 * and after each change made here.
 */
sealed interface McpServerUiState {
    data object Loading : McpServerUiState

    /**
     * [server] is null while it's off. [pending] is the change running, if
     * any (the switch and the key's button wait for it); [error] the last
     * change's failure, in the SDK's wording.
     */
    data class Loaded(
        val server: FydeMcpServer?,
        val pending: McpServerChange? = null,
        val error: McpServerError? = null,
    ) : McpServerUiState

    data class Failed(val message: String, val onRetry: () -> Unit) : McpServerUiState
}

/** A change to the local MCP server the page waits for. */
enum class McpServerChange { Enabling, Disabling, RenewingKey }

/** Why a change failed: the SDK's wording, and whether another port is worth offering. */
data class McpServerError(val message: String, val portUnavailable: Boolean)

/**
 * What the page asks `App.kt` to do: enable the server on a port (0 for any
 * free one), disable it, or give it a new key (the SDK issues one each time
 * it's enabled again after being disabled).
 */
class McpServerCallbacks(
    val onEnable: (port: Int) -> Unit = {},
    val onDisable: () -> Unit = {},
    val onNewKey: () -> Unit = {},
)

/** The menu row's value: Off, On in `success`, or Stopped in `error` (enabled but not running); none until it's read. */
@Composable
internal fun McpServerUiState.menuValue(): Pair<String, Color>? {
    val server = (this as? McpServerUiState.Loaded ?: return null).server
    return when {
        server == null -> stringResource(Res.string.mcp_value_off) to AppColors.textMuted
        server.running -> stringResource(Res.string.mcp_value_on) to AppColors.success
        else -> stringResource(Res.string.mcp_value_stopped) to AppColors.error
    }
}

/**
 * Settings › AI assistants (proposal 002): one switch that both enables the
 * local MCP server and has it start with the app; turning it on asks first
 * ([McpConfirmDialog]). On, the address, the connection key (masked until
 * shown) and what to paste into each client ([McpSetupApp]); off, what an
 * assistant can and can't do, and that what it reads leaves the vault. A
 * server enabled but not running (its port taken as the app opened) offers
 * Retry and another port. [defaultPort] is what the switch enables it on.
 */
@Composable
internal fun McpServerPage(state: McpServerUiState, defaultPort: Int, callbacks: McpServerCallbacks) {
    Text(stringResource(Res.string.mcp_intro), style = AppTypography.body, color = AppColors.textMuted)
    Spacer(Modifier.height(AppSpacing.space6))
    when (state) {
        McpServerUiState.Loading -> Unit
        is McpServerUiState.Failed -> {
            AppErrorNote(state.message)
            Spacer(Modifier.height(AppSpacing.space3))
            AppTextButton(text = stringResource(Res.string.retry), onClick = state.onRetry)
        }
        is McpServerUiState.Loaded -> McpServerControls(state, defaultPort, callbacks)
    }
}

@Composable
private fun McpServerControls(state: McpServerUiState.Loaded, defaultPort: Int, callbacks: McpServerCallbacks) {
    val server = state.server
    val pending = state.pending
    var confirming by remember { mutableStateOf(false) }
    val checked = when (pending) {
        McpServerChange.Enabling -> true
        McpServerChange.Disabling -> false
        else -> server != null
    }
    val toggle: () -> Unit = {
        if (checked) {
            callbacks.onDisable()
        } else {
            confirming = true
        }
    }

    AppGroup {
        AppGroupRow(onClick = toggle, enabled = pending == null) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.mcp_switch), style = AppTypography.bodyEmphasis, color = AppColors.text)
                Text(stringResource(Res.string.mcp_switch_help), style = AppTypography.caption, color = AppColors.textMuted)
            }
            AppSwitch(checked = checked, onCheckedChange = { toggle() }, enabled = pending == null)
        }
        when {
            pending == McpServerChange.Enabling || pending == McpServerChange.RenewingKey -> {
                AppDivider()
                AppGroupRow(minHeight = AppDimensions.rowHeightCompact) {
                    CircularProgressIndicator(modifier = Modifier.size(AppIconSize.sm), strokeWidth = 2.dp, color = AppColors.primary)
                    Text(stringResource(Res.string.mcp_starting), style = AppTypography.body, color = AppColors.textMuted)
                }
            }
            pending == null && server?.running == true -> {
                AppDivider()
                McpRunningRow(server)
            }
        }
    }

    if (pending == null && state.error == null && server != null && !server.running) {
        Spacer(Modifier.height(AppSpacing.space4))
        McpFailureNote(
            message = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(stringResource(Res.string.mcp_not_running_lead)) }
                append(" ")
                append(stringResource(Res.string.mcp_not_running_rest, server.port.toString()))
            },
            onRetry = { callbacks.onEnable(server.port) },
            onOtherPort = { callbacks.onEnable(0) },
        )
    }
    state.error?.let { error ->
        Spacer(Modifier.height(AppSpacing.space4))
        if (error.portUnavailable) {
            McpFailureNote(
                message = buildAnnotatedString { append(error.message) },
                onRetry = null,
                onOtherPort = { callbacks.onEnable(0) },
            )
        } else {
            AppErrorNote(error.message)
        }
    }

    if (server != null) McpKeySection(server, enabled = pending == null, onNewKey = callbacks.onNewKey)
    if (server?.running == true && pending == null) McpSetupSection(server)
    if (server == null && pending != McpServerChange.Enabling) McpWhatAssistantsGet()

    if (confirming) {
        AppDialog(
            onDismissRequest = { confirming = false },
            title = stringResource(Res.string.mcp_confirm_title),
            text = stringResource(Res.string.mcp_confirm_text),
            confirmLabel = stringResource(Res.string.mcp_confirm),
            onConfirm = {
                confirming = false
                callbacks.onEnable(defaultPort)
            },
            dismissLabel = stringResource(Res.string.cancel),
            onDismiss = { confirming = false },
        )
    }
}

/** The switch's status line while it serves: a `success` dot, Running, the address, Copy address. */
@Composable
private fun McpRunningRow(server: FydeMcpServer) {
    AppGroupRow(minHeight = AppDimensions.rowHeightCompact) {
        Box(Modifier.size(8.dp).background(AppColors.success, CircleShape))
        Text(stringResource(Res.string.mcp_running), style = AppTypography.bodyEmphasis, color = AppColors.success)
        Text(
            server.url,
            style = AppTypography.data,
            color = AppColors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        CopyTextButton(label = stringResource(Res.string.mcp_copy_address), text = server.url)
    }
}

/** A failure to listen on a port: the note, then Retry (where it's worth it) and Use another port, and what that changes. */
@Composable
private fun McpFailureNote(message: androidx.compose.ui.text.AnnotatedString, onRetry: (() -> Unit)?, onOtherPort: () -> Unit) {
    AppNote(
        message = message,
        kind = AppNoteKind.Error,
        icon = { tint -> AlertCircleGlyph(modifier = Modifier.size(AppIconSize.md), tint = tint) },
    )
    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.space3)) {
        onRetry?.let { AppTextButton(text = stringResource(Res.string.retry), onClick = it) }
        AppTextButton(text = stringResource(Res.string.mcp_other_port), onClick = onOtherPort)
    }
    Text(stringResource(Res.string.mcp_other_port_help), style = AppTypography.caption, color = AppColors.textMuted)
}

/** Connection key: masked until the eye shows it, Copy, and New key above it. */
@Composable
private fun McpKeySection(server: FydeMcpServer, enabled: Boolean, onNewKey: () -> Unit) {
    var revealed by remember(server.token) { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        AppSectionTitle(stringResource(Res.string.mcp_key_title), modifier = Modifier.weight(1f))
        AppTextButton(text = stringResource(Res.string.mcp_key_new), onClick = onNewKey, enabled = enabled)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.space3),
        modifier = Modifier
            .fillMaxWidth()
            .height(AppDimensions.touchTargetMin)
            .border(AppDimensions.borderHairline, AppColors.border, AppShapes.input)
            .background(AppColors.surface, AppShapes.input)
            .padding(start = AppSpacing.space5, end = AppSpacing.space3),
    ) {
        Text(
            if (revealed) server.token else maskedMcpToken(server.token),
            style = AppTypography.data,
            color = AppColors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        AppIconButton(
            onClick = { revealed = !revealed },
            contentDescription = stringResource(if (revealed) Res.string.mcp_hide_key else Res.string.mcp_show_key),
        ) {
            EyeGlyph(modifier = Modifier.size(AppIconSize.md), crossed = revealed)
        }
        CopyTextButton(label = stringResource(Res.string.mcp_copy), text = server.token)
    }
    Spacer(Modifier.height(AppSpacing.space2))
    Text(stringResource(Res.string.mcp_key_help), style = AppTypography.caption, color = AppColors.textMuted)
}

/** Set up an app: one chip per client, what to paste into it (the key masked, copied whole), and where it goes. */
@Composable
private fun McpSetupSection(server: FydeMcpServer) {
    var app by remember { mutableStateOf(McpSetupApp.ClaudeCode) }
    AppSectionTitle(stringResource(Res.string.mcp_setup_title))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.space3),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.space3),
    ) {
        McpSetupApp.entries.forEach { option ->
            AppChip(text = option.label(), selected = option == app, onClick = { app = option })
        }
    }
    Spacer(Modifier.height(AppSpacing.space4))
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.space4),
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, AppRadius.sm)
            .padding(start = AppSpacing.space5, top = AppSpacing.space3, end = AppSpacing.space3, bottom = AppSpacing.space3),
    ) {
        Text(
            mcpSetupSnippet(app, server.url, maskedMcpToken(server.token)),
            style = AppTypography.data,
            color = AppColors.text,
            modifier = Modifier.weight(1f).padding(vertical = AppSpacing.space3),
        )
        CopyTextButton(label = stringResource(Res.string.mcp_copy), text = mcpSetupSnippet(app, server.url, server.token))
    }
    Spacer(Modifier.height(AppSpacing.space2))
    Text(
        stringResource(
            when (app) {
                McpSetupApp.ClaudeCode -> Res.string.mcp_setup_claude_code_help
                McpSetupApp.ClaudeDesktop -> Res.string.mcp_setup_claude_desktop_help
                McpSetupApp.Cursor -> Res.string.mcp_setup_cursor_help
                McpSetupApp.Other -> Res.string.mcp_setup_other_help
            },
        ),
        style = AppTypography.caption,
        color = AppColors.textMuted,
    )
}

@Composable
private fun McpSetupApp.label(): String = when (this) {
    McpSetupApp.ClaudeCode -> "Claude Code"
    McpSetupApp.ClaudeDesktop -> "Claude Desktop"
    McpSetupApp.Cursor -> "Cursor"
    McpSetupApp.Other -> stringResource(Res.string.mcp_setup_other)
}

/** Off: what the SDK's tools let an assistant do and not do, side by side at Expanded, then where what it reads goes. */
@Composable
private fun McpWhatAssistantsGet() {
    AppSectionTitle(stringResource(Res.string.mcp_gets_title))
    val can: @Composable (Modifier) -> Unit = { modifier ->
        McpAbilities(
            title = stringResource(Res.string.mcp_can_title),
            items = listOf(Res.string.mcp_can_search, Res.string.mcp_can_similar, Res.string.mcp_can_documents, Res.string.mcp_can_folders),
            allowed = true,
            modifier = modifier,
        )
    }
    val cant: @Composable (Modifier) -> Unit = { modifier ->
        McpAbilities(
            title = stringResource(Res.string.mcp_cant_title),
            items = listOf(Res.string.mcp_cant_delete, Res.string.mcp_cant_secrets, Res.string.mcp_cant_remote),
            allowed = false,
            modifier = modifier,
        )
    }
    AppGroup {
        if (LocalAppWindowSizeClass.current == AppWindowSizeClass.Expanded) {
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                can(Modifier.weight(1f))
                AppDivider(vertical = true)
                cant(Modifier.weight(1f))
            }
        } else {
            can(Modifier.fillMaxWidth())
            AppDivider()
            cant(Modifier.fillMaxWidth())
        }
    }
    Spacer(Modifier.height(AppSpacing.space5))
    AppNote(
        message = buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(stringResource(Res.string.mcp_warning_lead)) }
            append(" ")
            append(stringResource(Res.string.mcp_warning_rest))
        },
        kind = AppNoteKind.Warning,
        icon = { tint -> AlertTriangleGlyph(modifier = Modifier.size(AppIconSize.md), tint = tint) },
    )
}

@Composable
private fun McpAbilities(
    title: String,
    items: List<org.jetbrains.compose.resources.StringResource>,
    allowed: Boolean,
    modifier: Modifier,
) {
    Column(modifier = modifier.padding(AppSpacing.space5), verticalArrangement = Arrangement.spacedBy(AppSpacing.space3)) {
        Text(title, style = AppTypography.bodyEmphasis, color = AppColors.text)
        items.forEach { item ->
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.space3)) {
                val glyphModifier = Modifier.padding(top = 2.dp).size(AppIconSize.md)
                if (allowed) CheckGlyph(modifier = glyphModifier) else CloseGlyph(modifier = glyphModifier)
                Text(stringResource(item), style = AppTypography.body, color = AppColors.text)
            }
        }
    }
}

/**
 * A text button putting [text] on the clipboard, reading Copied for two
 * seconds after; absent where the platform doesn't copy ([rememberTextCopier]).
 */
@Composable
private fun CopyTextButton(label: String, text: String) {
    val copy = rememberTextCopier() ?: return
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(2_000)
            copied = false
        }
    }
    AppTextButton(
        text = if (copied) stringResource(Res.string.mcp_copied) else label,
        onClick = {
            copy(text)
            copied = true
        },
    )
}
