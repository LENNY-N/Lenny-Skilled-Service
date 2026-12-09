@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package org.lenny.project.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.launch
import org.lenny.project.utils.compressImageIfNeeded
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.home.components.*
import org.lenny.project.home.presentation.servicedetails.ServiceDetailsStep
import org.lenny.project.home.presentation.servicedetails.ServiceDetailsUiEvent
import org.lenny.project.home.presentation.servicedetails.ServiceDetailsUiState
import org.lenny.project.home.presentation.servicedetails.ServiceDetailsViewModel
import org.lenny.project.jobs.domain.model.MIN_SERVICE_DESCRIPTION_LENGTH
import org.lenny.project.jobs.domain.model.serviceLocationMapsUrl
import org.lenny.project.language.domain.AppLanguage
import org.lenny.project.language.presentation.LocalResourceLocale
import org.lenny.project.utils.rememberBookingLinkLauncher
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar
import org.lenny.project.utils.localizedOptionLabel
import org.lenny.project.utils.localizedServiceArea

@Composable
fun ServiceDetailsScreen(
    viewModel: ServiceDetailsViewModel = koinViewModel(),
    modifier: Modifier = Modifier,
    submitting: Boolean = false,
    submissionFeedback: @Composable () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    val photoPickerLauncher = rememberFilePickerLauncher(
        type = FileKitType.Image
    ) { file ->
        file?.let {
            coroutineScope.launch {
                val rawBytes = it.readBytes()
                val ext = it.name.substringAfterLast('.', "").lowercase()
                val rawMime = when (ext) {
                    "png" -> "image/png"
                    "heic", "heif" -> "image/heic"
                    "webp" -> "image/webp"
                    else -> "image/jpeg"
                }
                val compressed = compressImageIfNeeded(rawBytes, it.name, rawMime)
                val nextId = (state.photos.maxOfOrNull { p -> p.id } ?: 0) + 1
                viewModel.onEvent(
                    ServiceDetailsUiEvent.PhotoAdded(
                        JobPhoto(
                            id = nextId,
                            label = compressed.fileName,
                            bytes = compressed.bytes
                        )
                    )
                )
            }
        }
    }

    ServiceDetailsContent(
        state = state,
        onEvent = viewModel::onEvent,
        onPickPhoto = { photoPickerLauncher.launch() },
        modifier = modifier,
        submitting = submitting,
        submissionFeedback = submissionFeedback
    )
}

