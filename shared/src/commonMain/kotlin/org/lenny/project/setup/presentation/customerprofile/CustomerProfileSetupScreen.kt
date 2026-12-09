package org.lenny.project.setup.presentation.customerprofile

import lenny.shared.generated.resources.provider_setup_error_photo_read
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.setup_continue
import lenny.shared.generated.resources.setup_customer_profile_setup
import lenny.shared.generated.resources.setup_profile_details_are_ready
import lenny.shared.generated.resources.setup_photo_required
import lenny.shared.generated.resources.setup_saving_profile
import lenny.shared.generated.resources.setup_set_up_your_profile
import lenny.shared.generated.resources.setup_tell_us_a_little_about_yourself_to_get_started
import lenny.shared.generated.resources.Res
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.setup.components.Hint
import org.lenny.project.setup.components.IdentitySection
import org.lenny.project.setup.components.PhotoSection
import org.lenny.project.setup.components.ProfilePage
import org.lenny.project.theme.primary
import org.lenny.project.utils.rememberProfileCameraLauncher


@Composable
fun CustomerProfileSetupScreen(
    viewModel: CustomerProfileSetupViewModel = koinViewModel(),
    onBack: () -> Unit,
    onContinue: () -> Unit
)  {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val photoError = stringResource(Res.string.provider_setup_error_photo_read)
    val galleryPicker = rememberFilePickerLauncher(
        type = FileKitType.Image,
        onError = { error ->
            viewModel.onEvent(
                CustomerProfileSetupUiEvent.ErrorOccurred(
                    error.message ?: photoError
                )
            )
        }
    ) { file ->
        file?.let {
            viewModel.onEvent(
                CustomerProfileSetupUiEvent.PhotoChanged(it)
            )
        }
    }

    val takePhoto = rememberProfileCameraLauncher(
        onPhoto = { file ->
            viewModel.onEvent(
                CustomerProfileSetupUiEvent.PhotoChanged(file)
            )
        },
        onError = { message ->
            viewModel.onEvent(
                CustomerProfileSetupUiEvent.ErrorOccurred(message)
            )
        }
    )
    LaunchedEffect(state.isProfileSaved) {
        if (state.isProfileSaved) {
            onContinue()
        }
    }

    CustomerProfileSetupContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onPickPhoto = { galleryPicker.launch() },
        onTakePhoto = takePhoto

    )
}
@Composable
private fun CustomerProfileSetupContent(
    state: CustomerProfileSetupUiState,
    onEvent: (CustomerProfileSetupUiEvent) -> Unit,
    onBack: () -> Unit,
    onPickPhoto: () -> Unit,
    onTakePhoto: () -> Unit
) {
    ProfilePage(
        title = stringResource(Res.string.setup_customer_profile_setup),
        subtitle = stringResource(Res.string.setup_set_up_your_profile),
        onBack = onBack,
        buttonText = if (state.isSubmitting) {
            stringResource(Res.string.setup_saving_profile)
        } else {
            stringResource(Res.string.setup_continue)
        },
        continueEnabled = !state.isInteractionLocked && !state.isLoadingDistricts && !state.districtLoadFailed,
        onContinue = {
            onEvent(
                CustomerProfileSetupUiEvent.ContinueClicked
            )
        }
    ) {
        Hint(stringResource(Res.string.setup_tell_us_a_little_about_yourself_to_get_started))

        IdentitySection(
            state = state,
            onEvent = onEvent
        )

        Spacer(Modifier.height(8.dp))

        PhotoSection(
            photo = state.photo,
            savedPhoto = state.profilePhotoBytes ?: state.profilePhotoUrl,
            enabled = !state.isInteractionLocked,
            onPickPhoto = onPickPhoto,
            onTakePhoto = onTakePhoto,
            onRemovePhoto = {
                onEvent(
                    CustomerProfileSetupUiEvent.PhotoChanged(null)
                )
            }
        )

        org.lenny.project.setup.presentation.SetupIssues(state.issues.filter { it.field == "photo" }, autoScroll = state.issues.firstOrNull()?.field == "photo")

        Hint(
            stringResource(Res.string.setup_photo_required)
        )

        org.lenny.project.setup.presentation.SetupIssues(state.issues, autoScroll = state.issues.firstOrNull()?.field !in setOf("fullName", "email", "phone", "serviceAreaId", "preferredLanguage", "dateOfBirth", "gender", "photo"))

        state.errorResource?.let { message ->
            Text(
                text = stringResource(message),
                color = MaterialTheme.colorScheme.error
            )
        }

        state.errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (state.isProfileSaved) {
            Text(
                text = stringResource(Res.string.setup_profile_details_are_ready),
                color = primary
            )
        }
    }
}