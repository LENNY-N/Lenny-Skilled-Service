package org.lenny.project.profile.presentation

/** Editable profile draft, separate from backend request DTOs. */
data class CustomerProfileDraft(
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val location: String = "",
    val serviceAreaId: String? = null
)
