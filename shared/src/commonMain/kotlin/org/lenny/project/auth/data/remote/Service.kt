package org.lenny.project.auth.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.lenny.project.setup.data.dto.VerificationSubmissionRequest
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
    httpClient: HttpClient,
    sessionManager: SessionManager,
    refreshEndpoint: String = Routes.REFRESH
) {
    private val httpClient: HttpClient = httpClient.withSessionBearerAuth(sessionManager, refreshEndpoint)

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

    internal suspend fun saveProviderProfile(request: ProviderProfileRequest): HttpResponse =
        httpClient.put(Routes.PROVIDER_PROFILE) {
            requireSession()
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

    internal suspend fun authenticateWithGoogle(
        request: org.lenny.project.auth.data.dto.GoogleAuthRequest
    ): HttpResponse = httpClient.post(Routes.GOOGLE_AUTH) {
        contentType(ContentType.Application.Json)
        setBody(request)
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
}
