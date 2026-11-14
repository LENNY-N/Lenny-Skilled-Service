package org.lenny.project.auth.presentation.phone

data class PhoneNumberState(
    val phone: String = "",
    val showError: Boolean = false
) {
    val isValid: Boolean get() = phone.matches(Regex("[79][0-9]{8}"))
    val fullPhoneNumber: String get() = "+251$phone"
}
