package org.lenny.project.setup.domain.repository

import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.setup.domain.model.*

interface ProviderSetupRepository {
    suspend fun getDefaults(): ProviderSetupDefaults
    suspend fun saveDefaults(defaults: ProviderSetupDefaults)
    suspend fun getExperienceDraft(): ProviderExperienceDraft
    suspend fun saveExperienceDraft(draft: ProviderExperienceDraft)
    suspend fun getProgress(): ProviderSetupProgress
    suspend fun saveProgress(step: ProviderSetupStep)
    suspend fun finishSetup()
    suspend fun getDistricts(): List<ServiceArea>
    suspend fun getCategories(language: String): List<ProviderSetupCategory>
    suspend fun getSelectedCategories(): Set<String>
    suspend fun saveCategories(ids: Set<String>)
    suspend fun getProfile(): ProviderProfessionalProfile?
    suspend fun saveProfile(profile: ProviderProfessionalProfile): ProviderProfessionalProfile
    suspend fun uploadProfilePhoto(bytes: ByteArray, fileName: String, mimeType: String)
    suspend fun uploadPreviousWork(
        title: String,
        description: String,
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): ProviderPreviousWork
    suspend fun getAvailability(): ProviderWeeklyAvailability
    suspend fun saveAvailability(availability: ProviderWeeklyAvailability): ProviderWeeklyAvailability
    suspend fun submitVerification(evidence: List<ProviderEvidence>)
}
