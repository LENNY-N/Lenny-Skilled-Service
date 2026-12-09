package org.lenny.project.setup

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.domain.model.*
import org.lenny.project.setup.domain.model.*
import org.lenny.project.setup.domain.repository.ProviderSetupRepository
import org.lenny.project.setup.presentation.providerprofile.components.*
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ProviderSetupViewModelTest {
    @Test fun invalidProfileReportsEachFieldAndEditingClearsOnlyThatField() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = ProviderSetupFakeRepository()
        val model = ProviderSetupViewModel(repo, ProviderSetupFakeSession())
        try {
            advanceUntilIdle()
            fillProfile(model)
            model.onEvent(ProviderSetupUiEvent.NameChanged(""))
            model.onEvent(ProviderSetupUiEvent.BioChanged("Short"))
            model.onEvent(ProviderSetupUiEvent.PricingChanged(""))
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            val fields = model.uiState.value.profile.issues.map { it.field }
            assertTrue(fields.containsAll(listOf("fullName", "professionalDescription", "pricingSummary")))
            assertEquals(0, repo.profileWrites)
            model.onEvent(ProviderSetupUiEvent.NameChanged("Sara Tadesse"))
            val remaining = model.uiState.value.profile.issues.map { it.field }
            assertFalse("fullName" in remaining)
            assertTrue(remaining.containsAll(listOf("professionalDescription", "pricingSummary")))
        } finally { model.viewModelScope.cancel(); Dispatchers.resetMain() }
    }

    @Test
    fun profileSaveRetriesLocalProgressWithoutRepeatingConfirmedWritesOrReplacingTokens() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = ProviderSetupFakeRepository().apply { failNextAvailabilityProgress = true }
        val session = ProviderSetupFakeSession()
        val model = ProviderSetupViewModel(repo, session)
        try {
            advanceUntilIdle()
            fillProfile(model)
            model.onEvent(ProviderSetupUiEvent.EmailChanged("changed@example.com"))
            assertEquals("provider@example.com", model.uiState.value.profile.email)
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            advanceUntilIdle()
            assertEquals(1, repo.profileWrites)
            assertEquals(1, repo.categoryWrites)
            assertEquals(ProviderSetupError.SAVE_FAILED, model.uiState.value.profile.error)
            assertNull(model.takeNavigation())
            assertEquals(ProviderSetupStep.PROFILE, repo.progress.step)
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            advanceUntilIdle()
            assertEquals(1, repo.profileWrites)
            assertEquals(1, repo.categoryWrites)
            assertEquals(ProviderSetupNavigation.Step(ProviderSetupStep.AVAILABILITY), model.takeNavigation())
            assertNull(model.takeNavigation())
            assertEquals(ProviderSetupStep.AVAILABILITY, repo.progress.step)
            assertEquals("Sara Tadesse", session.currentUser.value?.fullName)
            assertEquals("+251911234567", session.currentUser.value?.phone)
            assertSame(session.originalSession, session.restoreSession())
            assertEquals(ProviderSetupDefaults("en", "bole", "Bole", setOf("bole"),
                ProviderExperienceRange.THREE_TO_FIVE, "plumbing"), repo.defaults)
        } finally { model.viewModelScope.cancel(); advanceUntilIdle(); Dispatchers.resetMain() }
    }

    @Test
    fun emailSignupKeepsPhoneOptionalLikeCustomerSetup() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = ProviderSetupFakeRepository()
        val model = ProviderSetupViewModel(repo, ProviderSetupFakeSession())
        try {
            advanceUntilIdle()
            fillProfile(model)
            model.onEvent(ProviderSetupUiEvent.PhoneChanged(""))
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            advanceUntilIdle()
            assertEquals(1, repo.profileWrites)
            assertNull(repo.profile?.phone)
            assertEquals(ProviderSetupNavigation.Step(ProviderSetupStep.AVAILABILITY), model.takeNavigation())
        } finally { model.viewModelScope.cancel(); advanceUntilIdle(); Dispatchers.resetMain() }
    }

    @Test
    fun phoneSignupPreservesAuthPhoneAndAllowsOptionalEmail() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = ProviderSetupFakeRepository()
        val session = ProviderSetupFakeSession().apply {
            currentUser.value = currentUser.value!!.copy(email = null, phone = "+251911234567")
        }
        val model = ProviderSetupViewModel(repo, session)
        try {
            advanceUntilIdle()
            fillProfile(model)
            model.onEvent(ProviderSetupUiEvent.PhoneChanged("0999999999"))
            model.onEvent(ProviderSetupUiEvent.EmailChanged("invalid-email"))
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            assertEquals(0, repo.profileWrites)
            assertTrue(model.uiState.value.profile.issues.any { it.field == "email" })

            model.onEvent(ProviderSetupUiEvent.EmailChanged(""))
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            advanceUntilIdle()
            assertEquals(1, repo.profileWrites)
            assertEquals("+251911234567", repo.profile?.phone)
            assertNull(repo.profile?.email)
        } finally { model.viewModelScope.cancel(); advanceUntilIdle(); Dispatchers.resetMain() }
    }

    @Test
    fun wholeFlowSavesEachStageAndSkipChecksCompletionWithoutUploading() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = ProviderSetupFakeRepository()
        val session = ProviderSetupFakeSession()
        val model = ProviderSetupViewModel(repo, session)
        try {
            advanceUntilIdle()
            fillProfile(model)
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            advanceUntilIdle()
            assertEquals(ProviderSetupNavigation.Step(ProviderSetupStep.AVAILABILITY), model.takeNavigation())
            model.onEvent(ProviderSetupUiEvent.AvailableChanged(true))
            model.onEvent(ProviderSetupUiEvent.DayChanged(ProviderWeekday.MONDAY, true))
            model.onEvent(ProviderSetupUiEvent.TimeChanged(ProviderWeekday.MONDAY, 0, "08:30 AM", "05:00 PM"))
            model.onEvent(ProviderSetupUiEvent.AvailabilityContinueClicked)
            advanceUntilIdle()
            assertEquals("08:30:00", repo.availability.ranges.single().startTime)
            assertEquals("17:00:00", repo.availability.ranges.single().endTime)
            assertEquals(ProviderSetupNavigation.Step(ProviderSetupStep.EXPERIENCE), model.takeNavigation())
            model.onEvent(ProviderSetupUiEvent.SummaryChanged("Renovations and repairs."))
            model.onEvent(ProviderSetupUiEvent.QualificationTitleChanged("Trade certificate"))
            model.onEvent(ProviderSetupUiEvent.QualificationIssuerChanged("TVET"))
            model.onEvent(ProviderSetupUiEvent.QualificationYearChanged("2021"))
            model.onEvent(ProviderSetupUiEvent.AddQualification)
            model.onEvent(ProviderSetupUiEvent.WorkTitleChanged("House renovation"))
            model.onEvent(ProviderSetupUiEvent.WorkDescriptionChanged("Replaced damaged pipes."))
            model.onEvent(ProviderSetupUiEvent.WorkImageUrlChanged("https://example.test/work.jpg"))
            model.onEvent(ProviderSetupUiEvent.AddWork)
            model.onEvent(ProviderSetupUiEvent.ExperienceContinueClicked)
            advanceUntilIdle()
            assertEquals(1, repo.experience.qualifications.size)
            assertEquals("Renovations and repairs.", repo.profile?.portfolioSummary)
            assertEquals(listOf(ProviderQualification("Trade certificate", "TVET", 2021)), repo.profile?.qualifications)
            assertEquals(listOf(ProviderPreviousWork("House renovation", "Replaced damaged pipes.", "https://example.test/work.jpg")), repo.profile?.previousWork)
            assertEquals(ProviderSetupNavigation.Step(ProviderSetupStep.VERIFICATION), model.takeNavigation())
            model.onEvent(ProviderSetupUiEvent.VerificationSubmitClicked)
            assertEquals(ProviderSetupError.ID_REQUIRED, model.uiState.value.verification.error)
            assertEquals(ProviderSetupStep.VERIFICATION, repo.progress.step)
            model.onEvent(ProviderSetupUiEvent.VerificationSubmitClicked)
            advanceUntilIdle()
            assertEquals(ProviderSetupStep.VERIFICATION, repo.progress.step)
            assertEquals(0, repo.finishes)
            assertEquals(0, repo.uploads)
            assertNull(model.takeNavigation())
            assertFalse(session.currentUser.value!!.contactVerification.emailVerified)
        } finally { model.viewModelScope.cancel(); advanceUntilIdle(); Dispatchers.resetMain() }
    }

    @Test
    fun emptyCategoriesAndFailedProfileLoadsCannotBeSubmittedEvenAfterEditing() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = ProviderSetupFakeRepository().apply { categories = emptyList() }
        val model = ProviderSetupViewModel(repo, ProviderSetupFakeSession())
        try {
            advanceUntilIdle()
            fillProfile(model)
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            assertEquals(ProviderSetupError.OPTIONS_FAILED, model.uiState.value.profile.error)
            assertEquals(0, repo.profileWrites)
            repo.categories = listOf(ProviderSetupCategory("plumbing", "Plumbing"))
            repo.failProfileLoad = true
            model.onEvent(ProviderSetupUiEvent.RetryLoad)
            advanceUntilIdle()
            fillProfile(model)
            assertTrue(model.uiState.value.profile.loadFailed)
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            assertEquals(ProviderSetupError.LOAD_FAILED, model.uiState.value.profile.error)
            assertEquals(0, repo.profileWrites)
        } finally { model.viewModelScope.cancel(); advanceUntilIdle(); Dispatchers.resetMain() }
    }

    @Test
    fun resumedDraftRestoresSavedStepAvailabilityAndExperienceWithFreshFileSelection() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = ProviderSetupFakeRepository().apply {
            profile = ProviderProfessionalProfile("Sara Tadesse", "provider@example.com", "+251911234567", 4,
                listOf("Repairs"), "Bole", "ETB 450", "Experienced professional providing repairs.")
            defaults = ProviderSetupDefaults("am", "bole", "Bole")
            progress = ProviderSetupProgress(ProviderSetupStep.EXPERIENCE)
            availability = ProviderWeeklyAvailability(true, listOf(ProviderTimeRange(ProviderWeekday.MONDAY, "08:00:00", "17:00:00")))
            experience = ProviderExperienceDraft("Saved portfolio", listOf(ProviderQualification("Certificate", "TVET")))
        }
        val session = ProviderSetupFakeSession().apply {
            currentUser.value = currentUser.value!!.copy(email = null, phone = "+251911234567")
        }
        val model = ProviderSetupViewModel(repo, session)
        try {
            advanceUntilIdle()
            val state = model.uiState.value
            assertEquals(ProviderSetupStep.EXPERIENCE, state.currentStep)
            assertEquals("am", state.profile.language)
            assertEquals("provider@example.com", state.profile.email)
            assertTrue(state.profile.phoneProvidedByAuth)
            assertFalse(state.profile.emailProvidedByAuth)
            assertEquals(repo.experience, state.experience.draft)
            assertTrue(state.availability.days.first().enabled)
            assertEquals("08:00:00", state.availability.days.first().ranges.single().start)
            assertNull(state.verification.identity)
            assertTrue(state.verification.supportingDocuments.isEmpty())
            model.onEvent(ProviderSetupUiEvent.BackClicked(ProviderSetupStep.EXPERIENCE))
            assertEquals(ProviderSetupNavigation.Step(ProviderSetupStep.AVAILABILITY), model.takeNavigation())
            assertEquals(ProviderSetupStep.EXPERIENCE, repo.progress.step)
        } finally { model.viewModelScope.cancel(); advanceUntilIdle(); Dispatchers.resetMain() }
    }

    @Test
    fun availabilityRejectsOverlapsAndInvalidTimesBeforeAnyWrite() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = ProviderSetupFakeRepository()
        val model = ProviderSetupViewModel(repo, ProviderSetupFakeSession())
        try {
            advanceUntilIdle()
            model.onEvent(ProviderSetupUiEvent.AvailableChanged(true))
            model.onEvent(ProviderSetupUiEvent.DayChanged(ProviderWeekday.MONDAY, true))
            model.onEvent(ProviderSetupUiEvent.AddTimeRange(ProviderWeekday.MONDAY))
            model.onEvent(ProviderSetupUiEvent.AvailabilityContinueClicked)
            assertEquals(ProviderSetupError.INVALID_AVAILABILITY, model.uiState.value.availability.error)
            assertEquals(0, repo.availabilityWrites)
            model.onEvent(ProviderSetupUiEvent.TimeChanged(ProviderWeekday.MONDAY, 1, "17:00", "19:00"))
            model.onEvent(ProviderSetupUiEvent.AvailabilityContinueClicked)
            advanceUntilIdle()
            assertEquals(1, repo.availabilityWrites)
            assertEquals(ProviderSetupNavigation.Step(ProviderSetupStep.EXPERIENCE), model.takeNavigation())
        } finally { model.viewModelScope.cancel(); advanceUntilIdle(); Dispatchers.resetMain() }
    }

    @Test
    fun restoredChoicesSaveBackendIdsCoverageAndRememberTheChosenExperienceRange() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = ProviderSetupFakeRepository().apply {
            districts = listOf(ServiceArea("bole", "Bole"), ServiceArea("yeka", "Yeka"))
            categories = listOf(ProviderSetupCategory("plumbing", "Plumbing"), ProviderSetupCategory("electrical", "Electrical"))
        }
        val session = ProviderSetupFakeSession()
        val model = ProviderSetupViewModel(repo, session)
        var reopened: ProviderSetupViewModel? = null
        try {
            advanceUntilIdle()
            fillProfile(model)
            model.onEvent(ProviderSetupUiEvent.PrimaryCategoryChanged("electrical"))
            model.onEvent(ProviderSetupUiEvent.ExperienceRangeChanged(ProviderExperienceRange.FIVE_TO_NINE))
            model.onEvent(ProviderSetupUiEvent.CoverageChanged(setOf("bole", "yeka")))
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            advanceUntilIdle()
            assertEquals(setOf("electrical"), repo.selectedCategories)
            assertEquals(5, repo.profile?.experienceYears)
            assertEquals("Bole, Yeka", repo.profile?.serviceArea)
            assertEquals(setOf("bole", "yeka"), repo.defaults.coverageAreaIds)
            assertEquals(ProviderExperienceRange.FIVE_TO_NINE, repo.defaults.experienceRange)
            assertEquals("electrical", repo.defaults.primaryCategoryId)
            val next = ProviderSetupViewModel(repo, session)
            reopened = next
            advanceUntilIdle()
            assertEquals(ProviderExperienceRange.FIVE_TO_NINE, next.uiState.value.profile.experienceRange)
            assertEquals("5", next.uiState.value.profile.experienceYears)
            assertEquals("electrical", next.uiState.value.profile.primaryCategoryId)
            assertEquals(setOf("bole", "yeka"), next.uiState.value.profile.coverageAreaIds)
            next.onEvent(ProviderSetupUiEvent.AllCoverageChanged(true))
            next.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            advanceUntilIdle()
            assertEquals("All Addis Ababa", repo.profile?.serviceArea)
            assertTrue(repo.defaults.coversAllAreas)
        } finally {
            model.viewModelScope.cancel(); reopened?.viewModelScope?.cancel()
            advanceUntilIdle(); Dispatchers.resetMain()
        }
    }

    @Test
    fun rangeChoiceRetainsAnExistingExactYearAndRejectsUnknownCoverageIds() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val model = ProviderSetupViewModel(ProviderSetupFakeRepository(), ProviderSetupFakeSession())
        try {
            advanceUntilIdle()
            model.onEvent(ProviderSetupUiEvent.ExperienceYearsChanged("7"))
            model.onEvent(ProviderSetupUiEvent.ExperienceRangeChanged(ProviderExperienceRange.FIVE_TO_NINE))
            assertEquals("7", model.uiState.value.profile.experienceYears)
            model.onEvent(ProviderSetupUiEvent.ExperienceRangeChanged(ProviderExperienceRange.TEN_PLUS))
            assertEquals("10", model.uiState.value.profile.experienceYears)
            model.onEvent(ProviderSetupUiEvent.CoverageChanged(setOf("unknown-district")))
            assertTrue(model.uiState.value.profile.coverageAreaIds.isEmpty())
        } finally { model.viewModelScope.cancel(); advanceUntilIdle(); Dispatchers.resetMain() }
    }

    @Test
    fun timeNormalizationHandlesNoonMidnightSecondsAndInvalidValues() {
        assertEquals("00:00:00", normalizeProviderTime("12:00 AM"))
        assertEquals("12:00:00", normalizeProviderTime("12:00 PM"))
        assertEquals("17:35:20", normalizeProviderTime("17:35:20"))
        assertNull(normalizeProviderTime("24:00"))
        assertNull(normalizeProviderTime("08:70"))
        assertNull(normalizeProviderTime("00:30 AM"))
    }

    @Test fun missingPhotoBlocksProfileAndRestoredVerification() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = ProviderSetupFakeRepository().apply {
            storedPhoto = null
            progress = ProviderSetupProgress(ProviderSetupStep.VERIFICATION)
        }
        val model = ProviderSetupViewModel(repo, ProviderSetupFakeSession())
        try {
            advanceUntilIdle()
            assertEquals(ProviderSetupNavigation.Step(ProviderSetupStep.PROFILE), model.takeNavigation())
            fillProfile(model)
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            advanceUntilIdle()
            assertTrue(model.uiState.value.profile.issues.any { it.field == "photo" })
            assertEquals(0, repo.profileWrites)
            assertEquals(0, repo.finishes)
        } finally { model.viewModelScope.cancel(); Dispatchers.resetMain() }
    }

    @Test fun dobUnder18AndMissingGenderBlockProviderContinue() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = ProviderSetupFakeRepository()
        val model = ProviderSetupViewModel(repo, ProviderSetupFakeSession())
        try {
            advanceUntilIdle()
            fillProfile(model)
            val todayYear = org.lenny.project.jobs.presentation.addisDate().substringBefore("-").toInt()
            model.onEvent(ProviderSetupUiEvent.DateOfBirthChanged("${todayYear - 17}-01-01"))
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            assertTrue(model.uiState.value.profile.issues.any { it.field == "dateOfBirth" })
            assertEquals(0, repo.profileWrites)
        } finally { model.viewModelScope.cancel(); Dispatchers.resetMain() }
    }

    private fun fillProfile(model: ProviderSetupViewModel) {
        model.onEvent(ProviderSetupUiEvent.NameChanged("Sara Tadesse"))
        model.onEvent(ProviderSetupUiEvent.PhoneChanged("0911234567"))
        model.onEvent(ProviderSetupUiEvent.DateOfBirthChanged("1995-04-12"))
        model.onEvent(ProviderSetupUiEvent.GenderChanged(org.lenny.project.setup.components.Gender.FEMALE))
        model.onEvent(ProviderSetupUiEvent.DistrictChanged(ServiceArea("bole", "Bole")))
        model.onEvent(ProviderSetupUiEvent.CategoryChanged("plumbing"))
        model.onEvent(ProviderSetupUiEvent.ExperienceYearsChanged("4"))
        model.onEvent(ProviderSetupUiEvent.PricingChanged("Starting at ETB 450"))
        model.onEvent(ProviderSetupUiEvent.BioChanged("Experienced professional providing plumbing repairs."))
    }
}

