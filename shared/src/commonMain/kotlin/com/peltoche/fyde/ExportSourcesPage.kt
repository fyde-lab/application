package com.peltoche.fyde

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.peltoche.fyde.components.action.AppButton
import com.peltoche.fyde.components.action.AppTextButton
import com.peltoche.fyde.components.content.AppDivider
import com.peltoche.fyde.components.content.AppGroup
import com.peltoche.fyde.components.content.AppGroupRow
import com.peltoche.fyde.components.content.AppSectionTitle
import com.peltoche.fyde.components.feedback.AppErrorNote
import com.peltoche.fyde.components.feedback.AppNote
import com.peltoche.fyde.components.feedback.AppNoteKind
import com.peltoche.fyde.components.form.AppCheckbox
import com.peltoche.fyde.components.form.AppSwitch
import com.peltoche.fyde.components.form.AppTextField
import com.peltoche.fyde.icons.CheckGlyph
import com.peltoche.fyde.icons.InfoGlyph
import com.peltoche.fyde.icons.KeyGlyph
import com.peltoche.fyde.layout.AppWindowSizeClass
import com.peltoche.fyde.layout.LocalAppWindowSizeClass
import com.peltoche.fyde.resources.Res
import com.peltoche.fyde.resources.deselect_all
import com.peltoche.fyde.resources.export_sources_accounts_title
import com.peltoche.fyde.resources.export_sources_failed
import com.peltoche.fyde.resources.export_sources_file_name
import com.peltoche.fyde.resources.export_sources_file_password
import com.peltoche.fyde.resources.export_sources_include_passwords
import com.peltoche.fyde.resources.export_sources_include_passwords_help
import com.peltoche.fyde.resources.export_sources_intro
import com.peltoche.fyde.resources.export_sources_no_passwords_note
import com.peltoche.fyde.resources.export_sources_password_confirm
import com.peltoche.fyde.resources.export_sources_password_new
import com.peltoche.fyde.resources.export_sources_save_failed
import com.peltoche.fyde.resources.export_sources_submit
import com.peltoche.fyde.resources.export_sources_submitting
import com.peltoche.fyde.resources.export_sources_warning_lead
import com.peltoche.fyde.resources.export_sources_warning_rest
import com.peltoche.fyde.resources.passwords_mismatch
import com.peltoche.fyde.resources.retry
import com.peltoche.fyde.resources.select_all
import com.peltoche.fyde.theme.AppColors
import com.peltoche.fyde.theme.AppDimensions
import com.peltoche.fyde.theme.AppIconSize
import com.peltoche.fyde.theme.AppSpacing
import com.peltoche.fyde.theme.AppTypography
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What Settings' Export my sources page and its menu row show, loaded by `App.kt` as Settings opens. */
sealed interface ExportSourcesUiState {
    data object Loading : ExportSourcesUiState

    /** Every account of the vault (the sources Fyde still offers), and the folders they file into. */
    data class Loaded(val accounts: List<SourceAccount>, val folders: VaultFolders) : ExportSourcesUiState

    data class Failed(val message: String, val onRetry: () -> Unit) : ExportSourcesUiState
}

/** How many accounts the menu row counts, `null` while there's no figure (or no account: the row hides). */
internal val ExportSourcesUiState.accountCount: Int?
    get() = (this as? ExportSourcesUiState.Loaded)?.accounts?.size?.takeIf { it > 0 }

/**
 * Settings' Export my sources (proposal 001's `settings-export-sources`):
 * the accounts to include (all ticked), whether their passwords go too, the
 * file's own password with the SDK's strength meter and its confirmation,
 * the warning, and Export n accounts. [exportSources] has the SDK write the
 * encrypted file (refusing a weak password, as it rates them), then the
 * platform's save dialog proposes `fyde-sources-<date>.fydesources`; once
 * saved, [onExported] gets how many accounts went (`App.kt` goes back to the
 * menu with a snackbar). Cancelling the dialog keeps the page as it was. At
 * Compact ([pinnedButton]) the button is pinned under the scrolling form.
 * Android keeps the page out of screenshots ([ScreenshotGuard]).
 */
