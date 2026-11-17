package org.lenny.project.setup.data.repository

import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import org.lenny.project.auth.core.preferences.AppPreferences
import org.lenny.project.auth.core.preferences.ProviderSetupPreferences
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.home.data.dto.CategoryResponse
import org.lenny.project.setup.data.dto.*
import org.lenny.project.setup.domain.model.*
import org.lenny.project.setup.domain.repository.ProviderSetupRepository

internal class ProviderSetupRepositoryImpl(
    private val service: Service,
    private val session: SessionManager,
    private val preferences: ProviderSetupPreferences,
    private val appPreferences: AppPreferences
) : ProviderSetupRepository {
    private fun accountId() = requireNotNull(session.currentUser.value).id

    override suspend fun getDefaults() = preferences.getDefaults(accountId())
    override suspend fun saveDefaults(defaults: ProviderSetupDefaults) = preferences.saveDefaults(accountId(), defaults)
    override suspend fun getExperienceDraft() = preferences.getExperienceDraft(accountId())
    override suspend fun saveExperienceDraft(draft: ProviderExperienceDraft) = preferences.saveExperienceDraft(accountId(), draft)
    override suspend fun getProgress() = ProviderSetupProgress(
        appPreferences.getProviderSetupStep(accountId()), preferences.isMockCompleted(accountId())
    )
    override suspend fun saveProgress(step: ProviderSetupStep) = appPreferences.saveProviderSetupStep(accountId(), step)

    override suspend fun finishSetup() {
        val status = service.getProviderOnboarding().requireSuccess().body<ProviderOnboardingStatusResponse>()
        check(status.setupComplete) { "Provider setup is incomplete" }
        appPreferences.clearProviderSetupStep(accountId())
    }

    override suspend fun finishMockSetup() {
        // TEMPORARY MOCK: this records onboarding walkthrough completion, not verification approval.
        preferences.setMockCompleted(accountId(), true)
        appPreferences.clearProviderSetupStep(accountId())
    }

    override suspend fun getDistricts(): List<ServiceArea> {
        val response = service.getDistricts().requireSuccess()
        return response.body<List<DistrictResponse>>().map { ServiceArea(it.id, it.name) }
    }

    override suspend fun getCategories(language: String): List<ProviderSetupCategory> {
        val response = service.getCategories().requireSuccess()
        fun flatten(categories: List<CategoryResponse>, prefix: String = ""): List<ProviderSetupCategory> =
            categories.filter { it.active }.flatMap { category ->
                val name = (if (language == "am") category.name.am else category.name.en)
                    .ifBlank { category.name.en }
                val label = if (prefix.isBlank()) name else "$prefix / $name"
                listOf(ProviderSetupCategory(category.id, label)) + flatten(category.subcategories, label)
            }
        return flatten(response.body())
    }

    override suspend fun getSelectedCategories(): Set<String> {
        val response = service.getProviderCategories()
        if (response.status == HttpStatusCode.NotFound) return emptySet()
        return response.requireSuccess().body<List<CategoryResponse>>().map { it.id }.toSet()
    }

    override suspend fun saveCategories(ids: Set<String>) {
        require(ids.size in 1..20)
        service.saveProviderCategories(ProviderCategoriesRequest(ids.toList())).requireSuccess()
    }

    override suspend fun getProfile(): ProviderProfessionalProfile? {
        val response = service.getProviderProfile()
        if (response.status == HttpStatusCode.NotFound) return null
        val dto = response.requireSuccess().body<ProviderProfileResponse>()
        check(dto.accountId == accountId())
        return dto.toDomain()
    }

    override suspend fun saveProfile(profile: ProviderProfessionalProfile): ProviderProfessionalProfile {
        val dto = service.saveProviderProfile(ProviderProfileRequest(
            profile.fullName, profile.email, profile.phone, profile.experienceYears, profile.skills,
            profile.serviceArea, profile.pricingSummary, profile.professionalDescription, profile.portfolioSummary
        )).requireSuccess().body<ProviderProfileResponse>()
        check(dto.accountId == accountId())
        if (dto.fullName.isNullOrBlank() || dto.email.isNullOrBlank() ||
            (!profile.phone.isNullOrBlank() && dto.phone.isNullOrBlank())) {
            throw ProviderSetupException(ProviderSetupException.Reason.INVALID_RESPONSE)
        }
        return dto.toDomain()
    }

    override suspend fun getAvailability(): ProviderWeeklyAvailability {
        val response = service.getProviderAvailability()
        if (response.status == HttpStatusCode.NotFound) return ProviderWeeklyAvailability()
        return response.requireSuccess().body<ProviderAvailabilityDto>().toDomain()
    }

    override suspend fun saveAvailability(availability: ProviderWeeklyAvailability): ProviderWeeklyAvailability =
        service.saveProviderAvailability(ProviderAvailabilityDto(
            availability.available, availability.ranges.map { ProviderRangeDto(it.dayOfWeek, it.startTime, it.endTime) }
        )).requireSuccess().body<ProviderAvailabilityDto>().toDomain()

    override suspend fun submitVerification(evidence: List<ProviderEvidence>) {
        require(evidence.size in 1..10)
        val response = service.submitProviderVerification(evidence).requireSuccess().body<VerificationResponse>()
        if (response.id.isBlank() || evidence.any { file ->
            response.submissions.none { submission ->
                submission.id.isNotBlank() && submission.submittedAt.isNotBlank() &&
                    submission.evidence.any { it.id.isNotBlank() && it.identifier == file.identifier }
            }
        }) throw ProviderSetupException(ProviderSetupException.Reason.INVALID_RESPONSE)
    }

    private fun HttpResponse.requireSuccess(): HttpResponse {
        if (!status.isSuccess()) throw ProviderSetupException(when (status.value) {
            400, 409, 413, 422 -> ProviderSetupException.Reason.INVALID_INPUT
            401, 403 -> ProviderSetupException.Reason.UNAUTHENTICATED
            404, 405, 501, 503 -> ProviderSetupException.Reason.UNAVAILABLE
            else -> ProviderSetupException.Reason.SERVER_FAILURE
        })
        return this
    }

    private fun ProviderProfileResponse.toDomain() = ProviderProfessionalProfile(
        fullName.orEmpty(), email.orEmpty(), phone, experienceYears, skills, serviceArea,
        pricingSummary, professionalDescription, portfolioSummary
    )

    private fun ProviderAvailabilityDto.toDomain() = ProviderWeeklyAvailability(
        available, ranges.map { ProviderTimeRange(it.dayOfWeek, it.startTime, it.endTime) }
    )
}
