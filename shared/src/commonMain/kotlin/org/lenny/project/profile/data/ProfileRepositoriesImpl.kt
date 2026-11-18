package org.lenny.project.profile.data

import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import org.lenny.project.auth.core.preferences.CustomerSetupDefaults
import org.lenny.project.auth.core.preferences.CustomerSetupPreferences
import org.lenny.project.auth.core.preferences.ProviderSetupPreferences
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.ContactVerification
import org.lenny.project.home.data.dto.CategoryResponse
import org.lenny.project.language.domain.AppLanguagePreferences
import org.lenny.project.profile.domain.*
import org.lenny.project.setup.data.dto.*
import org.lenny.project.setup.domain.model.*

private fun HttpResponse.checked(): HttpResponse {
    if (status.value !in 200..299) throw ProfileRequestException(status.value)
    return this
}

internal class CustomerProfileRepositoryImpl(
    private val service: Service,
    private val session: SessionManager,
    private val customerPreferences: CustomerSetupPreferences? = null
) : CustomerProfileRepository {
    override suspend fun getDistricts() = service.getDistricts().checked().body<List<DistrictResponse>>()
        .map { ServiceArea(it.id, it.name) }

    override suspend fun getProfile() = service.getCustomerProfile().checked().body<CustomerProfileResponse>().domain()

    override suspend fun saveProfile(profile: CustomerProfileUpdate): CustomerProfile {
        val response = service.updateCustomerProfile(
            UpdateCustomerProfileRequest(profile.fullName, profile.email, profile.phone, profile.preferredLanguage, profile.serviceAreaId)
        ).checked().body<CustomerProfileResponse>()
        check(!response.fullName.isNullOrBlank() && !response.email.isNullOrBlank() &&
            !response.preferredLanguage.isNullOrBlank() && !response.serviceAreaId.isNullOrBlank()) { "Incomplete profile confirmation" }
        val saved = response.domain()
        session.currentUser.value?.takeIf { it.id == saved.accountId }?.let { current ->
            try {
                session.updateUser(
                    current.copy(
                        fullName = saved.fullName,
                        email = saved.email ?: current.email,
                        phone = saved.phone,
                        profilePhotoUrl = saved.profilePhotoUrl ?: current.profilePhotoUrl,
                        contactVerification = ContactVerification(saved.emailVerified, saved.phoneVerified)
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
        try {
            customerPreferences?.saveDefaults(
                saved.accountId,
                CustomerSetupDefaults(
                    preferredLanguage = saved.preferredLanguage,
                    serviceArea = saved.serviceArea
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        return saved
    }

    private fun CustomerProfileResponse.domain(): CustomerProfile {
        check(accountId == session.currentUser.value?.id) { "Profile account mismatch" }
        return CustomerProfile(accountId, fullName, email, phone, emailVerified, phoneVerified,
            serviceAreaId?.let { ServiceArea(it, serviceAreaName ?: it) }, preferredLanguage, profilePhotoUrl)
    }
}

internal class ProviderProfileRepositoryImpl(
    private val service: Service,
    private val session: SessionManager,
    private val providerPreferences: ProviderSetupPreferences? = null
) : ProviderProfileRepository {
    override suspend fun getProfile() = service.getProviderProfile().checked().body<ProviderProfileResponse>().domain()

    override suspend fun saveProfile(profile: ProviderProfessionalProfile): ProviderProfessionalProfile {
        val response = service.saveProviderProfile(
            ProviderProfileRequest(profile.fullName, profile.email, profile.phone, profile.experienceYears,
                profile.skills, profile.serviceArea, profile.pricingSummary, profile.professionalDescription, profile.portfolioSummary)
        ).checked().body<ProviderProfileResponse>()
        check(!response.fullName.isNullOrBlank() && !response.email.isNullOrBlank()) { "Incomplete profile confirmation" }
        val saved = response.domain()
        session.currentUser.value?.let { current ->
            try {
                session.updateUser(
                    current.copy(
                        fullName = saved.fullName,
                        email = saved.email,
                        phone = saved.phone,
                        profilePhotoUrl = saved.profilePhotoUrl ?: current.profilePhotoUrl
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
            try {
                providerPreferences?.let { prefs ->
                    val existing = prefs.getDefaults(current.id)
                    prefs.saveDefaults(current.id, existing.copy(serviceAreaName = saved.serviceArea))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
        return saved
    }

    private fun ProviderProfileResponse.domain(): ProviderProfessionalProfile {
        check(accountId == session.currentUser.value?.id) { "Profile account mismatch" }
        return ProviderProfessionalProfile(fullName.orEmpty(), email.orEmpty(), phone, experienceYears,
            skills, serviceArea, pricingSummary, professionalDescription, portfolioSummary, profilePhotoUrl)
    }
}

@Serializable
internal data class ProfilePreferencesDto(
    val preferredLanguage: String,
    val marketplaceNotificationsEnabled: Boolean,
    val communicationNotificationsEnabled: Boolean,
    val supportNotificationsEnabled: Boolean
) {
    fun domain() = ProfilePreferences(preferredLanguage, marketplaceNotificationsEnabled,
        communicationNotificationsEnabled, supportNotificationsEnabled)
}

@Serializable
private data class ProfileVerificationDto(val subjectUserId: String, val status: String, val submissions: List<ProfileSubmissionDto>)
@Serializable
private data class ProfileSubmissionDto(val submittedAt: String, val evidence: List<ProfileEvidenceDto>)
@Serializable
private data class ProfileEvidenceDto(val id: String, val originalFilename: String, val type: String)

internal class ProfileAccountRepositoryImpl(
    private val service: Service,
    private val session: SessionManager,
    private val languagePreferences: AppLanguagePreferences? = null,
    private val onLocalPreferenceMutation: (() -> Unit)? = null
) : ProfileAccountRepository {
    override suspend fun getPreferences(): ProfilePreferences {
        return service.getProfilePreferences().checked().body<ProfilePreferencesDto>().domain()
    }

    override suspend fun savePreferences(preferences: ProfilePreferences): ProfilePreferences {
        require(preferences.preferredLanguage in setOf("EN", "AM"))
        onLocalPreferenceMutation?.invoke()
        val saved = service.saveProfilePreferences(ProfilePreferencesDto(preferences.preferredLanguage,
            preferences.marketplaceNotificationsEnabled, preferences.communicationNotificationsEnabled,
            preferences.supportNotificationsEnabled)).checked().body<ProfilePreferencesDto>().domain()
        session.currentUser.value?.id?.let { accountId ->
            try {
                languagePreferences?.writeProfilePreferences(accountId, saved)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
        return saved
    }

    override suspend fun getVerification(role: ProfileRole) = service.getProfileVerification(role == ProfileRole.PROVIDER)
        .checked().body<ProfileVerificationDto>().domain()

    override suspend fun submitEvidence(role: ProfileRole, type: String, fileName: String, mimeType: String, bytes: ByteArray): ProfileVerification {
        require(type.trim().length in 2..100 && bytes.size in 1..5 * 1024 * 1024)
        require(mimeType in setOf("application/pdf", "image/jpeg", "image/png"))
        val response = if (role == ProfileRole.PROVIDER) {
            service.submitProviderVerification(listOf(ProviderEvidence(type.trim(), "identity-front", fileName, mimeType, bytes)))
        } else {
            service.submitCustomerVerification(VerificationSubmissionRequest(listOf(EvidenceDescriptorRequest(type.trim(), "identity-front"))),
                bytes, fileName, mimeType)
        }
        val result = response.checked().body<ProfileVerificationDto>().domain()
        check(result.evidence.isNotEmpty()) { "Missing evidence confirmation" }
        return result
    }

    override suspend fun downloadEvidence(id: String): ByteArray {
        require(id.matches(Regex("[a-fA-F0-9-]{36}")))
        return service.downloadProfileEvidence(id).checked().body()
    }

    private fun ProfileVerificationDto.domain(): ProfileVerification {
        check(subjectUserId == session.currentUser.value?.id) { "Verification account mismatch" }
        return ProfileVerification(status, submissions.maxByOrNull { it.submittedAt }?.evidence.orEmpty()
            .map { ProfileEvidence(it.id, it.originalFilename, it.type) })
    }

    override suspend fun getCategories(): List<ProviderSetupCategory> {
        fun flatten(items: List<CategoryResponse>, prefix: String = ""): List<ProviderSetupCategory> = items.filter { it.active }.flatMap {
            val label = if (prefix.isEmpty()) it.name.en else "$prefix / ${it.name.en}"
            listOf(ProviderSetupCategory(it.id, label)) + flatten(it.subcategories, label)
        }
        return flatten(service.getCategories().checked().body())
    }
    override suspend fun getSelectedCategories() = service.getProviderCategories().checked().body<List<CategoryResponse>>().map { it.id }.toSet()
    override suspend fun saveCategories(ids: Set<String>): Set<String> {
        require(ids.size in 1..20)
        return service.saveProviderCategories(ProviderCategoriesRequest(ids.toList())).checked().body<List<CategoryResponse>>().map { it.id }.toSet()
    }
    override suspend fun getAvailability() = service.getProviderAvailability().checked().body<ProviderAvailabilityDto>().domain()
    override suspend fun saveAvailability(availability: ProviderWeeklyAvailability) = service.saveProviderAvailability(
        ProviderAvailabilityDto(availability.available, availability.ranges.map { ProviderRangeDto(it.dayOfWeek, it.startTime, it.endTime) })
    ).checked().body<ProviderAvailabilityDto>().domain()

    private fun ProviderAvailabilityDto.domain() = ProviderWeeklyAvailability(available, ranges.map { ProviderTimeRange(it.dayOfWeek, it.startTime, it.endTime) })
}
