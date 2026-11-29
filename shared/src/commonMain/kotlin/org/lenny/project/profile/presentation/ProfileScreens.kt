@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@file:Suppress("DEPRECATION")

package org.lenny.project.profile.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.util.toImageBitmap
import kotlinx.coroutines.CancellationException
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.profile.components.ProfileAvailabilityBottomSheet
import org.lenny.project.profile.components.ProfileScreenSkeleton
import org.lenny.project.profile.components.SmallLabel
import org.lenny.project.utils.components.LennyPullToRefreshBox
import org.lenny.project.utils.components.ShimmerBox
import org.lenny.project.utils.components.ShimmerCircle

@Composable
fun CustomerEditProfileScreen(
    onLogout: () -> Unit,
    onBack: () -> Unit,
    onUnavailable: () -> Unit,
    registerLeaveGuard: (((() -> Unit) -> Unit)?) -> Unit,
    onSaved: suspend () -> Unit,
    onOpenSettings: () -> Unit = {},
    viewModel: CustomerProfileViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val accountState by viewModel.account.uiState.collectAsStateWithLifecycle()
    val currentOnSaved by rememberUpdatedState(onSaved)
    LaunchedEffect(viewModel) { viewModel.effects.collect { currentOnSaved() } }

    var pendingPhotoFile by remember { mutableStateOf<PlatformFile?>(null) }
    val photoPicker = rememberFilePickerLauncher(type = FileKitType.Image) { file ->
        if (file != null) pendingPhotoFile = file
    }
    LaunchedEffect(accountState.photo.original) {
        if (accountState.photo.original != null) {
            pendingPhotoFile = null
        }
    }

    ProfileLeaveGuard(
        state.hasUnsavedChanges || accountState.hasUnsavedChanges,
        state.isSaving || accountState.isBusy,
        onDiscard = {
            viewModel.onEvent(CustomerProfileUiEvent.Discard)
            viewModel.account.onEvent(ProfileAccountUiEvent.Discard)
            pendingPhotoFile = null
        },
        onBack = onBack,
        register = registerLeaveGuard
    ) { requestLeave ->
        val customerImageModel: Any? = accountState.photo.original
            ?: state.original?.profilePhotoBytes
            ?: state.original?.profilePhotoUrl?.takeIf {
                it.startsWith(
                    "http://",
                    ignoreCase = true
                ) || it.startsWith("https://", ignoreCase = true)
            }
        val customerAvatar = customerImageModel?.let { rememberAsyncImagePainter(it) }
        val customerAvatarState by customerAvatar?.state?.collectAsStateWithLifecycle()
            ?: remember { mutableStateOf(null) }
        val showCustomerAvatar =
            customerAvatar != null && customerAvatarState !is AsyncImagePainter.State.Error
        val isCustomerAvatarLoading =
            customerImageModel != null && customerAvatarState is AsyncImagePainter.State.Loading
        LaunchedEffect(customerAvatarState) {
            if (customerAvatarState is AsyncImagePainter.State.Error) {
                val err = (customerAvatarState as AsyncImagePainter.State.Error).result.throwable
                println(">>> [CUSTOMER AVATAR COIL ERROR]: ${err::class.simpleName} - ${err.message}")
            }
        }
        Box(Modifier.fillMaxSize()) {
            if (state.isLoading && state.original == null) ProfileScreenSkeleton()
            else LennyPullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { viewModel.onEvent(CustomerProfileUiEvent.Refresh) },
                modifier = Modifier.fillMaxSize()
            ) {
                if (state.original == null) ProfileLoadError(state.error) {
                    viewModel.onEvent(
                        CustomerProfileUiEvent.Retry
                    )
                }
                else CustomerEditProfileContent(
                profile = state.draft,
                onDraftChanged = { viewModel.onEvent(CustomerProfileUiEvent.DraftChanged(it)) },
                onSave = { viewModel.onEvent(CustomerProfileUiEvent.Save) },
                onChangePhoto = { photoPicker.launch() },
                avatar = if (showCustomerAvatar) customerAvatar else null,
                isSaving = state.isSaving,
                errorMessage = state.error?.let { stringResource(it.resource()) },
                hasUnsavedChanges = state.hasUnsavedChanges,
                fieldErrors = state.fieldErrors,
                isAvatarLoading = isCustomerAvatarLoading,
                onSettingsClick = { requestLeave(onOpenSettings) },
                locationContent = {
                    var expanded by remember { mutableStateOf(false) }
                    SmallLabel(stringResource(Res.string.edit_profile_location))
                    if (state.isLoadingDetails && state.districts.isEmpty()) {
                        ShimmerBox(Modifier.width(180.dp).height(40.dp), RoundedCornerShape(8.dp))
                    } else {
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
                    }
                },
                accountContent = {
                    ProfileAccountContent(
                        accountState,
                        viewModel.account,
                        onSaved
                    )
                }
            )
            }
        }
    }
    pendingPhotoFile?.let { file ->
        ProfilePhotoPreviewDialog(
            file = file,
            isSaving = accountState.photo.isSaving,
            error = accountState.photo.error,
            onConfirm = { viewModel.account.onEvent(ProfileAccountUiEvent.SavePhoto(file)) },
            onDismiss = {
                if (!accountState.photo.isSaving) {
                    pendingPhotoFile = null
                    viewModel.account.onEvent(ProfileAccountUiEvent.DiscardPhoto)
                }
            }
        )
    }
}

