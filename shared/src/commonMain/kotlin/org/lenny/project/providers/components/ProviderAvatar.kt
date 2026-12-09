package org.lenny.project.providers.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import org.koin.compose.koinInject
import org.lenny.project.providers.domain.repository.ProvidersRepository
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.home.Provider
import org.lenny.project.language.domain.AppLanguage
import org.lenny.project.language.presentation.LocalResourceLocale
import org.lenny.project.providers.domain.model.ProviderSubcategory
import org.lenny.project.theme.primary
import org.lenny.project.utils.components.shimmer
import androidx.compose.foundation.layout.size

@Composable
internal fun Provider.displayName(): String =
    name.takeIf { hasPublicName && it.isNotBlank() } ?: stringResource(Res.string.public_provider_name_unavailable)

@Composable
internal fun Provider.mainCategoryLabel(categoryId: String? = null): String {
    val category = mainCategories.firstOrNull { it.id == categoryId } ?: mainCategories.firstOrNull()
    return if (category == null) trade.ifBlank { stringResource(Res.string.public_provider_category_unavailable) }
    else if (LocalResourceLocale.current == AppLanguage.AMHARIC) category.amharicName.ifBlank { category.englishName }
    else category.englishName
}

@Composable
internal fun Provider.skillLabels(categoryId: String? = null): List<String> =
    resolveSkillLabels(
        subcategories = subcategories,
        fallbackTags = tags,
        categoryId = categoryId,
        useAmharic = LocalResourceLocale.current == AppLanguage.AMHARIC
    )

internal fun resolveSkillLabels(
    subcategories: List<ProviderSubcategory>,
    fallbackTags: List<String>,
    categoryId: String?,
    useAmharic: Boolean
): List<String> {
    if (subcategories.isEmpty()) return fallbackTags
    val targetCategoryId = categoryId?.trim()?.ifBlank { null }
    val matching = if (targetCategoryId != null) {
        subcategories.filter { it.parentId == targetCategoryId }
    } else {
        subcategories
    }
    return matching
        .map { sub ->
            if (useAmharic) sub.amharicName.ifBlank { sub.englishName } else sub.englishName
        }
        .filter { it.isNotBlank() }
        .distinct()
}

@Composable
internal fun ProviderAvatar(
    provider: Provider,
    modifier: Modifier = Modifier,
    samplePhoto: DrawableResource? = null,
    showInitial: Boolean = false,
    initialSize: TextUnit = 36.sp
) {
    val name = provider.displayName()
    Box(modifier, contentAlignment = Alignment.Center) {
        when {
            provider.profilePhotoUrl != null -> SubcomposeAsyncImage(
                model = providerPhotoModel(provider.profilePhotoUrl, provider.profilePhotoPath),
                contentDescription = name.takeIf { provider.hasPublicName },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { Box(Modifier.fillMaxSize().shimmer()) },
                error = { ProviderAvatarFallback(provider, name, showInitial, initialSize) }
            )
            samplePhoto != null -> Image(
                painter = painterResource(samplePhoto),
                contentDescription = name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            else -> ProviderAvatarFallback(provider, name, showInitial, initialSize)
        }
    }
}

@Composable
private fun ProviderAvatarFallback(
    provider: Provider,
    name: String,
    showInitial: Boolean,
    initialSize: TextUnit
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (showInitial && provider.hasPublicName) {
            Text(name.take(1).uppercase(), fontSize = initialSize, fontWeight = FontWeight.Bold, color = primary)
        } else {
            Icon(painterResource(Res.drawable.person_icon), contentDescription = null, tint = primary, modifier = Modifier.size(30.dp))
        }
    }
}

@Composable
internal fun providerPhotoModel(url: String, protectedPath: String?): Any {
    if (protectedPath == null) return url

    val context = LocalPlatformContext.current
    val repository = koinInject<ProvidersRepository>()
    return remember(context, repository, url, protectedPath) {
        ImageRequest.Builder(context)
            .data(ProtectedProviderPhoto(protectedPath))
            .memoryCacheKey(url)
            .fetcherFactory(ProviderPhotoFetcherFactory(repository))
            .build()
    }
}
