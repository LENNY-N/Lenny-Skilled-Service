package org.lenny.project.navigation.session

import io.ktor.client.call.body
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.preferences.AppPreferences
import org.lenny.project.auth.core.preferences.CustomerSetupPreferences
import org.lenny.project.auth.core.preferences.ProviderSetupPreferences
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.core.session.SessionState
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.User
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.core.db.CategoryDao
import org.lenny.project.core.db.CategoryEntity
import org.lenny.project.core.db.DistrictDao
import org.lenny.project.core.db.DistrictEntity
import org.lenny.project.home.data.dto.CategoryResponse
import org.lenny.project.language.domain.AppLanguage
import org.lenny.project.language.domain.AppLanguagePreferences
import org.lenny.project.language.domain.AppLanguageRepository
import org.lenny.project.profile.domain.ProfileAccountRepository
import org.lenny.project.setup.data.dto.DistrictResponse

@OptIn(ExperimentalCoroutinesApi::class)
class MainSessionStore(
    private val sessionManager: SessionManager,
    private val appPreferences: AppPreferences,
    private val languagePreferences: AppLanguagePreferences,
    private val customerSetupPreferences: CustomerSetupPreferences,
    private val providerSetupPreferences: ProviderSetupPreferences,
    private val profileAccountRepository: ProfileAccountRepository,
    private val languageRepository: AppLanguageRepository,
    private val service: Service,
    private val categoryDao: CategoryDao,
    private val districtDao: DistrictDao,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {
    private val _authUser = MutableStateFlow<User?>(null)
    val authUserFlow: StateFlow<User?> = _authUser.asStateFlow()

    private val _appPreferences = MutableStateFlow(CachedAppPreferences())
    val appPreferencesFlow: StateFlow<CachedAppPreferences> = _appPreferences.asStateFlow()

    private val _isLocalCacheReady = MutableStateFlow(false)
    val isLocalCacheReady: StateFlow<Boolean> = _isLocalCacheReady.asStateFlow()

    private val sessionReady = MutableStateFlow(false)
    private val writeVersion = MutableStateFlow(0L)
    private var syncJob: Job? = null

    init {
        // Listener #1: session.preferences_pb -> authUserFlow (profile only, zero tokens).
        scope.launch {
            sessionManager.sessionState.collect { state ->
                when (state) {
                    SessionState.Loading -> Unit
                    SessionState.Unauthenticated -> {
                        _authUser.value = null
                        sessionReady.value = true
                    }
                    is SessionState.Authenticated -> {
                        _authUser.value = state.user
                        sessionReady.value = true
                    }
                }
            }
        }

        // Listener #2: app.preferences_pb -> appPreferencesFlow (chained to authUser.id).
        scope.launch {
            combine(sessionReady, _authUser) { ready, user -> ready to user }
                .distinctUntilChanged()
                .flatMapLatest { (ready, user) ->
                    if (!ready) {
                        emptyFlow()
                    } else if (user == null) {
                        appPreferences.observeAccount(null).map { snapshot ->
                            CachedAppPreferences(
                                accountId = null,
                                onboardingSeen = snapshot.onboardingSeen
                            )
                        }
                    } else {
                        observeUserPreferences(user)
                    }
                }
                .collect { cached ->
                    _appPreferences.value = cached
                    _isLocalCacheReady.value = true
                }
        }

        // Background preference sync: runs only on cold start when signed in or fresh auth.
        scope.launch {
            combine(sessionReady, _authUser.map { it?.id }.distinctUntilChanged()) { ready, accountId ->
                ready to accountId
            }
                .distinctUntilChanged()
                .collect { (ready, accountId) ->
                    if (!ready) return@collect
                    syncJob?.cancel()
                    if (accountId == null) {
                        languageRepository.activate(null, syncRemote = false)
                        return@collect
                    }
                    syncJob = launch {
                        languageRepository.activate(accountId, syncRemote = false)
                        val versionBefore = writeVersion.value
                        try {
                            val remote = profileAccountRepository.getPreferences()
                            if (_authUser.value?.id == accountId && writeVersion.value == versionBefore) {
                                languagePreferences.writeProfilePreferences(accountId, remote)
                                languageRepository.acceptConfirmedPreference(accountId, remote.preferredLanguage)
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Never restrict UI or overwrite local cache on transient failures.
                        }

                        // Background sync categories to Room DB (cache-first)
                        try {
                            val response = service.getCategories()
                            if (response.status.isSuccess()) {
                                val categories = response.body<List<CategoryResponse>>()
                                    .filter { it.active && it.parentId == null }
                                    .map { CategoryEntity(id = it.id, nameEn = it.name.en.trim(), nameAm = it.name.am.trim()) }
                                categoryDao.upsertAll(categories)
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Non-fatal background sync failure
                        }

                        // Background sync districts to Room DB (cache-first)
                        try {
                            val response = service.getDistricts()
                            if (response.status.isSuccess()) {
                                val districts = response.body<List<DistrictResponse>>()
                                    .map { DistrictEntity(id = it.id, name = it.name.trim()) }
                                districtDao.upsertAll(districts)
                            }
                            println(response)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Non-fatal background sync failure
                        }
                    }
                }
        }
    }

    fun recordLocalPreferenceWrite(): Long = writeVersion.updateAndGet { it + 1 }

    private fun observeUserPreferences(user: User): Flow<CachedAppPreferences> {
        val accountFlow = combine(
            appPreferences.observeAccount(user.id),
            languagePreferences.observeLanguage(user.id),
            languagePreferences.observeProfilePreferences(user.id)
        ) { account, language, profilePrefs ->
            Triple(account, language, profilePrefs)
        }
        val roleDefaultsFlow = combine(
            customerSetupPreferences.observeDefaults(user.id),
            customerSetupPreferences.observeIdUploadPending(user.id),
            providerSetupPreferences.observeDefaults(user.id)
        ) { customerDefaults, idUploadPending, providerDefaults ->
            Triple(customerDefaults, idUploadPending, providerDefaults)
        }
        return combine(accountFlow, roleDefaultsFlow) { (account, language, profilePrefs), (customerDefaults, idUploadPending, providerDefaults) ->
            val resolvedRole = user.resolveActiveRole(account.selectedRole)
            val onboardingPassed = when (resolvedRole) {
                AccountRole.CUSTOMER -> account.customerSetupComplete && !idUploadPending
                AccountRole.SERVICE_PROVIDER -> account.providerSetupComplete && account.providerSetupStep == null
                else -> false
            }
            val resolvedLanguage = language
                ?: profilePrefs?.let { AppLanguage.fromCode(it.preferredLanguage) }
                ?: AppLanguage.ENGLISH
            CachedAppPreferences(
                accountId = user.id,
                onboardingSeen = account.onboardingSeen,
                selectedRole = resolvedRole,
                onboardingPassed = onboardingPassed,
                preferredLanguage = resolvedLanguage,
                profilePreferences = profilePrefs,
                customerIdUploadPending = idUploadPending,
                customerServiceArea = customerDefaults.serviceArea,
                providerSetupStep = account.providerSetupStep,
                providerServiceAreaName = providerDefaults.serviceAreaName
            )
        }.distinctUntilChanged()
    }
}

internal fun User.resolveActiveRole(savedRole: AccountRole?): AccountRole? = when {
    marketplaceMode != null && (marketplaceMode in roles || canSwitchModes) &&
        marketplaceMode in setOf(AccountRole.CUSTOMER, AccountRole.SERVICE_PROVIDER) -> marketplaceMode
    savedRole != null && (savedRole in roles || canSwitchModes) &&
        (savedRole == AccountRole.CUSTOMER || savedRole == AccountRole.SERVICE_PROVIDER) -> savedRole
    AccountRole.CUSTOMER in roles -> AccountRole.CUSTOMER
    AccountRole.SERVICE_PROVIDER in roles -> AccountRole.SERVICE_PROVIDER
    else -> null
}
