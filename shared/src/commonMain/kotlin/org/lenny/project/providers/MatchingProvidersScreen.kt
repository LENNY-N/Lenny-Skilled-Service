package org.lenny.project.providers

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.customer_home_find_provider
import lenny.shared.generated.resources.providers_filter
import lenny.shared.generated.resources.providers_matching_providers
import lenny.shared.generated.resources.providers_matching_verified_professionals_near_you
import lenny.shared.generated.resources.providers_no_providers_found
import lenny.shared.generated.resources.providers_providers_for_your_request
import lenny.shared.generated.resources.providers_reset_filters
import lenny.shared.generated.resources.providers_try_adjusting_your_filters
import lenny.shared.generated.resources.providers_value_available
import lenny.shared.generated.resources.providers_verified_trade_professionals_in_addis_ababa
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.filter_icon
import org.lenny.project.home.FilterState
import org.lenny.project.home.JobDraft
import org.lenny.project.home.Provider
import org.lenny.project.home.ProviderReview
import org.lenny.project.providers.components.ActiveServiceRequestCard
import org.lenny.project.providers.components.ExposedSortDropdown
import org.lenny.project.providers.components.MatchingProviderCard
import org.lenny.project.providers.components.ProviderFilterSheet
import org.lenny.project.providers.matchesFilters
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar

val mockProviders = listOf(
    Provider(
        id = "p1",
        name = "Abebe Alemayehu",
        trade = "Plumber",
        rating = 4.8f,
        reviewCount = 42,
        distanceKm = 1.2f,
        area = "Bole, Addis Ababa",
        hourlyRate = 450,
        isVerified = true,
        isAvailable = true,
        tags = listOf(
            "Leak Repair",
            "Pipe Install",
            "Drainage"
        ),
        bio = "Certified plumber with 8 years of experience in residential and commercial plumbing across Addis Ababa.",
        completedJobs = 127,
        responseTime = "< 30 min",
        experienceYears = 8,
        availableTomorrow = true,
        availableThisWeekend = true,
        flexibleAvailability = true,
        reviews = listOf(
            ProviderReview(
                "r1",
                "Liya Kebede",
                5f,
                "Excellent work! Fixed the leak quickly and cleanly.",
                "Oct 2024"
            ),
            ProviderReview(
                "r2",
                "Dawit Tesfaye",
                4f,
                "Professional and on time. Would recommend.",
                "Sep 2024"
            )
        )
    ),
    Provider(
        id = "p2",
        name = "Meron Tadesse",
        trade = "Plumber",
        rating = 4.5f,
        reviewCount = 28,
        distanceKm = 2.4f,
        area = "Kirkos, Addis Ababa",
        hourlyRate = 380,
        isVerified = true,
        isAvailable = true,
        tags = listOf(
            "Bathroom Fitting",
            "Water Heater",
            "PVC"
        ),
        bio = "Specialized in bathroom installations and water system setups.",
        completedJobs = 84,
        responseTime = "< 1 hour",
        experienceYears = 5,
        availableTomorrow = true,
        availableThisWeekend = false,
        flexibleAvailability = true,
        reviews = listOf(
            ProviderReview(
                "r3",
                "Sara Haile",
                5f,
                "Very skilled and affordable. Great communication.",
                "Oct 2024"
            )
        )
    ),
    Provider(
        id = "p3",
        name = "Yohannes Girma",
        trade = "Plumber",
        rating = 4.2f,
        reviewCount = 15,
        distanceKm = 3.8f,
        area = "Nifas Silk, Addis Ababa",
        hourlyRate = 320,
        isVerified = false,
        isAvailable = true,
        tags = listOf(
            "Emergency Repair",
            "Drain Cleaning"
        ),
        bio = "Available for emergency plumbing calls 24/7.",
        completedJobs = 56,
        responseTime = "< 2 hours",
        experienceYears = 3,
        availableTomorrow = true,
        availableThisWeekend = true,
        flexibleAvailability = false,
        reviews = listOf(
            ProviderReview(
                "r4",
                "Hana Bekele",
                4f,
                "Quick response for emergency. Good job overall.",
                "Sep 2024"
            )
        )
    )
)

/**
 * Shared filtering logic.
 *
 * Used for both the provider list and the live
 * provider count inside the filter bottom sheet.
 */
fun Provider.matchesFilters(
    filters: FilterState
): Boolean {

    val areaMatches =
        filters.selectedAreas.isEmpty() ||
                filters.selectedAreas.any { selectedArea ->
                    area.contains(
                        selectedArea,
                        ignoreCase = true
                    )
                }

    val availabilityMatches =
        when (filters.availability) {
            "Today (< 24h)" -> isAvailable
            "Tomorrow" -> availableTomorrow
            "This Weekend" -> availableThisWeekend
            "Flexible" -> flexibleAvailability
            else -> true
        }

    val experienceMatches =
        when (filters.experienceLevel) {
            "2+ years" -> experienceYears >= 2
            "5+ years" -> experienceYears >= 5
            "10+ years" -> experienceYears >= 10
            else -> true
        }

    val rateMatches =
        when (filters.startingRate) {
            "Under ETB 400" -> hourlyRate < 400
            "ETB 400 - 600" -> hourlyRate in 400..600
            "ETB 600+" -> hourlyRate > 600
            else -> true
        }

    return areaMatches &&
            availabilityMatches &&
            experienceMatches &&
            rateMatches &&
            rating >= filters.minRating &&
            distanceKm <= filters.maxDistanceKm &&
            hourlyRate <= filters.maxHourlyRate &&
            (!filters.availableOnly || isAvailable)
}

