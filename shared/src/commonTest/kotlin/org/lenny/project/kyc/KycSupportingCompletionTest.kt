package org.lenny.project.kyc

import org.lenny.project.kyc.domain.model.KycVerificationRecord
import org.lenny.project.kyc.presentation.KycUiState
import kotlin.test.*

class KycSupportingCompletionTest {
    @Test fun anOldReceiptCannotConfirmNewlySelectedFilesEvenWhenIdentifiersMatch() {
        val state = KycUiState(verificationRecord = KycVerificationRecord(evidenceIdentifiers = setOf("cv", "certificate")))
        assertFalse(state.canFinishWithSupportingEvidence(setOf("cv", "certificate")))
        assertTrue(state.copy(hasSubmittedInCurrentFlow = true).canFinishWithSupportingEvidence(setOf("cv", "certificate")))
        assertFalse(state.copy(hasSubmittedInCurrentFlow = true).canFinishWithSupportingEvidence(setOf("cv", "missing-file")))
    }

    @Test fun identityOnlyFlowsDoNotRequireSupportingEvidence() {
        assertTrue(KycUiState().canFinishWithSupportingEvidence(emptySet()))
    }
}
