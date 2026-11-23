package org.lenny.project.providers.data.repository

import io.ktor.client.call.body
import io.ktor.http.isSuccess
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
        pageResponse.items.map { it.toDomain() }
    }

    override suspend fun getProvider(providerId: String): Result<Provider> = runCatching {
        val response = service.getPublicProviderDetails(providerId)
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Failed to get provider details: ${response.status}")
        }
        val publicProvider = response.body<PublicProviderResponse>()
        publicProvider.toDomain()
    }

    private fun PublicProviderResponse.toDomain(): Provider {
        val parsedRate = Regex("""\d+""").find(pricingSummary)?.value?.toIntOrNull() ?: 800
        val displayName = professionalDescription.lines().firstOrNull()?.take(40)?.trim()
            ?.takeIf { it.isNotBlank() } ?: "Verified Professional"

        return Provider(
            id = providerId,
            name = displayName,
            trade = categories.firstOrNull()?.name?.en?.trim() ?: "Service Professional",
            rating = averageRating?.toFloat() ?: 5.0f,
            reviewCount = ratingCount.toInt(),
            distanceKm = 2.5f,
            area = serviceArea,
            serviceAreas = listOf(serviceArea),
            hourlyRate = parsedRate,
            isVerified = verificationApproved,
            isAvailable = available,
            tags = skills,
            bio = professionalDescription,
            completedJobs = (ratingCount * 2).toInt(),
            responseTime = "< 1 hour",
            experienceYears = experienceYears,
            availableTomorrow = availability.isNotEmpty(),
            availableThisWeekend = availability.any { it.dayOfWeek in listOf("SATURDAY", "SUNDAY") },
            flexibleAvailability = available
        )
    }
}