@Composable
fun MatchingProvidersScreen(
    jobDraft: JobDraft? = null,
    onProviderClick: (Provider) -> Unit,
    onInviteClick: (Provider) -> Unit,
    onBack: () -> Unit,
    onEditRequest: () -> Unit = {}
) {
    var showFilter by remember {
        mutableStateOf(false)
    }

    var filterState by remember {
        mutableStateOf(FilterState())
    }

    var sortBy by remember {
        mutableStateOf("Rating: High to Low")
    }

    val sortOptions = listOf(
        "Rating: High to Low",
        "Rating: Low to High",
        "Nearest First",
        "Price: Low to High"
    )

    val filteredProviders = remember(
        filterState,
        sortBy
    ) {mockProviders
            .filter { provider ->
                provider.matchesFilters(filterState)
            }
            .let { providers ->
                when (sortBy) {
                    "Rating: High to Low" ->
                        providers.sortedByDescending {
                            it.rating
                        }

                    "Rating: Low to High" ->
                        providers.sortedBy {
                            it.rating
                        }

                    "Nearest First" ->
                        providers.sortedBy {
                            it.distanceKm
                        }

                    "Price: Low to High" ->
                        providers.sortedBy {
                            it.hourlyRate
                        }

                    else -> providers
                }
            }
    }

    Scaffold(
        modifier = Modifier.statusBarsPadding(),
        containerColor = background,
        topBar = {
            TopBar(
                title = stringResource(Res.string.providers_matching_providers),
                onBack = onBack
            )
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                horizontal = 12.dp,
                vertical = 14.dp
            ),
            verticalArrangement =
                Arrangement.spacedBy(12.dp)
        ) {

            // Page heading
            item {
                Column(
                    verticalArrangement =
                        Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.customer_home_find_provider),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = text
                    )

                    Text(
                        text = stringResource(Res.string.providers_verified_trade_professionals_in_addis_ababa),
                        fontSize = 11.sp,
                        color = secondaryText
                    )
                }
            }

            // Active service request
            if (jobDraft != null) {
                item {
                  ActiveServiceRequestCard(
                        draft = jobDraft,
                        onEdit = onEditRequest
                    )
                }
            }

            // Providers heading
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement =
                            Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.providers_providers_for_your_request),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = text
                        )

                        Text(
                            text = stringResource(Res.string.providers_matching_verified_professionals_near_you),
                            fontSize = 11.sp,
                            color = secondaryText
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(tealTint)
                            .padding(
                                horizontal = 9.dp,
                                vertical = 7.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement =
                            Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(primary, CircleShape)
                        )

                        Text(
                            text = stringResource(Res.string.providers_value_available, filteredProviders.size),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primary
                        )
                    }
                }
            }

            // Filter and sort controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(surface)
                            .clickable {
                                showFilter = true
                            }
                            .padding(
                                horizontal = 12.dp,
                                vertical = 10.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement =
                            Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                Res.drawable.filter_icon
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = primary
                        )

                        Text(
                            text = stringResource(Res.string.providers_filter),
                            fontSize = 12.sp,
                            color = text
                        )
                    }
ExposedSortDropdown(
                        value = sortBy,
                        options = sortOptions,
                        onChange = { selectedSort ->
                            sortBy = selectedSort
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Matching provider cards
            items(
                items = filteredProviders,
                key = { provider -> provider.id }
            ) { provider ->
             MatchingProviderCard(
                    provider = provider,
                    onInvite = {
                        onInviteClick(provider)
                    },
                    onViewProfile = {
                        onProviderClick(provider)
                    }
                )
            }

            // Empty state
            if (filteredProviders.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        horizontalAlignment =
                            Alignment.CenterHorizontally,
                        verticalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.providers_no_providers_found),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = text
                        )

                        Text(
                            text = stringResource(Res.string.providers_try_adjusting_your_filters),
                            fontSize = 12.sp,
                            color = secondaryText
                        )

                        TextButton(
                            onClick = {
                                filterState = FilterState()
                            }
                        ) {
                            Text(
                                text = stringResource(Res.string.providers_reset_filters),
                                color = primary
                            )
                        }
                    }
                }
            }
        }
    }

    // Bottom sheet
    if (showFilter) {
   ProviderFilterSheet(
            current = filterState,

            providerCount = { candidateFilters ->
               mockProviders.count { provider ->
                    provider.matchesFilters(candidateFilters)
                }
            },

            onApply = { updatedFilters ->
                filterState = updatedFilters
                showFilter = false
            },

            onDismiss = {
                showFilter = false
            }
        )
    }
}


