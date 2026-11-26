package org.lenny.project.home.domain.model

data class CustomerHomeHeader(
    val fullName: String? = null,
    val language: String = "en",
    val location: String? = null
)

data class HomeCategory(
    val id: String,
    val name: String,
    val englishName: String = name,
    val subServices: List<String> = emptyList(),
    val amharicName: String = ""
)
