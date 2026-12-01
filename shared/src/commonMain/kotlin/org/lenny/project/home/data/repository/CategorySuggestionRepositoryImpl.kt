package org.lenny.project.home.data.repository

import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.TimeSource
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.core.db.CategoryDao
import org.lenny.project.core.db.CategoryEntity
import org.lenny.project.home.data.dto.CategoryResponse
import org.lenny.project.home.data.dto.CategorySuggestionRequest
import org.lenny.project.home.data.dto.CategorySuggestionResponse
import org.lenny.project.home.domain.model.HomeCategory
import org.lenny.project.home.domain.repository.CategorySuggestionRepository
import org.lenny.project.home.domain.repository.CategorySuggestionResult
import org.lenny.project.home.domain.repository.MAX_SUGGESTION_DESCRIPTION_LENGTH
import org.lenny.project.home.domain.repository.MIN_SUGGESTION_DESCRIPTION_LENGTH
import org.lenny.project.language.domain.AppLanguage
import org.lenny.project.language.domain.AppLanguageRepository

internal class CategorySuggestionRepositoryImpl(
    private val service: Service,
    private val languageRepository: AppLanguageRepository,
    private val categoryDao: CategoryDao? = null,
    private val log: (String) -> Unit = { println(it) }
) : CategorySuggestionRepository {
    override suspend fun suggest(description: String): CategorySuggestionResult {
        val input = description.trim()
        val started = TimeSource.Monotonic.markNow()
        var phase = "validate_input"
        fun diagnostic(detail: String) {
            log("LennyCategorySuggestion: phase=$phase elapsedMs=${started.elapsedNow().inWholeMilliseconds} $detail")
        }
        if (input.length !in MIN_SUGGESTION_DESCRIPTION_LENGTH..MAX_SUGGESTION_DESCRIPTION_LENGTH) {
            diagnostic("result=invalid_description_length")
            return CategorySuggestionResult.Failure
        }
        return try {
            phase = "suggest_request"
            diagnostic("event=start")
            val response = service.suggestCategory(CategorySuggestionRequest(input))
            diagnostic(response.diagnosticSummary())
            if (!response.status.isSuccess()) {
                val code = response.diagnosticErrorCode()
                diagnostic("result=http_failure code=$code")
                return if (code == "AI_SUGGESTION_UNAVAILABLE") {
                    CategorySuggestionResult.Unavailable
                } else CategorySuggestionResult.Failure
            }
            phase = "decode_suggestion"
            val suggestion = response.body<CategorySuggestionResponse>()
            when (suggestion.status) {
                "no_suggestion" -> {
                    diagnostic("result=no_suggestion")
                    return CategorySuggestionResult.NoSuggestion
                }
                "suggested" -> if (suggestion.suggestedCategoryId.isNullOrBlank()) {
                    diagnostic("result=missing_category_id")
                    return CategorySuggestionResult.Failure
                }
                else -> {
                    diagnostic("result=unknown_status")
                    return CategorySuggestionResult.Failure
                }
            }
            // Verify against the current active catalogue, rather than trusting cached IDs.
            phase = "categories_request"
            val categoriesResponse = service.getCategories()
            diagnostic(categoriesResponse.diagnosticSummary())
            if (!categoriesResponse.status.isSuccess()) {
                diagnostic("result=http_failure code=${categoriesResponse.diagnosticErrorCode()}")
                return CategorySuggestionResult.Failure
            }
            phase = "decode_categories"
            val catalogue = categoriesResponse.body<List<CategoryResponse>>()
            val categories = catalogue.filter { it.active && it.parentId == null }
            phase = "validate_category"
            val category = categories.firstOrNull { it.id == suggestion.suggestedCategoryId }
            if (category == null) {
                fun List<CategoryResponse>.findSuggested(): CategoryResponse? {
                    for (entry in this) {
                        if (entry.id == suggestion.suggestedCategoryId) return entry
                        entry.subcategories.findSuggested()?.let { return it }
                    }
                    return null
                }
                val match = catalogue.findSuggested()
                val reason = when {
                    match == null -> "unknown_category"
                    !match.active -> "inactive_category"
                    else -> "subcategory_not_supported"
                }
                diagnostic("result=$reason activeRootCount=${categories.size}")
                return CategorySuggestionResult.Failure
            }
            val englishName = category.name.en.trim()
            val amharicName = category.name.am.trim()
            val name = if (languageRepository.state.value.language == AppLanguage.AMHARIC) {
                amharicName.ifBlank { englishName }
            } else englishName
            if (name.isBlank()) {
                diagnostic("result=blank_category_name")
                return CategorySuggestionResult.Failure
            }
            // Service Details observes this catalogue; publish fresh IDs before navigating.
            phase = "cache_categories"
            categoryDao?.upsertAll(categories.map {
                CategoryEntity(id = it.id, nameEn = it.name.en.trim(), nameAm = it.name.am.trim())
            })
            diagnostic("result=success")
            CategorySuggestionResult.Success(HomeCategory(id = category.id, name = name, englishName = englishName, amharicName = amharicName))
        } catch (error: CancellationException) {
            diagnostic("result=cancelled exception=${error::class.simpleName}")
            throw error
        } catch (error: Exception) {
            diagnostic("result=exception exception=${error::class.simpleName} cause=${error.cause?.let { it::class.simpleName }}")
            CategorySuggestionResult.Failure
        }
    }
}

private fun HttpResponse.diagnosticSummary(): String =
    "status=${status.value} host=${call.request.url.host} path=${call.request.url.encodedPath} contentType=${headers[HttpHeaders.ContentType]?.substringBefore(';')}"

// Only log a machine-readable error code, never raw response bodies or exception messages.
private suspend fun HttpResponse.diagnosticErrorCode(): String = try {
    val body = Json.parseToJsonElement(bodyAsText()) as? JsonObject
    sequenceOf("code", "errorCode", "error").mapNotNull { key ->
        (body?.get(key) as? JsonPrimitive)?.content
    }.firstOrNull { it.matches(Regex("[A-Z][A-Z0-9_]{1,79}")) } ?: "unavailable"
} catch (error: CancellationException) {
    throw error
} catch (_: Exception) {
    "unavailable"
}
