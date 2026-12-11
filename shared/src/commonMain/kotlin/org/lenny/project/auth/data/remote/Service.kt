package org.lenny.project.auth.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.timeout
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.lenny.project.setup.data.dto.VerificationSubmissionRequest
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.appendPathSegments
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.dto.LoginRequest
import org.lenny.project.auth.data.dto.PhoneVerificationTokenRequest
import org.lenny.project.auth.data.dto.RefreshRequest
import org.lenny.project.auth.data.dto.RequestPhoneOtpRequest
import org.lenny.project.auth.data.dto.SignUpRequest
import org.lenny.project.auth.data.dto.VerifyEmailRequest
import org.lenny.project.auth.data.dto.ResendEmailVerificationRequest
import org.lenny.project.auth.data.dto.VerifyPhoneOtpRequest
import org.lenny.project.setup.data.dto.CreateCustomerProfileRequest
import org.lenny.project.setup.data.dto.UpdateCustomerProfileRequest

import org.lenny.project.setup.data.dto.ProviderProfileRequest
import org.lenny.project.setup.data.dto.ProviderCategoriesRequest
import org.lenny.project.setup.data.dto.ProviderAvailabilityDto
import org.lenny.project.setup.domain.model.ProviderEvidence

class Service(
    httpClient: HttpClient,
    sessionManager: SessionManager,
    refreshEndpoint: String = Routes.REFRESH
) {
    private val httpClient: HttpClient = httpClient.withSessionBearerAuth(sessionManager, refreshEndpoint)

    internal suspend fun suggestCategory(
        request: org.lenny.project.home.data.dto.CategorySuggestionRequest
    ): HttpResponse = httpClient.post(Routes.CATEGORY_SUGGESTIONS) {
        requireSession()
        contentType(ContentType.Application.Json)
        setBody(request)
    }

    suspend fun registerPushDevice(accountId: String, installationId: String, projectId: String): Int =
        httpClient.put(Routes.PUSH_DEVICE) {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(mapOf("accountId" to accountId, "installationId" to installationId, "projectId" to projectId))
        }.status.value

    internal suspend fun revokeCurrentSession() {
        httpClient.post(Routes.LOGOUT) { requireSession() }
    }

    suspend fun removePushDevice(): Int =
        httpClient.delete(Routes.PUSH_DEVICE) { requireSession() }.status.value

    internal suspend fun getNotifications(unreadOnly: Boolean, page: Int, size: Int): HttpResponse =
        httpClient.get(Routes.NOTIFICATIONS) {
            requireSession()
            url {
                parameters.append("unreadOnly", unreadOnly.toString())
                parameters.append("page", page.toString())
                parameters.append("size", size.toString())
            }
        }

    internal suspend fun markNotificationRead(id: String): HttpResponse =
        httpClient.post(Routes.NOTIFICATIONS) {
            requireSession()
            url { appendPathSegments(id, "read", encodeSlash = true) }
        }

    internal suspend fun markAllNotificationsRead(): HttpResponse =
        httpClient.post("${Routes.NOTIFICATIONS}/read-all") { requireSession() }

    internal suspend fun getConversations(page: Int, size: Int): HttpResponse =
        httpClient.get(Routes.CONVERSATIONS) {
            requireSession()
            url {
                parameters.append("page", page.toString())
                parameters.append("size", size.toString())
            }
        }

    internal suspend fun createOrGetConversation(
        request: org.lenny.project.messaging.data.CreateConversationRequest
    ): HttpResponse =
        httpClient.post(Routes.CONVERSATIONS) {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    internal suspend fun getConversation(conversationId: String): HttpResponse =
        httpClient.get(Routes.CONVERSATIONS) {
            requireSession()
            url { appendPathSegments(conversationId, encodeSlash = true) }
        }

    internal suspend fun getConversationMessages(
        conversationId: String,
        page: Int,
        size: Int
    ): HttpResponse =
        httpClient.get(Routes.CONVERSATIONS) {
            requireSession()
            url {
                appendPathSegments(conversationId, "messages", encodeSlash = true)
                parameters.append("page", page.toString())
                parameters.append("size", size.toString())
            }
        }

    internal suspend fun sendConversationMessage(
        conversationId: String,
        request: org.lenny.project.messaging.data.SendMessageRequest
    ): HttpResponse =
        httpClient.post(Routes.CONVERSATIONS) {
            requireSession()
            url { appendPathSegments(conversationId, "messages", encodeSlash = true) }
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    internal suspend fun markConversationRead(conversationId: String): HttpResponse =
        httpClient.post(Routes.CONVERSATIONS) {
            requireSession()
            url { appendPathSegments(conversationId, "read", encodeSlash = true) }
        }

    internal suspend fun closeConversation(conversationId: String): HttpResponse =
        httpClient.post(Routes.CONVERSATIONS) {
            requireSession()
            url { appendPathSegments(conversationId, "close", encodeSlash = true) }
        }

    internal suspend fun createBlock(
        request: org.lenny.project.messaging.data.BlockUserRequest
    ): HttpResponse =
        httpClient.post(Routes.BLOCKS) {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    internal suspend fun getBlocks(): HttpResponse =
        httpClient.get(Routes.BLOCKS) {
            requireSession()
        }

    internal suspend fun deleteBlock(blockedAccountId: String): HttpResponse =
        httpClient.delete(Routes.BLOCKS) {
            requireSession()
            url { appendPathSegments(blockedAccountId, encodeSlash = true) }
        }

    internal suspend fun probeChatStream(): HttpResponse =
        httpClient.get(Routes.CHAT_STREAM) {
            requireSession()
            timeout {
                requestTimeoutMillis = 5_000
            }
        }

    internal suspend fun connectChatStream(
        accessToken: String,
        block: suspend DefaultClientWebSocketSession.() -> Unit
    ) {
        httpClient.webSocket(
            request = {
                url(Routes.CHAT_STREAM)
                requireSession()
                timeout {
                    requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
                }
            },
            block = block
        )
    }

    internal suspend fun getProfilePreferences(): HttpResponse = httpClient.get(Routes.PROFILE_PREFERENCES) { requireSession() }

    internal suspend fun saveProfilePreferences(request: org.lenny.project.profile.data.ProfilePreferencesDto): HttpResponse =
        httpClient.put(Routes.PROFILE_PREFERENCES) {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    internal suspend fun getProfileVerification(provider: Boolean): HttpResponse =
        httpClient.get(if (provider) Routes.PROVIDER_VERIFICATION else Routes.CUSTOMER_VERIFICATION) { requireSession() }

    internal suspend fun downloadProfileEvidence(id: String): HttpResponse =
        httpClient.get("api/v1/verifications/evidence/$id/content") { requireSession() }

    suspend fun getProviderProfile(): HttpResponse = httpClient.get(Routes.PROVIDER_PROFILE) {
        requireSession()
    }

    internal suspend fun saveProviderProfile(
        request: ProviderProfileRequest,
        requestTimeoutMillis: Long? = null
    ): HttpResponse =
        httpClient.put(Routes.PROVIDER_PROFILE) {
            requireSession()
            if (requestTimeoutMillis != null) timeout { this.requestTimeoutMillis = requestTimeoutMillis }
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun getProviderCategories(): HttpResponse = httpClient.get(Routes.PROVIDER_CATEGORIES) {
        requireSession()
    }

    internal suspend fun saveProviderCategories(request: ProviderCategoriesRequest): HttpResponse =
        httpClient.put(Routes.PROVIDER_CATEGORIES) {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun getProviderAvailability(): HttpResponse = httpClient.get(Routes.PROVIDER_AVAILABILITY) {
        requireSession()
    }

    internal suspend fun saveProviderAvailability(request: ProviderAvailabilityDto): HttpResponse =
        httpClient.put(Routes.PROVIDER_AVAILABILITY) {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun submitProviderVerification(evidence: List<ProviderEvidence>): HttpResponse =
        httpClient.post(Routes.PROVIDER_VERIFICATION_SUBMISSIONS) {
            requireSession()
            setBody(providerVerificationMultipartContent(evidence))
        }

    suspend fun updateProviderVerificationDocuments(evidence: List<ProviderEvidence>): HttpResponse =
        httpClient.put(Routes.PROVIDER_VERIFICATION_DOCUMENTS) {
            requireSession()
            setBody(providerVerificationMultipartContent(evidence))
        }

    private fun providerVerificationMultipartContent(evidence: List<ProviderEvidence>) =
        MultiPartFormDataContent(formData {
            append("metadata", Json.encodeToString(VerificationSubmissionRequest(
                evidence.map { org.lenny.project.setup.data.dto.EvidenceDescriptorRequest(it.type, it.identifier) }
            )), Headers.build {
                append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            })
            evidence.forEach { file ->
                append("files", file.bytes, Headers.build {
                    append(HttpHeaders.ContentType, file.mimeType)
                    append(HttpHeaders.ContentDisposition, "filename=\"${file.fileName}\"")
                })
            }
        })

    suspend fun getCategories(): HttpResponse = httpClient.get(Routes.CATEGORIES)

    suspend fun getDistricts(): HttpResponse = httpClient.get(Routes.DISTRICTS)

    suspend fun submitCustomerVerification(
        metadata: VerificationSubmissionRequest,
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): HttpResponse = httpClient.post(Routes.CUSTOMER_VERIFICATION_SUBMISSIONS) {
        requireSession()
        setBody(MultiPartFormDataContent(formData {
            append("metadata", Json.encodeToString(metadata), Headers.build {
                append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            })
            append("files", bytes, Headers.build {
                append(HttpHeaders.ContentType, mimeType)
                append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
            })
        }))
    }

    suspend fun submitCustomerVerification(evidence: List<ProviderEvidence>): HttpResponse =
        httpClient.post(Routes.CUSTOMER_VERIFICATION_SUBMISSIONS) {
            requireSession()
            setBody(MultiPartFormDataContent(formData {
                append("metadata", Json.encodeToString(VerificationSubmissionRequest(
                    evidence.map { org.lenny.project.setup.data.dto.EvidenceDescriptorRequest(it.type, it.identifier) }
                )), Headers.build {
                    append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                })
                evidence.forEach { file ->
                    append("files", file.bytes, Headers.build {
                        append(HttpHeaders.ContentType, file.mimeType)
                        append(HttpHeaders.ContentDisposition, "filename=\"${file.fileName}\"")
                    })
                }
            }))
        }

    internal suspend fun authenticateWithGoogle(
        request: org.lenny.project.auth.data.dto.GoogleAuthRequest
    ): HttpResponse = httpClient.post(Routes.GOOGLE_AUTH) {
        contentType(ContentType.Application.Json)
        setBody(request)
    }

    // Authentication

    internal suspend fun requestPasswordReset(
        request: org.lenny.project.auth.data.dto.ForgotPasswordRequest
    ): HttpResponse = httpClient.post(Routes.PASSWORD_FORGOT) {
        contentType(ContentType.Application.Json)
        setBody(request)
    }

    internal suspend fun resetPassword(
        request: org.lenny.project.auth.data.dto.ResetPasswordRequest
    ): HttpResponse = httpClient.post(Routes.PASSWORD_RESET) {
        contentType(ContentType.Application.Json)
        setBody(request)
    }

    suspend fun registerCustomer(
        request: SignUpRequest
    ): HttpResponse =
        httpClient.post(Routes.REGISTER_CUSTOMER) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun registerServiceProvider(
        request: SignUpRequest
    ): HttpResponse =
        httpClient.post(Routes.REGISTER_SERVICE_PROVIDER) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun login(
        request: LoginRequest
    ): HttpResponse =
        httpClient.post(Routes.LOGIN) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun requestPhoneOtp(
        request: RequestPhoneOtpRequest
    ): HttpResponse =
        httpClient.post(Routes.AUTH_PHONE_OTP) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun verifyPhoneOtp(
        request: VerifyPhoneOtpRequest
    ): HttpResponse =
        httpClient.post(Routes.AUTH_PHONE_OTP_VERIFY) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun verifyEmail(
        request: VerifyEmailRequest
    ): HttpResponse =
        httpClient.post(Routes.AUTH_EMAIL_VERIFY) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun resendEmailVerification(
        request: ResendEmailVerificationRequest
    ): HttpResponse =
        httpClient.post(Routes.AUTH_EMAIL_RESEND) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun loginPhone(
        request: PhoneVerificationTokenRequest
    ): HttpResponse =
        httpClient.post(Routes.LOGIN_PHONE) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun registerPhoneCustomer(
        request: PhoneVerificationTokenRequest
    ): HttpResponse =
        httpClient.post(Routes.REGISTER_PHONE_CUSTOMER) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun registerPhoneProvider(
        request: PhoneVerificationTokenRequest
    ): HttpResponse =
        httpClient.post(Routes.REGISTER_PHONE_PROVIDER) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    // Customer onboarding

    suspend fun getOnboarding(): HttpResponse =
        httpClient.get(Routes.ONBOARDING) {
            requireSession()
        }

    // Customer profile

    suspend fun getCustomerProfile(): HttpResponse =
        httpClient.get(Routes.CUSTOMER_PROFILE) {
            requireSession()
        }

    suspend fun updateCustomerProfile(
        request: UpdateCustomerProfileRequest
    ): HttpResponse =
        httpClient.put(Routes.CUSTOMER_PROFILE) {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    // Account

    suspend fun getMe(): HttpResponse =
        httpClient.get(Routes.ME) {
            requireSession()
        }

    suspend fun deleteMe(): HttpResponse =
        httpClient.delete(Routes.ME) {
            requireSession()
        }

    suspend fun switchMarketplaceMode(mode: String): HttpResponse =
        httpClient.post(Routes.ME_MARKETPLACE_MODE) {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(MarketplaceModeRequest(mode = mode))
        }

// Session refresh

    suspend fun refresh(
        request: RefreshRequest
    ): HttpResponse =
        httpClient.post(Routes.REFRESH) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    suspend fun getProviderOnboarding(): HttpResponse =
        httpClient.get(Routes.PROVIDER_ONBOARDING) {
            requireSession()
        }
    // Customer profile setup â€” initial creation
    suspend fun createCustomerProfile(
        request: CreateCustomerProfileRequest
    ): HttpResponse =
        httpClient.put(Routes.CUSTOMER_PROFILE) {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun uploadProfilePhoto(
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): HttpResponse =
        httpClient.put(Routes.ME_PROFILE_PHOTO) {
            requireSession()
            setBody(MultiPartFormDataContent(formData {
                append("file", bytes, Headers.build {
                    append(HttpHeaders.ContentType, mimeType)
                    append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                })
            }))
        }

    suspend fun uploadPreviousWork(
        title: String,
        description: String,
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): HttpResponse =
        httpClient.post(Routes.PROVIDER_PREVIOUS_WORK) {
            requireSession()
            setBody(MultiPartFormDataContent(formData {
                append("title", title)
                append("description", description)
                append("file", bytes, Headers.build {
                    append(HttpHeaders.ContentType, mimeType)
                    append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                })
            }))
        }

    suspend fun downloadProfilePhoto(path: String = Routes.ME_PROFILE_PHOTO): HttpResponse =
        httpClient.get(path.removePrefix("/")) {
            requireSession()
        }

    // Customer Service Requests & Invitations
    internal suspend fun createCustomerServiceRequest(request: org.lenny.project.jobs.data.dto.CreateServiceRequestRequest): HttpResponse =
        httpClient.post(Routes.CUSTOMER_REQUESTS) {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun getCustomerServiceRequests(page: Int = 0, size: Int = 20): HttpResponse =
        httpClient.get(Routes.CUSTOMER_REQUESTS) {
            requireSession()
            url.parameters.append("page", page.toString())
            url.parameters.append("size", size.toString())
        }

    suspend fun getCustomerServiceRequestDetails(requestId: String): HttpResponse =
        httpClient.get("${Routes.CUSTOMER_REQUESTS}/$requestId") {
            requireSession()
        }

    suspend fun cancelCustomerServiceRequest(requestId: String): HttpResponse =
        httpClient.post("${Routes.CUSTOMER_REQUESTS}/$requestId/cancel") {
            requireSession()
        }

    suspend fun downloadRequestAttachment(attachmentId: String): HttpResponse {
        require(attachmentId.matches(Regex("[A-Za-z0-9-]+")))
        return httpClient.get("api/v1/requests/attachments/$attachmentId/content") { requireSession() }
    }

    suspend fun uploadRequestAttachment(
        requestId: String,
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): HttpResponse = httpClient.post("${Routes.CUSTOMER_REQUESTS}/$requestId/attachments") {
        requireSession()
        setBody(MultiPartFormDataContent(formData {
            append("file", bytes, Headers.build {
                append(HttpHeaders.ContentType, mimeType)
                append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
            })
        }))
    }

    internal suspend fun requestPublication(requestId: String): HttpResponse =
        httpClient.post("${Routes.CUSTOMER_REQUESTS}/$requestId/request-publication") { requireSession() }

    internal suspend fun getPostingFee(requestId: String): HttpResponse =
        httpClient.get("${Routes.CUSTOMER_REQUESTS}/$requestId/posting-fee") { requireSession() }

    internal suspend fun startPostingPayment(requestId: String): HttpResponse =
        httpClient.post("${Routes.CUSTOMER_REQUESTS}/$requestId/posting-fee/payments") { requireSession() }

    internal suspend fun submitPostingPayment(
        requestId: String,
        bankAccount: String,
        transactionReference: String
    ): HttpResponse = httpClient.post("${Routes.CUSTOMER_REQUESTS}/$requestId/posting-fee/payments") {
        requireSession()
        contentType(ContentType.Application.Json)
        setBody(org.lenny.project.jobs.data.dto.SubmitCbePaymentRequest(bankAccount, transactionReference))
    }

    private fun providerCustomerPath(requestId: String, invitationId: String?): String {
        val id = invitationId ?: requestId
        require(id.matches(Regex("[A-Za-z0-9-]+")))
        return if (invitationId != null) "api/v1/providers/me/invitations/$id/customer"
        else "api/v1/providers/me/jobs/$id/customer"
    }

    internal suspend fun getProviderCustomer(requestId: String, invitationId: String?): HttpResponse =
        httpClient.get(providerCustomerPath(requestId, invitationId)) { requireSession() }

    internal suspend fun getProviderCustomerPhoto(requestId: String, invitationId: String?): HttpResponse =
        httpClient.get("${providerCustomerPath(requestId, invitationId)}/profile-photo") { requireSession() }

    internal suspend fun getCustomerReviews(
        customerId: String,
        page: Int = 0,
        size: Int = 20
    ): HttpResponse {
        require(customerId.matches(Regex("[A-Za-z0-9-]+")))
        return httpClient.get("api/v1/customers/$customerId/reviews") {
            requireSession()
            url.parameters.append("page", page.toString())
            url.parameters.append("size", size.toString())
        }
    }

    internal suspend fun getProviderBookings(page: Int, size: Int): HttpResponse =
        httpClient.get("api/v1/providers/me/bookings") {
            requireSession()
            url.parameters.append("page", page.toString())
            url.parameters.append("size", size.toString())
        }

    internal suspend fun getProviderBooking(bookingId: String): HttpResponse =
        httpClient.get("api/v1/providers/me/bookings/$bookingId") { requireSession() }

    internal suspend fun getCustomerBookings(page: Int, size: Int, status: String? = null): HttpResponse =
        httpClient.get("api/v1/customers/me/bookings") {
            requireSession()
            status?.let { url.parameters.append("status", it) }
            url.parameters.append("page", page.toString())
            url.parameters.append("size", size.toString())
        }

    internal suspend fun getCustomerBooking(bookingId: String): HttpResponse {
        require(bookingId.matches(Regex("[A-Za-z0-9-]+")))
        return httpClient.get("api/v1/customers/me/bookings/$bookingId") { requireSession() }
    }

    internal suspend fun startProviderBooking(bookingId: String, actionPath: String? = null): HttpResponse {
        require(bookingId.matches(Regex("[A-Za-z0-9-]+")))
        val path = actionPath?.trimStart('/')?.takeIf { it.isNotBlank() } ?: "api/v1/providers/me/bookings/$bookingId/start"
        return httpClient.post(path) { requireSession() }
    }

    internal suspend fun reportProviderBookingComplete(bookingId: String, actionPath: String? = null): HttpResponse {
        require(bookingId.matches(Regex("[A-Za-z0-9-]+")))
        val path = actionPath?.trimStart('/')?.takeIf { it.isNotBlank() } ?: "api/v1/providers/me/bookings/$bookingId/report-complete"
        return httpClient.post(path) { requireSession() }
    }

    internal suspend fun confirmCustomerBookingCompletion(bookingId: String, actionPath: String? = null): HttpResponse {
        require(bookingId.matches(Regex("[A-Za-z0-9-]+")))
        val path = actionPath?.trimStart('/')?.takeIf { it.isNotBlank() } ?: "api/v1/customers/me/bookings/$bookingId/confirm-completion"
        return httpClient.post(path) { requireSession() }
    }

    internal suspend fun cancelCustomerBooking(
        bookingId: String,
        reason: String? = null,
        actionPath: String? = null
    ): HttpResponse {
        require(bookingId.matches(Regex("[A-Za-z0-9-]+")))
        val path = actionPath?.trimStart('/')?.takeIf { it.isNotBlank() } ?: "api/v1/customers/me/bookings/$bookingId/cancel"
        return httpClient.post(path) {
            requireSession()
            val normalizedReason = reason?.trim()?.takeIf { it.isNotEmpty() }
            if (normalizedReason != null) {
                contentType(ContentType.Application.Json)
                setBody(org.lenny.project.jobs.data.dto.CancelBookingRequest(normalizedReason))
            }
        }
    }

    internal suspend fun cancelProviderBooking(
        bookingId: String,
        reason: String? = null,
        actionPath: String? = null
    ): HttpResponse {
        require(bookingId.matches(Regex("[A-Za-z0-9-]+")))
        val path = actionPath?.trimStart('/')?.takeIf { it.isNotBlank() } ?: "api/v1/providers/me/bookings/$bookingId/cancel"
        return httpClient.post(path) {
            requireSession()
            val normalizedReason = reason?.trim()?.takeIf { it.isNotEmpty() }
            if (normalizedReason != null) {
                contentType(ContentType.Application.Json)
                setBody(org.lenny.project.jobs.data.dto.CancelBookingRequest(normalizedReason))
            }
        }
    }

    internal suspend fun proposeCustomerBookingReschedule(
        bookingId: String,
        request: org.lenny.project.jobs.data.dto.ProposeBookingRescheduleRequest
    ): HttpResponse {
        require(bookingId.matches(Regex("[A-Za-z0-9-]+")))
        return httpClient.post("api/v1/customers/me/bookings/$bookingId/reschedule") {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    internal suspend fun respondToCustomerBookingReschedule(
        bookingId: String,
        rescheduleId: String,
        request: org.lenny.project.jobs.data.dto.RespondToBookingRescheduleRequest
    ): HttpResponse {
        require(bookingId.matches(Regex("[A-Za-z0-9-]+")))
        require(rescheduleId.matches(Regex("[A-Za-z0-9-]+")))
        return httpClient.post("api/v1/customers/me/bookings/$bookingId/reschedule/$rescheduleId/respond") {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    internal suspend fun proposeProviderBookingReschedule(
        bookingId: String,
        request: org.lenny.project.jobs.data.dto.ProposeBookingRescheduleRequest
    ): HttpResponse {
        require(bookingId.matches(Regex("[A-Za-z0-9-]+")))
        return httpClient.post("api/v1/providers/me/bookings/$bookingId/reschedule") {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    internal suspend fun respondToProviderBookingReschedule(
        bookingId: String,
        rescheduleId: String,
        request: org.lenny.project.jobs.data.dto.RespondToBookingRescheduleRequest
    ): HttpResponse {
        require(bookingId.matches(Regex("[A-Za-z0-9-]+")))
        require(rescheduleId.matches(Regex("[A-Za-z0-9-]+")))
        return httpClient.post("api/v1/providers/me/bookings/$bookingId/reschedule/$rescheduleId/respond") {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    internal suspend fun submitProviderFeedback(
        bookingId: String,
        feedback: org.lenny.project.jobs.data.dto.BookingFeedbackRequest
    ): HttpResponse {
        require(bookingId.matches(Regex("[A-Za-z0-9-]+")))
        return httpClient.post("api/v1/customers/me/bookings/$bookingId/provider-feedback") {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(feedback)
        }
    }

    internal suspend fun submitCustomerFeedback(
        bookingId: String,
        feedback: org.lenny.project.jobs.data.dto.BookingFeedbackRequest
    ): HttpResponse {
        require(bookingId.matches(Regex("[A-Za-z0-9-]+")))
        return httpClient.post("api/v1/providers/me/bookings/$bookingId/customer-feedback") {
            requireSession()
            contentType(ContentType.Application.Json)
            setBody(feedback)
        }
    }

    internal suspend fun createReport(
        request: org.lenny.project.jobs.data.dto.CreateReportRequest
    ): HttpResponse = httpClient.post("api/v1/me/reports") {
        requireSession()
        contentType(ContentType.Application.Json)
        setBody(request)
    }

    internal suspend fun getCustomerProposal(proposalId: String): HttpResponse {
        require(proposalId.matches(Regex("[A-Za-z0-9-]+")))
        return httpClient.get("api/v1/customers/me/proposals/$proposalId") { requireSession() }
    }

    internal suspend fun getMatchedJobs(page: Int, size: Int): HttpResponse =
        httpClient.get("api/v1/providers/me/jobs") {
            requireSession()
            url.parameters.append("page", page.toString())
            url.parameters.append("size", size.toString())
        }

    internal suspend fun getProviderJob(requestId: String): HttpResponse {
        require(requestId.matches(Regex("[A-Za-z0-9-]+")))
        return httpClient.get("api/v1/providers/me/jobs/$requestId") { requireSession() }
    }

    internal suspend fun getProviderProposals(page: Int, size: Int): HttpResponse =
        httpClient.get("api/v1/providers/me/proposals") {
            requireSession()
            url.parameters.append("page", page.toString())
            url.parameters.append("size", size.toString())
        }

    internal suspend fun getCustomerProposals(requestId: String, page: Int, size: Int): HttpResponse =
        httpClient.get("${Routes.CUSTOMER_REQUESTS}/$requestId/proposals") {
            requireSession()
            url.parameters.append("page", page.toString())
            url.parameters.append("size", size.toString())
        }

    internal suspend fun submitProposal(
        requestId: String,
        proposal: org.lenny.project.jobs.data.dto.ProposalRequest
    ): HttpResponse = httpClient.post("api/v1/providers/me/requests/$requestId/proposals") {
        requireSession()
        contentType(ContentType.Application.Json)
        setBody(proposal)
    }

    internal suspend fun withdrawProposal(proposalId: String): HttpResponse =
        httpClient.post("api/v1/providers/me/proposals/$proposalId/withdraw") {
            requireSession()
        }

    internal suspend fun acceptProposal(
        proposalId: String,
        window: org.lenny.project.jobs.data.dto.AcceptProposalRequest
    ): HttpResponse = httpClient.post("api/v1/customers/me/proposals/$proposalId/accept") {
        requireSession()
        contentType(ContentType.Application.Json)
        setBody(window)
    }

    // Provider Search & Discovery
    suspend fun searchProviders(
        categoryId: String? = null,
        serviceArea: String? = null,
        available: Boolean? = null,
        minRating: Double? = null,
        minExperience: Int? = null,
        requestedDate: String? = null,
        startTime: String? = null,
        endTime: String? = null,
        pricingText: String? = null,
        budgetMax: Double? = null,
        sort: String? = null,
        page: Int = 0,
        size: Int = 20
    ): HttpResponse = httpClient.get(Routes.PROVIDERS) {
        categoryId?.let { url.parameters.append("categoryId", it) }
        serviceArea?.let { url.parameters.append("serviceArea", it) }
        available?.let { url.parameters.append("available", it.toString()) }
        minRating?.let { url.parameters.append("minRating", it.toString()) }
        minExperience?.let { url.parameters.append("minExperience", it.toString()) }
        requestedDate?.let { url.parameters.append("requestedDate", it) }
        startTime?.let { url.parameters.append("startTime", it) }
        endTime?.let { url.parameters.append("endTime", it) }
        pricingText?.let { url.parameters.append("pricingText", it) }
        budgetMax?.let { url.parameters.append("budgetMax", it.toString()) }
        sort?.let { url.parameters.append("sort", it) }
        url.parameters.append("page", page.toString())
        url.parameters.append("size", size.toString())
    }

    suspend fun getPublicProviderDetails(providerId: String): HttpResponse =
        httpClient.get("${Routes.PROVIDERS}/$providerId")

    suspend fun getProviderReviews(
        providerId: String,
        page: Int = 0,
        size: Int = 20
    ): HttpResponse {
        require(providerId.matches(Regex("[A-Za-z0-9-]+")))
        return httpClient.get("${Routes.PROVIDERS}/$providerId/reviews") {
            requireSession()
            url.parameters.append("page", page.toString())
            url.parameters.append("size", size.toString())
        }
    }

    // Provider Direct Invitations
    suspend fun getProviderInvitations(page: Int = 0, size: Int = 20): HttpResponse =
        httpClient.get(Routes.PROVIDER_INVITATIONS) {
            requireSession()
            url.parameters.append("page", page.toString())
            url.parameters.append("size", size.toString())
        }

    suspend fun getProviderInvitationDetails(invitationId: String): HttpResponse =
        httpClient.get("${Routes.PROVIDER_INVITATIONS}/$invitationId") {
            requireSession()
        }

    suspend fun acceptProviderInvitation(invitationId: String): HttpResponse =
        httpClient.post("${Routes.PROVIDER_INVITATIONS}/$invitationId/accept") {
            requireSession()
        }

    suspend fun declineProviderInvitation(invitationId: String): HttpResponse =
        httpClient.post("${Routes.PROVIDER_INVITATIONS}/$invitationId/decline") {
            requireSession()
        }

    // Support Center
    internal suspend fun getSupportRequests(page: Int = 0, size: Int = 50): HttpResponse =
        httpClient.get(Routes.SUPPORT_CASES) {
            requireSession()
            url.parameters.append("page", page.toString())
            url.parameters.append("size", size.toString())
        }

    internal suspend fun getSupportRequestDetail(requestId: String): HttpResponse {
        require(requestId.matches(Regex("[A-Za-z0-9-]+")))
        return httpClient.get(Routes.SUPPORT_CASES) {
            requireSession()
            url.appendPathSegments(requestId)
        }
    }

    internal suspend fun createSupportRequest(
        type: org.lenny.project.support.domain.SupportRequestType,
        description: String,
        bookingId: String?
    ): HttpResponse = httpClient.post(Routes.SUPPORT_CASES) {
        requireSession()
        contentType(ContentType.Application.Json)
        setBody(org.lenny.project.support.data.CreateSupportCaseRequestDto(type.name, description, bookingId))
    }

}

@Serializable
private data class MarketplaceModeRequest(
    val mode: String
)
