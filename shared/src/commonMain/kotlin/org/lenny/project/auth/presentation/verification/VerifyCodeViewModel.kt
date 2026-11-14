package org.lenny.project.auth.presentation.verification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class VerifyCodeViewModel : ViewModel() {
    private val _state = MutableStateFlow(VerifyCodeState())
    val state: StateFlow<VerifyCodeState> = _state.asStateFlow()

    private var countdownJob: Job? = null

    init {
        startCountdown()
    }

    fun onEvent(event: VerifyCodeEvent) {
        when (event) {
            is VerifyCodeEvent.CodeChanged -> _state.update {
                it.copy(code = event.code.filter(Char::isDigit).take(6), showError = false)
            }
            VerifyCodeEvent.Verify -> _state.update { current ->
                current.copy(showError = current.code.length != 6)
            }
            VerifyCodeEvent.Resend -> {
                if (!_state.value.canResend) return
                _state.update { VerifyCodeState() }
                startCountdown()
            }
        }
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (_state.value.secondsRemaining > 0) {
                delay(1_000L)
                _state.update {
                    it.copy(secondsRemaining = (it.secondsRemaining - 1).coerceAtLeast(0))
                }
            }
        }
    }
}
