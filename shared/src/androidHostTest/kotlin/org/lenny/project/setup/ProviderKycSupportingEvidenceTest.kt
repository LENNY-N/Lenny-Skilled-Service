package org.lenny.project.setup

import androidx.lifecycle.viewModelScope
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.*
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.setup.domain.model.*
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel
import org.lenny.project.setup.presentation.providerprofile.components.*
import java.io.File
import kotlin.test.*

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ProviderKycSupportingEvidenceTest {
    @Test fun preparesAllConfirmedResumesAndCertificatesWithoutPortfolioProjects() = runTest {
        withModel { model ->
            val files = List(3) { File.createTempFile("supporting-", ".pdf").apply { writeText("%PDF-1.4 document-$it") } }
            val work = File.createTempFile("portfolio-", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
            try {
                model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.CV, PlatformFile(files[0])))
                files.drop(1).forEach { model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.QUALIFICATION, PlatformFile(it))) }
                model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.WORK_PHOTO, PlatformFile(work)))
                val evidence = assertNotNull(model.prepareKycSupportingEvidence())
                assertEquals(listOf("CV", "QUALIFICATION", "QUALIFICATION"), evidence.map { it.type })
                assertEquals(files.map { it.name }, evidence.map { it.fileName })
                assertEquals(3, evidence.map { it.identifier }.toSet().size)
                evidence.forEachIndexed { index, item ->
                    assertEquals("application/pdf", item.mimeType)
                    assertContentEquals(files[index].readBytes(), item.bytes)
                }
                // Preparing the KYC request must not clear persisted selections or upload work samples.
                assertEquals(4, model.uiState.value.verification.supportingDocuments.size)
                assertFalse(model.uiState.value.verification.isStaging)
            } finally { files.forEach { it.delete() }; work.delete() }
        }
    }

    @Test fun unreadableFilesRemainSelectedAndPreventStartingVerification() = runTest {
        withModel { model ->
            val file = File.createTempFile("missing-cv-", ".pdf").apply { writeText("%PDF-1.4 resume") }
            model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.CV, PlatformFile(file)))
            file.delete()
            assertNull(model.prepareKycSupportingEvidence())
            assertEquals(ProviderSetupError.DOCUMENT_READ_FAILED, model.uiState.value.verification.error)
            assertEquals(1, model.uiState.value.verification.supportingDocuments.size)
            assertFalse(model.uiState.value.verification.isStaging)
        }
    }

    @Test fun reservesIdentitySlotsAndNeverDropsExcessSupportingFiles() = runTest {
        withModel { model ->
            val file = File.createTempFile("cv-limit-", ".pdf").apply { writeText("%PDF-1.4 resume") }
            try {
                repeat(8) { model.onEvent(ProviderSetupUiEvent.DocumentSelected(ProviderDocumentKind.CV, PlatformFile(file))) }
                assertNull(model.prepareKycSupportingEvidence())
                assertEquals(ProviderSetupError.TOO_MANY_DOCUMENTS, model.uiState.value.verification.error)
                assertEquals(8, model.uiState.value.verification.supportingDocuments.size)
            } finally { file.delete() }
        }
    }

    @Test fun supportingDocumentsAreOptional() = runTest {
        withModel { model -> assertEquals(emptyList(), model.prepareKycSupportingEvidence()) }
    }

    private suspend fun TestScope.withModel(body: suspend (ProviderSetupViewModel) -> Unit) {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = ProviderSetupFakeRepository().apply {
            profile = ProviderProfessionalProfile("Test Provider", "provider@example.test", null, 4,
                listOf("Repairs"), "Bole", "ETB 450", "Experienced professional providing repairs.")
            progress = ProviderSetupProgress(ProviderSetupStep.VERIFICATION)
        }
        val model = ProviderSetupViewModel(repository, ProviderSetupFakeSession())
        try { advanceUntilIdle(); body(model) }
        finally { model.viewModelScope.cancel(); runCurrent(); Dispatchers.resetMain() }
    }
}
