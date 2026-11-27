package org.lenny.project.home.data.repository

import io.ktor.client.call.body
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import org.lenny.project.auth.core.preferences.ProviderSetupPreferences
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.home.data.dto.CategoryResponse
import org.lenny.project.home.domain.model.ProviderHomeHeader
import org.lenny.project.home.domain.repository.ProviderHomeRepository
import org.lenny.project.setup.data.dto.ProviderProfileResponse

internal class ProviderHomeRepositoryImpl(
    private val session: SessionManager,
    private val preferences: ProviderSetupPreferences,
    private val service: Service
) : ProviderHomeRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeHeader() = combine(
        session.currentUser,
        session.currentUser.map { it?.id }.distinctUntilChanged().flatMapLatest { accountId ->
            flow {
                // Clear the prior account's district before reading the new one.
                emit(accountId to null)
                if (accountId != null) {
                    emitAll(
                        preferences.observeDefaults(accountId)
                            .map { defaults ->
                                accountId to defaults.serviceAreaName?.trim()?.takeIf(String::isNotBlank)
                            }
                            .catch { e ->
                                if (e is CancellationException) throw e
                                emit(accountId to null)
                            }
                    )
                }
            }
        }
    ) { user, (districtAccountId, district) ->
        ProviderHomeHeader(
            fullName = user?.fullName?.trim()?.takeIf(String::isNotBlank),
            district = district.takeIf { user != null && user.id == districtAccountId },
            accountId = user?.id
        )
    }

    override suspend fun getProfileHeader(accountId: String): ProviderHomeHeader {
        check(session.currentUser.value?.id == accountId) { "Provider account changed" }
        val response = service.getProviderProfile()
        check(response.status.isSuccess()) { "Unable to retrieve provider profile" }
        val profile = response.body<ProviderProfileResponse>()
        check(profile.accountId == accountId && session.currentUser.value?.id == accountId) {
            "Provider profile account mismatch"
        }
        val categoryNames = runCatching {
            val catResp = service.getProviderCategories()
            if (catResp.status.isSuccess()) {
                catResp.body<List<CategoryResponse>>()
                    .flatMap { listOf(it.name.en.trim().lowercase(), it.name.am.trim().lowercase()) }
                    .filter { it.isNotEmpty() }
                    .toSet()
            } else emptySet()
        }.getOrDefault(emptySet())
        return ProviderHomeHeader(
            fullName = profile.fullName?.trim()?.takeIf(String::isNotBlank),
            district = profile.serviceArea.trim().takeIf(String::isNotBlank),
            accountId = accountId,
            serviceCategoryNames = categoryNames
        )
    }
}
