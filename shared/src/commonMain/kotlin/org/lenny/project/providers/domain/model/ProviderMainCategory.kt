package org.lenny.project.providers.domain.model

data class ProviderMainCategory(val id: String, val englishName: String, val amharicName: String)

data class ProviderSubcategory(
    val id: String,
    val parentId: String,
    val englishName: String,
    val amharicName: String
)
