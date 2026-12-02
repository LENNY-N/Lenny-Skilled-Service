package org.lenny.project.language

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.runCurrent
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.domain.model.*
import org.lenny.project.language.data.AppLanguageRepositoryImpl
import org.lenny.project.language.domain.*
import org.lenny.project.profile.domain.*
import org.lenny.project.setup.domain.model.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class AppLanguageRepositoryTest {
    @Test fun savesConfirmedLanguageAndPreservesNotificationFlags() = runTest {
        val fixture = Fixture()
        fixture.repository.activate("one")
        assertTrue(fixture.repository.select(AppLanguage.AMHARIC))
        assertEquals(ProfilePreferences("AM", false, true, false), fixture.remote.saved)
        assertEquals(AppLanguage.AMHARIC, fixture.repository.state.value.language)
        assertEquals(AppLanguage.AMHARIC, fixture.cache.values["one"])
    }

    @Test fun failedSaveKeepsPreviousLanguageAndCanBeRetried() = runTest {
        val fixture = Fixture()
        fixture.repository.activate("one")
        fixture.remote.failSave = true
        assertFalse(fixture.repository.select(AppLanguage.AMHARIC))
        assertEquals(AppLanguage.ENGLISH, fixture.repository.state.value.language)
        assertEquals(LanguageError.SAVE, fixture.repository.state.value.error)
        assertFalse(fixture.repository.state.value.isSaving)
        fixture.remote.failSave = false
        assertTrue(fixture.repository.select(AppLanguage.AMHARIC))
        assertNull(fixture.repository.state.value.error)
    }

    @Test fun restoresCachedLanguageWhileOfflineAndFallsBackToEnglishWithoutCache() = runTest {
        val fixture = Fixture()
        fixture.cache.values["one"] = AppLanguage.AMHARIC
        fixture.remote.failLoad = true
        fixture.repository.activate("one")
        assertEquals(AppLanguage.AMHARIC, fixture.repository.state.value.language)
        assertEquals(LanguageError.LOAD, fixture.repository.state.value.error)
        fixture.session.signIn("two")
        fixture.repository.activate("two")
        assertEquals(AppLanguage.ENGLISH, fixture.repository.state.value.language)
        assertFalse(fixture.repository.state.value.isLoading)
    }

    @Test fun restartingRestoresTheAccountsLanguageAndLogoutResetsTheDisplay() = runTest {
        val fixture = Fixture()
        fixture.repository.activate("one")
        fixture.repository.select(AppLanguage.AMHARIC)
        val restarted = AppLanguageRepositoryImpl(fixture.cache, fixture.remote, fixture.session)
        fixture.remote.failLoad = true
        restarted.activate("one")
        assertEquals(AppLanguage.AMHARIC, restarted.state.value.language)
        fixture.session.clearSession()
        restarted.activate(null)
        assertEquals(AppLanguageState(), restarted.state.value)
        assertEquals(AppLanguage.AMHARIC, fixture.cache.values["one"])
    }

    @Test fun lateResponseFromAnotherAccountCannotChangeCurrentLanguage() = runTest {
        val fixture = Fixture()
        fixture.repository.activate("one")
        fixture.remote.saveGate = CompletableDeferred()
        val saving = async { fixture.repository.select(AppLanguage.AMHARIC) }
        fixture.remote.saveStarted.await()
        fixture.session.clearSession()
        fixture.repository.activate(null)
        fixture.remote.saveGate!!.complete(Unit)
        assertFalse(saving.await())
        assertEquals(AppLanguageState(), fixture.repository.state.value)
        assertNotEquals(AppLanguage.AMHARIC, fixture.cache.values["one"])
    }

    @Test fun cacheFailureAfterServerSuccessKeepsTheConfirmedLanguageAndReportsIt() = runTest {
        val fixture = Fixture()
        fixture.repository.activate("one")
        fixture.cache.failWrite = true
        assertTrue(fixture.repository.select(AppLanguage.AMHARIC))
        assertEquals(AppLanguage.AMHARIC, fixture.repository.state.value.language)
        assertEquals(LanguageError.CACHE, fixture.repository.state.value.error)
        fixture.cache.failWrite = false
        fixture.repository.refresh()
        assertNull(fixture.repository.state.value.error)
        assertEquals(AppLanguage.AMHARIC, fixture.cache.values["one"])
    }

    @Test fun profileSettingsUseTheSameLocaleAndIgnoreOtherAccounts() = runTest {
        val fixture = Fixture()
        fixture.repository.activate("one")
        fixture.repository.acceptConfirmedPreference("other", "AM")
        assertEquals(AppLanguage.ENGLISH, fixture.repository.state.value.language)
        fixture.repository.acceptConfirmedPreference("one", "am")
        assertEquals(AppLanguage.AMHARIC, fixture.repository.state.value.language)
    }

    @Test fun mismatchedServerConfirmationDoesNotPretendTheLanguageWasSaved() = runTest {
        val fixture = Fixture()
        fixture.repository.activate("one")
        fixture.remote.ignoreLanguage = true
        assertFalse(fixture.repository.select(AppLanguage.AMHARIC))
        assertEquals(AppLanguage.ENGLISH, fixture.repository.state.value.language)
        assertEquals(LanguageError.SAVE, fixture.repository.state.value.error)
    }

    @Test fun staleProfileReadDoesNotUndoANewerLanguageSelection() = runTest {
        val fixture = Fixture()
        fixture.repository.activate("one")
        val before = fixture.repository.state.value
        fixture.repository.select(AppLanguage.AMHARIC)
        fixture.repository.acceptConfirmedPreference("one", "EN", before)
        assertEquals(AppLanguage.AMHARIC, fixture.repository.state.value.language)
    }

    @Test fun newLoginToSameAccountDoesNotAcceptAnOldSessionsResponse() = runTest {
        val fixture = Fixture()
        fixture.repository.activate("one")
        fixture.remote.saveGate = CompletableDeferred()
        val saving = async { fixture.repository.select(AppLanguage.AMHARIC) }
        fixture.remote.saveStarted.await()
        fixture.session.clearSession()
        fixture.repository.activate(null)
        fixture.session.signIn("one")
        // The new activation is queued behind the old network operation.
        val activating = async { fixture.repository.activate("one") }
        runCurrent()
        fixture.remote.saveGate!!.complete(Unit)
        assertFalse(saving.await())
        activating.await()
        assertEquals("one", fixture.repository.state.value.accountId)
    }

    private class Fixture {
        val session = LanguageSession()
        val remote = LanguageAccounts()
        val cache = LanguageCache()
        val repository = AppLanguageRepositoryImpl(cache, remote, session)
    }
}

