package org.lenny.project.home.domain.repository

import org.lenny.project.home.domain.model.CustomerHomeHeader
import org.lenny.project.home.domain.model.HomeCategory

interface CustomerHomeRepository {
    suspend fun getSavedHeader(): CustomerHomeHeader
    suspend fun getProfileHeader(): CustomerHomeHeader
    suspend fun getCategories(): List<HomeCategory>
}
