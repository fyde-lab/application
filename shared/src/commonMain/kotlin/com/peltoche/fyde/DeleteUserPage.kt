package com.peltoche.fyde

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import com.peltoche.fyde.components.action.AppButton
import com.peltoche.fyde.components.action.AppTextButton
import com.peltoche.fyde.components.content.AppDivider
import com.peltoche.fyde.components.content.AppGroup
import com.peltoche.fyde.components.content.AppGroupCard
import com.peltoche.fyde.components.content.AppGroupRow
import com.peltoche.fyde.components.content.AppIconTile
import com.peltoche.fyde.components.content.AppSectionTitle
import com.peltoche.fyde.components.feedback.AppErrorNote
import com.peltoche.fyde.components.feedback.AppNote
import com.peltoche.fyde.components.feedback.AppNoteKind
import com.peltoche.fyde.components.form.AppCheckbox
import com.peltoche.fyde.components.form.AppTextField
import com.peltoche.fyde.icons.AlertTriangleGlyph
import com.peltoche.fyde.icons.DownloadGlyph
import com.peltoche.fyde.icons.FolderGlyph
import com.peltoche.fyde.icons.InfoGlyph
import com.peltoche.fyde.icons.KeyGlyph
import com.peltoche.fyde.icons.LaptopGlyph
import com.peltoche.fyde.icons.PagesGlyph
import com.peltoche.fyde.icons.PlugGlyph
import com.peltoche.fyde.icons.UserGlyph
import com.peltoche.fyde.layout.AppWindowSizeClass
import com.peltoche.fyde.layout.LocalAppWindowSizeClass
import com.peltoche.fyde.resources.Res
import com.peltoche.fyde.resources.delete_user_acknowledge
import com.peltoche.fyde.resources.delete_user_admin_note
import com.peltoche.fyde.resources.delete_user_before_you_go
import com.peltoche.fyde.resources.delete_user_devices
import com.peltoche.fyde.resources.delete_user_devices_caption
import com.peltoche.fyde.resources.delete_user_devices_signed_out
import com.peltoche.fyde.resources.delete_user_documents
import com.peltoche.fyde.resources.delete_user_documents_caption
import com.peltoche.fyde.resources.delete_user_documents_figure
import com.peltoche.fyde.resources.delete_user_documents_none
import com.peltoche.fyde.resources.delete_user_erased_title
import com.peltoche.fyde.resources.delete_user_export_link
import com.peltoche.fyde.resources.delete_user_folders
import com.peltoche.fyde.resources.delete_user_folders_caption
import com.peltoche.fyde.resources.delete_user_folders_more
import com.peltoche.fyde.resources.delete_user_folders_none
import com.peltoche.fyde.resources.delete_user_intro
import com.peltoche.fyde.resources.delete_user_kept_account
import com.peltoche.fyde.resources.delete_user_kept_account_no_plan
import com.peltoche.fyde.resources.delete_user_kept_offline
import com.peltoche.fyde.resources.delete_user_kept_reports
import com.peltoche.fyde.resources.delete_user_kept_saved
import com.peltoche.fyde.resources.delete_user_kept_title
import com.peltoche.fyde.resources.delete_user_kit
import com.peltoche.fyde.resources.delete_user_kit_created
import com.peltoche.fyde.resources.delete_user_kit_missing
import com.peltoche.fyde.resources.delete_user_kit_unknown
import com.peltoche.fyde.resources.delete_user_list_and
import com.peltoche.fyde.resources.delete_user_password
import com.peltoche.fyde.resources.delete_user_password_help
import com.peltoche.fyde.resources.delete_user_sources
import com.peltoche.fyde.resources.delete_user_sources_caption
import com.peltoche.fyde.resources.delete_user_sources_none
import com.peltoche.fyde.resources.delete_user_submitting
import com.peltoche.fyde.resources.delete_user_this_computer
import com.peltoche.fyde.resources.delete_user_this_device
import com.peltoche.fyde.resources.delete_user_username
import com.peltoche.fyde.resources.delete_user_username_caption
import com.peltoche.fyde.resources.delete_user_wrong_password
import com.peltoche.fyde.resources.export_sources_accounts
import com.peltoche.fyde.resources.settings_delete_user
import com.peltoche.fyde.theme.AppColors
import com.peltoche.fyde.theme.AppDimensions
import com.peltoche.fyde.theme.AppIconSize
import com.peltoche.fyde.theme.AppSpacing
import com.peltoche.fyde.theme.AppTypography
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** How many top-level folders Your folders' caption names before "and n more". */
private const val NAMED_FOLDERS = 5

