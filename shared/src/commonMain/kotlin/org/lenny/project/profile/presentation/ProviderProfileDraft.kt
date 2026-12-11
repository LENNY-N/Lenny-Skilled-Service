package org.lenny.project.profile.presentation

/** Editable profile draft, separate from backend request DTOs. */
data class ProviderProfileDraft(
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val location: String = "",
    val serviceCategory: String = "",
    val skills: String = "",
    val yearsExperience: String = "",
    val pricingSummary: String = "",
    val bio: String = "",
    val projectsServedPerYear: String = ""
)
