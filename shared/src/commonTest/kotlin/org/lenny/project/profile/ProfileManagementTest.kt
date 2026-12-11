package org.lenny.project.profile

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import kotlinx.serialization.json.*
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.*
import org.lenny.project.profile.data.CustomerProfileRepositoryImpl
import org.lenny.project.profile.domain.*
import org.lenny.project.profile.presentation.*
import org.lenny.project.setup.domain.model.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileManagementTest {
    @BeforeTest fun setUp() { Dispatchers.setMain(StandardTestDispatcher()) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    @Test fun verificationRefreshReplacesAnEmptyResultAndKeepsErrorsDistinctFromAbsence() = runTest {
        val repository = AccountFake()
        val controller = ProfileAccountController(repository, ProfileRole.PROVIDER, backgroundScope)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.uiState.collect() }
        runCurrent()
        assertNull(controller.uiState.value.verification.original!!.cvDocument)
        repository.verification = ProfileVerification("PENDING", listOf(ProfileEvidence("cv", "resume.pdf", "CV")))
        controller.onEvent(ProfileAccountUiEvent.RefreshVerification)
        runCurrent()
        assertEquals("resume.pdf", controller.uiState.value.verification.original!!.cvDocument!!.fileName)
        repository.failVerification = true
        controller.onEvent(ProfileAccountUiEvent.RefreshVerification)
        runCurrent()
        assertNotNull(controller.uiState.value.verification.error)
        assertEquals("resume.pdf", controller.uiState.value.verification.original!!.cvDocument!!.fileName)
        repository.failVerification = false
        controller.onEvent(ProfileAccountUiEvent.RefreshVerification)
        runCurrent()
        assertNull(controller.uiState.value.verification.error)
    }

    @Test fun customerFailedSavePreservesDraftAndRetrySendsCompletePayloadOnlyOnce() = runTest {
        val repository = CustomerFake().apply { failSave = true }
        val account = AccountFake()
        val model = CustomerProfileViewModel(repository, account, ProfileSession())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect() }
        try {
            advanceUntilIdle()
            val original = model.uiState.value.draft
            model.onEvent(CustomerProfileUiEvent.DraftChanged(original.copy(fullName = "  Changed Name  ", email = "attacker@example.com", phone = "other")))
            model.onEvent(CustomerProfileUiEvent.Save)
            model.onEvent(CustomerProfileUiEvent.Save)
            advanceUntilIdle()
            assertEquals(1, repository.writes)
            assertEquals(ProfileError.SAVE_FAILED, model.uiState.value.error)
            assertEquals("  Changed Name  ", model.uiState.value.draft.fullName)
            assertTrue(model.uiState.value.hasUnsavedChanges)
            assertEquals(CustomerProfileUpdate("Changed Name", "person@example.com", null, "am", "bole"), repository.lastUpdate)
            repository.failSave = false
            model.onEvent(CustomerProfileUiEvent.Save)
            advanceUntilIdle()
            assertEquals(2, repository.writes)
            assertFalse(model.uiState.value.hasUnsavedChanges)
            assertEquals("Changed Name", model.uiState.value.draft.fullName)
            assertEquals(0, account.categoryWrites)
            assertEquals(0, account.availabilityWrites)
        } finally { model.viewModelScope.cancel() }
    }

    @Test fun customerRequiresRealAreaIdAndReloadNeverClobbersUnsavedEdits() = runTest {
        val repository = CustomerFake()
        val model = CustomerProfileViewModel(repository, AccountFake(), ProfileSession())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect() }
        try {
            advanceUntilIdle()
            model.onEvent(CustomerProfileUiEvent.DraftChanged(model.uiState.value.draft.copy(serviceAreaId = "made-up", fullName = "Changed")))
            model.onEvent(CustomerProfileUiEvent.Save)
            advanceUntilIdle()
            assertEquals(ProfileError.INVALID_AREA, model.uiState.value.fieldErrors["location"])
            assertEquals(0, repository.writes)
            model.onEvent(CustomerProfileUiEvent.Retry)
            advanceUntilIdle()
            assertEquals("Changed", model.uiState.value.draft.fullName)
            assertEquals(1, repository.reads)
            model.onEvent(CustomerProfileUiEvent.Discard)
            advanceUntilIdle()
            assertFalse(model.uiState.value.hasUnsavedChanges)
        } finally { model.viewModelScope.cancel() }
    }

    @Test fun providerPreservesUnexposedFieldsAndDoesNotSaveCategoryTextIntoProfile() = runTest {
        val repository = ProviderFake()
        val account = AccountFake().apply { failCategories = true }
        val model = ProviderProfileViewModel(repository, account, ProfileSession())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect() }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.account.uiState.collect() }
        try {
            advanceUntilIdle()
            assertEquals(ProfileError.UNAVAILABLE, model.account.uiState.value.categories.error)
            assertNotNull(model.account.uiState.value.preferences.original)
            model.onEvent(ProviderProfileUiEvent.DraftChanged(model.uiState.value.draft.copy(fullName = "New Name", serviceCategory = "arbitrary", projectsServedPerYear = "900")))
            model.onEvent(ProviderProfileUiEvent.Save)
            model.onEvent(ProviderProfileUiEvent.Save)
            advanceUntilIdle()
            assertEquals(1, repository.writes)
            assertEquals("Existing prices", repository.profile.pricingSummary)
            assertEquals("Existing portfolio", repository.profile.portfolioSummary)
            assertEquals("person@example.com", repository.profile.email)
            assertEquals(0, account.categoryWrites)
            assertEquals(0, account.availabilityWrites)
            assertFalse(model.uiState.value.hasUnsavedChanges)
        } finally { model.viewModelScope.cancel() }
    }

    @Test fun providerPricingEditValidatesAndSavesPricingSummary() = runTest {
        val repository = ProviderFake()
        val model = ProviderProfileViewModel(repository, AccountFake(), ProfileSession())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect() }
        try {
            advanceUntilIdle()
            assertEquals("Existing prices", model.uiState.value.draft.pricingSummary)

            model.onEvent(ProviderProfileUiEvent.DraftChanged(model.uiState.value.draft.copy(pricingSummary = "5")))
            model.onEvent(ProviderProfileUiEvent.Save)
            advanceUntilIdle()
            assertEquals(ProfileError.INVALID_PRICING, model.uiState.value.fieldErrors["pricingSummary"])
            assertEquals(0, repository.writes)

            model.onEvent(ProviderProfileUiEvent.DraftChanged(model.uiState.value.draft.copy(pricingSummary = "650")))
            model.onEvent(ProviderProfileUiEvent.Save)
            advanceUntilIdle()
            assertEquals(1, repository.writes)
            assertEquals("650", repository.profile.pricingSummary)
            assertEquals("650", model.uiState.value.draft.pricingSummary)
            assertFalse(model.uiState.value.hasUnsavedChanges)
        } finally { model.viewModelScope.cancel() }
    }

    @Test fun providerPhotoFollowsTheCurrentAccountAndDoesNotChangeTheDraft() = runTest {
        val session = ProfileSession()
        val photoUrl = "https://example.com/provider.jpg"
        session.currentUser.value = session.currentUser.value!!.copy(profilePhotoUrl = "  $photoUrl  ")
        val model = ProviderProfileViewModel(ProviderFake(), AccountFake(), session)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect() }
        try {
            advanceUntilIdle()
            assertEquals(photoUrl, model.uiState.value.profilePhotoUrl)
            assertFalse(model.uiState.value.hasUnsavedChanges)
            model.onEvent(ProviderProfileUiEvent.DraftChanged(model.uiState.value.draft.copy(fullName = "Edited Name")))
            runCurrent()
            val draft = model.uiState.value.draft
            session.currentUser.value = session.currentUser.value!!.copy(profilePhotoUrl = "  ")
            advanceUntilIdle()
            assertNull(model.uiState.value.profilePhotoUrl)
            assertEquals(draft, model.uiState.value.draft)
            assertTrue(model.uiState.value.hasUnsavedChanges)

            session.currentUser.value = session.currentUser.value!!.copy(profilePhotoUrl = photoUrl)
            advanceUntilIdle()
            model.onEvent(ProviderProfileUiEvent.Save)
            advanceUntilIdle()
            assertEquals(photoUrl, model.uiState.value.profilePhotoUrl)
            assertFalse(model.uiState.value.hasUnsavedChanges)

            session.currentUser.value = session.currentUser.value!!.copy(id = "other", profilePhotoUrl = "https://example.com/other.jpg")
            advanceUntilIdle()
            assertNull(model.uiState.value.profilePhotoUrl)
            session.clearSession()
            advanceUntilIdle()
            assertNull(model.uiState.value.profilePhotoUrl)
        } finally { model.viewModelScope.cancel() }
    }

    @Test fun providerProfilePhotoTakesPrecedenceOverTheLoginPhotoAndSurvivesSaving() = runTest {
        val session = ProfileSession()
        session.currentUser.value = session.currentUser.value!!.copy(profilePhotoUrl = "https://example.com/login.jpg")
        val photoUrl = "https://example.com/provider.jpg"
        val repository = ProviderFake().apply { profile = profile.copy(profilePhotoUrl = "  $photoUrl  ") }
        val model = ProviderProfileViewModel(repository, AccountFake(), session)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect() }
        try {
            advanceUntilIdle()
            assertEquals(photoUrl, model.uiState.value.profilePhotoUrl)
            assertFalse(model.uiState.value.hasUnsavedChanges)
            model.onEvent(ProviderProfileUiEvent.DraftChanged(model.uiState.value.draft.copy(fullName = "Edited Name")))
            model.onEvent(ProviderProfileUiEvent.Save)
            advanceUntilIdle()
            assertEquals(photoUrl, model.uiState.value.profilePhotoUrl)
            session.currentUser.value = session.currentUser.value!!.copy(id = "other")
            advanceUntilIdle()
            assertNull(model.uiState.value.profilePhotoUrl)
        } finally { model.viewModelScope.cancel() }
    }

    @Test fun preferencesAndAvailabilityKeepIndependentDraftsAndFailures() = runTest {
        val repository = AccountFake().apply { failPreferencesSave = true }
        val controller = ProfileAccountController(repository, ProfileRole.PROVIDER, backgroundScope)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.uiState.collect() }
        runCurrent()
        val original = controller.uiState.value.preferences.original!!
        assertNotNull(controller.uiState.value.availability.original)
        assertNotNull(controller.uiState.value.verification.original)
        assertNotNull(controller.uiState.value.categories.original)
        controller.onEvent(ProfileAccountUiEvent.PreferencesChanged(original.copy(marketplaceNotificationsEnabled = false)))
        controller.onEvent(ProfileAccountUiEvent.SavePreferences)
        controller.onEvent(ProfileAccountUiEvent.SavePreferences)
        runCurrent()
        assertEquals(1, repository.preferenceWrites)
        assertTrue(controller.uiState.value.preferences.isDirty)
        assertEquals(ProfileError.SAVE_FAILED, controller.uiState.value.preferences.error)
        assertEquals(true, controller.uiState.value.preferences.draft?.communicationNotificationsEnabled)
        assertEquals(false, controller.uiState.value.preferences.draft?.supportNotificationsEnabled)
        controller.onEvent(ProfileAccountUiEvent.CategoriesChanged(setOf("plumbing")))
        controller.onEvent(ProfileAccountUiEvent.SaveCategories)
        runCurrent()
        assertEquals(1, repository.categoryWrites)
        assertTrue(controller.uiState.value.preferences.isDirty)
        assertFalse(controller.uiState.value.categories.isDirty)
        val overlapping = ProviderWeeklyAvailability(true, listOf(
            ProviderTimeRange(ProviderWeekday.MONDAY, "09:00", "12:00"),
            ProviderTimeRange(ProviderWeekday.MONDAY, "11:00", "13:00")))
        controller.onEvent(ProfileAccountUiEvent.AvailabilityChanged(overlapping))
        controller.onEvent(ProfileAccountUiEvent.SaveAvailability)
        runCurrent()
        assertEquals(0, repository.availabilityWrites)
        assertEquals(ProfileError.INVALID_SCHEDULE, controller.uiState.value.availability.error)
        assertTrue(controller.uiState.value.availability.isDirty)
        controller.onEvent(ProfileAccountUiEvent.Discard)
        runCurrent()
        assertFalse(controller.uiState.value.hasUnsavedChanges)
    }

    @Test fun freshViewModelLoadsTheConfirmedSavedProfile() = runTest {
        val repository = CustomerFake()
        val first = CustomerProfileViewModel(repository, AccountFake(), ProfileSession())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { first.uiState.collect() }
        advanceUntilIdle()
        first.onEvent(CustomerProfileUiEvent.DraftChanged(first.uiState.value.draft.copy(fullName = "Persisted Name")))
        first.onEvent(CustomerProfileUiEvent.Save)
        advanceUntilIdle()
        first.viewModelScope.cancel()
        val second = CustomerProfileViewModel(repository, AccountFake(), ProfileSession())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { second.uiState.collect() }
        try {
            advanceUntilIdle()
            assertEquals("Persisted Name", second.uiState.value.draft.fullName)
            assertFalse(second.uiState.value.hasUnsavedChanges)
        } finally { second.viewModelScope.cancel() }
    }

    @Test fun customerRepositoryUsesAuthenticatedPutAndRejectsMissingAndWrongAccountProfiles() = runTest {
        var mode = 0
        var calls = 0
        val response = """{"accountId":"account","fullName":"Saved Name","email":"person@example.com","phone":null,"serviceAreaId":"bole","serviceAreaName":"Bole","preferredLanguage":"am","setupComplete":true,"createdAt":"now","updatedAt":"now"}"""
        val client = HttpClient(MockEngine { request ->
            calls++
            assertEquals("/api/v1/customers/me/profile", request.url.encodedPath)
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            if (request.method == HttpMethod.Put) {
                val body = Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
                assertEquals(setOf("fullName", "email", "phone", "preferredLanguage", "serviceAreaId"), body.keys)
                assertEquals("am", body["preferredLanguage"]?.jsonPrimitive?.content)
                assertEquals(JsonNull, body["phone"])
            }
            when (mode) {
                1 -> respond("{}", HttpStatusCode.NotFound, headersOf(HttpHeaders.ContentType, "application/json"))
                2 -> respond(response.replace("accountId\":\"account", "accountId\":\"other"), headers = headersOf(HttpHeaders.ContentType, "application/json"))
                else -> respond(response, headers = headersOf(HttpHeaders.ContentType, "application/json"))
            }
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val repository = CustomerProfileRepositoryImpl(Service(client, ProfileSession()), ProfileSession())
            assertEquals("Saved Name", repository.saveProfile(CustomerProfileUpdate("Saved Name", "person@example.com", null, "am", "bole")).fullName)
            mode = 1
            assertEquals(404, assertFailsWith<ProfileRequestException> { repository.getProfile() }.status)
            mode = 2
            assertFailsWith<IllegalStateException> { repository.getProfile() }
            assertEquals(3, calls)
        } finally { client.close() }
    }

    @Test fun verificationMapsOnboardingAndProfileEvidenceTypes() {
        val verification = ProfileVerification(
            status = "PENDING",
            evidence = listOf(
                ProfileEvidence("1", "resume.pdf", "CV"),
                ProfileEvidence("2", "trade-cert.pdf", "QUALIFICATION"),
                ProfileEvidence("3", "extra-cert.png", "certificate"),
                ProfileEvidence("4", "work-1.jpg", "WORK_PHOTO"),
                ProfileEvidence("5", "work-2.jpg", "portfolio"),
                ProfileEvidence("6", "id.jpg", "national-id")
            )
        )
        assertEquals("resume.pdf", verification.cvDocument?.fileName)
        assertEquals(listOf("trade-cert.pdf", "extra-cert.png"), verification.certificates.map { it.fileName })
        assertEquals(listOf("work-1.jpg", "work-2.jpg"), verification.portfolioItems.map { it.fileName })
        assertEquals("id.jpg", verification.identityDocument?.fileName)

        val withoutExplicitId = ProfileVerification(
            status = "PENDING",
            evidence = listOf(
                ProfileEvidence("1", "resume.pdf", "CV"),
                ProfileEvidence("2", "trade-cert.pdf", "QUALIFICATION"),
                ProfileEvidence("3", "work-1.jpg", "WORK_PHOTO")
            )
        )
        assertNull(withoutExplicitId.identityDocument)
    }
}

