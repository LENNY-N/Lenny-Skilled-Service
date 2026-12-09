package org.lenny.project.setup.presentation.providerprofile

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.KeyboardType
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import org.lenny.project.setup.domain.model.ProviderExperienceRange
import org.lenny.project.utils.rememberProfileCameraLauncher
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.setup.components.*
import org.lenny.project.setup.presentation.providerprofile.components.*
import org.lenny.project.theme.border
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.surface
import org.lenny.project.utils.components.ShimmerBox

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProviderProfileSetUpScreen(viewModel: ProviderSetupViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    val galleryPicker = rememberFilePickerLauncher(
        type = FileKitType.Image,
        onError = { onEvent(ProviderSetupUiEvent.PhotoSelectionFailed) }
    ) { file -> file?.let { onEvent(ProviderSetupUiEvent.PhotoChanged(it)) } }
    val takePhoto = rememberProfileCameraLauncher(
        onPhoto = { onEvent(ProviderSetupUiEvent.PhotoChanged(it)) },
        onError = { onEvent(ProviderSetupUiEvent.PhotoSelectionFailed) }
    )

    val profile = state.profile
    val editable = !state.isBusy && !profile.isLoading && !profile.loadFailed
    ProfilePage(
        title = stringResource(Res.string.provider_setup_title),
        subtitle = stringResource(Res.string.provider_setup_profile),
        onBack = { onEvent(ProviderSetupUiEvent.BackClicked(ProviderSetupStep.PROFILE)) },
        buttonText = stringResource(if (profile.isSaving) Res.string.provider_setup_saving else Res.string.provider_setup_continue),
        onContinue = { onEvent(ProviderSetupUiEvent.ProfileContinueClicked) },
        continueEnabled = editable && !state.initializationFailed && !profile.optionsLoading && !profile.optionsFailed &&
                profile.categoryOptions.isNotEmpty() && profile.districtOptions.isNotEmpty()
    ) {
        if (state.isInitializing) {
            ProviderSetupShimmerBlock()
        }

        TextEntry(
            stringResource(Res.string.provider_setup_name),
            profile.fullName,
            { onEvent(ProviderSetupUiEvent.NameChanged(it)) },
            isRequired = true,
            enabled = editable,
            has_leading_icon = true,
            icon = Res.drawable.person_icon,
        )
        org.lenny.project.setup.presentation.SetupIssues(profile.issues.filter { it.field == "fullName" }, autoScroll = profile.issues.firstOrNull()?.field == "fullName")
        Hint(stringResource(Res.string.provider_setup_identity_hint))
        if (!profile.phoneProvidedByAuth) {
            TextEntry(
                stringResource(Res.string.provider_setup_phone),
                profile.phone,
                { onEvent(ProviderSetupUiEvent.PhoneChanged(it)) },
                isRequired = true,
                enabled = editable,
                hasPrefix = true,
                has_leading_icon = true,
                icon = Res.drawable.call_icon,
                keyboardType = KeyboardType.Phone
            )
        org.lenny.project.setup.presentation.SetupIssues(profile.issues.filter { it.field == "phone" }, autoScroll = profile.issues.firstOrNull()?.field == "phone")
            if (!profile.phoneError.isNullOrBlank()) {
                Text(
                    text = profile.phoneError,
                    color = errorRed,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                )
            }
        }
        if (!profile.emailProvidedByAuth) {
            TextEntry(
                stringResource(Res.string.provider_setup_email),
                profile.email,
                { onEvent(ProviderSetupUiEvent.EmailChanged(it)) },
                isRequired = !profile.phoneProvidedByAuth,
                enabled = editable,
                has_leading_icon = true,
                icon = Res.drawable.email_icon,
                keyboardType = KeyboardType.Email
            )
        org.lenny.project.setup.presentation.SetupIssues(profile.issues.filter { it.field == "email" }, autoScroll = profile.issues.firstOrNull()?.field == "email")
            if (!profile.emailError.isNullOrBlank()) {
                Text(
                    text = profile.emailError,
                    color = errorRed,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                )
            }
        }
        DistrictPicker(
            profile.serviceArea,
            profile.districtOptions,
            { onEvent(ProviderSetupUiEvent.DistrictChanged(it)) },
            enabled = editable && !profile.optionsLoading
        )
        org.lenny.project.setup.presentation.SetupIssues(profile.issues.filter { it.field == "serviceArea" }, autoScroll = profile.issues.firstOrNull()?.field == "serviceArea")
        LanguagePicker(
            profile.language,
            { onEvent(ProviderSetupUiEvent.LanguageChanged(it)) },
            enabled = editable,
            useLanguageCodes = true
        )
        DateOfBirthField(
            value = profile.dateOfBirth,
            onDateSelected = { onEvent(ProviderSetupUiEvent.DateOfBirthChanged(it)) },
            enabled = editable
        )
        org.lenny.project.setup.presentation.SetupIssues(profile.issues.filter { it.field == "dateOfBirth" }, autoScroll = profile.issues.firstOrNull()?.field == "dateOfBirth")
        GenderField(
            selected = profile.gender,
            onSelected = { onEvent(ProviderSetupUiEvent.GenderChanged(it)) },
            enabled = editable
        )
        org.lenny.project.setup.presentation.SetupIssues(profile.issues.filter { it.field == "gender" }, autoScroll = profile.issues.firstOrNull()?.field == "gender")
        Spacer(Modifier.height(8.dp))

        PhotoSection(
            photo = profile.photo,
            savedPhoto = profile.savedPhoto,
            onPickPhoto = { galleryPicker.launch() },
            onTakePhoto = takePhoto,
            onRemovePhoto = { onEvent(ProviderSetupUiEvent.PhotoChanged(null)) },
            enabled = editable,
            description = stringResource(Res.string.provider_setup_photo_hint),
            onPhotoError = { onEvent(ProviderSetupUiEvent.PhotoSelectionFailed) }
        )
        org.lenny.project.setup.presentation.SetupIssues(profile.issues.filter { it.field == "photo" }, autoScroll = profile.issues.firstOrNull()?.field == "photo")
        ProviderErrorText(profile.photoError)
        Hint(stringResource(Res.string.setup_photo_required))
        HorizontalDivider()
        ProviderProfileSection(
            stringResource(Res.string.provider_setup_skills),
            Res.drawable.experience_icon,
            isRequired = true
        )
        when {
            profile.optionsLoading -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ShimmerBox(Modifier.fillMaxWidth().height(50.dp), RoundedCornerShape(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) {
                        ShimmerBox(Modifier.width(84.dp).height(32.dp), RoundedCornerShape(16.dp))
                    }
                }
            }
            profile.optionsFailed -> ProviderErrorText(ProviderSetupError.OPTIONS_FAILED)
            profile.categoryOptions.isEmpty() -> Text(stringResource(Res.string.provider_setup_categories_empty))
        }
        if (!profile.optionsLoading && profile.districtOptions.isEmpty()) Text(stringResource(Res.string.provider_setup_districts_empty))
        if (profile.optionsFailed || profile.categoryOptions.isEmpty() || profile.districtOptions.isEmpty()) {
            TextButton(
                onClick = { onEvent(ProviderSetupUiEvent.RetryOptions) },
                enabled = !state.isBusy && !profile.optionsLoading
            ) {
                Text(stringResource(Res.string.provider_setup_retry))
            }
        }
        ProviderPrimarySkillDropdown(
            categories = profile.categoryOptions,
            selectedId = profile.primaryCategoryId,
            onSelected = { onEvent(ProviderSetupUiEvent.PrimaryCategoryChanged(it)) },
            enabled = editable && !profile.optionsLoading && !profile.optionsFailed
        )
        org.lenny.project.setup.presentation.SetupIssues(profile.issues.filter { it.field == "categories" }, autoScroll = profile.issues.firstOrNull()?.field == "categories")
        val selectedMainCategory =
            profile.categoryOptions.firstOrNull { it.id == profile.primaryCategoryId }
        if (selectedMainCategory != null && selectedMainCategory.subcategories.isNotEmpty()) {
            ProviderSubcategoriesPicker(
                subcategories = selectedMainCategory.subcategories,
                selectedCategoryIds = profile.selectedCategoryIds,
                onCategoryToggled = { onEvent(ProviderSetupUiEvent.CategoryChanged(it)) },
                enabled = editable && !profile.optionsLoading && !profile.optionsFailed
            )
        }
        SpecializationsInput(profile.skills, { onEvent(ProviderSetupUiEvent.SkillsChanged(it)) })
        Section(stringResource(Res.string.provider_setup_years), isRequired = true)
        TextEntry(
            label = "",
            value = profile.experienceYears,
            onChange = { onEvent(ProviderSetupUiEvent.ExperienceYearsChanged(it)) },
            isRequired = false,
            numeric = true,
            keyboardType = KeyboardType.Number,
            enabled = editable
        )
        org.lenny.project.setup.presentation.SetupIssues(profile.issues.filter { it.field == "experienceYears" }, autoScroll = profile.issues.firstOrNull()?.field == "experienceYears")
        Hint(stringResource(Res.string.provider_setup_years_hint))
        HorizontalDivider()
        ProviderProfileSection(
            stringResource(Res.string.provider_setup_coverage_rates),
            Res.drawable.book_icon
        )
        Section(
            stringResource(Res.string.provider_setup_coverage),
            isRequired = true
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            profile.districtOptions.forEach { district ->
                val selected = district.id in profile.coverageAreaIds
                ProviderChoiceChip(district.name, selected, {
                    onEvent(
                        ProviderSetupUiEvent.CoverageChanged(
                            if (selected) profile.coverageAreaIds - district.id else profile.coverageAreaIds + district.id
                        )
                    )
                }, enabled = editable && !profile.optionsLoading)
            }
            ProviderChoiceChip(
                stringResource(Res.string.provider_setup_all_areas),
                profile.coversAllAreas,
                {
                    onEvent(ProviderSetupUiEvent.AllCoverageChanged(!profile.coversAllAreas))
                },
                enabled = editable && !profile.optionsLoading && profile.districtOptions.isNotEmpty()
            )
        }
        TextEntry(
            stringResource(Res.string.provider_setup_rate),
            profile.pricingSummary,
            { onEvent(ProviderSetupUiEvent.PricingChanged(it)) },
            isRequired = true,
            enabled = editable,
            numeric = true,
            keyboardType = KeyboardType.Decimal,
            has_leading_icon = true,
            icon = Res.drawable.price_icon
        )
        org.lenny.project.setup.presentation.SetupIssues(profile.issues.filter { it.field == "pricingSummary" }, autoScroll = profile.issues.firstOrNull()?.field == "pricingSummary")
        Hint(stringResource(Res.string.provider_setup_rate_hint))
        HorizontalDivider()
        ProviderProfileSection(
            stringResource(Res.string.provider_setup_professional_language),
            Res.drawable.document_icon,
            isRequired = true
        )
        OutlinedTextField(
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            value = profile.bio,
            onValueChange = { onEvent(ProviderSetupUiEvent.BioChanged(it)) },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text(
                    stringResource(Res.string.provider_setup_bio),
                    color = primary
                )
            },
            minLines = 4,
            enabled = editable,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = primary,
                unfocusedBorderColor = border,
                focusedContainerColor = surface,
                unfocusedContainerColor = surface
            )
        )
        org.lenny.project.setup.presentation.SetupIssues(profile.issues.filter { it.field == "professionalDescription" }, autoScroll = profile.issues.firstOrNull()?.field == "professionalDescription")
        Hint(stringResource(Res.string.provider_setup_bio_hint))
        if (!state.isInitializing) {
            ProviderSetupStatus(state, profile.error, onEvent)
        }
    }
}