@Composable
internal fun ExportSourcesPage(
    state: ExportSourcesUiState,
    analyzePassword: suspend (String) -> Result<FydePasswordAnalysis>,
    exportSources: suspend (installationIds: List<String>, includeSecrets: Boolean, password: String) -> Result<ByteArray>,
    onExported: (accounts: Int) -> Unit,
    pinnedButton: Boolean,
    header: @Composable ColumnScope.() -> Unit = {},
) {
    ScreenshotGuard()
    val accounts = (state as? ExportSourcesUiState.Loaded)?.accounts.orEmpty()
    var unticked by remember { mutableStateOf<Set<String>>(emptySet()) }
    var includePasswords by remember { mutableStateOf(true) }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var confirmBlurred by remember { mutableStateOf(false) }
    var submitAttempted by remember { mutableStateOf(false) }
    var analyzedFor by remember { mutableStateOf<String?>(null) }
    var analysis by remember { mutableStateOf<FydePasswordAnalysis?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(password) {
        // Without a verdict (the SDK failed to give one), the SDK still checks on export.
        analysis = if (password.isEmpty()) null else analyzePassword(password).getOrNull()
        analyzedFor = password
    }

    val ticked = accounts.filter { it.installationId !in unticked }
    val matches = confirm == password
    val accepted = analyzedFor == password && analysis?.isAccepted != false
    val canSubmit = !busy && ticked.isNotEmpty() && password.isNotEmpty() && matches && accepted
    val showMismatch = (confirmBlurred || submitAttempted) && confirm.isNotEmpty() && !matches

    val scope = rememberCoroutineScope()
    var exportingCount by remember { mutableStateOf(0) }
    val saveFailed = stringResource(Res.string.export_sources_save_failed)
    val saver = rememberDocumentSaver { _, saved ->
        busy = false
        when (saved) {
            true -> {
                password = ""
                confirm = ""
                onExported(exportingCount)
            }
            false -> error = saveFailed
            null -> Unit
        }
    }
    val fileName = stringResource(Res.string.export_sources_file_name, todayIso())
    val submit: () -> Unit = {
        submitAttempted = true
        if (canSubmit) {
            busy = true
            error = null
            exportingCount = ticked.size
            scope.launch {
                exportSources(ticked.map { it.installationId }, includePasswords, password).fold(
                    onSuccess = { bytes -> saver(fileName, bytes) },
                    onFailure = {
                        busy = false
                        error = getString(Res.string.export_sources_failed, it.userMessage())
                    },
                )
            }
        }
    }

    val form: @Composable ColumnScope.() -> Unit = {
        Text(stringResource(Res.string.export_sources_intro), style = AppTypography.body, color = AppColors.textMuted)
        when (state) {
            ExportSourcesUiState.Loading -> Unit
            is ExportSourcesUiState.Failed -> {
                Spacer(Modifier.height(AppSpacing.space5))
                AppErrorNote(state.message)
                Spacer(Modifier.height(AppSpacing.space3))
                AppTextButton(text = stringResource(Res.string.retry), onClick = state.onRetry)
            }
            is ExportSourcesUiState.Loaded -> CompositionLocalProvider(LocalVaultFolders provides state.folders) {
                ExportAccounts(
                    accounts = accounts,
                    ticked = ticked.map { it.installationId }.toSet(),
                    enabled = !busy,
                    onToggle = { id -> unticked = if (id in unticked) unticked - id else unticked + id },
                    onAll = { all -> unticked = if (all) emptySet() else accounts.map { it.installationId }.toSet() },
                )
            }
        }
        Spacer(Modifier.height(AppSpacing.space5))
        AppGroup {
            AppGroupRow(onClick = { includePasswords = !includePasswords }, enabled = !busy) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(Res.string.export_sources_include_passwords), style = AppTypography.bodyEmphasis, color = AppColors.text)
                    Text(stringResource(Res.string.export_sources_include_passwords_help), style = AppTypography.caption, color = AppColors.textMuted)
                }
                AppSwitch(checked = includePasswords, onCheckedChange = { includePasswords = it }, enabled = !busy)
            }
        }
        AppSectionTitle(stringResource(Res.string.export_sources_file_password))
        val newField: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier = modifier) {
                AppTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(Res.string.export_sources_password_new),
                    enabled = !busy,
                    isPassword = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
                analysis?.takeIf { password.isNotEmpty() }?.let {
                    Spacer(Modifier.height(AppSpacing.space3))
                    PasswordStrengthMeter(it.strength.toPasswordStrength(), it.length)
                }
            }
        }
        val confirmField: @Composable (Modifier) -> Unit = { modifier ->
            AppTextField(
                value = confirm,
                onValueChange = { confirm = it },
                label = stringResource(Res.string.export_sources_password_confirm),
                enabled = !busy,
                isPassword = true,
                revealable = false,
                trailingIcon = if (confirm.isNotEmpty() && matches) {
                    { CheckGlyph(modifier = Modifier.size(AppIconSize.md)) }
                } else {
                    null
                },
                errorText = if (showMismatch) stringResource(Res.string.passwords_mismatch) else null,
                modifier = modifier.onFocusChanged { if (!it.hasFocus && confirm.isNotEmpty()) confirmBlurred = true },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { submit() }),
            )
        }
        if (LocalAppWindowSizeClass.current == AppWindowSizeClass.Compact) {
            newField(Modifier.fillMaxWidth())
            Spacer(Modifier.height(AppSpacing.space5))
            confirmField(Modifier.fillMaxWidth())
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.space5), verticalAlignment = Alignment.Top) {
                newField(Modifier.weight(1f))
                confirmField(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(AppSpacing.space5))
        if (includePasswords) {
            val lead = stringResource(Res.string.export_sources_warning_lead)
            val rest = stringResource(Res.string.export_sources_warning_rest)
            AppNote(
                message = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(lead) }
                    append(" ")
                    append(rest)
                },
                kind = AppNoteKind.Warning,
                icon = { tint -> KeyGlyph(modifier = Modifier.size(AppIconSize.md), tint = tint) },
            )
        } else {
            AppNote(
                message = stringResource(Res.string.export_sources_no_passwords_note),
                kind = AppNoteKind.Info,
                icon = { tint -> InfoGlyph(modifier = Modifier.size(AppIconSize.md), tint = tint) },
            )
        }
        error?.let {
            Spacer(Modifier.height(AppSpacing.space4))
            AppErrorNote(it)
        }
    }
    val button: @Composable () -> Unit = {
        AppButton(
            text = pluralStringResource(Res.plurals.export_sources_submit, ticked.size, ticked.size),
            onClick = submit,
            enabled = canSubmit,
            loading = busy,
            loadingText = stringResource(Res.string.export_sources_submitting),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (pinnedButton) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                header()
                form()
                Spacer(Modifier.height(AppSpacing.space6))
            }
            Box(modifier = Modifier.fillMaxWidth().padding(top = AppSpacing.space4, bottom = AppSpacing.space5)) {
                button()
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth()) {
            header()
            form()
            Spacer(Modifier.height(AppSpacing.space6))
            button()
        }
    }
}

