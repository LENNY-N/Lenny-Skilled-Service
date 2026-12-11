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
import kotlinx.coroutines.CancellationException
import kotlin.time.Duration.Companion.hours
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import org.lenny.project.home.ProviderReview
import org.lenny.project.providers.domain.model.ProviderMainCategory
import org.lenny.project.providers.domain.model.ProviderSubcategory
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.home.Provider
import org.lenny.project.providers.data.dto.PageResponseProviderReviewResponse
import org.lenny.project.providers.data.dto.PageResponsePublicProviderResponse
import org.lenny.project.providers.data.dto.ProviderReviewResponse
import org.lenny.project.providers.data.dto.PublicProviderResponse
import org.lenny.project.providers.domain.repository.ProviderNotFoundException
import org.lenny.project.providers.domain.repository.ProviderReviewsPage
import org.lenny.project.providers.domain.repository.ProvidersRepository
import org.lenny.project.utils.formatIsoDateForDisplay
import org.lenny.project.utils.parseIsoTimestampOrNull

internal class ProvidersRepositoryImpl(
    private val service: Service
) : ProvidersRepository {

    override suspend fun searchProviders(
        categoryId: String?,
        serviceArea: String?,
        available: Boolean?,
        minRating: Double?,
        minExperience: Int?,
        budgetMax: Double?,
        sort: String?,
        page: Int,
        size: Int
    ): Result<List<Provider>> = runCatching {
        val response = service.searchProviders(
            categoryId = categoryId,
            serviceArea = serviceArea,
            available = available,
            minRating = minRating,
            minExperience = minExperience,
            budgetMax = budgetMax,
            sort = sort,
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
            if (response.status.value == 404 || response.status.value == 410) {
                throw ProviderNotFoundException(providerId)
            }
            throw IllegalStateException("Failed to get provider details: ${response.status}")
        }
        val publicProvider = response.body<PublicProviderResponse>()
        publicProvider.toDomain(response.call.request.url)
    }

    override suspend fun getProviderReviews(
        providerId: String,
        page: Int,
        size: Int
    ): Result<List<ProviderReview>> = getProviderReviewsPage(providerId, page, size).map { it.items }

    override suspend fun getProviderReviewsPage(
        providerId: String,
        page: Int,
        size: Int
    ): Result<ProviderReviewsPage> = try {
        val response = service.getProviderReviews(providerId, page, size)
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Failed to get provider reviews: ${response.status}")
        }
        val element = response.body<JsonElement>()
        Result.success(decodeReviewsPageMetadata(element, response.call.request.url, page))
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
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
        val flatSubcategories = categories.asSequence()
            .filter { it.active && !it.parentId.isNullOrBlank() }
            .map {
                ProviderSubcategory(
                    id = it.id,
                    parentId = it.parentId!!.trim(),
                    englishName = it.name.en.trim(),
                    amharicName = it.name.am.trim()
                )
            }
        val nestedSubcategories = categories.asSequence()
            .filter { it.active }
            .flatMap { parent ->
                parent.subcategories.asSequence()
                    .filter { it.active }
                    .map { child ->
                        ProviderSubcategory(
                            id = child.id,
                            parentId = child.parentId?.trim()?.ifBlank { null } ?: parent.id,
                            englishName = child.name.en.trim(),
                            amharicName = child.name.am.trim()
                        )
                    }
            }
        val subcategories = (flatSubcategories + nestedSubcategories)
            .distinctBy { it.id to it.parentId }
            .toList()
        val mainCategory = mainCategories.firstOrNull { it.id == categoryId } ?: mainCategories.firstOrNull()

        val photoUrl = publicPhotoUrl(base, profilePhotoUrl)
        val protectedPhotoPath = protectedPhotoPath(base, photoUrl)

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
            completedJobs = reliability.completedBookings.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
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
                val resolvedUrl = publicPhotoUrl(base, sample.imageUrl)
                sample.toDomain().copy(
                    imageUrl = resolvedUrl,
                    protectedPhotoPath = protectedPhotoPath(base, resolvedUrl)
                )
            },
            mainCategories = mainCategories,
            subcategories = subcategories,
            gender = gender?.let { raw ->
                org.lenny.project.setup.components.Gender.entries.firstOrNull {
                    it.name.equals(raw.trim(), ignoreCase = true)
                }
            }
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

