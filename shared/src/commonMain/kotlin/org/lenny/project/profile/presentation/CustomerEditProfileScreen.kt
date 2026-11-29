package org.lenny.project.profile.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.input.KeyboardType
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.edit_profile_email_address
import lenny.shared.generated.resources.edit_profile_full_name
import lenny.shared.generated.resources.edit_profile_personal_information
import lenny.shared.generated.resources.edit_profile_phone_number
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.profile.components.EditField
import org.lenny.project.profile.components.ErrorText
import org.lenny.project.profile.components.ProfileHero
import org.lenny.project.profile.components.ProfilePage
import org.lenny.project.profile.components.SaveButton
import org.lenny.project.profile.components.Section

/** Scrollable profile content; the hosting screen owns bottom navigation. */
@Composable
fun CustomerEditProfileContent(
    profile: CustomerProfileDraft,
    onDraftChanged: (CustomerProfileDraft) -> Unit,
    onSave: (CustomerProfileDraft) -> Unit,
    onChangePhoto: () -> Unit,
    modifier: Modifier = Modifier,
    avatar: Painter? = null,
    completedJobs: String? = null,
    rating: String? = null,
    isSaving: Boolean = false,
    errorMessage: String? = null,
    emailEditable: Boolean = false,
    phoneEditable: Boolean = false,
    hasUnsavedChanges: Boolean = false,
    fieldErrors: Map<String, ProfileError> = emptyMap(),
    isAvatarLoading: Boolean = false,
    onSettingsClick: (() -> Unit)? = null,
    locationContent: @Composable () -> Unit,
    accountContent: @Composable () -> Unit
) {
    val draft = profile

    ProfilePage(modifier, onSettingsClick = onSettingsClick) {
        ProfileHero(
            name = draft.fullName,
            avatar = avatar,
            onChangePhoto = onChangePhoto,
            completedJobs = completedJobs,
            rating = rating,
            isAvatarLoading = isAvatarLoading
        )
        Section(stringResource(Res.string.edit_profile_personal_information)) {
            EditField(stringResource(Res.string.edit_profile_full_name), draft.fullName, { onDraftChanged(draft.copy(fullName = it)) }, editable = !isSaving)
            fieldErrors["fullName"]?.let { ProfileFieldError(it) }
            EditField(
                stringResource(Res.string.edit_profile_phone_number), draft.phone,
                { onDraftChanged(draft.copy(phone = it)) },
                keyboardType = KeyboardType.Phone,
                editable = phoneEditable
            )
            EditField(
                stringResource(Res.string.edit_profile_email_address), draft.email,
                { onDraftChanged(draft.copy(email = it)) },
                keyboardType = KeyboardType.Email,
                editable = emailEditable
            )
            fieldErrors["email"]?.let { ProfileFieldError(it) }
            locationContent()
            fieldErrors["location"]?.let { ProfileFieldError(it) }
            SaveButton(
                isSaving = isSaving,
                enabled = hasUnsavedChanges,
                onSave = { onSave(draft) }
            )
        }
        accountContent()
        errorMessage?.takeIf { it.isNotBlank() }?.let { ErrorText(it) }
    }
}
