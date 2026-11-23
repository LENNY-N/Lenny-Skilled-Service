package org.lenny.project.jobs.domain.repository

import kotlinx.coroutines.flow.Flow
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole

interface JobsRepository {
    fun observeJobs(role: JobsRole, accountId: String): Flow<List<JobRequest>>
    fun add(request: JobRequest): String

    suspend fun createDirectInvitation(
        providerId: String,
        categoryId: String,
        description: String,
        exactLocation: String,
        generalArea: String,
        preferredDate: String,
        preferredStartTime: String? = null,
        preferredEndTime: String? = null,
        budgetMin: Double? = null,
        budgetMax: Double? = null,
        urgency: String? = null,
        specialInstructions: String? = null
    ): Result<String> = Result.failure(NotImplementedError())
}
