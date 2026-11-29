package org.lenny.project.home.data.repository

import io.ktor.client.call.body
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.preferences.CustomerSetupPreferences
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.core.db.CategoryDao
import org.lenny.project.core.db.CategoryEntity
import org.lenny.project.home.data.dto.CategoryResponse
import org.lenny.project.home.domain.model.CustomerHomeHeader
import org.lenny.project.home.domain.model.HomeCategory
import org.lenny.project.home.domain.repository.CustomerHomeRepository
import org.lenny.project.language.domain.AppLanguage
import org.lenny.project.language.domain.AppLanguageRepository
import org.lenny.project.setup.data.repository.CustomerSetupRepository

internal class CustomerHomeRepositoryImpl(
    private val service: Service,
    private val setupRepository: CustomerSetupRepository,
    private val preferences: CustomerSetupPreferences,
    private val sessionManager: SessionManager,
    private val categoryDao: CategoryDao? = null,
    private val appLanguageRepository: AppLanguageRepository? = null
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

    override fun observeCategories(): Flow<List<HomeCategory>> {
        val dao = categoryDao ?: return flow { emit(getCategories()) }
        val langRepo = appLanguageRepository
        if (langRepo != null) {
            return combine(dao.observeAll(), langRepo.state) { entities, langState ->
                val isAmharic = langState.language == AppLanguage.AMHARIC
                entities.map { category ->
                    val englishName = category.nameEn.trim()
                    val translatedName = if (isAmharic) category.nameAm.trim() else englishName
                    HomeCategory(
                        id = category.id,
                        name = translatedName.ifBlank { englishName },
                        englishName = englishName,
                        amharicName = category.nameAm.trim()
                    )
                }
            }
        }
        return dao.observeAll().map { entities ->
            val user = sessionManager.currentUser.value
            val language = user?.id?.let {
                try {
                    preferences.getDefaults(it).preferredLanguage?.trim()?.lowercase()
                } catch (_: Exception) {
                    null
                }
            }
            entities.map { category ->
                val englishName = category.nameEn.trim()
                val translatedName = if (language == "am") category.nameAm.trim() else englishName
                HomeCategory(
                    id = category.id,
                    name = translatedName.ifBlank { englishName },
                    englishName = englishName,
                    amharicName = category.nameAm.trim()
                )
            }
        }
    }

    override suspend fun getCategories(): List<HomeCategory> {
        val user = sessionManager.currentUser.value
        val language = appLanguageRepository?.state?.value?.language?.code ?: user?.id?.let {
            try {
                preferences.getDefaults(it).preferredLanguage?.trim()?.lowercase()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }

        val cached = categoryDao?.getAll()
        if (!cached.isNullOrEmpty()) {
            CoroutineScope(Dispatchers.Default).launch {
                try {
                    val response = service.getCategories()
                    if (response.status.isSuccess()) {
                        val list = response.body<List<CategoryResponse>>()
                            .filter { it.active && it.parentId == null }
                        val entities = list.map { CategoryEntity(id = it.id, nameEn = it.name.en.trim(), nameAm = it.name.am.trim()) }
                        categoryDao.upsertAll(entities)
                    }
                } catch (_: Exception) {}
            }
            return cached.map { category ->
                val englishName = category.nameEn.trim()
                val translatedName = if (language == "am") category.nameAm.trim() else englishName
                HomeCategory(
                    id = category.id,
                    name = translatedName.ifBlank { englishName },
                    englishName = englishName,
                    amharicName = category.nameAm.trim()
                )
            }
        }

        val response = service.getCategories()
        check(response.status.isSuccess()) { "Unable to retrieve service categories" }
        val list = response.body<List<CategoryResponse>>()
            .filter { it.active && it.parentId == null }

        val entities = list.map { CategoryEntity(id = it.id, nameEn = it.name.en.trim(), nameAm = it.name.am.trim()) }
        categoryDao?.upsertAll(entities)

        return list.map { category ->
            val englishName = category.name.en.trim()
            val translatedName = if (language == "am") category.name.am.trim() else englishName
            HomeCategory(
                id = category.id,
                name = translatedName.ifBlank { englishName },
                englishName = englishName,
                amharicName = category.name.am.trim()
            )
        }
    }
}