internal class ProviderSetupFakeSession : SessionManager {
    val originalSession = AuthSession("Bearer", "access-token", "future", "refresh-token", "future")
    override val currentUser = MutableStateFlow<User?>(User("provider", "provider@example.com", AccountStatus.ACTIVE,
        setOf(AccountRole.SERVICE_PROVIDER)))
    override suspend fun getAccessToken() = originalSession.accessToken
    override suspend fun restoreSession() = originalSession
    override suspend fun restoreUser(): User? = currentUser.value
    override suspend fun saveSession(user: User, session: AuthSession) { check(session === originalSession); currentUser.value = user }
    override suspend fun clearSession() { currentUser.value = null }
}

internal class ProviderSetupFakeRepository : ProviderSetupRepository {
    var profile: ProviderProfessionalProfile? = null
    var categories = listOf(ProviderSetupCategory("plumbing", "Plumbing"))
    var districts = listOf(ServiceArea("bole", "Bole"))
    var selectedCategories = emptySet<String>()
    var availability = ProviderWeeklyAvailability()
    var experience = ProviderExperienceDraft()
    var defaults = ProviderSetupDefaults()
    var progress = ProviderSetupProgress()
    var profileWrites = 0
    var categoryWrites = 0
    var availabilityWrites = 0
    var uploads = 0
    var finishes = 0
    var failNextAvailabilityProgress = false
    var failProfileLoad = false
    override suspend fun getDefaults() = defaults
    override suspend fun saveDefaults(defaults: ProviderSetupDefaults) { this.defaults = defaults }
    override suspend fun getExperienceDraft() = experience
    override suspend fun saveExperienceDraft(draft: ProviderExperienceDraft) { experience = draft }
    override suspend fun getProgress() = progress
    override suspend fun saveProgress(step: ProviderSetupStep) {
        if (step == ProviderSetupStep.AVAILABILITY && failNextAvailabilityProgress) {
            failNextAvailabilityProgress = false; error("Local preferences unavailable")
        }
        progress = progress.copy(step = step)
    }
    var failCompletion = false
    var failUpload = false
    var uploadedEvidence: List<ProviderEvidence> = emptyList()
    override suspend fun finishSetup() {
        finishes++
        check(!failCompletion) { "Backend setup is incomplete" }
        progress = ProviderSetupProgress()
    }
    override suspend fun getDistricts() = districts
    override suspend fun getCategories(language: String) = categories
    override suspend fun getSelectedCategories() = selectedCategories
    override suspend fun saveCategories(ids: Set<String>) { categoryWrites++; selectedCategories = ids }
    var storedPhoto: ByteArray? = byteArrayOf(1, 2, 3)
    override suspend fun getProfile(): ProviderProfessionalProfile? {
        check(!failProfileLoad)
        val saved = profile ?: ProviderProfessionalProfile("", "", null, 0, emptyList(), "", "", "")
        return saved.copy(profilePhotoBytes = storedPhoto)
    }
    override suspend fun saveProfile(profile: ProviderProfessionalProfile): ProviderProfessionalProfile { profileWrites++; this.profile = profile; return profile }
    var photoUploads = 0
    var failPhotoUpload = false
    override suspend fun uploadProfilePhoto(bytes: ByteArray, fileName: String, mimeType: String) {
        photoUploads++
        check(!failPhotoUpload) { "Photo upload failed" }
        storedPhoto = bytes
    }
    var previousWorkUploads = 0
    var failPreviousWorkUpload = false
    override suspend fun uploadPreviousWork(
        title: String,
        description: String,
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): ProviderPreviousWork {
        previousWorkUploads++
        check(!failPreviousWorkUpload) { "Previous work upload failed" }
        return ProviderPreviousWork(title, description, "https://example.test/previous-work/$previousWorkUploads.jpg")
    }
    override suspend fun getAvailability() = availability
    override suspend fun saveAvailability(availability: ProviderWeeklyAvailability): ProviderWeeklyAvailability { availabilityWrites++; this.availability = availability; return availability }
    override suspend fun submitVerification(evidence: List<ProviderEvidence>) {
        uploads++
        check(!failUpload) { "Upload failed" }
        uploadedEvidence = evidence
    }
}
