package org.lenny.project.setup

import androidx.lifecycle.viewModelScope
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.readBytes
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.setup.data.repository.ProviderAttachmentRepositoryImpl
import org.lenny.project.setup.domain.model.ProviderSetupProgress
import org.lenny.project.setup.domain.repository.ProviderAttachmentDraft
import org.lenny.project.setup.domain.repository.SavedProviderAttachment
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel
import org.lenny.project.setup.presentation.providerprofile.components.*
import kotlin.test.*

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ProviderAttachmentPersistenceTest {
    @Test fun restartRestoresCvAndUnfinishedCertificateThenRetriesTheCompleteUpload() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val directory = kotlin.io.path.createTempDirectory("provider-attachments-").toFile()
        val source = File(directory, "resume.pdf").apply { writeText("%PDF-original") }
        val bytes = source.readBytes()
        val root = File(directory, "private")
        val repository = ProviderSetupFakeRepository().apply {
            progress = ProviderSetupProgress(ProviderSetupStep.EXPERIENCE)
        }
        val store = ProviderAttachmentRepositoryImpl { PlatformFile(root) }
        var model = ProviderSetupViewModel(repository, ProviderSetupFakeSession(), store)
        suspend fun select(kind: ProviderDocumentKind, editorId: Int? = null) {
            model.onEvent(ProviderSetupUiEvent.DocumentSelected(kind, PlatformFile(source), editorId = editorId))
            model.uiState.first { !it.verification.isStaging }
        }
        try {
            model.uiState.first { !it.isInitializing }
            select(ProviderDocumentKind.CV)
            model.onEvent(ProviderSetupUiEvent.ShowQualificationForm(true))
            model.onEvent(ProviderSetupUiEvent.QualificationTitleChanged("Trade certificate"))
            select(ProviderDocumentKind.QUALIFICATION, model.uiState.value.experience.attachmentEditor!!.id)
            model.viewModelScope.cancel()
            source.delete() // The original picker file is no longer available.
            repository.progress = ProviderSetupProgress(ProviderSetupStep.VERIFICATION)

            model = ProviderSetupViewModel(repository, ProviderSetupFakeSession(), ProviderAttachmentRepositoryImpl { PlatformFile(root) })
            model.uiState.first { !it.isInitializing }
            assertEquals(ProviderSetupStep.EXPERIENCE, model.uiState.value.currentStep)
            assertEquals("Trade certificate", model.uiState.value.experience.qualificationTitle)
            assertContentEquals(bytes, model.uiState.value.verification.supportingDocuments.single().file.readBytes())
            assertContentEquals(bytes, model.uiState.value.experience.attachmentEditor!!.files.single().file.readBytes())
            model.onEvent(ProviderSetupUiEvent.ExperienceContinueClicked)
            assertEquals(ProviderSetupError.UNSAVED_ATTACHMENT, model.uiState.value.experience.error)
            assertEquals(ProviderSetupStep.EXPERIENCE, model.uiState.value.currentStep)

            model.onEvent(ProviderSetupUiEvent.AddQualification)
            model.onEvent(ProviderSetupUiEvent.ExperienceContinueClicked)
            model.uiState.first { !it.experience.isSaving }
            assertEquals(ProviderSetupStep.VERIFICATION, model.uiState.value.currentStep)
            source.writeBytes(bytes)
            select(ProviderDocumentKind.IDENTITY)
            repository.failUpload = true
            model.onEvent(ProviderSetupUiEvent.VerificationSubmitClicked)
            model.uiState.first { !it.verification.isSubmitting }
            assertEquals(3, store.load("provider")!!.documents.size)

            repository.failUpload = false
            model.onEvent(ProviderSetupUiEvent.VerificationSubmitClicked)
            model.uiState.first { !it.verification.isSubmitting }
            assertEquals(listOf("Government ID", "CV", "QUALIFICATION"), repository.uploadedEvidence.map { it.type })
            assertTrue(repository.uploadedEvidence.all { it.fileName == "resume.pdf" && it.bytes.contentEquals(bytes) })
            assertNull(store.load("provider"))
        } finally {
            model.viewModelScope.cancel()
            directory.deleteRecursively()
            Dispatchers.resetMain()
        }
    }

    @Test fun manifestsAreAccountScopedAndRemovalDeletesOnlyUnreferencedCopies() = runTest {
        val directory = kotlin.io.path.createTempDirectory("provider-drafts-").toFile()
        val store = ProviderAttachmentRepositoryImpl { PlatformFile(directory) }
        try {
            val first = store.stage("first", "cv.pdf", byteArrayOf(1, 2, 3))
            val second = store.stage("second", "cv.pdf", byteArrayOf(4, 5, 6))
            store.save("first", ProviderAttachmentDraft(documents = listOf(SavedProviderAttachment(first, "CV", "cv.pdf", 3))))
            store.save("second", ProviderAttachmentDraft(documents = listOf(SavedProviderAttachment(second, "CV", "cv.pdf", 3))))
            store.save("first", ProviderAttachmentDraft())
            assertFalse(File(store.filePath("first", first)).exists())
            assertTrue(File(store.filePath("second", second)).exists())
            store.clear("first")
            assertNotNull(store.load("second"))
        } finally { directory.deleteRecursively() }
    }

    @Test fun missingStagedFilesRemainVisibleAndReportAnErrorAfterRestart() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val directory = kotlin.io.path.createTempDirectory("provider-missing-").toFile()
        val store = ProviderAttachmentRepositoryImpl { PlatformFile(directory) }
        val repository = ProviderSetupFakeRepository()
        var model: ProviderSetupViewModel? = null
        try {
            val id = store.stage("provider", "cv.pdf", byteArrayOf(1))
            store.save("provider", ProviderAttachmentDraft(documents = listOf(SavedProviderAttachment(id, "CV", "cv.pdf", 1))))
            File(store.filePath("provider", id)).delete()
            model = ProviderSetupViewModel(repository, ProviderSetupFakeSession(), store)
            model.uiState.first { !it.isInitializing }
            assertEquals("cv.pdf", model.uiState.value.verification.supportingDocuments.single().name)
            assertEquals(ProviderSetupError.DOCUMENT_READ_FAILED, model.uiState.value.verification.error)
        } finally {
            model?.viewModelScope?.cancel()
            directory.deleteRecursively()
            Dispatchers.resetMain()
        }
    }
}
