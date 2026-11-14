package org.lenny.project.auth.presentation.phone

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class PhoneNumberViewModel : ViewModel() {
    private val _state = MutableStateFlow(PhoneNumberState())
    val state: StateFlow<PhoneNumberState> = _state.asStateFlow()

    fun onEvent(event: PhoneNumberEvent) {
        when (event) {
            is PhoneNumberEvent.PhoneChanged -> _state.update {
                it.copy(phone = event.phone.filter(Char::isDigit).take(9), showError = false)
            }
            PhoneNumberEvent.SendCode -> _state.update { current ->
                current.copy(showError = !current.isValid)
            }
        }
    }
}
