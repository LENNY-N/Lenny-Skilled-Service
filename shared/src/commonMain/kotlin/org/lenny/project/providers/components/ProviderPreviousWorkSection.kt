package org.lenny.project.providers.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.customer_home_see_all
import lenny.shared.generated.resources.provider_setup_work
import lenny.shared.generated.resources.providers_swipe_to_view_recent_verified_installations
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.public_provider_work_gallery_hint
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.text

@Composable
fun ProviderPreviousWorkSection(
    work: List<org.lenny.project.providers.components.ProviderWorkItem>,
    onViewWork: (org.lenny.project.providers.components.ProviderWorkItem) -> Unit,
    modifier: Modifier = Modifier,
    onSeeAll: (() -> Unit)? = null,
    showSampleContent: Boolean = true
) {
    if (work.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.provider_setup_work),
                modifier = Modifier.weight(1f),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = text
            )

            if (onSeeAll != null) Text(
                text = stringResource(Res.string.customer_home_see_all),
                modifier = Modifier.clickable(onClick = onSeeAll),
                fontSize = 11.sp,
                color = primary
            )
        }

        Text(
            text = stringResource(if (showSampleContent) Res.string.providers_swipe_to_view_recent_verified_installations
                else Res.string.public_provider_work_gallery_hint),
            modifier = Modifier.padding(horizontal = 16.dp),
            fontSize = 11.sp,
            color = secondaryText
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = work,
                key = { item -> item.id }
            ) { item ->
             PreviousWorkGalleryCard(
                    item = item,
                    onClick = { onViewWork(item) },
                    modifier = Modifier.width(276.dp)
                )
            }
        }
    }
}