internal class ProfileSession : SessionManager {
    private val tokens = AuthSession("Bearer", "token", "future", "refresh", "future")
    override val currentUser = MutableStateFlow<User?>(User("account", "person@example.com", AccountStatus.ACTIVE, setOf(AccountRole.CUSTOMER)))
    override suspend fun restoreSession() = tokens
    override suspend fun restoreUser() = currentUser.value
    override suspend fun getAccessToken() = tokens.accessToken
    override suspend fun saveSession(user: User, session: AuthSession) { currentUser.value = user }
    override suspend fun clearSession() { currentUser.value = null }
}

private class CustomerFake : CustomerProfileRepository {
    var profile = CustomerProfile("account", "Original Name", "person@example.com", null, true, false, ServiceArea("bole", "Bole"), "am", null)
    var failSave = false
    var writes = 0
    var reads = 0
    var lastUpdate: CustomerProfileUpdate? = null
    override suspend fun getProfile(): CustomerProfile { reads++; return profile }
    override suspend fun getDistricts() = listOf(ServiceArea("bole", "Bole"))
    override suspend fun saveProfile(profile: CustomerProfileUpdate): CustomerProfile {
        writes++; lastUpdate = profile
        if (failSave) error("offline")
        this.profile = this.profile.copy(fullName = profile.fullName, serviceArea = ServiceArea(profile.serviceAreaId, "Bole"))
        return this.profile
    }
}

