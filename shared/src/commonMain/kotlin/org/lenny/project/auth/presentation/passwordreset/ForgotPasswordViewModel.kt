package org.lenny.project.auth.presentation.passwordreset

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.auth.domain.model.PasswordResetError
import org.lenny.project.auth.domain.model.PasswordResetResult
import org.lenny.project.auth.domain.usecase.PasswordResetUseCases

class ForgotPasswordViewModel(private val useCases: PasswordResetUseCases) : ViewModel() {
    private val _state = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> =
        _state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ForgotPasswordUiState())
    private val _effects = Channel<ForgotPasswordEffect>(Channel.BUFFERED)
    val effects: Flow<ForgotPasswordEffect> = _effects.receiveAsFlow()
    private var requestJob: Job? = null
    private var cooldownJob: Job? = null
    private var leaving = false

    fun onEvent(event: ForgotPasswordUiEvent) {
        if (leaving) return
        when (event) {
            ForgotPasswordUiEvent.Back -> {
                when (_state.value.step) {
                    PasswordResetStep.RESET -> returnToCode()
                    PasswordResetStep.OTP -> changeEmail()
                    else -> returnToLogin()
                }
            }
            ForgotPasswordUiEvent.ReturnToLogin -> if (_state.value.step == PasswordResetStep.SUCCESS) returnToLogin()
            ForgotPasswordUiEvent.ChangeEmail -> if (_state.value.step == PasswordResetStep.OTP) changeEmail()
            else -> {
                val current = _state.value
                if (current.isLoading || current.step == PasswordResetStep.SUCCESS) return
                when (event) {
                    is ForgotPasswordUiEvent.EmailChanged -> if (current.step == PasswordResetStep.EMAIL) edit {
                        it.copy(email = event.value.trim())
                    }
                    is ForgotPasswordUiEvent.CodeChanged -> if (current.step == PasswordResetStep.OTP) edit {
                        it.copy(code = event.value.filter { char -> char in '0'..'9' }.take(6))
                    }
                    is ForgotPasswordUiEvent.PasswordChanged -> if (current.step == PasswordResetStep.RESET) edit {
                        it.copy(password = event.value)
                    }
                    is ForgotPasswordUiEvent.ConfirmationChanged -> if (current.step == PasswordResetStep.RESET) edit {
                        it.copy(confirmation = event.value)
                    }
                    ForgotPasswordUiEvent.SendCode -> if (current.step == PasswordResetStep.EMAIL) sendCode()
                    ForgotPasswordUiEvent.ResendCode -> if (current.canResend) sendCode()
                    ForgotPasswordUiEvent.ContinueWithCode -> if (current.step == PasswordResetStep.OTP) {
                        _state.update {
                            if (it.codeValid) it.copy(step = PasswordResetStep.RESET, error = null, showValidationErrors = false)
                            else it.copy(showValidationErrors = true)
                        }
                    }
                    ForgotPasswordUiEvent.ResetPassword -> if (current.step == PasswordResetStep.RESET) resetPassword()
                }
            }
        }
    }

    private fun edit(transform: (ForgotPasswordUiState) -> ForgotPasswordUiState) {
        _state.update { transform(it).copy(error = null, showValidationErrors = false) }
    }

    private fun sendCode() {
        val form = _state.value
        if (!form.emailValid) {
            _state.update { it.copy(showValidationErrors = true) }
            return
        }
        _state.update { it.copy(operation = PasswordResetOperation.SENDING, error = null, showValidationErrors = false) }
        requestJob = viewModelScope.launch {
            when (val result = safely { useCases.requestCode(form.email) }) {
                PasswordResetResult.Success -> {
                    _state.update {
                        it.copy(
                            step = PasswordResetStep.OTP,
                            operation = PasswordResetOperation.IDLE,
                            code = "",
                            password = "",
                            confirmation = "",
                            resendSeconds = 60
                        )
                    }
                    startCooldown()
                }
                is PasswordResetResult.Failure -> _state.update {
                    it.copy(operation = PasswordResetOperation.IDLE, error = result.error)
                }
            }
        }
    }

    private fun resetPassword() {
        val form = _state.value
        if (!form.emailValid || !form.codeValid || !form.passwordValid || !form.confirmationValid) {
            _state.update { it.copy(showValidationErrors = true) }
            return
        }
        _state.update { it.copy(operation = PasswordResetOperation.RESETTING, error = null, showValidationErrors = false) }
        requestJob = viewModelScope.launch {
            when (val result = safely { useCases.resetPassword(form.email, form.code, form.password) }) {
                PasswordResetResult.Success -> {
                    cooldownJob?.cancel()
                    _state.value = ForgotPasswordUiState(step = PasswordResetStep.SUCCESS)
                }
                is PasswordResetResult.Failure -> _state.update {
                    if (result.error == PasswordResetError.INVALID_CODE) {
                        it.copy(
                            step = PasswordResetStep.OTP,
                            operation = PasswordResetOperation.IDLE,
                            code = "",
                            password = "",
                            confirmation = "",
                            error = result.error
                        )
                    } else it.copy(operation = PasswordResetOperation.IDLE, error = result.error)
                }
            }
        }
    }

    private suspend fun safely(block: suspend () -> PasswordResetResult): PasswordResetResult = try {
        block()
    } catch (exception: CancellationException) {
        throw exception
    } catch (_: Exception) {
        PasswordResetResult.Failure(PasswordResetError.UNAVAILABLE)
    }

    private fun startCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            while (_state.value.resendSeconds > 0) {
                delay(1000)
                _state.update { it.copy(resendSeconds = (it.resendSeconds - 1).coerceAtLeast(0)) }
            }
        }
    }

    private fun changeEmail() {
        requestJob?.cancel()
        cooldownJob?.cancel()
        _state.value = ForgotPasswordUiState(email = _state.value.email)
    }

    private fun returnToCode() {
        requestJob?.cancel()
        _state.update {
            it.copy(
                step = PasswordResetStep.OTP,
                operation = PasswordResetOperation.IDLE,
                password = "",
                confirmation = "",
                error = null,
                showValidationErrors = false
            )
        }
    }

    private fun returnToLogin() {
        leaving = true
        requestJob?.cancel()
        cooldownJob?.cancel()
        _state.value = ForgotPasswordUiState()
        _effects.trySend(ForgotPasswordEffect.ReturnToLogin)
    }
}
