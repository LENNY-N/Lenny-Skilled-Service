package org.lenny.project.providers

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.providers_already_invited
import lenny.shared.generated.resources.providers_general_service_area_coverage_in_addis_ababa
import lenny.shared.generated.resources.providers_invite_to_job
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import org.lenny.project.providers.components.ProviderWorkImage
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringArrayResource
import org.lenny.project.providers.components.ProviderDetailCard
import org.lenny.project.providers.domain.model.ProviderUpcomingSlot
import org.lenny.project.jobs.bookingDayLabel
import lenny.shared.generated.resources.calendar_icon
import lenny.shared.generated.resources.calendar_icon_3
import lenny.shared.generated.resources.call_icon
import lenny.shared.generated.resources.cash_icon
import lenny.shared.generated.resources.certificate3_icon
import lenny.shared.generated.resources.certificate_2_icon
import lenny.shared.generated.resources.certificate_icon
import lenny.shared.generated.resources.image_abebe
import lenny.shared.generated.resources.info_icon
import lenny.shared.generated.resources.kitchen_work_image
import lenny.shared.generated.resources.location_icon
import lenny.shared.generated.resources.message_icon
import lenny.shared.generated.resources.money_icon
import lenny.shared.generated.resources.price_icon
import lenny.shared.generated.resources.public_provider_blocked_invite_notice
import lenny.shared.generated.resources.sink_work_image
import lenny.shared.generated.resources.time_icon
import lenny.shared.generated.resources.verified_inline_status
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.JobDraft
import org.lenny.project.home.Provider
import org.lenny.project.home.ProviderReview
import org.lenny.project.home.components.JobHeader
import org.lenny.project.home.components.JobPrimaryButton
import org.lenny.project.home.components.JobSection
import org.lenny.project.jobs.components.BookingReportUiState
import org.lenny.project.jobs.components.ReportIssueSheet
import org.lenny.project.jobs.domain.model.ReportCategory
import org.lenny.project.providers.components.AllReviewsSheet
import org.lenny.project.providers.components.ProviderAboutCard
import org.lenny.project.providers.components.ProviderAvailabilityCard
import org.lenny.project.providers.components.ProviderAvailabilitySlot
import org.lenny.project.providers.components.ProviderPreviousWorkSection
import org.lenny.project.providers.components.ProviderPricingCard
import org.lenny.project.providers.components.ProviderProfileCard
import org.lenny.project.providers.components.ProviderQualification
import org.lenny.project.providers.components.ProviderQualificationsCard
import org.lenny.project.providers.components.ProviderReviewsSection
import org.lenny.project.providers.components.ProviderServiceAreasCard
import org.lenny.project.providers.components.ProviderSkillsCard
import org.lenny.project.providers.components.skillLabels
import org.lenny.project.providers.components.ProviderWorkItem
import org.lenny.project.providers.components.ReviewCard
import org.lenny.project.providers.components.StarRatingRow
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar

@Composable
fun ProviderProfileScreen(
    provider: Provider,
    jobDraft: JobDraft? = null,
    onBack: () -> Unit,
    onInvite: (Provider) -> Unit,
    showInvite: Boolean = true,
    showSampleContent: Boolean = true,
    isInvited: Boolean = false
) {
    ProviderProfileContent(provider, onBack, onInvite, showInvite, showSampleContent, isInvited = isInvited)
}

