package org.lenny.project.setup.presentation.providerprofile

import org.lenny.project.setup.presentation.providerprofile.components.*

import org.lenny.project.setup.presentation.*
import org.jetbrains.compose.resources.StringResource
import lenny.shared.generated.resources.*

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.size
import io.github.vinceglb.filekit.PlatformFile
import org.lenny.project.utils.compressImageIfNeeded
import org.lenny.project.utils.sanitizePdfIfNeeded
import io.github.vinceglb.filekit.exists
import io.github.vinceglb.filekit.startAccessingSecurityScopedResource
import io.github.vinceglb.filekit.stopAccessingSecurityScopedResource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.domain.validation.isValidEmail
import org.lenny.project.setup.components.isAtLeast18YearsOld
import org.lenny.project.setup.components.toSetupGender
import org.lenny.project.setup.domain.model.*
import org.lenny.project.setup.domain.repository.ProviderSetupRepository
import org.lenny.project.setup.domain.repository.ProviderAttachmentRepository
import org.lenny.project.setup.domain.repository.ProviderAttachmentDraft
import org.lenny.project.setup.domain.repository.SavedProviderAttachment

private val hostedWorkPhoto = Regex("""https://[A-Za-z0-9.-]+(?::[0-9]{1,5})?(?:[/?#][^\s]*)?""", RegexOption.IGNORE_CASE)

