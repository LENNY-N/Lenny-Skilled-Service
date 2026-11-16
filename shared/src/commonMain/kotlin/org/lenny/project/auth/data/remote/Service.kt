package org.lenny.project.auth.data.remote

import io.ktor.client.HttpClient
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

class Service(
    private val httpClient: HttpClient,
    private val sessionManager: SessionManager
) {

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
    // Customer profile setup — initial creation
    suspend fun createCustomerProfile(
        request: CreateCustomerProfileRequest
    ): HttpResponse =
        httpClient.put(Routes.CUSTOMER_PROFILE) {
            bearerAuth(sessionManager.getAccessToken())
            contentType(ContentType.Application.Json)
            setBody(request)
        }
}