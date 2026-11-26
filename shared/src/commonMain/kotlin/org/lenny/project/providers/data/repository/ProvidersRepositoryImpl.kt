package org.lenny.project.providers.data.repository

import io.ktor.client.call.body
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.encodedPath
import io.ktor.http.contentType
import io.ktor.http.fullPath
import io.ktor.http.isSuccess
import io.ktor.http.takeFrom
import org.lenny.project.providers.domain.model.ProviderMainCategory
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.home.Provider
import org.lenny.project.providers.data.dto.PageResponsePublicProviderResponse
import org.lenny.project.providers.data.dto.PublicProviderResponse
import org.lenny.project.providers.domain.repository.ProvidersRepository

internal class ProvidersRepositoryImpl(
    private val service: Service
) : ProvidersRepository {

    override suspend fun searchProviders(
        categoryId: String?,
        serviceArea: String?,
        available: Boolean?,
        minRating: Double?,
        minExperience: Int?,
        page: Int,
        size: Int
    ): Result<List<Provider>> = runCatching {
        val response = service.searchProviders(
            categoryId = categoryId,
            serviceArea = serviceArea,
            available = available,
            minRating = minRating,
            minExperience = minExperience,
            page = page,
            size = size
        )
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Failed to search providers: ${response.status}")
        }
        val pageResponse = response.body<PageResponsePublicProviderResponse>()
        pageResponse.items.map { it.toDomain(response.call.request.url, categoryId) }
    }

    override suspend fun getProvider(providerId: String): Result<Provider> = runCatching {
        val response = service.getPublicProviderDetails(providerId)
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Failed to get provider details: ${response.status}")
        }
        val publicProvider = response.body<PublicProviderResponse>()
        publicProvider.toDomain(response.call.request.url)
    }

    override suspend fun getProfilePhoto(path: String): ByteArray {
        require(path.startsWith('/') && !path.startsWith("//") && '\\' !in path)
        require(':' !in path.removePrefix("/").substringBefore('/').substringBefore('?'))
        val response = service.downloadProfilePhoto(path)
        check(response.status.isSuccess()) { "Provider photo is unavailable" }
        val type = response.contentType()
        check(type?.contentType == "image" || type?.withoutParameters()?.toString() == "application/octet-stream") {
            "Provider photo response is not an image"
        }
        return response.body()
    }

    private fun PublicProviderResponse.toDomain(base: Url, categoryId: String? = null): Provider {
        val parsedRate = Regex("""\d[\d,]*(?:\.\d+)?""").find(pricingSummary)?.value?.replace(",", "")?.toDoubleOrNull()?.toInt() ?: -1
        val publicName = listOf(name, fullName, displayName)
            .firstNotNullOfOrNull { it?.trim()?.ifBlank { null } }.orEmpty()
        val mainCategories = categories.asSequence().filter { it.active && it.parentId == null }.map {
            ProviderMainCategory(it.id, it.name.en.trim(), it.name.am.trim())
        }.toList()
        val mainCategory = mainCategories.firstOrNull { it.id == categoryId } ?: mainCategories.firstOrNull()

        val photoUrl = publicPhotoUrl(base, profilePhotoUrl)
        val photo = photoUrl?.let(::Url)
        val protectedPhotoPath = photo?.takeIf {
            it.host.equals(base.host, ignoreCase = true) && it.protocol == base.protocol && it.port == base.port
        }?.fullPath

        return Provider(
            id = providerId,
            name = publicName.ifEmpty { "Provider" },
            hasPublicName = publicName.isNotEmpty(),
            trade = mainCategory?.englishName.orEmpty(),
            rating = averageRating?.toFloat() ?: 0f,
            reviewCount = ratingCount.toInt(),
            distanceKm = Float.NaN,
            area = serviceArea,
            serviceAreas = serviceArea.split(",").map(String::trim).filter(String::isNotBlank),
            hourlyRate = parsedRate,
            isVerified = verificationApproved,
            isAvailable = available,
            tags = skills,
            bio = professionalDescription,
            completedJobs = 0,
            responseTime = "< 1 hour",
            experienceYears = experienceYears,
            availableTomorrow = available && availability.any { it.dayOfWeek == org.lenny.project.providers.addisWeekday(1) },
            availableThisWeekend = availability.any { it.dayOfWeek in listOf("SATURDAY", "SUNDAY") },
            flexibleAvailability = available,
            bookingHours = availability.map {
                org.lenny.project.jobs.domain.model.ProviderBookingHours(it.dayOfWeek, it.startTime, it.endTime)
            },
            profilePhotoUrl = photoUrl,
            profilePhotoPath = protectedPhotoPath,
            publicDistrict = listOf(districtName, locationName)
                .firstNotNullOfOrNull { it?.trim()?.ifBlank { null } },
            portfolioSummary = portfolioSummary?.trim()?.ifBlank { null },
            qualifications = qualifications.orEmpty().map { it.toDomain() },
            previousWork = previousWork.orEmpty().map { sample ->
                sample.toDomain().copy(imageUrl = publicPhotoUrl(base, sample.imageUrl))
            },
            mainCategories = mainCategories
        )
    }
}

internal fun publicPhotoUrl(base: Url, path: String?): String? {
    val source = path?.trim()?.ifBlank { null } ?: return null
    return runCatching {
        val url = if (source.contains("://")) Url(source) else URLBuilder().apply {
            protocol = base.protocol
            host = base.host
            port = base.port
            encodedPath = "/"
            takeFrom(source)
        }.build()
        url.takeIf {
            it.host.isNotBlank() && it.protocol in setOf(URLProtocol.HTTP, URLProtocol.HTTPS)
        }?.toString()
    }.getOrNull()
}
