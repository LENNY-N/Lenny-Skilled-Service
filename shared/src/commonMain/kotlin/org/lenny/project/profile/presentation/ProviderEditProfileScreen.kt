package org.lenny.project.profile.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.add_photo_icon
import lenny.shared.generated.resources.call_icon
import lenny.shared.generated.resources.certificate3_icon
import lenny.shared.generated.resources.certificate_icon
import lenny.shared.generated.resources.document_icon
import lenny.shared.generated.resources.document_icon_2
import lenny.shared.generated.resources.document_icon_single
import lenny.shared.generated.resources.edit_icon
import lenny.shared.generated.resources.edit_profile_additional_information
import lenny.shared.generated.resources.edit_profile_certificate_qualification
import lenny.shared.generated.resources.edit_profile_cv_resume
import lenny.shared.generated.resources.edit_profile_document_one
import lenny.shared.generated.resources.edit_profile_documents_count
import lenny.shared.generated.resources.edit_profile_documents_portfolio
import lenny.shared.generated.resources.edit_profile_email_address
import lenny.shared.generated.resources.edit_profile_full_name
import lenny.shared.generated.resources.edit_profile_not_configured
import lenny.shared.generated.resources.edit_profile_not_provided
import lenny.shared.generated.resources.edit_profile_personal_information
import lenny.shared.generated.resources.edit_profile_phone_number
import lenny.shared.generated.resources.edit_profile_photos_count
import lenny.shared.generated.resources.edit_profile_portfolio_projects
import lenny.shared.generated.resources.edit_profile_professional_bio
import lenny.shared.generated.resources.edit_profile_role_provider
import lenny.shared.generated.resources.edit_profile_service_area
import lenny.shared.generated.resources.edit_profile_service_categories
import lenny.shared.generated.resources.edit_profile_skills_count
import lenny.shared.generated.resources.edit_profile_skills_expertise
import lenny.shared.generated.resources.edit_profile_view_and_edit
import lenny.shared.generated.resources.edit_profile_weekly_schedule
import lenny.shared.generated.resources.edit_profile_weekly_working_hours
import lenny.shared.generated.resources.edit_profile_pricing_value
import lenny.shared.generated.resources.edit_profile_starting_price
import lenny.shared.generated.resources.edit_profile_years_of_experience
import lenny.shared.generated.resources.edit_profile_years_value
import lenny.shared.generated.resources.email_icon
import lenny.shared.generated.resources.experience_icon
import lenny.shared.generated.resources.mail_icon
import lenny.shared.generated.resources.main_location_icon
import lenny.shared.generated.resources.person_icon
import lenny.shared.generated.resources.phone_icon
import lenny.shared.generated.resources.price_icon
import lenny.shared.generated.resources.providers_ratings_reviews
import lenny.shared.generated.resources.review_icon
import lenny.shared.generated.resources.time_icon
import lenny.shared.generated.resources.work_icon
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.profile.components.ErrorText
import org.lenny.project.profile.components.ProfileHero
import org.lenny.project.profile.components.ProfileNavigationRow
import org.lenny.project.profile.components.ProfilePage
import org.lenny.project.profile.components.ProfilePersonalInfoRow
import org.lenny.project.profile.components.SaveButton
import org.lenny.project.profile.components.Section
import org.lenny.project.theme.border as profileBorder
import org.lenny.project.utils.components.ShimmerLine
import org.lenny.project.utils.localizedServiceArea

