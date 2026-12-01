package org.lenny.project.home.data.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class CategorySuggestionRequest(val description: String)

@Serializable
internal data class CategorySuggestionResponse(
    val status: String,
    val suggestedCategoryId: String? = null,
    val name: LocalizedCategoryName? = null,
    val advisory: Boolean,
    val reason: String? = null
)