/**
 * What Settings' Delete my profile page knows beyond what Settings already
 * loads (plan, devices, recovery kit, sources), read by `App.kt` as the page
 * opens. A figure still `null` is loading or failed to load: its row stays,
 * without it (proposal 003).
 */
data class DeleteUserUiState(
    /** Every document of the vault, from the facets' total. */
    val documentCount: Int? = null,
    /** The top-level folders' names, in order. */
    val folderNames: List<String>? = null,
    /** Every installed account, offered by Fyde or not. */
    val accountCount: Int? = null,
    /** An administrator: the server refuses, so the page offers no form. */
    val isAdmin: Boolean = false,
    val isDeleting: Boolean = false,
    /** Bumped on each wrong password, so the page empties and refocuses its field. */
    val wrongPasswordAttempt: Int = 0,
    /** Any other failure, in the SDK's wording ("Nothing was erased." included). */
    val error: String? = null,
)

/**
 * Settings' Delete my profile (proposal 003's `settings-deleteuser`): what
 * will be erased, with this user's own figures, then what isn't (the account
 * the user belongs to and its plan among it: the SDK deletes the user, never
 * its account, which admins manage outside the app), Before you go (with
 * Export my sources while the vault has an account), and the form: the
 * password, which the server checks, the acknowledgement and Delete my
 * profile, enabled once both are there. No dialog after it: the
 * page is the confirmation. While [DeleteUserUiState.isDeleting] the field
 * and box lock and the button spins (`-deleting`); a wrong password empties
 * and refocuses the field under "Wrong password. Nothing was erased."
 * (`-wrongpassword`), the box staying ticked. An administrator gets a warning
 * instead of the form. At Expanded the box and the button share a row.
 */
@Composable
internal fun DeleteUserPage(
    state: DeleteUserUiState,
    planUsage: PlanUsageUiState,
    sessions: SessionsUiState,
    recoveryKeyStatus: RecoveryKeyStatus,
    exportableAccounts: Int?,
    onExportSources: () -> Unit,
    onDelete: (password: String) -> Unit,
) {
    Text(stringResource(Res.string.delete_user_intro), style = AppTypography.body, color = AppColors.textMuted)
    AppSectionTitle(stringResource(Res.string.delete_user_erased_title))
    ErasedRows(state, planUsage, sessions, recoveryKeyStatus)
    Spacer(Modifier.height(AppSpacing.space4))
    KeptCard(planUsage)
    Spacer(Modifier.height(AppSpacing.space4))
    AppNote(
        message = stringResource(Res.string.delete_user_before_you_go),
        kind = AppNoteKind.Info,
        icon = { tint -> DownloadGlyph(modifier = Modifier.size(AppIconSize.md), tint = tint) },
        action = exportableAccounts?.let { count ->
            {
                AppTextButton(
                    text = stringResource(
                        Res.string.delete_user_export_link,
                        pluralStringResource(Res.plurals.export_sources_accounts, count, count),
                    ),
                    onClick = onExportSources,
                )
            }
        },
    )
    Spacer(Modifier.height(AppSpacing.space6))
    if (state.isAdmin) {
        AppNote(
            message = stringResource(Res.string.delete_user_admin_note),
            kind = AppNoteKind.Warning,
            icon = { tint -> AlertTriangleGlyph(modifier = Modifier.size(AppIconSize.md), tint = tint) },
        )
    } else {
        DeleteUserForm(state, onDelete)
    }
}

