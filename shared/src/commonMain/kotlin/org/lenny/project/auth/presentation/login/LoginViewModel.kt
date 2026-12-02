package org.lenny.project.auth.presentation.login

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
import org.lenny.project.auth.domain.model.LoginResult
import org.lenny.project.auth.domain.repository.AuthRepository
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.presentation.google.GoogleSignInError
import org.lenny.project.auth.presentation.google.GoogleSignInEvent

class LoginViewModel(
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
        println(" hello ${error}")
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
//        viewModelScope.launch {
//            try {
//                when (val result = authRepository.loginWithGoogle(idToken, requestedRole)) {
//                    is LoginResult.Success -> _state.update {
//                        it.copy(isSubmitting = false, password = "", navigation = LoginNavigation.Success(result))
//                    }
//                    is LoginResult.Failure -> failGoogleSignIn(
//                        if (result == LoginResult.Failure.NETWORK_FAILURE)
//                            GoogleSignInError.NETWORK
//                        else GoogleSignInError.BACKEND
//                    )
//
//                }
//            } catch (exception: CancellationException) {
//                _state.update { it.copy(isSubmitting = false) }
//                println(" hello 1 ${exception}")
//                throw exception
//            } catch (_: Exception) {
//                failGoogleSignIn(GoogleSignInError.BACKEND)
//            }
//        }
        viewModelScope.launch {
            try {
                println("GoogleLogin: Starting login")

                val result = authRepository.loginWithGoogle(idToken, requestedRole)

                println("GoogleLogin: Repository returned ${result::class.simpleName}")

                when (result) {
                    is LoginResult.Success -> {
                        println("GoogleLogin: Login successful")

                        _state.update {
                            it.copy(
                                isSubmitting = false,
                                password = "",
                                navigation = LoginNavigation.Success(result)
                            )
                        }
                    }

                    is LoginResult.Failure -> {
                        println("GoogleLogin: Login failed: $result")

                        failGoogleSignIn(
                            if (result == LoginResult.Failure.NETWORK_FAILURE)
                                GoogleSignInError.NETWORK
                            else
                                GoogleSignInError.BACKEND
                        )
                    }
                }

            } catch (exception: CancellationException) {
                println("GoogleLogin: Coroutine cancelled")

                _state.update {
                    it.copy(isSubmitting = false)
                }

                throw exception

            } catch (exception: Exception) {
                println("GoogleLogin: EXCEPTION TYPE: ${exception::class.simpleName}")

                failGoogleSignIn(GoogleSignInError.BACKEND)
            }
        }
    }

    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state.asStateFlow()

    private val phoneAuth = PhoneAuthController(
        repository = authRepository,
        scope = viewModelScope,
        isSignUp = false,
        onBusyChanged = { busy -> _state.update { it.copy(isPhoneAuthRunning = busy) } },
        onAuthenticated = { result ->
            _state.update {
                it.copy(
                    password = "",
                    failure = null,
                    navigation = LoginNavigation.Success(result)
                )
            }
        }
    )
    val phoneState = phoneAuth.state
    val phoneAuthenticated = phoneAuth.authenticated

    fun onPhoneEvent(event: PhoneAuthEvent) {
        if (_state.value.isInteractionLocked && !_state.value.isPhoneAuthRunning) return
        phoneAuth.onEvent(event)
    }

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
                else current.copy(
                    password = "",
                    failure = null,
                    showValidationErrors = false,
                    navigation = LoginNavigation.ForgotPassword
                )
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
        val form = _state.value
        println("======================= [LOGIN UI SUBMIT] =======================")
        println(">>> User clicked login button:")
        println("    - Email:   '${form.email}'")
        println("    - Valid?:  ${form.isFormValid}")
        println("    - Locked?: ${form.isInteractionLocked}")
        println("================================================================")

        val updated = _state.getAndUpdate { current ->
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

        if (updated.isInteractionLocked || !updated.isFormValid) {
            println(">>> [LOGIN UI] Submission halted: Form is invalid or interaction locked.")
            return
        }

        viewModelScope.launch {
            val result = try {
                authRepository.login(form.email, form.password)
            } catch (exception: CancellationException) {
                _state.update { it.copy(isSubmitting = false) }
                throw exception
            }

            println(">>> [LOGIN UI] Finished with result: ${result::class.simpleName}")
            _state.update { current ->
                when (result) {
                    is LoginResult.Success -> {
                        println(">>> [LOGIN UI] Emitting LoginNavigation.Success -> navigating to destination")
                        current.copy(
                            isSubmitting = false,
                            password = "",
                            navigation = LoginNavigation.Success(result)
                        )
                    }

                    is LoginResult.Failure -> {
                        println(">>> [LOGIN UI] Showing login failure: $result")
                        current.copy(
                            isSubmitting = false,
                            failure = result
                        )
                    }
                }
            }
        }
    }
}
