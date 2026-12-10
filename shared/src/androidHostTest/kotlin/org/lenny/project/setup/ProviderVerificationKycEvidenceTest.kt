package org.lenny.project.setup

import androidx.lifecycle.viewModelScope
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.setup.domain.model.ProviderProfessionalProfile
import org.lenny.project.setup.domain.model.ProviderSetupProgress
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel
import org.lenny.project.setup.presentation.providerprofile.components.ProviderDocumentKind
import org.lenny.project.setup.presentation.providerprofile.components.ProviderSetupNavigation
import org.lenny.project.setup.presentation.providerprofile.components.ProviderSetupUiEvent
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ProviderVerificationKycEvidenceTest {
    @Test
    fun startKycPreparesCvAndQualificationFilesAndSkipsDuplicateUploadWhenSubmittedInSession() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val cv = File.createTempFile("provider-cv-", ".pdf").apply { writeText("%PDF-cv") }
        val cert = File.createTempFile("provider-cert-", ".pdf").apply { writeText("%PDF-cert") }
        val repo = configuredRepo()
        val model = ProviderSetupViewModel(repo, ProviderSetupFakeSession())
        try {
            advanceUntilIdle()
            model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.CV, PlatformFile(cv)))
            model.onEvent(ProviderSetupUiEvent.ShowQualificationForm(true))
            model.onEvent(ProviderSetupUiEvent.QualificationTitleChanged("Licensed Electrician"))
            model.onEvent(ProviderSetupUiEvent.PickExperienceAttachment)
            val editorId = model.uiState.value.experience.attachmentEditor!!.id
            model.onEvent(
                ProviderSetupUiEvent.DocumentSelected(
                    ProviderDocumentKind.QUALIFICATION,
                    PlatformFile(cert),
                    editorId = editorId
                )
            )
            model.onEvent(ProviderSetupUiEvent.AddQualification)
            model.onEvent(ProviderSetupUiEvent.ExperienceContinueClicked)
            model.uiState.first { !it.experience.isSaving }

            model.onEvent(ProviderSetupUiEvent.StartKycClicked)
            model.uiState.first { !it.verification.isPreparingKyc }

            val verification = model.uiState.value.verification
            assertTrue(verification.showKycFlow)
            assertEquals(listOf("CV", "QUALIFICATION"), verification.preparedEvidence.map { it.type })
            assertEquals(listOf("supporting-evidence-0", "supporting-evidence-1"), verification.preparedEvidence.map { it.identifier })

            model.onEvent(ProviderSetupUiEvent.KycVerificationCompletedWithStatus(submittedInSession = true))
            model.uiState.first { !it.verification.isSubmitting }

            assertFalse(model.uiState.value.verification.showKycFlow)
            assertEquals(0, repo.uploads)
            assertEquals(1, repo.finishes)
            assertEquals(ProviderSetupNavigation.Finished, model.takeNavigation())
        } finally {
            model.viewModelScope.cancel()
            advanceUntilIdle()
            Dispatchers.resetMain()
            cv.delete()
            cert.delete()
        }
    }

    @Test
    fun kycCompletedWithoutSessionSubmissionSubmitsSupportingFilesAsFallback() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val cv = File.createTempFile("provider-cv-", ".pdf").apply { writeText("%PDF-cv") }
        val repo = configuredRepo()
        val model = ProviderSetupViewModel(repo, ProviderSetupFakeSession())
        try {
            advanceUntilIdle()
            model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.CV, PlatformFile(cv)))
            model.onEvent(ProviderSetupUiEvent.ExperienceContinueClicked)
            model.uiState.first { !it.experience.isSaving }

            model.onEvent(ProviderSetupUiEvent.StartKycClicked)
            model.uiState.first { !it.verification.isPreparingKyc }
            assertTrue(model.uiState.value.verification.showKycFlow)

            model.onEvent(ProviderSetupUiEvent.KycVerificationCompletedWithStatus(submittedInSession = false))
            model.uiState.first { !it.verification.isSubmitting }

            assertEquals(1, repo.uploads)
            assertEquals(listOf("CV"), repo.uploadedEvidence.map { it.type })
            assertEquals(1, repo.finishes)
            assertEquals(ProviderSetupNavigation.Finished, model.takeNavigation())
        } finally {
            model.viewModelScope.cancel()
            advanceUntilIdle()
            Dispatchers.resetMain()
            cv.delete()
        }
    }

    @Test
    fun misnamedPngFileUsesActualPngMimeTypeAndExtension() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        // 1x1 valid PNG bytes saved with a .jpg extension
        val pngBytes = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
            0x08, 0x06, 0x00, 0x00, 0x00, 0x1F, 0x15, 0xC4.toByte(), 0x89.toByte(),
            0x00, 0x00, 0x00, 0x0A, 0x49, 0x44, 0x41, 0x54,
            0x78, 0x9C.toByte(), 0x63, 0x00, 0x01, 0x00, 0x00, 0x05, 0x00, 0x01,
            0x0D, 0x0A, 0x2D, 0xB4.toByte(),
            0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44,
            0xAE.toByte(), 0x42, 0x60, 0x82.toByte()
        )
        val misnamed = File.createTempFile("provider-cert-", ".jpg").apply { writeBytes(pngBytes) }
        val repo = configuredRepo()
        val model = ProviderSetupViewModel(repo, ProviderSetupFakeSession())
        try {
            advanceUntilIdle()
            model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.CV, PlatformFile(misnamed)))
            model.onEvent(ProviderSetupUiEvent.ExperienceContinueClicked)
            model.uiState.first { !it.experience.isSaving }

            model.onEvent(ProviderSetupUiEvent.StartKycClicked)
            model.uiState.first { !it.verification.isPreparingKyc }

            val evidence = model.uiState.value.verification.preparedEvidence.single()
            assertEquals("image/png", evidence.mimeType)
            assertTrue(evidence.fileName.endsWith(".png"))
        } finally {
            model.viewModelScope.cancel()
            advanceUntilIdle()
            Dispatchers.resetMain()
            misnamed.delete()
        }
    }

    private fun configuredRepo() = ProviderSetupFakeRepository().apply {
        profile = ProviderProfessionalProfile(
            "Sara Tadesse",
            "provider@example.com",
            null,
            4,
            listOf("Repairs"),
            "Bole",
            "ETB 450",
            "Experienced professional providing repairs.",
            profilePhotoBytes = byteArrayOf(1, 2, 3)
        )
        selectedCategories = setOf("plumbing")
        progress = ProviderSetupProgress(ProviderSetupStep.EXPERIENCE)
    }
}
