package org.lenny.project.auth.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.utils.EmptyContent.contentType
import io.ktor.http.ContentType
import io.ktor.http.contentType
import org.lenny.project.auth.data.dto.LoginRequest
import org.lenny.project.auth.data.dto.SignUpRequest


class AuthService(private val httpClient: HttpClient) {

    suspend fun registerCustomer(
        request: SignUpRequest
    ): HttpResponse =
        httpClient.post(AuthRoutes.REGISTER_CUSTOMER) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun registerServiceProvider(
        request: SignUpRequest
    ): HttpResponse =
        httpClient.post(AuthRoutes.REGISTER_SERVICE_PROVIDER) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    suspend fun login(
        request: LoginRequest
    ): HttpResponse =
        httpClient.post(AuthRoutes.LOGIN) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
}
