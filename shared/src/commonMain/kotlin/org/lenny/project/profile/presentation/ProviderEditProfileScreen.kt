package org.lenny.project.profile.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.profile_projects_unavailable
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.edit_profile_active_service
import lenny.shared.generated.resources.edit_profile_available_working_hours
import lenny.shared.generated.resources.edit_profile_certificate_qualification
import lenny.shared.generated.resources.edit_profile_cv_resume
import lenny.shared.generated.resources.edit_profile_documents_portfolio
import lenny.shared.generated.resources.edit_profile_email_address
import lenny.shared.generated.resources.edit_profile_expand_symbol
import lenny.shared.generated.resources.edit_profile_full_name
import lenny.shared.generated.resources.edit_profile_hours_symbol
import lenny.shared.generated.resources.edit_profile_location
import lenny.shared.generated.resources.edit_profile_manage
import lenny.shared.generated.resources.edit_profile_not_configured
import lenny.shared.generated.resources.edit_profile_not_provided
import lenny.shared.generated.resources.edit_profile_personal_information
import lenny.shared.generated.resources.edit_profile_phone_number
import lenny.shared.generated.resources.edit_profile_portfolio_count
import lenny.shared.generated.resources.edit_profile_portfolio_projects
import lenny.shared.generated.resources.edit_profile_professional_bio
import lenny.shared.generated.resources.edit_profile_professional_information
import lenny.shared.generated.resources.edit_profile_projects_served_year
import lenny.shared.generated.resources.edit_profile_replace
import lenny.shared.generated.resources.edit_profile_skills_expertise
import lenny.shared.generated.resources.edit_profile_upload_document
import lenny.shared.generated.resources.edit_profile_verified
import lenny.shared.generated.resources.edit_profile_weekly_working_hours
import lenny.shared.generated.resources.edit_profile_years_of_experience
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.profile.components.DocumentDetailRow
import org.lenny.project.profile.components.EditField
import org.lenny.project.profile.components.ErrorText
import org.lenny.project.profile.components.ProfileHero
import org.lenny.project.profile.components.ProfilePage
import org.lenny.project.profile.components.SaveButton
import org.lenny.project.profile.components.Section
import org.lenny.project.profile.components.SmallLabel
import org.lenny.project.theme.border as profileBorder
import org.lenny.project.theme.primary as profilePrimary
import org.lenny.project.theme.secondaryText as profileSecondary
import org.lenny.project.theme.tealTint as profileTealTint
import org.lenny.project.theme.text as profileText