/** The password, the acknowledgement and the destructive button. */
@Composable
private fun DeleteUserForm(state: DeleteUserUiState, onDelete: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    var acknowledged by remember { mutableStateOf(false) }
    var showsWrongPassword by remember { mutableStateOf(false) }
    val passwordFocus = remember { FocusRequester() }
    // DO2c: a refused password empties and takes the focus back.
    LaunchedEffect(state.wrongPasswordAttempt) {
        if (state.wrongPasswordAttempt > 0) {
            password = ""
            showsWrongPassword = true
            passwordFocus.requestFocus()
        }
    }
    val busy = state.isDeleting
    val canDelete = !busy && password.isNotEmpty() && acknowledged
    val submit = { if (canDelete) onDelete(password) }

    AppTextField(
        value = password,
        onValueChange = {
            password = it
            showsWrongPassword = false
        },
        label = stringResource(Res.string.delete_user_password),
        supportingText = stringResource(Res.string.delete_user_password_help),
        errorText = if (showsWrongPassword) stringResource(Res.string.delete_user_wrong_password) else null,
        enabled = !busy,
        isPassword = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth().focusRequester(passwordFocus),
    )
    state.error?.let {
        Spacer(Modifier.height(AppSpacing.space5))
        AppErrorNote(it)
    }
    Spacer(Modifier.height(AppSpacing.space5))
    val checkbox: @Composable (Modifier) -> Unit = { modifier ->
        AppCheckbox(
            checked = acknowledged,
            onCheckedChange = { acknowledged = it },
            enabled = !busy,
            label = stringResource(Res.string.delete_user_acknowledge),
            modifier = modifier,
        )
    }
    val button: @Composable (Modifier) -> Unit = { modifier ->
        AppButton(
            text = stringResource(Res.string.settings_delete_user),
            onClick = submit,
            enabled = canDelete,
            loading = busy,
            loadingText = stringResource(Res.string.delete_user_submitting),
            destructive = true,
            modifier = modifier,
        )
    }
    if (LocalAppWindowSizeClass.current == AppWindowSizeClass.Expanded) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.space5),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            checkbox(Modifier.weight(1f))
            button(Modifier)
        }
    } else {
        checkbox(Modifier.fillMaxWidth())
        Spacer(Modifier.height(AppSpacing.space5))
        button(Modifier.fillMaxWidth())
    }
}

/** What will be erased: one row per kind, its figure on the right once known. */
@Composable
private fun ErasedRows(
    state: DeleteUserUiState,
    planUsage: PlanUsageUiState,
    sessions: SessionsUiState,
    recoveryKeyStatus: RecoveryKeyStatus,
) {
    val usage = (planUsage as? PlanUsageUiState.Loaded)?.usage
    AppGroup {
        val documents = state.documentCount
        ErasedRow(
            label = stringResource(Res.string.delete_user_documents),
            caption = stringResource(
                if (documents == 0) Res.string.delete_user_documents_none else Res.string.delete_user_documents_caption,
            ),
            figure = documents?.takeIf { it > 0 }?.let { count ->
                usage?.let { stringResource(Res.string.delete_user_documents_figure, count, localizedSize(it.totalSize)) }
                    ?: count.toString()
            },
            glyph = { PagesGlyph(modifier = it, tint = AppColors.error) },
        )
        AppDivider()
        val folders = state.folderNames
        ErasedRow(
            label = stringResource(Res.string.delete_user_folders),
            caption = when {
                folders == null -> stringResource(Res.string.delete_user_folders_caption)
                folders.isEmpty() -> stringResource(Res.string.delete_user_folders_none)
                folders.size <= NAMED_FOLDERS -> folders.joinToString(", ")
                else -> {
                    val more = folders.size - NAMED_FOLDERS
                    pluralStringResource(Res.plurals.delete_user_folders_more, more, folders.take(NAMED_FOLDERS).joinToString(", "), more)
                }
            },
            figure = folders?.takeIf { it.isNotEmpty() }?.size?.toString(),
            glyph = { FolderGlyph(modifier = it, tint = AppColors.error) },
        )
        AppDivider()
        val accounts = state.accountCount
        ErasedRow(
            label = stringResource(Res.string.delete_user_sources),
            caption = stringResource(
                if (accounts == 0) Res.string.delete_user_sources_none else Res.string.delete_user_sources_caption,
            ),
            figure = accounts?.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.export_sources_accounts, it, it) },
            glyph = { PlugGlyph(modifier = it, tint = AppColors.error) },
        )
        AppDivider()
        val devices = (sessions as? SessionsUiState.Loaded)?.sessions
        ErasedRow(
            label = stringResource(Res.string.delete_user_devices),
            caption = devices?.takeIf { it.isNotEmpty() }?.let { signedOutCaption(it) }
                ?: stringResource(Res.string.delete_user_devices_caption),
            figure = devices?.takeIf { it.isNotEmpty() }?.size?.toString(),
            glyph = { LaptopGlyph(modifier = it, tint = AppColors.error) },
        )
        AppDivider()
        ErasedRow(
            label = stringResource(Res.string.delete_user_kit),
            caption = when (recoveryKeyStatus) {
                is RecoveryKeyStatus.Created ->
                    stringResource(Res.string.delete_user_kit_created, localizedDate(recoveryKeyStatus.epochSeconds))
                RecoveryKeyStatus.Missing -> stringResource(Res.string.delete_user_kit_missing)
                RecoveryKeyStatus.Loading, RecoveryKeyStatus.Unknown -> stringResource(Res.string.delete_user_kit_unknown)
            },
            glyph = { KeyGlyph(modifier = it, tint = AppColors.error) },
        )
        AppDivider()
        ErasedRow(
            label = stringResource(Res.string.delete_user_username),
            caption = stringResource(Res.string.delete_user_username_caption),
            glyph = { UserGlyph(modifier = it, tint = AppColors.error) },
        )
    }
}

