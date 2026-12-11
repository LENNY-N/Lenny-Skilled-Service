package org.lenny.project.providers.domain.repository

import org.lenny.project.home.Provider

class ProviderNotFoundException(val providerId: String) :
    IllegalStateException("Provider not found: $providerId")

data class ProviderReviewsPage(
    val items: List<org.lenny.project.home.ProviderReview> = emptyList(),
    val page: Int = 0,
    val totalItems: Long = items.size.toLong(),
    val hasNext: Boolean = false
)

interface ProvidersRepository {
    suspend fun searchProviders(
        categoryId: String? = null,
        serviceArea: String? = null,
        available: Boolean? = null,
        minRating: Double? = null,
        minExperience: Int? = null,
        budgetMax: Double? = null,
        sort: String? = null,
        page: Int = 0,
        size: Int = 20
    ): Result<List<Provider>>

    suspend fun getProvider(providerId: String): Result<Provider>

    suspend fun getProviderReviews(
        providerId: String,
        page: Int = 0,
        size: Int = 20
    ): Result<List<org.lenny.project.home.ProviderReview>> = Result.success(emptyList())

    suspend fun getProviderReviewsPage(
        providerId: String,
        page: Int = 0,
        size: Int = 20
    ): Result<ProviderReviewsPage> = getProviderReviews(providerId, page, size).map { items ->
        ProviderReviewsPage(items = items, page = page, totalItems = items.size.toLong(), hasNext = false)
    }

    suspend fun getProfilePhoto(path: String): ByteArray = throw UnsupportedOperationException()
}
