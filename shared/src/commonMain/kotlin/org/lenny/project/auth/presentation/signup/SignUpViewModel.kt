package org.lenny.project.auth.presentation.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.auth.UserRole
import org.lenny.project.auth.domain.model.SignUpResult
import org.lenny.project.auth.domain.repository.AuthRepository

class SignUpViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SignUpState())
    val state: StateFlow<SignUpState> = _state.asStateFlow()

    fun onEmailChanged(email: String) {
        updateForm { it.copy(email = email.trim()) }
    }

    fun onPasswordChanged(password: String) {
        updateForm { it.copy(password = password) }
    }

    fun onConfirmPasswordChanged(password: String) {
        updateForm { it.copy(confirmPassword = password) }
    }

    fun onLoginClicked() {
        _state.update { current ->
            if (current.isInteractionLocked) current
            else current.copy(
                navigation = SignUpNavigation.Login
            )
        }
    }

    internal fun takeNavigation(): SignUpNavigation? =
        _state.getAndUpdate {
            it.copy(navigation = null)
        }.navigation

    private fun updateForm(
        edit: (SignUpState) -> SignUpState
    ) {
        _state.update { current ->
            if (current.isInteractionLocked) current
            else edit(current).copy(
                showErrors = false,
                failure = null
            )
        }
    }

    fun onSignUpClicked(role: UserRole) {
        val form = _state.getAndUpdate { current ->
            when {
                current.isInteractionLocked -> current

                current.isFormValid -> current.copy(
                    isSubmitting = true,
                    showErrors = false,
                    failure = null
                )

                else -> current.copy(
                    showErrors = true,
                    failure = SignUpResult.Failure.INVALID_INPUT
                )
            }
        }

        if (form.isInteractionLocked || !form.isFormValid) return

        viewModelScope.launch {
            val result = try {
                when (role) {
                    UserRole.CUSTOMER ->
                        authRepository.signUpCustomer(
                            form.email,
                            form.password
                        )

                    UserRole.PROVIDER ->
                        authRepository.signUpServiceProvider(
                            form.email,
                            form.password
                        )
                }
            } catch (exception: CancellationException) {
                _state.update {
                    it.copy(isSubmitting = false)
                }
                throw exception
            }

            _state.update { current ->
                when (result) {
                    is SignUpResult.Success -> current.copy(
                        isSubmitting = false,
                        password = "",
                        confirmPassword = "",
                        navigation = SignUpNavigation.Registered(result)
                    )

                    is SignUpResult.Failure -> current.copy(
                        isSubmitting = false,
                        failure = result
                    )
                }
            }
        }
    }
}

