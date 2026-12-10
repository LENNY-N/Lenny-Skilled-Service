package org.lenny.project.auth

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.lenny.project.auth.domain.model.*
import org.lenny.project.auth.domain.repository.AuthRepository
import org.lenny.project.auth.domain.validation.isValidEthiopianPhone
import org.lenny.project.auth.domain.validation.normalizeAndCapEthiopianPhone
import org.lenny.project.auth.domain.validation.normalizeEthiopianPhone
import org.lenny.project.auth.presentation.login.LoginViewModel
import org.lenny.project.auth.presentation.phone.*
import org.lenny.project.auth.presentation.signup.SignUpViewModel
import kotlin.test.*

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PhoneAuthTest {
    @Test fun normalizesPastedMobileNumbersWithoutTruncatingInvalidInput() {
        for (input in listOf("912345678", "0912345678", "+251 912 345 678", "00251-912-345-678")) {
            assertEquals("912345678", normalizeEthiopianPhone(input))
            assertTrue(isValidEthiopianPhone(normalizeEthiopianPhone(input)))
        }
        assertTrue(isValidEthiopianPhone(normalizeEthiopianPhone("0712345678")))
        for (input in listOf("812345678", "91234567", "9123456789", "+254912345678", "٩١٢٣٤٥٦٧٨")) {
            assertFalse(isValidEthiopianPhone(normalizeEthiopianPhone(input)))
        }
    }

    @Test fun capsNormalizedPhoneInputAtNineLocalDigits() = runTest {
        assertEquals("912345678", normalizeAndCapEthiopianPhone("+251 912 345 67899"))
        assertEquals("712345678", normalizeAndCapEthiopianPhone("07123456789"))
        val controller = controller(PhoneRepository(), true)
        controller.onEvent(PhoneAuthEvent.PhoneChanged("091234567899"))
        runCurrent()
        assertEquals("912345678", controller.state.value.phone)
    }

    @Test fun signupPreservesBothRolesAndLoginOmitsRequestedRole() = runTest {
        for (role in listOf(AccountRole.CUSTOMER, AccountRole.SERVICE_PROVIDER)) {
            val repository = PhoneRepository()
            val controller = controller(repository, true)
            controller.onEvent(PhoneAuthEvent.PhoneChanged("0912345678"))
            controller.onEvent(PhoneAuthEvent.SendCode(role))
            runCurrent()
            assertEquals(Triple("+251912345678", true, role), repository.requests.single())
            assertNotNull(controller.state.value.challenge)
        }
        val repository = PhoneRepository()
        val controller = controller(repository, false)
        controller.onEvent(PhoneAuthEvent.PhoneChanged("712345678"))
        controller.onEvent(PhoneAuthEvent.SendCode(AccountRole.SERVICE_PROVIDER))
        runCurrent()
        assertEquals(Triple("+251712345678", false, null), repository.requests.single())
    }

    @Test fun missingRoleAndInvalidPhoneNeverReachRepository() = runTest {
        val repository = PhoneRepository()
        val controller = controller(repository, true)
        controller.onEvent(PhoneAuthEvent.SendCode(AccountRole.CUSTOMER))
        runCurrent()
        assertEquals(PhoneAuthError.INVALID_PHONE, controller.state.value.error)
        controller.onEvent(PhoneAuthEvent.PhoneChanged("912345678"))
        controller.onEvent(PhoneAuthEvent.SendCode())
        runCurrent()
        assertEquals(PhoneAuthError.MISSING_ROLE, controller.state.value.error)
        controller.onEvent(PhoneAuthEvent.SendCode(AccountRole.ADMIN))
        runCurrent()
        assertEquals(PhoneAuthError.MISSING_ROLE, controller.state.value.error)
        assertTrue(repository.requests.isEmpty())
    }

    @Test fun failedDeliveryStaysOnPhoneEntryAndDoesNotEmitSuccess() = runTest {
        val repository = PhoneRepository().apply { requestResult = PhoneCodeResult.Failed(PhoneAuthError.UNAVAILABLE) }
        var successes = 0
        val controller = controller(repository, false) { successes++ }
        controller.onEvent(PhoneAuthEvent.PhoneChanged("912345678"))
        controller.onEvent(PhoneAuthEvent.SendCode())
        runCurrent()
        assertNull(controller.state.value.challenge)
        assertEquals(PhoneAuthError.UNAVAILABLE, controller.state.value.error)
        assertFalse(controller.state.value.isLoading)
        assertEquals(0, successes)
    }

    @Test fun serverDeadlinesControlResendAndExpiryAcrossElapsedTime() = runTest {
        val repository = PhoneRepository()
        val controller = controller(repository, false)
        controller.onEvent(PhoneAuthEvent.PhoneChanged("912345678"))
        controller.onEvent(PhoneAuthEvent.SendCode())
        runCurrent()
        assertEquals(45, controller.state.value.resendSeconds)
        controller.onEvent(PhoneAuthEvent.Resend)
        runCurrent()
        assertEquals(1, repository.requests.size)
        advanceTimeBy(46_000)
        runCurrent()
        assertTrue(controller.state.value.canResend)
        repository.requestResult = PhoneCodeResult.Failed(PhoneAuthError.NETWORK)
        controller.onEvent(PhoneAuthEvent.Resend)
        runCurrent()
        assertEquals("challenge", controller.state.value.challenge?.id)
        assertEquals(0, controller.state.value.resendSeconds)
        assertEquals(PhoneAuthError.NETWORK, controller.state.value.error)
        advanceTimeBy(255_000)
        runCurrent()
        controller.onEvent(PhoneAuthEvent.CodeChanged("123456"))
        controller.onEvent(PhoneAuthEvent.Verify)
        runCurrent()
        assertEquals(PhoneAuthError.EXPIRED_CODE, controller.state.value.error)
        assertEquals(0, repository.verifications)
    }

    @Test fun rateLimitCooldownAlsoAppliesBeforeFirstChallenge() = runTest {
        val repository = PhoneRepository().apply {
            requestResult = PhoneCodeResult.Failed(PhoneAuthError.TOO_MANY_ATTEMPTS, retryAtMillis = 12_000)
        }
        val controller = controller(repository, false)
        controller.onEvent(PhoneAuthEvent.PhoneChanged("912345678"))
        controller.onEvent(PhoneAuthEvent.SendCode())
        runCurrent()
        assertEquals(12, controller.state.value.resendSeconds)
        controller.onEvent(PhoneAuthEvent.SendCode())
        runCurrent()
        assertEquals(1, repository.requests.size)
        advanceTimeBy(12_001)
        runCurrent()
        assertEquals(0, controller.state.value.resendSeconds)
    }

    @Test fun successfulVerificationIsSingleUseAndClearsCode() = runTest {
        val repository = PhoneRepository().apply { verifyResult = PhoneAuthenticationResult.Authenticated(success()) }
        var callbacks = 0
        var effects = 0
        val controller = controller(repository, false) { callbacks++ }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.authenticated.collect { effects++ }
        }
        controller.onEvent(PhoneAuthEvent.PhoneChanged("912345678"))
        controller.onEvent(PhoneAuthEvent.SendCode())
        runCurrent()
        controller.onEvent(PhoneAuthEvent.CodeChanged("123"))
        controller.onEvent(PhoneAuthEvent.Verify)
        runCurrent()
        assertEquals(PhoneAuthError.INVALID_CODE, controller.state.value.error)
        assertEquals(0, repository.verifications)
        controller.onEvent(PhoneAuthEvent.CodeChanged("123456"))
        controller.onEvent(PhoneAuthEvent.Verify)
        controller.onEvent(PhoneAuthEvent.Verify)
        runCurrent()
        assertEquals(1, repository.verifications)
        assertEquals(1, callbacks)
        assertEquals(1, effects)
        assertEquals("", controller.state.value.code)
        assertTrue(controller.state.value.isAuthenticated)
        controller.onEvent(PhoneAuthEvent.Verify)
        runCurrent()
        assertEquals(1, repository.verifications)
    }

    @Test fun failedOrRestrictedVerificationCannotNavigateAndNumberChangeDropsChallenge() = runTest {
        for (result in listOf(
            PhoneAuthenticationResult.Failed(PhoneAuthError.TOO_MANY_ATTEMPTS),
            PhoneAuthenticationResult.Authenticated(success(AccountStatus.SUSPENDED))
        )) {
            val repository = PhoneRepository().apply { verifyResult = result }
            var callbacks = 0
            val controller = controller(repository, false) { callbacks++ }
            controller.onEvent(PhoneAuthEvent.PhoneChanged("912345678"))
            controller.onEvent(PhoneAuthEvent.SendCode())
            runCurrent()
            controller.onEvent(PhoneAuthEvent.CodeChanged("123456"))
            controller.onEvent(PhoneAuthEvent.Verify)
            runCurrent()
            assertEquals(0, callbacks)
            assertFalse(controller.state.value.isAuthenticated)
            assertEquals("", controller.state.value.code)
            controller.onEvent(PhoneAuthEvent.ChangeNumber)
            runCurrent()
            assertNull(controller.state.value.challenge)
            assertEquals("912345678", controller.state.value.phone)
        }
    }

    @Test fun bothViewModelsLockOtherAuthAndSuppressDuplicatePhoneRequests() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = PhoneRepository().apply { requestDelay = 1000 }
            val login = LoginViewModel(repository)
            val signup = SignUpViewModel(repository)
            try {
                login.onPhoneEvent(PhoneAuthEvent.PhoneChanged("912345678"))
                login.onPhoneEvent(PhoneAuthEvent.SendCode())
                login.onPhoneEvent(PhoneAuthEvent.SendCode())
                assertTrue(login.state.value.isPhoneAuthRunning)
                assertFalse(login.beginGoogleSignIn())
                signup.onPhoneEvent(PhoneAuthEvent.PhoneChanged("712345678"))
                signup.onPhoneEvent(PhoneAuthEvent.SendCode(AccountRole.SERVICE_PROVIDER))
                signup.onPhoneEvent(PhoneAuthEvent.SendCode(AccountRole.CUSTOMER))
                assertTrue(signup.state.value.isPhoneAuthRunning)
                assertFalse(signup.beginGoogleSignIn())
                runCurrent()
                assertEquals(2, repository.requests.size)
                advanceTimeBy(1001)
                runCurrent()
                assertFalse(login.state.value.isPhoneAuthRunning)
                assertFalse(signup.state.value.isPhoneAuthRunning)
            } finally {
                login.viewModelScope.cancel()
                signup.viewModelScope.cancel()
            }
        } finally { Dispatchers.resetMain() }
    }

    @Test fun cancellationAndUnexpectedFailuresUnlockPhoneEntry() = runTest {
        for (error in listOf(CancellationException(), IllegalStateException())) {
            val repository = PhoneRepository().apply { requestException = error }
            val controller = controller(repository, false)
            controller.onEvent(PhoneAuthEvent.PhoneChanged("912345678"))
            controller.onEvent(PhoneAuthEvent.SendCode())
            runCurrent()
            assertFalse(controller.state.value.isLoading)
            assertNull(controller.state.value.challenge)
            if (error !is CancellationException) assertEquals(PhoneAuthError.UNEXPECTED, controller.state.value.error)
        }
    }

    @Test fun deployedRepositoryContractDefaultsToUnavailable() = runTest {
        val repository: AuthRepository = object : BasePhoneRepository() {}
        assertEquals(PhoneCodeResult.Failed(PhoneAuthError.UNAVAILABLE), repository.requestPhoneCode("+251912345678", true, AccountRole.CUSTOMER))
        assertEquals(PhoneAuthenticationResult.Failed(PhoneAuthError.UNAVAILABLE), repository.authenticateWithPhone("challenge", "123456"))
        assertEquals(PhoneVerificationResult.Failed(PhoneAuthError.UNAVAILABLE), repository.verifyPhoneCode("challenge", "123456"))
        assertEquals(LoginResult.Failure.UNEXPECTED_ERROR, repository.registerWithVerifiedPhone("token", AccountRole.CUSTOMER))
        assertEquals(LoginResult.Failure.UNEXPECTED_ERROR, repository.loginWithVerifiedPhone("token"))
    }

    @Test fun twoStepCustomerRegistrationPassesTokenAndRole() = runTest {
        val repository = PhoneRepository().apply {
            verifyPhoneCodeResult = PhoneVerificationResult.Verified("test-verification-token")
        }
        var successCalled = 0
        val controller = controller(repository, true) { successCalled++ }
        controller.onEvent(PhoneAuthEvent.PhoneChanged("912345678"))
        controller.onEvent(PhoneAuthEvent.SendCode(AccountRole.CUSTOMER))
        runCurrent()
        controller.onEvent(PhoneAuthEvent.CodeChanged("123456"))
        controller.onEvent(PhoneAuthEvent.Verify)
        runCurrent()
        assertEquals(1, successCalled)
        assertEquals(listOf("test-verification-token" to AccountRole.CUSTOMER), repository.registerCalls)
        assertTrue(controller.state.value.isAuthenticated)
    }

    @Test fun twoStepProviderRegistrationPassesTokenAndRole() = runTest {
        val repository = PhoneRepository().apply {
            verifyPhoneCodeResult = PhoneVerificationResult.Verified("provider-token")
        }
        var successCalled = 0
        val controller = controller(repository, true) { successCalled++ }
        controller.onEvent(PhoneAuthEvent.PhoneChanged("912345678"))
        controller.onEvent(PhoneAuthEvent.SendCode(AccountRole.SERVICE_PROVIDER))
        runCurrent()
        controller.onEvent(PhoneAuthEvent.CodeChanged("654321"))
        controller.onEvent(PhoneAuthEvent.Verify)
        runCurrent()
        assertEquals(1, successCalled)
        assertEquals(listOf("provider-token" to AccountRole.SERVICE_PROVIDER), repository.registerCalls)
        assertTrue(controller.state.value.isAuthenticated)
    }

    @Test fun twoStepPhoneLoginPassesTokenToPhoneLoginEndpoint() = runTest {
        val repository = PhoneRepository().apply {
            verifyPhoneCodeResult = PhoneVerificationResult.Verified("login-token")
        }
        var successCalled = 0
        val controller = controller(repository, false) { successCalled++ }
        controller.onEvent(PhoneAuthEvent.PhoneChanged("712345678"))
        controller.onEvent(PhoneAuthEvent.SendCode())
        runCurrent()
        controller.onEvent(PhoneAuthEvent.CodeChanged("123456"))
        controller.onEvent(PhoneAuthEvent.Verify)
        runCurrent()
        assertEquals(1, successCalled)
        assertEquals(listOf("login-token"), repository.loginCalls)
        assertTrue(controller.state.value.isAuthenticated)
    }

    @Test fun alreadyRegisteredPhoneReturnsConflictOnRegistration() = runTest {
        val repository = PhoneRepository().apply {
            verifyPhoneCodeResult = PhoneVerificationResult.Verified("conflict-token")
            registerResult = LoginResult.Failure.CONTACT_ALREADY_REGISTERED
        }
        var successCalled = 0
        val controller = controller(repository, true) { successCalled++ }
        controller.onEvent(PhoneAuthEvent.PhoneChanged("912345678"))
        controller.onEvent(PhoneAuthEvent.SendCode(AccountRole.CUSTOMER))
        runCurrent()
        controller.onEvent(PhoneAuthEvent.CodeChanged("123456"))
        controller.onEvent(PhoneAuthEvent.Verify)
        runCurrent()
        assertEquals(0, successCalled)
        assertEquals(PhoneAuthError.CONTACT_ALREADY_REGISTERED, controller.state.value.error)
        assertFalse(controller.state.value.isAuthenticated)
    }

    private fun TestScope.controller(
        repository: AuthRepository,
        isSignUp: Boolean,
        onSuccess: (LoginResult.Success) -> Unit = {}
    ): PhoneAuthController = PhoneAuthController(
        repository, backgroundScope, isSignUp, {}, onSuccess, nowMillis = { testScheduler.currentTime }
    ).also { controller ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect() }
    }
}

