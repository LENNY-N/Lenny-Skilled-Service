package org.lenny.project.profile.domain

import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.providers.domain.repository.ProviderReviewsPage
import org.lenny.project.setup.domain.model.CustomerProfile
import org.lenny.project.setup.domain.model.CustomerProfileUpdate
import org.lenny.project.setup.domain.model.ProviderEvidence
import org.lenny.project.setup.domain.model.ProviderPreviousWork
import org.lenny.project.setup.domain.model.ProviderProfessionalProfile
import org.lenny.project.setup.domain.model.ProviderSetupCategory
import org.lenny.project.setup.domain.model.ProviderWeeklyAvailability

interface CustomerProfileRepository {
    suspend fun getProfile(): CustomerProfile
    suspend fun saveProfile(profile: CustomerProfileUpdate): CustomerProfile
    suspend fun getDistricts(): List<ServiceArea>
    suspend fun getCompletedBookingsCount(): Result<Int> = Result.success(0)
    suspend fun getReceivedReviewsPage(
        customerId: String,
        page: Int = 0,
        size: Int = 20
    ): Result<ProviderReviewsPage> = Result.success(ProviderReviewsPage())
}

interface ProviderProfileRepository {
    suspend fun getProfile(): ProviderProfessionalProfile
    suspend fun saveProfile(profile: ProviderProfessionalProfile): ProviderProfessionalProfile
    suspend fun getDistricts(): List<ServiceArea> = emptyList()
    suspend fun uploadPreviousWork(
        title: String,
        description: String,
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): ProviderPreviousWork = throw UnsupportedOperationException()
}

enum class ProfileRole { CUSTOMER, PROVIDER }

data class ProfilePreferences(
    val preferredLanguage: String,
    val marketplaceNotificationsEnabled: Boolean,
    val communicationNotificationsEnabled: Boolean,
    val supportNotificationsEnabled: Boolean
)

data class ProfileEvidence(val id: String, val fileName: String, val type: String)
data class ProfileVerification(
    val status: String,
    val evidence: List<ProfileEvidence>,
    val decisionReason: String? = null
) {
    val identityDocument: ProfileEvidence?
        get() = evidence.firstOrNull { it.type in setOf("national-id", "passport", "kebele-id", "identity-front") }
            ?: evidence.firstOrNull {
                !it.type.equals("cv", ignoreCase = true) &&
                    !it.type.equals("certificate", ignoreCase = true) &&
                    !it.type.equals("qualification", ignoreCase = true) &&
                    !it.type.equals("work_photo", ignoreCase = true) &&
                    !it.type.equals("portfolio", ignoreCase = true)
            }
    val cvDocument: ProfileEvidence?
        get() = evidence.firstOrNull { it.type.equals("cv", ignoreCase = true) }
    val certificates: List<ProfileEvidence>
        get() = evidence.filter {
            it.type.equals("certificate", ignoreCase = true) ||
                it.type.equals("qualification", ignoreCase = true)
        }
    val portfolioItems: List<ProfileEvidence>
        get() = evidence.filter {
            it.type.equals("work_photo", ignoreCase = true) ||
                it.type.equals("portfolio", ignoreCase = true)
        }
}

/** Operations shared by the profile area, independent of onboarding progress. */
interface ProfileAccountRepository {
    suspend fun getPreferences(): ProfilePreferences
    suspend fun savePreferences(preferences: ProfilePreferences): ProfilePreferences
    suspend fun getVerification(role: ProfileRole): ProfileVerification
    suspend fun submitEvidence(role: ProfileRole, type: String, fileName: String, mimeType: String, bytes: ByteArray): ProfileVerification
    suspend fun updateProviderDocuments(documents: List<ProviderEvidence>): ProfileVerification {
        val first = documents.firstOrNull() ?: throw IllegalArgumentException("At least one document is required")
        return submitEvidence(ProfileRole.PROVIDER, first.type, first.fileName, first.mimeType, first.bytes)
    }
    suspend fun downloadEvidence(id: String): ByteArray
    suspend fun getCategories(): List<ProviderSetupCategory>
    suspend fun getSelectedCategories(): Set<String>
    suspend fun saveCategories(ids: Set<String>): Set<String>
    suspend fun getAvailability(): ProviderWeeklyAvailability
    suspend fun saveAvailability(availability: ProviderWeeklyAvailability): ProviderWeeklyAvailability
    suspend fun updateProfilePhoto(bytes: ByteArray, fileName: String, mimeType: String): ByteArray
    suspend fun getProfilePhoto(): ByteArray?
    suspend fun switchMarketplaceMode(mode: AccountRole)
    suspend fun deleteAccount()
}

class ProfileRequestException(val status: Int) : Exception("Profile request failed ($status)")

internal class ProfileSaveUnconfirmedException(cause: Throwable) : Exception("Profile save could not be confirmed", cause)
