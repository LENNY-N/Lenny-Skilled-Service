package org.lenny.project.setup.data.repository

import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import org.lenny.project.auth.core.preferences.AppPreferences
import org.lenny.project.auth.core.preferences.ProviderSetupPreferences
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.core.db.DistrictDao
import org.lenny.project.core.db.DistrictEntity
import org.lenny.project.home.data.dto.CategoryResponse
import org.lenny.project.setup.data.dto.*
import org.lenny.project.setup.domain.model.*
import org.lenny.project.setup.domain.repository.ProviderSetupRepository

internal class ProviderSetupRepositoryImpl(
    private val service: Service,
    private val session: SessionManager,
    private val preferences: ProviderSetupPreferences,
    private val appPreferences: AppPreferences,
    private val districtDao: DistrictDao? = null
) : ProviderSetupRepository {
    private fun accountId() = requireNotNull(session.currentUser.value).id

    override suspend fun getDefaults() = preferences.getDefaults(accountId())
    override suspend fun saveDefaults(defaults: ProviderSetupDefaults) = preferences.saveDefaults(accountId(), defaults)
    override suspend fun getExperienceDraft() = preferences.getExperienceDraft(accountId())
    override suspend fun saveExperienceDraft(draft: ProviderExperienceDraft) = preferences.saveExperienceDraft(accountId(), draft)
    override suspend fun getProgress() = ProviderSetupProgress(
        appPreferences.getProviderSetupStep(accountId())
    )
    override suspend fun saveProgress(step: ProviderSetupStep) {
        appPreferences.saveProviderSetupStep(accountId(), step)
        appPreferences.setSetupComplete(accountId(), AccountRole.SERVICE_PROVIDER, false)
    }

    override suspend fun finishSetup() {
        val status = service.getProviderOnboarding().requireSuccess().body<ProviderOnboardingStatusResponse>()
        println(">>> [finishSetup] Onboarding status received from backend: $status")
        check(status.setupComplete) { "Provider setup is incomplete" }
//        appPreferences.clearProviderSetupStep(accountId())
//        appPreferences.setSetupComplete(accountId(), AccountRole.SERVICE_PROVIDER, true)

        appPreferences.completeProviderSetup(accountId())
    }


    override suspend fun getDistricts(): List<ServiceArea> {
        val cached = districtDao?.getAll()
        if (!cached.isNullOrEmpty()) {
            return cached.map { ServiceArea(it.id, it.name) }
        }
        val response = service.getDistricts().requireSuccess()
        val list = response.body<List<DistrictResponse>>()
        districtDao?.upsertAll(list.map { DistrictEntity(it.id, it.name) })
        return list.map { ServiceArea(it.id, it.name) }
    }

    override suspend fun getCategories(language: String): List<ProviderSetupCategory> {
        val response = service.getCategories().requireSuccess()
        fun mapCategory(category: CategoryResponse): ProviderSetupCategory {
            val name = (if (language == "am") category.name.am else category.name.en)
                .ifBlank { category.name.en }
            return ProviderSetupCategory(
                id = category.id,
                name = name,
                parentId = category.parentId,
                subcategories = category.subcategories.filter { it.active }.map(::mapCategory)
            )
        }
        return response.body<List<CategoryResponse>>()
            .filter { it.active && it.parentId == null }
            .map(::mapCategory)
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
        return dto.toDomain().let { profile ->
            if (profile.profilePhotoBytes != null || !profile.profilePhotoUrl.isNullOrBlank()) profile
            else profile.copy(profilePhotoBytes = loadStoredPhoto())
        }
    }

    override suspend fun saveProfile(profile: ProviderProfessionalProfile): ProviderProfessionalProfile {
        val dto = service.saveProviderProfile(profile.toProfileRequest()).requireSuccess().body<ProviderProfileResponse>()
        check(dto.accountId == accountId())
        if (dto.fullName.isNullOrBlank() ||
            (!profile.email.isNullOrBlank() && dto.email.isNullOrBlank()) ||
            (!profile.phone.isNullOrBlank() && dto.phone.isNullOrBlank())) {
            throw ProviderSetupException(ProviderSetupException.Reason.INVALID_RESPONSE)
        }
        return dto.toDomain()
    }

    override suspend fun uploadProfilePhoto(bytes: ByteArray, fileName: String, mimeType: String) {
        service.uploadProfilePhoto(bytes, fileName, mimeType).requireSuccess()
    }

    override suspend fun uploadPreviousWork(
        title: String,
        description: String,
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): ProviderPreviousWork {
        val dto = service.uploadPreviousWork(title, description, bytes, fileName, mimeType)
            .requireSuccess()
            .body<ProviderWorkSampleDto>()
        if (dto.imageUrl.isNullOrBlank()) {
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

    private suspend fun loadStoredPhoto(): ByteArray? {
        val response = service.downloadProfilePhoto()
        if (response.status.value == 404) return null
        response.requireSuccess()
        val type = response.headers["Content-Type"].orEmpty().substringBefore(';')
        return if (type.startsWith("image/") || type == "application/octet-stream") {
            response.body<ByteArray>().takeIf { it.isNotEmpty() }
        } else null
    }

    private suspend fun HttpResponse.requireSuccess(): HttpResponse {
        if (!status.isSuccess()) {
            val errorBody = try { bodyAsText() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { "<unable to read body>" }
            println(">>> [ProviderSetup HTTP Error]: status=${status.value} ${status.description}, url=${call.request.url}, body=$errorBody")
            val (errorCode, detail) = try {
                val element = kotlinx.serialization.json.Json.parseToJsonElement(errorBody)
                val obj = element as? kotlinx.serialization.json.JsonObject
                val code = obj?.get("code")?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
                val d = obj?.get("detail")?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
                code to d
            } catch (_: Exception) {
                null to null
            }
            throw ProviderSetupException(
                reason = when (status.value) {
                    409 -> ProviderSetupException.Reason.CONFLICT
                    400, 413, 422 -> ProviderSetupException.Reason.INVALID_INPUT
                    401, 403 -> ProviderSetupException.Reason.UNAUTHENTICATED
                    404, 405, 501, 503 -> ProviderSetupException.Reason.UNAVAILABLE
                    else -> ProviderSetupException.Reason.SERVER_FAILURE
                },
                problem = org.lenny.project.setup.data.dto.parseSetupApiProblem(status.value, errorBody),
                statusCode = status.value,
                errorCode = errorCode,
                detail = detail
            )
        }
        return this
    }

    private fun ProviderProfileResponse.toDomain() = ProviderProfessionalProfile(
        fullName.orEmpty(), email.orEmpty(), phone, experienceYears, skills, serviceArea,
        pricingSummary, professionalDescription, portfolioSummary, resolvePhotoUrl(), resolvePhotoBytes(),
        qualifications?.map { it.toDomain() }, previousWork?.map { it.toDomain() },
        dateOfBirth, gender
    )

    private fun ProviderAvailabilityDto.toDomain() = ProviderWeeklyAvailability(
        available, ranges.map { ProviderTimeRange(it.dayOfWeek, it.startTime, it.endTime) }
    )
}
