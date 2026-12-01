package org.lenny.project.home.domain.repository

import org.lenny.project.home.domain.model.HomeCategory

const val MIN_SUGGESTION_DESCRIPTION_LENGTH = 10
const val MAX_SUGGESTION_DESCRIPTION_LENGTH = 4000

sealed interface CategorySuggestionResult {
    data class Success(val category: HomeCategory) : CategorySuggestionResult
    data object Unavailable : CategorySuggestionResult
    data object NoSuggestion : CategorySuggestionResult
    data object Failure : CategorySuggestionResult
}

fun interface CategorySuggestionRepository {
    suspend fun suggest(description: String): CategorySuggestionResult
}