/**
 * "This computer and Pixel 9 are signed out": this device named by its kind
 * first (device names are OS names), then the others.
 */
@Composable
private fun signedOutCaption(sessions: List<FydeOpenSession>): String {
    val here = stringResource(
        if (getPlatform().isDesktop) Res.string.delete_user_this_computer else Res.string.delete_user_this_device,
    )
    val names = sessions.sortedByDescending { it.isCurrent }.map { if (it.isCurrent) here else it.deviceName }
    val list = if (names.size == 1) {
        names.single()
    } else {
        stringResource(Res.string.delete_user_list_and, names.dropLast(1).joinToString(", "), names.last())
    }
    return pluralStringResource(Res.plurals.delete_user_devices_signed_out, names.size, names.size, list)
}

/** One erased kind: its `error`-tinted tile, label over caption, the figure in `data` type. */
@Composable
private fun ErasedRow(label: String, caption: String, glyph: @Composable (Modifier) -> Unit, figure: String? = null) {
    AppGroupRow(minHeight = AppDimensions.rowHeightStandard) {
        AppIconTile(size = AppDimensions.iconTileSmall, tint = AppColors.error) {
            glyph(Modifier.size(AppIconSize.md))
        }
        Column(modifier = Modifier.weight(1f).padding(vertical = AppSpacing.space3)) {
            Text(label, style = AppTypography.bodyEmphasis, color = AppColors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(caption, style = AppTypography.caption, color = AppColors.textMuted)
        }
        figure?.let { Text(it, style = AppTypography.data, color = AppColors.text, maxLines = 1) }
    }
}

/**
 * What isn't erased, since "everything" would be a promise the app can't
 * keep: first the account the user belongs to and its plan, named once
 * [planUsage] has loaded.
 */
@Composable
private fun KeptCard(planUsage: PlanUsageUiState) {
    val usage = (planUsage as? PlanUsageUiState.Loaded)?.usage
    AppGroupCard {
        Text(stringResource(Res.string.delete_user_kept_title), style = AppTypography.bodyEmphasis, color = AppColors.text)
        Spacer(Modifier.height(AppSpacing.space3))
        listOf(
            usage?.let { stringResource(Res.string.delete_user_kept_account, planName(it.planId)) }
                ?: stringResource(Res.string.delete_user_kept_account_no_plan),
            stringResource(Res.string.delete_user_kept_saved),
            stringResource(Res.string.delete_user_kept_reports),
            stringResource(Res.string.delete_user_kept_offline),
        ).forEach { item ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.space3),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.padding(vertical = AppSpacing.space2),
            ) {
                InfoGlyph(modifier = Modifier.size(AppIconSize.sm).padding(top = AppSpacing.space1), tint = AppColors.textMuted)
                Text(item, style = AppTypography.body, color = AppColors.text, modifier = Modifier.weight(1f))
            }
        }
    }
}
