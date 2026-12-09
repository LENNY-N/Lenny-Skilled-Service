package org.lenny.project.jobs

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.core.db.CategoryDao
import org.lenny.project.core.db.CategoryEntity
import org.lenny.project.home.JobDraft
import org.lenny.project.jobs.data.repository.JobsRepositoryImpl
import org.lenny.project.jobs.data.repository.invitationRejectionLog
import org.lenny.project.jobs.data.repository.parseInvitationProblem
import org.lenny.project.jobs.domain.model.BookingWindow
import org.lenny.project.jobs.domain.model.acceptsProposals
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.MarketplaceApiException
import org.lenny.project.jobs.domain.model.ServiceRequestInput
import org.lenny.project.jobs.presentation.InvitationError
import org.lenny.project.jobs.presentation.ReviewInvitationUiEvent
import org.lenny.project.jobs.presentation.ReviewInvitationViewModel
import org.lenny.project.jobs.presentation.toServiceRequestInput
import org.lenny.project.setup.TestSession
import kotlin.test.*

class MarketplaceApiTest {
    @Test fun closedApplicationsArePaginatedAndPreservedWhenJobsLeaveTheFeed() = runTest {
        var pages = 0
        val detailCalls = mutableListOf<String>()
        withMarketClient(MockEngine { request ->
            assertEquals("Bearer test-token", request.headers[HttpHeaders.Authorization])
            when (request.url.encodedPath) {
                "/api/v1/providers/me/proposals" -> {
                    val page = request.url.parameters["page"]!!.toInt()
                    pages++
                    val requestId = if (page == 0) "lost" else "withdrawn"
                    val status = if (page == 0) "REJECTED" else "WITHDRAWN"
                    respond("""{"items":[{"id":"proposal-$requestId","requestId":"$requestId",
                        "providerId":"provider-1","proposedPrice":500,"expectedTimeline":"2 hours",
                        "providerMessage":"My proposal","status":"$status","createdAt":"2026-12-01T10:00:00Z"}],
                        "hasNext":${page == 0}}""", headers = jsonHeaders)
                }
                "/api/v1/providers/me/jobs/withdrawn" -> {
                    detailCalls += "withdrawn"
                    respond("{}", HttpStatusCode.NotFound, jsonHeaders)
                }
                else -> error("Unexpected endpoint: ${request.url.encodedPath}")
            }
        }) { _, repository ->
            val known = request(org.lenny.project.jobs.domain.model.JobsTab.POSTED).copy(
                id = "lost", status = "BOOKED", title = "Tap repair")
            val applications = repository.getProviderApplications(listOf(known))
            assertEquals(2, pages)
            assertEquals(listOf("withdrawn"), detailCalls)
            assertEquals("Tap repair", applications.first().title)
            assertEquals("BOOKED", applications.first().status)
            assertEquals("REJECTED", applications.first().myProposalStatus)
            assertEquals("withdrawn", applications.last().id)
            assertEquals("WITHDRAWN", applications.last().myProposalStatus)
            val history = org.lenny.project.jobs.domain.model.providerJobsForTab(
                applications, emptyList(), org.lenny.project.jobs.domain.model.ProviderJobsTab.HISTORY)
            assertEquals(listOf("lost", "withdrawn"), history.map { it.id })
            val withdrawnDetail = assertNotNull(repository.getRequest("withdrawn", JobsRole.PROVIDER))
            assertEquals("WITHDRAWN", withdrawnDetail.myProposalStatus)
            assertFalse(withdrawnDetail.acceptsProposals)
            assertEquals("WITHDRAWN", repository.getSubmittedProposal("withdrawn")?.status)
        }
    }

