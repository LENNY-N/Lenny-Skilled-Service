package org.lenny.project.auth.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.lenny.project.auth.data.dto.SignUpRequest
import org.lenny.project.auth.data.dto.SignUpResponse

internal class AuthApi(private val client: HttpClient) {
    private val problemJson = Json { ignoreUnknownKeys = true }

    suspend fun registerCustomer(request: SignUpRequest): RegistrationResponse =
        register("/api/v1/auth/register/customers", request)

    suspend fun registerServiceProvider(request: SignUpRequest): RegistrationResponse =
        register("/api/v1/auth/register/service-providers", request)

    private suspend fun register(path: String, request: SignUpRequest): RegistrationResponse {
        val response = client.post(path) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        if (response.status == HttpStatusCode.Created) {
            return RegistrationResponse.Created(response.body<SignUpResponse>())
        }

        val body = response.bodyAsText()
        val problem = try {
            problemJson.decodeFromString<RegistrationProblem>(body)
        } catch (_: SerializationException) {
            null
        }
        return RegistrationResponse.Rejected(
            status = response.status.value,
            code = problem?.code,
            requestId = problem?.requestId
        )
    }
}

internal sealed interface RegistrationResponse {
    data class Created(val body: SignUpResponse) : RegistrationResponse

    data class Rejected(
        val status: Int,
        val code: String?,
        val requestId: String?
    ) : RegistrationResponse
}

@Serializable
private data class RegistrationProblem(
    val code: String? = null,
    val requestId: String? = null
)
