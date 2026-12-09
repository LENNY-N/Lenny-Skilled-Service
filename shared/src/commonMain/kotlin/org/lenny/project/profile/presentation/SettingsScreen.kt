package org.lenny.project.profile.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.edit_profile_chevron
import lenny.shared.generated.resources.edit_profile_delete_account
import lenny.shared.generated.resources.edit_profile_delete_account_hint
import lenny.shared.generated.resources.edit_profile_end_current_session
import lenny.shared.generated.resources.edit_profile_faqs_contact_assistance
import lenny.shared.generated.resources.edit_profile_help_support
import lenny.shared.generated.resources.edit_profile_log_out
import lenny.shared.generated.resources.edit_profile_settings
import lenny.shared.generated.resources.profile_amharic
import lenny.shared.generated.resources.profile_blocked_users
import lenny.shared.generated.resources.profile_blocked_users_close
import lenny.shared.generated.resources.profile_blocked_users_empty
import lenny.shared.generated.resources.profile_blocked_users_hint
import lenny.shared.generated.resources.profile_blocked_users_load_failed
import lenny.shared.generated.resources.profile_blocked_users_reason
import lenny.shared.generated.resources.profile_blocked_users_retry
import lenny.shared.generated.resources.profile_blocked_users_unblock
import lenny.shared.generated.resources.profile_blocked_users_unblock_failed
import lenny.shared.generated.resources.profile_browse_as_customer
import lenny.shared.generated.resources.profile_browse_as_customer_hint
import lenny.shared.generated.resources.profile_communication_notifications
import lenny.shared.generated.resources.profile_delete_account_body
import lenny.shared.generated.resources.profile_delete_account_cancel
import lenny.shared.generated.resources.profile_delete_account_confirm
import lenny.shared.generated.resources.profile_delete_account_deleting
import lenny.shared.generated.resources.profile_delete_account_title
import lenny.shared.generated.resources.profile_english
import lenny.shared.generated.resources.profile_language_hint
import lenny.shared.generated.resources.profile_marketplace_mode_failed
import lenny.shared.generated.resources.profile_marketplace_notifications
import lenny.shared.generated.resources.profile_preferences
import lenny.shared.generated.resources.profile_preferences_hint
import lenny.shared.generated.resources.profile_preferred_language
import lenny.shared.generated.resources.profile_support_notifications
import lenny.shared.generated.resources.theme_setting_hint
import lenny.shared.generated.resources.theme_setting_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.profile.components.ErrorText
import org.lenny.project.profile.components.SaveButton
import org.lenny.project.profile.components.Section
import org.lenny.project.profile.components.SettingsRow
import org.lenny.project.theme.background
import org.lenny.project.theme.border
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.presentation.ThemeSelectorDialog
import org.lenny.project.theme.presentation.ThemeSelectorUiEvent
import org.lenny.project.theme.presentation.ThemeSelectorViewModel
import org.lenny.project.theme.presentation.labelResource
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.text
import org.lenny.project.utils.TopBar

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onHelp: () -> Unit,
    onSaved: suspend () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
    themeViewModel: ThemeSelectorViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val themeState by themeViewModel.uiState.collectAsStateWithLifecycle()
    ThemeSelectorDialog(themeState, themeViewModel::onEvent)

    var dialog by remember { mutableStateOf<String?>(null) }
    val currentOnSaved by rememberUpdatedState(onSaved)
    val currentOnLogout by rememberUpdatedState(onLogout)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SettingsEffect.PreferencesSaved -> {
                    dialog = null
                    currentOnSaved()
                }
                SettingsEffect.AccountDeleted -> {
                    dialog = null
                    currentOnLogout()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.edit_profile_settings),
                onBack = onBack
            )
        },
        containerColor = background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(background)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Section(stringResource(Res.string.edit_profile_settings)) {
                if (state.showMarketplaceModeSwitch) {
                    MarketplaceModeSwitchRow(
                        checked = state.isCustomerMode,
                        isSwitching = state.isSwitchingMarketplaceMode,
                        hasError = state.marketplaceModeError,
                        enabled = !state.isBusy,
                        onCheckedChange = {
                            viewModel.onEvent(SettingsUiEvent.ToggleMarketplaceMode(it))
                        }
                    )
                }
                SettingsRow(
                    stringResource(Res.string.profile_preferences),
                    stringResource(Res.string.profile_preferences_hint),
                    stringResource(Res.string.edit_profile_chevron),
                    { dialog = "preferences" }
                )
                if (state.preferences.error != null) {
                    ProfileSectionStatus(state.preferences) {
                        viewModel.onEvent(SettingsUiEvent.RetryPreferences)
                    }
                }
                SettingsRow(
                    stringResource(Res.string.theme_setting_title),
                    stringResource(Res.string.theme_setting_hint),
                    stringResource(themeState.themeState.theme.labelResource()),
                    { themeViewModel.onEvent(ThemeSelectorUiEvent.Open) }
                )
                SettingsRow(
                    stringResource(Res.string.profile_blocked_users),
                    stringResource(Res.string.profile_blocked_users_hint),
                    stringResource(Res.string.edit_profile_chevron),
                    {
                        viewModel.onEvent(SettingsUiEvent.LoadBlockedUsers)
                        dialog = "blocked_users"
                    }
                )
                SettingsRow(
                    stringResource(Res.string.edit_profile_help_support),
                    stringResource(Res.string.edit_profile_faqs_contact_assistance),
                    stringResource(Res.string.edit_profile_chevron),
                    onHelp
                )
                SettingsRow(
                    stringResource(Res.string.edit_profile_log_out),
                    stringResource(Res.string.edit_profile_end_current_session),
                    stringResource(Res.string.edit_profile_chevron),
                    onLogout,
                    destructive = true
                )
                SettingsRow(
                    stringResource(Res.string.edit_profile_delete_account),
                    stringResource(Res.string.edit_profile_delete_account_hint),
                    stringResource(Res.string.edit_profile_chevron),
                    {
                        viewModel.onEvent(SettingsUiEvent.ClearDeleteAccountError)
                        dialog = "delete_account"
                    },
                    destructive = true
                )
            }
        }
    }

    when (dialog) {
        "preferences" -> ProfileDialog(
            title = stringResource(Res.string.profile_preferences),
            onClose = {
                if (!state.preferences.isSaving) {
                    viewModel.onEvent(SettingsUiEvent.DiscardPreferences)
                    dialog = null
                }
            }
        ) {
            val section = state.preferences
            ProfileSectionStatus(section) {
                viewModel.onEvent(SettingsUiEvent.RetryPreferences)
            }
            section.draft?.let { preferences ->
                Text(stringResource(Res.string.profile_preferred_language))
                Text(stringResource(Res.string.profile_language_hint))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "EN" to Res.string.profile_english,
                        "AM" to Res.string.profile_amharic
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = preferences.preferredLanguage == code,
                            onClick = {
                                viewModel.onEvent(
                                    SettingsUiEvent.PreferencesChanged(
                                        preferences.copy(preferredLanguage = code)
                                    )
                                )
                            },
                            enabled = !section.isSaving,
                            label = { Text(stringResource(label)) }
                        )
                    }
                }
                ProfileToggle(
                    stringResource(Res.string.profile_marketplace_notifications),
                    preferences.marketplaceNotificationsEnabled,
                    !section.isSaving
                ) {
                    viewModel.onEvent(
                        SettingsUiEvent.PreferencesChanged(
                            preferences.copy(marketplaceNotificationsEnabled = it)
                        )
                    )
                }
                ProfileToggle(
                    stringResource(Res.string.profile_communication_notifications),
                    preferences.communicationNotificationsEnabled,
                    !section.isSaving
                ) {
                    viewModel.onEvent(
                        SettingsUiEvent.PreferencesChanged(
                            preferences.copy(communicationNotificationsEnabled = it)
                        )
                    )
                }
                ProfileToggle(
                    stringResource(Res.string.profile_support_notifications),
                    preferences.supportNotificationsEnabled,
                    !section.isSaving
                ) {
                    viewModel.onEvent(
                        SettingsUiEvent.PreferencesChanged(
                            preferences.copy(supportNotificationsEnabled = it)
                        )
                    )
                }
                SaveButton(section.isSaving, section.isDirty) {
                    viewModel.onEvent(SettingsUiEvent.SavePreferences)
                }
            }
        }

        "blocked_users" -> AlertDialog(
            onDismissRequest = { dialog = null },
            containerColor = surface,
            titleContentColor = text,
            textContentColor = secondaryText,
            title = { Text(stringResource(Res.string.profile_blocked_users)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when {
                        state.isLoadingBlockedUsers -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp, color = primary)
                            }
                        }
                        state.blockedUsersError -> {
                            ErrorText(stringResource(Res.string.profile_blocked_users_load_failed))
                            TextButton(onClick = { viewModel.onEvent(SettingsUiEvent.LoadBlockedUsers) }) {
                                Text(stringResource(Res.string.profile_blocked_users_retry), color = primary)
                            }
                        }
                        state.blockedUsers.isEmpty() -> {
                            Text(stringResource(Res.string.profile_blocked_users_empty))
                        }
                        else -> {
                            state.blockedUsers.forEach { block ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = block.blockedAccountName?.takeIf { it.isNotBlank() } ?: block.blockedAccountId,
                                            color = text,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = stringResource(
                                                Res.string.profile_blocked_users_reason,
                                                block.reasonCategory.name.lowercase().replace('_', ' ')
                                            ),
                                            color = secondaryText,
                                            fontSize = 11.sp
                                        )
                                    }
                                    val isUnblocking = state.unblockingAccountId == block.blockedAccountId
                                    TextButton(
                                        onClick = { viewModel.onEvent(SettingsUiEvent.UnblockUser(block.blockedAccountId)) },
                                        enabled = state.unblockingAccountId == null
                                    ) {
                                        if (isUnblocking) {
                                            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = primary)
                                        } else {
                                            Text(stringResource(Res.string.profile_blocked_users_unblock), color = primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (state.unblockError) {
                        ErrorText(stringResource(Res.string.profile_blocked_users_unblock_failed))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { dialog = null }) {
                    Text(stringResource(Res.string.profile_blocked_users_close), color = primary)
                }
            }
        )

        "delete_account" -> AlertDialog(
            onDismissRequest = {
                if (!state.isDeletingAccount) {
                    viewModel.onEvent(SettingsUiEvent.ClearDeleteAccountError)
                    dialog = null
                }
            },
            containerColor = surface,
            titleContentColor = text,
            textContentColor = secondaryText,
            title = { Text(stringResource(Res.string.profile_delete_account_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(Res.string.profile_delete_account_body))
                    state.deleteAccountError?.let { ProfileFieldError(it) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.onEvent(SettingsUiEvent.DeleteAccount) },
                    enabled = !state.isDeletingAccount
                ) {
                    if (state.isDeletingAccount) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = primary)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(
                            if (state.isDeletingAccount) Res.string.profile_delete_account_deleting
                            else Res.string.profile_delete_account_confirm
                        ),
                        color = primary
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.onEvent(SettingsUiEvent.ClearDeleteAccountError)
                        dialog = null
                    },
                    enabled = !state.isDeletingAccount
                ) {
                    Text(
                        text = stringResource(Res.string.profile_delete_account_cancel),
                        color = errorRed
                    )
                }
            }
        )
    }
}

@Composable
private fun MarketplaceModeSwitchRow(
    checked: Boolean,
    isSwitching: Boolean,
    hasError: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val label = stringResource(Res.string.profile_browse_as_customer)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, color = text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(Res.string.profile_browse_as_customer_hint),
                    color = secondaryText,
                    fontSize = 9.sp
                )
            }
            if (isSwitching) {
                CircularProgressIndicator(Modifier.size(20.dp), color = primary, strokeWidth = 2.dp)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                modifier = Modifier.semantics { contentDescription = label },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = surface,
                    checkedTrackColor = primary,
                    uncheckedThumbColor = surface,
                    uncheckedTrackColor = border,
                    uncheckedBorderColor = border
                )
            )
        }
        if (hasError) {
            ErrorText(stringResource(Res.string.profile_marketplace_mode_failed))
        }
    }
}
