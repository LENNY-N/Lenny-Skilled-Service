package org.lenny.project.providers.components

import org.jetbrains.compose.resources.DrawableResource

data class ProviderAvailabilitySlot(
    val id: String,
    val date: String,
    val time: String,
    val description: String,
    val isOpen: Boolean? = true
)

data class ProviderQualification(
    val id: String,
    val title: String,
    val issuer: String,
    val verifiedYear: String? = null,
    val icon: DrawableResource? = null,
    val awardedYear: Int? = null
)
