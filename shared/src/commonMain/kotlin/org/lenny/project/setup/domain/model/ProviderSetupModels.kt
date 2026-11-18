package org.lenny.project.setup.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class ProviderProfessionalProfile(
    val fullName: String,
    val email: String,
    val phone: String?,
    val experienceYears: Int,
    val skills: List<String>,
    val serviceArea: String,
    val pricingSummary: String,
    val professionalDescription: String,
    val portfolioSummary: String? = null,
    val profilePhotoUrl: String? = null
)

@Serializable
enum class ProviderWeekday { MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY }

@Serializable
data class ProviderTimeRange(val dayOfWeek: ProviderWeekday, val startTime: String, val endTime: String)

@Serializable
data class ProviderWeeklyAvailability(
    val available: Boolean = false,
    val ranges: List<ProviderTimeRange> = emptyList()
)

@Serializable
data class ProviderQualification(val title: String, val issuer: String)

@Serializable
data class ProviderPreviousWork(val title: String, val description: String)

@Serializable
data class ProviderExperienceDraft(
    val summary: String = "",
    val qualifications: List<ProviderQualification> = emptyList(),
    val work: List<ProviderPreviousWork> = emptyList()
) {
    fun portfolioSummary(): String = buildList {
        if (summary.isNotBlank()) add(summary.trim())
        qualifications.forEach { add(listOf(it.title.trim(), it.issuer.trim()).filter(String::isNotBlank).joinToString(" - ")) }
        work.forEach { add(listOf(it.title.trim(), it.description.trim()).filter(String::isNotBlank).joinToString(": ")) }
    }.joinToString("\n\n")
}

@Serializable
data class ProviderSetupDefaults(
    val language: String = "en",
    val serviceAreaId: String? = null,
    val serviceAreaName: String? = null,
    val coverageAreaIds: Set<String> = emptySet(),
    val experienceRange: ProviderExperienceRange? = null,
    val primaryCategoryId: String? = null,
    val coversAllAreas: Boolean = false
)

data class ProviderSetupCategory(val id: String, val name: String)

data class ProviderSetupProgress(
    val step: org.lenny.project.auth.core.preferences.ProviderSetupStep? = null
)

data class ProviderEvidence(
    val type: String,
    val identifier: String,
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray
)

class ProviderSetupException(val reason: Reason) : Exception(reason.name) {
    enum class Reason { INVALID_INPUT, UNAUTHENTICATED, UNAVAILABLE, SERVER_FAILURE, INVALID_RESPONSE }
}

@Serializable
enum class ProviderExperienceRange(val minimum: Int, val maximum: Int) {
    ONE_TO_TWO(1, 2), THREE_TO_FIVE(3, 5), FIVE_TO_NINE(5, 9), TEN_PLUS(10, 80);

    fun contains(years: Int) = years in minimum..maximum

    companion object {
        fun forYears(years: Int?, preferred: ProviderExperienceRange? = null): ProviderExperienceRange? {
            if (years == null) return null
            return preferred?.takeIf { it.contains(years) } ?: entries.firstOrNull { it.contains(years) }
        }
    }
}
