package org.lenny.project.providers.domain.repository

import org.lenny.project.home.Provider

class ProviderNotFoundException(val providerId: String) :
    IllegalStateException("Provider not found: $providerId")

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

    suspend fun getProfilePhoto(path: String): ByteArray = throw UnsupportedOperationException()
}
