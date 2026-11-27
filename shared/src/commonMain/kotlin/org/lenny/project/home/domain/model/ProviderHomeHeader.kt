package org.lenny.project.home.domain.model

data class ProviderHomeHeader(
    val fullName: String? = null,
    val district: String? = null,
    val accountId: String? = null,
    val serviceCategoryNames: Set<String> = emptySet()
)
