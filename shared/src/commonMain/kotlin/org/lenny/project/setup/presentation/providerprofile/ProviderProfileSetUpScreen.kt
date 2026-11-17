package org.lenny.project.setup.presentation.providerprofile

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
//        ProviderSetupStatus(state, profile.error, onEvent)

        TextEntry(
            stringResource(Res.string.provider_setup_name),
            profile.fullName,
            { onEvent(ProviderSetupUiEvent.NameChanged(it)) },
            isRequired = true,
            enabled = editable,
            has_leading_icon = true,
            icon = Res.drawable.person_icon,
        )
        Hint(stringResource(Res.string.provider_setup_identity_hint))
        if (!profile.phoneProvidedByAuth) {
            TextEntry(
                stringResource(Res.string.provider_setup_phone),
                profile.phone,
                { onEvent(ProviderSetupUiEvent.PhoneChanged(it)) },
                isRequired = false,
                enabled = editable,
                hasPrefix = true,
                has_leading_icon = true,
                icon = Res.drawable.call_icon,
                keyboardType = KeyboardType.Phone
            )
        }
        if (!profile.emailProvidedByAuth) {
            TextEntry(
                stringResource(Res.string.provider_setup_email),
                profile.email,
                { onEvent(ProviderSetupUiEvent.EmailChanged(it)) },
                isRequired = true,
                enabled = editable,
                has_leading_icon = true,
                icon = Res.drawable.email_icon,
                keyboardType = KeyboardType.Email
            )
        }
        DistrictPicker(
            profile.serviceArea,
            profile.districtOptions,
            { onEvent(ProviderSetupUiEvent.DistrictChanged(it)) },
            enabled = editable && !profile.optionsLoading
        )
        LanguagePicker(
            profile.language,
            { onEvent(ProviderSetupUiEvent.LanguageChanged(it)) },
            enabled = editable,
            useLanguageCodes = true
        )
        Spacer(Modifier.height(8.dp))

        PhotoSection(
            photo = profile.photo,
            onPickPhoto = { galleryPicker.launch() },
            onTakePhoto = takePhoto,
            onRemovePhoto = { onEvent(ProviderSetupUiEvent.PhotoChanged(null)) },
            enabled = editable,
            description = stringResource(Res.string.provider_setup_photo_hint),
            onPhotoError = { onEvent(ProviderSetupUiEvent.PhotoSelectionFailed) }
        )
        ProviderErrorText(profile.photoError)
        Hint(stringResource(Res.string.provider_setup_photo_local))
        HorizontalDivider()
        ProviderProfileSection(stringResource(Res.string.provider_setup_skills), Res.drawable.experience_icon)
        when {
            profile.optionsLoading -> Text(stringResource(Res.string.provider_setup_options_loading))
            profile.optionsFailed -> ProviderErrorText(ProviderSetupError.OPTIONS_FAILED)
            profile.categoryOptions.isEmpty() -> Text(stringResource(Res.string.provider_setup_categories_empty))
        }
        if (!profile.optionsLoading && profile.districtOptions.isEmpty()) Text(stringResource(Res.string.provider_setup_districts_empty))
        if (profile.optionsFailed || profile.categoryOptions.isEmpty() || profile.districtOptions.isEmpty()) {
            TextButton(onClick = { onEvent(ProviderSetupUiEvent.RetryOptions) }, enabled = !state.isBusy && !profile.optionsLoading) {
                Text(stringResource(Res.string.provider_setup_retry))
            }
        }
        ProviderPrimarySkillDropdown(
            categories = profile.categoryOptions,
            selectedId = profile.primaryCategoryId,
            onSelected = { onEvent(ProviderSetupUiEvent.PrimaryCategoryChanged(it)) },
            enabled = editable && !profile.optionsLoading && !profile.optionsFailed
        )
        SpecializationsInput(profile.skills, { onEvent(ProviderSetupUiEvent.SkillsChanged(it)) })
        Section(stringResource(Res.string.provider_setup_years))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProviderExperienceRange.entries.forEach { range ->
                val label = stringResource(when (range) {
                    ProviderExperienceRange.ONE_TO_TWO -> Res.string.provider_setup_experience_1_2
                    ProviderExperienceRange.THREE_TO_FIVE -> Res.string.provider_setup_experience_3_5
                    ProviderExperienceRange.FIVE_TO_NINE -> Res.string.provider_setup_experience_5_9
                    ProviderExperienceRange.TEN_PLUS -> Res.string.provider_setup_experience_10_plus
                })
                ProviderChoiceChip(label, profile.experienceRange == range,
                    { onEvent(ProviderSetupUiEvent.ExperienceRangeChanged(range)) }, enabled = editable)
            }
        }
        Hint(stringResource(Res.string.provider_setup_years_hint))
        HorizontalDivider()
        ProviderProfileSection(stringResource(Res.string.provider_setup_coverage_rates), Res.drawable.book_icon)
        Section(stringResource(Res.string.provider_setup_coverage))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            profile.districtOptions.forEach { district ->
                val selected = district.id in profile.coverageAreaIds
                ProviderChoiceChip(district.name, selected, {
                    onEvent(ProviderSetupUiEvent.CoverageChanged(
                        if (selected) profile.coverageAreaIds - district.id else profile.coverageAreaIds + district.id
                    ))
                }, enabled = editable && !profile.optionsLoading)
            }
            ProviderChoiceChip(stringResource(Res.string.provider_setup_all_areas), profile.coversAllAreas, {
                onEvent(ProviderSetupUiEvent.AllCoverageChanged(!profile.coversAllAreas))
            }, enabled = editable && !profile.optionsLoading && profile.districtOptions.isNotEmpty())
        }
        TextEntry(
            stringResource(Res.string.provider_setup_rate), profile.pricingSummary,
            { onEvent(ProviderSetupUiEvent.PricingChanged(it)) },
            isRequired = true, enabled = editable, numeric = true, keyboardType = KeyboardType.Decimal,
            has_leading_icon = true, icon = Res.drawable.price_icon
        )
        Hint(stringResource(Res.string.provider_setup_rate_hint))
        HorizontalDivider()
        ProviderProfileSection(stringResource(Res.string.provider_setup_professional_language), Res.drawable.document_icon)
        OutlinedTextField(
            value = profile.bio, onValueChange = { onEvent(ProviderSetupUiEvent.BioChanged(it)) },
            modifier = Modifier.fillMaxWidth(), label = { Text(stringResource(Res.string.provider_setup_bio)) },
            minLines = 4, enabled = editable
        )
        Hint(stringResource(Res.string.provider_setup_bio_hint))
        ProviderSetupStatus(state, profile.error, onEvent)
    }
}
