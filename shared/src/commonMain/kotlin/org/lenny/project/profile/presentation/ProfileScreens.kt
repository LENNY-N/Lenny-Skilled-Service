@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@file:Suppress("DEPRECATION")

package org.lenny.project.profile.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.profile.components.SmallLabel

@Composable
fun CustomerEditProfileScreen(
    onLogout: () -> Unit,
    onBack: () -> Unit,
    onUnavailable: () -> Unit,
    registerLeaveGuard: (((() -> Unit) -> Unit)?) -> Unit,
    onSaved: suspend () -> Unit,
    viewModel: CustomerProfileViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val accountState by viewModel.account.uiState.collectAsStateWithLifecycle()
    val currentOnSaved by rememberUpdatedState(onSaved)
    LaunchedEffect(viewModel) { viewModel.effects.collect { currentOnSaved() } }
    ProfileLeaveGuard(
        state.hasUnsavedChanges || accountState.hasUnsavedChanges,
        state.isSaving || accountState.isBusy,
        onDiscard = {
            viewModel.onEvent(CustomerProfileUiEvent.Discard); viewModel.account.onEvent(
            ProfileAccountUiEvent.Discard
        )
        },
        onBack = onBack,
        register = registerLeaveGuard
    ) { requestLeave ->
        Box(Modifier.fillMaxSize()) {
            if (state.isLoading) CircularProgressIndicator()
            else if (state.original == null) ProfileLoadError(state.error) {
                viewModel.onEvent(
                    CustomerProfileUiEvent.Retry
                )
            }
            else CustomerEditProfileContent(
                profile = state.draft,
                onDraftChanged = { viewModel.onEvent(CustomerProfileUiEvent.DraftChanged(it)) },
                onSave = { viewModel.onEvent(CustomerProfileUiEvent.Save) },
                onChangePhoto = onUnavailable,
                avatar = state.original?.profilePhotoUrl?.let { rememberAsyncImagePainter(it) },
                isSaving = state.isSaving,
                errorMessage = state.error?.let { stringResource(it.resource()) },
                hasUnsavedChanges = state.hasUnsavedChanges, fieldErrors = state.fieldErrors,
                locationContent = {
                    var expanded by remember { mutableStateOf(false) }
                    SmallLabel(stringResource(Res.string.edit_profile_location))
                    Box {
                        OutlinedButton(onClick = { expanded = true }, enabled = !state.isSaving) {
                            Text(state.draft.location.ifBlank { stringResource(Res.string.edit_profile_location) })
                        }
                        DropdownMenu(
                            expanded,
                            { expanded = false },
                            modifier = Modifier.heightIn(max = 280.dp)
                        ) {
                            state.districts.forEach { area ->
                                DropdownMenuItem(text = { Text(area.name) }, onClick = {
                                    viewModel.onEvent(
                                        CustomerProfileUiEvent.DraftChanged(
                                            state.draft.copy(
                                                location = area.name,
                                                serviceAreaId = area.id
                                            )
                                        )
                                    )
                                    expanded = false
                                })
                            }
                        }
                    }
                },
                accountContent = {
                    ProfileAccountContent(
                        accountState,
                        viewModel.account,
                        onUnavailable,
                        { requestLeave(onLogout) },
                        onSaved
                    )
                }
            )
        }
    }
}

