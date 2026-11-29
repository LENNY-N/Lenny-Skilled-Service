package org.lenny.project.catalog

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.domain.model.*
import org.lenny.project.setup.domain.model.*
import org.lenny.project.setup.domain.repository.ProviderSetupRepository
import org.lenny.project.setup.presentation.rememberSetupViewModelStoreOwner
import org.lenny.project.setup.presentation.providerprofile.components.*
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel
import org.lenny.project.setup.presentation.providerprofile.ProviderProfileSetUpScreen
import org.lenny.project.setup.presentation.availability.ProviderAvailabilityScreen
import org.lenny.project.setup.presentation.experience.ProviderExperienceScreen
import org.lenny.project.setup.presentation.verification.ProviderVerificationScreen

// An isolated in-memory repository keeps catalog interactions off the user's account/backend.
@Composable
internal fun ProviderSetupCatalogPreview(
    step: ProviderSetupStep,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    flow: Boolean = false
) {
    val repository = remember(step) { CatalogProviderSetupRepository(step) }
    val session = remember { CatalogProviderSessionManager() }
    val model: ProviderSetupViewModel = viewModel(viewModelStoreOwner = rememberSetupViewModelStoreOwner(), key = step.name) {
        ProviderSetupViewModel(repository, session)
    }
    val state by model.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(model, state.navigation) {
        when (val navigation = model.takeNavigation()) {
            ProviderSetupNavigation.Exit -> onBack()
            ProviderSetupNavigation.Finished -> onContinue()
            is ProviderSetupNavigation.Step -> if (!flow) {
                if (navigation.step.ordinal < step.ordinal) onBack() else onContinue()
            }
            null -> Unit
        }
    }
    when (if (flow) state.currentStep else step) {
        ProviderSetupStep.PROFILE -> ProviderProfileSetUpScreen(model)
        ProviderSetupStep.AVAILABILITY -> ProviderAvailabilityScreen(model)
        ProviderSetupStep.EXPERIENCE -> ProviderExperienceScreen(model)
        ProviderSetupStep.VERIFICATION -> ProviderVerificationScreen(model)
    }
}

internal class CatalogProviderSetupRepository(private val step: ProviderSetupStep) : ProviderSetupRepository {
    private var profile = ProviderProfessionalProfile("Abebe Bekele", "provider@example.com", "+251911234567", 5,
        listOf("Pipe Installation"), "Bole", "Starting at ETB 450", "Experienced professional serving customers in Addis Ababa.")
    private var availability = ProviderWeeklyAvailability()
    private var experience = ProviderExperienceDraft()
    override suspend fun getDefaults() = ProviderSetupDefaults("en", "bole", "Bole")
    override suspend fun saveDefaults(defaults: ProviderSetupDefaults) = Unit
    override suspend fun getExperienceDraft() = experience
    override suspend fun saveExperienceDraft(draft: ProviderExperienceDraft) { experience = draft }
    override suspend fun getProgress() = ProviderSetupProgress(step)
    override suspend fun saveProgress(step: ProviderSetupStep) = Unit
    override suspend fun finishSetup() = Unit
    override suspend fun getDistricts() = listOf(ServiceArea("bole", "Bole"), ServiceArea("yeka", "Yeka"))
    override suspend fun getCategories(language: String) = listOf(ProviderSetupCategory("plumbing", "Plumbing"))
    override suspend fun getSelectedCategories() = setOf("plumbing")
    override suspend fun saveCategories(ids: Set<String>) = Unit
    override suspend fun getProfile() = profile
    override suspend fun saveProfile(profile: ProviderProfessionalProfile): ProviderProfessionalProfile {
        this.profile = profile; return profile
    }
    override suspend fun uploadProfilePhoto(bytes: ByteArray, fileName: String, mimeType: String) = Unit
    override suspend fun uploadPreviousWork(
        title: String,
        description: String,
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): ProviderPreviousWork {
        TODO("Not yet implemented")
    }

    override suspend fun getAvailability() = availability
    override suspend fun saveAvailability(availability: ProviderWeeklyAvailability): ProviderWeeklyAvailability {
        this.availability = availability; return availability
    }
    override suspend fun submitVerification(evidence: List<ProviderEvidence>) = Unit
}

internal class CatalogProviderSessionManager : SessionManager {
    override val currentUser = MutableStateFlow<User?>(User(
        id = "catalog-provider", email = "provider@example.com", status = AccountStatus.ACTIVE,
        roles = setOf(AccountRole.SERVICE_PROVIDER)
    ))
    override suspend fun getAccessToken() = "catalog-only"
    override suspend fun restoreSession() = AuthSession("Bearer", "catalog-only", "", "catalog-only", "")
    override suspend fun restoreUser(): User? {
        TODO("Not yet implemented")
    }

    override suspend fun saveSession(user: User, session: AuthSession) { currentUser.value = user }
    override suspend fun clearSession() { currentUser.value = null }
}
