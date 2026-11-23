package org.lenny.project.auth.presentation.signup

import org.lenny.project.auth.presentation.phone.PhoneAuthController
import org.lenny.project.auth.presentation.phone.PhoneAuthEvent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.auth.UserRole
import org.lenny.project.auth.domain.model.SignUpResult
import org.lenny.project.auth.domain.repository.AuthRepository
import org.lenny.project.auth.domain.model.LoginResult
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.ContactVerification
import org.lenny.project.auth.domain.model.EmailVerificationError
import org.lenny.project.auth.domain.model.EmailVerificationResult
import org.lenny.project.auth.presentation.google.GoogleSignInError
import org.lenny.project.auth.presentation.google.GoogleSignInEvent
import org.lenny.project.auth.presentation.verification.VerifyEmailOperation
import org.lenny.project.auth.presentation.verification.VerifyEmailUiEvent
import org.lenny.project.auth.presentation.verification.VerifyEmailUiState

private const val EMAIL_RESEND_COOLDOWN_SECONDS = 45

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
    private var pendingEmailRegistration: SignUpResult.Success? = null
    private var confirmedEmailVerification: ContactVerification? = null
    private var resendCountdown: Job? = null
    private val emailCompletionChannel = Channel<Unit>(Channel.BUFFERED)
    val emailVerificationCompleted = emailCompletionChannel.receiveAsFlow()

    private val phoneAuth = PhoneAuthController(
        repository = authRepository,
        scope = viewModelScope,
        isSignUp = true,
        onBusyChanged = { busy -> _state.update { it.copy(isPhoneAuthRunning = busy) } },
        onAuthenticated = { result ->
            _state.update {
                it.copy(
                    password = "",
                    confirmPassword = "",
                    failure = null,
                    navigation = SignUpNavigation.Registered(
                        SignUpResult.Success(
                            user = result.user,
                            session = result.session
                        )
                    )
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

            if (result is SignUpResult.Success) {
                pendingEmailRegistration = result
                confirmedEmailVerification = null
            }
            _state.update { current ->
                when (result) {
                    is SignUpResult.Success -> current.copy(
                        isSubmitting = false,
                        password = "",
                        confirmPassword = "",
                        navigation = SignUpNavigation.Registered(result),
                        emailVerification = VerifyEmailUiState(
                            email = result.user.email?.takeIf(String::isNotBlank) ?: form.email,
                            secondsRemaining = EMAIL_RESEND_COOLDOWN_SECONDS
                        )
                    )

                    is SignUpResult.Failure -> current.copy(
                        isSubmitting = false,
                        failure = result
                    )
                }
            }
            if (result is SignUpResult.Success) startResendCountdown(EMAIL_RESEND_COOLDOWN_SECONDS)
        }
    }

    fun onEmailVerificationEvent(event: VerifyEmailUiEvent) {
        val verification = state.value.emailVerification ?: return
        if (verification.isLoading) return
        when (event) {
            is VerifyEmailUiEvent.CodeChanged -> if (!verification.showSuccessDialog) {
                updateEmailVerification { it.copy(code = event.code.filter { digit -> digit in '0'..'9' }.take(6), error = null) }
            }
            VerifyEmailUiEvent.Verify -> if (verification.canVerify) verifyEmail(verification)
            VerifyEmailUiEvent.ResendCode -> if (verification.canResend) resendEmail(verification.email)
            VerifyEmailUiEvent.Continue -> if (verification.showSuccessDialog) saveVerifiedEmailSession(verification.email)
            VerifyEmailUiEvent.Cancel -> if (!verification.showSuccessDialog) {
                resendCountdown?.cancel()
                pendingEmailRegistration = null
                confirmedEmailVerification = null
                _state.update { it.copy(emailVerification = null) }
            }
        }
    }

    private fun verifyEmail(verification: VerifyEmailUiState) {
        updateEmailVerification { it.copy(operation = VerifyEmailOperation.VERIFYING, error = null, codeRequested = false) }
        viewModelScope.launch {
            when (val result = authRepository.verifyEmailCode(verification.email, verification.code)) {
                is EmailVerificationResult.Success -> {
                    if (result.value.emailVerified) {
                        confirmedEmailVerification = result.value
                        resendCountdown?.cancel()
                        updateEmailVerification { it.copy(code = "", operation = null, showSuccessDialog = true) }
                    } else showEmailVerificationFailure(EmailVerificationResult.Failure(EmailVerificationError.INVALID_CODE))
                }
                is EmailVerificationResult.Failure -> showEmailVerificationFailure(result)
            }
        }
    }

    private fun resendEmail(email: String) {
        updateEmailVerification { it.copy(operation = VerifyEmailOperation.RESENDING, error = null, codeRequested = false) }
        viewModelScope.launch {
            when (val result = authRepository.resendEmailCode(email)) {
                is EmailVerificationResult.Success -> {
                    startResendCountdown(EMAIL_RESEND_COOLDOWN_SECONDS)
                    updateEmailVerification { it.copy(code = "", operation = null, codeRequested = true) }
                }
                is EmailVerificationResult.Failure -> showEmailVerificationFailure(result)
            }
        }
    }

    private fun saveVerifiedEmailSession(email: String) {
        val registration = pendingEmailRegistration ?: return
        val verification = confirmedEmailVerification ?: return
        updateEmailVerification { it.copy(operation = VerifyEmailOperation.SAVING_SESSION, sessionSaveFailed = false) }
        viewModelScope.launch {
            try {
                authRepository.saveVerifiedSession(
                    registration.user.copy(email = email, contactVerification = verification),
                    registration.session
                )
                pendingEmailRegistration = null
                confirmedEmailVerification = null
                emailCompletionChannel.send(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                updateEmailVerification { it.copy(operation = null, sessionSaveFailed = true) }
            }
        }
    }

    private fun showEmailVerificationFailure(failure: EmailVerificationResult.Failure) {
        if (failure.error == EmailVerificationError.RATE_LIMITED) {
            val remaining = state.value.emailVerification?.secondsRemaining ?: 0
            startResendCountdown(maxOf(remaining, failure.retryAfterSeconds ?: EMAIL_RESEND_COOLDOWN_SECONDS))
        }
        updateEmailVerification {
            it.copy(
                operation = null,
                error = failure.error,
                verificationRateLimited = it.operation == VerifyEmailOperation.VERIFYING &&
                    failure.error == EmailVerificationError.RATE_LIMITED
            )
        }
    }

    private fun startResendCountdown(seconds: Int) {
        resendCountdown?.cancel()
        updateEmailVerification { it.copy(secondsRemaining = seconds) }
        resendCountdown = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                delay(1000)
                remaining--
                updateEmailVerification { it.copy(secondsRemaining = remaining) }
            }
        }
    }

    private fun updateEmailVerification(edit: (VerifyEmailUiState) -> VerifyEmailUiState) {
        _state.update { current -> current.copy(emailVerification = current.emailVerification?.let(edit)) }
    }
}

