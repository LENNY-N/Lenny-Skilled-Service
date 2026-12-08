package org.lenny.project.home.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.home.domain.model.HomeCategory
import org.lenny.project.language.domain.AppLanguage
import org.lenny.project.language.presentation.LocalResourceLocale
import org.lenny.project.theme.*
import org.lenny.project.utils.components.ShimmerBox
import org.lenny.project.utils.components.ShimmerLine

@Composable
fun CustomerHomeCategories(
    categories: List<HomeCategory>,
    isLoading: Boolean,
    loadFailed: Boolean,
    onCategoryClick: (HomeCategory) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = false
) {
    val language = LocalResourceLocale.current
    val visibleCategories = if (expanded) categories else categories.take(COLLAPSED_CATEGORIES_COUNT)
    Column(modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isLoading && categories.isEmpty()) {
            repeat(2) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) {
                        Column(
                            modifier = Modifier.weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(surface)
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            ShimmerBox(
                                modifier = Modifier.size(32.dp),
                                shape = RoundedCornerShape(9.dp)
                            )
                            ShimmerLine(fraction = 0.65f, height = 10.dp)
                        }
                    }
                }
            }
        }
        if (loadFailed) {
            Text(stringResource(Res.string.customer_home_categories_failed), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetry, enabled = !isLoading) {
                Text(stringResource(Res.string.customer_home_retry))
            }
        } else if (!isLoading && categories.isEmpty()) {
            Text(stringResource(Res.string.customer_home_categories_empty), color = secondaryText)
        }
        visibleCategories.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { category ->
                    Column(
                        modifier = Modifier.weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(surface)
                            .clickable { onCategoryClick(category) }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(softSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            JobIcon(categoryIcon(category.englishName), size = 19)
                        }
                        Text(if (language == AppLanguage.AMHARIC) category.amharicName.ifBlank { category.englishName } else category.englishName, fontSize = 10.sp, color = text, textAlign = TextAlign.Center)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private const val COLLAPSED_CATEGORIES_COUNT = 6

private fun categoryIcon(name: String): DrawableResource = when (name.trim().lowercase()) {
    "plumbing", "plumber" -> Res.drawable.plumbing_icon
    "electrical", "electrician" -> Res.drawable.electrician_icon
    "cleaning" -> Res.drawable.cleaning_icon
    "painting" -> Res.drawable.painting_icon
    "carpentry" -> Res.drawable.carpenting_icon
    else -> Res.drawable.job_icon
}
