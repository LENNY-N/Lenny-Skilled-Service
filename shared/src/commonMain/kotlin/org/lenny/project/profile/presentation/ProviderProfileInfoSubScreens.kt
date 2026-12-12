package org.lenny.project.profile.presentation

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.close_icon
import lenny.shared.generated.resources.dropdown_icon
import lenny.shared.generated.resources.dropdown_reversed_icon
import lenny.shared.generated.resources.edit_icon
import lenny.shared.generated.resources.edit_profile_bio_counter
import lenny.shared.generated.resources.edit_profile_bio_subtitle
import lenny.shared.generated.resources.edit_profile_bio_title
import lenny.shared.generated.resources.edit_profile_categories_selected
import lenny.shared.generated.resources.edit_profile_introduce_yourself
import lenny.shared.generated.resources.edit_profile_professional_bio
import lenny.shared.generated.resources.edit_profile_search_categories
import lenny.shared.generated.resources.edit_profile_selected_count
import lenny.shared.generated.resources.edit_profile_service_area_subtitle
import lenny.shared.generated.resources.edit_profile_service_area_title
import lenny.shared.generated.resources.edit_profile_services_skills_subtitle
import lenny.shared.generated.resources.edit_profile_services_skills_title
import lenny.shared.generated.resources.edit_profile_skills_count
import lenny.shared.generated.resources.edit_profile_sub_cities
import lenny.shared.generated.resources.edit_profile_sub_cities_selected
import lenny.shared.generated.resources.edit_profile_tap_sub_city_hint
import lenny.shared.generated.resources.edit_profile_writing_tips
import lenny.shared.generated.resources.edit_profile_writing_tips_body
import lenny.shared.generated.resources.edit_profile_pricing_hint
import lenny.shared.generated.resources.edit_profile_pricing_placeholder
import lenny.shared.generated.resources.edit_profile_pricing_question
import lenny.shared.generated.resources.edit_profile_pricing_title
import lenny.shared.generated.resources.edit_profile_pricing_unit
import lenny.shared.generated.resources.edit_profile_your_pricing
import lenny.shared.generated.resources.edit_profile_years_hint
import lenny.shared.generated.resources.edit_profile_years_label
import lenny.shared.generated.resources.edit_profile_years_question
import lenny.shared.generated.resources.edit_profile_years_title
import lenny.shared.generated.resources.edit_profile_your_experience
import lenny.shared.generated.resources.experience_icon
import lenny.shared.generated.resources.info_icon
import lenny.shared.generated.resources.main_location_icon
import lenny.shared.generated.resources.price_icon
import lenny.shared.generated.resources.provider_setup_all_areas
import lenny.shared.generated.resources.search
import lenny.shared.generated.resources.work_icon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.profile.components.ErrorText
import org.lenny.project.profile.components.ProfileSubScreenScaffold
import org.lenny.project.profile.components.SaveButton
import org.lenny.project.theme.border
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.softTextGray
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text
import org.lenny.project.utils.localizedOptionLabel

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProviderServicesSkillsSubScreen(
    accountState: ProfileAccountUiState,
    controller: ProfileAccountController,
    onBack: () -> Unit
) {
    val section = accountState.categories
    val selectedIds = section.draft.orEmpty()
    val categories = accountState.categoryOptions
    var searchQuery by remember { mutableStateOf("") }
    var expandedCategoryId by remember(categories) {
        mutableStateOf(
            categories.firstOrNull { cat -> cat.subcategories.any { it.id in selectedIds } }?.id
                ?: categories.firstOrNull()?.id
        )
    }

    val filteredCategories = remember(categories, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) categories
        else categories.filter { cat ->
            cat.name.contains(q, ignoreCase = true) ||
                cat.subcategories.any { it.name.contains(q, ignoreCase = true) }
        }
    }
    val selectedCategoryCount = categories.count { cat -> cat.subcategories.any { it.id in selectedIds } }

    ProfileSubScreenScaffold(
        title = stringResource(Res.string.edit_profile_services_skills_title),
        subtitle = stringResource(Res.string.edit_profile_services_skills_subtitle),
        onBack = onBack,
        bottomBar = {
            SaveButton(
                isSaving = section.isSaving,
                enabled = section.isDirty,
                onSave = { controller.onEvent(ProfileAccountUiEvent.SaveCategories) }
            )
        }
    ) {
        // Search categories pill
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = surface,
            border = BorderStroke(1.dp, border),
            modifier = Modifier.fillMaxWidth().height(46.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.search),
                    contentDescription = null,
                    tint = secondaryText,
                    modifier = Modifier.size(18.dp)
                )
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 13.sp, color = text),
                        cursorBrush = SolidColor(primary),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(Res.string.edit_profile_search_categories),
                                    fontSize = 13.sp,
                                    color = secondaryText
                                )
                            }
                            inner()
                        }
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        painter = painterResource(Res.drawable.close_icon),
                        contentDescription = null,
                        tint = secondaryText,
                        modifier = Modifier.size(11.dp).clickable { searchQuery = "" }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(Res.string.edit_profile_categories_selected, selectedCategoryCount),
                fontSize = 11.sp,
                color = secondaryText
            )
            Text(
                text = stringResource(Res.string.edit_profile_skills_count, selectedIds.size),
                fontSize = 11.sp,
                color = primary,
                fontWeight = FontWeight.SemiBold
            )
        }

        section.error?.let { ProfileFieldError(it) }

        filteredCategories.forEach { category ->
            val isExpanded = expandedCategoryId == category.id
            val selectedInCat = category.subcategories.count { it.id in selectedIds }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isExpanded && selectedInCat > 0) tealTint.copy(alpha = 0.35f) else surface,
                border = BorderStroke(1.dp, if (isExpanded && selectedInCat > 0) primary else border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedCategoryId = if (isExpanded) null else category.id },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.work_icon),
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = category.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = text,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            painter = painterResource(if (isExpanded) Res.drawable.dropdown_reversed_icon else Res.drawable.dropdown_icon),
                            contentDescription = null,
                            tint = secondaryText,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    if (isExpanded) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = border)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = category.name,
                                fontSize = 12.sp,
                                color = secondaryText
                            )
                            Text(
                                text = stringResource(Res.string.edit_profile_selected_count, selectedInCat),
                                fontSize = 12.sp,
                                color = primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            category.subcategories.forEach { sub ->
                                val selected = sub.id in selectedIds
                                FilterChip(
                                    selected = selected,
                                    enabled = !section.isSaving,
                                    onClick = {
                                        val next = if (selected) selectedIds - sub.id else selectedIds + sub.id
                                        controller.onEvent(ProfileAccountUiEvent.CategoriesChanged(next))
                                    },
                                    label = { Text(sub.name, fontSize = 12.sp) },
                                    shape = RoundedCornerShape(20.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = softSurface,
                                        labelColor = text,
                                        selectedContainerColor = primary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProviderServiceAreaSubScreen(
    state: ProviderProfileUiState,
    onDraftChanged: (ProviderProfileDraft) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    val allAreasLabel = stringResource(Res.string.provider_setup_all_areas)
    val trimmed = state.draft.location.trim()
    val coversAll = trimmed.equals("All Addis Ababa", ignoreCase = true) ||
        trimmed.equals(allAreasLabel, ignoreCase = true)
    val parsedAreas = trimmed.split(",").map(String::trim).filter(String::isNotBlank)
    val selectedDistrictCount = if (coversAll) state.districts.size else state.districts.count { d ->
        parsedAreas.any { it.equals(d.name, ignoreCase = true) }
    }

    ProfileSubScreenScaffold(
        title = stringResource(Res.string.edit_profile_service_area_title),
        subtitle = stringResource(Res.string.edit_profile_service_area_subtitle),
        onBack = onBack,
        bottomBar = {
            SaveButton(
                isSaving = state.isSaving,
                enabled = state.hasUnsavedChanges,
                onSave = onSave
            )
        }
    ) {
        Surface(
            shape = CircleShape,
            color = if (coversAll) tealTint else surface,
            border = BorderStroke(1.dp, if (coversAll) primary else border),
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .clickable(enabled = !state.isSaving) {
                    val next = if (coversAll) "" else "All Addis Ababa"
                    onDraftChanged(state.draft.copy(location = next))
                }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(Res.drawable.main_location_icon),
                    contentDescription = null,
                    tint = if (coversAll) primary else secondaryText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = allAreasLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (coversAll) primary else text
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.edit_profile_sub_cities),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = text
            )
            Text(
                text = stringResource(
                    Res.string.edit_profile_sub_cities_selected,
                    selectedDistrictCount,
                    state.districts.size
                ),
                fontSize = 12.sp,
                color = primary,
                fontWeight = FontWeight.Medium
            )
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = surface,
            border = BorderStroke(1.dp, border),
            modifier = Modifier.fillMaxWidth()
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.districts.forEach { district: ServiceArea ->
                    val selected = coversAll || parsedAreas.any { it.equals(district.name, ignoreCase = true) }
                    FilterChip(
                        selected = selected,
                        enabled = !state.isSaving,
                        onClick = {
                            val base = if (coversAll) state.districts.map { it.name } else parsedAreas
                            val nextList = if (selected) {
                                base.filterNot { it.equals(district.name, ignoreCase = true) }
                            } else {
                                (base + district.name).distinct()
                            }
                            onDraftChanged(state.draft.copy(location = nextList.joinToString(", ")))
                        },
                        label = { Text(localizedOptionLabel(district.name), fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(Res.drawable.main_location_icon),
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = softSurface,
                            labelColor = text,
                            iconColor = secondaryText,
                            selectedContainerColor = primary,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        )
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(Res.drawable.info_icon),
                contentDescription = null,
                tint = secondaryText,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.size(6.dp))
            Text(
                text = stringResource(Res.string.edit_profile_tap_sub_city_hint),
                fontSize = 12.sp,
                color = secondaryText
            )
        }

        state.fieldErrors["location"]?.let { ProfileFieldError(it) }
        state.error?.let { ErrorText(stringResource(it.resource())) }
    }
}

@Composable
internal fun ProviderYearsExperienceSubScreen(
    state: ProviderProfileUiState,
    onDraftChanged: (ProviderProfileDraft) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    val currentYears = state.draft.yearsExperience.toIntOrNull() ?: 0

    ProfileSubScreenScaffold(
        title = stringResource(Res.string.edit_profile_years_title),
        onBack = onBack,
        bottomBar = {
            SaveButton(
                isSaving = state.isSaving,
                enabled = state.hasUnsavedChanges,
                onSave = onSave
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(56.dp).clip(CircleShape).background(tealTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(Res.drawable.experience_icon),
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = stringResource(Res.string.edit_profile_your_experience),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = text
            )
            Text(
                text = stringResource(Res.string.edit_profile_years_question),
                fontSize = 12.sp,
                color = secondaryText,
                textAlign = TextAlign.Center
            )
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = surface,
            border = BorderStroke(1.dp, border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(softSurface)
                            .border(1.dp, border, CircleShape)
                            .clickable(enabled = !state.isSaving && currentYears > 0) {
                                onDraftChanged(state.draft.copy(yearsExperience = (currentYears - 1).coerceAtLeast(0).toString()))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("−", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = text)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = currentYears.toString(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = text
                        )
                        Text(
                            text = stringResource(Res.string.edit_profile_years_label),
                            fontSize = 12.sp,
                            color = secondaryText
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(softSurface)
                            .border(1.dp, border, CircleShape)
                            .clickable(enabled = !state.isSaving && currentYears < 60) {
                                onDraftChanged(state.draft.copy(yearsExperience = (currentYears + 1).coerceAtMost(60).toString()))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = text)
                    }
                }

                BasicTextField(
                    value = state.draft.yearsExperience,
                    onValueChange = { raw ->
                        if (raw.all(Char::isDigit) && raw.length <= 2) {
                            onDraftChanged(state.draft.copy(yearsExperience = raw))
                        }
                    },
                    enabled = !state.isSaving,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = TextStyle(fontSize = 14.sp, color = text),
                    cursorBrush = SolidColor(primary),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, border, RoundedCornerShape(10.dp))
                                .background(softSurface)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            inner()
                        }
                    }
                )
            }
        }

        Text(
            text = stringResource(Res.string.edit_profile_years_hint),
            fontSize = 12.sp,
            color = secondaryText
        )

        state.fieldErrors["yearsExperience"]?.let { ProfileFieldError(it) }
        state.error?.let { ErrorText(stringResource(it.resource())) }
    }
}

@Composable
internal fun ProviderPricingSubScreen(
    state: ProviderProfileUiState,
    onDraftChanged: (ProviderProfileDraft) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    val step = 50
    val maxPrice = 1_000_000
    val currentPrice = remember(state.draft.pricingSummary) {
        Regex("""\d[\d,]*(?:\.\d+)?""")
            .find(state.draft.pricingSummary)
            ?.value
            ?.replace(",", "")
            ?.toDoubleOrNull()
            ?.toInt()
            ?.coerceAtLeast(0)
            ?: 0
    }

    ProfileSubScreenScaffold(
        title = stringResource(Res.string.edit_profile_pricing_title),
        onBack = onBack,
        bottomBar = {
            SaveButton(
                isSaving = state.isSaving,
                enabled = state.hasUnsavedChanges,
                onSave = onSave
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(56.dp).clip(CircleShape).background(tealTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(Res.drawable.price_icon),
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = stringResource(Res.string.edit_profile_your_pricing),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = text
            )
            Text(
                text = stringResource(Res.string.edit_profile_pricing_question),
                fontSize = 12.sp,
                color = secondaryText,
                textAlign = TextAlign.Center
            )
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = surface,
            border = BorderStroke(1.dp, border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(softSurface)
                            .border(1.dp, border, CircleShape)
                            .clickable(enabled = !state.isSaving && currentPrice > 0) {
                                val next = (currentPrice - step).coerceAtLeast(0)
                                onDraftChanged(state.draft.copy(pricingSummary = next.toString()))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("−", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = text)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = currentPrice.toString(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = text
                        )
                        Text(
                            text = stringResource(Res.string.edit_profile_pricing_unit),
                            fontSize = 12.sp,
                            color = secondaryText
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(softSurface)
                            .border(1.dp, border, CircleShape)
                            .clickable(enabled = !state.isSaving && currentPrice < maxPrice) {
                                val next = (currentPrice + step).coerceAtMost(maxPrice)
                                onDraftChanged(state.draft.copy(pricingSummary = next.toString()))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = text)
                    }
                }

                BasicTextField(
                    value = state.draft.pricingSummary,
                    onValueChange = { raw ->
                        val sanitized = raw.filter(Char::isDigit).take(7)
                        if (sanitized != state.draft.pricingSummary) {
                            onDraftChanged(state.draft.copy(pricingSummary = sanitized))
                        }
                    },
                    enabled = !state.isSaving,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = TextStyle(fontSize = 14.sp, color = text),
                    cursorBrush = SolidColor(primary),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, border, RoundedCornerShape(10.dp))
                                .background(softSurface)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            if (state.draft.pricingSummary.isEmpty()) {
                                Text(
                                    text = stringResource(Res.string.edit_profile_pricing_placeholder),
                                    fontSize = 14.sp,
                                    color = softTextGray
                                )
                            }
                            inner()
                        }
                    }
                )
            }
        }

        Text(
            text = stringResource(Res.string.edit_profile_pricing_hint),
            fontSize = 12.sp,
            color = secondaryText
        )

        state.fieldErrors["pricingSummary"]?.let { ProfileFieldError(it) }
        state.error?.let { ErrorText(stringResource(it.resource())) }
    }
}

