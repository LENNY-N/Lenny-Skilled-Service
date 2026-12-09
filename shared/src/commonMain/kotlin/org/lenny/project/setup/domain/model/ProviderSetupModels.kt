package org.lenny.project.setup.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class ProviderProfessionalProfile(
    val fullName: String,
    val email: String?,
    val phone: String?,
    val experienceYears: Int,
    val skills: List<String>,
    val serviceArea: String,
    val pricingSummary: String,
    val professionalDescription: String,
    val portfolioSummary: String? = null,
    val profilePhotoUrl: String? = null,
    val profilePhotoBytes: ByteArray? = null,
    val qualifications: List<ProviderQualification>? = null,
    val previousWork: List<ProviderPreviousWork>? = null,
    val dateOfBirth: String? = null,
    val gender: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as ProviderProfessionalProfile
        if (fullName != other.fullName) return false
        if (email != other.email) return false
        if (phone != other.phone) return false
        if (experienceYears != other.experienceYears) return false
        if (skills != other.skills) return false
        if (serviceArea != other.serviceArea) return false
        if (pricingSummary != other.pricingSummary) return false
        if (professionalDescription != other.professionalDescription) return false
        if (portfolioSummary != other.portfolioSummary) return false
        if (profilePhotoUrl != other.profilePhotoUrl) return false
        if (qualifications != other.qualifications) return false
        if (previousWork != other.previousWork) return false
        if (dateOfBirth != other.dateOfBirth) return false
        if (gender != other.gender) return false
        if (profilePhotoBytes != null) {
            if (other.profilePhotoBytes == null) return false
            if (!profilePhotoBytes.contentEquals(other.profilePhotoBytes)) return false
        } else if (other.profilePhotoBytes != null) return false
        return true
    }

    override fun hashCode(): Int {
        var result = fullName.hashCode()
        result = 31 * result + (email?.hashCode() ?: 0)
        result = 31 * result + (phone?.hashCode() ?: 0)
        result = 31 * result + experienceYears
        result = 31 * result + skills.hashCode()
        result = 31 * result + serviceArea.hashCode()
        result = 31 * result + pricingSummary.hashCode()
        result = 31 * result + professionalDescription.hashCode()
        result = 31 * result + (portfolioSummary?.hashCode() ?: 0)
        result = 31 * result + (profilePhotoUrl?.hashCode() ?: 0)
        result = 31 * result + (profilePhotoBytes?.contentHashCode() ?: 0)
        result = 31 * result + (qualifications?.hashCode() ?: 0)
        result = 31 * result + (previousWork?.hashCode() ?: 0)
        result = 31 * result + (dateOfBirth?.hashCode() ?: 0)
        result = 31 * result + (gender?.hashCode() ?: 0)
        return result
    }
}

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
data class ProviderQualification(val title: String, val issuer: String, val awardedYear: Int? = null)

@Serializable
data class ProviderPreviousWork(
    val title: String,
    val description: String,
    val imageUrl: String? = null,
    val protectedPhotoPath: String? = null
)

@Serializable
data class ProviderExperienceDraft(
    val summary: String = "",
    val qualifications: List<ProviderQualification> = emptyList(),
    val work: List<ProviderPreviousWork> = emptyList()
) {
    internal fun legacyPortfolioSummary(): String = buildList {
        if (summary.isNotBlank()) add(summary.trim())
        qualifications.forEach { add(listOf(it.title.trim(), it.issuer.trim()).filter(String::isNotBlank).joinToString(" - ")) }
        work.forEach { add(listOf(it.title.trim(), it.description.trim()).filter(String::isNotBlank).joinToString(": ")) }
    }.joinToString("\n\n")
}

internal fun ProviderProfessionalProfile.restoreExperience(local: ProviderExperienceDraft): ProviderExperienceDraft {
    val canRecoverLegacyLists = portfolioSummary.orEmpty() == local.legacyPortfolioSummary() &&
        qualifications.isNullOrEmpty() && previousWork.isNullOrEmpty()
    return ProviderExperienceDraft(
        summary = if (canRecoverLegacyLists) local.summary else portfolioSummary ?: local.summary,
        qualifications = if (canRecoverLegacyLists) local.qualifications else qualifications ?: local.qualifications,
        work = if (canRecoverLegacyLists) local.work else previousWork ?: local.work
    )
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

data class ProviderSetupCategory(
    val id: String,
    val name: String,
    val parentId: String? = null,
    val subcategories: List<ProviderSetupCategory> = emptyList()
)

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

class ProviderSetupException(
    val reason: Reason,
    val statusCode: Int = 0,
    val errorCode: String? = null,
    val detail: String? = null,
    val problem: SetupRequestException? = null
) : Exception(detail ?: reason.name) {
    enum class Reason { INVALID_INPUT, UNAUTHENTICATED, UNAVAILABLE, SERVER_FAILURE, INVALID_RESPONSE, CONFLICT }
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
