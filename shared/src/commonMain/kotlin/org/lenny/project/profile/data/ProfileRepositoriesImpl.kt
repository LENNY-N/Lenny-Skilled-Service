package org.lenny.project.profile.data

import io.ktor.client.call.body
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import org.lenny.project.auth.core.preferences.AppPreferences
import org.lenny.project.auth.core.preferences.CustomerSetupDefaults
import org.lenny.project.auth.core.preferences.CustomerSetupPreferences
import org.lenny.project.auth.core.preferences.ProviderSetupPreferences
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.data.dto.LoginResponse
import org.lenny.project.auth.data.remote.toDomain
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.AccountStatus
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.ContactVerification
import org.lenny.project.home.data.dto.CategoryResponse
import org.lenny.project.core.db.DistrictDao
import org.lenny.project.core.db.DistrictEntity
import org.lenny.project.language.domain.AppLanguagePreferences
import org.lenny.project.profile.domain.*
import org.lenny.project.providers.data.repository.decodeReviewsPageMetadata
import org.lenny.project.providers.domain.repository.ProviderReviewsPage
import org.lenny.project.setup.data.dto.*
import org.lenny.project.setup.domain.model.*

private fun HttpResponse.checked(): HttpResponse {
    if (status.value !in 200..299) throw ProfileRequestException(status.value)
    return this
}

private suspend fun loadDistricts(
    service: Service,
    districtDao: DistrictDao?
): List<ServiceArea> {
    val cached = districtDao?.getAll()
    if (!cached.isNullOrEmpty()) {
        return cached.map { ServiceArea(it.id, it.name) }
    }
    val list = service.getDistricts().checked().body<List<DistrictResponse>>()
        .map { ServiceArea(it.id, it.name) }
    districtDao?.upsertAll(list.map { DistrictEntity(it.id, it.name) })
    return list
}

