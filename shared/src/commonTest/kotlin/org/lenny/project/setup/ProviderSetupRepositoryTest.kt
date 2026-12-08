package org.lenny.project.setup

import org.lenny.project.profile.data.ProviderProfileRepositoryImpl
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.*
import org.lenny.project.auth.core.preferences.*
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.setup.data.repository.ProviderSetupRepositoryImpl
import org.lenny.project.setup.domain.model.*
import kotlin.test.*

class ProviderSetupRepositoryTest {
    @Test
    fun profileCategoryAndScheduleWritesUseBackendContractsAndExistingSession() = runTest {
        val methods = mutableListOf<String>()
        val client = HttpClient(MockEngine { request ->
            assertEquals("Bearer access-token", request.headers[HttpHeaders.Authorization])
            assertEquals(HttpMethod.Put, request.method)
            methods += request.url.encodedPath
            val json = Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
            when {
                request.url.encodedPath.endsWith("/profile") -> {
                    assertEquals("Sara Tadesse", json["fullName"]?.jsonPrimitive?.content)
                    assertEquals("provider@example.com", json["email"]?.jsonPrimitive?.content)
                    assertEquals("+251911234567", json["phone"]?.jsonPrimitive?.content)
                    assertEquals(4, json["experienceYears"]?.jsonPrimitive?.int)
                    assertEquals("Bole", json["serviceArea"]?.jsonPrimitive?.content)
                    respond(profileResponse, headers = jsonHeaders)
                }
                request.url.encodedPath.endsWith("/categories") -> {
                    assertEquals(listOf("plumbing"), json["categoryIds"]?.jsonArray?.map { it.jsonPrimitive.content })
                    respond("[]", headers = jsonHeaders)
                }
                else -> {
                    assertEquals("/api/v1/providers/me/availability", request.url.encodedPath)
                    assertTrue(json["available"]!!.jsonPrimitive.boolean)
                    val range = json["ranges"]!!.jsonArray.single().jsonObject
                    assertEquals("MONDAY", range["dayOfWeek"]?.jsonPrimitive?.content)
                    assertEquals("08:30:00", range["startTime"]?.jsonPrimitive?.content)
                    respond("""{"available":true,"ranges":[{"id":"range","dayOfWeek":"MONDAY","startTime":"08:30:00","endTime":"17:00:00"}],"updatedAt":"now"}""", headers = jsonHeaders)
                }
            }
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val repository = repository(client)
            assertEquals(profile(), repository.saveProfile(profile()))
            repository.saveCategories(setOf("plumbing"))
            val availability = ProviderWeeklyAvailability(true, listOf(ProviderTimeRange(ProviderWeekday.MONDAY, "08:30:00", "17:00:00")))
            assertEquals(availability, repository.saveAvailability(availability))
            assertEquals(listOf("/api/v1/providers/me/profile", "/api/v1/providers/me/categories", "/api/v1/providers/me/availability"), methods)
        } finally { client.close() }
    }

    @Test
    fun missingProfileIsNewSetupButServerErrorsAndMissingIdentityAreNotSuccess() = runTest {
        var mode = 0
        val client = HttpClient(MockEngine {
            when (mode) {
                0 -> respond("{}", HttpStatusCode.NotFound, headers = jsonHeaders)
                1 -> respond("{}", HttpStatusCode.InternalServerError, headers = jsonHeaders)
                else -> respond(profileResponse.replace("\"fullName\":\"Sara Tadesse\",", ""), headers = jsonHeaders)
            }
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val repository = repository(client)
            assertNull(repository.getProfile())
            mode = 1
            val failure = assertFailsWith<ProviderSetupException> { repository.getProfile() }
            assertEquals(ProviderSetupException.Reason.SERVER_FAILURE, failure.reason)
            mode = 2
            val identityFailure = assertFailsWith<ProviderSetupException> { repository.saveProfile(profile()) }
            assertEquals(ProviderSetupException.Reason.INVALID_RESPONSE, identityFailure.reason)
        } finally { client.close() }
    }

    @Test
    fun localizedCategoryHierarchyAndDistrictsArePublicAndUseBackendIds() = runTest {
        val client = HttpClient(MockEngine { request ->
            assertNull(request.headers[HttpHeaders.Authorization])
            if (request.url.encodedPath.endsWith("/districts")) {
                respond("""[{"id":"bole","name":"Bole","city":"Addis Ababa"}]""", headers = jsonHeaders)
            } else {
                assertEquals("/api/v1/categories", request.url.encodedPath)
                respond("""[{"id":"root","name":{"en":"Plumbing","am":"Local plumbing"},"active":true,"subcategories":[
                    {"id":"child","name":{"en":"Repairs","am":"Local repairs"},"active":true,"subcategories":[]},
                    {"id":"hidden","name":{"en":"Hidden","am":"Hidden"},"active":false,"subcategories":[]}
                ]}]""", headers = jsonHeaders)
            }
        }) { install(ContentNegotiation) { json() } }
        try {
            val repository = repository(client)
            assertEquals(listOf(ServiceArea("bole", "Bole")), repository.getDistricts())
            assertEquals(
                listOf(
                    ProviderSetupCategory(
                        id = "root",
                        name = "Local plumbing",
                        subcategories = listOf(
                            ProviderSetupCategory(
                                id = "child",
                                name = "Local repairs"
                            )
                        )
                    )
                ),
                repository.getCategories("am")
            )
        } finally { client.close() }
    }

    @Test
    fun completionRequiresBackendConfirmationBeforeClearingProgress() = runTest {
        var complete = false
        var checks = 0
        val client = HttpClient(MockEngine { request ->
            assertEquals("/api/v1/providers/me/onboarding", request.url.encodedPath)
            assertEquals("Bearer access-token", request.headers[HttpHeaders.Authorization])
            checks++
            respond("""{"accountStatus":"ACTIVE","role":"SERVICE_PROVIDER","setupComplete":$complete,"verificationStatus":"PENDING","marketplaceEligible":false}""", headers = jsonHeaders)
        }) { install(ContentNegotiation) { json() } }
        try {
            val preferences = ProviderSetupMemoryPreferences()
            val appPreferences = ProviderSetupMemoryAppPreferences()
            val repository = repository(client, preferences, appPreferences)
            repository.saveProgress(ProviderSetupStep.VERIFICATION)
            assertEquals(ProviderSetupStep.VERIFICATION, repository.getProgress().step)
            assertFailsWith<IllegalStateException> { repository.finishSetup() }
            assertEquals(ProviderSetupStep.VERIFICATION, repository.getProgress().step)
            complete = true
            repository.finishSetup()
            assertNull(repository.getProgress().step)
            assertEquals(2, checks)
        } finally { client.close() }
    }

    @Test
    fun structuredPortfolioSurvivesSavingSetupAndEditingAnUnrelatedProfileField() = runTest {
        var savedProfile = Json.parseToJsonElement(profileResponse).jsonObject
        val session = ProviderSetupFakeSession()
        val client = HttpClient(MockEngine { request ->
            assertEquals("/api/v1/providers/me/profile", request.url.encodedPath)
            if (request.method == HttpMethod.Put) {
                val payload = Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
                assertTrue("qualifications" in payload)
                assertTrue("previousWork" in payload)
                assertFalse("cv" in payload)
                assertFalse("supportingDocuments" in payload)
                savedProfile = JsonObject(savedProfile + payload)
            }
            respond(JsonObject(savedProfile + ("profilePhotoAvailable" to JsonPrimitive(false))).toString(), headers = jsonHeaders)
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val service = Service(client, session)
            val setup = ProviderSetupRepositoryImpl(service, session, ProviderSetupMemoryPreferences(), ProviderSetupMemoryAppPreferences())
            val request = profile().copy(
                portfolioSummary = "Renovations and repairs.",
                qualifications = listOf(ProviderQualification("Trade certificate", "", 2021)),
                previousWork = listOf(ProviderPreviousWork("Kitchen repair", "Replaced pipes.", "https://example.test/work.jpg"))
            )

            val saved = setup.saveProfile(request)
            assertEquals(request.qualifications, saved.qualifications)
            assertEquals(request.previousWork, saved.previousWork)

            val account = ProviderProfileRepositoryImpl(service, session)
            val original = account.getProfile()
            val edited = account.saveProfile(original.copy(professionalDescription = "Updated professional bio."))
            assertEquals("Updated professional bio.", edited.professionalDescription)
            assertEquals(request.portfolioSummary, edited.portfolioSummary)
            assertEquals(request.qualifications, edited.qualifications)
            assertEquals(request.previousWork, edited.previousWork)
        } finally {
            client.close()
        }
    }

    @Test
    fun recoversLegacyStructuredDraftFromFlattenedOverview() {
        val local = ProviderExperienceDraft(
            summary = "Repairs",
            qualifications = listOf(ProviderQualification("Certificate", "TVET")),
            work = listOf(ProviderPreviousWork("New drain", "Replaced the drain."))
        )
        val legacy = profile().copy(
            portfolioSummary = local.legacyPortfolioSummary(),
            qualifications = emptyList(),
            previousWork = emptyList()
        )
        assertEquals(local, legacy.restoreExperience(local))
        val published = legacy.copy(portfolioSummary = "Updated on another device")
        assertEquals(ProviderExperienceDraft(summary = "Updated on another device"), published.restoreExperience(local))
    }

    @Test
    fun verificationUsesMultipartFilesAndRequiresMatchingServerEvidence() = runTest {
        var validConfirmation = true
        val client = HttpClient(MockEngine { request ->
            assertEquals("/api/v1/providers/me/verification/submissions", request.url.encodedPath)
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("Bearer access-token", request.headers[HttpHeaders.Authorization])
            assertTrue(request.body.contentType.toString().startsWith("multipart/form-data"))
            val body = request.body.toByteArray().decodeToString()
            assertTrue(body.contains("application/json"))
            assertTrue(body.contains("application/pdf"))
            assertTrue(body.contains("%PDF-provider-test"))
            assertTrue(body.contains("provider-evidence-0"))
            assertTrue(body.contains("\"type\":\"CV\""))
            assertTrue(body.contains("%PDF-provider-resume"))
            val cvIdentifier = if (validConfirmation) "provider-evidence-1" else "unrelated"
            respond("""{"id":"verification","subjectUserId":"provider","status":"PENDING","submissions":[{"id":"submission","submittedAt":"now","evidence":[{"id":"evidence","identifier":"provider-evidence-0"},{"id":"cv","identifier":"$cvIdentifier"}]}]}""", headers = jsonHeaders)
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val repository = repository(client)
            val files = listOf(
                ProviderEvidence("Government ID", "provider-evidence-0", "document.pdf", "application/pdf", "%PDF-provider-test".encodeToByteArray()),
                ProviderEvidence("CV", "provider-evidence-1", "resume.pdf", "application/pdf", "%PDF-provider-resume".encodeToByteArray())
            )
            repository.submitVerification(files)
            validConfirmation = false
            assertEquals(ProviderSetupException.Reason.INVALID_RESPONSE,
                assertFailsWith<ProviderSetupException> { repository.submitVerification(files) }.reason)
        } finally { client.close() }
    }

    @Test
    fun previousWorkUploadUsesMultipartAndReturnsImageUrl() = runTest {
        val client = HttpClient(MockEngine { request ->
            assertEquals("/api/v1/providers/me/previous-work", request.url.encodedPath)
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("Bearer access-token", request.headers[HttpHeaders.Authorization])
            assertTrue(request.body.contentType.toString().startsWith("multipart/form-data"))
            val body = request.body.toByteArray().decodeToString()
            assertTrue(body.contains("Kitchen repair"))
            assertTrue(body.contains("Replaced sink trap."))
            assertTrue(body.contains("image/jpeg"))
            assertTrue(body.contains("jpeg-bytes"))
            respond(
                """{"title":"Kitchen repair","description":"Replaced sink trap.","imageUrl":"https://cdn.example.test/work-1.jpg"}""",
                status = HttpStatusCode.Created,
                headers = jsonHeaders
            )
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val saved = repository(client).uploadPreviousWork(
                title = "Kitchen repair",
                description = "Replaced sink trap.",
                bytes = "jpeg-bytes".encodeToByteArray(),
                fileName = "work.jpg",
                mimeType = "image/jpeg"
            )
            assertEquals(
                ProviderPreviousWork("Kitchen repair", "Replaced sink trap.", "https://cdn.example.test/work-1.jpg"),
                saved
            )
        } finally { client.close() }
    }

    private fun repository(
        client: HttpClient,
        preferences: ProviderSetupMemoryPreferences = ProviderSetupMemoryPreferences(),
        appPreferences: ProviderSetupMemoryAppPreferences = ProviderSetupMemoryAppPreferences()
    ) = ProviderSetupRepositoryImpl(Service(client, ProviderSetupFakeSession()), ProviderSetupFakeSession(), preferences, appPreferences)

    private fun profile() = ProviderProfessionalProfile("Sara Tadesse", "provider@example.com", "+251911234567", 4,
        listOf("Repairs"), "Bole", "ETB 450", "Experienced professional providing repairs.")

    private val profileResponse = """{"accountId":"provider","fullName":"Sara Tadesse","email":"provider@example.com","phone":"+251911234567","experienceYears":4,"skills":["Repairs"],"serviceArea":"Bole","pricingSummary":"ETB 450","professionalDescription":"Experienced professional providing repairs.","setupComplete":false,"createdAt":"now","updatedAt":"now"}"""
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
}

internal class ProviderSetupMemoryPreferences : ProviderSetupPreferences {
    private val defaults = mutableMapOf<String, ProviderSetupDefaults>()
    private val drafts = mutableMapOf<String, ProviderExperienceDraft>()
    override suspend fun getDefaults(accountId: String) = defaults[accountId] ?: ProviderSetupDefaults()
    override suspend fun saveDefaults(accountId: String, defaults: ProviderSetupDefaults) { this.defaults[accountId] = defaults }
    override suspend fun getExperienceDraft(accountId: String) = drafts[accountId] ?: ProviderExperienceDraft()
    override suspend fun saveExperienceDraft(accountId: String, draft: ProviderExperienceDraft) { drafts[accountId] = draft }
}

internal class ProviderSetupMemoryAppPreferences : AppPreferences {
    private val steps = mutableMapOf<String, ProviderSetupStep>()
    private val setupComplete = mutableMapOf<Pair<String, AccountRole>, Boolean>()
    private val roles = mutableMapOf<String, AccountRole>()
    private var seen = true
    private val revision = MutableStateFlow(0L)
    override suspend fun hasSeenOnboarding() = seen
    override suspend fun setOnboardingSeen(seen: Boolean) { this.seen = seen; revision.value++ }
    override suspend fun getSelectedRole(accountId: String): AccountRole? = roles[accountId] ?: AccountRole.SERVICE_PROVIDER
    override suspend fun saveSelectedRole(accountId: String, role: AccountRole) { roles[accountId] = role; revision.value++ }
    override suspend fun getProviderSetupStep(accountId: String) = steps[accountId]
    override suspend fun saveProviderSetupStep(accountId: String, step: ProviderSetupStep) { steps[accountId] = step; revision.value++ }
    override suspend fun clearProviderSetupStep(accountId: String) { steps.remove(accountId); revision.value++ }
    override suspend fun completeProviderSetup(accountId: String) {
        steps.remove(accountId)
        setupComplete[accountId to AccountRole.SERVICE_PROVIDER] = true
        revision.value++
    }
    override suspend fun isSetupComplete(accountId: String, role: AccountRole) = setupComplete[accountId to role] == true
    override suspend fun setSetupComplete(accountId: String, role: AccountRole, complete: Boolean) { setupComplete[accountId to role] = complete; revision.value++ }
    override fun observeAccount(accountId: String?) = revision.map {
        if (accountId == null) AppPreferencesSnapshot(onboardingSeen = seen)
        else AppPreferencesSnapshot(
            onboardingSeen = seen,
            selectedRole = roles[accountId] ?: AccountRole.SERVICE_PROVIDER,
            providerSetupStep = steps[accountId],
            customerSetupComplete = setupComplete[accountId to AccountRole.CUSTOMER] == true,
            providerSetupComplete = setupComplete[accountId to AccountRole.SERVICE_PROVIDER] == true
        )
    }
}
