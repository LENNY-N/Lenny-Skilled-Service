package org.lenny.project.auth.presentation.signup

import org.lenny.project.auth.presentation.phone.PhoneAuthController
import org.lenny.project.auth.presentation.phone.PhoneAuthEvent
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
import org.lenny.project.auth.domain.model.LoginResult
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.presentation.google.GoogleSignInError
import org.lenny.project.auth.presentation.google.GoogleSignInEvent

class SignUpViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    fun onGoogleEvent(event: GoogleSignInEvent): Boolean {
        when (event) {
            GoogleSignInEvent.Clicked -> return beginGoogleSignIn()
            is GoogleSignInEvent.IdTokenReceived -> loginWithGoogle(event.idToken, event.requestedRole)
            GoogleSignInEvent.Cancelled -> cancelGoogleSignIn()
            is GoogleSignInEvent.Failed -> failGoogleSignIn(event.error)
            GoogleSignInEvent.ErrorDismissed -> dismissGoogleError()
        }
        return true
    }

    fun beginGoogleSignIn(): Boolean {
        val previous = _state.getAndUpdate { current ->
            if (current.isInteractionLocked) current
            else current.copy(isGoogleSignInRunning = true, googleError = null, failure = null)
        }
        return !previous.isInteractionLocked
    }

    fun cancelGoogleSignIn() {
        _state.update { it.copy(isGoogleSignInRunning = false) }
    }

    fun failGoogleSignIn(error: GoogleSignInError) {
        _state.update { it.copy(isGoogleSignInRunning = false, isSubmitting = false, googleError = error) }
    }

    fun dismissGoogleError() {
        _state.update { it.copy(googleError = null) }
    }

    fun loginWithGoogle(idToken: String, requestedRole: AccountRole? = null) {
        val previous = _state.getAndUpdate { current ->
            if (!current.isGoogleSignInRunning || current.isSubmitting) current
            else current.copy(isGoogleSignInRunning = false, isSubmitting = true)
        }
        if (!previous.isGoogleSignInRunning || previous.isSubmitting) return
        if (idToken.isBlank()) {
            failGoogleSignIn(GoogleSignInError.MISSING_TOKEN)
            return
        }
        viewModelScope.launch {
            try {
                when (val result = authRepository.loginWithGoogle(idToken, requestedRole)) {
                    is LoginResult.Success -> _state.update {
                        it.copy(isSubmitting = false, password = "", confirmPassword = "", navigation = SignUpNavigation.Registered(SignUpResult.Success(result.user, result.session)))
                    }
                    is LoginResult.Failure -> failGoogleSignIn(
                        if (result == LoginResult.Failure.NETWORK_FAILURE)
                            GoogleSignInError.NETWORK
                        else GoogleSignInError.BACKEND
                    )
                }
            } catch (exception: CancellationException) {
                _state.update { it.copy(isSubmitting = false) }
                throw exception
            } catch (_: Exception) {
                failGoogleSignIn(GoogleSignInError.BACKEND)
            }
        }
    }

    private val _state = MutableStateFlow(SignUpState())
    val state: StateFlow<SignUpState> = _state.asStateFlow()

    private val phoneAuth = PhoneAuthController(
        repository = authRepository,
        scope = viewModelScope,
        isSignUp = true,
        onBusyChanged = { busy -> _state.update { it.copy(isPhoneAuthRunning = busy) } },
        onAuthenticated = { _ -> _state.update { it.copy(password = "", confirmPassword = "", failure = null) } }
    )
    val phoneState = phoneAuth.state
    val phoneAuthenticated = phoneAuth.authenticated

    fun onPhoneEvent(event: PhoneAuthEvent) {
        if (_state.value.isInteractionLocked && !_state.value.isPhoneAuthRunning) return
        phoneAuth.onEvent(event)
    }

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