@Composable
internal fun ProviderProfessionalBioSubScreen(
    state: ProviderProfileUiState,
    onDraftChanged: (ProviderProfileDraft) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    ProfileSubScreenScaffold(
        title = stringResource(Res.string.edit_profile_bio_title),
        onBack = onBack,
        bottomBar = {
            SaveButton(
                isSaving = state.isSaving,
                enabled = state.hasUnsavedChanges,
                onSave = onSave
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(56.dp).clip(CircleShape).background(tealTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(Res.drawable.edit_icon),
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = stringResource(Res.string.edit_profile_introduce_yourself),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = text
            )
            Text(
                text = stringResource(Res.string.edit_profile_bio_subtitle),
                fontSize = 12.sp,
                color = secondaryText,
                textAlign = TextAlign.Center
            )
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = surface,
            border = BorderStroke(1.dp, border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(Res.string.edit_profile_professional_bio),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )
                BasicTextField(
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    value = state.draft.bio,
                    onValueChange = { next ->
                        if (next.length <= 500) onDraftChanged(state.draft.copy(bio = next))
                    },
                    enabled = !state.isSaving,
                    minLines = 5,
                    textStyle = TextStyle(
                        fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = text
                    ),
                    cursorBrush = SolidColor(primary),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, border, RoundedCornerShape(10.dp))
                                .background(softSurface, RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            if (state.draft.bio.isEmpty()) {
                                Text(
                                    text = stringResource(Res.string.edit_profile_bio_subtitle),
                                    fontSize = 13.sp,
                                    color = softTextGray
                                )
                            }
                            inner()
                        }
                    }
                )
                Text(
                    text = stringResource(Res.string.edit_profile_bio_counter, state.draft.bio.length),
                    fontSize = 11.sp,
                    color = secondaryText,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = surface,
            border = BorderStroke(1.dp, border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.info_icon),
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(Res.string.edit_profile_writing_tips),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text
                    )
                }
                Text(
                    text = stringResource(Res.string.edit_profile_writing_tips_body),
                    fontSize = 12.sp,
                    color = secondaryText,
                    lineHeight = 18.sp
                )
            }
        }

        state.fieldErrors["bio"]?.let { ProfileFieldError(it) }
        state.error?.let { ErrorText(stringResource(it.resource())) }
    }
}
