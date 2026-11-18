package org.lenny.project.jobs

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.lenny.project.jobs.data.repository.SessionJobsRepository
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.JobsTab
import kotlin.test.*

class JobsRepositoryTest {
    @Test fun separatesCustomerHistoryAndProviderInvitations() = runTest {
        val repository = SessionJobsRepository()
        val invited = repository.add(request(JobsTab.INVITED, "customer", "provider"))
        repository.add(request(JobsTab.INVITED, "other-customer", "other-provider"))
        val posted = repository.add(request(JobsTab.POSTED, "customer"))
        val ownPost = repository.add(request(JobsTab.POSTED, "provider"))

        assertEquals(listOf(posted, invited), repository.observeJobs(JobsRole.CUSTOMER, "customer").first().map { it.id })
        assertEquals(listOf(posted, invited), repository.observeJobs(JobsRole.PROVIDER, "provider").first().map { it.id })
        assertFalse(repository.observeJobs(JobsRole.PROVIDER, "provider").first().any { it.id == ownPost })
        assertTrue(repository.observeJobs(JobsRole.CUSTOMER, "").first().isEmpty())
        assertTrue(repository.observeJobs(JobsRole.PROVIDER, "").first().isEmpty())
    }

    @Test fun retainsDistinctRequestsAndSnapshotsWithoutInventingPersistentHistory() = runTest {
        val repository = SessionJobsRepository()
        val services = mutableListOf("Leak repair")
        val original = request(JobsTab.POSTED, "customer").copy(services = services)
        val first = repository.add(original)
        val second = repository.add(original)
        services.clear()
        val jobs = repository.observeJobs(JobsRole.CUSTOMER, "customer").first()

        assertNotEquals(first, second)
        assertEquals(listOf(second, first), jobs.map { it.id })
        assertEquals(listOf("Leak repair"), jobs.first().services)
        assertTrue(SessionJobsRepository().observeJobs(JobsRole.CUSTOMER, "customer").first().isEmpty())
    }

    @Test fun invitationsRequireARecipientAndRequestsRequireAnOwner() {
        val repository = SessionJobsRepository()
        assertFailsWith<IllegalArgumentException> { repository.add(request(JobsTab.INVITED, "customer")) }
        assertFailsWith<IllegalArgumentException> { repository.add(request(JobsTab.POSTED, "")) }
    }
}

internal fun request(kind: JobsTab, customer: String = "customer", provider: String? = null) = JobRequest(
    kind = kind,
    customerId = customer,
    customerName = "Customer name",
    providerId = provider,
    providerName = provider?.let { "Provider name" },
    title = "Kitchen sink repair",
    category = "Plumbing"
)
