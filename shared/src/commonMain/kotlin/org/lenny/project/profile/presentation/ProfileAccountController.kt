package org.lenny.project.profile.presentation

import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.size
import org.lenny.project.utils.compressImageIfNeeded
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.lenny.project.profile.domain.*
import org.lenny.project.setup.domain.model.*
import org.lenny.project.language.domain.AppLanguageRepository
import org.lenny.project.navigation.session.CachedAppPreferences

data class ProfileSection<T>(
    val original: T? = null,
    val draft: T? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: ProfileError? = null
) {
    val isDirty get() = original != null && draft != original
}

data class ProfileAccountUiState(
    val preferences: ProfileSection<ProfilePreferences> = ProfileSection(),
    val verification: ProfileSection<ProfileVerification> = ProfileSection(),
    val categories: ProfileSection<Set<String>> = ProfileSection(),
    val categoryOptions: List<ProviderSetupCategory> = emptyList(),
    val availability: ProfileSection<ProviderWeeklyAvailability> = ProfileSection(),
    val photo: ProfileSection<ByteArray> = ProfileSection(),
    val isDownloading: Boolean = false,
    val isDeletingAccount: Boolean = false,
    val deleteAccountError: ProfileError? = null
) {
    val hasUnsavedChanges get() = preferences.isDirty || categories.isDirty || availability.isDirty
    val isBusy get() = preferences.isSaving || verification.isSaving || categories.isSaving || availability.isSaving || photo.isSaving || isDownloading || isDeletingAccount
}

sealed interface ProfileAccountUiEvent {
    data object Retry : ProfileAccountUiEvent
    data object RefreshVerification : ProfileAccountUiEvent
    data class PreferencesChanged(val value: ProfilePreferences) : ProfileAccountUiEvent
    data object SavePreferences : ProfileAccountUiEvent
    data class CategoriesChanged(val ids: Set<String>) : ProfileAccountUiEvent
    data object SaveCategories : ProfileAccountUiEvent
    data class AvailabilityChanged(val value: ProviderWeeklyAvailability) : ProfileAccountUiEvent
    data object SaveAvailability : ProfileAccountUiEvent
    data class SavePhoto(val file: PlatformFile) : ProfileAccountUiEvent
    data object DiscardPhoto : ProfileAccountUiEvent
    data class SubmitDocument(val type: String, val file: PlatformFile) : ProfileAccountUiEvent
    data class DownloadEvidence(val evidence: ProfileEvidence) : ProfileAccountUiEvent
    data object DocumentFailed : ProfileAccountUiEvent
    data object Discard : ProfileAccountUiEvent
    data object DeleteAccount : ProfileAccountUiEvent
    data object ClearDeleteAccountError : ProfileAccountUiEvent
}

sealed interface ProfileAccountEffect {
    data object Saved : ProfileAccountEffect
    data class PhotoUpdated(val bytes: ByteArray) : ProfileAccountEffect
    data class Downloaded(val fileName: String, val bytes: ByteArray) : ProfileAccountEffect
    data object AccountDeleted : ProfileAccountEffect
}