@Composable
fun ServiceDetailsContent(
    state: ServiceDetailsUiState,
    onEvent: (ServiceDetailsUiEvent) -> Unit,
    onPickPhoto: () -> Unit,
    modifier: Modifier = Modifier,
    submitting: Boolean = false,
    submissionFeedback: @Composable () -> Unit = {}
) {
    BackHandler(enabled = state.step != ServiceDetailsStep.DESCRIPTION) {
        onEvent(ServiceDetailsUiEvent.BackClicked)
    }
    val scrollState = key(state.step) { rememberScrollState() }
    val openLink = rememberBookingLinkLauncher()
    if (state.showDatePicker) {
        AppDatePickerDialog(
            initialDate = state.preferredDate,
            onDateSelected = { selectedDate ->
                onEvent(ServiceDetailsUiEvent.DateChanged(selectedDate))
                onEvent(ServiceDetailsUiEvent.SetDatePickerVisible(false))
            },
            onDismiss = {
                onEvent(ServiceDetailsUiEvent.SetDatePickerVisible(false))
            }
        )
    }

    if (state.showTimePicker) {
        AppTimePickerDialog(
            initialTimeWindow = state.timeWindow,
            onTimeWindowSelected = { selectedWindow ->
                onEvent(ServiceDetailsUiEvent.TimeWindowChanged(selectedWindow))
                onEvent(ServiceDetailsUiEvent.SetTimePickerVisible(false))
            },
            onDismiss = {
                onEvent(ServiceDetailsUiEvent.SetTimePickerVisible(false))
            }
        )
    }

    if (state.showAreaPicker) {
        DistrictSelectionDialog(
            districts = state.availableDistricts,
            selectedArea = state.area,
            onDistrictSelected = { selectedDistrict ->
                onEvent(ServiceDetailsUiEvent.AreaChanged(selectedDistrict))
            },
            onDismiss = {
                onEvent(ServiceDetailsUiEvent.SetAreaPickerVisible(false))
            }
        )
    }

    Scaffold(
        modifier = modifier.statusBarsPadding(),
        containerColor = background,
        topBar = {
            TopBar(
                title = stringResource(when (state.step) {
                    ServiceDetailsStep.DESCRIPTION -> Res.string.home_describe_the_issue
                    ServiceDetailsStep.ISSUE_DETAILS -> Res.string.service_step_issue_details
                    ServiceDetailsStep.ADDRESS -> Res.string.service_step_address
                    ServiceDetailsStep.ADDITIONAL -> Res.string.service_step_additional
                }),
                onBack = { onEvent(ServiceDetailsUiEvent.BackClicked) }
            )
        },
        bottomBar = {
            Surface(
                color = surface,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    JobPrimaryButton(
                        title = stringResource(when {
                            state.step != ServiceDetailsStep.ADDITIONAL -> Res.string.service_step_continue
                            state.isPostJob -> Res.string.home_post_job
                            else -> Res.string.service_step_find_providers
                        }),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onEvent(when {
                                state.step != ServiceDetailsStep.ADDITIONAL -> ServiceDetailsUiEvent.ContinueClicked
                                state.isPostJob -> ServiceDetailsUiEvent.PostJobClicked
                                else -> ServiceDetailsUiEvent.FindProvidersClicked
                            })
                        },
                        enabled = !submitting && state.canContinue,
                        isLoading = submitting
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            submissionFeedback()
            if (state.step == ServiceDetailsStep.DESCRIPTION) {
                // Header
//                ServiceFormLabel(
//                    title = stringResource(Res.string.home_service_details),
//                    subtitle = stringResource(Res.string.home_add_the_details_verified_technicians_need_to_accurately_scope_and_accept_yo)
//                )

                // 1. Classification
                ServiceFormCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
//                        Text(
//                            stringResource(Res.string.home_classification),
//                            modifier = Modifier.weight(1f),
//                            fontSize = 10.sp,
//                            fontWeight = FontWeight.SemiBold,
//                            color = secondaryText
//                        )

                        if (state.aiPrefilled) {
                            Surface(
                                color = tealTint,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ai_icon_2),
                                        contentDescription = stringResource(Res.string.home_ai_icon)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        stringResource(Res.string.home_ai_prefilled),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        fontSize = 10.sp,
                                        color = primary
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ServiceFormLabel(stringResource(Res.string.home_request_title), isRequired = true)
                        ServiceTextField(
                            value = state.title,
                            onValueChange = { onEvent(ServiceDetailsUiEvent.TitleChanged(it)) },
                            placeholder = stringResource(Res.string.home_kitchen_sink_leak_repair),
                            hasTrailingIcon = true
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ServiceFormLabel(stringResource(Res.string.home_service_category), isRequired = true)
                        when {
                            state.isLoadingCategories -> org.lenny.project.utils.components.ShimmerBox(
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(8.dp)
                            )
                            state.categories.isEmpty() -> {
                                val message = if (state.categoriesLoadFailed) Res.string.customer_home_categories_failed
                                else Res.string.customer_home_categories_empty
                                Text(stringResource(message))
                                TextButton(onClick = { onEvent(ServiceDetailsUiEvent.RetryCategories) }) {
                                    Text(stringResource(Res.string.customer_home_retry))
                                }
                            }
                            else -> {
                                val language = LocalResourceLocale.current
                                ServiceDropdown(
                                    value = state.category,
                                    options = state.categories.map { it.name },
                                    optionLabel = { optionName ->
                                        val matched = state.categories.firstOrNull {
                                            it.name == optionName || it.englishName == optionName
                                        }
                                        if (language == AppLanguage.AMHARIC) {
                                            matched?.amharicName?.takeIf { it.isNotBlank() }
                                                ?: localizedOptionLabel(optionName)
                                        } else {
                                            matched?.englishName?.takeIf { it.isNotBlank() }
                                                ?: optionName
                                        }
                                    },
                                    onChange = { onEvent(ServiceDetailsUiEvent.CategoryChanged(it)) }
                                )
                            }
                        }
                    }



                    if (state.tags.isNotEmpty()) {
                        ServiceTags(
                            tags = state.tags,
                            onRemove = { onEvent(ServiceDetailsUiEvent.TagRemoved(it)) },
                            onAdd = { onEvent(ServiceDetailsUiEvent.TagAdded(it)) }
                        )
                    }
                }

                // 2. Description
                ServiceFormCard {
                    ServiceFormLabel(
                        title = stringResource(Res.string.home_describe_the_service),
                        subtitle = stringResource(Res.string.marketplace_description_required, MIN_SERVICE_DESCRIPTION_LENGTH),
                        trailing = stringResource(Res.string.suggestion_character_count, state.description.length, 4000)
                        , isRequired = true
                    )

                    ServiceTextField(
                        value = state.description,
                        onValueChange = { onEvent(ServiceDetailsUiEvent.DescriptionChanged(it)) },
                        multiline = true,
                        maxCharacters = 4000,
//                        placeholder = stringResource(Res.string.home_describe_the_service_you_need)
                    )

                    Text(
                        stringResource(Res.string.home_clear_problem_context_improves_quote_accuracy),
                        color = primary,
                        fontSize = 10.sp
                    )
                }

                // Photos and attachments
                ServiceFormCard {
                    ServiceFormLabel(
                        title = stringResource(Res.string.home_photos_attachments),
                        subtitle = stringResource(Res.string.home_helps_plumbers_bring_proper_fixtures),
                        trailing = stringResource(Res.string.home_value_of_4_uploaded, state.photos.size)
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(
                            count = state.photos.size,
                            key = { index -> state.photos[index].id }
                        ) { index ->
                            val photo = state.photos[index]

                            JobPhotoTile(
                                label = photo.label,
                                painter = photo.drawableResource,
                                imageBytes = photo.bytes,
                                onClick = {},
                                onRemove = { onEvent(ServiceDetailsUiEvent.PhotoRemoved(photo.id)) }
                            )
                        }

                        if (state.photos.size < 4) {
                            item(key = "add_photo") {
                                JobPhotoTile(
                                    label = stringResource(Res.string.home_add_photo),
                                    onClick = onPickPhoto
                                )
                            }
                        }
                    }
                }

            }

            if (state.step == ServiceDetailsStep.ISSUE_DETAILS) {
                // Schedule
                ServiceFormCard {
                    ServiceFormLabel(stringResource(Res.string.home_when_do_you_need_it))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ServiceFormLabel(stringResource(Res.string.home_urgency_level))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            ServiceChoiceButton(
                                label = stringResource(Res.string.home_normal_flexible),
                                selected = state.urgency == "Normal",
                                onClick = { onEvent(ServiceDetailsUiEvent.UrgencyChanged("Normal")) },
                                modifier = Modifier.weight(1f),
                                icon = Res.drawable.calendar_icon_2
                            )

                            ServiceChoiceButton(
                                label = stringResource(Res.string.home_urgent_24h),
                                selected = state.urgency == "Urgent",
                                onClick = { onEvent(ServiceDetailsUiEvent.UrgencyChanged("Urgent")) },
                                modifier = Modifier.weight(1f),
                                icon = Res.drawable.electrician_icon
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ServiceFormLabel(stringResource(Res.string.home_preferred_date))
                        if (state.urgency == "Urgent") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                color = tealTint,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, primary.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.calendar_icon_2),
                                        contentDescription = null,
                                        tint = primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = localizedOptionLabel("Today"),
                                        fontSize = 13.sp,
                                        color = primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        } else {
                            ServiceClickableField(
                                value = localizedOptionLabel(state.preferredDate.ifBlank { "Select Date" }),
                                icon = Res.drawable.calendar_icon_2,
                                onClick = { onEvent(ServiceDetailsUiEvent.SetDatePickerVisible(true)) }
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ServiceFormLabel(stringResource(Res.string.home_preferred_time_window))
                        ServiceClickableField(
                            value = state.timeWindow.ifBlank { "Select Time Window" },
                            icon = Res.drawable.time_icon,
                            onClick = { onEvent(ServiceDetailsUiEvent.SetTimePickerVisible(true)) }
                        )
                    }
                }

                // Budget
                ServiceFormCard {
                    ServiceFormLabel(
                        title = stringResource(Res.string.home_expected_budget),
                        trailing = stringResource(Res.string.home_standard_rates)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(Res.string.home_etb),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = text
                        )

                        ServiceTextField(
                            value = state.budgetMin,
                            onValueChange = {
                                if (it.all(Char::isDigit)) {
                                    onEvent(ServiceDetailsUiEvent.BudgetMinChanged(it))
                                }
                            },
                            numeric = true,
                            modifier = Modifier.weight(1f),
                            placeholder = stringResource(Res.string.home_min)
                        )

                        Text(
                            "–",
                            color = secondaryText
                        )

                        ServiceTextField(
                            value = state.budgetMax,
                            onValueChange = {
                                if (it.all(Char::isDigit)) {
                                    onEvent(ServiceDetailsUiEvent.BudgetMaxChanged(it))
                                }
                            },
                            numeric = true,
                            modifier = Modifier.weight(1f),
                            placeholder = stringResource(Res.string.home_max)
                        )
                    }

                    val minVal = state.budgetMin.toLongOrNull()
                    val maxVal = state.budgetMax.toLongOrNull()
                    if (minVal != null && maxVal != null && minVal > maxVal) {
                        Text(
                            text = "Range will be formatted as: $maxVal – $minVal ETB (min to max)",
                            fontSize = 11.sp,
                            color = primary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Text(
                        stringResource(Res.string.home_this_is_your_expected_budget_the_final_price_can_be_confirmed_directly_with),
                        fontSize = 10.sp,
                        color = secondaryText,
                        lineHeight = 15.sp
                    )
                }

                // Service area
                ServiceFormCard {
                    ServiceFormLabel(stringResource(Res.string.home_service_area))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        JobIcon(
                            Res.drawable.main_location_icon,
                            size = 18
                        )

                        Text(
                            text = localizedServiceArea(state.area),
                            modifier = Modifier.weight(1f),
                            fontSize = 12.sp,
                            color = text
                        )

                        TextButton(
                            onClick = { onEvent(ServiceDetailsUiEvent.SetAreaPickerVisible(true)) },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                stringResource(Res.string.auth_change),
                                fontSize = 11.sp,
                                color = primary
                            )
                        }
                    }

                    HorizontalDivider(color = border)

                    Text(
                        stringResource(Res.string.home_general_area_only_specific_street_address_and_compound_details_are_shared_o),
                        fontSize = 10.sp,
                        color = secondaryText,
                        lineHeight = 15.sp
                    )
                }

            }

            if (state.step == ServiceDetailsStep.ADDRESS) {
                ServiceFormCard {
                    ServiceFormLabel(title = stringResource(Res.string.marketplace_private_address))
                    ServiceLocationField(
                        address = state.exactLocation,
                        mapsLink = state.mapsLink,
                        openFailed = state.mapsOpenFailed,
                        onAddressChange = { onEvent(ServiceDetailsUiEvent.ExactLocationChanged(it)) },
                        onMapsLinkChange = { onEvent(ServiceDetailsUiEvent.MapsLinkChanged(it)) },
                        onOpenMaps = {
                            val url = serviceLocationMapsUrl(state.exactLocation, state.area, false, state.mapsLink)
                                ?: serviceLocationMapsUrl(state.area, "", false)
                                ?: "https://www.google.com/maps"
                            onEvent(ServiceDetailsUiEvent.MapsOpenResult(openLink(url)))
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

            }

            if (state.step == ServiceDetailsStep.ADDITIONAL) {
                // Special instructions
                ServiceFormCard {
                    ServiceFormLabel(
                        title = stringResource(Res.string.home_constraints_or_special_instructions),
                        trailing = stringResource(Res.string.home_optional)
                    )

                    ServiceTextField(
                        value = state.instructions,
                        onValueChange = { onEvent(ServiceDetailsUiEvent.InstructionsChanged(it)) },
                        placeholder = stringResource(Res.string.home_available_after_2_00_pm_please_bring_necessary_tools),
                        multiline = true,
                        maxCharacters = 500
                    )
                }

            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
internal fun ServiceClickableField(
    value: String,
    icon: DrawableResource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        color = surface,
        border = BorderStroke(1.dp, border),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = value,
                    fontSize = 13.sp,
                    color = text,
                    fontWeight = FontWeight.Medium
                )
            }
            Icon(
                painter = painterResource(Res.drawable.dropdown_icon),
                contentDescription = null,
                tint = secondaryText,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
internal fun AppDatePickerDialog(
    initialDate: String,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val todayFormatted = remember { org.lenny.project.jobs.presentation.addisDate() }
    val todayParts = remember(todayFormatted) { todayFormatted.split("-").map(String::toInt) }
    val (todayYear, todayMonth, todayDay) = todayParts
    val parsedInitialParts = initialDate.takeIf { org.lenny.project.jobs.presentation.validServiceDate(it) }
        ?.split("-")?.map(String::toInt)
    val initialParts = if (
        parsedInitialParts != null && (
            parsedInitialParts[0] > todayYear ||
                (parsedInitialParts[0] == todayYear && parsedInitialParts[1] > todayMonth) ||
                (parsedInitialParts[0] == todayYear && parsedInitialParts[1] == todayMonth && parsedInitialParts[2] >= todayDay)
            )
    ) parsedInitialParts else todayParts
    var currentYear by remember { mutableStateOf(initialParts[0]) }
    var currentMonth by remember { mutableStateOf(initialParts[1]) }
    var selectedDay by remember { mutableStateOf<Int?>(initialParts[2]) }

    val monthNames = listOf(
        stringResource(Res.string.home_month_january),
        stringResource(Res.string.home_month_february),
        stringResource(Res.string.home_month_march),
        stringResource(Res.string.home_month_april),
        stringResource(Res.string.home_month_may),
        stringResource(Res.string.home_month_june),
        stringResource(Res.string.home_month_july),
        stringResource(Res.string.home_month_august),
        stringResource(Res.string.home_month_september),
        stringResource(Res.string.home_month_october),
        stringResource(Res.string.home_month_november),
        stringResource(Res.string.home_month_december)
    )

    val daysInMonth = remember(currentYear, currentMonth) {
        getDaysInMonth(currentYear, currentMonth)
    }
    val firstDayOffset = remember(currentYear, currentMonth) {
        getFirstDayOfWeek(currentYear, currentMonth)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.home_select_preferred_date),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = text
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Quick preset chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = listOf("Today", "Tomorrow", "Next Week")
                    presets.forEach { preset ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    val daysAhead = when (preset) {
                                        "Today" -> 0
                                        "Tomorrow" -> 1
                                        else -> 7
                                    }
                                    val formatted = org.lenny.project.jobs.presentation.addisDate(daysAhead)
                                    val p = formatted.split("-").mapNotNull { it.toIntOrNull() }
                                    if (p.size >= 3) {
                                        currentYear = p[0]
                                        currentMonth = p[1]
                                        selectedDay = p[2]
                                    }
                                },
                            color = tealTint,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, border)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = localizedOptionLabel(preset),
                                    fontSize = 10.sp,
                                    color = primary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = border)

                // Month navigation row
                val canGoPreviousMonth = currentYear > todayYear ||
                    (currentYear == todayYear && currentMonth > todayMonth)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        enabled = canGoPreviousMonth,
                        onClick = {
                            if (currentMonth == 1) {
                                currentMonth = 12
                                currentYear -= 1
                            } else {
                                currentMonth -= 1
                            }
                            val newDaysInMonth = getDaysInMonth(currentYear, currentMonth)
                            val clampedDay = selectedDay?.coerceAtMost(newDaysInMonth)
                            selectedDay = if (
                                clampedDay != null &&
                                (currentYear < todayYear ||
                                    (currentYear == todayYear && currentMonth < todayMonth) ||
                                    (currentYear == todayYear && currentMonth == todayMonth && clampedDay < todayDay))
                            ) todayDay else clampedDay
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Text(
                            "‹",
                            fontSize = 22.sp,
                            color = if (canGoPreviousMonth) text else secondaryText.copy(alpha = 0.3f),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "${monthNames.getOrElse(currentMonth - 1) { "" }} $currentYear",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text
                    )

                    IconButton(
                        onClick = {
                            if (currentMonth == 12) {
                                currentMonth = 1
                                currentYear += 1
                            } else {
                                currentMonth += 1
                            }
                            val newDaysInMonth = getDaysInMonth(currentYear, currentMonth)
                            selectedDay = selectedDay?.coerceAtMost(newDaysInMonth)
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Text("›", fontSize = 22.sp, color = text, fontWeight = FontWeight.Bold)
                    }
                }

                // Days of week header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val weekdays = listOf(
                        stringResource(Res.string.home_weekday_sun),
                        stringResource(Res.string.home_weekday_mon),
                        stringResource(Res.string.home_weekday_tue),
                        stringResource(Res.string.home_weekday_wed),
                        stringResource(Res.string.home_weekday_thu),
                        stringResource(Res.string.home_weekday_fri),
                        stringResource(Res.string.home_weekday_sat)
                    )
                    weekdays.forEach { day ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = secondaryText
                            )
                        }
                    }
                }

                // Calendar Grid
                val totalCells = firstDayOffset + daysInMonth
                val totalRows = (totalCells + 6) / 7

                for (row in 0 until totalRows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNumber = cellIndex - firstDayOffset + 1
                            if (dayNumber in 1..daysInMonth) {
                                val isPast = currentYear < todayYear ||
                                        (currentYear == todayYear && currentMonth < todayMonth) ||
                                        (currentYear == todayYear && currentMonth == todayMonth && dayNumber < todayDay)
                                val isSelected = selectedDay == dayNumber
                                val isToday = currentYear == todayYear && currentMonth == todayMonth && dayNumber == todayDay

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> primary
                                                isToday -> tealTint
                                                else -> Color.Transparent
                                            }
                                        )
                                        .clickable(enabled = !isPast) {
                                            selectedDay = dayNumber
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$dayNumber",
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            isSelected -> Color.White
                                            isPast -> secondaryText.copy(alpha = 0.35f)
                                            isToday -> primary
                                            else -> text
                                        }
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val candidateDay = selectedDay ?: todayDay
            val isConfirmAllowed = currentYear > todayYear ||
                (currentYear == todayYear && currentMonth > todayMonth) ||
                (currentYear == todayYear && currentMonth == todayMonth && candidateDay >= todayDay)
            TextButton(
                enabled = isConfirmAllowed,
                onClick = {
                    val mm = if (currentMonth < 10) "0$currentMonth" else "$currentMonth"
                    val dd = if (candidateDay < 10) "0$candidateDay" else "$candidateDay"
                    onDateSelected("$currentYear-$mm-$dd")
                }
            ) {
                Text(
                    stringResource(Res.string.home_confirm),
                    color = if (isConfirmAllowed) primary else secondaryText.copy(alpha = 0.4f),
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.home_cancel), color = secondaryText)
            }
        },
        containerColor = surface,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
internal fun AppTimePickerDialog(
    initialTimeWindow: String,
    onTimeWindowSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val presetWindows = listOf(
        "8:00 AM – 11:00 AM" to stringResource(Res.string.home_time_slot_morning),
        "11:00 AM – 2:00 PM" to stringResource(Res.string.home_time_slot_midday),
        "2:00 PM – 5:00 PM" to stringResource(Res.string.home_time_slot_afternoon),
        "5:00 PM – 8:00 PM" to stringResource(Res.string.home_time_slot_evening),
        "8:00 AM – 12:00 PM" to stringResource(Res.string.home_time_slot_morning_extended),
        "Flexible" to stringResource(Res.string.home_time_slot_flexible)
    )

    var selectedWindow by remember { mutableStateOf(initialTimeWindow) }
    var isCustom by remember { mutableStateOf(presetWindows.none { it.first == initialTimeWindow }) }
    var startHour by remember { mutableStateOf("09:00 AM") }
    var endHour by remember { mutableStateOf("12:00 PM") }

    val hourOptions = listOf(
        "06:00 AM", "07:00 AM", "08:00 AM", "09:00 AM", "10:00 AM", "11:00 AM",
        "12:00 PM", "01:00 PM", "02:00 PM", "03:00 PM", "04:00 PM",
        "05:00 PM", "06:00 PM", "07:00 PM", "08:00 PM", "09:00 PM"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.home_select_time_window),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = text
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(Res.string.home_standard_time_slots),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = secondaryText
                )

                presetWindows.forEach { (windowVal, displayLabel) ->
                    val isSelected = !isCustom && selectedWindow == windowVal
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                isCustom = false
                                selectedWindow = windowVal
                            },
                        color = if (isSelected) tealTint else Color.Transparent,
                        border = if (isSelected) BorderStroke(1.dp, primary) else BorderStroke(1.dp, border),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = displayLabel,
                                fontSize = 12.sp,
                                color = if (isSelected) primary else text,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
//                            if (isSelected) {
//                                Text("✓", color = primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
//                            }
                        }
                    }
                }

                HorizontalDivider(color = border, modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = stringResource(Res.string.home_custom_range),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = secondaryText
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(Res.string.home_start), fontSize = 10.sp, color = secondaryText)
                        ServiceDropdown(
                            value = startHour,
                            options = hourOptions,
                            onChange = {
                                startHour = it
                                isCustom = true
                                selectedWindow = "$startHour – $endHour"
                            }
                        )
                    }

                    Text("–", color = secondaryText, modifier = Modifier.padding(top = 16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(Res.string.home_end), fontSize = 10.sp, color = secondaryText)
                        ServiceDropdown(
                            value = endHour,
                            options = hourOptions,
                            onChange = {
                                endHour = it
                                isCustom = true
                                selectedWindow = "$startHour – $endHour"
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val finalWindow = if (isCustom) "$startHour – $endHour" else selectedWindow
                    onTimeWindowSelected(finalWindow)
                }
            ) {
                Text(stringResource(Res.string.home_confirm), color = primary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.home_cancel), color = secondaryText)
            }
        },
        containerColor = surface,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun DistrictSelectionDialog(
    districts: List<String>,
    selectedArea: String,
    onDistrictSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.home_select_service_area),
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = text
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 350.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                districts.forEach { district ->
                    val fullDistrictName = "$district, Addis Ababa"
                    val isSelected = selectedArea.contains(district, ignoreCase = true)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onDistrictSelected(fullDistrictName)
                            },
                        color = if (isSelected) tealTint else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = localizedServiceArea(fullDistrictName),
                                fontSize = 13.sp,
                                color = if (isSelected) primary else text,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                            if (isSelected) {
                                Text(
                                    text = "✓",
                                    color = primary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.home_cancel), color = secondaryText)
            }
        },
        containerColor = surface
    )
}

private fun getDaysInMonth(year: Int, month: Int): Int {
    return when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
        else -> 30
    }
}

private fun getFirstDayOfWeek(year: Int, month: Int): Int {
    val t = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
    val y = if (month < 3) year - 1 else year
    return (y + y / 4 - y / 100 + y / 400 + t[month - 1] + 1) % 7
}
