package org.lenny.project.jobs.domain.repository

import kotlinx.coroutines.flow.Flow
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole

interface JobsRepository {
    fun observeJobs(role: JobsRole, accountId: String): Flow<List<JobRequest>>
    fun add(request: JobRequest): String
}
