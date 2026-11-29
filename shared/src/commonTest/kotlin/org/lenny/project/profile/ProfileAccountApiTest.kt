package org.lenny.project.profile

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.*
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.profile.data.ProfileAccountRepositoryImpl
import org.lenny.project.profile.data.ProviderProfileRepositoryImpl
import org.lenny.project.profile.domain.*
import org.lenny.project.setup.domain.model.ProviderProfessionalProfile
import kotlin.test.*

class ProfileAccountApiTest {
    @Test fun providerSaveConfirmsTimeoutWithReadbackBeforeUpdatingSession() = runTest {
        val methods = mutableListOf<HttpMethod>()
        var storedName = "Old Name"
        val client = HttpClient(MockEngine { request ->
            assertEquals("/api/v1/providers/me/profile", request.url.encodedPath)
            methods += request.method
            if (request.method == HttpMethod.Put) {
                respond("", HttpStatusCode.GatewayTimeout)
            } else {
                respond(
                    """{"accountId":"account","fullName":"$storedName","email":"person@example.com","experienceYears":4,"skills":["Plumbing"],"serviceArea":"Bole","pricingSummary":"","professionalDescription":"Experienced provider"}""",
                    headers = jsonHeaders
                )
            }
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val session = ProfileSession()
            val repository = ProviderProfileRepositoryImpl(Service(client, session), session)
            val edit = ProviderProfessionalProfile(
                "New Name", "person@example.com", null, 4, listOf("Plumbing"),
                "Bole", "", "Experienced provider"
            )
            val initialName = session.currentUser.value?.fullName
            assertFailsWith<ProfileSaveUnconfirmedException> { repository.saveProfile(edit) }
            assertEquals(initialName, session.currentUser.value?.fullName)

            storedName = edit.fullName
            assertEquals(edit, repository.saveProfile(edit))
            assertEquals(edit.fullName, session.currentUser.value?.fullName)
            assertEquals(listOf(HttpMethod.Put, HttpMethod.Get, HttpMethod.Put, HttpMethod.Get), methods)
        } finally { client.close() }
    }

    @Test fun providerProfileReadsItsOwnPhotoUrlIndependentlyOfTheLoginAccount() = runTest {
        var photoUrl: String? = "https://example.com/provider.jpg"
        var photoAvailable = true
        var photoRequests = 0
        val photoBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47)
        val client = HttpClient(MockEngine { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            assertEquals("localhost", request.url.host)
            when (request.url.encodedPath) {
                "/api/v1/providers/me/profile" -> respond(
                    """{"accountId":"account","fullName":"Provider Name","email":"person@example.com","experienceYears":4,"skills":[],"serviceArea":"Bole","pricingSummary":"","professionalDescription":"","profilePhotoAvailable":$photoAvailable,"profilePhotoUrl":${photoUrl?.let { JsonPrimitive(it) } ?: JsonNull}}""",
                    headers = jsonHeaders
                )
                "/api/v1/me/profile-photo" -> {
                    photoRequests++
                    respond(photoBytes, headers = headersOf(HttpHeaders.ContentType, "image/png"))
                }
                else -> error("Unexpected profile request")
            }
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val session = ProfileSession()
            assertNull(session.currentUser.value!!.profilePhotoUrl)
            val repository = ProviderProfileRepositoryImpl(Service(client, session), session)
            assertEquals(photoUrl, repository.getProfile().profilePhotoUrl)
            photoUrl = null
            val profileWithPhoto = repository.getProfile()
            assertNull(profileWithPhoto.profilePhotoUrl)
            assertContentEquals(photoBytes, profileWithPhoto.profilePhotoBytes)
            photoAvailable = false
            assertNull(repository.getProfile().profilePhotoBytes)
            assertEquals(2, photoRequests)
        } finally { client.close() }
    }

    @Test fun preferencePutPreservesAllFourFieldsAndCategoriesUseTheirOwnEndpoint() = runTest {
        val calls = mutableListOf<String>()
        val client = HttpClient(MockEngine { request ->
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            assertEquals(HttpMethod.Put, request.method)
            calls += request.url.encodedPath
            val body = Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
            when (request.url.encodedPath) {
                "/api/v1/me/preferences" -> {
                    assertEquals(setOf("preferredLanguage", "marketplaceNotificationsEnabled", "communicationNotificationsEnabled", "supportNotificationsEnabled"), body.keys)
                    assertEquals("AM", body["preferredLanguage"]!!.jsonPrimitive.content)
                    assertFalse(body["marketplaceNotificationsEnabled"]!!.jsonPrimitive.boolean)
                    assertTrue(body["communicationNotificationsEnabled"]!!.jsonPrimitive.boolean)
                    assertFalse(body["supportNotificationsEnabled"]!!.jsonPrimitive.boolean)
                    respond(body.toString(), headers = jsonHeaders)
                }
                "/api/v1/providers/me/categories" -> {
                    assertEquals(setOf("categoryIds"), body.keys)
                    respond("""[{"id":"plumbing","name":{"en":"Plumbing","am":"Plumbing"},"active":true,"subcategories":[]}]""", headers = jsonHeaders)
                }
                else -> error("Unexpected profile request")
            }
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val session = ProfileSession()
            val repository = ProfileAccountRepositoryImpl(Service(client, session), session)
            val preferences = ProfilePreferences("AM", false, true, false)
            assertEquals(preferences, repository.savePreferences(preferences))
            assertEquals(setOf("plumbing"), repository.saveCategories(setOf("plumbing")))
            assertEquals(listOf("/api/v1/me/preferences", "/api/v1/providers/me/categories"), calls)
        } finally { client.close() }
    }

    @Test fun providerPutIncludesPreservedPricingPortfolioAndContactsWithoutCategoriesOrSchedule() = runTest {
        val client = HttpClient(MockEngine { request ->
            assertEquals("/api/v1/providers/me/profile", request.url.encodedPath)
            assertEquals(HttpMethod.Put, request.method)
            val body = Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
            assertEquals(setOf("fullName", "email", "phone", "experienceYears", "skills", "serviceArea", "pricingSummary", "professionalDescription", "portfolioSummary"), body.keys)
            assertEquals("Existing prices", body["pricingSummary"]!!.jsonPrimitive.content)
            assertEquals("Existing portfolio", body["portfolioSummary"]!!.jsonPrimitive.content)
            respond(JsonObject(body + ("accountId" to JsonPrimitive("account"))).toString(), headers = jsonHeaders)
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val session = ProfileSession()
            val repository = ProviderProfileRepositoryImpl(Service(client, session), session)
            val profile = ProviderProfessionalProfile("New Name", "person@example.com", null, 4, listOf("Plumbing"), "Bole", "Existing prices",
                "Experienced professional offering plumbing services.", "Existing portfolio")
            assertEquals(profile, repository.saveProfile(profile))
        } finally { client.close() }
    }

    @Test fun verificationReadsBackendStatusAndDownloadsEvidenceWithSessionAuth() = runTest {
        val id = "00000000-0000-0000-0000-000000000001"
        val paths = mutableListOf<String>()
        val client = HttpClient(MockEngine { request ->
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            paths += request.url.encodedPath
            if (request.url.encodedPath.endsWith("/content")) respond(byteArrayOf(1, 2, 3))
            else respond("""{"subjectUserId":"account","status":"PENDING","submissions":[{"submittedAt":"2026-11-18","evidence":[{"id":"$id","originalFilename":"identity.pdf","type":"National ID"}]}]}""", headers = jsonHeaders)
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val session = ProfileSession()
            val repository = ProfileAccountRepositoryImpl(Service(client, session), session)
            val verification = repository.getVerification(ProfileRole.CUSTOMER)
            assertEquals("PENDING", verification.status)
            assertEquals("identity.pdf", verification.evidence.single().fileName)
            assertContentEquals(byteArrayOf(1, 2, 3), repository.downloadEvidence(id))
            assertEquals(listOf("/api/v1/customers/me/verification", "/api/v1/verifications/evidence/$id/content"), paths)
        } finally { client.close() }
    }

    @Test fun customerPhotoLoadsFromAuthenticatedEndpointWithoutPhotoUrl() = runTest {
        val bytes = byteArrayOf(1, 2, 3)
        val client = HttpClient(MockEngine { request ->
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            when (request.url.encodedPath) {
                "/api/v1/customers/me/profile" -> respond(
                    """{"accountId":"account","fullName":"Customer"}""", headers = jsonHeaders)
                "/api/v1/me/profile-photo" -> respond(bytes,
                    headers = headersOf(HttpHeaders.ContentType, "image/jpeg"))
                else -> error("Unexpected request")
            }
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val session = ProfileSession()
            val repository = org.lenny.project.profile.data.CustomerProfileRepositoryImpl(Service(client, session), session)
            assertContentEquals(bytes, repository.getProfile().profilePhotoBytes)
        } finally { client.close() }
    }

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
}
