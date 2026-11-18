package org.lenny.project.providers

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.providers_general_service_area_coverage_in_addis_ababa
import lenny.shared.generated.resources.providers_invite_to_job
import androidx.compose.foundation.background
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
import lenny.shared.generated.resources.Res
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
import lenny.shared.generated.resources.sink_work_image
import lenny.shared.generated.resources.time_icon
import lenny.shared.generated.resources.verified_inline_status
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.JobDraft
import org.lenny.project.home.Provider
import org.lenny.project.home.components.JobHeader
import org.lenny.project.home.components.JobPrimaryButton
import org.lenny.project.home.components.JobSection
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
    onInvite: (Provider) -> Unit
) {
    Scaffold(
        containerColor = background,
        topBar = {
            TopBar(title = provider.name, onBack = onBack)
        },
        bottomBar = {
            Surface(
                color = surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    JobPrimaryButton(
                        title = stringResource(Res.string.providers_invite_to_job),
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
            item {ProviderProfileCard(
                    provider = provider,
                    profilePhoto = Res.drawable.image_abebe,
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
            if (provider.tags.isNotEmpty()) {
                item {ProviderSkillsCard(
                        skills = provider.tags,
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
            item {ProviderPricingCard(
                    startingRate = provider.hourlyRate,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    headerIcon = Res.drawable.cash_icon,
                    rateIcon = Res.drawable.price_icon,
                    infoIcon = Res.drawable.info_icon
                )
            }

// Upcoming Availability
            item {ProviderAvailabilityCard(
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

// Qualifications & Certifications
            item {ProviderQualificationsCard(
                    qualifications = listOf(ProviderQualification(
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
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp),
                    headerIcon = Res.drawable.certificate_icon,
                    infoIcon = Res.drawable.info_icon
                )
            }


// Previous Work
            item {ProviderPreviousWorkSection(
                    work =previousWork,
                    onViewWork = { selectedWork ->
                        // Open work details
                    },
                    onSeeAll = {
                        // Open full work gallery
                    }
                )
            }

// Ratings & Reviews
            if (provider.reviews.isNotEmpty()) {
                item {
                 ProviderReviewsSection(
                        rating = provider.rating,
                        reviewCount = provider.reviewCount,
                        reviews = provider.reviews,
                        onViewAllReviews = {
                            // Navigate to all reviews
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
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