@Composable
internal fun ProviderProfileContent(
    provider: Provider,
    onBack: () -> Unit,
    onInvite: (Provider) -> Unit,
    showInvite: Boolean,
    showSampleContent: Boolean = false,
    categoryId: String? = null,
    upcomingSlots: List<ProviderUpcomingSlot> = emptyList(),
    availabilityExpanded: Boolean = false,
    onToggleAvailability: (() -> Unit)? = null,
    selectedWorkIndex: Int? = null,
    onViewWork: (Int) -> Unit = {},
    onDismissWork: () -> Unit = {},
    reviewsLoading: Boolean = false,
    reviewsFailed: Boolean = false,
    onRetryReviews: (() -> Unit)? = null,
    ratingCounts: Map<Int, Int> = emptyMap(),
    showAllReviews: Boolean = false,
    onOpenAllReviews: (() -> Unit)? = null,
    onDismissAllReviews: () -> Unit = {},
    isInvited: Boolean = false,
    currentAccountId: String? = null,
    isCounterpartBlocked: Boolean = false,
    reportState: BookingReportUiState = BookingReportUiState(),
    onReportReview: ((ProviderReview) -> Unit)? = null,
    onReportCategorySelected: (ReportCategory) -> Unit = {},
    onReportDescriptionChanged: (String) -> Unit = {},
    onSubmitReport: () -> Unit = {},
    onDismissReport: () -> Unit = {},
    onDismissReportConfirmation: () -> Unit = {}
) {
    val skills = provider.skillLabels(categoryId)
    val work = provider.previousWork.mapIndexed { index, sample ->
        ProviderWorkItem(
            id = index.toString(),
            title = sample.title,
            description = sample.description,
            imageUrl = sample.imageUrl,
            protectedPhotoPath = sample.protectedPhotoPath
        )
    }
    selectedWorkIndex?.let(work::getOrNull)?.let { WorkSampleDialog(it, onDismissWork) }
    if (showAllReviews) {
        AllReviewsSheet(
            reviews = provider.reviews,
            onDismiss = onDismissAllReviews,
            currentAccountId = currentAccountId,
            onReportReview = onReportReview
        )
    }
    ReportIssueSheet(
        state = reportState,
        onCategorySelected = onReportCategorySelected,
        onDescriptionChanged = onReportDescriptionChanged,
        onSubmit = onSubmitReport,
        onDismiss = onDismissReport,
        onDismissConfirmation = onDismissReportConfirmation
    )

    Scaffold(
        containerColor = background,
        topBar = {
            TopBar(title = stringResource(Res.string.public_provider_profile_title), onBack = onBack)

        },
        bottomBar = {
            if (showInvite) Surface(
                color = surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isCounterpartBlocked) {
                        Text(
                            text = stringResource(Res.string.public_provider_blocked_invite_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryText
                        )
                    }
                    JobPrimaryButton(
                        title = stringResource(
                            if (isInvited) Res.string.providers_already_invited else Res.string.providers_invite_to_job
                        ),
                        enabled = !isInvited && !isCounterpartBlocked,
                        onClick = { onInvite(provider) }
                    )
                }
            }
        },
        modifier = Modifier.statusBarsPadding()
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Hero header
            item {
                ProviderProfileCard(
                    provider = provider,
                    profilePhoto = Res.drawable.image_abebe.takeIf { showSampleContent },
                    categoryId = categoryId,
                    modifier = Modifier.padding(horizontal = 16.dp)

                )


//                HorizontalDivider(color = border)
            }

// About
            if (provider.bio.isNotBlank()) {
                item {ProviderAboutCard(
                        about = provider.bio,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

// Skills & Specializations
            if (skills.isNotEmpty()) {
                item {
                    ProviderSkillsCard(
                        skills = skills,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

// Service Areas

            if (provider.serviceAreas.isNotEmpty()) {
                item {ProviderServiceAreasCard(
                        areas = provider.serviceAreas,
                        coverageDescription =
                            stringResource(Res.string.providers_general_service_area_coverage_in_addis_ababa),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }


// General Pricing
            item {
                ProviderPricingCard(
                    startingRate = provider.hourlyRate,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    headerIcon = Res.drawable.price_icon,
                    rateIcon = Res.drawable.cash_icon,
                    infoIcon = Res.drawable.info_icon
                )
            }

// Upcoming Availability
            if (showSampleContent) item {
                ProviderAvailabilityCard(
                    slots = listOf(ProviderAvailabilitySlot(
                            id = "1",
                            date = "Oct 13",
                            time = "9:00 AM – 1:00 PM",
                            description = "Morning Slot"
                        ),ProviderAvailabilitySlot(
                            id = "2",
                            date = "Oct 14",
                            time = "2:00 PM – 6:00 PM",
                            description = "Afternoon"
                        ),ProviderAvailabilitySlot(
                            id = "3",
                            date = "Oct 16",
                            time = "All Day Available",
                            description = "Full Day available"
                        )
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp),
                    headerIcon = Res.drawable.calendar_icon_3,
                    clockIcon = Res.drawable.time_icon
                )
            }

            if (!showSampleContent) {
                item {
                    ProviderAvailabilityCard(
                        slots = upcomingSlots.map { it.toAvailabilityRow() },
                        modifier = Modifier.padding(horizontal = 16.dp),
                        headerIcon = Res.drawable.calendar_icon_3,
                        clockIcon = Res.drawable.time_icon,
                        expanded = availabilityExpanded,
                        onToggle = onToggleAvailability
                    )
                }
            }

// Qualifications & Certifications
            item {
                ProviderQualificationsCard(
                    qualifications = if (showSampleContent) listOf(ProviderQualification(
                            id = "1",
                            title = "Sanitary Installation & Domestic Plumbing Certificate",
                            issuer = "Addis Ababa Tegbare-id Polytechnic College",
                            verifiedYear = "2018",
                            icon = Res.drawable.certificate_2_icon
                        ),ProviderQualification(
                            id = "2",
                            title = "Advanced Pipe Jointing & Leak Assessment Training",
                            issuer = "National Trade Training Center",
                            verifiedYear = null,
                            icon = Res.drawable.certificate3_icon
                        )
                    ) else provider.qualifications.mapIndexed { index, qualification ->
                        ProviderQualification(
                            id = index.toString(),
                            title = qualification.title,
                            issuer = qualification.issuer,
                            awardedYear = qualification.awardedYear
                        )
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                    headerIcon = Res.drawable.certificate_icon,
                    infoIcon = Res.drawable.info_icon
                )
            }


// Previous Work
            if (showSampleContent) item {
                ProviderPreviousWorkSection(
                    work =previousWork,
                    onViewWork = { selectedWork ->
                        // Open work details
                    },
                    onSeeAll = {
                        // Open full work gallery
                    }
                )
            }

            if (!showSampleContent) item {
                if (work.isNotEmpty()) {
                    ProviderPreviousWorkSection(
                        work = work,
                        onViewWork = { onViewWork(it.id.toInt()) },
                        showSampleContent = false
                    )
                } else {
                    ProviderDetailCard(
                        title = stringResource(Res.string.provider_setup_work),
                        icon = Res.drawable.work_icon,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Text(
                            provider.portfolioSummary ?: stringResource(Res.string.public_provider_no_previous_work),
                            style = MaterialTheme.typography.bodyMedium,
                            color = secondaryText
                        )
                    }
                }
            }

            if (!showSampleContent && work.isNotEmpty() && !provider.portfolioSummary.isNullOrBlank()) item {
                ProviderDetailCard(
                    title = stringResource(Res.string.provider_setup_portfolio),
                    icon = Res.drawable.work_icon,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Text(provider.portfolioSummary, style = MaterialTheme.typography.bodyMedium, color = secondaryText)
                }
            }

            item {
                ProviderReviewsSection(
                    rating = provider.rating,
                    reviewCount = provider.reviewCount,
                    reviews = provider.reviews,
                    onViewAllReviews = onOpenAllReviews,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    ratingCounts = ratingCounts,
                    isLoading = reviewsLoading,
                    failed = reviewsFailed,
                    onRetry = onRetryReviews,
                    currentAccountId = currentAccountId,
                    onReportReview = onReportReview
                )
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun WorkSampleDialog(work: ProviderWorkItem, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(work.title) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (work.imageUrl != null || work.image != null) {
                    ProviderWorkImage(work, Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)))
                }
                if (work.description.isNotBlank()) Text(work.description)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.public_provider_close_work)) }
        },
        containerColor = surface
    )
}

@Composable
private fun ProviderUpcomingSlot.toAvailabilityRow(): ProviderAvailabilitySlot {
    val month = localDate.substring(5, 7).toInt()
    val day = localDate.substring(8, 10).toInt()
    val monthNames = stringArrayResource(Res.array.public_provider_month_abbreviations)
    val date = stringResource(Res.string.public_provider_short_date, monthNames[month - 1], day)
    return ProviderAvailabilitySlot(
        id = "$localDate-$startTime-$endTime",
        date = date,
        time = stringResource(Res.string.public_provider_time_range, formatSlotTime(startTime), formatSlotTime(endTime)),
        description = bookingDayLabel(weekday),
        isOpen = null
    )
}

@Composable
private fun formatSlotTime(time: String): String {
    val hour = time.substringBefore(':').toInt()
    val clockHour = (hour % 12).takeUnless { it == 0 } ?: 12
    val format = if (hour < 12) Res.string.public_provider_time_am else Res.string.public_provider_time_pm
    return stringResource(format, clockHour, time.substringAfter(':'))
}

val previousWork = listOf(
ProviderWorkItem(
        id = "work1",
        title = "Kitchen Pipe Replacement",
        description = "Replaced damaged sink trap piping and installed reinforced brass shutoff valves.",
        image = Res.drawable.kitchen_work_image,
        verified = true
    ),
ProviderWorkItem(
        id = "work2",
        title = "Dual Sink Connection",
        description = "New residential sink installation and tight P-trap connection.",
        image = Res.drawable.sink_work_image,
        verified = true
    )
)
