package org.lenny.project.customers.data

import io.ktor.client.call.body
import io.ktor.http.Url
import io.ktor.http.fullPath
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonElement
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.customers.domain.*
import org.lenny.project.home.ProviderReview
import org.lenny.project.jobs.domain.model.MarketplaceApiException
import org.lenny.project.providers.data.repository.decodeReviewsPage
import org.lenny.project.providers.data.repository.publicPhotoUrl
import org.lenny.project.providers.data.repository.toDomain
import kotlin.math.roundToInt

internal class ProviderCustomersRepositoryImpl(private val service: Service) : ProviderCustomersRepository {
    override suspend fun getProfile(target: CustomerProfileTarget): CustomerProfile {
        val response = service.getProviderCustomer(target.requestId, target.invitationId)
        if (!response.status.isSuccess()) throw MarketplaceApiException(response.status.value)
        val dto = response.body<ProviderCustomerProfileDto>()
        val requestUrl = response.call.request.url
        val resolvedUrl = publicPhotoUrl(requestUrl, dto.resolvedPhotoUrl)
        val reviews = dto.reviews.mapIndexed { index, review ->
            review.toDomain(index, requestUrl, preferProviderReviewer = true)
        }
        val parsedCounts = dto.ratingCounts.entries
            .mapNotNull { (key, value) -> key.toIntOrNull()?.takeIf { it in 1..5 }?.to(value.coerceAtLeast(0)) }
            .toMap()
        val ratingCounts = when {
            parsedCounts.isNotEmpty() -> (1..5).associateWith { parsedCounts[it] ?: 0 }
            reviews.isNotEmpty() -> (1..5).associateWith { star -> reviews.count { it.rating.roundToInt() == star } }
            else -> (1..5).associateWith { 0 }
        }
        return CustomerProfile(
            id = dto.customerId, fullName = dto.fullName.trim(), generalArea = dto.generalArea.trim(),
            districtName = dto.district?.name, districtNameAm = dto.district?.nameAm, city = dto.district?.city,
            hasPhoto = dto.resolvedPhotoUrl != null,
            profilePhotoUrl = resolvedUrl,
            averageRating = dto.averageRating?.takeIf { it.isFinite() && it in 0.0..5.0 },
            reviewCount = dto.reviewCount.coerceAtLeast(0),
            reviews = reviews,
            ratingCounts = ratingCounts
        )
    }

    override suspend fun getPhoto(target: CustomerProfileTarget): ByteArray {
        val direct = runCatching {
            service.getProviderCustomerPhoto(target.requestId, target.invitationId)
        }.getOrNull()
        if (direct != null && direct.status.isSuccess()) {
            val bytes = direct.body<ByteArray>()
            if (bytes.isNotEmpty()) return bytes
        }
        val profileResp = service.getProviderCustomer(target.requestId, target.invitationId)
        if (!profileResp.status.isSuccess()) throw MarketplaceApiException(profileResp.status.value)
        val dto = profileResp.body<ProviderCustomerProfileDto>()
        val rawPath = dto.resolvedPhotoUrl ?: error("Customer photo is empty")
        val path = if (rawPath.contains("://")) Url(rawPath).fullPath else rawPath
        val downloaded = service.downloadProfilePhoto(path)
        if (!downloaded.status.isSuccess()) throw MarketplaceApiException(downloaded.status.value)
        return downloaded.body<ByteArray>().also { check(it.isNotEmpty()) { "Customer photo is empty" } }
    }

    override suspend fun getReviews(
        customerId: String,
        page: Int,
        size: Int
    ): Result<List<ProviderReview>> = try {
        val response = service.getCustomerReviews(customerId, page, size)
        if (!response.status.isSuccess()) throw MarketplaceApiException(response.status.value)
        val element = response.body<JsonElement>()
        Result.success(decodeReviewsPage(element, response.call.request.url, preferProviderReviewer = true))
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }
}
