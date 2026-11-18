package org.lenny.project.jobs.domain.model

enum class JobsRole { CUSTOMER, PROVIDER }

enum class JobsTab { INVITED, POSTED }

/** A request is pending until an actual provider agreement exists. */
data class JobRequest(
    val id: String = "",
    val kind: JobsTab,
    val customerId: String,
    val customerName: String,
    val providerId: String? = null,
    val providerName: String? = null,
    val title: String,
    val category: String,
    val services: List<String> = emptyList(),
    val description: String = "",
    val location: String = "",
    val preferredDate: String = "",
    val timeWindow: String = "",
    val budgetMin: String = "",
    val budgetMax: String = "",
    val instructions: String = "",
    val message: String = ""
)
