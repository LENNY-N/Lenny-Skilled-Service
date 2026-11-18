package org.lenny.project.jobs

import org.lenny.project.home.JobDraft
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsTab

internal fun JobDraft.toJobRequest(
    kind: JobsTab,
    customerId: String,
    customerName: String,
    providerId: String? = null,
    providerName: String? = null,
    message: String = ""
) = JobRequest(
    kind = kind,
    customerId = customerId,
    customerName = customerName,
    providerId = providerId,
    providerName = providerName,
    title = title,
    category = category,
    services = tags,
    description = description,
    location = area,
    preferredDate = preferredDate,
    timeWindow = timeWindow,
    budgetMin = budgetMin,
    budgetMax = budgetMax,
    instructions = instructions,
    message = message
)
