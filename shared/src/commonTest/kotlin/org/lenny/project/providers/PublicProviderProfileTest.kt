package org.lenny.project.providers

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.HttpHeaders
import io.ktor.http.Url
import io.ktor.http.headersOf
import io.ktor.http.encodedPath
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.jobs.domain.model.ProviderBookingHours
import org.lenny.project.providers.data.repository.ProvidersRepositoryImpl
import org.lenny.project.providers.data.repository.publicPhotoUrl
import org.lenny.project.providers.domain.model.upcomingAvailability
import org.lenny.project.setup.TestSession
import kotlin.test.*
import kotlin.time.Instant

class PublicProviderProfileTest {
    @Test fun mapsThePublicNameMainCategoryDistrictPortfolioAndPhoto() = runTest {
        val providerJson = """
            {
              "providerId":"provider-1",
              "name":"Real Provider Name",
              "professionalDescription":"Public bio",
              "pricingSummary":"ETB 500",
              "serviceArea":"All Addis Ababa",
              "districtName":"Bole",
              "experienceYears":4,
              "available":true,
              "verificationApproved":true,
              "ratingCount":0,
              "profileUpdatedAt":"2026-11-24T09:00:00Z",
              "profilePhotoAvailable":true,
              "profilePhotoUrl":"/api/v1/providers/provider-1/profile-photo",
              "portfolioSummary":"Residential plumbing",
              "categories":[
                {"id":"child","parentId":"plumbing","name":{"en":"Pipe Repair","am":"Pipe Repair"},"active":true,"subcategories":[]},
                {"id":"other","name":{"en":"Appliance Repair","am":"Appliance Repair"},"active":true,"subcategories":[]},
                {"id":"plumbing","name":{"en":"Plumbing","am":"Plumbing"},"active":true,"subcategories":[]}
              ]
            }
        """.trimIndent()
        val client = HttpClient(MockEngine { request ->
            if (request.url.encodedPath.endsWith("/profile-photo")) {
                assertEquals("Bearer test-token", request.headers[HttpHeaders.Authorization])
                return@MockEngine respond(byteArrayOf(1, 2, 3), headers = headersOf(HttpHeaders.ContentType, "image/png"))
            }
            val body = if (request.url.encodedPath == "/api/v1/providers/provider-1") {
                providerJson.removeSuffix("}") + """,
                    "qualifications":[{"title":"Trade certificate","awardedYear":2021}],
                    "previousWork":[{"title":"Kitchen repair","description":"Replaced pipes.","imageUrl":"https://example.test/work.jpg"}]
                }"""
            } else if (request.url.encodedPath == "/api/v1/providers/provider-2") {
                providerJson.replace("\"name\":\"Real Provider Name\",", "").replace("\"districtName\":\"Bole\",", "")
            } else {
                assertEquals("plumbing", request.url.parameters["categoryId"])
                """{"items":[$providerJson],"page":0,"size":20,"totalItems":1,"totalPages":1,"hasNext":false}"""
            }
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            defaultRequest { url("https://example.test/") }
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        try {
            val repository = ProvidersRepositoryImpl(Service(client, TestSession()))
            val match = repository.searchProviders(categoryId = "plumbing").getOrThrow().single()
            assertEquals("Real Provider Name", match.name)
            assertEquals("Plumbing", match.trade)
            assertEquals(listOf("other", "plumbing"), match.mainCategories.map { it.id })
            assertEquals("Bole", match.publicDistrict)
            assertEquals(listOf("All Addis Ababa"), match.serviceAreas)
            assertEquals("Residential plumbing", match.portfolioSummary)
            assertEquals("https://example.test/api/v1/providers/provider-1/profile-photo", match.profilePhotoUrl)
            assertEquals(0.0f, match.rating)
            val photoPath = assertNotNull(match.profilePhotoPath)
            assertEquals("/api/v1/providers/provider-1/profile-photo", photoPath)
            assertContentEquals(byteArrayOf(1, 2, 3), repository.getProfilePhoto(photoPath))
            assertFailsWith<IllegalArgumentException> { repository.getProfilePhoto("https://outside.example/profile.jpg") }
            assertFailsWith<IllegalArgumentException> { repository.getProfilePhoto("/https://outside.example/profile.jpg") }

            val published = repository.getProvider("provider-1").getOrThrow()
            assertEquals("Trade certificate", published.qualifications.single().title)
            assertEquals(2021, published.qualifications.single().awardedYear)
            assertEquals("Kitchen repair", published.previousWork.single().title)
            assertEquals("https://example.test/work.jpg", published.previousWork.single().imageUrl)
            val details = repository.getProvider("provider-2").getOrThrow()
            assertFalse(details.hasPublicName)
            assertNull(details.publicDistrict)
            assertEquals(match.profilePhotoUrl, details.profilePhotoUrl)
        } finally {
            client.close()
        }
    }

    @Test fun handlesAbsoluteAndRelativePhotosAndRejectsLocalFiles() {
        val base = Url("https://example.test:8443/api/v1/providers")
        assertEquals("https://cdn.example.test/profile.jpg", publicPhotoUrl(base, "https://cdn.example.test/profile.jpg"))
        assertEquals("https://example.test:8443/images/profile.jpg", publicPhotoUrl(base, "images/profile.jpg"))
        assertNull(publicPhotoUrl(base, "file:///profile.jpg"))
        assertNull(publicPhotoUrl(base, " "))
    }

    @Test fun convertsWeeklyHoursToUpcomingDatesInAddisAbaba() {
        val hours = listOf(
            ProviderBookingHours("TUESDAY", "08:00:00", "09:00:00"),
            ProviderBookingHours("TUESDAY", "13:00:00", "15:00:00"),
            ProviderBookingHours("WEDNESDAY", "09:00:00", "10:00:00"),
            ProviderBookingHours("MONDAY", "08:00:00", "07:00:00")
        )
        val slots = upcomingAvailability(hours, now = Instant.parse("2026-11-24T08:00:00Z"))
        assertEquals(listOf("2026-11-24", "2026-11-25", "2026-12-01"), slots.map { it.localDate })
        assertEquals(listOf("13:00", "09:00", "08:00"), slots.map { it.startTime })
    }
}
