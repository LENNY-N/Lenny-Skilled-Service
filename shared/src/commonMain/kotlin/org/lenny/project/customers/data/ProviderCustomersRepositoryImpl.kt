package org.lenny.project.customers.data

import io.ktor.client.call.body
import io.ktor.http.isSuccess
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.customers.domain.*
import org.lenny.project.jobs.domain.model.MarketplaceApiException

internal class ProviderCustomersRepositoryImpl(private val service: Service) : ProviderCustomersRepository {
    override suspend fun getProfile(target: CustomerProfileTarget): CustomerProfile {
        val response = service.getProviderCustomer(target.requestId, target.invitationId)
        if (!response.status.isSuccess()) throw MarketplaceApiException(response.status.value)
        val dto = response.body<ProviderCustomerProfileDto>()
        return CustomerProfile(
            id = dto.customerId, fullName = dto.fullName.trim(), generalArea = dto.generalArea.trim(),
            districtName = dto.district?.name, districtNameAm = dto.district?.nameAm, city = dto.district?.city,
            hasPhoto = !dto.profilePhotoUrl.isNullOrBlank(),
            averageRating = dto.averageRating?.takeIf { it.isFinite() && it in 0.0..5.0 },
            reviewCount = dto.reviewCount.coerceAtLeast(0)
        )
    }

    override suspend fun getPhoto(target: CustomerProfileTarget): ByteArray {
        val response = service.getProviderCustomerPhoto(target.requestId, target.invitationId)
        if (!response.status.isSuccess()) throw MarketplaceApiException(response.status.value)
        return response.body<ByteArray>().also { check(it.isNotEmpty()) { "Customer photo is empty" } }
    }
}
