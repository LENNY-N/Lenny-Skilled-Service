package org.lenny.project.providers.components

import org.jetbrains.compose.resources.DrawableResource

data class ProviderWorkItem(
    val id: String,
    val title: String,
    val description: String,
    val image: DrawableResource? = null,
    val verified: Boolean = false,
    val imageUrl: String? = null,
    val protectedPhotoPath: String? = null
)
