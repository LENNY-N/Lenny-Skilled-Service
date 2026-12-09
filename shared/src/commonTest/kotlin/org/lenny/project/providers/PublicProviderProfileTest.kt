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
import org.lenny.project.providers.components.resolveSkillLabels
import org.lenny.project.providers.data.repository.ProvidersRepositoryImpl
import org.lenny.project.providers.data.repository.publicPhotoUrl
import org.lenny.project.providers.domain.model.upcomingAvailability
import org.lenny.project.setup.TestSession
import kotlin.test.*
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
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
              "reliability":{"completedBookings":12,"eligibleConcludedBookings":15},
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
                providerJson.replace("\"name\":\"Real Provider Name\",", "")
                    .replace("\"districtName\":\"Bole\",", "")
                    .replace("\"reliability\":{\"completedBookings\":12,\"eligibleConcludedBookings\":15},", "")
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
            assertEquals(12, match.completedJobs)
            val photoPath = assertNotNull(match.profilePhotoPath)
            assertEquals("/api/v1/providers/provider-1/profile-photo", photoPath)
            assertContentEquals(byteArrayOf(1, 2, 3), repository.getProfilePhoto(photoPath))
            assertFailsWith<IllegalArgumentException> { repository.getProfilePhoto("https://outside.example/profile.jpg") }
            assertFailsWith<IllegalArgumentException> { repository.getProfilePhoto("/https://outside.example/profile.jpg") }

            val published = repository.getProvider("provider-1").getOrThrow()
            assertEquals(12, published.completedJobs)
            assertEquals("Trade certificate", published.qualifications.single().title)
            assertEquals(2021, published.qualifications.single().awardedYear)
            assertEquals("Kitchen repair", published.previousWork.single().title)
            assertEquals("https://example.test/work.jpg", published.previousWork.single().imageUrl)
            assertEquals("/work.jpg", published.previousWork.single().protectedPhotoPath)
            val details = repository.getProvider("provider-2").getOrThrow()
            assertEquals(0, details.completedJobs)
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

    @Test fun mapsProviderReviewsCustomerNamePhotoAndDateFormat() = runTest {
        val currentYear = (Clock.System.now() + 3.hours).toString().substring(0, 4).toInt()
        val lastYear = currentYear - 1
        val reviewsJson = """
            {
              "items": [
                {
                  "id": "rev-1",
                  "customerId": "cust-1",
                  "reviewer": {
                    "displayName": "Liya Kebede",
                    "profilePhotoUrl": "/api/v1/customers/cust-1/profile-photo",
                    "role": "CUSTOMER"
                  },
                  "reviewerLabel": "Verified customer",
                  "rating": 5,
                  "comment": "Great service",
                  "createdAt": "${currentYear}-11-11T10:00:00Z"
                },
                {
                  "id": "rev-2",
                  "customer_name": "Dawit Tesfaye",
                  "customer_photo_url": "https://cdn.example.test/dawit.jpg",
                  "rating": 4,
                  "comment": "Very punctual",
                  "created_at": "${lastYear}-10-11T10:00:00Z"
                },
                {
                  "id": "rev-3",
                  "rating": 5,
                  "comment": "Nice",
                  "reviewerLabel": "Verified customer",
                  "createdAt": "${currentYear}-11-26T21:50:45.551183Z"
                },
                {
                  "id": "rev-4",
                  "rating": 5,
                  "comment": "Good"
                }
              ],
              "page": 0,
              "size": 20,
              "totalItems": 4,
              "totalPages": 1,
              "hasNext": false
            }
        """.trimIndent()
        val client = HttpClient(MockEngine { request ->
            assertEquals("/api/v1/providers/provider-1/reviews", request.url.encodedPath)
            assertEquals("Bearer test-token", request.headers[HttpHeaders.Authorization])
            respond(reviewsJson, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            defaultRequest { url("https://example.test/") }
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        try {
            val repository = ProvidersRepositoryImpl(Service(client, TestSession()))
            val reviews = repository.getProviderReviews("provider-1").getOrThrow()
            assertEquals(4, reviews.size)

            assertEquals("Liya Kebede", reviews[0].reviewerName)
            assertEquals("https://example.test/api/v1/customers/cust-1/profile-photo", reviews[0].reviewerPhotoUrl)
            assertEquals("/api/v1/customers/cust-1/profile-photo", reviews[0].reviewerPhotoPath)
            assertEquals("Nov 11", reviews[0].date)

            assertEquals("Dawit Tesfaye", reviews[1].reviewerName)
            assertEquals("https://cdn.example.test/dawit.jpg", reviews[1].reviewerPhotoUrl)
            assertNull(reviews[1].reviewerPhotoPath)
            assertEquals("Oct 11, $lastYear", reviews[1].date)

            assertEquals("Verified customer", reviews[2].reviewerName)
            assertNull(reviews[2].reviewerPhotoUrl)
            assertEquals("Nov 27", reviews[2].date)

            assertEquals("", reviews[3].reviewerName)
            assertNull(reviews[3].reviewerPhotoUrl)
            assertEquals("", reviews[3].date)
        } finally {
            client.close()
        }
    }

    @Test fun mapsSubcategoriesAndFiltersSkillsByCategoryId() = runTest {
        val providerJson = """
            {
              "providerId":"provider-multi",
              "name":"Multi Skill Provider",
              "professionalDescription":"Tutor and Electrician",
              "pricingSummary":"ETB 400",
              "serviceArea":"Bole",
              "experienceYears":5,
              "available":true,
              "verificationApproved":true,
              "ratingCount":2,
              "profileUpdatedAt":"2026-11-24T09:00:00Z",
              "profilePhotoAvailable":false,
              "skills":["Legacy Skill"],
              "categories":[
                {
                  "id":"tutor",
                  "name":{"en":"Tutoring","am":"አስጠኚ"},
                  "active":true,
                  "subcategories":[
                    {"id":"math-tutor","name":{"en":"Math Tutoring","am":"ሂሳብ"},"active":true,"subcategories":[]},
                    {"id":"inactive-sub","name":{"en":"Inactive","am":"Inactive"},"active":false,"subcategories":[]}
                  ]
                },
                {"id":"physics-tutor","parentId":"tutor","name":{"en":"Physics Tutoring","am":"ፊዚክስ"},"active":true,"subcategories":[]},
                {"id":"electrical","name":{"en":"Electrical","am":"ኤሌክትሪክ"},"active":true,"subcategories":[]},
                {"id":"wiring","parentId":"electrical","name":{"en":"Home Wiring","am":"የቤት ሽቦ"},"active":true,"subcategories":[]}
              ]
            }
        """.trimIndent()
        val client = HttpClient(MockEngine {
            respond(providerJson, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            defaultRequest { url("https://example.test/") }
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        try {
            val repository = ProvidersRepositoryImpl(Service(client, TestSession()))
            val provider = repository.getProvider("provider-multi").getOrThrow()

            assertEquals(listOf("tutor", "electrical"), provider.mainCategories.map { it.id })
            assertEquals(listOf("physics-tutor", "wiring", "math-tutor"), provider.subcategories.map { it.id })

            assertEquals(
                listOf("Physics Tutoring", "Math Tutoring"),
                resolveSkillLabels(provider.subcategories, provider.tags, categoryId = "tutor", useAmharic = false)
            )
            assertEquals(
                listOf("ፊዚክስ", "ሂሳብ"),
                resolveSkillLabels(provider.subcategories, provider.tags, categoryId = "tutor", useAmharic = true)
            )
            assertEquals(
                listOf("Home Wiring"),
                resolveSkillLabels(provider.subcategories, provider.tags, categoryId = "electrical", useAmharic = false)
            )
            assertEquals(
                listOf("Physics Tutoring", "Home Wiring", "Math Tutoring"),
                resolveSkillLabels(provider.subcategories, provider.tags, categoryId = null, useAmharic = false)
            )
            assertEquals(
                listOf("Legacy Skill"),
                resolveSkillLabels(emptyList(), provider.tags, categoryId = "tutor", useAmharic = false)
            )
        } finally {
            client.close()
        }
    }
}
