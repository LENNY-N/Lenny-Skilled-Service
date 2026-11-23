package org.lenny.project.jobs.data.repository

import io.ktor.client.call.body
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.jobs.data.dto.CreateServiceRequestRequest
import org.lenny.project.jobs.data.dto.CustomerServiceRequestResponse
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.jobs.domain.repository.JobsRepository

internal class JobsRepositoryImpl(
    private val service: Service
) : JobsRepository {

    private val localRequests = MutableStateFlow<List<JobRequest>>(emptyList())
    private var nextLocalId = 0L

    override fun observeJobs(role: JobsRole, accountId: String): Flow<List<JobRequest>> =
        localRequests.map { jobs ->
            if (accountId.isBlank()) emptyList() else jobs.filter { job ->
                when (role) {
                    JobsRole.CUSTOMER -> job.customerId == accountId
                    JobsRole.PROVIDER -> job.customerId != accountId &&
                        (job.kind == JobsTab.POSTED || job.providerId == accountId)
                }
            }
        }

    override fun add(request: JobRequest): String {
        val id = if (request.id.isNotBlank()) request.id else "local-job-${++nextLocalId}"
        localRequests.update { listOf(request.copy(id = id)) + it }
        return id
    }

    override suspend fun createDirectInvitation(
        providerId: String,
        categoryId: String,
        description: String,
        exactLocation: String,
        generalArea: String,
        preferredDate: String,
        preferredStartTime: String?,
        preferredEndTime: String?,
        budgetMin: Double?,
        budgetMax: Double?,
        urgency: String?,
        specialInstructions: String?
    ): Result<String> = runCatching {
        val request = CreateServiceRequestRequest(
            type = "DIRECT_INVITATION",
            providerId = providerId,
            categoryId = categoryId,
            description = description.ifBlank { "Direct Service Invitation" },
            exactLocation = exactLocation.ifBlank { generalArea.ifBlank { "Addis Ababa" } },
            generalArea = generalArea.ifBlank { "Addis Ababa" },
            preferredDate = preferredDate,
            preferredStartTime = preferredStartTime,
            preferredEndTime = preferredEndTime,
            budgetMin = budgetMin,
            budgetMax = budgetMax,
            urgency = urgency,
            specialInstructions = specialInstructions
        )

        val response = service.createCustomerServiceRequest(request)
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Failed to send invitation: HTTP ${response.status.value}")
        }
        val data = response.body<CustomerServiceRequestResponse>()
        data.id
    }
}