private class ProviderFake : ProviderProfileRepository {
    var profile = ProviderProfessionalProfile("Original Name", "person@example.com", null, 4, listOf("Plumbing"), "Bole", "Existing prices",
        "Experienced professional providing plumbing services.", "Existing portfolio")
    var writes = 0
    override suspend fun getProfile() = profile
    override suspend fun saveProfile(profile: ProviderProfessionalProfile): ProviderProfessionalProfile { writes++; this.profile = profile; return profile }
}

private class AccountFake : ProfileAccountRepository {
    var verification = ProfileVerification("UNVERIFIED", emptyList())
    var failVerification = false
    var failCategories = false
    var failPreferencesSave = false
    var preferenceWrites = 0
    var categoryWrites = 0
    var availabilityWrites = 0
    override suspend fun getPreferences() = ProfilePreferences("AM", true, true, false)
    override suspend fun savePreferences(preferences: ProfilePreferences): ProfilePreferences {
        preferenceWrites++
        if (failPreferencesSave) error("offline")
        return preferences
    }
    override suspend fun getVerification(role: ProfileRole): ProfileVerification {
        check(!failVerification) { "offline" }
        return verification
    }
    override suspend fun submitEvidence(role: ProfileRole, type: String, fileName: String, mimeType: String, bytes: ByteArray) = ProfileVerification("PENDING", listOf(ProfileEvidence("evidence", fileName, type)))
    override suspend fun downloadEvidence(id: String) = byteArrayOf(1)
    override suspend fun getCategories(): List<ProviderSetupCategory> { if (failCategories) throw ProfileRequestException(404); return listOf(ProviderSetupCategory("plumbing", "Plumbing")) }
    override suspend fun getSelectedCategories() = emptySet<String>()
    override suspend fun saveCategories(ids: Set<String>): Set<String> { categoryWrites++; return ids }
    override suspend fun getAvailability() = ProviderWeeklyAvailability()
    override suspend fun saveAvailability(availability: ProviderWeeklyAvailability): ProviderWeeklyAvailability { availabilityWrites++; return availability }
    override suspend fun updateProfilePhoto(bytes: ByteArray, fileName: String, mimeType: String): ByteArray = bytes
    override suspend fun getProfilePhoto(): ByteArray? = null
    override suspend fun switchMarketplaceMode(mode: org.lenny.project.auth.domain.model.AccountRole) {}
    override suspend fun deleteAccount() {}
}
