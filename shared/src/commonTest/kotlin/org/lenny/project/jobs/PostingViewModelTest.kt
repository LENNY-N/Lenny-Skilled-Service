package org.lenny.project.jobs

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.lenny.project.jobs.domain.model.*
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.jobs.presentation.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class PostingViewModelTest {
    @Test fun validatesFieldsAndOnlyCompletesAfterPublication() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var result = PostingPayment(null, "PENDING")
        var fail = false
        var calls = 0
        val repository = object : JobsRepository {
            override fun observeJobs(role: JobsRole, accountId: String) = emptyFlow<List<JobRequest>>()
            override suspend fun submitPostingPayment(requestId: String, bankAccount: String, transactionReference: String): PostingPayment {
                calls++
                assertEquals("1000123456789", bankAccount)
                assertEquals("FT123", transactionReference)
                if (fail) throw MarketplaceApiException(503)
                return result
            }
        }
        suspend fun submit(expected: String?, completed: Boolean) {
            val model = PostingViewModel(repository, SavedStateHandle())
            val effects = mutableListOf<PostingEffect>()
            val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                model.effects.collect { effects += it }
            }
            try {
                model.onEvent(PostingUiEvent.SubmitFtNumber("request-1"))
                assertTrue(model.uiState.value.bankAccountError)
                assertTrue(model.uiState.value.ftError)
                model.onEvent(PostingUiEvent.BankAccountChanged("1".repeat(33)))
                model.onEvent(PostingUiEvent.FtNumberChanged("F".repeat(65)))
                model.onEvent(PostingUiEvent.SubmitFtNumber("request-1"))
                assertTrue(model.uiState.value.bankAccountError)
                assertTrue(model.uiState.value.ftError)
                model.onEvent(PostingUiEvent.BankAccountChanged(" 1000123456789 "))
                model.onEvent(PostingUiEvent.FtNumberChanged(" FT123 "))
                model.onEvent(PostingUiEvent.SubmitFtNumber("request-1"))
                advanceUntilIdle()
                if (expected != null) assertEquals(expected, model.uiState.value.verificationStatus)
                else assertEquals(PostingError.PAYMENT_UNAVAILABLE, model.uiState.value.error)
                assertEquals(completed, PostingEffect.TransferCompleted in effects)
                assertFalse(model.uiState.value.isWorking)
                if (expected == "PENDING") {
                    val before = calls
                    model.onEvent(PostingUiEvent.SubmitFtNumber("request-1"))
                    advanceUntilIdle()
                    assertEquals(before, calls)
                }
            } finally {
                collector.cancel()
                model.viewModelScope.cancel()
            }
        }
        try {
            submit("PENDING", false)
            result = PostingPayment(null, "FAILED", failureReason = "Transaction reference not found")
            submit("FAILED", false)
            result = PostingPayment(null, "SUCCESSFUL", published = false)
            submit("SUCCESSFUL", false)
            result = PostingPayment(null, "SUCCESSFUL", published = true)
            submit("SUCCESSFUL", true)
            fail = true
            submit(null, false)
            assertEquals(5, calls)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test fun exposesPaymentFailureReasonAndApiErrorDetail() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var nextPayment = PostingPayment(null, "FAILED", failureReason = "Amount mismatch")
        var apiError: MarketplaceApiException? = null
        val repository = object : JobsRepository {
            override fun observeJobs(role: JobsRole, accountId: String) = emptyFlow<List<JobRequest>>()
            override suspend fun submitPostingPayment(requestId: String, bankAccount: String, transactionReference: String): PostingPayment {
                apiError?.let { throw it }
                return nextPayment
            }
        }
        val model = PostingViewModel(repository, SavedStateHandle())
        try {
            model.onEvent(PostingUiEvent.BankAccountChanged("1000123456789"))
            model.onEvent(PostingUiEvent.FtNumberChanged("FT123"))
            model.onEvent(PostingUiEvent.SubmitFtNumber("request-1"))
            advanceUntilIdle()
            assertEquals("FAILED", model.uiState.value.verificationStatus)
            assertEquals("Amount mismatch", model.uiState.value.paymentFailureReason)

            nextPayment = PostingPayment(null, "SUCCESSFUL", published = true)
            model.onEvent(PostingUiEvent.SubmitFtNumber("request-1"))
            advanceUntilIdle()
            assertNull(model.uiState.value.paymentFailureReason)

            apiError = MarketplaceApiException(422, "INVALID_REFERENCE", "Transaction already used")
            model.onEvent(PostingUiEvent.SubmitFtNumber("request-1"))
            advanceUntilIdle()
            assertEquals(PostingError.ACTION_FAILED, model.uiState.value.error)
            assertEquals("Transaction already used", model.uiState.value.errorDetail)
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }
}
