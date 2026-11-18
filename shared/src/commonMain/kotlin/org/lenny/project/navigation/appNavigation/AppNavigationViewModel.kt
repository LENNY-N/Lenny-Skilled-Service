
package org.lenny.project.navigation.appNavigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import org.lenny.project.auth.core.preferences.AppPreferences
import org.lenny.project.auth.core.preferences.AppPreferencesSnapshot
import org.lenny.project.auth.core.preferences.CustomerSetupPreferences
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.core.session.SessionState
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.User
import org.lenny.project.auth.domain.repository.AuthRepository
import org.lenny.project.navigation.session.resolveActiveRole
import org.lenny.project.setup.data.repository.CustomerSetupRepository
import org.lenny.project.setup.domain.repository.ProviderSetupRepository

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
    private var hasAuthenticatedSession = false

    init {
        observeSession()
    }

    private fun observeSession() {
        sessionObservation?.cancel()
        sessionObservation = viewModelScope.launch {
            sessionManager.sessionState
                .onEach {
                    _sessionState.value = it
                    if (it is SessionState.Authenticated) hasAuthenticatedSession = true
                }
                .distinctUntilChangedBy { state ->
                    when (state) {
                        is SessionState.Authenticated -> state.user.id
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
                                    showOnboarding = !hasAuthenticatedSession && !snapshot.onboardingSeen
                                )
                            }
                        }
                        is SessionState.Authenticated -> {
                            navigationJob?.cancel()
                            val restored = authRepository.restoreSession()
                            if (restored == null) {
                                appPreferences.observeAccount(null).map { snapshot ->
                                    AppNavigationUiState.Unauthenticated(
                                        showOnboarding = !hasAuthenticatedSession && !snapshot.onboardingSeen
                                    )
                                }
                            } else {
                                combine(
                                    appPreferences.observeAccount(restored.id),
                                    customerSetupPreferences.observeIdUploadPending(restored.id)
                                ) { snapshot, idUploadPending ->
                                    buildAuthenticatedState(restored, snapshot, idUploadPending)
                                }
                            }
                        }
                    }
                }
                .distinctUntilChanged()
                .catch { exception ->
                    if (exception is CancellationException) throw exception
                    navigationJob?.cancel()
                    _uiState.value = AppNavigationUiState.Error("Unable to restore your session. Please retry.")
                }
                .collect { next ->
                    if (_uiState.value != AppNavigationUiState.LoggingOut) {
                        _uiState.value = next
                    }
                }
        }
    }

    private suspend fun buildAuthenticatedState(
        user: User,
        snapshot: AppPreferencesSnapshot,
        idUploadPending: Boolean
    ): AppNavigationUiState.Authenticated {
        val role = user.resolveActiveRole(snapshot.selectedRole)
            ?: error("No supported account role")
        if (snapshot.selectedRole != role) {
            appPreferences.saveSelectedRole(user.id, role)
        }
        val destination = when (role) {
            AccountRole.CUSTOMER -> when {
                snapshot.customerSetupComplete -> HomeStartDestination.CUSTOMER_HOME
                idUploadPending -> HomeStartDestination.CUSTOMER_ID_UPLOAD
                else -> HomeStartDestination.CUSTOMER_PROFILE_SETUP
            }
            AccountRole.SERVICE_PROVIDER -> {
                val step = snapshot.providerSetupStep ?: providerSetupRepository.getProgress().step
                when {
                    snapshot.providerSetupComplete && step == null -> HomeStartDestination.PROVIDER_HOME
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
                val user = authRepository.restoreSession()
                if (user == null) {
                    _uiState.value =
                        AppNavigationUiState.Unauthenticated(
                            showOnboarding = !hasAuthenticatedSession && !appPreferences.hasSeenOnboarding()
                        )
                    return@launch
                }

                val role = resolveRole(user)
                val destination = when (role) {
                    AccountRole.CUSTOMER -> when {
                        appPreferences.isSetupComplete(user.id, AccountRole.CUSTOMER) ->
                            HomeStartDestination.CUSTOMER_HOME
                        customerSetupPreferences.isCustomerIdUploadPending(user.id) ->
                            HomeStartDestination.CUSTOMER_ID_UPLOAD
                        else ->
                            HomeStartDestination.CUSTOMER_PROFILE_SETUP
                    }
                    AccountRole.SERVICE_PROVIDER -> {
                        val step = providerSetupRepository.getProgress().step
                            ?: appPreferences.getProviderSetupStep(user.id)
                        when {
                            appPreferences.isSetupComplete(user.id, AccountRole.SERVICE_PROVIDER) && step == null ->
                                HomeStartDestination.PROVIDER_HOME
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
            appPreferences.setOnboardingSeen(true)
            _uiState.value = AppNavigationUiState.Unauthenticated(showOnboarding = false)
        }
    }

    fun onAuthenticated() {
        resolveDestination()
    }

    fun onLogout() {
        if (_uiState.value == AppNavigationUiState.LoggingOut || _uiState.value is AppNavigationUiState.Unauthenticated) return
        navigationJob?.cancel()
        _uiState.value = AppNavigationUiState.LoggingOut

        navigationJob = viewModelScope.launch {
            try {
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

    fun retry() {
        if ((_uiState.value as? AppNavigationUiState.Error)?.retryLogout == true) onLogout()
        else {
            if (sessionObservation?.isActive != true) observeSession()
            else resolveDestination()
        }
    }
}
