package org.lenny.project.home.domain.repository

import kotlinx.coroutines.flow.Flow
import org.lenny.project.home.domain.model.ProviderHomeHeader

interface ProviderHomeRepository {
    fun observeHeader(): Flow<ProviderHomeHeader>
    suspend fun getProfileHeader(accountId: String): ProviderHomeHeader
}