    @Test fun closedApplicationDetailsUseIndividualJobEndpointAndKeepProposalStatus() = runTest {
        withMarketClient(MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/v1/providers/me/proposals" -> respond("""[{"id":"proposal-1","requestId":"request-1",
                    "providerId":"provider-1","proposedPrice":500,"expectedTimeline":"2 hours",
                    "providerMessage":"My proposal","status":"REJECTED","createdAt":"2026-12-01T10:00:00Z"}]""",
                    headers = jsonHeaders)
                "/api/v1/providers/me/jobs/request-1" -> respond("""{"requestId":"request-1","title":"Roof repair",
                    "generalArea":"Bole","preferredDate":"2026-12-08","status":"BOOKED",
                    "myProposal":{"id":"proposal-1","status":"REJECTED"}}""", headers = jsonHeaders)
                else -> error("Unexpected endpoint: ${request.url.encodedPath}")
            }
        }) { _, repository ->
            val applications = repository.getProviderApplications()
            assertEquals("Roof repair", applications.single().title)
            val detail = assertNotNull(repository.getRequest("request-1", JobsRole.PROVIDER))
            assertEquals("REJECTED", detail.myProposalStatus)
            assertFalse(detail.acceptsProposals)
        }
    }

    @Test fun applicationApiFailureDoesNotMasqueradeAsEmptyHistory() = runTest {
        withMarketClient(MockEngine {
            respond("{}", HttpStatusCode.ServiceUnavailable, jsonHeaders)
        }) { _, repository ->
            assertFailsWith<MarketplaceApiException> { repository.getProviderApplications() }
        }
    }

    @Test fun eligibilityRestrictionPreservesInvitationsAndUsesVerificationStatus() = runTest {
        for ((status, expected) in listOf(
            "PENDING" to org.lenny.project.jobs.domain.model.JobsVerificationRequirement.UNDER_REVIEW,
            "NOT_SUBMITTED" to org.lenny.project.jobs.domain.model.JobsVerificationRequirement.REQUIRED,
            "REJECTED" to org.lenny.project.jobs.domain.model.JobsVerificationRequirement.REQUIRED,
            "VERIFIED" to org.lenny.project.jobs.domain.model.JobsVerificationRequirement.CHECK_STATUS
        )) {
            withMarketClient(MockEngine { request ->
                when (request.url.encodedPath) {
                    "/api/v1/providers/me/jobs" -> respond(
                        """{"code":"PROVIDER_NOT_MARKETPLACE_ELIGIBLE"}""", HttpStatusCode.Conflict, jsonHeaders)
                    "/api/v1/providers/me/invitations" -> respond(
                        """[{"invitationId":"invite-1","requestId":"request-1","categoryId":"cat-1",
                            "generalArea":"Bole","preferredDate":"2026-12-05","invitationStatus":"PENDING",
                            "createdAt":"2026-11-29T09:00:00Z"}]""", headers = jsonHeaders)
                    "/api/v1/providers/me/onboarding" -> respond(
                        """{"accountStatus":"ACTIVE","role":"SERVICE_PROVIDER","setupComplete":true,
                            "verificationStatus":"$status","marketplaceEligible":false}""", headers = jsonHeaders)
                    else -> error("Unexpected endpoint: ${request.url.encodedPath}")
                }
            }) { _, repository ->
                val feed = repository.observeJobsFeed(JobsRole.PROVIDER, "provider").first()
                assertEquals(expected, feed.verificationRequirement)
                assertEquals("invite-1", feed.jobs.single().invitationId)
            }
        }
    }

    @Test fun unrelatedJobsFailureStillFailsInsteadOfClaimingVerificationIsRequired() = runTest {
        withMarketClient(MockEngine { request ->
            if (request.url.encodedPath == "/api/v1/providers/me/invitations") {
                respond("[]", headers = jsonHeaders)
            } else respond("""{"code":"OTHER_CONFLICT"}""", HttpStatusCode.Conflict, jsonHeaders)
        }) { _, repository ->
            val error = assertFailsWith<MarketplaceApiException> {
                repository.observeJobsFeed(JobsRole.PROVIDER, "provider").first()
            }
            assertEquals("OTHER_CONFLICT", error.code)
        }
    }

    @Test fun customerBookingReadsDedicatedLinkWhenAddressIsNull() = runTest {
        withMarketClient(MockEngine { request ->
            if (request.url.encodedPath == "/api/v1/customers/me/bookings/booking-1") {
                respond("""{"id":"booking-1","requestId":"request-1","proposalId":"proposal-1","providerId":"provider-1",
                    "status":"CONFIRMED","agreedPrice":500,"description":"Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.","generalArea":"Bole",
                    "exactLocation":null,"locationUrl":"https://maps.app.goo.gl/Example123",
                    "scheduledStart":"2026-12-05T06:00:00Z"}""", headers = jsonHeaders)
            } else respond("{}", HttpStatusCode.NotFound, jsonHeaders)
        }) { _, repository ->
            val booking = assertNotNull(repository.getCustomerBooking("booking-1"))
            assertEquals("", booking.exactLocation)
            assertEquals("https://maps.app.goo.gl/Example123", booking.locationUrl)
        }
    }

    @Test fun invitationDiagnosticsRedactDedicatedLocationUrl() {
        val link = "https://maps.app.goo.gl/PrivatePin123"
        val input = ServiceRequestInput("repairs", "Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.", "Bole", "", "2026-12-05", locationUrl = link)
        val problem = Json.parseToJsonElement("""{"detail":"Rejected location $link"}""").jsonObject
        val log = invitationRejectionLog(400, problem, input, "provider-1")
        assertFalse(log.contains(link))
        assertTrue(log.contains("[redacted]"))
    }

    @Test fun sendsDedicatedLocationUrlForPostingAndInvitationIncludingLinkOnly() = runTest {
        val link = "https://maps.app.goo.gl/Example123"
        var calls = 0
        withMarketClient(MockEngine { request ->
            assertEquals("/api/v1/customers/me/requests", request.url.encodedPath)
            val payload = Json.parseToJsonElement((request.body as OutgoingContent.ByteArrayContent)
                .bytes().decodeToString()).jsonObject
            assertEquals(link, payload["locationUrl"]?.jsonPrimitive?.content)
            if (calls++ == 0) {
                assertEquals("JOB_POSTING", payload["type"]?.jsonPrimitive?.content)
                assertEquals("Blue gate", payload["exactLocation"]?.jsonPrimitive?.content)
            } else {
                assertEquals("DIRECT_INVITATION", payload["type"]?.jsonPrimitive?.content)
                assertTrue(payload["exactLocation"] == null || payload["exactLocation"] == kotlinx.serialization.json.JsonNull)
            }
            respond("""{"id":"request-1"}""", headers = jsonHeaders)
        }) { _, repository ->
            repository.createPosting(ServiceRequestInput("repairs", "Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.", "Bole", "Blue gate",
                "2026-12-05", locationUrl = link))
            repository.createDirectInvitation("provider-1", "repairs", "Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.", "", "Bole",
                "2026-12-05", locationUrl = link).getOrThrow()
            assertEquals(2, calls)
        }
    }

    @Test fun providerBookingListAndDetailReadDedicatedLinkWithNullAddress() = runTest {
        val link = "https://maps.app.goo.gl/Example123"
        val booking = """{"id":"booking-1","requestId":"request-1","status":"CONFIRMED",
            "title":"Tap repair","customerId":"customer-1","description":"Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.",
            "generalArea":"Bole","exactLocation":null,"locationUrl":"$link",
            "scheduledStart":"2026-12-05T06:00:00Z","scheduledEnd":"2026-12-05T08:00:00Z","agreedPrice":500}"""
        withMarketClient(MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/v1/providers/me/bookings" -> respond("""{"items":[$booking],"hasNext":false}""", headers = jsonHeaders)
                "/api/v1/providers/me/bookings/booking-1" -> respond(booking, headers = jsonHeaders)
                else -> error("Unexpected endpoint")
            }
        }) { _, repository ->
            val detail = assertNotNull(repository.getProviderBooking("booking-1"))
            val item = repository.getProviderBookings().single()
            for (job in listOf(detail, item)) {
                assertNull(job.exactLocation)
                assertEquals(link, job.locationUrl)
                assertEquals(link, org.lenny.project.jobs.domain.model.serviceLocationMapsUrl(
                    job.exactLocation.orEmpty(), job.location, false, job.locationUrl))
            }
        }
    }

    @Test fun customerRequestReadsLinkOnlyResponse() = runTest {
        withMarketClient(MockEngine {
            respond("""{"id":"request-1","type":"JOB_POSTING","status":"OPEN","categoryId":"repairs",
                "exactLocation":null,"locationUrl":"https://maps.app.goo.gl/Example123","generalArea":"Bole",
                "preferredDate":"2026-12-05","published":true,"postingFeeRequired":false,"createdAt":"now","updatedAt":"now"}""",
                headers = jsonHeaders)
        }) { _, repository ->
            val job = assertNotNull(repository.getRequest("request-1", JobsRole.CUSTOMER))
            assertNull(job.exactLocation)
            assertEquals("https://maps.app.goo.gl/Example123", job.locationUrl)
        }
    }

    @Test fun providerBookingPreservesPrivateLocationAndOptionalCustomerPhone() = runTest {
        val location = "Blue gate\nhttps://www.google.com/maps/search/?api=1&query=9.0192,38.7525"
        var includePhone = true
        withMarketClient(MockEngine { request ->
            if (request.url.encodedPath == "/api/v1/providers/me/invitations") {
                return@MockEngine respond("[]", headers = jsonHeaders)
            }
            assertEquals("/api/v1/providers/me/bookings/booking-1", request.url.encodedPath)
            val phoneField = if (includePhone) "\"customerPhone\":\"+251911234567\"," else ""
            val escapedLocation = kotlinx.serialization.json.JsonPrimitive(location).toString()
            respond("""{"id":"booking-1","requestId":"request-1","status":"CONFIRMED",
                "title":"Tap repair","customerId":"customer-1","customerName":"Sara",
                $phoneField "description":"Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.","generalArea":"Bole","exactLocation":$escapedLocation,
                "scheduledStart":"2026-12-05T06:00:00Z","scheduledEnd":"2026-12-05T08:00:00Z","agreedPrice":500} """,
                headers = jsonHeaders)
        }) { _, repository ->
            val booking = assertNotNull(repository.getProviderBooking("booking-1"))
            assertEquals("booking-1", booking.bookingId)
            assertEquals(location, booking.exactLocation)
            assertEquals("+251911234567", booking.customerPhone)
            includePhone = false
            assertNull(assertNotNull(repository.getProviderBooking("booking-1")).customerPhone)
        }
    }

    @Test fun loadsCustomerProposalsFromTheReviewResponseEnvelope() = runTest {
        withMarketClient(MockEngine { request ->
            assertEquals("/api/v1/customers/me/requests/request-1/proposals", request.url.encodedPath)
            assertEquals("Bearer test-token", request.headers[HttpHeaders.Authorization])
            respond("""[{"proposal":{
                "id":"proposal-1","providerId":"provider-1","requestId":"request-1",
                "proposedPrice":1500,"expectedTimeline":"Two hours",
                "providerMessage":"I can repair the tap.","status":"PENDING",
                "createdAt":"2026-11-25T10:00:00Z","updatedAt":"2026-11-25T10:00:00Z"
            },"provider":{"providerId":"provider-1","serviceArea":"Bole"}}]""",
                headers = jsonHeaders)
        }) { _, repository ->
            val proposal = repository.getProposals("request-1").single()
            assertEquals("proposal-1", proposal.id)
            assertEquals("provider-1", proposal.providerId)
            assertEquals(1500.0, proposal.proposedPrice)
            assertEquals("Two hours", proposal.expectedTimeline)
            assertEquals("I can repair the tap.", proposal.providerMessage)
            assertEquals("PENDING", proposal.status)
            assertEquals("2026-11-25T10:00:00Z", proposal.createdAt)
        }
    }

    @Test fun requiresOneHundredCharactersAfterTrimmingTheServiceDescription() {
        val draft = JobDraft(
            categoryId = "category",
            area = "Bole, Addis Ababa",
            exactLocation = "Private service address"
        )
        assertNull(draft.copy(description = "   ").toServiceRequestInput())
        var failure: String? = null
        assertNull(draft.copy(description = "  " + "a".repeat(99) + "  ").toServiceRequestInput { failure = it })
        assertEquals("description is shorter than 100 characters", failure)
        val input = assertNotNull(draft.copy(description = "  " + "a".repeat(100) + "  ").toServiceRequestInput())
        assertEquals("a".repeat(100), input.description)
        assertEquals("Bole", input.generalArea)
    }

    @Test fun logsTheBackendRejectionWithoutPrivateRequestValues() {
        val input = ServiceRequestInput(
            "category-123", "Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.", "Bole", "Private service address", "2026-12-05",
            specialInstructions = "Customer invitation text"
        )
        val log = invitationRejectionLog(
            400,
            parseInvitationProblem("""{
                "code":"VALIDATION_FAILED",
                "detail":"The address Private service address was rejected. Bearer fake-token",
                "errors":{"providerId":["Provider is not eligible"],"specialInstructions":"Echo: Customer invitation text"},
                "authorization":"another-token"
            }"""),
            input,
            "provider-123"
        )
        assertContains(log, "status=400")
        assertContains(log, "code=VALIDATION_FAILED")
        assertContains(log, "providerId=Provider is not eligible")
        assertContains(log, "detail=The address [redacted] was rejected.")
        assertFalse(log.contains("Private service address"))
        assertFalse(log.contains("Customer invitation text"))
        assertFalse(log.contains("fake-token"))
        assertFalse(log.contains("another-token"))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun showsADismissibleEligibilityErrorOnlyForTheMatchingBackendCode() = runTest {
        var apiCode = "CUSTOMER_NOT_MARKETPLACE_ELIGIBLE"
        withMarketClient(MockEngine { request ->
            assertEquals("/api/v1/customers/me/requests", request.url.encodedPath)
            respond("""{"code":"$apiCode","detail":"Customer is not eligible to create marketplace requests"}""",
                HttpStatusCode.Forbidden, jsonHeaders)
        }) { _, repository ->
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val model = ReviewInvitationViewModel(repository)
            try {
                val request = ReviewInvitationUiEvent.SubmitInvitation(
                    "provider-1",
                    JobDraft(categoryId = "category", description = "Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.", area = "Bole",
                        exactLocation = "Private service address")
                )
                model.onEvent(ReviewInvitationUiEvent.MessageChanged("Please check the leak"))
                model.onEvent(request)
                val rejected = model.uiState.first { it.error != null }
                assertEquals(InvitationError.CUSTOMER_NOT_ELIGIBLE, rejected.error)
                assertFalse(rejected.isSubmitting)
                model.onEvent(ReviewInvitationUiEvent.DismissEligibilityDialog)
                assertNull(model.uiState.value.error)
                assertEquals("Please check the leak", model.uiState.value.message)

                apiCode = "OTHER_FORBIDDEN"
                model.onEvent(request)
                assertEquals(InvitationError.SEND_FAILED, model.uiState.first { it.error != null }.error)
            } finally {
                model.viewModelScope.cancel()
                Dispatchers.resetMain()
            }
        }
    }

    @Test fun sendsTheRequiredDescriptionForBothRequestTypes() = runTest {
        var calls = 0
        withMarketClient(MockEngine { request ->
            val call = calls++
            val body = when (call) {
                0 -> {
                    assertEquals("/api/v1/providers", request.url.encodedPath)
                    assertEquals("category", request.url.parameters["categoryId"])
                    assertEquals("Bole", request.url.parameters["serviceArea"])
                    assertNull(request.headers[HttpHeaders.Authorization])
                    "{}"
                }
                else -> {
                    assertEquals("/api/v1/customers/me/requests", request.url.encodedPath)
                    assertEquals(HttpMethod.Post, request.method)
                    assertEquals("Bearer test-token", request.headers[HttpHeaders.Authorization])
                    val payload = Json.parseToJsonElement(
                        (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
                    ).jsonObject
                    val expectedType = if (call == 1) "JOB_POSTING" else "DIRECT_INVITATION"
                    assertEquals(expectedType, payload["type"]?.jsonPrimitive?.content)
                    assertEquals("Bole", payload["generalArea"]?.jsonPrimitive?.content)
                    assertEquals("Private service address", payload["exactLocation"]?.jsonPrimitive?.content)
                    if (call == 1) assertFalse("providerId" in payload)
                    else assertEquals("provider-1", payload["providerId"]?.jsonPrimitive?.content)
                    assertEquals("Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.", payload["description"]?.jsonPrimitive?.content)
                    assertEquals("Tap repair", payload["title"]?.jsonPrimitive?.content)
                    """{"id":"request-1"}"""
                }
            }
            respond(body, headers = jsonHeaders)
        }) { service, repository ->
            service.searchProviders(categoryId = "category", serviceArea = "Bole")
            val id = repository.createPosting(
                ServiceRequestInput("category", "Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.", "Bole", "Private service address", "2026-12-05", title = "Tap repair")
            )
            assertEquals("request-1", id)
            assertEquals("request-1", repository.createDirectInvitation(
                providerId = "provider-1",
                categoryId = "category",
                description = "  Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.  ",
                exactLocation = "Private service address",
                generalArea = "Bole",
                preferredDate = "2026-12-05",
                title = "Tap repair"
            ).getOrThrow())
            assertEquals(3, calls)
        }
    }

    @Test fun sendsInvitationActionsWithInvitationIdAndKeepsRequestIdForTracking() = runTest {
        withMarketClient(MockEngine { request ->
            val body = when (request.url.encodedPath) {
                "/api/v1/providers/me/invitations" -> """
                    {"items":[{"invitationId":"invite-2","requestId":"request-1","categoryId":"category",
                    "generalArea":"Bole","preferredDate":"2026-12-05",
                    "invitationStatus":"PENDING","createdAt":"2026-11-24T10:00:00Z"}],"hasNext":false}
                """.trimIndent()
                "/api/v1/providers/me/jobs" -> "[]"
                "/api/v1/providers/me/invitations/invite-2/accept" -> {
                    assertEquals(HttpMethod.Post, request.method)
                    assertTrue(request.body.contentLength == null || request.body.contentLength == 0L)
                    "{}"
                }
                else -> error("Unexpected endpoint")
            }
            respond(body, headers = jsonHeaders)
        }) { _, repository ->
            val job = repository.observeJobs(JobsRole.PROVIDER, "provider").first().single()
            assertEquals("request-1", job.id)
            assertEquals("invite-2", job.invitationId)
            assertNull(job.exactLocation)
            assertEquals("", job.description)
            repository.respondToInvitation(checkNotNull(job.invitationId), accept = true)
        }
    }

    @Test fun preservesPaymentUnavailabilityAndSendsBookingOffsets() = runTest {
        withMarketClient(MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/v1/customers/me/requests/request-1/posting-fee/payments" ->
                    respond("{}", HttpStatusCode.ServiceUnavailable, jsonHeaders)
                "/api/v1/customers/me/proposals/proposal-3/accept" -> {
                    assertEquals(HttpMethod.Post, request.method)
                    val payload = Json.parseToJsonElement(
                        (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
                    ).jsonObject
                    assertEquals("2026-12-05T09:00:00+03:00", payload["scheduledStart"]?.jsonPrimitive?.content)
                    assertEquals("2026-12-05T11:00:00+03:00", payload["scheduledEnd"]?.jsonPrimitive?.content)
                    respond("{}", headers = jsonHeaders)
                }
                else -> error("Unexpected endpoint")
            }
        }) { _, repository ->
            assertEquals(503, assertFailsWith<MarketplaceApiException> {
                repository.startPostingPayment("request-1")
            }.status)
            repository.acceptProposal(
                "proposal-3", BookingWindow("2026-12-05T09:00:00+03:00", "2026-12-05T11:00:00+03:00")
            )
        }
    }

    @Test fun keepsTheServerTitleSeparateFromTheDescription() = runTest {
        var title: String? = "Tap repair"
        withMarketClient(MockEngine {
            val titleJson = title?.let { "\"$it\"" } ?: "null"
            respond("""{"id":"request-1","type":"JOB_POSTING","status":"OPEN","categoryId":"category",
                "title":$titleJson,"description":"Water collects under the kitchen sink.",
                "exactLocation":"Private service address","generalArea":"Bole","preferredDate":"2026-12-05",
                "published":true,"postingFeeRequired":false,"createdAt":"2026-11-25T10:00:00Z",
                "updatedAt":"2026-11-25T10:00:00Z"}""", headers = jsonHeaders)
        }) { _, repository ->
            val job = assertNotNull(repository.getRequest("request-1", JobsRole.CUSTOMER))
            assertEquals("Tap repair", job.title)
            assertEquals("Water collects under the kitchen sink.", job.description)
            title = null
            val legacy = assertNotNull(repository.getRequest("request-1", JobsRole.CUSTOMER))
            assertNotEquals(legacy.description, legacy.title)
        }
    }

    @Test fun preservesProviderTitlesForBothJobsAndInvitations() = runTest {
        withMarketClient(MockEngine { request ->
            val body = when (request.url.encodedPath) {
                "/api/v1/providers/me/invitations" -> """[{"invitationId":"invite-1","requestId":"invited-job",
                    "customerId":"customer-1","customerName":"Sara","categoryId":"category","title":"Invited tap repair","description":"Water collects under the sink.",
                    "generalArea":"Bole","preferredDate":"2026-12-05","invitationStatus":"PENDING",
                    "createdAt":"2026-11-25T10:00:00Z"}]"""
                "/api/v1/providers/me/jobs" -> """[{"requestId":"posted-job","categoryId":"category",
                    "customerId":"customer-2","customerName":"Dawit","title":"Posted tap repair","description":"A pipe needs replacing.",
                    "generalArea":"Bole","preferredDate":"2026-12-05"}]"""
                else -> error("Unexpected endpoint")
            }
            respond(body, headers = jsonHeaders)
        }) { _, repository ->
            val jobs = repository.observeJobs(JobsRole.PROVIDER, "provider").first()
            val invited = jobs.single { it.id == "invited-job" }
            val posted = jobs.single { it.id == "posted-job" }
            assertEquals("customer-1", invited.customerId)
            assertEquals("Sara", invited.customerName)
            assertEquals("customer-2", posted.customerId)
            assertEquals("Dawit", posted.customerName)
            assertEquals("Invited tap repair", invited.title)
            assertEquals("Water collects under the sink.", invited.description)
            assertEquals("Posted tap repair", posted.title)
            assertEquals("A pipe needs replacing.", posted.description)
        }
    }

    @Test fun mapsAttachmentsAndDownloadsThemWithTheSession() = runTest {
        withMarketClient(MockEngine { request ->
            assertEquals("Bearer test-token", request.headers[HttpHeaders.Authorization])
            when (request.url.encodedPath) {
                "/api/v1/customers/me/requests/request-1" -> respond(requestWithPhoto(), headers = jsonHeaders)
                "/api/v1/requests/attachments/photo-1/content" -> respond(byteArrayOf(1, 2, 3), headers = headersOf(HttpHeaders.ContentType, "image/jpeg"))
                else -> error("Unexpected endpoint")
            }
        }) { _, repository ->
            val request = assertNotNull(repository.getRequest("request-1", JobsRole.CUSTOMER))
            assertEquals("photo-1", request.attachments.single().id)
            assertContentEquals(byteArrayOf(1, 2, 3), repository.loadImage("photo-1"))
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun retriesInvitationPhotosWithoutCreatingOrUploadingDuplicates() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var creates = 0
        var uploads = 0
        var persisted = false
        try {
            withMarketClient(MockEngine { request ->
                when {
                    request.url.encodedPath.endsWith("/attachments") -> {
                        uploads++
                        persisted = true // The server saves the file, but the response fails.
                        respond("{}", HttpStatusCode.InternalServerError, jsonHeaders)
                    }
                    request.method == HttpMethod.Post -> {
                        creates++
                        respond("""{"id":"request-1"}""", headers = jsonHeaders)
                    }
                    else -> respond(requestWithPhoto(persisted), headers = jsonHeaders)
                }
            }) { _, repository ->
                val model = ReviewInvitationViewModel(repository)
                try {
                    val draft = JobDraft(categoryId = "category", title = "Tap repair",
                        description = "Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.", area = "Bole", exactLocation = "Private service address",
                        photos = listOf(org.lenny.project.home.JobPhoto(1, "tap.jpg", bytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()))))
                    val event = ReviewInvitationUiEvent.SubmitInvitation("provider-1", draft)
                    model.onEvent(event)
                    assertEquals(InvitationError.PHOTO_UPLOAD_FAILED, model.uiState.first { it.error != null }.error)
                    model.onEvent(event)
                    model.uiState.first { !it.isSubmitting && it.error == null }
                    assertEquals(1, creates)
                    assertEquals(1, uploads)
                } finally { model.viewModelScope.cancel() }
            }
        } finally { Dispatchers.resetMain() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun retriesPostingPhotosWithoutCreatingAnotherDraft() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var creates = 0
        var uploads = 0
        try {
            withMarketClient(MockEngine { request ->
                when {
                    request.url.encodedPath.endsWith("/attachments") -> {
                        uploads++
                        respond("{}", if (uploads == 1) HttpStatusCode.InternalServerError else HttpStatusCode.OK, jsonHeaders)
                    }
                    request.method == HttpMethod.Post -> {
                        creates++
                        respond("""{"id":"request-1"}""", headers = jsonHeaders)
                    }
                    else -> respond(requestWithPhoto(false), headers = jsonHeaders)
                }
            }) { _, repository ->
                val model = org.lenny.project.jobs.presentation.PostingViewModel(repository, androidx.lifecycle.SavedStateHandle())
                try {
                    val draft = JobDraft(categoryId = "category", title = "Tap repair", description = "Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.",
                        area = "Bole", exactLocation = "Private service address",
                        photos = listOf(org.lenny.project.home.JobPhoto(1, "tap.jpg", bytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()))))
                    val event = org.lenny.project.jobs.presentation.PostingUiEvent.CreateDraft(draft)
                    model.onEvent(event)
                    assertEquals(org.lenny.project.jobs.presentation.PostingError.PHOTO_UPLOAD_FAILED,
                        model.uiState.first { it.error != null }.error)
                    model.onEvent(event)
                    model.uiState.first { !it.isWorking && it.error == null }
                    assertEquals(1, creates)
                    assertEquals(2, uploads)
                } finally { model.viewModelScope.cancel() }
            }
        } finally { Dispatchers.resetMain() }
    }

    private fun requestWithPhoto(attached: Boolean = true): String {
        val attachments = if (attached) """[{"id":"photo-1","originalFilename":"request-photo-1.jpg",
            "contentType":"image/jpeg","sizeBytes":3,"downloadPath":"/api/v1/requests/attachments/photo-1/content",
            "uploadedAt":"2026-11-25T10:00:00Z"}]""" else "[]"
        return """{"id":"request-1","type":"DIRECT_INVITATION","status":"DRAFT","categoryId":"category",
            "providerId":"provider-1","title":"Tap repair","description":"Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.",
            "exactLocation":"Private service address","generalArea":"Bole","preferredDate":"2026-12-05",
            "published":false,"postingFeeRequired":false,"attachments":$attachments,
            "createdAt":"2026-11-25T10:00:00Z","updatedAt":"2026-11-25T10:00:00Z"}"""
    }

    @Test fun loadsProviderBookingPagesAndDetailsUsingBookingIds() = runTest {
        val booking = """{"id":"booking-1","requestId":"request-1","status":"CONFIRMED","title":"Tap repair",
            "customerId":"customer-1","customerName":"Sara","categoryId":"category","description":"Repair the tap.",
            "generalArea":"Bole","exactLocation":"Confirmed private address","scheduledStart":"2026-12-05T06:00:00Z",
            "scheduledEnd":"2026-12-05T08:00:00Z","scheduledLocalStart":"2026-12-05T09:00:00",
            "agreedPrice":1000,"currency":"ETB"}"""
        var pages = 0
        withMarketClient(MockEngine { request ->
            assertEquals("Bearer test-token", request.headers[HttpHeaders.Authorization])
            val body = when (request.url.encodedPath) {
                "/api/v1/providers/me/bookings" -> {
                    val first = request.url.parameters["page"] == "0"
                    pages++
                    if (first) """{"items":[$booking],"hasNext":true}""" else """{"items":[],"hasNext":false}"""
                }
                "/api/v1/providers/me/bookings/booking-1" -> booking
                else -> error("Unexpected booking path")
            }
            respond(body, headers = jsonHeaders)
        }) { _, repository ->
            val booked = repository.getProviderBookings().single()
            assertEquals(2, pages)
            assertEquals("booking-1", booked.bookingId)
            assertEquals("request-1", booked.id)
            assertEquals("Sara", booked.customerName)
            assertEquals("2026-12-05", booked.preferredDate)
            assertEquals("09:00", booked.timeWindow)
            assertEquals(booked, repository.getProviderBooking("booking-1"))
        }
    }

    @Test fun loadsCustomerBookingsAndEnrichesSingleBookingWithRequestAndProposal() = runTest {
        val bookingConfirmed = """{"id":"booking-1","requestId":"request-1","proposalId":"proposal-1",
            "providerId":"provider-1","status":"CONFIRMED","agreedPrice":1500,"currency":"ETB",
            "description":"Repair the kitchen sink.","generalArea":"Bole","exactLocation":"House 42, Bole",
            "scheduledStart":"2026-12-05T06:00:00Z","scheduledEnd":"2026-12-05T08:00:00Z",
            "confirmedAt":"2026-11-25T10:00:00Z","statusHistory":[]}"""
        val bookingCompleted = """{"id":"booking-2","requestId":"request-2","proposalId":"proposal-2",
            "providerId":"provider-2","status":"COMPLETED","agreedPrice":900,"currency":"ETB",
            "description":"Old job","generalArea":"Yeka","exactLocation":"Yeka 10",
            "scheduledStart":"2026-11-20T06:00:00Z","scheduledEnd":"2026-11-20T07:00:00Z",
            "confirmedAt":"2026-11-19T10:00:00Z","statusHistory":[]}"""
        val requestJson = """{"id":"request-1","type":"JOB_POSTING","status":"PROVIDER_SELECTED","categoryId":"cat-plumbing",
            "title":"Kitchen Sink Repair","description":"Repair the kitchen sink.","exactLocation":"House 42, Bole",
            "generalArea":"Bole","preferredDate":"2026-12-05","published":true,"postingFeeRequired":false,
            "specialInstructions":"Call upon arrival","createdAt":"2026-11-25T09:00:00Z","updatedAt":"2026-11-25T10:00:00Z"}"""
        val proposalJson = """{"proposal":{"id":"proposal-1","providerId":"provider-1","requestId":"request-1",
            "proposedPrice":1500,"expectedTimeline":"2 hours","providerMessage":"On my way",
            "conditions":"Materials excluded","status":"ACCEPTED",
            "createdAt":"2026-11-25T09:30:00Z","updatedAt":"2026-11-25T10:00:00Z"},
            "provider":{"providerId":"provider-1","experienceYears":5,"pricingSummary":"ETB 500/hr",
            "professionalDescription":"Plumber","profilePhotoAvailable":false,"serviceArea":"Bole","skills":[]}}"""
        withMarketClient(MockEngine { request ->
            assertEquals("Bearer test-token", request.headers[HttpHeaders.Authorization])
            when (request.url.encodedPath) {
                "/api/v1/customers/me/bookings" -> {
                    val page = request.url.parameters["page"]
                    val body = if (page == "0") """{"items":[$bookingConfirmed,$bookingCompleted],"hasNext":true}"""
                    else """{"items":[],"hasNext":false}"""
                    respond(body, headers = jsonHeaders)
                }
                "/api/v1/customers/me/requests" -> respond("""{"items":[$requestJson],"hasNext":false}""", headers = jsonHeaders)
                "/api/v1/customers/me/bookings/booking-1" -> respond(bookingConfirmed, headers = jsonHeaders)
                "/api/v1/customers/me/bookings/missing" -> respond("{}", HttpStatusCode.NotFound, headers = jsonHeaders)
                "/api/v1/customers/me/requests/request-1" -> respond(requestJson, headers = jsonHeaders)
                "/api/v1/customers/me/proposals/proposal-1" -> respond(proposalJson, headers = jsonHeaders)
                else -> error("Unexpected path ${request.url.encodedPath}")
            }
        }, categories = object : CategoryDao {
            override fun observeAll() = flowOf(emptyList<CategoryEntity>())
            override suspend fun getAll() = listOf(CategoryEntity("cat-plumbing", "Plumbing", "Plumbing"))
            override suspend fun upsertAll(categories: List<CategoryEntity>) = Unit
            override suspend fun deleteAll() = Unit
        }) { _, repository ->
            val list = repository.getCustomerBookings()
            assertEquals(2, list.size)
            val first = list.first()
            assertEquals("booking-1", first.id)
            assertEquals("Kitchen Sink Repair", first.title)
            assertEquals("Plumbing", first.category)
            assertEquals("2026-12-05", first.scheduledDateText)
            assertEquals("09:00 – 11:00", first.scheduledTimeRangeText)
            assertEquals("2026-12-05 · 09:00 – 11:00", first.scheduleSummary)
            assertTrue(first.isActiveForCustomerHome)
            assertFalse(list[1].isActiveForCustomerHome)

            val detail = assertNotNull(repository.getCustomerBooking("booking-1"))
            assertEquals("Materials excluded", detail.conditions)
            assertEquals("2 hours", detail.expectedTimeline)
            assertEquals("Call upon arrival", detail.specialInstructions)
            assertEquals(2, detail.estimatedHours)
            assertNull(repository.getCustomerBooking("missing"))
        }
    }

    @Test fun parsesPostingFeeStatusAndNextActionCheckoutUrl() = runTest {
        var feeBody = """{"requestId":"request-1","amount":50.0,"currency":"ETB","paymentRequired":true,"published":false,"paymentId":null,"transactionStatus":null}"""
        withMarketClient(MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/v1/customers/me/requests/request-1/posting-fee" -> respond(feeBody, headers = jsonHeaders)
                "/api/v1/customers/me/requests/request-1/posting-fee/payments" -> respond(
                    """{"paymentId":"pay-1","requestId":"request-1","provider":"CHAPA","amount":50.0,"currency":"ETB","status":"PENDING","published":false,"createdAt":"2026-11-29T03:00:00Z","nextAction":{"type":"REDIRECT","url":"https://checkout.example.com/pay-1","instructions":null}}""",
                    headers = jsonHeaders
                )
                else -> error("Unexpected endpoint: ${request.url.encodedPath}")
            }
        }) { _, repository ->
            val initialFee = repository.getPostingFee("request-1")
            assertEquals(50.0, initialFee.amount)
            assertEquals("ETB", initialFee.currency)
            assertEquals("", initialFee.status)

            feeBody = """{"requestId":"request-1","amount":50.0,"currency":"ETB","paymentRequired":true,"published":true,"paymentId":"pay-1","transactionStatus":"SUCCESSFUL"}"""
            val paidFee = repository.getPostingFee("request-1")
            assertEquals("SUCCESSFUL", paidFee.status)

            val payment = repository.startPostingPayment("request-1")
            assertEquals("https://checkout.example.com/pay-1", payment.checkoutUrl)
        }
    }

    @Test fun submitsCbeAccountAndReferenceAndPreservesVerificationResult() = runTest {
        var status = "PENDING"
        withMarketClient(MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/v1/customers/me/requests/request-1/posting-fee/payments", request.url.encodedPath)
            assertEquals("Bearer test-token", request.headers[HttpHeaders.Authorization])
            val payload = Json.parseToJsonElement((request.body as OutgoingContent.ByteArrayContent)
                .bytes().decodeToString()).jsonObject
            assertEquals("1000123456789", payload["bankAccount"]?.jsonPrimitive?.content)
            assertEquals("FT123ABC", payload["transactionReference"]?.jsonPrimitive?.content)
            respond("""{"status":"$status","published":${status == "SUCCESSFUL"},"verifiedAt":"2026-11-30T10:00:00Z"}""",
                headers = jsonHeaders)
        }) { _, repository ->
            for (value in listOf("PENDING", "FAILED", "SUCCESSFUL")) {
                status = value
                val payment = repository.submitPostingPayment("request-1", "1000123456789", "FT123ABC")
                assertEquals(value, payment.status)
                assertEquals(value == "SUCCESSFUL", payment.published)
                assertEquals("2026-11-30T10:00:00Z", payment.verifiedAt)
            }
        }
    }

    @Test fun cbeVerificationHttpFailureIsNotTreatedAsCompletion() = runTest {
        withMarketClient(MockEngine {
            respond(
                """{"code":"PAYMENT_UNAVAILABLE","detail":"CBE verification is temporarily down"}""",
                HttpStatusCode.ServiceUnavailable,
                jsonHeaders
            )
        }) { _, repository ->
            val error = assertFailsWith<MarketplaceApiException> {
                repository.submitPostingPayment("request-1", "1000123456789", "FT123ABC")
            }
            assertEquals(503, error.status)
            assertEquals("PAYMENT_UNAVAILABLE", error.code)
            assertEquals("CBE verification is temporarily down", error.detail)
        }
    }

    @Test fun preservesPaymentFailureReasonFromResponse() = runTest {
        withMarketClient(MockEngine {
            respond(
                """{"status":"FAILED","published":false,"failureReason":"Transfer amount is less than required fee"}""",
                headers = jsonHeaders
            )
        }) { _, repository ->
            val payment = repository.submitPostingPayment("request-1", "1000123456789", "FT123ABC")
            assertEquals("FAILED", payment.status)
            assertEquals("Transfer amount is less than required fee", payment.failureReason)
        }
    }

    private suspend fun withMarketClient(
        engine: MockEngine,
        categories: CategoryDao = EmptyCategories,
        block: suspend (Service, JobsRepositoryImpl) -> Unit
    ) {
        val client = HttpClient(engine) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        try {
            val service = Service(client, TestSession())
            block(service, JobsRepositoryImpl(service, categories))
        } finally {
            client.close()
        }
    }

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    private object EmptyCategories : CategoryDao {
        override fun observeAll() = flowOf(emptyList<CategoryEntity>())
        override suspend fun getAll() = emptyList<CategoryEntity>()
        override suspend fun upsertAll(categories: List<CategoryEntity>) = Unit
        override suspend fun deleteAll() = Unit
    }
}
