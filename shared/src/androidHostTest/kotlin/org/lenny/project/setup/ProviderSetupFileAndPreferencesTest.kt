package org.lenny.project.setup

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.lifecycle.viewModelScope
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.PlatformFile
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.lenny.project.auth.core.preferences.*
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.setup.domain.model.*
import org.lenny.project.setup.presentation.providerprofile.components.*
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ProviderSetupFileAndPreferencesTest {
    @Test fun requiredPhotoMustUploadBeforeContinuingAndCanRetry() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val file = File.createTempFile("provider-profile-", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val repo = ProviderSetupFakeRepository().apply { storedPhoto = null; failPhotoUpload = true }
        val model = ProviderSetupViewModel(repo, ProviderSetupFakeSession())
        try {
            advanceUntilIdle()
            model.onEvent(ProviderSetupUiEvent.NameChanged("Sara Tadesse"))
            model.onEvent(ProviderSetupUiEvent.PhoneChanged("0911234567"))
            model.onEvent(ProviderSetupUiEvent.DateOfBirthChanged("1995-04-12"))
            model.onEvent(ProviderSetupUiEvent.GenderChanged(org.lenny.project.setup.components.Gender.FEMALE))
            model.onEvent(ProviderSetupUiEvent.DistrictChanged(ServiceArea("bole", "Bole")))
            model.onEvent(ProviderSetupUiEvent.CategoryChanged("plumbing"))
            model.onEvent(ProviderSetupUiEvent.ExperienceYearsChanged("4"))
            model.onEvent(ProviderSetupUiEvent.PricingChanged("Starting at ETB 450"))
            model.onEvent(ProviderSetupUiEvent.BioChanged("Experienced professional providing plumbing repairs."))
            model.onEvent(ProviderSetupUiEvent.PhotoChanged(PlatformFile(file)))
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            model.uiState.first { !it.profile.isSaving }
            assertFalse(model.uiState.value.profile.hasUploadedPhoto)
            assertNull(model.takeNavigation())
            assertEquals(ProviderSetupStep.PROFILE, repo.progress.step)
            repo.failPhotoUpload = false
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            model.uiState.first { !it.profile.isSaving }
            assertTrue(model.uiState.value.profile.hasUploadedPhoto)
            assertEquals(ProviderSetupNavigation.Step(ProviderSetupStep.AVAILABILITY), model.takeNavigation())
            assertEquals(2, repo.photoUploads)
        } finally { model.viewModelScope.cancel(); file.delete(); Dispatchers.resetMain() }
    }

    @Test
    fun experienceAttachmentsFollowTheirEntryAndOnlyConfirmedFilesAreSubmitted() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val certificate = File.createTempFile("provider-certificate-", ".pdf").apply { writeText("%PDF-certificate") }
        val photo = File.createTempFile("provider-work-", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val repo = ProviderSetupFakeRepository().apply {
            profile = ProviderProfessionalProfile(
                "Sara Tadesse", "provider@example.com", null, 4,
                listOf("Repairs"), "Bole", "ETB 450", "Experienced professional providing repairs."
            )
            progress = ProviderSetupProgress(ProviderSetupStep.EXPERIENCE)
        }
        val model = ProviderSetupViewModel(repo, ProviderSetupFakeSession())

        fun pick(file: File) {
            model.onEvent(ProviderSetupUiEvent.PickExperienceAttachment)
            val request = requireNotNull(model.takeFileRequest())
            model.onEvent(ProviderSetupUiEvent.DocumentSelected(request.kind, PlatformFile(file), editorId = request.editorId))
        }

        try {
            advanceUntilIdle()
            model.onEvent(ProviderSetupUiEvent.ShowQualificationForm(true))
            model.onEvent(ProviderSetupUiEvent.QualificationTitleChanged("First qualification"))
            model.onEvent(ProviderSetupUiEvent.AddQualification)
            model.onEvent(ProviderSetupUiEvent.ShowQualificationForm(true))
            model.onEvent(ProviderSetupUiEvent.QualificationTitleChanged("Second qualification"))
            model.onEvent(ProviderSetupUiEvent.QualificationIssuerChanged("TVET"))
            pick(certificate)
            assertTrue(model.uiState.value.verification.supportingDocuments.isEmpty())
            model.onEvent(ProviderSetupUiEvent.AddQualification)
            model.onEvent(ProviderSetupUiEvent.RemoveQualification(0))
            assertEquals(0, model.uiState.value.verification.supportingDocuments.single().entryIndex)

            model.onEvent(ProviderSetupUiEvent.EditQualification(0))
            assertEquals(certificate.name, model.uiState.value.experience.attachmentEditor?.files?.single()?.name)
            model.onEvent(ProviderSetupUiEvent.RemoveExperienceAttachment(0))
            model.onEvent(ProviderSetupUiEvent.ShowQualificationForm(false))
            assertEquals(certificate.name, model.uiState.value.verification.supportingDocuments.single().name)

            model.onEvent(ProviderSetupUiEvent.ShowWorkForm(true))
            model.onEvent(ProviderSetupUiEvent.WorkTitleChanged("Pipe repair"))
            model.onEvent(ProviderSetupUiEvent.WorkDescriptionChanged("Repaired the damaged pipe."))
            pick(photo)
            pick(photo)
            model.onEvent(ProviderSetupUiEvent.AddWork)
            val photoEntries = model.uiState.value.verification.supportingDocuments
                .filter { it.kind == ProviderDocumentKind.WORK_PHOTO }
            assertEquals(listOf(0, 0), photoEntries.map { it.entryIndex })
            model.onEvent(ProviderSetupUiEvent.RemoveWork(0))
            assertEquals(ProviderDocumentKind.QUALIFICATION, model.uiState.value.verification.supportingDocuments.single().kind)

            model.onEvent(ProviderSetupUiEvent.ShowWorkForm(true))
            model.onEvent(ProviderSetupUiEvent.WorkTitleChanged("Sink install"))
            model.onEvent(ProviderSetupUiEvent.WorkDescriptionChanged("Installed new sink."))
            pick(photo)
            model.onEvent(ProviderSetupUiEvent.AddWork)
            model.onEvent(ProviderSetupUiEvent.ExperienceContinueClicked)
            model.uiState.first { !it.experience.isSaving }
            assertEquals(1, repo.previousWorkUploads)
            assertEquals(
                listOf(ProviderPreviousWork("Sink install", "Installed new sink.", "https://example.test/previous-work/1.jpg")),
                repo.profile?.previousWork
            )
            model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.IDENTITY, PlatformFile(certificate)))
            model.onEvent(ProviderSetupUiEvent.VerificationSubmitClicked)
            model.uiState.first { !it.verification.isSubmitting }
            assertEquals(listOf("Government ID", "QUALIFICATION"), repo.uploadedEvidence.map { it.type })
            assertEquals(1, repo.uploads)
        } finally {
            model.viewModelScope.cancel()
            advanceUntilIdle()
            Dispatchers.resetMain()
            certificate.delete()
            photo.delete()
        }
    }

    @Test
    fun selectedDocumentsAreValidatedReplacedAndUploadedBeforeCompletion() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val file = File.createTempFile("provider-document-", ".pdf").apply { writeText("%PDF-test-document") }
        val invalid = File.createTempFile("provider-invalid-", ".exe").apply { writeText("invalid") }
        val repo = ProviderSetupFakeRepository().apply {
            profile = ProviderProfessionalProfile("Sara Tadesse", "provider@example.com", "+251911234567", 4,
                listOf("Repairs"), "Bole", "ETB 450", "Experienced professional providing repairs.",
                dateOfBirth = "1995-04-12", gender = "FEMALE")
            progress = ProviderSetupProgress(ProviderSetupStep.VERIFICATION)
        }
        val model = ProviderSetupViewModel(repo, ProviderSetupFakeSession())
        try {
            advanceUntilIdle()
            model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.IDENTITY, PlatformFile(file)))
            assertEquals(file.name, model.uiState.value.verification.identity?.name)
            model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.IDENTITY, PlatformFile(invalid)))
            assertEquals(ProviderSetupError.INVALID_DOCUMENT, model.uiState.value.verification.error)
            assertEquals(file.name, model.uiState.value.verification.identity?.name)
            model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.WORK_PHOTO, PlatformFile(file)))
            assertEquals(ProviderSetupError.INVALID_DOCUMENT, model.uiState.value.verification.error)
            repeat(9) { model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.CV, PlatformFile(file))) }
            model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.CV, PlatformFile(file)))
            assertEquals(9, model.uiState.value.verification.supportingDocuments.size)
            assertEquals(ProviderSetupError.TOO_MANY_DOCUMENTS, model.uiState.value.verification.error)
            model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.QUALIFICATION, PlatformFile(file), replaceIndex = 0))
            assertEquals(9, model.uiState.value.verification.supportingDocuments.size)
            assertEquals(ProviderDocumentKind.QUALIFICATION, model.uiState.value.verification.supportingDocuments.first().kind)
            model.onEvent(ProviderSetupUiEvent.VerificationSubmitClicked)
            model.onEvent(ProviderSetupUiEvent.VerificationSubmitClicked)
            model.uiState.first { !it.verification.isSubmitting }
            assertEquals(1, repo.finishes)
            assertEquals(1, repo.uploads)
            assertEquals(10, repo.uploadedEvidence.size)
            assertEquals("application/pdf", repo.uploadedEvidence.first().mimeType)
            assertEquals("%PDF-test-document", repo.uploadedEvidence.first().bytes.decodeToString())
            assertEquals(ProviderSetupNavigation.Finished, model.takeNavigation())
        } finally {
            model.viewModelScope.coroutineContext[Job]?.cancelAndJoin(); advanceUntilIdle(); Dispatchers.resetMain()
            file.delete(); invalid.delete()
        }
    }

    @Test
    fun failedUploadCannotFinishAndConfirmedUploadIsReusedWhenCompletionRetries() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val file = File.createTempFile("provider-retry-", ".pdf").apply { writeText("%PDF-test-document") }
        val repo = ProviderSetupFakeRepository().apply {
            profile = ProviderProfessionalProfile("Sara Tadesse", "provider@example.com", null, 4,
                listOf("Repairs"), "Bole", "ETB 450", "Experienced professional providing repairs.")
            progress = ProviderSetupProgress(ProviderSetupStep.VERIFICATION)
            failUpload = true
            failCompletion = true
        }
        val model = ProviderSetupViewModel(repo, ProviderSetupFakeSession())
        try {
            advanceUntilIdle()
            model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.IDENTITY, PlatformFile(file)))
            model.onEvent(ProviderSetupUiEvent.VerificationSubmitClicked)
            model.uiState.first { !it.verification.isSubmitting }
            assertEquals(1, repo.uploads)
            assertEquals(0, repo.finishes)
            assertNull(model.takeNavigation())
            assertFalse(model.uiState.value.verification.isSubmitting)
            assertNotNull(model.uiState.value.verification.error)
            repo.failUpload = false
            model.onEvent(ProviderSetupUiEvent.VerificationSubmitClicked)
            model.uiState.first { !it.verification.isSubmitting }
            assertEquals(2, repo.uploads)
            assertEquals(1, repo.finishes)
            assertEquals(ProviderSetupStep.VERIFICATION, repo.progress.step)
            assertNull(model.takeNavigation())
            repo.failCompletion = false
            model.onEvent(ProviderSetupUiEvent.VerificationSubmitClicked)
            model.uiState.first { !it.verification.isSubmitting }
            assertEquals(2, repo.uploads)
            assertEquals(2, repo.finishes)
            assertEquals(ProviderSetupNavigation.Finished, model.takeNavigation())
        } finally {
            model.viewModelScope.coroutineContext[Job]?.cancelAndJoin(); advanceUntilIdle(); Dispatchers.resetMain()
            file.delete()
        }
    }

    @Test
    fun profilePhotoIsValidatedAndUploadedBeforeContinuing() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val photo = File.createTempFile("provider-photo-", ".png").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val invalid = File.createTempFile("provider-not-photo-", ".pdf").apply { writeText("%PDF") }
        val repo = ProviderSetupFakeRepository().apply {
            profile = ProviderProfessionalProfile("Sara Tadesse", "provider@example.com", "+251911234567", 4,
                listOf("Repairs"), "Bole", "ETB 450", "Experienced professional providing repairs.",
                dateOfBirth = "1995-04-12", gender = "FEMALE")
            selectedCategories = setOf("plumbing")
            defaults = ProviderSetupDefaults("en", "bole", "Bole")
        }
        val model = ProviderSetupViewModel(repo, ProviderSetupFakeSession())
        try {
            advanceUntilIdle()
            model.onEvent(ProviderSetupUiEvent.PhotoChanged(PlatformFile(photo)))
            assertEquals(photo.name, model.uiState.value.profile.photo?.name)
            model.onEvent(ProviderSetupUiEvent.PhotoChanged(PlatformFile(invalid)))
            assertEquals(ProviderSetupError.INVALID_PHOTO, model.uiState.value.profile.photoError)
            assertEquals(photo.name, model.uiState.value.profile.photo?.name)
            model.onEvent(ProviderSetupUiEvent.PhotoChanged(PlatformFile(photo)))
            model.onEvent(ProviderSetupUiEvent.ProfileContinueClicked)
            model.uiState.first { !it.profile.isSaving }
            assertEquals(ProviderSetupNavigation.Step(ProviderSetupStep.AVAILABILITY), model.takeNavigation())
            assertEquals(photo.name, model.uiState.value.profile.photo?.name)
            assertEquals(1, repo.photoUploads)
            assertEquals(0, repo.uploads)
            model.onEvent(ProviderSetupUiEvent.PhotoChanged(null))
            assertNull(model.uiState.value.profile.photo)
            assertNull(model.uiState.value.profile.photoError)
        } finally {
            model.viewModelScope.coroutineContext[Job]?.cancelAndJoin(); advanceUntilIdle(); Dispatchers.resetMain()
            photo.delete(); invalid.delete()
        }
    }

    @Test
    fun providerDefaultsAndExperiencePersistPerAccountAndDoNotOverwriteCustomerKeys() = runTest {
        // The Android DataStore disk implementation relies on POSIX replacement renames,
        // which cannot be exercised by this Windows JVM host. Test the real preference
        // implementations against a snapshot-capable DataStore contract instead.
        val store = ProviderTestPreferencesStore()
        run {
            val provider = ProviderSetupPreferencesImpl(store)
            val customer = CustomerSetupPreferencesImpl(store)
            val app = AppPreferencesImpl(store)
            customer.saveDefaults("one", CustomerSetupDefaults("en", ServiceArea("yeka", "Yeka")))
            val providerDefaults = ProviderSetupDefaults("am", "bole", "Bole", setOf("bole", "yeka"),
                ProviderExperienceRange.FIVE_TO_NINE, "plumbing", coversAllAreas = true)
            provider.saveDefaults("one", providerDefaults)
            val draft = ProviderExperienceDraft("Portfolio", listOf(ProviderQualification("Certificate", "TVET")),
                listOf(ProviderPreviousWork("Renovation", "Pipe installation")))
            provider.saveExperienceDraft("one", draft)
            app.saveProviderSetupStep("one", ProviderSetupStep.EXPERIENCE)
            assertFalse(app.isSetupComplete("one", AccountRole.CUSTOMER))
            assertFalse(app.isSetupComplete("one", AccountRole.SERVICE_PROVIDER))
            app.setSetupComplete("one", AccountRole.CUSTOMER, true)
            val restoredStore = ProviderTestPreferencesStore(store.data.value)
            val reopened = ProviderSetupPreferencesImpl(restoredStore)
            val reopenedApp = AppPreferencesImpl(restoredStore)
            assertEquals(providerDefaults, reopened.getDefaults("one"))
            assertEquals(draft, reopened.getExperienceDraft("one"))
            assertEquals(ProviderSetupStep.EXPERIENCE, reopenedApp.getProviderSetupStep("one"))
            assertTrue(reopenedApp.isSetupComplete("one", AccountRole.CUSTOMER))
            assertFalse(reopenedApp.isSetupComplete("one", AccountRole.SERVICE_PROVIDER))
            assertFalse(reopenedApp.isSetupComplete("two", AccountRole.CUSTOMER))
            assertEquals(CustomerSetupDefaults("en", ServiceArea("yeka", "Yeka")), customer.getDefaults("one"))
            assertEquals(ProviderSetupDefaults(), reopened.getDefaults("two"))
            assertEquals(ProviderExperienceDraft(), reopened.getExperienceDraft("two"))
            assertNull(app.getProviderSetupStep("two"))
        }
    }
}

private class ProviderTestPreferencesStore(initial: Preferences = emptyPreferences()) : DataStore<Preferences> {
    override val data: StateFlow<Preferences> get() = state
    private val state = MutableStateFlow(initial)
    private val mutex = Mutex()
    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences = mutex.withLock {
        transform(state.value).also { state.value = it }
    }
}