@Composable
fun ProviderEditProfileScreen(
    onLogout: () -> Unit,
    onBack: () -> Unit,
    onUnavailable: () -> Unit,
    registerLeaveGuard: (((() -> Unit) -> Unit)?) -> Unit,
    onSaved: suspend () -> Unit,
    viewModel: ProviderProfileViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val avatar = rememberAsyncImagePainter(state.profilePhotoUrl)
    val avatarState by avatar.state.collectAsStateWithLifecycle()
    val accountState by viewModel.account.uiState.collectAsStateWithLifecycle()
    var showAvailability by remember { mutableStateOf(false) }
    val currentOnSaved by rememberUpdatedState(onSaved)
    LaunchedEffect(viewModel) { viewModel.effects.collect { currentOnSaved() } }
    ProfileLeaveGuard(
        state.hasUnsavedChanges || accountState.hasUnsavedChanges,
        state.isSaving || accountState.isBusy,
        onDiscard = {
            viewModel.onEvent(ProviderProfileUiEvent.Discard); viewModel.account.onEvent(
            ProfileAccountUiEvent.Discard
        )
        },
        onBack = onBack,
        register = registerLeaveGuard
    ) { requestLeave ->
        Box(Modifier.fillMaxSize()) {
            if (state.isLoading) CircularProgressIndicator()
            else if (state.original == null) ProfileLoadError(state.error) {
                viewModel.onEvent(
                    ProviderProfileUiEvent.Retry
                )
            }
            else ProviderEditProfileContent(
                profile = state.draft,
                onDraftChanged = { viewModel.onEvent(ProviderProfileUiEvent.DraftChanged(it)) },
                onSave = { viewModel.onEvent(ProviderProfileUiEvent.Save) },
                onChangePhoto = onUnavailable,
                onWorkingHoursClick = { showAvailability = true },
                onReplaceCv = onUnavailable, onManagePortfolio = onUnavailable,
                workingHours = accountState.availability.original?.let {
                    stringResource(
                        Res.string.profile_schedule_count,
                        it.ranges.size
                    )
                }
                    ?: stringResource(Res.string.edit_profile_not_configured),
                activeService = accountState.availability.original?.available == true,
                isSaving = state.isSaving,
                errorMessage = state.error?.let { stringResource(it.resource()) },
                hasUnsavedChanges = state.hasUnsavedChanges, fieldErrors = state.fieldErrors,
                categoryContent = { ProfileCategoriesContent(accountState, viewModel.account) },
                accountContent = {
                    ProfileAccountContent(
                        accountState,
                        viewModel.account,
                        onUnavailable,
                        { requestLeave(onLogout) },
                        onSaved
                    )
                },
                avatar = avatar.takeIf { avatarState is AsyncImagePainter.State.Success }
            )
        }
    }
    if (showAvailability) ProfileAvailabilityDialog(
        accountState,
        viewModel.account
    ) { showAvailability = false }
}

@Composable
private fun ProfileLoadError(error: ProfileError?, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfileFieldError(error ?: ProfileError.LOAD_FAILED)
        Button(onClick = onRetry) { Text(stringResource(Res.string.profile_retry)) }
    }
}

/** Intercepts tab, logout and system back navigation before any draft is discarded. */
@Composable
private fun ProfileLeaveGuard(
    dirty: Boolean,
    busy: Boolean,
    onDiscard: () -> Unit,
    onBack: () -> Unit,
    register: (((() -> Unit) -> Unit)?) -> Unit,
    content: @Composable (((() -> Unit) -> Unit)) -> Unit
) {
    val currentDirty by rememberUpdatedState(dirty)
    val currentBusy by rememberUpdatedState(busy)
    val currentDiscard by rememberUpdatedState(onDiscard)
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val requestLeave: (() -> Unit) -> Unit = remember {
        { action ->
            if (!currentBusy) {
                if (currentDirty) pending = action else action()
            }
        }
    }
    val currentRegister by rememberUpdatedState(register)
    DisposableEffect(Unit) {
        currentRegister(requestLeave)
        onDispose { currentRegister(null) }
    }
    BackHandler(enabled = dirty || busy) { requestLeave(onBack) }
    content(requestLeave)
    if (pending != null) AlertDialog(
        onDismissRequest = { pending = null },
        title = { Text(stringResource(Res.string.profile_discard_title)) },
        text = { Text(stringResource(Res.string.profile_discard_body)) },
        confirmButton = {
            TextButton(onClick = {
                val action = pending
                pending = null
                currentDiscard()
                action?.invoke()
            }) { Text(stringResource(Res.string.profile_discard)) }
        },
        dismissButton = {
            TextButton(onClick = {
                pending = null
            }) { Text(stringResource(Res.string.profile_stay)) }
        }
    )
}
