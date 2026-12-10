package org.lenny.project.providers.components

import lenny.shared.generated.resources.ui_apply_providers
import org.lenny.project.utils.localizedOptionLabel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.providers_advanced_expertise
import lenny.shared.generated.resources.providers_all_vetted_profiles
import lenny.shared.generated.resources.providers_any
import lenny.shared.generated.resources.providers_availability
import lenny.shared.generated.resources.providers_clear_all
import lenny.shared.generated.resources.providers_experience_level
import lenny.shared.generated.resources.providers_filter_providers
import lenny.shared.generated.resources.providers_master_tradesperson
import lenny.shared.generated.resources.providers_minimum_rating
import lenny.shared.generated.resources.providers_refine_results_for_addis_ababa
import lenny.shared.generated.resources.providers_service_area_sub_city
import lenny.shared.generated.resources.providers_standard_certified
import lenny.shared.generated.resources.providers_starting_rate_range
import lenny.shared.generated.resources.setup_gender
import lenny.shared.generated.resources.setup_gender_female
import lenny.shared.generated.resources.setup_gender_male
import lenny.shared.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.home.FilterState
import org.lenny.project.setup.components.Gender
import org.lenny.project.theme.*
import org.lenny.project.utils.TextScale

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class
)
@Composable
fun ProviderFilterSheet(
    current: FilterState,
    onApply: (FilterState) -> Unit,
    onDismiss: () -> Unit,
    providerCount: (FilterState) -> Int,
    availableAreas: List<String> = emptyList()
) {
    var filters by remember(current) {
        mutableStateOf(current)
    }

    val matchingCount = providerCount(filters)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
        )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = surface,
        contentColor = text,
        shape = RoundedCornerShape(
            topStart = 24.dp,
            topEnd = 24.dp
        ),
        sheetState = sheetState,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(
                        top = 10.dp,
                        bottom = 12.dp
                    )
                    .size(
                        width = 42.dp,
                        height = 4.dp
                    )
                    .clip(CircleShape)
                    .background(border)
            )
        }
    ) {
        TextScale {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.9f)
            ) {

                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = 14.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement =
                            Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.providers_filter_providers),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = text
                        )

                        Text(
                            text = stringResource(Res.string.providers_refine_results_for_addis_ababa),
                            fontSize = 11.sp,
                            color = secondaryText
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(softSurface)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "×",
                            fontSize = 22.sp,
                            color = secondaryText
                        )
                    }
                }

                HorizontalDivider(color = border)

                // Scrollable filter content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement =
                        Arrangement.spacedBy(20.dp)
                ) {

                    // 1. Service areas
                    Column(
                        verticalArrangement =
                            Arrangement.spacedBy(10.dp)
                    ) {
                        FilterSectionTitle(
                            stringResource(Res.string.providers_service_area_sub_city)
                        )

                        val areas = availableAreas

                        FlowRow(
                            horizontalArrangement =
                                Arrangement.spacedBy(7.dp),
                            verticalArrangement =
                                Arrangement.spacedBy(7.dp)
                        ) {
                            areas.forEach { area ->
                                FilterChipItem(
                                    label = localizedOptionLabel(area),
                                    selected =
                                        area in filters.selectedAreas,
                                    showCheck = true,
                                    onClick = {
                                        val updatedAreas =
                                            if (area in filters.selectedAreas) {
                                                filters.selectedAreas - area
                                            } else {
                                                filters.selectedAreas + area
                                            }

                                        filters = filters.copy(
                                            selectedAreas = updatedAreas
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // 2. Availability
                    Column(
                        verticalArrangement =
                            Arrangement.spacedBy(10.dp)
                    ) {
                        FilterSectionTitle(stringResource(Res.string.providers_availability))

                        val availabilityOptions = listOf(
                            "Today (< 24h)",
                            "Tomorrow",
                            "This Weekend",
                            "Flexible"
                        )

                        FlowRow(
                            horizontalArrangement =
                                Arrangement.spacedBy(7.dp),
                            verticalArrangement =
                                Arrangement.spacedBy(7.dp)
                        ) {
                            availabilityOptions.forEach { option ->
                                FilterChipItem(
                                    label = localizedOptionLabel(option),
                                    selected =
                                        filters.availability == option,
                                    onClick = {
                                        filters = filters.copy(
                                            availability =
                                                if (filters.availability == option)
                                                    null
                                                else option
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // 3. Minimum rating
                    Column(
                        verticalArrangement =
                            Arrangement.spacedBy(10.dp)
                    ) {
                        FilterSectionTitle(stringResource(Res.string.providers_minimum_rating))

                        val ratingOptions = listOf(
                            stringResource(Res.string.providers_any) to 0f,
                            "4.0 ★" to 4f,
                            "4.5 ★" to 4.5f,
                            "4.8 ★" to 4.8f
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(softSurface)
                                .padding(3.dp),
                            horizontalArrangement =
                                Arrangement.spacedBy(3.dp)
                        ) {
                            ratingOptions.forEach { (label, rating) ->
                                val selected =
                                    filters.minRating == rating

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(
                                            RoundedCornerShape(7.dp)
                                        )
                                        .background(
                                            if (selected) primary
                                            else Color.Transparent
                                        )
                                        .clickable {
                                            filters = filters.copy(
                                                minRating = rating
                                            )
                                        }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight =
                                            if (selected)
                                                FontWeight.SemiBold
                                            else FontWeight.Normal,
                                        color =
                                            if (selected) Color.White
                                            else text
                                    )
                                }
                            }
                        }
                    }

                    // 4. Experience level
                    Column(
                        verticalArrangement =
                            Arrangement.spacedBy(10.dp)
                    ) {
                        FilterSectionTitle(stringResource(Res.string.providers_experience_level))

                        val experienceOptions = listOf(
                            "Any experience" to stringResource(Res.string.providers_all_vetted_profiles),
                            "2+ years" to stringResource(Res.string.providers_standard_certified),
                            "5+ years" to stringResource(Res.string.providers_advanced_expertise),
                            "10+ years" to stringResource(Res.string.providers_master_tradesperson)
                        )

                        Column(
                            verticalArrangement =
                                Arrangement.spacedBy(8.dp)
                        ) {
                            experienceOptions.chunked(2).forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement =
                                        Arrangement.spacedBy(8.dp)
                                ) {
                                    row.forEach { (title, subtitle) ->
                                        ExperienceFilterCard(
                                            title = localizedOptionLabel(title),
                                            subtitle = subtitle,
                                            selected =
                                                filters.experienceLevel == title,
                                            onClick = {
                                                filters = filters.copy(
                                                    experienceLevel =
                                                        if (filters.experienceLevel == title)
                                                            null
                                                        else title
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Starting rate
                    Column(
                        verticalArrangement =
                            Arrangement.spacedBy(10.dp)
                    ) {
                        FilterSectionTitle(
                            stringResource(Res.string.providers_starting_rate_range)
                        )

                        val rateOptions = listOf(
                            "Under ETB 400",
                            "ETB 400 - 600",
                            "ETB 600+",
                            "Any rate"
                        )

                        Column(
                            verticalArrangement =
                                Arrangement.spacedBy(8.dp)
                        ) {
                            rateOptions.chunked(2).forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement =
                                        Arrangement.spacedBy(8.dp)
                                ) {
                                    row.forEach { rate ->
                                        RateFilterCard(
                                            label = localizedOptionLabel(rate),
                                            selected =
                                                filters.startingRate == rate,
                                            onClick = {
                                                filters = filters.copy(
                                                    startingRate =
                                                        if (filters.startingRate == rate)
                                                            null
                                                        else rate
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 6. Gender
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterSectionTitle(stringResource(Res.string.setup_gender))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            FilterChipItem(
                                label = stringResource(Res.string.providers_any),
                                selected = filters.gender == null,
                                onClick = {
                                    filters = filters.copy(gender = null)
                                }
                            )
                            FilterChipItem(
                                label = stringResource(Res.string.setup_gender_male),
                                selected = filters.gender == Gender.MALE,
                                onClick = {
                                    filters = filters.copy(
                                        gender = if (filters.gender == Gender.MALE) null else Gender.MALE
                                    )
                                }
                            )
                            FilterChipItem(
                                label = stringResource(Res.string.setup_gender_female),
                                selected = filters.gender == Gender.FEMALE,
                                onClick = {
                                    filters = filters.copy(
                                        gender = if (filters.gender == Gender.FEMALE) null else Gender.FEMALE
                                    )
                                }
                            )
                        }
                    }
                }

                // Fixed footer
                HorizontalDivider(color = border)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 16.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement =
                        Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = {
                            filters = FilterState()
                        },
                        modifier = Modifier.width(80.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.providers_clear_all),
                            color = text,
                            fontSize = 12.sp
                        )
                    }

                    Button(
                        onClick = {
                            onApply(filters)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary
                        )
                    ) {
                        Text(
                            text = pluralStringResource(
                                Res.plurals.ui_apply_providers,
                                matchingCount,
                                matchingCount
                            ),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------
// Reusable filter components
// -------------------------------

@Composable
private fun FilterSectionTitle(
    title: String
) {
    Text(
        text = title,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        color = secondaryText,
        letterSpacing = 0.5.sp
    )
}

@Composable
private fun FilterChipItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    showCheck: Boolean = false
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (selected) primary
                else softSurface
            )
            .clickable(onClick = onClick)
            .padding(
                horizontal = 13.dp,
                vertical = 8.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement =
            Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight =
                if (selected) FontWeight.Medium
                else FontWeight.Normal,
            color =
                if (selected) Color.White
                else text
        )

        if (selected && showCheck) {
            Text(
                text = "✓",
                fontSize = 11.sp,
                color = Color.White
            )
        }
    }
}

@Composable
private fun ExperienceFilterCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(70.dp)
            .clip(RoundedCornerShape(9.dp))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) primary else border,
                shape = RoundedCornerShape(9.dp)
            )
            .background(
                if (selected) tealTint else surface
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement =
            Arrangement.spacedBy(5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement =
                Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight =
                    if (selected) FontWeight.SemiBold
                    else FontWeight.Medium,
                color =
                    if (selected) primary
                    else text,
                maxLines = 1
            )

            if (selected) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✓",
                        fontSize = 9.sp,
                        color = Color.White
                    )
                }
            }
        }

        Text(
            text = subtitle,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            color =
                if (selected) primary
                else secondaryText,
            maxLines = 2
        )
    }
}

@Composable
private fun RateFilterCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(9.dp))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color =
                    if (selected) primary
                    else border,
                shape = RoundedCornerShape(9.dp)
            )
            .background(
                if (selected) tealTint
                else surface
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight =
                if (selected) FontWeight.SemiBold
                else FontWeight.Normal,
            color =
                if (selected) primary
                else text
        )
    }
}
