package org.lenny.project.auth.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.auth.domain.model.LoginResult
import org.lenny.project.auth.domain.repository.AuthRepository

class LoginViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state.asStateFlow()

    fun onEvent(event: LoginEvent) {
        when (event) {
            is LoginEvent.EmailChanged -> updateForm {
                it.copy(email = event.email.trim())
            }

            is LoginEvent.PasswordChanged -> updateForm {
                it.copy(password = event.password)
            }

            LoginEvent.CreateAccountClicked -> _state.update { current ->
                if (current.isInteractionLocked) current
                else current.copy(navigation = LoginNavigation.CreateAccount)
            }

            LoginEvent.ForgotPasswordClicked -> _state.update { current ->
                if (current.isInteractionLocked) current
                else current.copy(navigation = LoginNavigation.ForgotPassword)
            }

            LoginEvent.Submit -> onSubmit()
        }
    }

    fun takeNavigation(): LoginNavigation? =
        _state.getAndUpdate {
            it.copy(navigation = null)
        }.navigation

    private fun updateForm(edit: (LoginState) -> LoginState) {
        _state.update { current ->
            if (current.isInteractionLocked) current
            else edit(current).copy(
                showValidationErrors = false,
                failure = null
            )
        }
    }

    private fun onSubmit() {
        val form = _state.getAndUpdate { current ->
            when {
                current.isInteractionLocked -> current

                current.isFormValid -> current.copy(
                    isSubmitting = true,
                    showValidationErrors = false,
                    failure = null
                )

                else -> current.copy(
                    showValidationErrors = true,
                    failure = LoginResult.Failure.INVALID_INPUT
                )
            }
        }

        if (form.isInteractionLocked || !form.isFormValid) return

        viewModelScope.launch {
            val result = try {
                authRepository.login(form.email, form.password)
            } catch (exception: CancellationException) {
                _state.update { it.copy(isSubmitting = false) }
                throw exception
            }

            _state.update { current ->
                when (result) {
                    is LoginResult.Success -> current.copy(
                        isSubmitting = false,
                        password = "",
                        navigation = LoginNavigation.Success(result)
                    )

                    is LoginResult.Failure -> current.copy(
                        isSubmitting = false,
                        failure = result
                    )
                }
            }
        }
    }
}
