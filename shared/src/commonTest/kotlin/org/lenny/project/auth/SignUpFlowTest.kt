//package org.lenny.project.auth
//
//import io.ktor.client.HttpClient
//import io.ktor.client.engine.mock.MockEngine
//import io.ktor.client.engine.mock.MockRequestHandler
//import io.ktor.client.engine.mock.respond
//import io.ktor.client.engine.mock.toByteArray
//import io.ktor.client.request.HttpRequestData
//import io.ktor.http.ContentType
//import io.ktor.http.HttpHeaders
//import io.ktor.http.HttpMethod
//import io.ktor.http.HttpStatusCode
//import io.ktor.http.headersOf
//import kotlinx.coroutines.Dispatchers
//import kotlinx.coroutines.ExperimentalCoroutinesApi
//import kotlinx.coroutines.test.StandardTestDispatcher
//import kotlinx.coroutines.test.TestScope
//import kotlinx.coroutines.test.advanceUntilIdle
//import kotlinx.coroutines.test.resetMain
//import kotlinx.coroutines.test.runTest
//import kotlinx.coroutines.test.setMain
//import kotlinx.io.IOException
//import kotlinx.serialization.json.Json
//import kotlinx.serialization.json.buildJsonObject
//import kotlinx.serialization.json.put
//import org.lenny.project.auth.data.remote.AuthApi
//import org.lenny.project.auth.data.repository.AuthRepositoryImpl
//import org.lenny.project.auth.domain.model.AccountRole
//import org.lenny.project.auth.domain.model.AccountStatus
//import org.lenny.project.auth.domain.model.SignUpResult
//import org.lenny.project.auth.domain.usecase.SignUpUseCase
//import org.lenny.project.auth.presentation.signup.SignUpNavigation
//import org.lenny.project.auth.presentation.signup.SignUpViewModel
//import kotlin.test.Test
//import kotlin.test.assertEquals
//import kotlin.test.assertFalse
//import kotlin.test.assertIs
//import kotlin.test.assertNull
//import kotlin.test.assertTrue
//import kotlin.test.fail
//
//@OptIn(ExperimentalCoroutinesApi::class)
//class SignUpFlowTest {
//    @Test
//    fun customerSubmissionEmitsSuccessAndBlocksDuplicateRequests() = runTest {
//        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
//        try {
//            var requests = 0
//            withUseCase(handler = { request ->
//                requests++
//                assertRegistrationRequest(request, "/api/v1/auth/register/customers")
//                respond(
//                    content = registrationJson("CUSTOMER"),
//                    status = HttpStatusCode.Created,
//                    headers = headersOf(HttpHeaders.ContentType, "application/json")
//                )
//            }) { useCase ->
//                val model = SignUpViewModel(useCase)
//                model.onEmailChanged("  $email  ")
//                model.onPasswordChanged(password)
//                model.onConfirmPasswordChanged(password)
//                model.onSignUpClicked(UserRole.CUSTOMER)
//                assertTrue(model.state.value.isSubmitting)
//                model.onSignUpClicked(UserRole.CUSTOMER)
//
//                advanceUntilIdle()
//
//                assertEquals(1, requests)
//                val state = model.state.value
//                assertFalse(state.isSubmitting)
//                assertNull(state.failure)
//                assertEquals("", state.password)
//                assertEquals("", state.confirmPassword)
//                val success = assertIs<SignUpNavigation.Registered>(model.takeNavigation()).result
//                assertEquals(setOf(AccountRole.CUSTOMER), success.user.roles)
//                assertEquals("sample-access-token", success.session.accessToken)
//                assertNull(model.takeNavigation())
//            }
//        } finally {
//            Dispatchers.resetMain()
//        }
//    }
//
////    @Test
////    fun loginClickRequestsNavigationOnceWithoutRegistering() = runTest {
////        withUseCase(handler = { fail("Login click sent a registration request") }) { useCase ->
////            val model = SignUpViewModel(useCase)
////            model.onLoginClicked()
////            model.onLoginClicked()
////
////            assertEquals(SignUpNavigation.Login, model.takeNavigation())
////            assertNull(model.takeNavigation())
////        }
////    }
//
//    @Test
//    fun providerRegistrationUsesProviderEndpointAndMapsTheResponse() = runTest {
//        withUseCase(handler = { request ->
//            assertRegistrationRequest(request, "/api/v1/auth/register/service-providers")
//            respond(
//                content = registrationJson("SERVICE_PROVIDER"),
//                status = HttpStatusCode.Created,
//                headers = headersOf(HttpHeaders.ContentType, "application/json")
//            )
//        }) { useCase ->
//            val success = assertIs<SignUpResult.Success>(
//                useCase.signUpServiceProvider("  $email  ", password)
//            )
//            assertEquals("account-id", success.user.id)
//            assertEquals(email, success.user.email)
//            assertEquals(AccountStatus.ACTIVE, success.user.status)
//            assertEquals(setOf(AccountRole.SERVICE_PROVIDER), success.user.roles)
//            assertEquals("sample-refresh-token", success.session.refreshToken)
//        }
//    }
//
//    @Test
//    fun invalidEmailAndOutOfRangePasswordsDoNotReachTheBackend() = runTest {
//        withUseCase(handler = { fail("Invalid input sent an HTTP request") }) { useCase ->
//            assertEquals(SignUpResult.Failure.INVALID_INPUT, useCase.signUpCustomer("invalid", password))
//            assertEquals(SignUpResult.Failure.INVALID_INPUT, useCase.signUpCustomer(email, "x".repeat(11)))
//            assertEquals(SignUpResult.Failure.INVALID_INPUT, useCase.signUpCustomer(email, "x".repeat(129)))
//        }
//    }
//
//    @Test
//    fun validationProblemMapsToInvalidInput() = runTest {
//        withUseCase(handler = {
//            respond(
//                content = """{"code":"request.validation_failed","requestId":"test-id","status":400}""",
//                status = HttpStatusCode.BadRequest,
//                headers = headersOf(HttpHeaders.ContentType, "application/problem+json")
//            )
//        }) { useCase ->
//            assertEquals(SignUpResult.Failure.INVALID_INPUT, useCase.signUpCustomer(email, password))
//        }
//    }
//
//    @Test
//    fun duplicateContactMapsToTheSameFailureWithOrWithoutAProblemBody() = runTest {
//        val problemBodies = listOf(
//            """{"code":"identity.contact_already_registered","requestId":"test-id"}""",
//            "malformed response"
//        )
//        for (body in problemBodies) {
//            withUseCase(handler = {
//                respond(
//                    content = body,
//                    status = HttpStatusCode.Conflict,
//                    headers = headersOf(HttpHeaders.ContentType, "application/problem+json")
//                )
//            }) { useCase ->
//                assertEquals(
//                    SignUpResult.Failure.CONTACT_ALREADY_REGISTERED,
//                    useCase.signUpCustomer(email, password)
//                )
//            }
//        }
//    }
//
//    @Test
//    fun transportFailureMapsToNetworkFailure() = runTest {
//        withUseCase(handler = { throw IOException("Simulated connection failure") }) { useCase ->
//            assertEquals(SignUpResult.Failure.NETWORK_FAILURE, useCase.signUpCustomer(email, password))
//        }
//    }
//
//    private suspend fun TestScope.withUseCase(
//        handler: MockRequestHandler,
//        test: suspend (SignUpUseCase) -> Unit
//    ) {
//        val testDispatcher = StandardTestDispatcher(testScheduler)
//        val client = HttpClient(MockEngine) {
//            engine {
//                dispatcher = testDispatcher
//                addHandler(handler)
//            }
//            configureAuthHttpClient("https://signup.example.test")
//        }
//        try {
//            test(SignUpUseCase(AuthRepositoryImpl(AuthApi(client))))
//        } finally {
//            client.close()
//        }
//    }
//
//    private suspend fun assertRegistrationRequest(request: HttpRequestData, path: String) {
//        assertEquals(HttpMethod.Post, request.method)
//        assertEquals("https://signup.example.test$path", request.url.toString())
//        assertEquals(ContentType.Application.Json, request.body.contentType?.withoutParameters())
//        val expectedBody = buildJsonObject {
//            put("email", email)
//            put("password", password)
//        }
//        assertEquals(expectedBody, Json.parseToJsonElement(request.body.toByteArray().decodeToString()))
//    }
//
//    private fun registrationJson(role: String) = """
//        {
//          "tokenType": "Bearer",
//          "accessToken": "sample-access-token",
//          "accessTokenExpiresAt": "2026-11-10T18:00:00Z",
//          "refreshToken": "sample-refresh-token",
//          "refreshTokenExpiresAt": "2026-12-10T17:45:00Z",
//          "user": {
//            "id": "account-id",
//            "email": "$email",
//            "status": "ACTIVE",
//            "roles": ["$role"]
//          }
//        }
//    """.trimIndent()
//
//    private companion object {
//        const val email = "customer@example.test"
//        const val password = " example-password "
//    }
//}