@Composable
fun ProviderEditProfileScreen(
    onLogout: () -> Unit,
    onBack: () -> Unit,
    onUnavailable: () -> Unit,
    registerLeaveGuard: (((() -> Unit) -> Unit)?) -> Unit,
    onSaved: suspend () -> Unit,
    onOpenSettings: () -> Unit = {},
    viewModel: ProviderProfileViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val accountState by viewModel.account.uiState.collectAsStateWithLifecycle()
    var showAvailability by remember { mutableStateOf(false) }
    val currentOnSaved by rememberUpdatedState(onSaved)
    LaunchedEffect(viewModel) { viewModel.effects.collect { currentOnSaved() } }

    var pendingPhotoFile by remember { mutableStateOf<PlatformFile?>(null) }
    val photoPicker = rememberFilePickerLauncher(type = FileKitType.Image) { file ->
        if (file != null) pendingPhotoFile = file
    }
    val cvPicker = rememberFilePickerLauncher(
        type = FileKitType.File("pdf", "jpg", "jpeg", "png")
    ) { file ->
        if (file != null) {
            viewModel.account.onEvent(ProfileAccountUiEvent.SubmitDocument("cv", file))
        }
    }
    val certPicker = rememberFilePickerLauncher(
        type = FileKitType.File("pdf", "jpg", "jpeg", "png")
    ) { file ->
        if (file != null) {
            viewModel.account.onEvent(ProfileAccountUiEvent.SubmitDocument("certificate", file))
        }
    }
    LaunchedEffect(accountState.photo.original) {
        if (accountState.photo.original != null) {
            pendingPhotoFile = null
        }
    }

    val providerImageModel: Any? = accountState.photo.original
        ?: state.profilePhotoBytes
        ?: state.profilePhotoUrl?.takeIf {
            it.startsWith(
                "http://",
                ignoreCase = true
            ) || it.startsWith("https://", ignoreCase = true)
        }
    val avatar = providerImageModel?.let { rememberAsyncImagePainter(it) }
    val avatarState by avatar?.state?.collectAsStateWithLifecycle() ?: remember {
        mutableStateOf(
            null
        )
    }
    val showProviderAvatar = avatar != null && avatarState !is AsyncImagePainter.State.Error
    val isProviderAvatarLoading =
        providerImageModel != null && avatarState is AsyncImagePainter.State.Loading
    LaunchedEffect(avatarState) {
        if (avatarState is AsyncImagePainter.State.Error) {
            val err = (avatarState as AsyncImagePainter.State.Error).result.throwable
            println(">>> [PROVIDER AVATAR COIL ERROR]: ${err::class.simpleName} - ${err.message}")
        }
    }

    ProfileLeaveGuard(
        state.hasUnsavedChanges || accountState.hasUnsavedChanges,
        state.isSaving || accountState.isBusy,
        onDiscard = {
            viewModel.onEvent(ProviderProfileUiEvent.Discard)
            viewModel.account.onEvent(ProfileAccountUiEvent.Discard)
            pendingPhotoFile = null
        },
        onBack = onBack,
        register = registerLeaveGuard
    ) { requestLeave ->
        Box(Modifier.fillMaxSize()) {
            if (state.isLoading && state.original == null) ProfileScreenSkeleton()
            else LennyPullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { viewModel.onEvent(ProviderProfileUiEvent.Refresh) },
                modifier = Modifier.fillMaxSize()
            ) {
                if (state.original == null) ProfileLoadError(state.error) {
                    viewModel.onEvent(
                        ProviderProfileUiEvent.Retry
                    )
                }
                else ProviderEditProfileContent(
                profile = state.draft,
                onDraftChanged = { viewModel.onEvent(ProviderProfileUiEvent.DraftChanged(it)) },
                onSave = { viewModel.onEvent(ProviderProfileUiEvent.Save) },
                onChangePhoto = { photoPicker.launch() },
                onWorkingHoursClick = { showAvailability = true },
                onReplaceCv = { cvPicker.launch() },
                onManageCertificate = { certPicker.launch() },
                onViewCv = accountState.verification.original?.cvDocument?.let { cvDoc ->
                    { viewModel.account.onEvent(ProfileAccountUiEvent.DownloadEvidence(cvDoc)) }
                },
                onViewCertificate = accountState.verification.original?.certificates?.firstOrNull()?.let { certDoc ->
                    { viewModel.account.onEvent(ProfileAccountUiEvent.DownloadEvidence(certDoc)) }
                },
                cvFileName = accountState.verification.original?.cvDocument?.fileName,
                certificateName = accountState.verification.original?.certificates?.let { certs ->
                    if (certs.isEmpty()) null
                    else if (certs.size == 1) certs.first().fileName
                    else "${certs.first().fileName} (+${certs.size - 1})"
                },
                certificateVerified = accountState.verification.original?.status == "VERIFIED",
                portfolioCount = accountState.verification.original?.portfolioItems?.size?.takeIf { it > 0 },
                onManagePortfolio = onUnavailable,
                workingHours = accountState.availability.original?.let {
                    stringResource(
                        Res.string.profile_schedule_count,
                        it.ranges.size
                    )
                }
                    ?: stringResource(Res.string.edit_profile_not_configured),
                activeService = accountState.availability.original?.available == true,
                availability = accountState.availability.original,
                selectedSubcategories = accountState.categoryOptions
                    .flatMap { it.subcategories }
                    .filter { it.id in accountState.categories.draft.orEmpty() }
                    .map { it.name },
                isSaving = state.isSaving,
                errorMessage = state.error?.let { stringResource(it.resource()) },
                hasUnsavedChanges = state.hasUnsavedChanges,
                fieldErrors = state.fieldErrors,
                districts = state.districts,
                isAvatarLoading = isProviderAvatarLoading,
                isDetailsLoading = state.isLoadingDetails,
                isAvailabilityLoading = accountState.availability.isLoading && accountState.availability.original == null,
                isVerificationLoading = accountState.verification.original == null && accountState.verification.error == null,
                verificationError = accountState.verification.error?.let { stringResource(it.resource()) },
                onSettingsClick = { requestLeave(onOpenSettings) },
                categoryContent = { ProfileCategoriesContent(accountState, viewModel.account) },
                accountContent = {
                    ProfileAccountContent(
                        accountState,
                        viewModel.account,
                        onSaved
                    )
                },
                avatar = if (showProviderAvatar) avatar else null
            )
            }
        }
    }
    if (showAvailability) {
        ProfileAvailabilityBottomSheet(
            state = accountState,
            controller = viewModel.account,
            onClose = {
                showAvailability = false
            }
        )
    }
    pendingPhotoFile?.let { file ->
        ProfilePhotoPreviewDialog(
            file = file,
            isSaving = accountState.photo.isSaving,
            error = accountState.photo.error,
            onConfirm = { viewModel.account.onEvent(ProfileAccountUiEvent.SavePhoto(file)) },
            onDismiss = {
                if (!accountState.photo.isSaving) {
                    pendingPhotoFile = null
                    viewModel.account.onEvent(ProfileAccountUiEvent.DiscardPhoto)
                }
            }
        )
    }
}

@Composable
private fun ProfilePhotoPreviewDialog(
    file: PlatformFile,
    isSaving: Boolean,
    error: ProfileError?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val imageBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = file) {
        value = null
        try {
            value = file.toImageBitmap()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(stringResource(Res.string.profile_photo_preview_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(160.dp).clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val bitmap = imageBitmap
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = stringResource(Res.string.profile_photo_description),
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        ShimmerCircle(160.dp)
                    }
                }
                error?.let { ProfileFieldError(it) }
                if (isSaving) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Text(stringResource(Res.string.profile_photo_saving))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !isSaving && imageBitmap != null
            ) {
                Text(stringResource(Res.string.profile_photo_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text(stringResource(Res.string.profile_photo_cancel))
            }
        }
    )
}

@Composable
private fun ProfileLoadError(error: ProfileError?, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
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
