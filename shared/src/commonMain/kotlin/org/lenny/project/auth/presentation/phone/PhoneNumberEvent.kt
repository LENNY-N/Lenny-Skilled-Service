package org.lenny.project.auth.presentation.phone

sealed interface PhoneNumberEvent {
    data class PhoneChanged(val phone: String) : PhoneNumberEvent
    data object SendCode : PhoneNumberEvent
}
