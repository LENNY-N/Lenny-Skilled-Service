package org.lenny.project.home.components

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
import org.lenny.project.theme.*

@Composable
fun CustomerHomeCategories(
    categories: List<HomeCategory>,
    isLoading: Boolean,
    loadFailed: Boolean,
    onCategoryClick: (HomeCategory) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isLoading) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(stringResource(Res.string.customer_home_categories_loading))
        }
        if (loadFailed) {
            Text(stringResource(Res.string.customer_home_categories_failed), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetry, enabled = !isLoading) {
                Text(stringResource(Res.string.customer_home_retry))
            }
        } else if (!isLoading && categories.isEmpty()) {
            Text(stringResource(Res.string.customer_home_categories_empty), color = secondaryText)
        }
        categories.chunked(3).forEach { row ->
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
                        Text(category.name, fontSize = 10.sp, color = text, textAlign = TextAlign.Center)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private fun categoryIcon(name: String): DrawableResource = when (name.trim().lowercase()) {
    "plumbing", "plumber" -> Res.drawable.plumbing_icon
    "electrical", "electrician" -> Res.drawable.electrician_icon
    "cleaning" -> Res.drawable.cleaning_icon
    "painting" -> Res.drawable.painting_icon
    "carpentry" -> Res.drawable.carpenting_icon
    else -> Res.drawable.job_icon
}
