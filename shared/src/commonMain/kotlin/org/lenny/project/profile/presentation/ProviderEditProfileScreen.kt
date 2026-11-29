package org.lenny.project.profile.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import lenny.shared.generated.resources.edit_profile_service_area
import lenny.shared.generated.resources.edit_profile_skills_expertise
import lenny.shared.generated.resources.edit_profile_upload_document
import lenny.shared.generated.resources.edit_profile_verified
import lenny.shared.generated.resources.edit_profile_weekly_working_hours
import lenny.shared.generated.resources.edit_profile_years_of_experience
import lenny.shared.generated.resources.main_location_icon
import lenny.shared.generated.resources.provider_setup_all_areas
import lenny.shared.generated.resources.public_provider_time_am
import lenny.shared.generated.resources.public_provider_time_pm
import lenny.shared.generated.resources.public_provider_time_range
import lenny.shared.generated.resources.time_icon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.providers.components.ProviderAvailabilityRow
import org.lenny.project.providers.components.ProviderAvailabilitySlot
import org.lenny.project.setup.domain.model.ProviderWeeklyAvailability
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
import org.lenny.project.theme.softSurface as profileSoftSurface
import org.lenny.project.theme.tealTint as profileTealTint
import org.lenny.project.theme.text as profileText
import org.lenny.project.utils.components.ShimmerBox
import org.lenny.project.utils.components.ShimmerLine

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
    availability: ProviderWeeklyAvailability? = null,
    selectedSubcategories: List<String> = emptyList(),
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
    districts: List<ServiceArea> = emptyList(),
    isAvatarLoading: Boolean = false,
    isDetailsLoading: Boolean = false,
    isAvailabilityLoading: Boolean = false,
    isVerificationLoading: Boolean = false,
    verificationError: String? = null,
    onSettingsClick: (() -> Unit)? = null,
    categoryContent: @Composable () -> Unit,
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
            if (isDetailsLoading && districts.isEmpty()) {
                SmallLabel(stringResource(Res.string.edit_profile_service_area))
                ShimmerBox(Modifier.fillMaxWidth().height(54.dp), RoundedCornerShape(8.dp))
            } else {
                ServiceAreaField(
                    value = draft.location,
                    districts = districts,
                    enabled = !isSaving,
                    onChanged = { onDraftChanged(draft.copy(location = it)) }
                )
            }
            fieldErrors["location"]?.let { ProfileFieldError(it) }
        }
        Section(stringResource(Res.string.edit_profile_professional_information)) {
            categoryContent()
            val skillItems = selectedSubcategories.ifEmpty {
                draft.skills.split(",").map(String::trim).filter(String::isNotBlank)
            }
            if (isDetailsLoading && skillItems.isEmpty()) {
                SmallLabel(stringResource(Res.string.edit_profile_skills_expertise))
                ShimmerBox(Modifier.fillMaxWidth().height(42.dp), RoundedCornerShape(8.dp))
                SmallLabel(stringResource(Res.string.edit_profile_years_of_experience))
                ShimmerBox(Modifier.fillMaxWidth().height(46.dp), RoundedCornerShape(8.dp))
                SmallLabel(stringResource(Res.string.edit_profile_professional_bio))
                ShimmerBox(Modifier.fillMaxWidth().height(96.dp), RoundedCornerShape(8.dp))
            } else {
                SkillsExpertiseField(skills = skillItems)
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
            }
            /*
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
            */
            SmallLabel(stringResource(Res.string.edit_profile_weekly_working_hours))
            Column(
                modifier = Modifier.fillMaxWidth()
                    .border(1.dp, profileBorder, RoundedCornerShape(8.dp))
                    .clickable(onClick = onWorkingHoursClick)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                val ranges = availability?.ranges.orEmpty()
                if (isAvailabilityLoading) {
                    ShimmerLine(0.55f, 12.dp)
                    ShimmerLine(0.4f, 10.dp)
                } else if (ranges.isNotEmpty()) {
                    ranges.forEachIndexed { index, range ->
                        ProviderAvailabilityRow(
                            slot = ProviderAvailabilitySlot(
                                id = "${range.dayOfWeek}-${range.startTime}-${range.endTime}-$index",
                                date = stringResource(range.dayOfWeek.resource()),
                                time = stringResource(
                                    Res.string.public_provider_time_range,
                                    formatWorkingTime(range.startTime),
                                    formatWorkingTime(range.endTime)
                                ),
                                description = "",
                                isOpen = if (availability?.available == true) true else null
                            ),
                            icon = Res.drawable.time_icon,
                            titleFontSize = 12.sp
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
            }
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
            }
            if (!isVerificationLoading && verificationError == null) DocumentDetailRow(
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServiceAreaField(
    value: String,
    districts: List<ServiceArea>,
    enabled: Boolean,
    onChanged: (String) -> Unit
) {
    val allAreasLabel = stringResource(Res.string.provider_setup_all_areas)
    val trimmed = value.trim()
    val coversAll = trimmed.equals("All Addis Ababa", ignoreCase = true) ||
        trimmed.equals(allAreasLabel, ignoreCase = true)
    val parsedAreas = trimmed.split(",").map(String::trim).filter(String::isNotBlank)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SmallLabel(stringResource(Res.string.edit_profile_service_area))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, profileBorder, RoundedCornerShape(8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (districts.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    districts.forEach { district ->
                        val selected = !coversAll && parsedAreas.any { it.equals(district.name, ignoreCase = true) }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val next = if (selected) {
                                    parsedAreas.filterNot { it.equals(district.name, ignoreCase = true) }
                                } else {
                                    (if (coversAll) emptyList() else parsedAreas) + district.name
                                }
                                onChanged(next.distinct().joinToString(", "))
                            },
                            enabled = enabled,
                            label = { Text(district.name, fontSize = 12.sp) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(Res.drawable.main_location_icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp)
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = profileSoftSurface,
                                labelColor = profileText,
                                iconColor = profileSecondary,
                                selectedContainerColor = profilePrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            )
                        )
                    }
                    FilterChip(
                        selected = coversAll,
                        onClick = {
                            onChanged(if (coversAll) "" else "All Addis Ababa")
                        },
                        enabled = enabled,
                        label = { Text(allAreasLabel, fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(Res.drawable.main_location_icon),
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = profileSoftSurface,
                            labelColor = profileText,
                            iconColor = profileSecondary,
                            selectedContainerColor = profilePrimary,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        )
                    )
                }
            } else if (parsedAreas.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    parsedAreas.forEach { area ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFFDCE6FF))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.main_location_icon),
                                contentDescription = null,
                                tint = profileSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = area,
                                fontSize = 11.sp,
                                color = profileText,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(Res.string.edit_profile_not_configured),
                    fontSize = 12.sp,
                    color = profileSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillsExpertiseField(
    skills: List<String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SmallLabel(stringResource(Res.string.edit_profile_skills_expertise))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, profileBorder, RoundedCornerShape(8.dp))
                .padding(10.dp)
        ) {
            if (skills.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    skills.forEach { skill ->
                        Text(
                            text = skill,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = profilePrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(profileTealTint)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(Res.string.edit_profile_not_configured),
                    fontSize = 12.sp,
                    color = profileSecondary
                )
            }
        }
    }
}

@Composable
private fun formatWorkingTime(time: String): String {
    val parts = time.trim().split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: return time
    val minute = parts.getOrNull(1)?.take(2) ?: return time
    val clockHour = (hour % 12).takeUnless { it == 0 } ?: 12
    val format = if (hour < 12) Res.string.public_provider_time_am else Res.string.public_provider_time_pm
    return stringResource(format, clockHour, minute)
}
