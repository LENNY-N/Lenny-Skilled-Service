package org.lenny.project.jobs.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.jobs.domain.repository.JobsRepository

/** Scoped to HomeNavigation's current account; no publication or network delivery is implied. */
internal class SessionJobsRepository : JobsRepository {
    private val requests = MutableStateFlow<List<JobRequest>>(emptyList())
    private var nextId = 0L

    override fun observeJobs(role: JobsRole, accountId: String) = requests.map { jobs ->
        if (accountId.isBlank()) emptyList() else jobs.filter { job ->
            when (role) {
                JobsRole.CUSTOMER -> job.customerId == accountId
                JobsRole.PROVIDER -> job.customerId != accountId &&
                    (job.kind == JobsTab.POSTED || job.providerId == accountId)
            }
        }
    }

    override fun add(request: JobRequest): String {
        require(request.customerId.isNotBlank())
        require(request.kind != JobsTab.INVITED || !request.providerId.isNullOrBlank())
        val id = "session-job-${++nextId}"
        requests.update { listOf(request.copy(id = id, services = request.services.toList())) + it }
        return id
    }
}
