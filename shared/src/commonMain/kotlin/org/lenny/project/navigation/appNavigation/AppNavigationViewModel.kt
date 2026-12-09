
package org.lenny.project.navigation.appNavigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.ktor.client.call.body
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.lenny.project.auth.core.preferences.AppPreferences
import org.lenny.project.auth.core.preferences.AppPreferencesSnapshot
import org.lenny.project.auth.core.preferences.CustomerSetupPreferences
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.core.session.SessionState
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.data.dto.UserDto
import org.lenny.project.auth.data.remote.toDomain
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.User
import org.lenny.project.auth.domain.repository.AuthRepository
import org.lenny.project.navigation.session.resolveActiveRole
import org.lenny.project.setup.data.repository.CustomerSetupRepository
import org.lenny.project.setup.domain.repository.ProviderSetupRepository
import org.lenny.project.setup.data.dto.ProviderOnboardingStatusResponse

@OptIn(ExperimentalCoroutinesApi::class)
class AppNavigationViewModel(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager,
    private val appPreferences: AppPreferences,
    private val customerSetupRepository: CustomerSetupRepository,
    private val service: Service,
    private val customerSetupPreferences: CustomerSetupPreferences,
    private val providerSetupRepository: ProviderSetupRepository
) : ViewModel() {

    private val _uiState =
        MutableStateFlow<AppNavigationUiState>(
            AppNavigationUiState.Loading
        )

    val uiState = _uiState.asStateFlow()

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Loading)
    val sessionState = _sessionState.asStateFlow()

    private var navigationJob: Job? = null
    private var sessionObservation: Job? = null
    private var logoutJob: Job? = null
    private var hasAuthenticatedSession = false
    private var pendingStartInLogin = false

    init {
        observeSession()
    }

    private fun observeSession() {
        sessionObservation?.cancel()
        _uiState.value = AppNavigationUiState.Loading
        sessionObservation = viewModelScope.launch {
            sessionManager.sessionState
                .onEach {
                    _sessionState.value = it
                    if (it is SessionState.Authenticated) hasAuthenticatedSession = true
                }
                .distinctUntilChangedBy { state ->
                    when (state) {
                        is SessionState.Authenticated -> listOf(state.user.id, state.user.roles,
                            state.user.marketplaceMode, state.user.canSwitchMarketplaceMode)
                        else -> state
                    }
                }
                .flatMapLatest { state ->
                    when (state) {
                        SessionState.Loading -> flowOf(AppNavigationUiState.Loading)
                        SessionState.Unauthenticated -> {
                            navigationJob?.cancel()
                            appPreferences.observeAccount(null).map { snapshot ->
                                AppNavigationUiState.Unauthenticated(
                                    showOnboarding = !hasAuthenticatedSession && !snapshot.onboardingSeen,
                                    startInLogin = pendingStartInLogin
                                )
                            }
                        }
                        is SessionState.Authenticated -> {
                            navigationJob?.cancel()
                            val restored = authRepository.restoreSession()
                            if (restored == null) {
                                appPreferences.observeAccount(null).map { snapshot ->
                                    AppNavigationUiState.Unauthenticated(
                                        showOnboarding = !hasAuthenticatedSession && !snapshot.onboardingSeen,
                                        startInLogin = pendingStartInLogin
                                    )
                                }
                            } else {
                                pendingStartInLogin = false
                                val refreshed = refreshSetupStatus(restored)
                                combine(
                                    appPreferences.observeAccount(refreshed.id),
                                    customerSetupPreferences.observeIdUploadPending(refreshed.id)
                                ) { snapshot, idUploadPending ->
                                    buildAuthenticatedState(refreshed, snapshot, idUploadPending)
                                }
                            }
                        }
                    }
                }
                .distinctUntilChanged()
                .catch { exception ->
                    if (exception is CancellationException) throw exception
                    println(">>> [APP NAV: OBSERVE_SESSION ERROR] ${exception::class.simpleName}: ${exception.message}")
                    exception.printStackTrace()
                    navigationJob?.cancel()
                    _uiState.value = AppNavigationUiState.Error("Unable to restore your session. Please retry.")
                }
                .collect { next ->
                    if (_uiState.value != AppNavigationUiState.LoggingOut || next is AppNavigationUiState.Unauthenticated) {
                        _uiState.value = next
                    }
                }
        }
    }

    private suspend fun resolveCustomerDestination(
        user: User,
        setupComplete: Boolean,
        idUploadPending: Boolean
    ): HomeStartDestination {
        // Combined preference flows may briefly deliver the old flag after it was
        // cleared. Re-read persistence before reconciling that stale emission again.
        if (idUploadPending && !customerSetupPreferences.isCustomerIdUploadPending(user.id)) {
            return if (appPreferences.isSetupComplete(user.id, AccountRole.CUSTOMER)) HomeStartDestination.CUSTOMER_HOME
            else HomeStartDestination.CUSTOMER_PROFILE_SETUP
        }
        if (!idUploadPending) {
            return if (setupComplete) HomeStartDestination.CUSTOMER_HOME
            else HomeStartDestination.CUSTOMER_PROFILE_SETUP
        }

        // Profile readiness alone cannot finish onboarding. Only an already verified,
        // completed account can prove that this device's upload flag is stale.
        val status = withTimeoutOrNull(10_000L) { customerSetupRepository.getOnboarding() }
            ?: error("Setup check timed out")
        if (status.setupComplete &&
            status.verificationStatus?.uppercase() in setOf("APPROVED", "VERIFIED") &&
            sessionManager.currentUser.value?.id == user.id
        ) {
            appPreferences.setSetupComplete(user.id, AccountRole.CUSTOMER, true)
            customerSetupPreferences.setCustomerIdUploadPending(user.id, false)
            return HomeStartDestination.CUSTOMER_HOME
        }
        return HomeStartDestination.CUSTOMER_ID_UPLOAD
    }

    private suspend fun refreshAccountMetadata(user: User): User {
        if (user.canSwitchMarketplaceMode != null) return user
        val expected = sessionManager.snapshot() ?: error("No authenticated session")
        val response = withTimeoutOrNull(10_000L) { service.getMe() }
            ?: error("Account check timed out")
        check(response.status.isSuccess())
        val account = response.body<UserDto>().toDomain()
        val updated = account.copy(fullName = account.fullName ?: user.fullName,
            profilePhotoUrl = account.profilePhotoUrl ?: user.profilePhotoUrl,
            profilePhotoBytes = account.profilePhotoBytes ?: user.profilePhotoBytes)
        check(updated.id == user.id && updated.status == org.lenny.project.auth.domain.model.AccountStatus.ACTIVE)
        val current = sessionManager.snapshot() ?: error("Session changed during account refresh")
        check(current.revision == expected.revision && current.user.id == expected.user.id)
        check(sessionManager.replaceIfCurrent(current, updated, current.session))
        return updated
    }

    private suspend fun refreshSetupStatus(restoredUser: User): User {
        val user = refreshAccountMetadata(restoredUser)
        val role = user.resolveActiveRole(appPreferences.getSelectedRole(user.id)) ?: error("No supported account role")
        val complete = withTimeoutOrNull(10_000L) {
                when (role) {
                    AccountRole.CUSTOMER -> {
                        val onboarding = customerSetupRepository.getOnboarding()
                        val onlyMissingDobOrGender = !onboarding.setupComplete &&
                            onboarding.fullNameProvided &&
                            onboarding.serviceAreaSelected &&
                            onboarding.preferredLanguageSelected &&
                            onboarding.requiredContactVerified &&
                            (!onboarding.dateOfBirthProvided || !onboarding.genderProvided)
                        onboarding.setupComplete || onlyMissingDobOrGender
                    }
                    AccountRole.SERVICE_PROVIDER -> {
                        val response = service.getProviderOnboarding()
                        check(response.status.isSuccess())
                        val onboarding = response.body<ProviderOnboardingStatusResponse>()
                        val req = onboarding.requirements
                        val onlyMissingDobOrGender = !onboarding.setupComplete &&
                            req != null &&
                            req.fullNameProvided &&
                            req.professionalProfileProvided &&
                            req.requiredContactVerified &&
                            (!req.dateOfBirthProvided || !req.genderProvided)
                        onboarding.setupComplete || onlyMissingDobOrGender
                    }
                    else -> error("Unsupported account role")
                }
        } ?: error("Setup check timed out")
        if (sessionManager.currentUser.value?.id != user.id) return user
        appPreferences.setSetupComplete(user.id, role, complete)
        if (complete) {
            when (role) {
                AccountRole.CUSTOMER -> customerSetupPreferences.setCustomerIdUploadPending(user.id, false)
                AccountRole.SERVICE_PROVIDER -> appPreferences.clearProviderSetupStep(user.id)
                else -> Unit
            }
        }
        return user
    }

    private suspend fun buildAuthenticatedState(
        user: User,
        snapshot: AppPreferencesSnapshot,
        idUploadPending: Boolean
    ): AppNavigationUiState.Authenticated {
        val activeUser = sessionManager.currentUser.value?.takeIf { it.id == user.id } ?: user
        val role = activeUser.resolveActiveRole(snapshot.selectedRole)
            ?: error("No supported account role")
        if (snapshot.selectedRole != role) {
            appPreferences.saveSelectedRole(activeUser.id, role)
        }
        val destination = when (role) {
            AccountRole.CUSTOMER -> {
                resolveCustomerDestination(activeUser, snapshot.customerSetupComplete, idUploadPending)
            }
            AccountRole.SERVICE_PROVIDER -> {
                val step = snapshot.providerSetupStep ?: providerSetupRepository.getProgress().step
                when {
                    snapshot.providerSetupComplete -> HomeStartDestination.PROVIDER_HOME
                    else -> when (step) {
                        ProviderSetupStep.PROFILE -> HomeStartDestination.PROVIDER_PROFILE_SETUP
                        ProviderSetupStep.AVAILABILITY -> HomeStartDestination.PROVIDER_AVAILABILITY
                        ProviderSetupStep.EXPERIENCE -> HomeStartDestination.PROVIDER_EXPERIENCE
                        ProviderSetupStep.VERIFICATION -> HomeStartDestination.PROVIDER_VERIFICATION
                        null -> HomeStartDestination.PROVIDER_PROFILE_SETUP
                    }
                }
            }
            else -> error("Unsupported account role")
        }

        return AppNavigationUiState.Authenticated(
            accountId = user.id,
            role = role,
            startDestination = destination,
            isCheckingSetup = false,
            setupCheckFailed = false
        )
    }

    fun resolveDestination() {
        if (navigationJob?.isActive == true) return

        navigationJob = viewModelScope.launch {
            try {
                val restoredUser = authRepository.restoreSession()
                if (restoredUser == null) {
                    _uiState.value =
                        AppNavigationUiState.Unauthenticated(
                            showOnboarding = !hasAuthenticatedSession && !appPreferences.hasSeenOnboarding()
                        )
                    return@launch
                }

                val user = refreshSetupStatus(restoredUser)
                val role = resolveRole(user)
                val isCustomerComplete = appPreferences.isSetupComplete(user.id, AccountRole.CUSTOMER)
                val isProviderComplete = appPreferences.isSetupComplete(user.id, AccountRole.SERVICE_PROVIDER)

                val destination = when (role) {
                    AccountRole.CUSTOMER -> {
                        resolveCustomerDestination(
                            user, isCustomerComplete, customerSetupPreferences.isCustomerIdUploadPending(user.id)
                        )
                    }
                    AccountRole.SERVICE_PROVIDER -> {
                        val step = providerSetupRepository.getProgress().step
                            ?: appPreferences.getProviderSetupStep(user.id)
                        when {
                            isProviderComplete -> HomeStartDestination.PROVIDER_HOME
                            else -> when (step) {
                                ProviderSetupStep.PROFILE -> HomeStartDestination.PROVIDER_PROFILE_SETUP
                                ProviderSetupStep.AVAILABILITY -> HomeStartDestination.PROVIDER_AVAILABILITY
                                ProviderSetupStep.EXPERIENCE -> HomeStartDestination.PROVIDER_EXPERIENCE
                                ProviderSetupStep.VERIFICATION -> HomeStartDestination.PROVIDER_VERIFICATION
                                null -> HomeStartDestination.PROVIDER_PROFILE_SETUP
                            }
                        }
                    }
                    else -> error("Unsupported account role")
                }

                _uiState.value = AppNavigationUiState.Authenticated(
                    accountId = user.id,
                    role = role,
                    startDestination = destination,
                    isCheckingSetup = false,
                    setupCheckFailed = false
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                println(">>> [APP NAV: RESOLVE_DESTINATION ERROR] ${exception::class.simpleName}: ${exception.message}")
                exception.printStackTrace()
                _uiState.value = AppNavigationUiState.Error(
                    message = "Unable to restore your session. Please retry."
                )
            }
        }
    }

    private suspend fun resolveRole(user: User): AccountRole {
        val savedRole = appPreferences.getSelectedRole(user.id)
        val role = user.resolveActiveRole(savedRole) ?: error("No supported account role")
        appPreferences.saveSelectedRole(accountId = user.id, role = role)
        return role
    }

    fun retrySetupCheck() {
        resolveDestination()
    }

    fun onOnboardingFinished() {
        viewModelScope.launch {
            pendingStartInLogin = false
            appPreferences.setOnboardingSeen(true)
            _uiState.value = AppNavigationUiState.Unauthenticated(
                showOnboarding = false,
                startInLogin = false
            )
        }
    }

    fun onOnboardingSignIn() {
        viewModelScope.launch {
            pendingStartInLogin = true
            appPreferences.setOnboardingSeen(true)
            _uiState.value = AppNavigationUiState.Unauthenticated(
                showOnboarding = false,
                startInLogin = true
            )
        }
    }

    fun onAuthenticated() {
        resolveDestination()
    }

    fun onLogout() {
        if (_uiState.value == AppNavigationUiState.LoggingOut || _uiState.value is AppNavigationUiState.Unauthenticated) return
        navigationJob?.cancel()
        logoutJob?.cancel()
        _uiState.value = AppNavigationUiState.LoggingOut

        logoutJob = viewModelScope.launch {
            try {
                pendingStartInLogin = false
                revokeServerSession()
                sessionManager.clearSession()
                _uiState.value = AppNavigationUiState.Unauthenticated(showOnboarding = false)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = AppNavigationUiState.Error(
                    message = "Unable to clear your session.",
                    retryLogout = true
                )
            }
        }
    }

    private suspend fun revokeServerSession() {
        if (sessionManager.currentUser.value == null) return
        try {
            withTimeoutOrNull(3_000) { service.revokeCurrentSession() }
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            // Allow local sign-out when the network is unavailable.
        }
    }

    fun retry() {
        if ((_uiState.value as? AppNavigationUiState.Error)?.retryLogout == true) onLogout()
        else {
            if (sessionObservation?.isActive != true) observeSession()
            else resolveDestination()
        }
    }
}
