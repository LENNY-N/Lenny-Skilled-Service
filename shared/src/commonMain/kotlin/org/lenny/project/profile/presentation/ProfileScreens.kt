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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.util.toImageBitmap
import kotlinx.coroutines.CancellationException
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.profile.components.ProfileScreenSkeleton
import org.lenny.project.profile.components.SmallLabel
import org.lenny.project.theme.border
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.softTextGray
import org.lenny.project.theme.surface
import org.lenny.project.utils.localizedOptionLabel
import org.lenny.project.theme.text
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
    bottomBar: @Composable () -> Unit = {},
    viewModel: CustomerProfileViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val accountState by viewModel.account.uiState.collectAsStateWithLifecycle()
    var showRatingsReviews by remember { mutableStateOf(false) }
    val currentOnSaved by rememberUpdatedState(onSaved)
    LaunchedEffect(viewModel) { viewModel.effects.collect { currentOnSaved() } }
    BackHandler(enabled = showRatingsReviews) { showRatingsReviews = false }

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
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = org.lenny.project.theme.background,
            bottomBar = bottomBar
        ) { innerPadding ->
            Box(Modifier.fillMaxSize().padding(innerPadding)) {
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
                    else if (showRatingsReviews) {
                        ProviderRatingsReviewsSubScreen(
                            reputation = state.reputation,
                            onRetry = { viewModel.onEvent(CustomerProfileUiEvent.RetryReputation) },
                            onLoadMoreReviews = { viewModel.onEvent(CustomerProfileUiEvent.LoadMoreReviews) },
                            onBack = { showRatingsReviews = false },
                            completedLabel = stringResource(Res.string.edit_profile_jobs_hired),
                            subtitle = stringResource(Res.string.edit_profile_customer_ratings_reviews_subtitle)
                        )
                    }
                    else {
                        val reputation = state.reputation
                        val formattedRating = reputation.averageRating?.let { value ->
                            val tenths = (value * 10f).roundToInt()
                            "${tenths / 10}.${tenths % 10}"
                        }
                        val reviewCountText = pluralStringResource(
                            Res.plurals.ui_review_count,
                            reputation.reviewCount,
                            reputation.reviewCount
                        )
                        val ratingsSummary = when {
                            formattedRating != null -> stringResource(
                                Res.string.edit_profile_ratings_summary_format,
                                formattedRating,
                                reviewCountText
                            )
                            reputation.reviewCount > 0 -> reviewCountText
                            else -> stringResource(Res.string.public_provider_no_reviews)
                        }
                        CustomerEditProfileContent(
                            profile = state.draft,
                            onDraftChanged = { viewModel.onEvent(CustomerProfileUiEvent.DraftChanged(it)) },
                            onSave = { viewModel.onEvent(CustomerProfileUiEvent.Save) },
                            onChangePhoto = { photoPicker.launch() },
                            avatar = if (showCustomerAvatar) customerAvatar else null,
                            completedJobs = reputation.completedBookings?.toString()
                                ?: if (!reputation.isLoading) "0" else null,
                            rating = formattedRating,
                            reviewsLabel = if (reputation.reviewCount > 0) reviewCountText else null,
                            ratingsSummary = ratingsSummary,
                            onRatingsReviewsClick = { showRatingsReviews = true },
                            isSaving = state.isSaving,
                            errorMessage = state.error?.let { stringResource(it.resource()) },
                            hasUnsavedChanges = state.hasUnsavedChanges,
                            fieldErrors = state.fieldErrors,
                            isAvatarLoading = isCustomerAvatarLoading,
                            isIdentityVerified = accountState.verification.original?.status in setOf(
                                "VERIFIED",
                                "APPROVED"
                            ),
                            onSettingsClick = { requestLeave(onOpenSettings) },
                            locationContent = {
                                CustomerDistrictDropdown(
                                    selectedLocation = state.draft.location,
                                    selectedServiceAreaId = state.draft.serviceAreaId,
                                    districts = state.districts,
                                    isLoading = state.isLoadingDetails && state.districts.isEmpty(),
                                    enabled = !state.isSaving,
                                    onSelect = { area ->
                                        viewModel.onEvent(
                                            CustomerProfileUiEvent.DraftChanged(
                                                state.draft.copy(
                                                    location = area.name,
                                                    serviceAreaId = area.id
                                                )
                                            )
                                        )
                                    }
                                )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerDistrictDropdown(
    selectedLocation: String,
    selectedServiceAreaId: String?,
    districts: List<ServiceArea>,
    isLoading: Boolean,
    enabled: Boolean,
    onSelect: (ServiceArea) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val canExpand = enabled && districts.isNotEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SmallLabel(stringResource(Res.string.edit_profile_location))
        if (isLoading) {
            ShimmerBox(
                Modifier.fillMaxWidth().height(52.dp),
                RoundedCornerShape(8.dp)
            )
        } else {
            ExposedDropdownMenuBox(
                expanded = expanded && canExpand,
                onExpandedChange = { expanded = it && canExpand }
            ) {
                OutlinedTextField(
                    value = localizedOptionLabel(selectedLocation),
                    onValueChange = {},
                    readOnly = true,
                    enabled = canExpand,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.setup_select_district),
                            fontSize = 12.sp,
                            color = secondaryText
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.location_icon),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = primary
                        )
                    },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(
                            expanded = expanded && canExpand
                        )
                    },
                    textStyle = TextStyle(
                        fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                        fontSize = 12.sp,
                        color = text
                    ),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primary,
                        unfocusedBorderColor = border,
                        disabledBorderColor = border,
                        focusedContainerColor = softSurface,
                        unfocusedContainerColor = softSurface,
                        disabledContainerColor = softSurface,
                        focusedTextColor = text,
                        unfocusedTextColor = text,
                        disabledTextColor = softTextGray
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(
                            ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                            enabled = canExpand
                        )
                )

                ExposedDropdownMenu(
                    expanded = expanded && canExpand,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.heightIn(max = 250.dp),
                    containerColor = surface
                ) {
                    districts.forEach { area ->
                        val isSelected = area.id == selectedServiceAreaId ||
                            (selectedServiceAreaId == null && area.name == selectedLocation)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = localizedOptionLabel(area.name),
                                    fontSize = 12.sp,
                                    color = if (isSelected) primary else text
                                )
                            },
                            onClick = {
                                onSelect(area)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

private enum class ProviderProfileSubScreen {
    RATINGS_REVIEWS,
    SERVICES_SKILLS,
    SERVICE_AREA,
    YEARS_EXPERIENCE,
    PRICING,
    BIO,
    WORKING_HOURS,
    CV_RESUME,
    QUALIFICATIONS,
    PORTFOLIO
}

@Composable
fun ProviderEditProfileScreen(
    onLogout: () -> Unit,
    onBack: () -> Unit,
    onUnavailable: () -> Unit,
    registerLeaveGuard: (((() -> Unit) -> Unit)?) -> Unit,
    onSaved: suspend () -> Unit,
    onOpenSettings: () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    viewModel: ProviderProfileViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val accountState by viewModel.account.uiState.collectAsStateWithLifecycle()
    var activeSubScreen by remember { mutableStateOf<ProviderProfileSubScreen?>(null) }
    val currentOnSaved by rememberUpdatedState(onSaved)
    LaunchedEffect(viewModel) { viewModel.effects.collect { currentOnSaved() } }
    BackHandler(enabled = activeSubScreen != null) { activeSubScreen = null }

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
    val portfolioPicker = rememberFilePickerLauncher(type = FileKitType.Image) { file ->
        if (file != null) {
            viewModel.onEvent(
                ProviderProfileUiEvent.UploadPreviousWork(
                    title = "",
                    description = "",
                    file = file
                )
            )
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
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = org.lenny.project.theme.background,
            bottomBar = bottomBar
        ) { innerPadding ->
            Box(Modifier.fillMaxSize().padding(innerPadding)) {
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
                    else when (activeSubScreen) {
                        ProviderProfileSubScreen.RATINGS_REVIEWS -> ProviderRatingsReviewsSubScreen(
                            reputation = state.reputation,
                            onRetry = { viewModel.onEvent(ProviderProfileUiEvent.RetryReputation) },
                            onLoadMoreReviews = { viewModel.onEvent(ProviderProfileUiEvent.LoadMoreReviews) },
                            onBack = { activeSubScreen = null }
                        )

                        ProviderProfileSubScreen.SERVICES_SKILLS -> ProviderServicesSkillsSubScreen(
                            accountState = accountState,
                            controller = viewModel.account,
                            onBack = { activeSubScreen = null }
                        )

                        ProviderProfileSubScreen.SERVICE_AREA -> ProviderServiceAreaSubScreen(
                            state = state,
                            onDraftChanged = {
                                viewModel.onEvent(
                                    ProviderProfileUiEvent.DraftChanged(
                                        it
                                    )
                                )
                            },
                            onSave = { viewModel.onEvent(ProviderProfileUiEvent.Save) },
                            onBack = { activeSubScreen = null }
                        )

                        ProviderProfileSubScreen.YEARS_EXPERIENCE -> ProviderYearsExperienceSubScreen(
                            state = state,
                            onDraftChanged = {
                                viewModel.onEvent(
                                    ProviderProfileUiEvent.DraftChanged(
                                        it
                                    )
                                )
                            },
                            onSave = { viewModel.onEvent(ProviderProfileUiEvent.Save) },
                            onBack = { activeSubScreen = null }
                        )

                        ProviderProfileSubScreen.PRICING -> ProviderPricingSubScreen(
                            state = state,
                            onDraftChanged = {
                                viewModel.onEvent(
                                    ProviderProfileUiEvent.DraftChanged(
                                        it
                                    )
                                )
                            },
                            onSave = { viewModel.onEvent(ProviderProfileUiEvent.Save) },
                            onBack = { activeSubScreen = null }
                        )

                        ProviderProfileSubScreen.BIO -> ProviderProfessionalBioSubScreen(
                            state = state,
                            onDraftChanged = {
                                viewModel.onEvent(
                                    ProviderProfileUiEvent.DraftChanged(
                                        it
                                    )
                                )
                            },
                            onSave = { viewModel.onEvent(ProviderProfileUiEvent.Save) },
                            onBack = { activeSubScreen = null }
                        )

                        ProviderProfileSubScreen.WORKING_HOURS -> ProviderWorkingHoursSubScreen(
                            state = accountState,
                            controller = viewModel.account,
                            onBack = { activeSubScreen = null }
                        )

                        ProviderProfileSubScreen.CV_RESUME -> ProviderCvResumeSubScreen(
                            cvDocument = accountState.verification.original?.cvDocument,
                            verificationSection = accountState.verification,
                            isBusy = accountState.isBusy,
                            onViewCv = {
                                accountState.verification.original?.cvDocument?.let { cvDoc ->
                                    viewModel.account.onEvent(
                                        ProfileAccountUiEvent.DownloadEvidence(
                                            cvDoc
                                        )
                                    )
                                }
                            },
                            onReplaceCv = { cvPicker.launch() },
                            onRetry = { viewModel.account.onEvent(ProfileAccountUiEvent.Retry) },
                            onBack = { activeSubScreen = null }
                        )

                        ProviderProfileSubScreen.QUALIFICATIONS -> ProviderQualificationsSubScreen(
                            certificates = accountState.verification.original?.certificates.orEmpty(),
                            qualifications = state.original?.qualifications.orEmpty(),
                            verificationSection = accountState.verification,
                            isBusy = accountState.isBusy,
                            onViewCertificate = { certDoc ->
                                viewModel.account.onEvent(
                                    ProfileAccountUiEvent.DownloadEvidence(
                                        certDoc
                                    )
                                )
                            },
                            onAddCertificate = { certPicker.launch() },
                            onRetry = { viewModel.account.onEvent(ProfileAccountUiEvent.Retry) },
                            onBack = { activeSubScreen = null }
                        )

                        ProviderProfileSubScreen.PORTFOLIO -> ProviderPortfolioSubScreen(
                            previousWork = state.original?.previousWork.orEmpty(),
                            portfolioItems = accountState.verification.original?.portfolioItems.orEmpty(),
                            verificationSection = accountState.verification,
                            isUploading = state.isUploadingWork,
                            uploadError = state.workUploadError,
                            isBusy = accountState.isBusy || state.isUploadingWork,
                            onViewItem = { item ->
                                viewModel.account.onEvent(
                                    ProfileAccountUiEvent.DownloadEvidence(
                                        item
                                    )
                                )
                            },
                            onAddPhoto = { portfolioPicker.launch() },
                            onRetry = { viewModel.account.onEvent(ProfileAccountUiEvent.Retry) },
                            onBack = { activeSubScreen = null }
                        )

                        null -> {
                            val selectedIds = accountState.categories.draft.orEmpty()
                            val selectedCategoryNames = accountState.categoryOptions
                                .filter { cat -> cat.subcategories.any { it.id in selectedIds } }
                                .joinToString(", ") { it.name }
                            val reputation = state.reputation
                            val formattedRating = reputation.averageRating?.let { value ->
                                val tenths = (value * 10f).roundToInt()
                                "${tenths / 10}.${tenths % 10}"
                            }
                            val reviewCountText = pluralStringResource(
                                Res.plurals.ui_review_count,
                                reputation.reviewCount,
                                reputation.reviewCount
                            )
                            val ratingsSummary = when {
                                formattedRating != null -> stringResource(
                                    Res.string.edit_profile_ratings_summary_format,
                                    formattedRating,
                                    reviewCountText
                                )
                                reputation.reviewCount > 0 -> reviewCountText
                                else -> stringResource(Res.string.public_provider_no_reviews)
                            }
                            ProviderEditProfileContent(
                                profile = state.draft,
                                onDraftChanged = {
                                    viewModel.onEvent(
                                        ProviderProfileUiEvent.DraftChanged(
                                            it
                                        )
                                    )
                                },
                                onSave = { viewModel.onEvent(ProviderProfileUiEvent.Save) },
                                onChangePhoto = { photoPicker.launch() },
                                onServicesSkillsClick = {
                                    activeSubScreen = ProviderProfileSubScreen.SERVICES_SKILLS
                                },
                                onServiceAreaClick = {
                                    activeSubScreen = ProviderProfileSubScreen.SERVICE_AREA
                                },
                                onYearsExperienceClick = {
                                    activeSubScreen = ProviderProfileSubScreen.YEARS_EXPERIENCE
                                },
                                onPricingClick = {
                                    activeSubScreen = ProviderProfileSubScreen.PRICING
                                },
                                onBioClick = { activeSubScreen = ProviderProfileSubScreen.BIO },
                                onWorkingHoursClick = {
                                    activeSubScreen = ProviderProfileSubScreen.WORKING_HOURS
                                },
                                onCvClick = {
                                    activeSubScreen = ProviderProfileSubScreen.CV_RESUME
                                },
                                onQualificationsClick = {
                                    activeSubScreen = ProviderProfileSubScreen.QUALIFICATIONS
                                },
                                onPortfolioClick = {
                                    activeSubScreen = ProviderProfileSubScreen.PORTFOLIO
                                },
                                completedJobs = reputation.completedBookings?.toString()
                                    ?: if (!reputation.isLoading) "0" else null,
                                rating = formattedRating,
                                reviewsLabel = if (reputation.reviewCount > 0) reviewCountText else null,
                                ratingsSummary = ratingsSummary,
                                onRatingsReviewsClick = {
                                    activeSubScreen = ProviderProfileSubScreen.RATINGS_REVIEWS
                                },
                                selectedCategorySummary = selectedCategoryNames.ifBlank { state.draft.serviceCategory },
                                selectedSkillsCount = selectedIds.size,
                                cvFileName = accountState.verification.original?.cvDocument?.fileName,
                                certificatesCount = (accountState.verification.original?.certificates?.size ?: 0) +
                                    (state.original?.qualifications?.size ?: 0),
                                portfolioCount = (accountState.verification.original?.portfolioItems?.size ?: 0) +
                                    (state.original?.previousWork?.size ?: 0),
                                isSaving = state.isSaving,
                                errorMessage = state.error?.let { stringResource(it.resource()) },
                                hasUnsavedChanges = state.hasUnsavedChanges,
                                fieldErrors = state.fieldErrors,
                                isAvatarLoading = isProviderAvatarLoading,
                                isIdentityVerified = accountState.verification.original?.status in setOf(
                                    "VERIFIED",
                                    "APPROVED"
                                ),
                                isVerificationLoading = accountState.verification.original == null && accountState.verification.error == null,
                                verificationError = accountState.verification.error?.let {
                                    stringResource(
                                        it.resource()
                                    )
                                },
                                onSettingsClick = { requestLeave(onOpenSettings) },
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
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !isSaving && imageBitmap != null
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(if (isSaving) Res.string.profile_photo_saving else Res.string.profile_photo_save))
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
