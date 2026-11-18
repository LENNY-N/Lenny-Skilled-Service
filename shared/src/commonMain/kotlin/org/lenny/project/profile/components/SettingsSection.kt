package org.lenny.project.profile.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.edit_profile_app_language
import lenny.shared.generated.resources.edit_profile_chevron
import lenny.shared.generated.resources.edit_profile_end_current_session
import lenny.shared.generated.resources.edit_profile_faqs_contact_assistance
import lenny.shared.generated.resources.edit_profile_help_support
import lenny.shared.generated.resources.edit_profile_log_out
import lenny.shared.generated.resources.edit_profile_notifications
import lenny.shared.generated.resources.edit_profile_push_sms_updates
import lenny.shared.generated.resources.edit_profile_select_display_language
import lenny.shared.generated.resources.edit_profile_settings
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.theme.border as profileBorder
import org.lenny.project.theme.primary as profilePrimary
import org.lenny.project.theme.secondaryText as profileSecondary
import org.lenny.project.theme.surface as profileSurface
import org.lenny.project.theme.text as profileText

@Composable
internal fun SettingsSection(
    language: String,
    onLanguageClick: () -> Unit,
    notificationsEnabled: Boolean,
    onNotificationsChanged: (Boolean) -> Unit,
    onHelp: () -> Unit,
    onLogout: () -> Unit
) {
    Section(stringResource(Res.string.edit_profile_settings)) {
        SettingsRow(stringResource(Res.string.edit_profile_app_language), stringResource(Res.string.edit_profile_select_display_language), language, onLanguageClick)
        HorizontalDivider(color = profileBorder)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.edit_profile_notifications), fontSize = 11.sp, color = profileText, fontWeight = FontWeight.Medium)
                Text(stringResource(Res.string.edit_profile_push_sms_updates), fontSize = 9.sp, color = profileSecondary)
            }
            Switch(
                checked = notificationsEnabled,
                onCheckedChange = onNotificationsChanged,
                modifier = Modifier.height(28.dp),
                colors = SwitchDefaults.colors(
                    checkedTrackColor = profilePrimary,
                    checkedThumbColor = profileSurface
                )
            )
        }
        HorizontalDivider(color = profileBorder)
        SettingsRow(stringResource(Res.string.edit_profile_help_support), stringResource(Res.string.edit_profile_faqs_contact_assistance), stringResource(Res.string.edit_profile_chevron), onHelp)
        HorizontalDivider(color = profileBorder)
        SettingsRow(stringResource(Res.string.edit_profile_log_out), stringResource(Res.string.edit_profile_end_current_session), stringResource(Res.string.edit_profile_chevron), onLogout, destructive = true)
    }
}