/** Owned by the role's ViewModel and cancelled with its scope. Never changes setup progress. */
class ProfileAccountController(
    private val repository: ProfileAccountRepository,
    private val role: ProfileRole,
    private val scope: CoroutineScope,
    private val languages: AppLanguageRepository? = null,
    private val accountId: String? = null,
    private val cachedAppPreferences: StateFlow<CachedAppPreferences>? = null
) {
    private val state = MutableStateFlow(ProfileAccountUiState())
    val uiState = state.stateIn(scope, SharingStarted.WhileSubscribed(5000), state.value)
    private val effectChannel = Channel<ProfileAccountEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()
    val currentState get() = state.value
    val profileRole: ProfileRole get() = role

    init {
        val initialCached = cachedAppPreferences?.value?.takeIf { it.accountId == accountId }?.profilePreferences
        if (initialCached != null) {
            state.update {
                it.copy(preferences = ProfileSection(original = initialCached, draft = initialCached, isLoading = false))
            }
        }
        load()
        if (cachedAppPreferences != null) scope.launch {
            cachedAppPreferences.collect { prefs ->
                if (prefs.accountId != accountId) return@collect
                val cached = prefs.profilePreferences ?: return@collect
                state.update { current ->
                    val section = current.preferences
                    if (section.isDirty || section.isSaving) current
                    else current.copy(preferences = ProfileSection(original = cached, draft = cached, isLoading = false))
                }
            }
        }
        if (languages != null) scope.launch {
            languages.state.collect { language ->
                if (language.accountId != accountId || language.isLoading || language.isSaving) return@collect
                state.update { current ->
                    val section = current.preferences
                    if (section.isDirty || section.isLoading || section.isSaving || section.original == null) current
                    else {
                        val updated = section.original.copy(preferredLanguage = language.language.accountCode)
                        current.copy(preferences = section.copy(original = updated, draft = updated))
                    }
                }
            }
        }
    }

    fun onEvent(event: ProfileAccountUiEvent) {
        when (event) {
            ProfileAccountUiEvent.Retry -> load()
            ProfileAccountUiEvent.RefreshVerification -> loadVerification(refresh = true)
            is ProfileAccountUiEvent.PreferencesChanged -> edit({ it.preferences }, { s, v -> s.copy(preferences = v) }, event.value)
            ProfileAccountUiEvent.SavePreferences -> save({ it.preferences }, { s, v -> s.copy(preferences = v) }) {
                repository.savePreferences(it).also { saved ->
                    accountId?.let { id -> languages?.acceptConfirmedPreference(id, saved.preferredLanguage) }
                }
            }
            is ProfileAccountUiEvent.CategoriesChanged -> edit({ it.categories }, { s, v -> s.copy(categories = v) }, event.ids)
            ProfileAccountUiEvent.SaveCategories -> save({ it.categories }, { s, v -> s.copy(categories = v) }, {
                require(it.size in 1..20)
                repository.saveCategories(it)
            })
            is ProfileAccountUiEvent.AvailabilityChanged -> edit({ it.availability }, { s, v -> s.copy(availability = v) }, event.value)
            ProfileAccountUiEvent.SaveAvailability -> {
                val value = state.value.availability.draft ?: return
                if (!value.isValidSchedule()) {
                    state.update { it.copy(availability = it.availability.copy(error = ProfileError.INVALID_SCHEDULE)) }
                    return
                }
                save({ it.availability }, { s, v -> s.copy(availability = v) }, repository::saveAvailability)
            }
            is ProfileAccountUiEvent.SavePhoto -> savePhoto(event.file)
            ProfileAccountUiEvent.DiscardPhoto -> state.update { it.copy(photo = ProfileSection()) }
            is ProfileAccountUiEvent.SubmitDocument -> submitDocument(event)
            is ProfileAccountUiEvent.DownloadEvidence -> download(event.evidence)
            ProfileAccountUiEvent.DocumentFailed -> state.update { it.copy(verification = it.verification.copy(error = ProfileError.INVALID_DOCUMENT)) }
            ProfileAccountUiEvent.Discard -> state.update { it.copy(
                preferences = it.preferences.copy(draft = it.preferences.original, error = null),
                categories = it.categories.copy(draft = it.categories.original, error = null),
                availability = it.availability.copy(draft = it.availability.original, error = null),
                photo = ProfileSection()) }
            ProfileAccountUiEvent.DeleteAccount -> deleteAccount()
            ProfileAccountUiEvent.ClearDeleteAccountError -> state.update { it.copy(deleteAccountError = null) }
        }
    }

    private fun load() {
        loadSection({ it.preferences }, { s, v -> s.copy(preferences = v) }) {
            val before = languages?.state?.value
            repository.getPreferences().also { saved ->
                // Do not let an older profile read replace a language selected
                // while this request was in flight.
                if (before != null) {
                    accountId?.let { id -> languages.acceptConfirmedPreference(id, saved.preferredLanguage, before) }
                }
            }
        }
        loadVerification()
        if (role == ProfileRole.PROVIDER) {
            loadSection({ it.categories }, { s, v -> s.copy(categories = v) }) {
                val options = repository.getCategories()
                val ids = repository.getSelectedCategories()
                state.update { it.copy(categoryOptions = options) }
                ids
            }
            loadSection({ it.availability }, { s, v -> s.copy(availability = v) }, get = repository::getAvailability)
        }
    }

    private fun loadVerification(refresh: Boolean = false) {
        loadSection({ it.verification }, { s, v -> s.copy(verification = v) }, refresh) { repository.getVerification(role) }
    }

    private fun <T> loadSection(select: (ProfileAccountUiState) -> ProfileSection<T>, set: (ProfileAccountUiState, ProfileSection<T>) -> ProfileAccountUiState, refresh: Boolean = false, get: suspend () -> T) {
        val current = select(state.value)
        // Retry only failed sections. Never replace an unsaved draft during refresh.
        if ((!refresh && current.original != null) || current.isDirty || current.isSaving || current.isLoading) return
        state.update { set(it, select(it).copy(isLoading = true, error = null)) }
        scope.launch {
            try {
                val value = get()
                state.update { set(it, ProfileSection(original = value, draft = value, isLoading = false)) }
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { state.update { set(it, select(it).copy(isLoading = false, error = e.profileError(missingProfile = false))) }
            }
        }
    }

    private fun <T> edit(select: (ProfileAccountUiState) -> ProfileSection<T>, set: (ProfileAccountUiState, ProfileSection<T>) -> ProfileAccountUiState, value: T) {
        val current = select(state.value)
        if (current.original == null || current.isLoading || current.isSaving) return
        state.update { set(it, select(it).copy(draft = value, error = null)) }
    }

    private fun <T> save(select: (ProfileAccountUiState) -> ProfileSection<T>, set: (ProfileAccountUiState, ProfileSection<T>) -> ProfileAccountUiState, put: suspend (T) -> T) {
        val current = select(state.value)
        val draft = current.draft ?: return
        if (!current.isDirty || current.isSaving || current.isLoading) return
        state.update { set(it, select(it).copy(isSaving = true, error = null)) }
        scope.launch {
            try {
                val saved = put(draft)
                state.update { set(it, ProfileSection(original = saved, draft = saved, isLoading = false)) }
                effectChannel.send(ProfileAccountEffect.Saved)
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { state.update { set(it, select(it).copy(isSaving = false, error = e.profileError(saving = true, missingProfile = false))) } }
        }
    }

    private fun submitDocument(event: ProfileAccountUiEvent.SubmitDocument) {
        val current = state.value.verification
        val isIdentityDoc = event.type.trim().uppercase() in setOf("NATIONAL_ID", "PASSPORT", "KEBELE_ID", "IDENTITY-FRONT")
        val isAllowed = !isIdentityDoc || current.original == null || current.original.status in setOf("NOT_SUBMITTED", "UNVERIFIED", "REJECTED")
        if (current.isLoading || current.isSaving || !isAllowed) return
        state.update { it.copy(verification = it.verification.copy(isSaving = true, error = null)) }
        scope.launch {
            try {
                require(event.type.trim().length in 2..100)
                val extension = event.file.name.substringAfterLast('.', "").lowercase()
                val mimeType = when (extension) {
                    "pdf" -> "application/pdf"
                    "png" -> "image/png"
                    "jpg", "jpeg" -> "image/jpeg"
                    else -> throw IllegalArgumentException("Unsupported document")
                }
                if (mimeType == "application/pdf") {
                    require(event.file.size() in 1..5L * 1024 * 1024)
                } else {
                    require(event.file.size() > 0)
                }
                val rawBytes = event.file.readBytes()
                val rawFileName = event.file.name.ifBlank { "${event.type.lowercase().replace(' ', '-')}.$extension" }
                val (bytes, fileName, finalMimeType) = if (mimeType == "application/pdf") {
                    Triple(rawBytes, rawFileName, mimeType)
                } else {
                    val compressed = compressImageIfNeeded(rawBytes, rawFileName, mimeType)
                    Triple(compressed.bytes, compressed.fileName, compressed.mimeType)
                }
                require(bytes.size in 1..5 * 1024 * 1024)
                val upperType = event.type.trim().uppercase()
                val saved = if (role == ProfileRole.PROVIDER && upperType in setOf("CV", "CERTIFICATE", "QUALIFICATION")) {
                    val docs = if (upperType in setOf("CERTIFICATE", "QUALIFICATION")) {
                        val existing = current.original?.certificates.orEmpty()
                        require(existing.size < 10)
                        val preserved = existing.mapIndexed { idx, cert ->
                            val certBytes = repository.downloadEvidence(cert.id)
                            val certExt = cert.fileName.substringAfterLast('.', "").lowercase()
                            val certMime = when (certExt) {
                                "png" -> "image/png"
                                "jpg", "jpeg" -> "image/jpeg"
                                else -> "application/pdf"
                            }
                            ProviderEvidence(
                                type = upperType,
                                identifier = "${upperType.lowercase()}-${idx + 1}",
                                fileName = cert.fileName,
                                mimeType = certMime,
                                bytes = certBytes
                            )
                        }
                        preserved + ProviderEvidence(
                            type = upperType,
                            identifier = "${upperType.lowercase()}-${preserved.size + 1}",
                            fileName = fileName,
                            mimeType = finalMimeType,
                            bytes = bytes
                        )
                    } else {
                        listOf(
                            ProviderEvidence(
                                type = upperType,
                                identifier = upperType.lowercase(),
                                fileName = fileName,
                                mimeType = finalMimeType,
                                bytes = bytes
                            )
                        )
                    }
                    repository.updateProviderDocuments(docs)
                } else {
                    repository.submitEvidence(role, event.type, fileName, finalMimeType, bytes)
                }
                state.update { it.copy(verification = ProfileSection(saved, saved, isLoading = false)) }
                effectChannel.send(ProfileAccountEffect.Saved)
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { state.update { it.copy(verification = it.verification.copy(isSaving = false,
                error = when {
                    e is IllegalArgumentException -> ProfileError.INVALID_DOCUMENT
                    e is ProfileRequestException && e.status == 409 -> ProfileError.VERIFICATION_DOCUMENTS_LOCKED
                    else -> e.profileError(saving = true, missingProfile = false)
                })) } }
        }
    }

    private fun download(evidence: ProfileEvidence) {
        if (state.value.isDownloading || state.value.verification.original?.evidence?.none { it.id == evidence.id } != false) return
        state.update { it.copy(isDownloading = true) }
        scope.launch {
            try { effectChannel.send(ProfileAccountEffect.Downloaded(evidence.fileName, repository.downloadEvidence(evidence.id)))
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { state.update { it.copy(verification = it.verification.copy(error = e.profileError(missingProfile = false))) }
            } finally { state.update { it.copy(isDownloading = false) } }
        }
    }

    private fun savePhoto(file: PlatformFile) {
        val current = state.value.photo
        if (current.isSaving || current.isLoading) return
        state.update { it.copy(photo = it.photo.copy(isSaving = true, error = null)) }
        scope.launch {
            try {
                require(file.size() > 0)
                val extension = file.name.substringAfterLast('.', "").lowercase()
                val mimeType = when (extension) {
                    "png" -> "image/png"
                    "jpg", "jpeg" -> "image/jpeg"
                    "heic", "heif" -> "image/heic"
                    "webp" -> "image/webp"
                    else -> throw IllegalArgumentException("Unsupported image format")
                }
                val rawBytes = file.readBytes()
                val compressed = compressImageIfNeeded(rawBytes, file.name, mimeType)
                require(compressed.bytes.size in 1..5 * 1024 * 1024)
                val photoBytes = repository.updateProfilePhoto(compressed.bytes, compressed.fileName, compressed.mimeType)
                state.update { it.copy(photo = ProfileSection(original = photoBytes, draft = photoBytes, isLoading = false)) }
                effectChannel.send(ProfileAccountEffect.PhotoUpdated(photoBytes))
                effectChannel.send(ProfileAccountEffect.Saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update {
                    it.copy(
                        photo = it.photo.copy(
                            isSaving = false,
                            error = if (e is IllegalArgumentException) ProfileError.INVALID_DOCUMENT else e.profileError(saving = true, missingProfile = false)
                        )
                    )
                }
            }
        }
    }

    private fun deleteAccount() {
        if (state.value.isDeletingAccount) return
        state.update { it.copy(isDeletingAccount = true, deleteAccountError = null) }
        scope.launch {
            try {
                repository.deleteAccount()
                state.update { it.copy(isDeletingAccount = false) }
                effectChannel.send(ProfileAccountEffect.AccountDeleted)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val error = if (e is ProfileRequestException && e.status in setOf(404, 405, 501, 503)) {
                    ProfileError.UNAVAILABLE
                } else {
                    ProfileError.DELETE_FAILED
                }
                state.update { it.copy(isDeletingAccount = false, deleteAccountError = error) }
            }
        }
    }
}

internal fun ProviderWeeklyAvailability.isValidSchedule(): Boolean {
    if (ranges.size > 100 || (available && ranges.isEmpty())) return false
    fun seconds(value: String): Int? {
        if (!value.matches(Regex("(?:[01][0-9]|2[0-3]):[0-5][0-9](?::[0-5][0-9])?"))) return null
        val parts = value.split(':').map(String::toInt)
        return parts[0] * 3600 + parts[1] * 60 + parts.getOrElse(2) { 0 }
    }
    return ranges.groupBy { it.dayOfWeek }.values.all { day ->
        val intervals = day.map { range ->
            val start = seconds(range.startTime) ?: return false
            val end = seconds(range.endTime) ?: return false
            if (start >= end) return false
            start to end
        }.sortedBy { it.first }
        intervals.zipWithNext().all { (left, right) -> left.second <= right.first }
    }
}