class ProviderSetupViewModel(
    private val repository: ProviderSetupRepository,
    private val sessionManager: SessionManager,
    private val attachments: ProviderAttachmentRepository? = null
) : ViewModel() {
    private val accountId = sessionManager.currentUser.value?.id.orEmpty()
    private val attachmentMutex = Mutex()
    private var attachmentSaveJob: Job? = null
    private val _uiState = MutableStateFlow(ProviderSetupUiState())
    val uiState = _uiState.asStateFlow()
    private var initializationJob: Job? = null
    private var optionsJob: Job? = null
    private var confirmedProfile: ProviderProfessionalProfile? = null
    private var confirmedProfileRequest: ProviderProfessionalProfile? = null
    private var confirmedCategoryIds: Set<String>? = null
    private var confirmedAvailability: ProviderWeeklyAvailability? = null
    private var submittedDocuments: List<ProviderSelectedDocument>? = null
    private var submittedDocumentType: String? = null
    private var attachmentEditorId = 0

    init {
        load()
    }

    fun takeNavigation(): ProviderSetupNavigation? =
        _uiState.getAndUpdate { it.copy(navigation = null) }.navigation

    fun takeFileRequest(): ProviderFileRequest? =
        _uiState.getAndUpdate { it.copy(fileRequest = null) }.fileRequest

    fun onEvent(event: ProviderSetupUiEvent) {
        if (event == ProviderSetupUiEvent.RetryLoad) {
            if (!_uiState.value.isBusy) load()
            return
        }
        if (_uiState.value.isBusy && event !is ProviderSetupUiEvent.ProfileContinueClicked) return
        val before = attachmentDraft()
        when (event) {
            is ProviderSetupUiEvent.PhotoChanged -> {
                updateProfile("photo") { it }
                selectProfilePhoto(event.file)
            }
            ProviderSetupUiEvent.PhotoSelectionFailed -> _uiState.update {
                it.copy(profile = it.profile.copy(photoError = ProviderSetupError.PHOTO_READ_FAILED))
            }

            ProviderSetupUiEvent.RetryOptions -> loadOptions()
            ProviderSetupUiEvent.ProfileContinueClicked -> saveProfile()
            ProviderSetupUiEvent.AvailabilityContinueClicked -> saveAvailability()
            ProviderSetupUiEvent.ExperienceContinueClicked -> saveExperience()
            ProviderSetupUiEvent.VerificationSubmitClicked -> finish()
            ProviderSetupUiEvent.StartKycClicked -> prepareAndOpenKyc()
            ProviderSetupUiEvent.DismissKycFlow -> _uiState.update {
                it.copy(verification = it.verification.copy(showKycFlow = false))
            }
            ProviderSetupUiEvent.KycVerificationCompleted -> finishKycOnly(submittedInSession = true)
            is ProviderSetupUiEvent.KycVerificationCompletedWithStatus ->
                finishKycOnly(submittedInSession = event.submittedInSession)
            is ProviderSetupUiEvent.BackClicked -> {
                val previous = when (event.from) {
                    ProviderSetupStep.PROFILE -> null
                    ProviderSetupStep.AVAILABILITY -> ProviderSetupStep.PROFILE
                    ProviderSetupStep.EXPERIENCE -> ProviderSetupStep.AVAILABILITY
                    ProviderSetupStep.VERIFICATION -> ProviderSetupStep.EXPERIENCE
                }
                if (previous == null) _uiState.update { it.copy(navigation = ProviderSetupNavigation.Exit) }
                else navigate(previous)
            }

            is ProviderSetupUiEvent.DocumentSelected -> selectDocument(event)
            is ProviderSetupUiEvent.PickDocument -> _uiState.update {
                it.copy(
                    fileRequest = ProviderFileRequest(
                        event.kind,
                        event.replaceIndex
                    )
                )
            }

            ProviderSetupUiEvent.PickExperienceAttachment -> _uiState.update { state ->
                val editor = state.experience.attachmentEditor ?: return@update state
                state.copy(fileRequest = ProviderFileRequest(editor.kind, editorId = editor.id))
            }
            is ProviderSetupUiEvent.DocumentPickerFailed ->
                documentError(ProviderSetupError.DOCUMENT_READ_FAILED, event.editorId)
            is ProviderSetupUiEvent.LanguageChanged -> {
                if (event.value in setOf("en", "am")) {
                    updateProfile("preferredLanguage") { it.copy(language = event.value) }
                    loadOptions()
                }
            }

            else -> updateForm(event)
        }
        if (before != attachmentDraft()) persistAttachments()
    }

    private fun ProviderSelectedDocument.saved() = localFileId?.let {
        SavedProviderAttachment(it, kind.name, name, sizeBytes, entryIndex)
    }

    private fun attachmentDraft(): ProviderAttachmentDraft {
        val state = _uiState.value
        val experience = state.experience
        val editor = experience.attachmentEditor
        return ProviderAttachmentDraft(
            step = state.currentStep.name,
            experience = experience.draft,
            documents = (listOfNotNull(state.verification.identity) + state.verification.supportingDocuments).mapNotNull { it.saved() },
            documentType = state.verification.documentType,
            editorKind = editor?.kind?.name,
            editorIndex = editor?.entryIndex,
            editorFiles = editor?.files.orEmpty().mapNotNull { it.saved() },
            qualificationTitle = experience.qualificationTitle,
            qualificationIssuer = experience.qualificationIssuer,
            qualificationYear = experience.qualificationYear,
            workTitle = experience.workTitle,
            workDescription = experience.workDescription,
            workImageUrl = experience.workImageUrl
        )
    }

    private fun persistAttachments() {
        val store = attachments ?: return
        val draft = attachmentDraft()
        val previous = attachmentSaveJob
        attachmentSaveJob = viewModelScope.launch {
            previous?.join()
            try {
                attachmentMutex.withLock { store.save(accountId, draft) }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { documentError(ProviderSetupError.SAVE_FAILED) }
        }
    }

    private suspend fun confirmAttachmentDraft() {
        attachmentSaveJob?.join()
        attachments?.let { store -> attachmentMutex.withLock { store.save(accountId, attachmentDraft()) } }
    }

    private fun SavedProviderAttachment.selected(): ProviderSelectedDocument = ProviderSelectedDocument(
        ProviderDocumentKind.valueOf(kind), PlatformFile(requireNotNull(attachments).filePath(accountId, fileId)),
        name, sizeBytes, entryIndex, fileId
    )

    private suspend fun restoreAttachments(saved: ProviderAttachmentDraft) {
        val documents = saved.documents.map { it.selected() }
        val editorFiles = saved.editorFiles.map { it.selected() }
        val unreadable = withContext(Dispatchers.IO) {
            (documents + editorFiles).any { !it.file.exists() || it.file.size() != it.sizeBytes }
        }
        val editorKind = saved.editorKind?.let { ProviderDocumentKind.valueOf(it) }
        _uiState.update { state -> state.copy(
            experience = state.experience.copy(
                draft = saved.experience,
                qualificationTitle = saved.qualificationTitle, qualificationIssuer = saved.qualificationIssuer,
                qualificationYear = saved.qualificationYear, workTitle = saved.workTitle,
                workDescription = saved.workDescription, workImageUrl = saved.workImageUrl,
                showQualificationForm = editorKind == ProviderDocumentKind.QUALIFICATION,
                editingQualificationIndex = saved.editorIndex.takeIf { editorKind == ProviderDocumentKind.QUALIFICATION },
                showWorkForm = editorKind == ProviderDocumentKind.WORK_PHOTO,
                editingWorkIndex = saved.editorIndex.takeIf { editorKind == ProviderDocumentKind.WORK_PHOTO },
                attachmentEditor = editorKind?.let { ProviderAttachmentEditor(++attachmentEditorId, it, saved.editorIndex, editorFiles) }
            ),
            verification = state.verification.copy(
                documentType = saved.documentType,
                identity = documents.firstOrNull { it.kind == ProviderDocumentKind.IDENTITY },
                supportingDocuments = documents.filter { it.kind != ProviderDocumentKind.IDENTITY },
                error = if (unreadable) ProviderSetupError.DOCUMENT_READ_FAILED else null
            )
        ) }
    }

    private fun load() {
        if (initializationJob?.isActive == true) return
        _uiState.update { it.copy(isInitializing = true, initializationFailed = false) }
        initializationJob = viewModelScope.launch {
            try {
                val user = requireNotNull(sessionManager.currentUser.value)
                check(user.id == accountId)
                val savedAttachments = attachments?.load(accountId)
                val defaults = repository.getDefaults()
                val draft = savedAttachments?.experience ?: repository.getExperienceDraft()
                val progress = repository.getProgress()
                _uiState.update {
                    it.copy(
                        profile = it.profile.copy(
                            fullName = user.fullName.orEmpty(),
                            email = user.email.orEmpty(),
                            phone = user.phone.orEmpty(),
                            emailProvidedByAuth = !user.email.isNullOrBlank(),
                            phoneProvidedByAuth = !user.phone.isNullOrBlank(),
                            language = defaults.language,
                            coverageAreaIds = defaults.coverageAreaIds,
                            coversAllAreas = defaults.coversAllAreas,
                            experienceRange = defaults.experienceRange,
                            primaryCategoryId = defaults.primaryCategoryId,
                            serviceArea = defaults.serviceAreaId?.let { id ->
                                ServiceArea(
                                    id,
                                    defaults.serviceAreaName.orEmpty()
                                )
                            },
                            isLoading = true,
                            loadFailed = false,
                            error = null
                        ),
                        experience = ProviderExperienceState(draft = draft),
                        verification = if (it.experience.draft == draft) it.verification else it.verification.copy(
                            supportingDocuments = it.verification.supportingDocuments.filter { file -> file.entryIndex == null }
                        ),
                        currentStep = savedAttachments?.step?.let { ProviderSetupStep.valueOf(it) }
                            ?: progress.step ?: ProviderSetupStep.PROFILE
                    )
                }
                try {
                    val profile = repository.getProfile()
                    val categories = repository.getSelectedCategories()
                    confirmedProfile = profile
                    confirmedCategoryIds = categories
                    _uiState.update { state ->
                        state.copy(
                            profile = state.profile.copy(
                                fullName = profile?.fullName?.takeIf(String::isNotBlank)
                                    ?: state.profile.fullName,
                                email = if (state.profile.emailProvidedByAuth) state.profile.email else profile?.email.orEmpty(),
                                phone = if (state.profile.phoneProvidedByAuth) state.profile.phone else profile?.phone.orEmpty(),
                                experienceYears = profile?.experienceYears?.toString().orEmpty(),
                                experienceRange = ProviderExperienceRange.forYears(
                                    profile?.experienceYears,
                                    defaults.experienceRange
                                ),
                                primaryCategoryId = defaults.primaryCategoryId?.takeIf { it in categories }
                                    ?: categories.sorted().firstOrNull(),
                                hasUploadedPhoto = !profile?.profilePhotoUrl.isNullOrBlank() ||
                                    profile?.profilePhotoBytes?.isNotEmpty() == true,
                                savedPhoto = profile?.profilePhotoBytes ?: profile?.profilePhotoUrl,
                                skills = profile?.skills.orEmpty(),
                                coversAllAreas = defaults.coversAllAreas || profile?.serviceArea == "All Addis Ababa",
                                pricingSummary = profile?.pricingSummary.orEmpty(),
                                bio = profile?.professionalDescription.orEmpty(),
                                dateOfBirth = profile?.dateOfBirth.orEmpty(),
                                gender = profile?.gender?.toSetupGender(),
                                selectedCategoryIds = categories,
                                isLoading = false,
                                loadFailed = false,
                                error = null
                            ),
                            experience = state.experience.copy(
                                draft = if (savedAttachments != null) draft else profile?.restoreExperience(draft) ?: draft
                            )
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    _uiState.update {
                        it.copy(
                            profile = it.profile.copy(
                                isLoading = false,
                                loadFailed = true,
                                error = ProviderSetupError.LOAD_FAILED
                            )
                        )
                    }
                }
                if (savedAttachments != null) restoreAttachments(savedAttachments)
                if (savedAttachments != null && _uiState.value.currentStep != progress.step) {
                    navigate(_uiState.value.currentStep)
                }
                if (!_uiState.value.profile.hasUploadedPhoto && _uiState.value.currentStep != ProviderSetupStep.PROFILE &&
                    !_uiState.value.profile.loadFailed) {
                    repository.saveProgress(ProviderSetupStep.PROFILE)
                    navigate(ProviderSetupStep.PROFILE)
                }
                try {
                    val availability = repository.getAvailability()
                    confirmedAvailability = availability
                    _uiState.update { it.copy(availability = availability.toState()) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    _uiState.update {
                        it.copy(
                            availability = it.availability.copy(
                                isLoading = false,
                                loadFailed = true,
                                error = ProviderSetupError.LOAD_FAILED
                            )
                        )
                    }
                }
                loadOptions()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(initializationFailed = true) }
            } finally {
                _uiState.update { it.copy(isInitializing = false) }
            }
        }
    }

    private fun loadOptions() {
        optionsJob?.cancel()
        val language = _uiState.value.profile.language
        _uiState.update {
            it.copy(
                profile = it.profile.copy(
                    optionsLoading = true,
                    optionsFailed = false
                )
            )
        }
        optionsJob = viewModelScope.launch {
            try {
                val districts = repository.getDistricts()
                val categories = repository.getCategories(language)
                _uiState.update { state ->
                    state.copy(
                        profile = state.profile.copy(
                            districtOptions = districts, categoryOptions = categories,
                            serviceArea = districts.firstOrNull { it.id == state.profile.serviceArea?.id }
                                ?: districts.firstOrNull { it.name == confirmedProfile?.serviceArea },
                            coverageAreaIds = (if (state.profile.coversAllAreas) districts.map { it.id }
                                .toSet() else state.profile.coverageAreaIds)
                                .intersect(districts.map { it.id }.toSet())
                                .ifEmpty {
                                    if (confirmedProfile?.serviceArea == "All Addis Ababa") districts.map { it.id }
                                        .toSet()
                                    else districts.filter {
                                        it.name in confirmedProfile?.serviceArea.orEmpty()
                                            .split(", ")
                                    }.map { it.id }.toSet()
                                }.ifEmpty {
                                    state.profile.serviceArea?.id?.takeIf { id -> districts.any { it.id == id } }
                                        ?.let(::setOf).orEmpty()
                                },
                            optionsLoading = false
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        profile = it.profile.copy(
                            optionsLoading = false,
                            optionsFailed = true
                        )
                    )
                }
            }
        }
    }

    private fun updateProfile(field: String = "", edit: (ProviderProfileState) -> ProviderProfileState) {
        _uiState.update { it.copy(profile = edit(it.profile).copy(error = null, issues = it.profile.issues.filterNot { issue -> issue.field == field || issue.field.isBlank() })) }
    }

    private fun updateForm(event: ProviderSetupUiEvent) {
        when (event) {
            is ProviderSetupUiEvent.NameChanged -> updateProfile("fullName") { it.copy(fullName = event.value) }
            is ProviderSetupUiEvent.DateOfBirthChanged -> updateProfile("dateOfBirth") { it.copy(dateOfBirth = event.value) }
            is ProviderSetupUiEvent.GenderChanged -> updateProfile("gender") { it.copy(gender = event.value) }
            is ProviderSetupUiEvent.EmailChanged -> updateProfile("email") {
                if (it.emailProvidedByAuth) it else it.copy(
                    email = event.value,
                    emailError = null
                )
            }

            is ProviderSetupUiEvent.PhoneChanged -> updateProfile("phone") {
                if (it.phoneProvidedByAuth) it else it.copy(
                    phone = org.lenny.project.auth.domain.validation.normalizeAndCapEthiopianPhone(event.value),
                    phoneError = null
                )
            }

            is ProviderSetupUiEvent.DistrictChanged -> updateProfile("serviceArea") {
                if (event.value in it.districtOptions) it.copy(
                    serviceArea = event.value,
                    coverageAreaIds = it.coverageAreaIds.ifEmpty { setOf(event.value.id) }
                ) else it
            }

            is ProviderSetupUiEvent.CategoryChanged -> updateProfile("categories") {
                val allValidCategoryIds = it.categoryOptions.flatMap { cat -> listOf(cat.id) + cat.subcategories.map { sub -> sub.id } }.toSet()
                if (event.id !in allValidCategoryIds) it else {
                    val ids =
                        if (event.id in it.selectedCategoryIds) {
                            val remaining = it.selectedCategoryIds - event.id
                            if (remaining.isEmpty() && it.primaryCategoryId != null) setOf(it.primaryCategoryId) else remaining
                        } else if (it.selectedCategoryIds.size < 20) {
                            it.selectedCategoryIds + event.id
                        } else it.selectedCategoryIds
                    it.copy(
                        selectedCategoryIds = ids,
                        primaryCategoryId = it.primaryCategoryId?.takeIf { id -> id in ids }
                            ?: it.primaryCategoryId ?: ids.firstOrNull())
                }
            }

            is ProviderSetupUiEvent.PrimaryCategoryChanged -> updateProfile("categories") {
                if (it.categoryOptions.any { category -> category.id == event.id }) {
                    it.copy(primaryCategoryId = event.id, selectedCategoryIds = setOf(event.id))
                } else it
            }

            is ProviderSetupUiEvent.CoverageChanged -> updateProfile("coverage") {
                if (event.ids.all { id -> it.districtOptions.any { area -> area.id == id } }) {
                    it.copy(coverageAreaIds = event.ids.toSet(), coversAllAreas = false)
                } else it
            }

            is ProviderSetupUiEvent.AllCoverageChanged -> updateProfile("coverage") {
                it.copy(
                    coversAllAreas = event.selected,
                    coverageAreaIds = if (event.selected) it.districtOptions.map { area -> area.id }
                        .toSet() else emptySet()
                )
            }

            is ProviderSetupUiEvent.ExperienceRangeChanged -> updateProfile("experienceYears") {
                val existing = it.experienceYears.toIntOrNull()
                it.copy(
                    experienceRange = event.range,
                    experienceYears = existing?.takeIf(event.range::contains)?.toString()
                        ?: event.range.minimum.toString()
                )
            }

            is ProviderSetupUiEvent.SkillsChanged -> updateProfile("skills") {
                it.copy(
                    skills = event.value.map(
                        String::trim
                    ).filter(String::isNotBlank).distinct().take(30)
                )
            }

            is ProviderSetupUiEvent.ExperienceYearsChanged -> updateProfile("experienceYears") {
                it.copy(
                    experienceYears = event.value,
                    experienceRange = ProviderExperienceRange.forYears(
                        event.value.toIntOrNull(),
                        it.experienceRange
                    )
                )
            }

            is ProviderSetupUiEvent.PricingChanged -> updateProfile("pricingSummary") { it.copy(pricingSummary = event.value) }
            is ProviderSetupUiEvent.BioChanged -> updateProfile("professionalDescription") { it.copy(bio = event.value) }
            is ProviderSetupUiEvent.AvailableChanged -> editAvailability { it.copy(available = event.value) }
            is ProviderSetupUiEvent.DayChanged -> editAvailability { state ->
                state.copy(days = state.days.map {
                    if (it.day == event.day) it.copy(
                        enabled = event.enabled,
                        ranges = it.ranges.ifEmpty { listOf(ProviderTimeWindow()) }) else it
                })
            }

            is ProviderSetupUiEvent.TimeChanged -> editAvailability { state ->
                state.copy(days = state.days.map { day ->
                    if (day.day != event.day) day else day.copy(ranges = day.ranges.mapIndexed { index, range ->
                        if (index == event.index) ProviderTimeWindow(
                            event.start,
                            event.end
                        ) else range
                    })
                })
            }

            is ProviderSetupUiEvent.AddTimeRange -> editAvailability { state ->
                state.copy(days = state.days.map {
                    if (it.day == event.day && state.days.sumOf { day -> day.ranges.size } < 100) it.copy(
                        ranges = it.ranges + ProviderTimeWindow()
                    ) else it
                })
            }

            is ProviderSetupUiEvent.RemoveTimeRange -> editAvailability { state ->
                state.copy(days = state.days.map {
                    if (it.day == event.day) it.copy(ranges = it.ranges.filterIndexed { index, _ -> index != event.index }) else it
                })
            }

            is ProviderSetupUiEvent.DocumentTypeChanged -> _uiState.update {
                it.copy(
                    verification = it.verification.copy(
                        documentType = event.value,
                        issues = emptyList(),
                        error = null
                    )
                )
            }

            is ProviderSetupUiEvent.RemoveDocument -> _uiState.update {
                it.copy(
                    verification = it.verification.copy(
                        identity = if (event.index == null) null else it.verification.identity,
                        supportingDocuments = if (event.index == null) it.verification.supportingDocuments else
                            it.verification.supportingDocuments.filterIndexed { index, _ -> index != event.index },
                        issues = emptyList(),
                        error = null
                    )
                )
            }

            else -> editExperience(event)
        }
    }

    private fun editAvailability(edit: (ProviderAvailabilityState) -> ProviderAvailabilityState) {
        _uiState.update { it.copy(availability = edit(it.availability).copy(error = null, issues = emptyList())) }
    }

    private fun editExperience(event: ProviderSetupUiEvent) {
        val newEditorId = when (event) {
            is ProviderSetupUiEvent.ShowQualificationForm, is ProviderSetupUiEvent.ShowWorkForm,
            is ProviderSetupUiEvent.EditQualification, is ProviderSetupUiEvent.EditWork -> ++attachmentEditorId
            else -> attachmentEditorId
        }
        _uiState.update { state ->
            val changedField = when (event) {
                is ProviderSetupUiEvent.WorkTitleChanged -> "title"
                is ProviderSetupUiEvent.WorkDescriptionChanged -> "description"
                is ProviderSetupUiEvent.WorkImageUrlChanged -> "imageUrl"
                is ProviderSetupUiEvent.QualificationTitleChanged -> "title"
                is ProviderSetupUiEvent.QualificationIssuerChanged -> "issuer"
                is ProviderSetupUiEvent.QualificationYearChanged -> "awardedYear"
                is ProviderSetupUiEvent.SummaryChanged -> "portfolioSummary"
                else -> null
            }
            val old = state.experience.let { experience ->
                if (changedField == null) experience else experience.copy(issues = experience.issues.filterNot { issue ->
                    val work = event is ProviderSetupUiEvent.WorkTitleChanged || event is ProviderSetupUiEvent.WorkDescriptionChanged || event is ProviderSetupUiEvent.WorkImageUrlChanged
                    val path = if (work) "previousWork[${experience.editingWorkIndex}].$changedField"
                        else "qualifications[${experience.editingQualificationIndex}].$changedField"
                    issue.field.isBlank() || issue.field == path || issue.field == "portfolioSummary" && changedField == "portfolioSummary" ||
                        issue.field == "previousWork" && work || issue.field == "qualifications" && !work
                })
            }
            val files = state.verification.supportingDocuments
            fun attachmentEditor(kind: ProviderDocumentKind, index: Int? = null) = ProviderAttachmentEditor(
                id = newEditorId,
                kind = kind,
                entryIndex = index,
                files = if (index == null) emptyList() else files.filter { it.kind == kind && it.entryIndex == index }
            )
            val updated = when (event) {
                is ProviderSetupUiEvent.SummaryChanged -> old.copy(draft = old.draft.copy(summary = event.value))
                is ProviderSetupUiEvent.ShowQualificationForm -> old.copy(
                    showQualificationForm = event.show,
                    editingQualificationIndex = null,
                    qualificationTitle = "",
                    qualificationIssuer = "",
                    qualificationYear = "",
                    attachmentEditor = if (event.show) attachmentEditor(ProviderDocumentKind.QUALIFICATION) else null,
                    error = null
                )

                is ProviderSetupUiEvent.ShowWorkForm -> old.copy(
                    showWorkForm = event.show,
                    editingWorkIndex = null,
                    workTitle = "",
                    workDescription = "",
                    workImageUrl = "",
                    attachmentEditor = if (event.show) attachmentEditor(ProviderDocumentKind.WORK_PHOTO) else null,
                    error = null
                )

                is ProviderSetupUiEvent.QualificationTitleChanged -> old.copy(qualificationTitle = event.value)
                is ProviderSetupUiEvent.QualificationIssuerChanged -> old.copy(qualificationIssuer = event.value)
                is ProviderSetupUiEvent.QualificationYearChanged -> old.copy(qualificationYear = event.value)
                is ProviderSetupUiEvent.WorkTitleChanged -> old.copy(workTitle = event.value)
                is ProviderSetupUiEvent.WorkDescriptionChanged -> old.copy(workDescription = event.value)
                is ProviderSetupUiEvent.WorkImageUrlChanged -> old.copy(workImageUrl = event.value)
                is ProviderSetupUiEvent.EditQualification -> old.draft.qualifications.getOrNull(
                    event.index
                )?.let {
                    old.copy(
                        showQualificationForm = true, editingQualificationIndex = event.index,
                        qualificationTitle = it.title, qualificationIssuer = it.issuer,
                        qualificationYear = it.awardedYear?.toString().orEmpty(),
                        attachmentEditor = attachmentEditor(ProviderDocumentKind.QUALIFICATION, event.index),
                        error = null
                    )
                } ?: old

                is ProviderSetupUiEvent.EditWork -> old.draft.work.getOrNull(event.index)?.let {
                    old.copy(
                        showWorkForm = true, editingWorkIndex = event.index,
                        workTitle = it.title, workDescription = it.description,
                        workImageUrl = it.imageUrl.orEmpty(),
                        attachmentEditor = attachmentEditor(ProviderDocumentKind.WORK_PHOTO, event.index),
                        error = null
                    )
                } ?: old

                ProviderSetupUiEvent.AddQualification -> old.saveQualification()
                ProviderSetupUiEvent.AddWork -> old.saveWorkSample()

                is ProviderSetupUiEvent.RemoveExperienceAttachment -> old.copy(
                    attachmentEditor = old.attachmentEditor?.let { editor ->
                        editor.copy(files = editor.files.filterIndexed { index, _ -> index != event.index }, error = null)
                    }
                )

                is ProviderSetupUiEvent.RemoveQualification -> old.copy(
                    draft = old.draft.copy(
                        qualifications = old.draft.qualifications.filterIndexed { i, _ -> i != event.index })
                )

                is ProviderSetupUiEvent.RemoveWork -> old.copy(draft = old.draft.copy(work = old.draft.work.filterIndexed { i, _ -> i != event.index }))
                else -> old
            }
            val updatedFiles = when (event) {
                ProviderSetupUiEvent.AddQualification -> if (updated.error == null && updated.issues.isEmpty()) {
                    commitAttachments(files, old.attachmentEditor, ProviderDocumentKind.QUALIFICATION, old.draft.qualifications.size)
                } else files
                ProviderSetupUiEvent.AddWork -> if (updated.error == null && updated.issues.isEmpty()) {
                    commitAttachments(files, old.attachmentEditor, ProviderDocumentKind.WORK_PHOTO, old.draft.work.size)
                } else files
                is ProviderSetupUiEvent.RemoveQualification -> if (event.index in old.draft.qualifications.indices) {
                    removeEntryAttachments(files, ProviderDocumentKind.QUALIFICATION, event.index)
                } else files
                is ProviderSetupUiEvent.RemoveWork -> if (event.index in old.draft.work.indices) {
                    removeEntryAttachments(files, ProviderDocumentKind.WORK_PHOTO, event.index)
                } else files
                else -> files
            }
            state.copy(experience = updated, verification = state.verification.copy(supportingDocuments = updatedFiles))
        }
    }

    private fun ProviderExperienceState.saveQualification(): ProviderExperienceState {
        val title = qualificationTitle.trim()
        val issuer = qualificationIssuer.trim()
        val yearText = qualificationYear.trim()
        val year = yearText.toIntOrNull()
        if (title.isEmpty()) return copy(issues = listOf(SetupIssue("qualifications", Res.string.setup_error_qualification_title)), error = null)
        if (title.length > 160 || issuer.length > 160 || yearText.isNotEmpty() && (year == null || year !in 1900..9999)) {
            return copy(error = ProviderSetupError.INVALID_PORTFOLIO_ENTRY)
        }
        if (editingQualificationIndex == null && draft.qualifications.size >= 20) {
            return copy(error = ProviderSetupError.PORTFOLIO_LIMIT)
        }
        val qualifications = draft.qualifications.toMutableList()
        val item = ProviderQualification(title, issuer, year)
        val index = editingQualificationIndex
        if (index == null) qualifications.add(item) else qualifications[index] = item
        return copy(
            issues = emptyList(),
            draft = draft.copy(qualifications = qualifications.toList()),
            qualificationTitle = "",
            qualificationIssuer = "",
            qualificationYear = "",
            showQualificationForm = false,
            editingQualificationIndex = null,
            attachmentEditor = null,
            error = null
        )
    }

    private fun ProviderExperienceState.saveWorkSample(): ProviderExperienceState {
        val title = workTitle.trim()
        val description = workDescription.trim()
        val imageUrl = workImageUrl.trim().ifBlank { null }
        if (title.isEmpty()) return copy(issues = listOf(SetupIssue("previousWork", Res.string.setup_error_work_title)), error = null)
        if (description.isBlank()) return copy(issues = listOf(SetupIssue("previousWork", Res.string.setup_error_work_description)), error = null)
        if (title.length > 160 || description.length > 2000 ||
            imageUrl != null && (imageUrl.length > 2048 || !hostedWorkPhoto.matches(imageUrl))
        ) {
            return copy(error = ProviderSetupError.INVALID_PORTFOLIO_ENTRY)
        }
        if (editingWorkIndex == null && draft.work.size >= 20) {
            return copy(error = ProviderSetupError.PORTFOLIO_LIMIT)
        }
        val work = draft.work.toMutableList()
        val item = ProviderPreviousWork(title, description, imageUrl)
        val index = editingWorkIndex
        if (index == null) work.add(item) else work[index] = item
        return copy(
            issues = emptyList(),
            draft = draft.copy(work = work.toList()),
            workTitle = "",
            workDescription = "",
            workImageUrl = "",
            showWorkForm = false,
            editingWorkIndex = null,
            attachmentEditor = null,
            error = null
        )
    }

    private fun commitAttachments(
        files: List<ProviderSelectedDocument>,
        editor: ProviderAttachmentEditor?,
        kind: ProviderDocumentKind,
        nextIndex: Int
    ): List<ProviderSelectedDocument> {
        if (editor?.kind != kind) return files
        val index = editor.entryIndex ?: nextIndex
        val attached = editor.files.map { it.copy(entryIndex = index) }
        val (previous, retained) = files.partition { it.kind == kind && it.entryIndex == index }
        return if (previous == attached) files else retained + attached
    }

    private fun removeEntryAttachments(
        files: List<ProviderSelectedDocument>,
        kind: ProviderDocumentKind,
        index: Int
    ): List<ProviderSelectedDocument> = files.mapNotNull { file ->
        val entryIndex = file.entryIndex
        when {
            file.kind != kind || entryIndex == null -> file
            entryIndex == index -> null
            entryIndex > index -> file.copy(entryIndex = entryIndex - 1)
            else -> file
        }
    }

    private fun profileError(error: ProviderSetupError) {
        _uiState.update { it.copy(profile = it.profile.copy(error = error)) }
    }

    private fun saveProfile() {
        val state = _uiState.value
        if (state.profile.isSaving || state.isInitializing) return
        val form = state.profile
        if (state.initializationFailed || form.isLoading || form.loadFailed) {
            profileError(ProviderSetupError.LOAD_FAILED); return
        }
        if (form.optionsLoading || form.optionsFailed || form.districtOptions.isEmpty() || form.categoryOptions.isEmpty()) {
            profileError(ProviderSetupError.OPTIONS_FAILED); return
        }
        val years = form.experienceYears.toIntOrNull()
        val phone = normalizePhone(form.phone, form.phoneProvidedByAuth)
        val trimmedEmail = form.email.trim()
        val emailOptional = form.phoneProvidedByAuth
        val allValidCategoryIds = form.categoryOptions.flatMap { listOf(it.id) + it.subcategories.map { sub -> sub.id } }.toSet()
        val issues = buildList {
            fun invalid(field: String, resource: StringResource) { add(SetupIssue(field, resource)) }
            if (form.photo == null && !form.hasUploadedPhoto) invalid("photo", Res.string.setup_photo_required)
            if (form.fullName.isBlank()) invalid("fullName", Res.string.setup_error_name_required)
            when {
                form.dateOfBirth.isBlank() -> invalid("dateOfBirth", Res.string.setup_error_dob_required)
                !isAtLeast18YearsOld(form.dateOfBirth) -> invalid("dateOfBirth", Res.string.setup_error_dob_underage)
            }
            if (form.gender == null) invalid("gender", Res.string.setup_error_gender_required)
            if (years == null || years !in 0..80) invalid("experienceYears", Res.string.setup_error_years_invalid)
            if ((trimmedEmail.isNotEmpty() || !emailOptional) && !isValidEmail(trimmedEmail)) invalid("email", Res.string.setup_error_email_invalid)
            if (phone == null) invalid("phone", Res.string.setup_error_phone_invalid)
            when {
                form.bio.trim().length < 20 -> invalid("professionalDescription", Res.string.setup_error_bio_short)
                form.bio.trim().length > 4000 -> invalid("professionalDescription", Res.string.setup_error_bio_long)
            }
            when {
                form.pricingSummary.trim().length < 2 -> invalid("pricingSummary", Res.string.setup_error_pricing_short)
                form.pricingSummary.trim().length > 1000 -> invalid("pricingSummary", Res.string.setup_error_pricing_long)
            }
            when {
                form.serviceArea == null -> invalid("serviceArea", Res.string.setup_error_district_required)
                form.districtOptions.none { it.id == form.serviceArea.id } -> invalid("serviceArea", Res.string.setup_error_district_invalid)
            }
            when {
                form.selectedCategoryIds.isEmpty() -> invalid("categories", Res.string.setup_error_categories_required)
                form.selectedCategoryIds.any { it !in allValidCategoryIds } -> invalid("categories", Res.string.setup_error_categories_invalid)
            }
        }
        _uiState.update { it.copy(profile = it.profile.copy(issues = issues, error = null)) }
        if (issues.isNotEmpty()) return
        val area = requireNotNull(form.serviceArea)
        val coverage = form.districtOptions.filter { it.id in form.coverageAreaIds }
        val coverageText = if (form.coversAllAreas) "All Addis Ababa"
        else coverage.joinToString(", ") { it.name }
        if (coverage.isEmpty() || coverage.size != form.coverageAreaIds.size || coverageText.length !in 2..160) {
            profileError(ProviderSetupError.INVALID_COVERAGE); return
        }
        val categoryNames = form.categoryOptions
            .flatMap { listOf(it) + it.subcategories }
            .filter { it.id in form.selectedCategoryIds }
            .map { it.name }
        val effectiveSkills = (form.skills + categoryNames).distinct().filter(String::isNotBlank).ifEmpty {
            listOf(form.categoryOptions.firstOrNull { it.id == form.primaryCategoryId }?.name ?: "General")
        }
        val request = ProviderProfessionalProfile(
            form.fullName.trim(), trimmedEmail.takeIf(String::isNotBlank), phone, requireNotNull(years), effectiveSkills,
            coverageText, form.pricingSummary.trim(), form.bio.trim(),
            portfolioSummary = confirmedProfile?.portfolioSummary,
            qualifications = confirmedProfile?.qualifications,
            previousWork = confirmedProfile?.previousWork,
            dateOfBirth = form.dateOfBirth,
            gender = form.gender?.name
        )
        if ((request.portfolioSummary?.length ?: 0) > 4000) {
            profileError(ProviderSetupError.SUMMARY_TOO_LONG); return
        }
        _uiState.update { it.copy(profile = it.profile.copy(isSaving = true, issues = emptyList(), error = null)) }
        viewModelScope.launch {
            try {
                repository.saveProgress(ProviderSetupStep.PROFILE)
                if (confirmedProfileRequest != request) {
                    confirmedProfile = repository.saveProfile(request)
                    confirmedProfileRequest = request
                }
                val photo = form.photo
                if (photo != null) {
                    val rawBytes = photo.readBytes()
                    val photoExt = photo.name.substringAfterLast('.', "").lowercase().ifBlank { "jpg" }
                    val rawMime = when (photoExt) {
                        "png" -> "image/png"
                        "heic", "heif" -> "image/heic"
                        "webp" -> "image/webp"
                        else -> "image/jpeg"
                    }
                    val compressed = compressImageIfNeeded(rawBytes, "profile-photo.$photoExt", rawMime)
                    repository.uploadProfilePhoto(compressed.bytes, compressed.fileName, compressed.mimeType)
                    _uiState.update { it.copy(profile = it.profile.copy(hasUploadedPhoto = true, savedPhoto = compressed.bytes)) }
                    sessionManager.currentUser.value?.let { user ->
                        sessionManager.updateUser(user.copy(profilePhotoBytes = compressed.bytes))
                    }
                }
                if (confirmedCategoryIds != form.selectedCategoryIds) {
                    repository.saveCategories(form.selectedCategoryIds)
                    confirmedCategoryIds = form.selectedCategoryIds
                }
                repository.saveDefaults(
                    ProviderSetupDefaults(
                        form.language, area.id, area.name, form.coverageAreaIds,
                        form.experienceRange, form.primaryCategoryId, form.coversAllAreas
                    )
                )
                repository.saveProgress(ProviderSetupStep.AVAILABILITY)
                updateSession(requireNotNull(confirmedProfile))
                navigate(ProviderSetupStep.AVAILABILITY)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is ProviderSetupException && e.problem == null && (e.statusCode == 409 || e.reason == ProviderSetupException.Reason.CONFLICT)) {
                    val detail = e.detail ?: "An account already uses this phone number"
                    val isEmailConflict = detail.contains("email", ignoreCase = true)
                    _uiState.update {
                        it.copy(
                            profile = it.profile.copy(
                                phoneError = if (!isEmailConflict) detail else null,
                                emailError = if (isEmailConflict) detail else null,
                                error = null
                            )
                        )
                    }
                } else {
                    _uiState.update { it.copy(profile = it.profile.copy(issues = backendIssues(e), error = if (backendIssues(e).isEmpty()) errorFor(e) else null)) }
                }
            } finally {
                _uiState.update { it.copy(profile = it.profile.copy(isSaving = false)) }
            }
        }
    }

    private suspend fun updateSession(profile: ProviderProfessionalProfile) {
        val user = requireNotNull(sessionManager.currentUser.value)
        sessionManager.updateUser(
            user.copy(
                fullName = profile.fullName,
                email = profile.email,
                phone = profile.phone
            )
        )
    }

    private fun saveAvailability() {
        val state = _uiState.value
        if (state.initializationFailed || state.availability.isLoading || state.availability.loadFailed) return
        if (state.availability.days.any { it.enabled && it.ranges.isEmpty() }) {
            _uiState.update { it.copy(availability = it.availability.copy(error = ProviderSetupError.INVALID_AVAILABILITY)) }; return
        }
        val ranges = state.availability.days.filter { it.enabled }.flatMap { day ->
            day.ranges.map { range ->
                ProviderTimeRange(
                    day.day,
                    normalizeProviderTime(range.start).orEmpty(),
                    normalizeProviderTime(range.end).orEmpty()
                )
            }
        }
        val request = ProviderWeeklyAvailability(state.availability.available, ranges)
        if (!request.hasValidRanges()) {
            _uiState.update { it.copy(availability = it.availability.copy(error = ProviderSetupError.INVALID_AVAILABILITY)) }; return
        }
        _uiState.update {
            it.copy(
                availability = it.availability.copy(
                    isSaving = true,
                    issues = emptyList(),
                    error = null
                )
            )
        }
        viewModelScope.launch {
            try {
                if (confirmedAvailability != request) confirmedAvailability =
                    repository.saveAvailability(request)
                repository.saveProgress(ProviderSetupStep.EXPERIENCE)
                navigate(ProviderSetupStep.EXPERIENCE)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(availability = it.availability.copy(issues = backendIssues(e), error = if (backendIssues(e).isEmpty()) errorFor(e) else null)) }
            } finally {
                _uiState.update { it.copy(availability = it.availability.copy(isSaving = false)) }
            }
        }
    }

    private fun saveExperience() {
        val state = _uiState.value
        if (state.experience.attachmentEditor != null) {
            _uiState.update { it.copy(experience = it.experience.copy(error = ProviderSetupError.UNSAVED_ATTACHMENT)) }
            return
        }
        val profile = confirmedProfile
        if (profile == null) {
            _uiState.update { it.copy(experience = it.experience.copy(error = ProviderSetupError.PROFILE_REQUIRED)) }; return
        }
        val draft = state.experience.draft
        val workIssues = draft.work.mapIndexedNotNull { index, work ->
            if (work.description.isBlank()) SetupIssue("previousWork[$index].description", Res.string.setup_error_work_description) else null
        }
        if (workIssues.isNotEmpty()) {
            _uiState.update { it.copy(experience = it.experience.copy(issues = workIssues, error = null)) }
            return
        }
        val summary = draft.summary.trim()
        if (draft.qualifications.size > 20 || draft.work.size > 20) {
            _uiState.update { it.copy(experience = it.experience.copy(error = ProviderSetupError.PORTFOLIO_LIMIT)) }
            return
        }
        if (summary.length > 4000) {
            _uiState.update { it.copy(experience = it.experience.copy(error = ProviderSetupError.SUMMARY_TOO_LONG)) }; return
        }
        _uiState.update { it.copy(experience = it.experience.copy(isSaving = true, issues = emptyList(), error = null)) }
        viewModelScope.launch {
            try {
                val uploadedDraft = uploadWorkPhotos(draft).copy(summary = summary)
                val request = profile.copy(
                    portfolioSummary = summary,
                    qualifications = uploadedDraft.qualifications,
                    previousWork = uploadedDraft.work
                )
                if (request != confirmedProfile) {
                    val saved = repository.saveProfile(request)
                    if (saved.portfolioSummary.orEmpty() != summary ||
                        saved.qualifications.orEmpty() != uploadedDraft.qualifications ||
                        saved.previousWork.orEmpty() != uploadedDraft.work
                    ) {
                        _uiState.update {
                            it.copy(experience = it.experience.copy(error = ProviderSetupError.PORTFOLIO_SAVE_UNCONFIRMED))
                        }
                        return@launch
                    }
                    confirmedProfile = saved
                }
                confirmAttachmentDraft()
                repository.saveExperienceDraft(uploadedDraft)
                repository.saveProgress(ProviderSetupStep.VERIFICATION)
                navigate(ProviderSetupStep.VERIFICATION)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(experience = it.experience.copy(issues = backendIssues(e), error = if (backendIssues(e).isEmpty()) errorFor(e) else null)) }
            } finally {
                _uiState.update { it.copy(experience = it.experience.copy(isSaving = false)) }
            }
        }
    }

    private suspend fun uploadWorkPhotos(draft: ProviderExperienceDraft): ProviderExperienceDraft {
        var currentWork = draft.work
        for (index in currentWork.indices) {
            val photo = _uiState.value.verification.supportingDocuments.firstOrNull {
                it.kind == ProviderDocumentKind.WORK_PHOTO && it.entryIndex == index
            } ?: continue
            val extension = photo.name.substringAfterLast('.', "").lowercase()
            val size = photo.file.size()
            if (extension !in setOf("jpg", "jpeg", "png", "heic", "heif", "webp") || size <= 0) {
                throw ProviderSetupException(ProviderSetupException.Reason.INVALID_INPUT)
            }
            val rawBytes = photo.file.readBytes()
            val rawMime = when (extension) {
                "png" -> "image/png"
                "heic", "heif" -> "image/heic"
                "webp" -> "image/webp"
                else -> "image/jpeg"
            }
            val compressed = compressImageIfNeeded(rawBytes, photo.name, rawMime)
            if (compressed.bytes.size !in 1..5 * 1024 * 1024) {
                throw ProviderSetupException(ProviderSetupException.Reason.INVALID_INPUT)
            }
            val item = currentWork[index]
            val uploaded = repository.uploadPreviousWork(
                item.title,
                item.description,
                compressed.bytes,
                compressed.fileName,
                compressed.mimeType
            )
            currentWork = currentWork.toMutableList().apply {
                this[index] = item.copy(imageUrl = uploaded.imageUrl)
            }
            _uiState.update { state ->
                state.copy(
                    experience = state.experience.copy(draft = state.experience.draft.copy(work = currentWork)),
                    verification = state.verification.copy(
                        supportingDocuments = state.verification.supportingDocuments.filterNot {
                            it.kind == ProviderDocumentKind.WORK_PHOTO && it.entryIndex == index
                        }
                    )
                )
            }
        }
        return draft.copy(work = currentWork)
    }

    private fun selectDocument(event: ProviderSetupUiEvent.DocumentSelected) {
        try {
            val name = event.file.name
            val extension = name.substringAfterLast('.', "").lowercase()
            val size = event.file.size()
            val allowedExtensions = if (event.kind == ProviderDocumentKind.WORK_PHOTO) {
                setOf("jpg", "jpeg", "png", "heic", "heif", "webp")
            } else {
                setOf("pdf", "jpg", "jpeg", "png", "heic", "heif", "webp")
            }
            if (extension !in allowedExtensions || size <= 0 ||
                (extension == "pdf" && size > 5L * 1024 * 1024)
            ) {
                documentError(ProviderSetupError.INVALID_DOCUMENT, event.editorId); return
            }
            val document = ProviderSelectedDocument(event.kind, event.file, name, size)
            if (attachments == null) {
                acceptDocument(event, document)
            } else {
                _uiState.update { it.copy(verification = it.verification.copy(isStaging = true)) }
                viewModelScope.launch {
                    try {
                        attachmentSaveJob?.join()
                        val scopedAccess = event.file.startAccessingSecurityScopedResource()
                        val rawBytes = try { event.file.readBytes() } finally {
                            if (scopedAccess) event.file.stopAccessingSecurityScopedResource()
                        }
                        val (stagedName, stagedBytes) = if (extension == "pdf") {
                            name to sanitizePdfIfNeeded(rawBytes)
                        } else {
                            val rawMime = when (extension) {
                                "png" -> "image/png"
                                "heic", "heif" -> "image/heic"
                                "webp" -> "image/webp"
                                else -> "image/jpeg"
                            }
                            val compressed = compressImageIfNeeded(rawBytes, name, rawMime)
                            compressed.fileName to compressed.bytes
                        }
                        val id = attachmentMutex.withLock { attachments.stage(accountId, stagedName, stagedBytes) }
                        acceptDocument(event, document.copy(
                            file = PlatformFile(attachments.filePath(accountId, id)),
                            name = stagedName,
                            localFileId = id,
                            sizeBytes = stagedBytes.size.toLong()
                        ))
                        // Do not enable Continue until the new file is durably referenced.
                        confirmAttachmentDraft()
                    } catch (e: CancellationException) { throw e
                    } catch (_: IllegalArgumentException) { documentError(ProviderSetupError.INVALID_DOCUMENT, event.editorId)
                    } catch (_: Exception) { documentError(ProviderSetupError.DOCUMENT_READ_FAILED, event.editorId)
                    } finally {
                        _uiState.update { it.copy(verification = it.verification.copy(isStaging = false)) }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            documentError(ProviderSetupError.DOCUMENT_READ_FAILED, event.editorId)
        }
    }

    private fun acceptDocument(event: ProviderSetupUiEvent.DocumentSelected, document: ProviderSelectedDocument) {
        _uiState.update { state ->
            if (event.editorId != null) return@update addEditorAttachment(state, event.editorId, document)
            if (event.kind == ProviderDocumentKind.IDENTITY) state.copy(
                verification = state.verification.copy(
                    identity = document,
                    issues = emptyList(), error = null
                )
            )
            else if (event.replaceIndex != null && event.replaceIndex in state.verification.supportingDocuments.indices) {
                state.copy(verification = state.verification.copy(supportingDocuments = state.verification.supportingDocuments.mapIndexed { index, old ->
                    if (index == event.replaceIndex) document.copy(entryIndex = old.entryIndex) else old
                }, issues = emptyList(), error = null))
            } else if (state.verification.supportingDocuments.size >= 9) state.copy(
                verification = state.verification.copy(
                    error = ProviderSetupError.TOO_MANY_DOCUMENTS
                )
            )
            else state.copy(
                verification = state.verification.copy(
                    supportingDocuments = state.verification.supportingDocuments + document,
                    issues = emptyList(), error = null
                )
            )
        }
    }

    private fun addEditorAttachment(
        state: ProviderSetupUiState,
        editorId: Int,
        document: ProviderSelectedDocument
    ): ProviderSetupUiState {
        val editor = state.experience.attachmentEditor ?: return state
        if (editor.id != editorId || editor.kind != document.kind) return state

        val retainedCount = state.verification.supportingDocuments.count {
            editor.entryIndex == null || it.kind != editor.kind || it.entryIndex != editor.entryIndex
        }
        val proposed = if (editor.kind == ProviderDocumentKind.QUALIFICATION) listOf(document) else editor.files + document
        val updated = if (retainedCount + proposed.size > 9) {
            editor.copy(error = ProviderSetupError.TOO_MANY_DOCUMENTS)
        } else {
            editor.copy(files = proposed, error = null)
        }
        return state.copy(experience = state.experience.copy(attachmentEditor = updated))
    }

    private fun documentError(error: ProviderSetupError, editorId: Int? = null) {
        _uiState.update { state ->
            if (editorId == null) {
                state.copy(verification = state.verification.copy(issues = emptyList(), error = error))
            } else {
                val editor = state.experience.attachmentEditor
                if (editor?.id != editorId) state else {
                    state.copy(experience = state.experience.copy(attachmentEditor = editor.copy(error = error)))
                }
            }
        }
    }

    private fun finish() {
        val state = _uiState.value
        println(">>> [finish] Called with currentStep=${state.currentStep}, confirmedProfile=${confirmedProfile?.fullName}")
        if (confirmedProfile == null || state.currentStep != ProviderSetupStep.VERIFICATION) {
            println(">>> [finish] Early return: confirmedProfile is null (${confirmedProfile == null}) or currentStep is not VERIFICATION (${state.currentStep})")
            documentError(ProviderSetupError.PROFILE_REQUIRED); return
        }
        if (!state.profile.hasUploadedPhoto) {
            documentError(ProviderSetupError.PHOTO_REQUIRED); return
        }
        if (state.initializationFailed || state.profile.loadFailed || state.availability.loadFailed) {
            println(">>> [finish] Early return: load failed (initFailed=${state.initializationFailed}, profileLoadFailed=${state.profile.loadFailed}, availLoadFailed=${state.availability.loadFailed})")
            documentError(ProviderSetupError.LOAD_FAILED); return
        }
        if (state.verification.identity == null || state.verification.documentType.isBlank()) {
            println(">>> [finish] Early return: identity is null (${state.verification.identity == null}) or documentType is blank ('${state.verification.documentType}')")
            documentError(ProviderSetupError.ID_REQUIRED); return
        }
        _uiState.update {
            it.copy(
                verification = it.verification.copy(
                    isSubmitting = true,
                    issues = emptyList(),
                    error = null
                )
            )
        }
        viewModelScope.launch {
            try {
                confirmAttachmentDraft()
                val documents =
                    listOfNotNull(state.verification.identity) + state.verification.supportingDocuments
                println(">>> [finish] Submitting documents: count=${documents.size}")
                if (submittedDocuments != documents || submittedDocumentType != state.verification.documentType) {
                    val evidence = buildEvidence()
                    println(">>> [finish] Built evidence count=${evidence.size}. Sending submitVerification...")
                    repository.submitVerification(evidence)
                    // Retain confirmed uploads if the onboarding check or local cleanup needs retrying.
                    submittedDocuments = documents
                    submittedDocumentType = state.verification.documentType
                }
                println(">>> [finish] Sending finishSetup...")
                repository.finishSetup()
                attachmentMutex.withLock { attachments?.clear(accountId) }
                println(">>> [finish] Successfully finished setup!")
                _uiState.update { it.copy(navigation = ProviderSetupNavigation.Finished) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                println(">>> [finish] Exception during submit: ${e::class.simpleName} - ${e.message}")
                if (e is ProviderSetupException) {
                    println(">>> [finish] ProviderSetupException reason: ${e.reason}")
                }
                val issues = backendIssues(e)
                if (issues.isEmpty()) documentError(errorFor(e))
                else _uiState.update { it.copy(verification = it.verification.copy(issues = issues, error = null)) }
            } finally {
                _uiState.update { it.copy(verification = it.verification.copy(isSubmitting = false)) }
            }
        }
    }

    private fun prepareAndOpenKyc() {
        val state = _uiState.value
        if (confirmedProfile == null || state.currentStep != ProviderSetupStep.VERIFICATION) {
            documentError(ProviderSetupError.PROFILE_REQUIRED); return
        }
        if (!state.profile.hasUploadedPhoto) {
            documentError(ProviderSetupError.PHOTO_REQUIRED); return
        }
        if (state.initializationFailed || state.profile.loadFailed || state.availability.loadFailed) {
            documentError(ProviderSetupError.LOAD_FAILED); return
        }
        val supportingDocs = supportingEvidenceDocuments(state)
        if (supportingDocs.size > MAX_SUPPORTING_KYC_EVIDENCE) {
            documentError(ProviderSetupError.TOO_MANY_DOCUMENTS); return
        }
        _uiState.update {
            it.copy(
                verification = it.verification.copy(
                    isPreparingKyc = true,
                    issues = emptyList(),
                    error = null
                )
            )
        }
        viewModelScope.launch {
            try {
                confirmAttachmentDraft()
                val evidence = withContext(Dispatchers.IO) {
                    buildSupportingEvidence(supportingDocs)
                }
                _uiState.update {
                    it.copy(
                        verification = it.verification.copy(
                            isPreparingKyc = false,
                            preparedEvidence = evidence,
                            showKycFlow = true
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ProviderSetupException) {
                _uiState.update { it.copy(verification = it.verification.copy(isPreparingKyc = false)) }
                documentError(
                    if (e.reason == ProviderSetupException.Reason.INVALID_INPUT) ProviderSetupError.INVALID_DOCUMENT
                    else errorFor(e)
                )
            } catch (_: Exception) {
                _uiState.update { it.copy(verification = it.verification.copy(isPreparingKyc = false)) }
                documentError(ProviderSetupError.DOCUMENT_READ_FAILED)
            }
        }
    }

    private fun finishKycOnly(submittedInSession: Boolean) {
        if (_uiState.value.isBusy) return
        val state = _uiState.value
        val supportingDocs = supportingEvidenceDocuments(state)
        _uiState.update {
            it.copy(
                verification = it.verification.copy(
                    showKycFlow = false,
                    isSubmitting = true,
                    issues = emptyList(),
                    error = null
                )
            )
        }
        viewModelScope.launch {
            try {
                if (!submittedInSession && supportingDocs.isNotEmpty() && submittedDocuments != supportingDocs) {
                    val evidence = withContext(Dispatchers.IO) {
                        buildSupportingEvidence(supportingDocs)
                    }
                    repository.submitVerification(evidence)
                    submittedDocuments = supportingDocs
                }
                repository.finishSetup()
                attachmentMutex.withLock { attachments?.clear(accountId) }
                _uiState.update {
                    it.copy(
                        verification = it.verification.copy(preparedEvidence = emptyList()),
                        navigation = ProviderSetupNavigation.Finished
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val issues = backendIssues(e)
                if (issues.isEmpty()) documentError(errorFor(e))
                else _uiState.update { it.copy(verification = it.verification.copy(issues = issues, error = null)) }
            } finally {
                _uiState.update { it.copy(verification = it.verification.copy(isSubmitting = false)) }
            }
        }
    }

    private fun supportingEvidenceDocuments(state: ProviderSetupUiState): List<ProviderSelectedDocument> =
        state.verification.supportingDocuments.filter {
            it.kind == ProviderDocumentKind.CV || it.kind == ProviderDocumentKind.QUALIFICATION
        }

    private suspend fun buildSupportingEvidence(documents: List<ProviderSelectedDocument>): List<ProviderEvidence> =
        documents.mapIndexed { index, document ->
            prepareDocumentEvidence(
                document = document,
                type = document.kind.name,
                identifier = "supporting-evidence-$index"
            )
        }

    private suspend fun buildEvidence(): List<ProviderEvidence> {
        val state = _uiState.value.verification
        val documents = listOfNotNull(state.identity) + state.supportingDocuments
        println(">>> [buildEvidence] processing ${documents.size} documents, docType='${state.documentType}'")
        return documents.mapIndexed { index, document ->
            prepareDocumentEvidence(
                document = document,
                type = if (document.kind == ProviderDocumentKind.IDENTITY) state.documentType else document.kind.name,
                identifier = "provider-evidence-$index"
            )
        }
    }

    private suspend fun prepareDocumentEvidence(
        document: ProviderSelectedDocument,
        type: String,
        identifier: String
    ): ProviderEvidence {
        val extension = document.name.substringAfterLast('.', "").lowercase()
        val size = document.file.size()
        val allowedExtensions = if (document.kind == ProviderDocumentKind.WORK_PHOTO) {
            setOf("jpg", "jpeg", "png", "heic", "heif", "webp")
        } else {
            setOf("pdf", "jpg", "jpeg", "png", "heic", "heif", "webp")
        }
        if (extension !in allowedExtensions || size <= 0 ||
            (extension == "pdf" && size > 5L * 1024 * 1024)
        ) {
            throw ProviderSetupException(ProviderSetupException.Reason.INVALID_INPUT)
        }
        val rawBytes = document.file.readBytes()
        val detectedMime = detectDocumentMimeType(rawBytes)
            ?: throw ProviderSetupException(ProviderSetupException.Reason.INVALID_INPUT)
        if (document.kind == ProviderDocumentKind.WORK_PHOTO && detectedMime == "application/pdf") {
            throw ProviderSetupException(ProviderSetupException.Reason.INVALID_INPUT)
        }
        val normalizedName = normalizeFileNameForMime(document.name, detectedMime)
        val (finalBytes, finalName, finalMime) = if (detectedMime == "application/pdf") {
            val sanitized = try {
                sanitizePdfIfNeeded(rawBytes)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                throw ProviderSetupException(ProviderSetupException.Reason.INVALID_INPUT)
            }
            Triple(sanitized, normalizedName, "application/pdf")
        } else {
            val compressed = compressImageIfNeeded(rawBytes, normalizedName, detectedMime)
            Triple(compressed.bytes, compressed.fileName, compressed.mimeType)
        }
        if (finalBytes.size !in 1..5 * 1024 * 1024) {
            throw ProviderSetupException(ProviderSetupException.Reason.INVALID_INPUT)
        }
        return ProviderEvidence(
            type = type,
            identifier = identifier,
            fileName = finalName,
            mimeType = finalMime,
            bytes = finalBytes
        )
    }

    private fun detectDocumentMimeType(bytes: ByteArray): String? {
        if (bytes.size >= 5 &&
            bytes[0] == 0x25.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x44.toByte() && bytes[3] == 0x46.toByte() && bytes[4] == 0x2D.toByte()
        ) return "application/pdf"
        if (bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
        ) return "image/jpeg"
        if (bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte() &&
            bytes[4] == 0x0D.toByte() && bytes[5] == 0x0A.toByte() &&
            bytes[6] == 0x1A.toByte() && bytes[7] == 0x0A.toByte()
        ) return "image/png"
        if (bytes.size >= 12 &&
            bytes[0] == 0x52.toByte() && bytes[1] == 0x49.toByte() &&
            bytes[2] == 0x46.toByte() && bytes[3] == 0x46.toByte() &&
            bytes[8] == 0x57.toByte() && bytes[9] == 0x45.toByte() &&
            bytes[10] == 0x42.toByte() && bytes[11] == 0x50.toByte()
        ) return "image/webp"
        if (bytes.size >= 12 &&
            bytes[4] == 0x66.toByte() && bytes[5] == 0x74.toByte() &&
            bytes[6] == 0x79.toByte() && bytes[7] == 0x70.toByte()
        ) {
            val brand = bytes.copyOfRange(8, 12).decodeToString()
            if (brand in setOf("heic", "heix", "hevc", "hevx", "mif1", "msf1")) {
                return "image/heic"
            }
        }
        return null
    }

    private fun normalizeFileNameForMime(fileName: String, mimeType: String): String {
        val ext = when (mimeType) {
            "application/pdf" -> "pdf"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/heic" -> "heic"
            else -> "jpg"
        }
        val trimmed = fileName.trim().ifBlank { "document" }
        val dotIndex = trimmed.lastIndexOf('.')
        val base = if (dotIndex > 0) trimmed.substring(0, dotIndex) else trimmed
        return "$base.$ext"
    }

    private companion object {
        // Leave room for identity-front, optional identity-back, and selfie within the 10-file backend limit.
        const val MAX_SUPPORTING_KYC_EVIDENCE = 7
    }

    private fun navigate(step: ProviderSetupStep) {
        _uiState.update {
            it.copy(
                currentStep = step,
                navigation = ProviderSetupNavigation.Step(step)
            )
        }
        if (!_uiState.value.isInitializing) persistAttachments()
    }

    private fun ProviderWeeklyAvailability.toState() = ProviderAvailabilityState(
        available = available, isLoading = false,
        days = ProviderWeekday.entries.map { day ->
            val windows = ranges.filter { it.dayOfWeek == day }
                .map { ProviderTimeWindow(it.startTime, it.endTime) }
            ProviderDaySchedule(
                day,
                windows.isNotEmpty(),
                windows.ifEmpty { listOf(ProviderTimeWindow()) })
        }
    )

    private fun selectProfilePhoto(file: io.github.vinceglb.filekit.PlatformFile?) {
        if (file == null) {
            _uiState.update { it.copy(profile = it.profile.copy(photo = null, photoError = null)) }
            return
        }
        try {
            val extension = file.name.substringAfterLast('.', "").lowercase()
            if (extension !in setOf("jpg", "jpeg", "png", "heic", "heif", "webp") || file.size() <= 0) {
                _uiState.update { it.copy(profile = it.profile.copy(photoError = ProviderSetupError.INVALID_PHOTO)) }
                return
            }
            _uiState.update { it.copy(profile = it.profile.copy(photo = file, photoError = null)) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _uiState.update { it.copy(profile = it.profile.copy(photoError = ProviderSetupError.PHOTO_READ_FAILED)) }
        }
    }

    private fun normalizePhone(value: String, providedByAuth: Boolean): String? {
        if (providedByAuth) return value.takeIf(String::isNotBlank)
        val digits =
            value.trim().replace(" ", "").removePrefix("+251").removePrefix("251").removePrefix("0")
        return if (Regex("[1-9][0-9]{8}").matches(digits)) "+251$digits" else null
    }

    private fun backendIssues(exception: Exception): List<SetupIssue> =
        (exception as? ProviderSetupException)?.problem?.issues().orEmpty()

    private fun errorFor(exception: Exception): ProviderSetupError =
        when ((exception as? ProviderSetupException)?.reason) {
            ProviderSetupException.Reason.UNAUTHENTICATED -> ProviderSetupError.SESSION_EXPIRED
            ProviderSetupException.Reason.INVALID_INPUT -> ProviderSetupError.SAVE_FAILED
            ProviderSetupException.Reason.INVALID_RESPONSE -> ProviderSetupError.INVALID_RESPONSE
            else -> ProviderSetupError.SAVE_FAILED
        }
}
