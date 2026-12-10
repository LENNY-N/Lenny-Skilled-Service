package org.lenny.project.auth.presentation.phone

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.auth.domain.model.*
import org.lenny.project.auth.domain.repository.AuthRepository
import org.lenny.project.auth.domain.validation.isValidEthiopianPhone
import org.lenny.project.auth.domain.validation.normalizeAndCapEthiopianPhone
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** Shared phone state machine owned by the login or sign-up ViewModel. */
@OptIn(ExperimentalTime::class)
internal class PhoneAuthController(
    private val repository: AuthRepository,
    private val scope: CoroutineScope,
    private val isSignUp: Boolean,
    private val onBusyChanged: (Boolean) -> Unit,
    private val onAuthenticated: (LoginResult.Success) -> Unit,
    private val nowMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
    private val mutableState = MutableStateFlow(PhoneAuthState())
    val state = mutableState.stateIn(scope, SharingStarted.WhileSubscribed(5000), PhoneAuthState())
    private var countdown: Job? = null
    private val effects = Channel<Unit>(Channel.BUFFERED)
    val authenticated = effects.receiveAsFlow()

    fun onEvent(event: PhoneAuthEvent) {
        val current = mutableState.value
        if (current.isLocked) return
        when (event) {
            is PhoneAuthEvent.PhoneChanged -> if (current.challenge == null) {
                mutableState.update { it.copy(phone = normalizeAndCapEthiopianPhone(event.phone), error = null) }
            }
            is PhoneAuthEvent.CodeChanged -> mutableState.update {
                it.copy(code = event.code.filter { digit -> digit in '0'..'9' }.take(6), error = null)
            }
            is PhoneAuthEvent.SendCode -> if (current.challenge == null) requestCode(event.role)
            PhoneAuthEvent.Resend -> {
                refreshDeadlines()
                if (mutableState.value.canResend) requestCode(current.requestedRole)
            }
            PhoneAuthEvent.Verify -> verifyCode()
            PhoneAuthEvent.ChangeNumber -> {
                countdown?.cancel()
                mutableState.value = PhoneAuthState(phone = current.phone)
            }
        }
    }

    private fun requestCode(role: AccountRole?) {
        refreshDeadlines()
        val current = mutableState.value
        if (current.resendSeconds > 0) return
        val error = when {
            !isValidEthiopianPhone(current.phone) -> PhoneAuthError.INVALID_PHONE
            isSignUp && role !in setOf(AccountRole.CUSTOMER, AccountRole.SERVICE_PROVIDER) -> PhoneAuthError.MISSING_ROLE
            else -> null
        }
        if (error != null) {
            mutableState.update { it.copy(error = error) }
            return
        }
        setLoading(true)
        scope.launch {
            try {
                when (val result = repository.requestPhoneCode(current.fullPhoneNumber, isSignUp, if (isSignUp) role else null)) {
                    is PhoneCodeResult.Sent -> {
                        val challenge = result.challenge
                        if (challenge.id.isBlank()) {
                            println(">>> [PhoneAuthController]: Challenge ID is blank!")
                            mutableState.update { it.copy(error = PhoneAuthError.UNEXPECTED) }
                        } else {
                            val adjustedChallenge = if (challenge.expiresAtMillis <= nowMillis()) {
                                println(">>> [PhoneAuthController]: Warning - challenge expiresAtMillis (${challenge.expiresAtMillis}) <= nowMillis (${nowMillis()}). Adjusting for clock skew.")
                                challenge.copy(
                                    expiresAtMillis = nowMillis() + 300_000,
                                    resendAvailableAtMillis = nowMillis() + 60_000
                                )
                            } else {
                                challenge
                            }
                            mutableState.update {
                                it.copy(
                                    challenge = adjustedChallenge,
                                    requestedRole = role,
                                    code = "",
                                    error = null,
                                    retryAtMillis = null,
                                    isChallengeInvalid = false
                                )
                            }
                            startCountdown()
                        }
                    }
                    is PhoneCodeResult.Failed -> {
                        println(">>> [PhoneAuthController]: requestPhoneCode failed with error=${result.error}")
                        mutableState.update { it.copy(error = result.error, retryAtMillis = result.retryAtMillis) }
                        if (result.retryAtMillis != null) startCountdown()
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.update { it.copy(error = PhoneAuthError.UNEXPECTED) }
            } finally {
                setLoading(false)
            }
        }
    }

    private fun verifyCode() {
        refreshDeadlines()
        val current = mutableState.value
        val challenge = current.challenge ?: return
        if (current.isExpired || current.code.length != 6) {
            mutableState.update { it.copy(error = if (current.isExpired) PhoneAuthError.EXPIRED_CODE else PhoneAuthError.INVALID_CODE) }
            return
        }
        setLoading(true)
        scope.launch {
            try {
                when (val verification = repository.verifyPhoneCode(challenge.id, current.code)) {
                    is PhoneVerificationResult.Verified -> {
                        val authResult = if (isSignUp) {
                            val role = current.requestedRole ?: AccountRole.CUSTOMER
                            repository.registerWithVerifiedPhone(verification.verificationToken, role)
                        } else {
                            repository.loginWithVerifiedPhone(verification.verificationToken)
                        }

                        when (authResult) {
                            is LoginResult.Success -> {
                                if (authResult.user.status != AccountStatus.ACTIVE) {
                                    mutableState.update { it.copy(error = PhoneAuthError.ACCOUNT_RESTRICTED, code = "") }
                                } else {
                                    countdown?.cancel()
                                    mutableState.update { it.copy(code = "", isAuthenticated = true) }
                                    onAuthenticated(authResult)
                                    effects.send(Unit)
                                }
                            }
                            is LoginResult.Failure -> {
                                val error = when (authResult) {
                                    LoginResult.Failure.CONTACT_ALREADY_REGISTERED -> PhoneAuthError.CONTACT_ALREADY_REGISTERED
                                    LoginResult.Failure.INVALID_CREDENTIALS -> if (isSignUp) PhoneAuthError.UNEXPECTED else PhoneAuthError.ACCOUNT_NOT_FOUND
                                    LoginResult.Failure.NETWORK_FAILURE -> PhoneAuthError.NETWORK
                                    else -> PhoneAuthError.UNEXPECTED
                                }
                                mutableState.update { it.copy(error = error, code = "") }
                            }
                        }
                    }
                    is PhoneVerificationResult.Failed -> {
                        if (verification.error == PhoneAuthError.UNAVAILABLE) {
                            when (val auth = repository.authenticateWithPhone(challenge.id, current.code)) {
                                is PhoneAuthenticationResult.Authenticated -> {
                                    if (auth.result.user.status != AccountStatus.ACTIVE) {
                                        mutableState.update { it.copy(error = PhoneAuthError.ACCOUNT_RESTRICTED, code = "") }
                                    } else {
                                        countdown?.cancel()
                                        mutableState.update { it.copy(code = "", isAuthenticated = true) }
                                        onAuthenticated(auth.result)
                                        effects.send(Unit)
                                    }
                                }
                                is PhoneAuthenticationResult.Failed -> {
                                    mutableState.update {
                                        it.copy(
                                            error = auth.error,
                                            code = "",
                                            isChallengeInvalid = auth.error == PhoneAuthError.EXPIRED_CODE || auth.error == PhoneAuthError.TOO_MANY_ATTEMPTS
                                        )
                                    }
                                    refreshDeadlines()
                                }
                            }
                        } else {
                            mutableState.update {
                                it.copy(
                                    error = verification.error,
                                    code = "",
                                    isChallengeInvalid = verification.error == PhoneAuthError.EXPIRED_CODE || verification.error == PhoneAuthError.TOO_MANY_ATTEMPTS
                                )
                            }
                            refreshDeadlines()
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.update { it.copy(error = PhoneAuthError.UNEXPECTED, code = "") }
            } finally {
                setLoading(false)
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        mutableState.update { it.copy(isLoading = loading, error = if (loading) null else it.error) }
        onBusyChanged(loading || mutableState.value.isAuthenticated)
    }

    private fun startCountdown() {
        countdown?.cancel()
        refreshDeadlines()
        countdown = scope.launch {
            while (true) {
                refreshDeadlines()
                val current = mutableState.value
                if ((current.challenge == null || current.isExpired) && current.resendSeconds == 0) break
                delay(1000)
            }
        }
    }

    private fun refreshDeadlines() {
        val current = mutableState.value
        val challenge = current.challenge
        val now = nowMillis()
        mutableState.update {
            it.copy(
                resendSeconds = ((maxOf(challenge?.resendAvailableAtMillis ?: 0, current.retryAtMillis ?: 0) - now).coerceAtLeast(0) / 1000.0)
                    .let { seconds -> kotlin.math.ceil(seconds).toInt() },
                isExpired = it.isChallengeInvalid || (challenge != null && now >= challenge.expiresAtMillis)
            )
        }
    }
}
