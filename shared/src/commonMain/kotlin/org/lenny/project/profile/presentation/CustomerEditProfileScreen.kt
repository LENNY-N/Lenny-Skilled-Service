package org.lenny.project.profile.presentation

import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.input.KeyboardType
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.call_icon
import lenny.shared.generated.resources.edit_profile_email_address
import lenny.shared.generated.resources.edit_profile_full_name
import lenny.shared.generated.resources.edit_profile_jobs_hired
import lenny.shared.generated.resources.edit_profile_not_provided
import lenny.shared.generated.resources.edit_profile_personal_information
import lenny.shared.generated.resources.edit_profile_phone_number
import lenny.shared.generated.resources.edit_profile_rating
import lenny.shared.generated.resources.edit_profile_role_customer
import lenny.shared.generated.resources.email_icon
import lenny.shared.generated.resources.mail_icon
import lenny.shared.generated.resources.person_icon
import lenny.shared.generated.resources.phone_icon
import lenny.shared.generated.resources.providers_ratings_reviews
import lenny.shared.generated.resources.review_icon
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.profile.components.ErrorText
import org.lenny.project.profile.components.ProfileHero
import org.lenny.project.profile.components.ProfileNavigationRow
import org.lenny.project.profile.components.ProfilePage
import org.lenny.project.profile.components.ProfilePersonalInfoRow
import org.lenny.project.profile.components.SaveButton
import org.lenny.project.profile.components.Section
import org.lenny.project.theme.border as profileBorder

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
    reviewsLabel: String? = null,
    ratingsSummary: String? = null,
    onRatingsReviewsClick: (() -> Unit)? = null,
    isSaving: Boolean = false,
    errorMessage: String? = null,
    emailEditable: Boolean = false,
    phoneEditable: Boolean = false,
    hasUnsavedChanges: Boolean = false,
    fieldErrors: Map<String, ProfileError> = emptyMap(),
    isAvatarLoading: Boolean = false,
    isIdentityVerified: Boolean = false,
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
            isAvatarLoading = isAvatarLoading,
            roleLabel = stringResource(Res.string.edit_profile_role_customer),
            isIdentityVerified = isIdentityVerified,
            completedJobsLabel = stringResource(Res.string.edit_profile_jobs_hired),
            reviewsLabel = reviewsLabel ?: stringResource(Res.string.edit_profile_rating),
            onReviewsClick = onRatingsReviewsClick
        )
        Section(stringResource(Res.string.edit_profile_personal_information)) {
            ProfilePersonalInfoRow(
                icon = Res.drawable.person_icon,
                label = stringResource(Res.string.edit_profile_full_name),
                value = draft.fullName,
                onValueChange = { onDraftChanged(draft.copy(fullName = it)) },
                editable = !isSaving
            )
            fieldErrors["fullName"]?.let { ProfileFieldError(it) }
            HorizontalDivider(color = profileBorder)
            ProfilePersonalInfoRow(
                icon = Res.drawable.call_icon,
                label = stringResource(Res.string.edit_profile_phone_number),
                value = draft.phone,
                onValueChange = { onDraftChanged(draft.copy(phone = it)) },
                keyboardType = KeyboardType.Phone,
                editable = phoneEditable
            )
            HorizontalDivider(color = profileBorder)
            ProfilePersonalInfoRow(
                icon = Res.drawable.email_icon,
                label = stringResource(Res.string.edit_profile_email_address),
                value = draft.email,
                onValueChange = { onDraftChanged(draft.copy(email = it)) },
                keyboardType = KeyboardType.Email,
                editable = emailEditable
            )
            fieldErrors["email"]?.let { ProfileFieldError(it) }
            HorizontalDivider(color = profileBorder)
            locationContent()
            fieldErrors["location"]?.let { ProfileFieldError(it) }

        }
        SaveButton(
            isSaving = isSaving,
            enabled = hasUnsavedChanges,
            onSave = { onSave(draft) }
        )
        if (onRatingsReviewsClick != null) {
            Section(stringResource(Res.string.providers_ratings_reviews)) {
                ProfileNavigationRow(
                    icon = Res.drawable.review_icon,
                    title = stringResource(Res.string.providers_ratings_reviews),
                    subtitle = ratingsSummary ?: stringResource(Res.string.edit_profile_not_provided),
                    onClick = onRatingsReviewsClick
                )
            }
        }
        accountContent()
        errorMessage?.takeIf { it.isNotBlank() }?.let { ErrorText(it) }
    }
}