internal class CustomerProfileRepositoryImpl(
    private val service: Service,
    private val session: SessionManager,
    private val customerPreferences: CustomerSetupPreferences? = null,
    private val districtDao: DistrictDao? = null
) : CustomerProfileRepository {
    override suspend fun getDistricts(): List<ServiceArea> = loadDistricts(service, districtDao)

    override suspend fun getCompletedBookingsCount(): Result<Int> = try {
        val response = service.getCustomerBookings(page = 0, size = 1, status = "COMPLETED")
        if (!response.status.isSuccess()) {
            throw ProfileRequestException(response.status.value)
        }
        val page = response.body<CustomerBookingsCountPageDto>()
        val count = page.totalItems
            .coerceAtLeast(page.items.size.toLong())
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()
        Result.success(count)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun getReceivedReviewsPage(
        customerId: String,
        page: Int,
        size: Int
    ): Result<ProviderReviewsPage> = try {
        val response = service.getCustomerReviews(customerId, page, size)
        if (!response.status.isSuccess()) {
            throw ProfileRequestException(response.status.value)
        }
        val element = response.body<JsonElement>()
        Result.success(decodeReviewsPageMetadata(element, response.call.request.url, page, preferProviderReviewer = true))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun getProfile(): CustomerProfile {
        val response = service.getCustomerProfile().checked()
        val dto = response.body<CustomerProfileResponse>()
        println(">>> [BACKEND CUSTOMER PROFILE]: accountId=${dto.accountId}, fullName=${dto.fullName}, email=${dto.email}, phone=${dto.phone}, resolvedBytes=${dto.resolvePhotoBytes()?.size}, resolvedUrl=${dto.resolvePhotoUrl()}")

        var bytes = dto.resolvePhotoBytes()
        val photoUrl = dto.resolvePhotoUrl()
        if (bytes == null) {
            try {
                val photoResp = service.downloadProfilePhoto()
                if (photoResp.status.value in 200..299) {
                    bytes = photoResp.body<ByteArray>()
                    println(">>> [DOWNLOADED CUSTOMER PHOTO]: successfully fetched ${bytes.size} bytes from $photoUrl")
                } else {
                    println(">>> [DOWNLOAD CUSTOMER PHOTO ERROR]: status ${photoResp.status.value}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                println(">>> [DOWNLOAD CUSTOMER PHOTO EXCEPTION]: ${e::class.simpleName} - ${e.message}")
            }
        }

        return dto.domain(bytes)
    }

    override suspend fun saveProfile(profile: CustomerProfileUpdate): CustomerProfile {
        println(">>> [BACKEND UPDATE CUSTOMER PROFILE REQUEST]: name='${profile.fullName}', email='${profile.email}', phone='${profile.phone}', locationId='${profile.serviceAreaId}'")
        val response = service.updateCustomerProfile(
            UpdateCustomerProfileRequest(
                fullName = profile.fullName,
                email = profile.email,
                phone = profile.phone,
                preferredLanguage = profile.preferredLanguage,
                serviceAreaId = profile.serviceAreaId,
                dateOfBirth = profile.dateOfBirth,
                gender = profile.gender
            )
        ).checked().body<CustomerProfileResponse>()
        println(">>> [BACKEND UPDATE CUSTOMER PROFILE RESPONSE]: $response")
        check(!response.fullName.isNullOrBlank() && !response.email.isNullOrBlank() &&
            !response.preferredLanguage.isNullOrBlank() && !response.serviceAreaId.isNullOrBlank()) { "Incomplete profile confirmation" }
        val current = session.currentUser.value
        val retainedBytes = response.resolvePhotoBytes() ?: current?.profilePhotoBytes
        val saved = response.domain(retainedBytes)
        session.currentUser.value?.takeIf { it.id == saved.accountId }?.let { current ->
            try {
                session.updateUser(
                    current.copy(
                        fullName = saved.fullName,
                        email = saved.email ?: current.email,
                        phone = saved.phone,
                        profilePhotoUrl = saved.profilePhotoUrl ?: current.profilePhotoUrl,
                        profilePhotoBytes = saved.profilePhotoBytes ?: current.profilePhotoBytes,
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

    private fun CustomerProfileResponse.domain(downloadedBytes: ByteArray? = null): CustomerProfile {
        check(accountId == session.currentUser.value?.id) { "Profile account mismatch" }
        return CustomerProfile(
            accountId = accountId,
            fullName = fullName,
            email = email,
            phone = phone,
            emailVerified = emailVerified,
            phoneVerified = phoneVerified,
            serviceArea = serviceAreaId?.let { ServiceArea(it, serviceAreaName ?: it) },
            preferredLanguage = preferredLanguage,
            dateOfBirth = dateOfBirth,
            gender = gender,
            profilePhotoUrl = resolvePhotoUrl(),
            profilePhotoBytes = downloadedBytes ?: resolvePhotoBytes()
        )
    }
}

internal class ProviderProfileRepositoryImpl(
    private val service: Service,
    private val session: SessionManager,
    private val providerPreferences: ProviderSetupPreferences? = null,
    private val districtDao: DistrictDao? = null
) : ProviderProfileRepository {
    override suspend fun getDistricts(): List<ServiceArea> = loadDistricts(service, districtDao)
    override suspend fun getProfile(): ProviderProfessionalProfile {
        val response = service.getProviderProfile().checked()
        val dto = response.body<ProviderProfileResponse>()
        val profile = dto.domain()
        if (profile.profilePhotoBytes?.isNotEmpty() == true || dto.profilePhotoAvailable == false) {
            return profile
        }

        val backendUrl = response.call.request.url
        val photoPath = profile.profilePhotoUrl?.trim()?.takeIf { path ->
            when {
                path.startsWith("/") && !path.startsWith("//") && '\\' !in path -> true
                path.startsWith("api/") && '\\' !in path -> true
                else -> runCatching { Url(path) }.getOrNull()?.let { url ->
                    url.protocol == backendUrl.protocol && url.host.equals(backendUrl.host, ignoreCase = true) &&
                        url.port == backendUrl.port
                } == true
            }
        }
        val photoBytes = photoPath?.let { downloadPhoto(it) } ?: downloadPhoto()
        check(dto.accountId == session.currentUser.value?.id) { "Profile account mismatch" }
        return if (photoBytes == null) profile else profile.copy(profilePhotoBytes = photoBytes)
    }

    private suspend fun downloadPhoto(path: String? = null): ByteArray? =
        try {
            val photo = if (path == null) service.downloadProfilePhoto() else service.downloadProfilePhoto(path)
            val type = photo.contentType()?.withoutParameters()
            if (photo.status.isSuccess() &&
                (type == null || type.contentType.equals("image", ignoreCase = true) ||
                    type == ContentType.Application.OctetStream)
            ) {
                photo.body<ByteArray>().takeIf { it.isNotEmpty() }
            } else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

    override suspend fun saveProfile(profile: ProviderProfessionalProfile): ProviderProfessionalProfile {
        val accountId = requireNotNull(session.currentUser.value?.id)
        val request = profile.toProfileRequest()
        val response = try {
            service.saveProviderProfile(request, requestTimeoutMillis = 30_000).checked().body<ProviderProfileResponse>()
        } catch (e: Exception) {
            if (e is CancellationException || !e.isProfileSaveTimeout()) throw e
            check(session.currentUser.value?.id == accountId) { "Profile account mismatch" }
            val confirmed = try {
                service.getProviderProfile().checked().body<ProviderProfileResponse>()
            } catch (readError: CancellationException) {
                throw readError
            } catch (_: Exception) {
                throw ProfileSaveUnconfirmedException(e)
            }
            if (confirmed.accountId != accountId || !confirmed.matchesEdits(request)) {
                throw ProfileSaveUnconfirmedException(e)
            }
            confirmed
        }
        check(response.accountId == accountId) { "Profile account mismatch" }
        check(!response.fullName.isNullOrBlank() && !response.email.isNullOrBlank()) { "Incomplete profile confirmation" }
        check(response.matchesPortfolio(request)) { "Incomplete portfolio confirmation" }
        val current = session.currentUser.value
        val retainedBytes = response.resolvePhotoBytes() ?: current?.profilePhotoBytes
        val saved = response.domain(retainedBytes)
        session.currentUser.value?.takeIf { it.id == accountId }?.let { current ->
            try {
                session.updateUser(
                    current.copy(
                        fullName = saved.fullName,
                        email = saved.email,
                        phone = saved.phone,
                        profilePhotoUrl = saved.profilePhotoUrl ?: current.profilePhotoUrl,
                        profilePhotoBytes = saved.profilePhotoBytes ?: current.profilePhotoBytes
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

    override suspend fun uploadPreviousWork(
        title: String,
        description: String,
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): ProviderPreviousWork {
        require(bytes.size in 1..5 * 1024 * 1024)
        require(mimeType in setOf("image/jpeg", "image/png", "image/webp", "image/heic"))
        val dto = service.uploadPreviousWork(title, description, bytes, fileName, mimeType)
            .checked()
            .body<ProviderWorkSampleDto>()
        return dto.toDomain()
    }

    private fun Exception.isProfileSaveTimeout() = when (this) {
        is HttpRequestTimeoutException, is ConnectTimeoutException, is SocketTimeoutException -> true
        is ProfileRequestException -> status == HttpStatusCode.RequestTimeout.value ||
            status == HttpStatusCode.GatewayTimeout.value
        else -> false
    }

    private fun ProviderProfileResponse.matchesEdits(request: ProviderProfileRequest) =
        fullName?.trim() == request.fullName.trim() &&
            serviceArea.trim() == request.serviceArea.trim() &&
            experienceYears == request.experienceYears &&
            skills.toSet() == request.skills.toSet() &&
            pricingSummary.trim() == request.pricingSummary.trim() &&
            professionalDescription.trim() == request.professionalDescription.trim() &&
            matchesPortfolio(request)

    private fun ProviderProfileResponse.matchesPortfolio(request: ProviderProfileRequest): Boolean =
        (request.qualifications == null ||
            qualifications.orEmpty().map { it.toDomain() } == request.qualifications.map { it.toDomain() }) &&
            (request.previousWork == null || previousWork.orEmpty() == request.previousWork)

    private fun ProviderProfileResponse.domain(downloadedBytes: ByteArray? = null): ProviderProfessionalProfile {
        check(accountId == session.currentUser.value?.id) { "Profile account mismatch" }
        return ProviderProfessionalProfile(
            fullName = fullName.orEmpty(),
            email = email.orEmpty(),
            phone = phone,
            experienceYears = experienceYears,
            skills = skills,
            serviceArea = serviceArea,
            pricingSummary = pricingSummary,
            professionalDescription = professionalDescription,
            portfolioSummary = portfolioSummary,
            profilePhotoUrl = resolvePhotoUrl(),
            profilePhotoBytes = downloadedBytes ?: resolvePhotoBytes(),
            qualifications = qualifications?.map { it.toDomain() },
            previousWork = previousWork?.map { it.toDomain() },
            dateOfBirth = dateOfBirth,
            gender = gender
        )
    }
}

@Serializable
private data class CustomerBookingsCountPageDto(
    val items: List<JsonElement> = emptyList(),
    val totalItems: Long = 0
)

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
private data class ProfileVerificationDto(
    val subjectUserId: String,
    val status: String,
    val submittedAt: String? = null,
    val decisionReason: String? = null,
    val decisions: List<ProfileDecisionDto> = emptyList(),
    val submissions: List<ProfileSubmissionDto>
)
@Serializable
private data class ProfileDecisionDto(val decidedAt: String = "", val reason: String = "")
@Serializable
private data class ProfileSubmissionDto(val submittedAt: String, val evidence: List<ProfileEvidenceDto>)
@Serializable
private data class ProfileEvidenceDto(val id: String, val originalFilename: String, val type: String)

internal class ProfileAccountRepositoryImpl(
    private val service: Service,
    private val session: SessionManager,
    private val languagePreferences: AppLanguagePreferences? = null,
    private val appPreferences: AppPreferences? = null,
    private val customerPreferences: CustomerSetupPreferences? = null,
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
        val normalizedType = type.trim()
        val upperType = normalizedType.uppercase()
        if (role == ProfileRole.PROVIDER && upperType in PROVIDER_UPDATABLE_DOCUMENT_TYPES) {
            return updateProviderDocuments(
                listOf(ProviderEvidence(upperType, upperType.lowercase(), fileName, mimeType, bytes))
            )
        }
        val identifier = if (upperType in setOf("NATIONAL_ID", "PASSPORT", "KEBELE_ID", "IDENTITY-FRONT")) {
            "identity-front"
        } else {
            normalizedType.lowercase()
        }
        val response = if (role == ProfileRole.PROVIDER) {
            service.submitProviderVerification(listOf(ProviderEvidence(normalizedType, identifier, fileName, mimeType, bytes)))
        } else {
            service.submitCustomerVerification(VerificationSubmissionRequest(listOf(EvidenceDescriptorRequest(normalizedType, "identity-front"))),
                bytes, fileName, mimeType)
        }
        val result = response.checked().body<ProfileVerificationDto>().domain()
        check(result.evidence.isNotEmpty()) { "Missing evidence confirmation" }
        return result
    }

    override suspend fun updateProviderDocuments(documents: List<ProviderEvidence>): ProfileVerification {
        require(documents.size in 1..10)
        val normalized = documents.mapIndexed { index, doc ->
            val upperType = doc.type.trim().uppercase()
            require(upperType in PROVIDER_UPDATABLE_DOCUMENT_TYPES)
            require(doc.bytes.size in 1..5 * 1024 * 1024)
            require(doc.mimeType in setOf("application/pdf", "image/jpeg", "image/png"))
            val identifier = doc.identifier.trim().ifBlank { "${upperType.lowercase()}-${index + 1}" }
            doc.copy(type = upperType, identifier = identifier)
        }
        val result = service.updateProviderVerificationDocuments(normalized)
            .checked()
            .body<ProfileVerificationDto>()
            .domain()
        check(result.evidence.isNotEmpty()) { "Missing evidence confirmation" }
        return result
    }

    private companion object {
        val PROVIDER_UPDATABLE_DOCUMENT_TYPES = setOf("CV", "CERTIFICATE", "QUALIFICATION")
    }

    override suspend fun downloadEvidence(id: String): ByteArray {
        require(id.matches(Regex("[a-fA-F0-9-]{36}")))
        return service.downloadProfileEvidence(id).checked().body()
    }

    override suspend fun updateProfilePhoto(bytes: ByteArray, fileName: String, mimeType: String): ByteArray {
        require(bytes.size in 1..5 * 1024 * 1024)
        require(mimeType in setOf("image/jpeg", "image/png"))
        service.uploadProfilePhoto(bytes, fileName, mimeType).checked()
        val photoBytes = try {
            val response = service.downloadProfilePhoto()
            if (response.status == HttpStatusCode.OK) response.body<ByteArray>() else bytes
        } catch (_: Exception) {
            bytes
        }
        session.currentUser.value?.let { current ->
            session.updateUser(current.copy(profilePhotoBytes = photoBytes))
        }
        return photoBytes
    }

    override suspend fun getProfilePhoto(): ByteArray? = try {
        val response = service.downloadProfilePhoto()
        if (response.status == HttpStatusCode.OK) response.body<ByteArray>() else null
    } catch (_: Exception) {
        null
    }

    override suspend fun switchMarketplaceMode(mode: AccountRole) {
        require(mode == AccountRole.CUSTOMER || mode == AccountRole.SERVICE_PROVIDER)
        val expected = session.snapshot() ?: error("No authenticated session")
        check(expected.user.canSwitchModes)
        val response = service.switchMarketplaceMode(mode.name).checked().body<LoginResponse>()
        val updated = response.user.toDomain()
        check(updated.id == expected.user.id && updated.status == AccountStatus.ACTIVE)
        check(updated.marketplaceMode == mode || updated.marketplaceMode == null && mode in updated.roles)
        check(response.accessToken.isNotBlank() && response.refreshToken.isNotBlank())
        val tokens = AuthSession(response.tokenType, response.accessToken, response.accessTokenExpiresAt,
            response.refreshToken, response.refreshTokenExpiresAt)
        val current = session.snapshot() ?: error("Session changed during mode switch")
        check(current.revision == expected.revision && current.user.id == expected.user.id)
        check(session.replaceIfCurrent(current, updated.copy(
            fullName = updated.fullName ?: current.user.fullName,
            profilePhotoUrl = updated.profilePhotoUrl ?: current.user.profilePhotoUrl,
            profilePhotoBytes = updated.profilePhotoBytes ?: current.user.profilePhotoBytes
        ), tokens))
        appPreferences?.saveSelectedRole(updated.id, mode)
    }

    override suspend fun deleteAccount() {
        service.deleteMe().checked()
        session.clearSession()
    }

    private fun ProfileVerificationDto.domain(): ProfileVerification {
        check(subjectUserId == session.currentUser.value?.id) { "Verification account mismatch" }
        val allEvidence = submissions
            .sortedByDescending { it.submittedAt }
            .flatMap { it.evidence }
            .distinctBy { it.id }
            .map { ProfileEvidence(it.id, it.originalFilename, it.type) }
        val reason = decisionReason?.takeIf { it.isNotBlank() }
            ?: decisions.maxByOrNull { it.decidedAt }?.reason?.takeIf { it.isNotBlank() }
        val effectiveStatus = if (
            status.trim().uppercase() in setOf("PENDING", "PENDING_REVIEW") &&
            submittedAt.isNullOrBlank() &&
            submissions.isEmpty()
        ) {
            "NOT_SUBMITTED"
        } else {
            status
        }
        return ProfileVerification(effectiveStatus, allEvidence, reason)
    }

    override suspend fun getCategories(): List<ProviderSetupCategory> {
        fun mapCategory(category: CategoryResponse): ProviderSetupCategory = ProviderSetupCategory(
            id = category.id,
            name = category.name.en,
            parentId = category.parentId,
            subcategories = category.subcategories.filter { it.active }.map(::mapCategory)
        )
        return service.getCategories().checked().body<List<CategoryResponse>>()
            .filter { it.active && it.parentId == null }
            .map(::mapCategory)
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
