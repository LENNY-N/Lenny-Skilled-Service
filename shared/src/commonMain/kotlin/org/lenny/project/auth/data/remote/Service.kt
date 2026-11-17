package org.lenny.project.auth.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.lenny.project.setup.data.dto.VerificationSubmissionRequest
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.dto.LoginRequest
import org.lenny.project.auth.data.dto.RefreshRequest
import org.lenny.project.auth.data.dto.SignUpRequest
import org.lenny.project.setup.data.dto.CreateCustomerProfileRequest
import org.lenny.project.setup.data.dto.UpdateCustomerProfileRequest

import org.lenny.project.setup.data.dto.ProviderProfileRequest
import org.lenny.project.setup.data.dto.ProviderCategoriesRequest
import org.lenny.project.setup.data.dto.ProviderAvailabilityDto
import org.lenny.project.setup.domain.model.ProviderEvidence

class Service(
    private val httpClient: HttpClient,
    private val sessionManager: SessionManager
) {
    suspend fun getProviderProfile(): HttpResponse = httpClient.get(Routes.PROVIDER_PROFILE) {
        bearerAuth(sessionManager.getAccessToken())
    }

    internal suspend fun saveProviderProfile(request: ProviderProfileRequest): HttpResponse =
        httpClient.put(Routes.PROVIDER_PROFILE) {
            bearerAuth(sessionManager.getAccessToken())
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun getProviderCategories(): HttpResponse = httpClient.get(Routes.PROVIDER_CATEGORIES) {
        bearerAuth(sessionManager.getAccessToken())
    }

    internal suspend fun saveProviderCategories(request: ProviderCategoriesRequest): HttpResponse =
        httpClient.put(Routes.PROVIDER_CATEGORIES) {
            bearerAuth(sessionManager.getAccessToken())
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun getProviderAvailability(): HttpResponse = httpClient.get(Routes.PROVIDER_AVAILABILITY) {
        bearerAuth(sessionManager.getAccessToken())
    }

    internal suspend fun saveProviderAvailability(request: ProviderAvailabilityDto): HttpResponse =
        httpClient.put(Routes.PROVIDER_AVAILABILITY) {
            bearerAuth(sessionManager.getAccessToken())
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun submitProviderVerification(evidence: List<ProviderEvidence>): HttpResponse =
        httpClient.post(Routes.PROVIDER_VERIFICATION_SUBMISSIONS) {
            bearerAuth(sessionManager.getAccessToken())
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

    suspend fun getCategories(): HttpResponse = httpClient.get(Routes.CATEGORIES)

    suspend fun getDistricts(): HttpResponse = httpClient.get(Routes.DISTRICTS)

    suspend fun submitCustomerVerification(
        metadata: VerificationSubmissionRequest,
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): HttpResponse = httpClient.post(Routes.CUSTOMER_VERIFICATION_SUBMISSIONS) {
        bearerAuth(sessionManager.getAccessToken())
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

    // Authentication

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

    // Customer onboarding

    suspend fun getOnboarding(): HttpResponse =
        httpClient.get(Routes.ONBOARDING) {
            bearerAuth(sessionManager.getAccessToken())
        }

    // Customer profile

    suspend fun getCustomerProfile(): HttpResponse =
        httpClient.get(Routes.CUSTOMER_PROFILE) {
            bearerAuth(sessionManager.getAccessToken())
        }

    suspend fun updateCustomerProfile(
        request: UpdateCustomerProfileRequest
    ): HttpResponse =
        httpClient.put(Routes.CUSTOMER_PROFILE) {
            bearerAuth(sessionManager.getAccessToken())
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    // Account

    suspend fun getMe(): HttpResponse =
        httpClient.get(Routes.ME) {
            bearerAuth(sessionManager.getAccessToken())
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
            bearerAuth(sessionManager.getAccessToken())
        }
    // Customer profile setup â€” initial creation
    suspend fun createCustomerProfile(
        request: CreateCustomerProfileRequest
    ): HttpResponse =
        httpClient.put(Routes.CUSTOMER_PROFILE) {
            bearerAuth(sessionManager.getAccessToken())
            contentType(ContentType.Application.Json)
            setBody(request)
        }
}