/** Scrollable profile content; the hosting screen owns bottom navigation. */
@Composable
fun ProviderEditProfileContent(
    profile: ProviderProfileDraft,
    onDraftChanged: (ProviderProfileDraft) -> Unit,
    onSave: (ProviderProfileDraft) -> Unit,
    onChangePhoto: () -> Unit,
    onWorkingHoursClick: () -> Unit,
    onReplaceCv: () -> Unit,
    onManagePortfolio: () -> Unit,
    onManageCertificate: (() -> Unit)? = null,
    onViewCv: (() -> Unit)? = null,
    onViewCertificate: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    avatar: Painter? = null,
    completedJobs: String? = null,
    rating: String? = null,
    workingHours: String = stringResource(Res.string.edit_profile_not_configured),
    activeService: Boolean = false,
    cvFileName: String? = null,
    certificateName: String? = null,
    certificateVerified: Boolean = false,
    portfolioCount: Int? = null,
    isSaving: Boolean = false,
    errorMessage: String? = null,
    emailEditable: Boolean = false,
    phoneEditable: Boolean = false,
    hasUnsavedChanges: Boolean = false,
    fieldErrors: Map<String, ProfileError> = emptyMap(),
    categoryContent: @Composable () -> Unit,
    accountContent: @Composable () -> Unit
) {
    val draft = profile

    ProfilePage(modifier) {
        ProfileHero(
            name = draft.fullName,
            avatar = avatar,
            onChangePhoto = onChangePhoto,
            completedJobs = completedJobs,
            rating = rating
        )
        Section(stringResource(Res.string.edit_profile_personal_information)) {
            EditField(
                stringResource(Res.string.edit_profile_full_name),
                draft.fullName,
                { onDraftChanged(draft.copy(fullName = it)) },
                editable = !isSaving
            )
            fieldErrors["fullName"]?.let { ProfileFieldError(it) }
            EditField(
                stringResource(Res.string.edit_profile_phone_number),
                draft.phone,
                { onDraftChanged(draft.copy(phone = it)) },
                keyboardType = KeyboardType.Phone,
                editable = phoneEditable
            )
            EditField(
                stringResource(Res.string.edit_profile_email_address),
                draft.email,
                { onDraftChanged(draft.copy(email = it)) },
                keyboardType = KeyboardType.Email,
                editable = emailEditable
            )
            EditField(
                stringResource(Res.string.edit_profile_location),
                draft.location,
                { onDraftChanged(draft.copy(location = it)) },
                editable = !isSaving
            )
            fieldErrors["location"]?.let { ProfileFieldError(it) }
        }
        Section(stringResource(Res.string.edit_profile_professional_information)) {
            categoryContent()
            EditField(
                stringResource(Res.string.edit_profile_skills_expertise),
                draft.skills,
                { onDraftChanged(draft.copy(skills = it)) },
                editable = !isSaving
            )
            fieldErrors["skills"]?.let { ProfileFieldError(it) }
            EditField(
                stringResource(Res.string.edit_profile_years_of_experience), draft.yearsExperience,
                { value -> if (value.all(Char::isDigit)) onDraftChanged(draft.copy(yearsExperience = value)) },
                keyboardType = KeyboardType.Number, editable = !isSaving
            )
            fieldErrors["yearsExperience"]?.let { ProfileFieldError(it) }
            EditField(
                stringResource(Res.string.edit_profile_professional_bio),
                draft.bio,
                { onDraftChanged(draft.copy(bio = it)) },
                minLines = 4,
                editable = !isSaving
            )
            fieldErrors["bio"]?.let { ProfileFieldError(it) }
            EditField(
                stringResource(Res.string.edit_profile_projects_served_year),
                draft.projectsServedPerYear,
                {},
                keyboardType = KeyboardType.Number,
                editable = false
            )
            Text(
                stringResource(Res.string.profile_projects_unavailable),
                fontSize = 9.sp,
                color = profileSecondary
            )
            SmallLabel(stringResource(Res.string.edit_profile_weekly_working_hours))
            Row(
                modifier = Modifier.fillMaxWidth()
                    .border(1.dp, profileBorder, RoundedCornerShape(8.dp))
                    .clickable(onClick = onWorkingHoursClick)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(Res.string.edit_profile_hours_symbol),
                    color = profilePrimary,
                    fontSize = 19.sp
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        stringResource(Res.string.edit_profile_available_working_hours),
                        fontSize = 9.sp,
                        color = profileSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        workingHours,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = profileText
                    )
                    if (activeService) {
                        Text(
                            stringResource(Res.string.edit_profile_active_service),
                            fontSize = 9.sp,
                            color = profilePrimary,
                            modifier = Modifier.background(
                                profileTealTint,
                                RoundedCornerShape(4.dp)
                            ).padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

            }
        }
        accountContent()
        Section(stringResource(Res.string.edit_profile_documents_portfolio)) {
            DocumentDetailRow(
                stringResource(Res.string.edit_profile_cv_resume),
                cvFileName ?: stringResource(Res.string.edit_profile_not_provided),
                stringResource(Res.string.edit_profile_replace),
                onReplaceCv,
                onView = onViewCv
            )
            HorizontalDivider(color = profileBorder)
            DocumentDetailRow(
                stringResource(Res.string.edit_profile_certificate_qualification),
                certificateName ?: stringResource(Res.string.edit_profile_not_provided),
                if (certificateVerified) stringResource(Res.string.edit_profile_verified)
                else if (certificateName != null) stringResource(Res.string.edit_profile_replace)
                else stringResource(Res.string.edit_profile_upload_document),
                onManageCertificate,
                onView = onViewCertificate
            )
            HorizontalDivider(color = profileBorder)
            DocumentDetailRow(
                stringResource(Res.string.edit_profile_portfolio_projects),
                portfolioCount?.let { stringResource(Res.string.edit_profile_portfolio_count, it) }
                    ?: stringResource(Res.string.edit_profile_not_provided),
                stringResource(Res.string.edit_profile_manage),
                onManagePortfolio)
        }
        SaveButton(
            isSaving = isSaving,
            enabled = hasUnsavedChanges,
            onSave = { onSave(draft) }
        )
        errorMessage?.takeIf { it.isNotBlank() }?.let { ErrorText(it) }
    }
}
