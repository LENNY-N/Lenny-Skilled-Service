package org.lenny.project.auth.presentation.phone

data class PhoneNumberState(
    val phone: String = "",
    val showError: Boolean = false
) {
    val isValid: Boolean get() = org.lenny.project.auth.domain.validation.isValidEthiopianPhone(phone)
    val fullPhoneNumber: String get() = "+251$phone"
}