/** Scrollable provider profile content; the hosting screen owns bottom navigation and sub-screens. */
@Composable
fun ProviderEditProfileContent(
    profile: ProviderProfileDraft,
    onDraftChanged: (ProviderProfileDraft) -> Unit,
    onSave: (ProviderProfileDraft) -> Unit,
    onChangePhoto: () -> Unit,
    onServicesSkillsClick: () -> Unit,
    onServiceAreaClick: () -> Unit,
    onYearsExperienceClick: () -> Unit,
    onPricingClick: () -> Unit,
    onBioClick: () -> Unit,
    onWorkingHoursClick: () -> Unit,
    onCvClick: () -> Unit,
    onQualificationsClick: () -> Unit,
    onPortfolioClick: () -> Unit,
    modifier: Modifier = Modifier,
    avatar: Painter? = null,
    completedJobs: String? = null,
    rating: String? = null,
    reviewsLabel: String? = null,
    ratingsSummary: String? = null,
    onRatingsReviewsClick: (() -> Unit)? = null,
    selectedCategorySummary: String? = null,
    selectedSkillsCount: Int = 0,
    cvFileName: String? = null,
    certificatesCount: Int = 0,
    portfolioCount: Int = 0,
    isSaving: Boolean = false,
    errorMessage: String? = null,
    emailEditable: Boolean = false,
    phoneEditable: Boolean = false,
    hasUnsavedChanges: Boolean = false,
    fieldErrors: Map<String, ProfileError> = emptyMap(),
    isAvatarLoading: Boolean = false,
    isIdentityVerified: Boolean = false,
    isVerificationLoading: Boolean = false,
    verificationError: String? = null,
    onSettingsClick: (() -> Unit)? = null,
    accountContent: @Composable () -> Unit
) {
    val draft = profile
    val notConfigured = stringResource(Res.string.edit_profile_not_configured)
    val notProvided = stringResource(Res.string.edit_profile_not_provided)

    ProfilePage(modifier, onSettingsClick = onSettingsClick) {
        ProfileHero(
            name = draft.fullName,
            avatar = avatar,
            onChangePhoto = onChangePhoto,
            completedJobs = completedJobs,
            rating = rating,
            isAvatarLoading = isAvatarLoading,
            roleLabel = stringResource(Res.string.edit_profile_role_provider),
            isIdentityVerified = isIdentityVerified,
            reviewsLabel = reviewsLabel,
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

        }
        SaveButton(
            isSaving = isSaving,
            enabled = hasUnsavedChanges,
            onSave = { onSave(draft) }
        )
        Section(stringResource(Res.string.edit_profile_additional_information)) {
            if (onRatingsReviewsClick != null) {
                ProfileNavigationRow(
                    icon = Res.drawable.review_icon,
                    title = stringResource(Res.string.providers_ratings_reviews),
                    subtitle = ratingsSummary ?: notProvided,
                    onClick = onRatingsReviewsClick
                )
                HorizontalDivider(color = profileBorder)
            }
            ProfileNavigationRow(
                icon = Res.drawable.work_icon,
                title = stringResource(Res.string.edit_profile_service_categories),
                subtitle = selectedCategorySummary?.takeIf { it.isNotBlank() } ?: notConfigured,
                onClick = onServicesSkillsClick
            )
            HorizontalDivider(color = profileBorder)
            ProfileNavigationRow(
                icon = Res.drawable.edit_icon,
                title = stringResource(Res.string.edit_profile_skills_expertise),
                subtitle = if (selectedSkillsCount > 0) {
                    stringResource(Res.string.edit_profile_skills_count, selectedSkillsCount)
                } else notConfigured,
                onClick = onServicesSkillsClick
            )
            HorizontalDivider(color = profileBorder)
            ProfileNavigationRow(
                icon = Res.drawable.main_location_icon,
                title = stringResource(Res.string.edit_profile_service_area),
                subtitle = draft.location.takeIf { it.isNotBlank() }?.let { localizedServiceArea(it) } ?: notConfigured,
                onClick = onServiceAreaClick
            )
            HorizontalDivider(color = profileBorder)
            ProfileNavigationRow(
                icon = Res.drawable.experience_icon,
                title = stringResource(Res.string.edit_profile_years_of_experience),
                subtitle = draft.yearsExperience.takeIf { it.isNotBlank() }?.let {
                    stringResource(Res.string.edit_profile_years_value, it)
                } ?: notConfigured,
                onClick = onYearsExperienceClick
            )
            HorizontalDivider(color = profileBorder)
            ProfileNavigationRow(
                icon = Res.drawable.price_icon,
                title = stringResource(Res.string.edit_profile_starting_price),
                subtitle = draft.pricingSummary.trim().takeIf { it.isNotBlank() }?.let { raw ->
                    if (raw.all(Char::isDigit)) stringResource(Res.string.edit_profile_pricing_value, raw) else raw
                } ?: notConfigured,
                onClick = onPricingClick
            )
            HorizontalDivider(color = profileBorder)
            ProfileNavigationRow(
                icon = Res.drawable.document_icon,
                title = stringResource(Res.string.edit_profile_professional_bio),
                subtitle = stringResource(Res.string.edit_profile_view_and_edit),
                onClick = onBioClick
            )
            HorizontalDivider(color = profileBorder)
            ProfileNavigationRow(
                icon = Res.drawable.time_icon,
                title = stringResource(Res.string.edit_profile_weekly_working_hours),
                subtitle = stringResource(Res.string.edit_profile_weekly_schedule),
                onClick = onWorkingHoursClick
            )
        }

        accountContent()

        Section(stringResource(Res.string.edit_profile_documents_portfolio)) {
            if (isVerificationLoading) {
                repeat(3) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShimmerLine(0.42f, 12.dp)
                        ShimmerLine(0.65f, 11.dp)
                    }
                    HorizontalDivider(color = profileBorder)
                }
            } else if (verificationError != null) {
                ErrorText(verificationError)
            } else {
                ProfileNavigationRow(
                    icon = Res.drawable.document_icon_single,
                    title = stringResource(Res.string.edit_profile_cv_resume),
                    subtitle = if (cvFileName != null) stringResource(Res.string.edit_profile_document_one) else notProvided,
                    onClick = onCvClick
                )
                HorizontalDivider(color = profileBorder)
                ProfileNavigationRow(
                    icon = Res.drawable.certificate_icon,
                    title = stringResource(Res.string.edit_profile_certificate_qualification),
                    subtitle = when {
                        certificatesCount == 1 -> stringResource(Res.string.edit_profile_document_one)
                        certificatesCount > 1 -> stringResource(Res.string.edit_profile_documents_count, certificatesCount)
                        else -> notProvided
                    },
                    onClick = onQualificationsClick
                )
                HorizontalDivider(color = profileBorder)
                ProfileNavigationRow(
                    icon = Res.drawable.certificate3_icon,
                    title = stringResource(Res.string.edit_profile_portfolio_projects),
                    subtitle = if (portfolioCount > 0) {
                        stringResource(Res.string.edit_profile_photos_count, portfolioCount)
                    } else notProvided,
                    onClick = onPortfolioClick
                )
            }
        }

        errorMessage?.takeIf { it.isNotBlank() }?.let { ErrorText(it) }
    }
}
