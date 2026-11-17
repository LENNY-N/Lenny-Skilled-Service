package org.lenny.project.home.data.repository

import io.ktor.client.call.body
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import org.lenny.project.auth.core.preferences.CustomerSetupPreferences
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.home.data.dto.CategoryResponse
import org.lenny.project.home.domain.model.CustomerHomeHeader
import org.lenny.project.home.domain.model.HomeCategory
import org.lenny.project.home.domain.repository.CustomerHomeRepository
import org.lenny.project.setup.data.repository.CustomerSetupRepository

internal class CustomerHomeRepositoryImpl(
    private val service: Service,
    private val setupRepository: CustomerSetupRepository,
    private val preferences: CustomerSetupPreferences,
    private val sessionManager: SessionManager
) : CustomerHomeRepository {
    override suspend fun getSavedHeader(): CustomerHomeHeader {
        val user = requireNotNull(sessionManager.currentUser.value)
        val defaults = preferences.getDefaults(user.id)
        return CustomerHomeHeader(
            fullName = user.fullName,
            language = defaults.preferredLanguage?.trim()?.takeIf(String::isNotBlank) ?: "en",
            location = defaults.serviceArea?.name
        )
    }

    override suspend fun getProfileHeader(): CustomerHomeHeader {
        val user = requireNotNull(sessionManager.currentUser.value)
        val profile = setupRepository.getProfile()
        check(profile.accountId == user.id) { "Customer profile account mismatch" }
        return CustomerHomeHeader(fullName = profile.fullName, location = profile.serviceArea?.name)
    }

    override suspend fun getCategories(): List<HomeCategory> {
        val user = requireNotNull(sessionManager.currentUser.value)
        val language = try {
            preferences.getDefaults(user.id).preferredLanguage?.trim()?.lowercase()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        val response = service.getCategories()
        check(response.status.isSuccess()) { "Unable to retrieve service categories" }
        return response.body<List<CategoryResponse>>()
            .filter { it.active && it.parentId == null }
            .map { category ->
                val englishName = category.name.en.trim()
                val translatedName = if (language == "am") category.name.am.trim() else englishName
                HomeCategory(
                    id = category.id,
                    name = translatedName.ifBlank { englishName },
                    englishName = englishName
                )
            }
    }
}