internal fun protectedPhotoPath(base: Url, urlString: String?): String? =
    urlString?.let(::Url)?.takeIf {
        it.host.equals(base.host, ignoreCase = true) && it.protocol == base.protocol && it.port == base.port
    }?.fullPath

private val reviewJson = Json { ignoreUnknownKeys = true }

internal fun decodeReviewsPage(element: JsonElement, base: Url): List<ProviderReview> =
    decodeReviewsPageMetadata(element, base).items

internal fun decodeReviewsPageMetadata(
    element: JsonElement,
    base: Url,
    requestedPage: Int = 0
): ProviderReviewsPage {
    return if (element is JsonArray) {
        val items = reviewJson.decodeFromJsonElement<List<ProviderReviewResponse>>(element)
            .mapIndexed { index, dto -> dto.toDomain(index, base) }
        ProviderReviewsPage(
            items = items,
            page = requestedPage,
            totalItems = items.size.toLong(),
            hasNext = false
        )
    } else {
        val pageResponse = reviewJson.decodeFromJsonElement<PageResponseProviderReviewResponse>(element)
        val items = pageResponse.items.mapIndexed { index, dto -> dto.toDomain(index, base) }
        ProviderReviewsPage(
            items = items,
            page = pageResponse.page,
            totalItems = pageResponse.totalItems.coerceAtLeast(items.size.toLong()),
            hasNext = pageResponse.hasNext
        )
    }
}

internal fun ProviderReviewResponse.toDomain(index: Int, base: Url): ProviderReview {
    val authorInfo = reviewer ?: customer ?: author
    val resolvedName = listOf(
        authorInfo?.fullName,
        authorInfo?.fullNameSnake,
        authorInfo?.displayName,
        authorInfo?.displayNameSnake,
        authorInfo?.name,
        reviewerName,
        reviewerNameSnake,
        reviewerFullName,
        reviewerFullNameSnake,
        customerName,
        customerNameSnake,
        customerFullName,
        customerFullNameSnake,
        authorName,
        authorNameSnake,
        fullName,
        fullNameSnake,
        displayName,
        displayNameSnake,
        name,
        reviewerLabel,
        reviewerLabelSnake
    ).firstNotNullOfOrNull { it?.trim()?.takeIf { value -> value.isNotEmpty() } }.orEmpty()

    val rawPhotoUrl = listOf(
        customerPhotoUrl,
        customerPhotoUrlSnake,
        customerProfilePhotoUrl,
        customerProfilePhotoUrlSnake,
        reviewerPhotoUrl,
        reviewerPhotoUrlSnake,
        reviewerProfilePhotoUrl,
        reviewerProfilePhotoUrlSnake,
        profilePhotoUrl,
        profilePhotoUrlSnake,
        photoUrl,
        photoUrlSnake,
        avatarUrl,
        avatarUrlSnake,
        authorInfo?.profilePhotoUrl,
        authorInfo?.profilePhotoUrlSnake,
        authorInfo?.photoUrl,
        authorInfo?.photoUrlSnake,
        authorInfo?.avatarUrl,
        authorInfo?.avatarUrlSnake
    ).firstNotNullOfOrNull { it?.trim()?.takeIf { value -> value.isNotEmpty() } }

    val photoUrl = publicPhotoUrl(base, rawPhotoUrl)
    val protectedPhotoPath = photoUrl?.let(::Url)?.takeIf {
        it.host.equals(base.host, ignoreCase = true) && it.protocol == base.protocol && it.port == base.port
    }?.fullPath

    val rawCreatedAt = createdAt ?: createdAtSnake
    val formattedDate = rawCreatedAt?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
        val isoDate = parseIsoTimestampOrNull(raw)
            ?.let { (it + 3.hours).toString().substring(0, 10) }
            ?: if (raw.length >= 10 && raw[4] == '-' && raw[7] == '-') raw.substring(0, 10) else raw
        formatIsoDateForDisplay(isoDate) ?: isoDate
    }.orEmpty()

    return ProviderReview(
        id = id.ifBlank { "review-$index" },
        reviewerName = resolvedName,
        rating = rating.coerceIn(0, 5).toFloat(),
        comment = comment?.trim().orEmpty(),
        date = formattedDate,
        reviewerPhotoUrl = photoUrl,
        reviewerPhotoPath = protectedPhotoPath,
        reviewerAccountId = customerId?.trim()?.takeIf { it.isNotEmpty() }
    )
}