private abstract class BasePhoneRepository : AuthRepository {
    override suspend fun signUpCustomer(email: String, password: String): SignUpResult = error("Unexpected email sign-up")
    override suspend fun signUpServiceProvider(email: String, password: String): SignUpResult = error("Unexpected email sign-up")
    override suspend fun login(email: String, password: String): LoginResult = error("Unexpected email login")
    override suspend fun loginWithGoogle(idToken: String, requestedRole: AccountRole?): LoginResult = error("Unexpected Google login")
    override suspend fun restoreSession(): User? = null
    override suspend fun requestPhoneCode(phone: String, isSignUp: Boolean, requestedRole: AccountRole?): PhoneCodeResult = error("Unexpected requestPhoneCode")
    override suspend fun verifyPhoneCode(challengeId: String, code: String): PhoneVerificationResult = error("Unexpected verifyPhoneCode")
    override suspend fun registerWithVerifiedPhone(verificationToken: String, role: AccountRole): LoginResult = error("Unexpected registerWithVerifiedPhone")
    override suspend fun loginWithVerifiedPhone(verificationToken: String): LoginResult = error("Unexpected loginWithVerifiedPhone")
    override suspend fun authenticateWithPhone(challengeId: String, code: String): PhoneAuthenticationResult = error("Unexpected authenticateWithPhone")
}