/** The Accounts list: a checkbox per account, Deselect all / Select all above it. */
@Composable
private fun ExportAccounts(
    accounts: List<SourceAccount>,
    ticked: Set<String>,
    enabled: Boolean,
    onToggle: (String) -> Unit,
    onAll: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        AppSectionTitle(stringResource(Res.string.export_sources_accounts_title), modifier = Modifier.weight(1f))
        val allTicked = ticked.size == accounts.size
        AppTextButton(
            text = stringResource(if (allTicked) Res.string.deselect_all else Res.string.select_all),
            onClick = { onAll(!allTicked) },
            enabled = enabled,
        )
    }
    val wide = LocalAppWindowSizeClass.current != AppWindowSizeClass.Compact
    AppGroup {
        accounts.forEachIndexed { index, account ->
            if (index > 0) AppDivider()
            AppGroupRow(
                minHeight = AppDimensions.rowHeightStandard,
                onClick = { onToggle(account.installationId) },
                enabled = enabled,
            ) {
                AppCheckbox(checked = account.installationId in ticked, onCheckedChange = { onToggle(account.installationId) }, enabled = enabled)
                ScriptIcon(icon = account.script.icon)
                Column(modifier = Modifier.weight(1f)) {
                    Text(account.name, style = AppTypography.bodyEmphasis, color = AppColors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val identifier = accountIdentifier(account.script, account.parameters)
                    val supporting = if (wide) identifier else sourceFolderLabel(account.folderId)
                    supporting?.let {
                        Text(it, style = AppTypography.caption, color = AppColors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.space3), verticalAlignment = Alignment.CenterVertically) {
                        SourceFolderTile(LocalVaultFolders.current[account.folderId], AppIconSize.prominent, AppIconSize.xs)
                        Text(sourceFolderLabel(account.folderId), style = AppTypography.body, color = AppColors.text, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Today as `yyyy-mm-dd` (UTC, as [civilDate]), for the file's name. */
@OptIn(ExperimentalTime::class)
private fun todayIso(): String {
    val date = civilDate(Clock.System.now().epochSeconds)
    return "${date.year}-${date.month.toString().padStart(2, '0')}-${date.day.toString().padStart(2, '0')}"
}
