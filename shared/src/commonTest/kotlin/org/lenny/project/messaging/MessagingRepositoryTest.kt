package org.lenny.project.messaging

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.flow.flowOf
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.jobs.domain.model.*
import kotlinx.serialization.json.Json
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.customers.data.ProviderCustomersRepositoryImpl
import org.lenny.project.messaging.data.MessagingRepositoryImpl
import org.lenny.project.messaging.domain.MessagingResult
import org.lenny.project.profile.ProfileSession
import org.lenny.project.providers.data.repository.ProvidersRepositoryImpl
import kotlin.test.*

class MessagingRepositoryTest {
    @Test fun hidesOnlyVerifiedEmptyChatsAndResolvesCustomerProfile() = runTest {
        val result = load(failMessages = false)
        val conversations = assertIs<MessagingResult.Success<*>>(result).data as List<*>
        val conversation = assertIs<org.lenny.project.messaging.domain.Conversation>(conversations.single())
        assertEquals("active", conversation.id)
        assertEquals("Sara", conversation.counterpartName)
        assertEquals("/api/v1/providers/me/jobs/request/customer/profile-photo", conversation.counterpartPhotoPath)
    }

    @Test fun failedMessageLookupDoesNotBecomeAnEmptyInbox() = runTest {
        assertIs<MessagingResult.Failure>(load(failMessages = true))
    }

    @Test fun unavailableProfileKeepsTheConversationVisible() = runTest {
        val result = assertIs<MessagingResult.Success<List<org.lenny.project.messaging.domain.Conversation>>>(
            load(failMessages = false, failProfile = true)
        )
        assertEquals("active", result.data.single().id)
        assertNull(result.data.single().counterpartName)
    }

    @Test fun invitationChatUsesInvitationCustomerEndpoint() = runTest {
        val result = assertIs<MessagingResult.Success<List<org.lenny.project.messaging.domain.Conversation>>>(
            load(false, invitation = true)
        )
        assertEquals("Sara", result.data.single().counterpartName)
        assertEquals("/api/v1/providers/me/invitations/invitation/customer/profile-photo", result.data.single().counterpartPhotoPath)
    }

    @Test fun bookingOnlyChatResolvesRequestBeforeLoadingCustomer() = runTest {
        val result = assertIs<MessagingResult.Success<List<org.lenny.project.messaging.domain.Conversation>>>(
            load(false, bookingOnly = true)
        )
        assertEquals("Sara", result.data.single().counterpartName)
    }

    @Test fun failedProfileLookupPreservesCustomerNameFromMatchingJob() = runTest {
        val result = assertIs<MessagingResult.Success<List<org.lenny.project.messaging.domain.Conversation>>>(
            load(false, failProfile = true, invitation = true)
        )
        assertEquals("Booking customer", result.data.single().counterpartName)
    }

    private suspend fun load(failMessages: Boolean, failProfile: Boolean = false, invitation: Boolean = false, bookingOnly: Boolean = false): MessagingResult<List<org.lenny.project.messaging.domain.Conversation>> {
        val session = ProfileSession()
        val client = HttpClient(MockEngine { request ->
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            val path = request.url.encodedPath
            when {
                path.endsWith("/messages") -> {
                    assertEquals("1", request.url.parameters["size"])
                    if (failMessages) respond("", HttpStatusCode.ServiceUnavailable)
                    else respond(page(if (path.contains("/empty/")) "" else message), headers = headers)
                }
                path.endsWith("/customer") && failProfile -> respond("", HttpStatusCode.Forbidden)
                path.endsWith("/customer") -> {
                    assertEquals(
                        if (invitation) "/api/v1/providers/me/invitations/invitation/customer"
                        else "/api/v1/providers/me/jobs/request/customer", path
                    )
                    respond(
                    """{"customerId":"customer","fullName":"Sara","generalArea":"Bole","profilePhotoUrl":"/photo"}""", headers = headers)
                }
                else -> respond(page(conversation("empty", bookingOnly, !invitation) + "," + conversation("active", bookingOnly, !invitation)), headers = headers)
            }
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val service = Service(client, session)
            val job = JobRequest(
                id = "request", bookingId = "booking", kind = JobsTab.INVITED,
                customerId = "customer", customerName = "Booking customer", title = "Job", category = "",
                invitationId = if (invitation) "invitation" else null
            )
            val jobs = if (invitation || bookingOnly) object : JobsRepository {
                override suspend fun getProviderBooking(bookingId: String) = job.takeIf { bookingId == "booking" }
                override fun observeJobs(role: JobsRole, accountId: String) = flowOf(listOf(job))
            } else null
            return MessagingRepositoryImpl(service, session, ProvidersRepositoryImpl(service), ProviderCustomersRepositoryImpl(service), jobs).loadConversations()
        } finally {
            client.close()
        }
    }

    private fun conversation(id: String, bookingOnly: Boolean = false, hasBooking: Boolean = true) = """{"id":"$id","customerId":"customer","providerId":"account","requestId":${if (bookingOnly) "null" else "\"request\""},"bookingId":${if (hasBooking) "\"booking\"" else "null"},"state":"ACTIVE","createdAt":"2026-11-30T10:00:00Z","lastActivityAt":"2026-11-30T10:01:00Z"}"""
    private fun page(items: String) = """{"items":[$items],"page":0,"size":20,"hasNext":false,"totalItems":2,"totalPages":1}"""
    private val message = """{"id":"message","conversationId":"active","senderAccountId":"customer","body":"Hello","sentAt":"2026-11-30T10:01:00Z"}"""
    private val headers = headersOf(HttpHeaders.ContentType, "application/json")
}