private class PhoneRepository : BasePhoneRepository() {
    val requests = mutableListOf<Triple<String, Boolean, AccountRole?>>()
    var verifications = 0
    var requestDelay = 0L
    var requestException: Exception? = null
    var requestResult: PhoneCodeResult = PhoneCodeResult.Sent(PhoneAuthChallenge("challenge", 300_000, 45_000))
    var verifyResult: PhoneAuthenticationResult = PhoneAuthenticationResult.Failed(PhoneAuthError.INVALID_CODE)
    var verifyPhoneCodeResult: PhoneVerificationResult? = null
    var registerResult: LoginResult = success()
    var loginResult: LoginResult = success()
    val registerCalls = mutableListOf<Pair<String, AccountRole>>()
    val loginCalls = mutableListOf<String>()

    override suspend fun requestPhoneCode(phone: String, isSignUp: Boolean, requestedRole: AccountRole?): PhoneCodeResult {
        requests += Triple(phone, isSignUp, requestedRole)
        delay(requestDelay)
        requestException?.let { throw it }
        return requestResult
    }
    override suspend fun authenticateWithPhone(challengeId: String, code: String): PhoneAuthenticationResult {
        assertEquals("challenge", challengeId)
        assertEquals("123456", code)
        verifications++
        return verifyResult
    }
    override suspend fun verifyPhoneCode(challengeId: String, code: String): PhoneVerificationResult {
        return verifyPhoneCodeResult ?: error("Unexpected verifyPhoneCode")
    }
    override suspend fun registerWithVerifiedPhone(verificationToken: String, role: AccountRole): LoginResult {
        registerCalls += verificationToken to role
        return registerResult
    }
    override suspend fun loginWithVerifiedPhone(verificationToken: String): LoginResult {
        loginCalls += verificationToken
        return loginResult
    }
}

private fun success(status: AccountStatus = AccountStatus.ACTIVE) = LoginResult.Success(
    User("phone-user", null, status, setOf(AccountRole.CUSTOMER), phone = "+251912345678"),
    AuthSession("Bearer", "test-access", "2030-01-01T00:00:00Z", "test-refresh", "2031-01-01T00:00:00Z")
)
