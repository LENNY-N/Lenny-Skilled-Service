package org.lenny.project.jobs.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.home.JobDraft
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.MarketplaceApiException
import org.lenny.project.jobs.domain.model.PostingFee
import org.lenny.project.jobs.domain.repository.JobsRepository

internal data class PostingUiState(
    val request: JobRequest? = null,
    val fee: PostingFee? = null,
    val checkoutUrl: String? = null,
    val paymentStarted: Boolean = false,
    val bankAccount: String = "",
    val bankAccountError: Boolean = false,
    val verificationStatus: String = "",
    val paymentFailureReason: String? = null,
    val ftNumber: String = "",
    val ftError: Boolean = false,
    val isRefreshing: Boolean = false,
    val isWorking: Boolean = false,
    val error: PostingError? = null,
    val errorDetail: String? = null
)

internal enum class PostingError {
    INVALID_REQUEST,
    CUSTOMER_NOT_ELIGIBLE,
    ACTION_FAILED,
    PAYMENT_UNAVAILABLE,
    PHOTO_UPLOAD_FAILED
}

internal sealed interface PostingUiEvent {
    data class CreateDraft(val draft: JobDraft) : PostingUiEvent
    data class Open(val requestId: String) : PostingUiEvent
    data object Refresh : PostingUiEvent
    data object PullRefresh : PostingUiEvent
    data object Pay : PostingUiEvent
    data class BankAccountChanged(val value: String) : PostingUiEvent
    data class InitializeBankAccount(val value: String) : PostingUiEvent
    data class FtNumberChanged(val value: String) : PostingUiEvent
    data class SubmitFtNumber(val requestId: String) : PostingUiEvent
    data object DismissEligibilityDialog : PostingUiEvent
}

internal sealed interface PostingEffect {
    data class DraftCreated(val requestId: String) : PostingEffect
    data class Published(val requestId: String) : PostingEffect
    data class OpenCheckout(val url: String) : PostingEffect
    data object TransferCompleted : PostingEffect
}

