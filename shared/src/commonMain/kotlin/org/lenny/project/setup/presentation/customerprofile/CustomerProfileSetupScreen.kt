package org.lenny.project.setup.presentation.customerprofile

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.catalog.CatalogScreen
import org.lenny.project.setup.components.Hint
import org.lenny.project.setup.components.IdentitySection
import org.lenny.project.setup.components.PhotoSection
import org.lenny.project.setup.components.ProfilePage
import org.lenny.project.theme.primary
import org.lenny.project.utils.rememberProfileCameraLauncher


@Composable
fun CustomerProfileSetupScreen(
    viewModel: CustomerProfileSetupViewModel=koinViewModel(),
    onBack: () -> Unit,
    onNavigateToScreen: (CatalogScreen) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val galleryPicker = rememberFilePickerLauncher(
        type = FileKitType.Image,
        onError = { error ->
            viewModel.onEvent(
                CustomerProfileSetupUiEvent.ErrorOccurred(
                    error.message?:"error occured"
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
    LaunchedEffect(state.isCompleted) {
        if (state.isCompleted) {
            onNavigateToScreen(CatalogScreen.CUSTOMER_HOME)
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
        title = "Customer Profile Setup",
        subtitle = "Set up your profile",
        onBack = onBack,
        buttonText = if (state.isSubmitting) {
            "Saving profile..."
        } else {
            "Continue"
        },
        continueEnabled = state.canContinue,
        onContinue = {
            onEvent(
                CustomerProfileSetupUiEvent.ContinueClicked
            )
        }
    ) {
        Hint("Tell us a little about yourself to get started.")

        IdentitySection(
            state = state,
            onEvent = onEvent
        )

        Spacer(Modifier.height(8.dp))

        PhotoSection(
            photo = state.photo,
            onPickPhoto = onPickPhoto,
            onTakePhoto = onTakePhoto,
            onRemovePhoto = {
                onEvent(
                    CustomerProfileSetupUiEvent.PhotoChanged(null)
                )
            }
        )

        Hint(
            "Profile photos are optional and can be updated anytime in account settings."
        )

        state.errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (state.isCompleted) {
            Text(
                text = "Profile details are ready.",
                color = primary
            )
        }
    }
}