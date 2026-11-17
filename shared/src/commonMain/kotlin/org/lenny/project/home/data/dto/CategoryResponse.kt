package org.lenny.project.home.data.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class CategoryResponse(
    val id: String,
    val name: LocalizedCategoryName,
    val active: Boolean,
    val parentId: String? = null,
    val subcategories: List<CategoryResponse>
)

@Serializable
internal data class LocalizedCategoryName(val en: String, val am: String)