internal class PostingViewModel(
    private val repository: JobsRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {
    private val state = MutableStateFlow(PostingUiState(
        checkoutUrl = savedState.get<String>("checkoutUrl"),
        paymentStarted = savedState.get<Boolean>("paymentStarted") == true
    ))
    val uiState = state.asStateFlow()
    private val effect = Channel<PostingEffect>(Channel.BUFFERED)
    val effects = effect.receiveAsFlow()

    private var activeRequestId: String? = null
    private var published = false

    fun onEvent(event: PostingUiEvent) {
        when (event) {
            is PostingUiEvent.CreateDraft -> createDraft(event.draft)
            is PostingUiEvent.Open -> if (activeRequestId != event.requestId) {
                activeRequestId = event.requestId
                refresh(event.requestId)
            }
            PostingUiEvent.Refresh -> activeRequestId?.let { refresh(it, isPullRefresh = false) }
            PostingUiEvent.PullRefresh -> activeRequestId?.let { refresh(it, isPullRefresh = true) }
            PostingUiEvent.Pay -> activeRequestId?.let(::pay)
            is PostingUiEvent.InitializeBankAccount -> if (state.value.bankAccount.isEmpty()) {
                state.update { it.copy(bankAccount = event.value) }
            }
            is PostingUiEvent.BankAccountChanged -> state.update {
                it.copy(bankAccount = event.value, bankAccountError = false, error = null, errorDetail = null)
            }
            is PostingUiEvent.FtNumberChanged -> state.update {
                it.copy(ftNumber = event.value, ftError = false, error = null, errorDetail = null)
            }
            is PostingUiEvent.SubmitFtNumber -> submitFtNumber(event.requestId)
            PostingUiEvent.DismissEligibilityDialog -> state.update {
                if (it.error == PostingError.CUSTOMER_NOT_ELIGIBLE) {
                    it.copy(error = null, errorDetail = null)
                } else {
                    it
                }
            }
        }
    }

    private fun createDraft(draft: JobDraft) {
        val input = draft.toServiceRequestInput { reason -> println("LennyPosting: phase=validation reason=$reason") }
        if (input == null) {
            state.update { it.copy(error = PostingError.INVALID_REQUEST) }
            return
        }
        runAction("create_draft") {
            val id = savedState.get<String>("createdDraftId") ?: repository.createPosting(input).also {
                savedState["createdDraftId"] = it
            }
            val uploaded = savedState.get<IntArray>("uploadedPhotoIds")?.toMutableSet() ?: mutableSetOf()
            for (photo in draft.photos) {
                if (photo.id in uploaded || photo.bytes == null) continue
                repository.uploadImage(id, photo.id, photo.bytes)
                uploaded += photo.id
                savedState["uploadedPhotoIds"] = uploaded.toIntArray()
            }
            effect.send(PostingEffect.DraftCreated(id))
        }
    }

    private fun refresh(id: String, isPullRefresh: Boolean = false) = runAction("load_or_publish", isPullRefresh) {
        val request = repository.getRequest(id, JobsRole.CUSTOMER) ?: error("Missing posting")
        if (request.status == "OPEN") {
            if (!published) {
                published = true
                effect.send(PostingEffect.Published(id))
            }
            return@runAction
        }

        state.update { it.copy(request = request, fee = null) }
        if (request.status == "DRAFT") {
            repository.requestPublication(id)
            val updated = repository.getRequest(id, JobsRole.CUSTOMER) ?: error("Missing posting")
            if (updated.status == "OPEN") {
                published = true
                effect.send(PostingEffect.Published(id))
                return@runAction
            }
            state.update { it.copy(request = updated) }
        }
        if (state.value.request?.status == "AWAITING_POSTING_FEE") {
            val fee = repository.getPostingFee(id)
            if (fee.status in setOf("FAILED", "EXPIRED", "CANCELLED", "CANCELED")) {
                savedState.remove<String>("checkoutUrl")
                savedState.remove<Boolean>("paymentStarted")
                state.update {
                    it.copy(
                        fee = fee,
                        checkoutUrl = null,
                        paymentStarted = false,
                        verificationStatus = fee.status,
                        paymentFailureReason = fee.failureReason?.takeIf(String::isNotBlank)
                    )
                }
            } else {
                state.update {
                    it.copy(
                        fee = fee,
                        verificationStatus = fee.status,
                        paymentFailureReason = null
                    )
                }
            }
        }
    }

    private fun pay(id: String) = runAction("start_payment") {
        val current = state.value
        if (current.request?.status != "AWAITING_POSTING_FEE" || current.fee == null) return@runAction
        current.checkoutUrl?.let {
            effect.send(PostingEffect.OpenCheckout(it))
            return@runAction
        }
        if (current.paymentStarted || current.fee.status in setOf("PAID", "PROCESSING", "VERIFIED", "SUCCESSFUL", "PENDING")) {
            return@runAction
        }
        val url = repository.startPostingPayment(id).checkoutUrl
        savedState["checkoutUrl"] = url
        savedState["paymentStarted"] = true
        state.update { it.copy(paymentStarted = true, checkoutUrl = url) }
        url?.let { effect.send(PostingEffect.OpenCheckout(it)) }
    }

    private fun submitFtNumber(id: String) {
        if (state.value.verificationStatus in setOf("PENDING", "SUCCESSFUL")) return
        val account = state.value.bankAccount.trim()
        val reference = state.value.ftNumber.trim()
        val accountInvalid = account.isEmpty() || account.length > 32
        val referenceInvalid = reference.isEmpty() || reference.length > 64
        state.update { it.copy(bankAccountError = accountInvalid, ftError = referenceInvalid) }
        if (accountInvalid || referenceInvalid) return
        runAction("submit_ft") {
            val payment = repository.submitPostingPayment(id, account, reference)
            check(payment.status in setOf("PENDING", "FAILED", "SUCCESSFUL"))
            state.update {
                it.copy(
                    verificationStatus = payment.status,
                    paymentFailureReason = if (payment.status == "FAILED") {
                        payment.failureReason?.takeIf(String::isNotBlank)
                    } else {
                        null
                    }
                )
            }
            if (payment.status == "SUCCESSFUL" && payment.published) {
                published = true
                effect.send(PostingEffect.TransferCompleted)
            }
        }
    }

    private fun runAction(phase: String, isPullRefresh: Boolean = false, action: suspend () -> Unit) {
        if (state.value.isWorking) return
        state.update { it.copy(isWorking = true, isRefreshing = isPullRefresh, error = null, errorDetail = null) }
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val apiError = error as? MarketplaceApiException
                println("LennyPosting: phase=$phase exception=${error::class.simpleName} status=${apiError?.status} code=${apiError?.code} detail=${apiError?.detail} cause=${error.cause?.let { it::class.simpleName }}")
                val reason = if (
                    apiError?.status in setOf(403, 409) &&
                    apiError?.code == "CUSTOMER_NOT_MARKETPLACE_ELIGIBLE"
                ) {
                    PostingError.CUSTOMER_NOT_ELIGIBLE
                } else if (apiError?.status == 503) {
                    PostingError.PAYMENT_UNAVAILABLE
                } else if (phase == "create_draft" && savedState.get<String>("createdDraftId") != null) {
                    PostingError.PHOTO_UPLOAD_FAILED
                } else PostingError.ACTION_FAILED
                val detail = apiError?.detail?.takeIf(String::isNotBlank)
                    ?: apiError?.code?.takeIf(String::isNotBlank)
                state.update { it.copy(error = reason, errorDetail = detail) }
            } finally {
                state.update { it.copy(isWorking = false, isRefreshing = false) }
            }
        }
    }
}