internal class LanguageCache : AppLanguagePreferences {
    val values = mutableMapOf<String, AppLanguage>()
    var failWrite = false
    override suspend fun read(accountId: String) = values[accountId]
    override suspend fun write(accountId: String, language: AppLanguage) {
        check(!failWrite)
        values[accountId] = language
    }
}

internal class LanguageSession : SessionManager {
    override val currentUser = MutableStateFlow<User?>(null)
    init { signIn("one") }
    fun signIn(id: String) { currentUser.value = User(id, null, AccountStatus.ACTIVE, setOf(AccountRole.SERVICE_PROVIDER)) }
    override suspend fun restoreSession(): AuthSession? = null
    override suspend fun restoreUser() = currentUser.value
    override suspend fun saveSession(user: User, session: AuthSession) { currentUser.value = user }
    override suspend fun getAccessToken() = "token"
    override suspend fun clearSession() { currentUser.value = null }
}

internal class LanguageAccounts : ProfileAccountRepository {
    var saved = ProfilePreferences("EN", false, true, false)
    var failLoad = false
    var failSave = false
    var ignoreLanguage = false
    var saveGate: CompletableDeferred<Unit>? = null
    val saveStarted = CompletableDeferred<Unit>()
    override suspend fun getPreferences(): ProfilePreferences { check(!failLoad); return saved }
    override suspend fun savePreferences(preferences: ProfilePreferences): ProfilePreferences {
        saveStarted.complete(Unit)
        saveGate?.await()
        check(!failSave)
        if (!ignoreLanguage) saved = preferences
        return saved
    }
    override suspend fun getVerification(role: ProfileRole) = ProfileVerification("NOT_SUBMITTED", emptyList())
    override suspend fun getCategories() = emptyList<ProviderSetupCategory>()
    override suspend fun getSelectedCategories() = emptySet<String>()
    override suspend fun saveCategories(ids: Set<String>) = ids
    override suspend fun getAvailability() = ProviderWeeklyAvailability(false, emptyList())
    override suspend fun saveAvailability(availability: ProviderWeeklyAvailability) = availability
    override suspend fun submitEvidence(role: ProfileRole, type: String, fileName: String, mimeType: String, bytes: ByteArray): ProfileVerification = error("Unused")
    override suspend fun downloadEvidence(id: String): ByteArray = error("Unused")
    override suspend fun updateProfilePhoto(bytes: ByteArray, fileName: String, mimeType: String): ByteArray = bytes
    override suspend fun getProfilePhoto(): ByteArray? = null
    override suspend fun switchMarketplaceMode(mode: org.lenny.project.auth.domain.model.AccountRole) {}
    override suspend fun deleteAccount() {}
}
