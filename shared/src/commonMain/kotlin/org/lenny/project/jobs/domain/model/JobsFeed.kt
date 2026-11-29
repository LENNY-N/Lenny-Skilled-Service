package org.lenny.project.jobs.domain.model

enum class JobsVerificationRequirement { UNDER_REVIEW, REQUIRED, CHECK_STATUS }

data class JobsFeed(
    val jobs: List<JobRequest>,
    val verificationRequirement: JobsVerificationRequirement? = null
)
