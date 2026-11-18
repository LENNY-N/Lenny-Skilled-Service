package org.lenny.project.setup.presentation.providerprofile

import org.lenny.project.setup.presentation.providerprofile.components.*

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.size
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.domain.validation.isValidEmail
import org.lenny.project.setup.domain.model.*
import org.lenny.project.setup.domain.repository.ProviderSetupRepository

class ProviderSetupViewModel(
    private val repository: ProviderSetupRepository,
    private val sessionManager: SessionManager
) : ViewModel() {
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
        if (_uiState.value.isBusy) return
        when (event) {
            is ProviderSetupUiEvent.PhotoChanged -> selectProfilePhoto(event.file)
            ProviderSetupUiEvent.PhotoSelectionFailed -> _uiState.update {
                it.copy(profile = it.profile.copy(photoError = ProviderSetupError.PHOTO_READ_FAILED))
            }
            ProviderSetupUiEvent.RetryOptions -> loadOptions()
            ProviderSetupUiEvent.ProfileContinueClicked -> saveProfile()
            ProviderSetupUiEvent.AvailabilityContinueClicked -> saveAvailability()
            ProviderSetupUiEvent.ExperienceContinueClicked -> saveExperience()
            ProviderSetupUiEvent.VerificationSubmitClicked -> finish(skip = false)
            ProviderSetupUiEvent.VerificationSkipClicked -> finish(skip = true)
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

            is ProviderSetupUiEvent.DocumentPickerFailed -> documentError(ProviderSetupError.DOCUMENT_READ_FAILED)
            is ProviderSetupUiEvent.LanguageChanged -> {
                if (event.value in setOf("en", "am")) {
                    updateProfile { it.copy(language = event.value) }
                    loadOptions()
                }
            }

            else -> updateForm(event)
        }
    }

    private fun load() {
        if (initializationJob?.isActive == true) return
        _uiState.update { it.copy(isInitializing = true, initializationFailed = false) }
        initializationJob = viewModelScope.launch {
            try {
                val user = requireNotNull(sessionManager.currentUser.value)
                val defaults = repository.getDefaults()
                val draft = repository.getExperienceDraft()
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
                        experience = it.experience.copy(draft = draft, error = null),
                        currentStep = progress.step ?: ProviderSetupStep.PROFILE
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
                                experienceRange = ProviderExperienceRange.forYears(profile?.experienceYears, defaults.experienceRange),
                                primaryCategoryId = defaults.primaryCategoryId?.takeIf { it in categories }
                                    ?: categories.sorted().firstOrNull(),
                                skills = profile?.skills.orEmpty(),
                                coversAllAreas = defaults.coversAllAreas || profile?.serviceArea == "All Addis Ababa",
                                pricingSummary = profile?.pricingSummary.orEmpty(),
                                bio = profile?.professionalDescription.orEmpty(),
                                selectedCategoryIds = categories,
                                isLoading = false,
                                loadFailed = false,
                                error = null
                            ),
                            experience = state.experience.copy(
                                draft = if (draft == ProviderExperienceDraft()) {
                                    ProviderExperienceDraft(summary = profile?.portfolioSummary.orEmpty())
                                } else draft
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
                            coverageAreaIds = (if (state.profile.coversAllAreas) districts.map { it.id }.toSet() else state.profile.coverageAreaIds)
                                .intersect(districts.map { it.id }.toSet())
                                .ifEmpty {
                                    if (confirmedProfile?.serviceArea == "All Addis Ababa") districts.map { it.id }.toSet()
                                    else districts.filter { it.name in confirmedProfile?.serviceArea.orEmpty().split(", ") }.map { it.id }.toSet()
                                }.ifEmpty { state.profile.serviceArea?.id?.takeIf { id -> districts.any { it.id == id } }?.let(::setOf).orEmpty() },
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

    private fun updateProfile(edit: (ProviderProfileState) -> ProviderProfileState) {
        _uiState.update { it.copy(profile = edit(it.profile).copy(error = null)) }
    }

    private fun updateForm(event: ProviderSetupUiEvent) {
        when (event) {
            is ProviderSetupUiEvent.NameChanged -> updateProfile { it.copy(fullName = event.value) }
            is ProviderSetupUiEvent.EmailChanged -> updateProfile {
                if (it.emailProvidedByAuth) it else it.copy(
                    email = event.value
                )
            }

            is ProviderSetupUiEvent.PhoneChanged -> updateProfile {
                if (it.phoneProvidedByAuth) it else it.copy(
                    phone = event.value
                )
            }

            is ProviderSetupUiEvent.DistrictChanged -> updateProfile {
                if (event.value in it.districtOptions) it.copy(
                    serviceArea = event.value,
                    coverageAreaIds = it.coverageAreaIds.ifEmpty { setOf(event.value.id) }
                ) else it
            }

            is ProviderSetupUiEvent.CategoryChanged -> updateProfile {
                if (it.categoryOptions.none { category -> category.id == event.id }) it else {
                    val ids = if (event.id in it.selectedCategoryIds) it.selectedCategoryIds - event.id
                        else if (it.selectedCategoryIds.size < 20) it.selectedCategoryIds + event.id else it.selectedCategoryIds
                    it.copy(selectedCategoryIds = ids, primaryCategoryId = it.primaryCategoryId?.takeIf { id -> id in ids } ?: ids.firstOrNull())
                }
            }

            is ProviderSetupUiEvent.PrimaryCategoryChanged -> updateProfile {
                if (it.categoryOptions.any { category -> category.id == event.id }) {
                    it.copy(primaryCategoryId = event.id, selectedCategoryIds = setOf(event.id))
                } else it
            }
            is ProviderSetupUiEvent.CoverageChanged -> updateProfile {
                if (event.ids.all { id -> it.districtOptions.any { area -> area.id == id } }) {
                    it.copy(coverageAreaIds = event.ids.toSet(), coversAllAreas = false)
                } else it
            }
            is ProviderSetupUiEvent.AllCoverageChanged -> updateProfile {
                it.copy(coversAllAreas = event.selected,
                    coverageAreaIds = if (event.selected) it.districtOptions.map { area -> area.id }.toSet() else emptySet())
            }
            is ProviderSetupUiEvent.ExperienceRangeChanged -> updateProfile {
                val existing = it.experienceYears.toIntOrNull()
                it.copy(experienceRange = event.range,
                    experienceYears = existing?.takeIf(event.range::contains)?.toString() ?: event.range.minimum.toString())
            }
            is ProviderSetupUiEvent.SkillsChanged -> updateProfile {
                it.copy(
                    skills = event.value.map(
                        String::trim
                    ).filter(String::isNotBlank).distinct().take(30)
                )
            }

            is ProviderSetupUiEvent.ExperienceYearsChanged -> updateProfile {
                it.copy(
                    experienceYears = event.value,
                    experienceRange = ProviderExperienceRange.forYears(event.value.toIntOrNull(), it.experienceRange)
                )
            }

            is ProviderSetupUiEvent.PricingChanged -> updateProfile { it.copy(pricingSummary = event.value) }
            is ProviderSetupUiEvent.BioChanged -> updateProfile { it.copy(bio = event.value) }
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
                        error = null
                    )
                )
            }

            else -> editExperience(event)
        }
    }

    private fun editAvailability(edit: (ProviderAvailabilityState) -> ProviderAvailabilityState) {
        _uiState.update { it.copy(availability = edit(it.availability).copy(error = null)) }
    }

    private fun editExperience(event: ProviderSetupUiEvent) {
        _uiState.update { state ->
            val old = state.experience
            val updated = when (event) {
                is ProviderSetupUiEvent.SummaryChanged -> old.copy(draft = old.draft.copy(summary = event.value))
                is ProviderSetupUiEvent.ShowQualificationForm -> old.copy(
                    showQualificationForm = event.show,
                    editingQualificationIndex = null
                )

                is ProviderSetupUiEvent.ShowWorkForm -> old.copy(
                    showWorkForm = event.show,
                    editingWorkIndex = null
                )

                is ProviderSetupUiEvent.QualificationTitleChanged -> old.copy(qualificationTitle = event.value)
                is ProviderSetupUiEvent.QualificationIssuerChanged -> old.copy(qualificationIssuer = event.value)
                is ProviderSetupUiEvent.WorkTitleChanged -> old.copy(workTitle = event.value)
                is ProviderSetupUiEvent.WorkDescriptionChanged -> old.copy(workDescription = event.value)
                is ProviderSetupUiEvent.EditQualification -> old.draft.qualifications.getOrNull(
                    event.index
                )?.let {
                    old.copy(
                        showQualificationForm = true, editingQualificationIndex = event.index,
                        qualificationTitle = it.title, qualificationIssuer = it.issuer
                    )
                } ?: old

                is ProviderSetupUiEvent.EditWork -> old.draft.work.getOrNull(event.index)?.let {
                    old.copy(
                        showWorkForm = true, editingWorkIndex = event.index,
                        workTitle = it.title, workDescription = it.description
                    )
                } ?: old

                ProviderSetupUiEvent.AddQualification -> if (old.qualificationTitle.isBlank()) old.copy(
                    error = ProviderSetupError.REQUIRED_FIELDS
                ) else old.copy(
                    draft = old.draft.copy(
                        qualifications = old.draft.qualifications.toMutableList().also {
                            val item = ProviderQualification(
                                old.qualificationTitle.trim(),
                                old.qualificationIssuer.trim()
                            )
                            val index = old.editingQualificationIndex
                            if (index != null && index in it.indices) it[index] = item else it.add(
                                item
                            )
                        }.toList()
                    ),
                    qualificationTitle = "",
                    qualificationIssuer = "",
                    showQualificationForm = false,
                    error = null
                )

                ProviderSetupUiEvent.AddWork -> if (old.workTitle.isBlank()) old.copy(error = ProviderSetupError.REQUIRED_FIELDS) else old.copy(
                    draft = old.draft.copy(work = old.draft.work.toMutableList().also {
                        val item =
                            ProviderPreviousWork(old.workTitle.trim(), old.workDescription.trim())
                        val index = old.editingWorkIndex
                        if (index != null && index in it.indices) it[index] = item else it.add(item)
                    }.toList()),
                    workTitle = "", workDescription = "", showWorkForm = false, error = null
                )

                is ProviderSetupUiEvent.RemoveQualification -> old.copy(
                    draft = old.draft.copy(
                        qualifications = old.draft.qualifications.filterIndexed { i, _ -> i != event.index })
                )

                is ProviderSetupUiEvent.RemoveWork -> old.copy(draft = old.draft.copy(work = old.draft.work.filterIndexed { i, _ -> i != event.index }))
                else -> old
            }
            state.copy(experience = updated)
        }
    }

    private fun profileError(error: ProviderSetupError) {
        _uiState.update { it.copy(profile = it.profile.copy(error = error)) }
    }

    private fun saveProfile() {
        val state = _uiState.value
        val form = state.profile
        if (state.initializationFailed || form.isLoading || form.loadFailed) {
            profileError(ProviderSetupError.LOAD_FAILED); return
        }
        if (form.optionsLoading || form.optionsFailed || form.districtOptions.isEmpty() || form.categoryOptions.isEmpty()) {
            profileError(ProviderSetupError.OPTIONS_FAILED); return
        }
        val years = form.experienceYears.toIntOrNull()
        if (years == null || years !in 0..80) {
            profileError(ProviderSetupError.INVALID_EXPERIENCE); return
        }
        val phone = normalizePhone(form.phone, form.phoneProvidedByAuth)
        if (!isValidEmail(form.email.trim()) ||
            (form.phone.isNotBlank() && phone == null) ||
            (!form.emailProvidedByAuth && !form.phoneProvidedByAuth && phone == null)
        ) {
            profileError(ProviderSetupError.INVALID_CONTACT); return
        }
        if (form.fullName.isBlank() || form.bio.trim().length !in 20..4000 || form.pricingSummary.trim().length !in 2..1000 ||
            form.serviceArea !in form.districtOptions || form.selectedCategoryIds.isEmpty() ||
            form.selectedCategoryIds.any { id -> form.categoryOptions.none { it.id == id } }
        ) {
            profileError(ProviderSetupError.REQUIRED_FIELDS); return
        }
        val area = requireNotNull(form.serviceArea)
        val coverage = form.districtOptions.filter { it.id in form.coverageAreaIds }
        val coverageText = if (form.coversAllAreas) "All Addis Ababa"
            else coverage.joinToString(", ") { it.name }
        if (coverage.isEmpty() || coverage.size != form.coverageAreaIds.size || coverageText.length !in 2..160) {
            profileError(ProviderSetupError.INVALID_COVERAGE); return
        }
        val request = ProviderProfessionalProfile(
            form.fullName.trim(), form.email.trim(), phone, years, form.skills,
            coverageText, form.pricingSummary.trim(), form.bio.trim(),
            state.experience.draft.portfolioSummary().takeIf(String::isNotBlank)
        )
        if ((request.portfolioSummary?.length ?: 0) > 4000) {
            profileError(ProviderSetupError.SUMMARY_TOO_LONG); return
        }
        _uiState.update { it.copy(profile = it.profile.copy(isSaving = true, error = null)) }
        viewModelScope.launch {
            try {
                repository.saveProgress(ProviderSetupStep.PROFILE)
                if (confirmedProfileRequest != request) {
                    confirmedProfile = repository.saveProfile(request)
                    confirmedProfileRequest = request
                }
                if (confirmedCategoryIds != form.selectedCategoryIds) {
                    repository.saveCategories(form.selectedCategoryIds)
                    confirmedCategoryIds = form.selectedCategoryIds
                }
                repository.saveDefaults(ProviderSetupDefaults(
                    form.language, area.id, area.name, form.coverageAreaIds,
                    form.experienceRange, form.primaryCategoryId, form.coversAllAreas
                ))
                updateSession(requireNotNull(confirmedProfile))
                repository.saveProgress(ProviderSetupStep.AVAILABILITY)
                navigate(ProviderSetupStep.AVAILABILITY)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(profile = it.profile.copy(error = errorFor(e))) }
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
                _uiState.update { it.copy(availability = it.availability.copy(error = errorFor(e))) }
            } finally {
                _uiState.update { it.copy(availability = it.availability.copy(isSaving = false)) }
            }
        }
    }

    private fun saveExperience() {
        val state = _uiState.value
        val profile = confirmedProfile
        if (profile == null) {
            _uiState.update { it.copy(experience = it.experience.copy(error = ProviderSetupError.PROFILE_REQUIRED)) }; return
        }
        val summary = state.experience.draft.portfolioSummary()
        if (summary.length > 4000) {
            _uiState.update { it.copy(experience = it.experience.copy(error = ProviderSetupError.SUMMARY_TOO_LONG)) }; return
        }
        _uiState.update { it.copy(experience = it.experience.copy(isSaving = true, error = null)) }
        viewModelScope.launch {
            try {
                val request = profile.copy(portfolioSummary = summary.takeIf(String::isNotBlank))
                if (request != confirmedProfile) confirmedProfile = repository.saveProfile(request)
                repository.saveExperienceDraft(state.experience.draft)
                repository.saveProgress(ProviderSetupStep.VERIFICATION)
                navigate(ProviderSetupStep.VERIFICATION)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(experience = it.experience.copy(error = errorFor(e))) }
            } finally {
                _uiState.update { it.copy(experience = it.experience.copy(isSaving = false)) }
            }
        }
    }

    private fun selectDocument(event: ProviderSetupUiEvent.DocumentSelected) {
        try {
            val name = event.file.name
            val extension = name.substringAfterLast('.', "").lowercase()
            val size = event.file.size()
            if (extension !in setOf("pdf", "jpg", "jpeg", "png") || size !in 1..5L * 1024 * 1024 ||
                (event.kind == ProviderDocumentKind.WORK_PHOTO && extension == "pdf")
            ) {
                documentError(ProviderSetupError.INVALID_DOCUMENT); return
            }
            val document = ProviderSelectedDocument(event.kind, event.file, name, size)
            _uiState.update { state ->
                if (event.kind == ProviderDocumentKind.IDENTITY) state.copy(
                    verification = state.verification.copy(
                        identity = document,
                        error = null
                    )
                )
                else if (event.replaceIndex != null && event.replaceIndex in state.verification.supportingDocuments.indices) {
                    state.copy(verification = state.verification.copy(supportingDocuments = state.verification.supportingDocuments.mapIndexed { index, old ->
                        if (index == event.replaceIndex) document else old
                    }, error = null))
                } else if (state.verification.supportingDocuments.size >= 9) state.copy(
                    verification = state.verification.copy(
                        error = ProviderSetupError.TOO_MANY_DOCUMENTS
                    )
                )
                else state.copy(
                    verification = state.verification.copy(
                        supportingDocuments = state.verification.supportingDocuments + document,
                        error = null
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            documentError(ProviderSetupError.DOCUMENT_READ_FAILED)
        }
    }

    private fun documentError(error: ProviderSetupError) {
        _uiState.update { it.copy(verification = it.verification.copy(error = error)) }
    }

    private fun finish(skip: Boolean) {
        val state = _uiState.value
        if (confirmedProfile == null || state.currentStep != ProviderSetupStep.VERIFICATION) {
            documentError(ProviderSetupError.PROFILE_REQUIRED); return
        }
        if (state.initializationFailed || state.profile.loadFailed || state.availability.loadFailed) {
            documentError(ProviderSetupError.LOAD_FAILED); return
        }
        if (!skip && (state.verification.identity == null || state.verification.documentType.isBlank())) {
            documentError(ProviderSetupError.ID_REQUIRED); return
        }
        _uiState.update {
            it.copy(
                verification = it.verification.copy(
                    isSubmitting = true,
                    error = null
                )
            )
        }
        viewModelScope.launch {
            try {
                val documents = listOfNotNull(state.verification.identity) + state.verification.supportingDocuments
                if (!skip && (submittedDocuments != documents || submittedDocumentType != state.verification.documentType)) {
                    repository.submitVerification(buildEvidence())
                    // Retain confirmed uploads if the onboarding check or local cleanup needs retrying.
                    submittedDocuments = documents
                    submittedDocumentType = state.verification.documentType
                }
                repository.finishSetup()
                _uiState.update { it.copy(navigation = ProviderSetupNavigation.Finished) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                documentError(errorFor(e))
            } finally {
                _uiState.update { it.copy(verification = it.verification.copy(isSubmitting = false)) }
            }
        }
    }

    private suspend fun buildEvidence(): List<ProviderEvidence> {
        val state = _uiState.value.verification
        val documents = listOfNotNull(state.identity) + state.supportingDocuments
        return documents.mapIndexed { index, document ->
            val extension = document.name.substringAfterLast('.').lowercase()
            if (extension !in setOf("pdf", "jpg", "jpeg", "png") ||
                (document.kind == ProviderDocumentKind.WORK_PHOTO && extension == "pdf") ||
                document.file.size() !in 1..5L * 1024 * 1024
            ) throw ProviderSetupException(ProviderSetupException.Reason.INVALID_INPUT)
            val bytes = document.file.readBytes()
            if (bytes.size !in 1..5 * 1024 * 1024) {
                throw ProviderSetupException(ProviderSetupException.Reason.INVALID_INPUT)
            }
            ProviderEvidence(
                type = if (document.kind == ProviderDocumentKind.IDENTITY) state.documentType else document.kind.name,
                identifier = "provider-evidence-$index",
                fileName = "provider-evidence-$index.$extension",
                mimeType = when (extension) {
                    "pdf" -> "application/pdf"; "png" -> "image/png"; else -> "image/jpeg"
                },
                bytes = bytes
            )
        }
    }

    private fun navigate(step: ProviderSetupStep) {
        _uiState.update {
            it.copy(
                currentStep = step,
                navigation = ProviderSetupNavigation.Step(step)
            )
        }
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
            if (extension !in setOf("jpg", "jpeg", "png") || file.size() !in 1..5L * 1024 * 1024) {
                _uiState.update { it.copy(profile = it.profile.copy(photoError = ProviderSetupError.INVALID_PHOTO)) }
                return
            }
            _uiState.update { it.copy(profile = it.profile.copy(photo = file, photoError = null)) }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) {
            _uiState.update { it.copy(profile = it.profile.copy(photoError = ProviderSetupError.PHOTO_READ_FAILED)) }
        }
    }

    private fun normalizePhone(value: String, providedByAuth: Boolean): String? {
        if (providedByAuth) return value.takeIf(String::isNotBlank)
        val digits =
            value.trim().replace(" ", "").removePrefix("+251").removePrefix("251").removePrefix("0")
        return if (Regex("[1-9][0-9]{8}").matches(digits)) "+251$digits" else null
    }

    private fun errorFor(exception: Exception): ProviderSetupError =
        when ((exception as? ProviderSetupException)?.reason) {
            ProviderSetupException.Reason.UNAUTHENTICATED -> ProviderSetupError.SESSION_EXPIRED
            ProviderSetupException.Reason.INVALID_INPUT -> ProviderSetupError.REQUIRED_FIELDS
            ProviderSetupException.Reason.INVALID_RESPONSE -> ProviderSetupError.INVALID_RESPONSE
            else -> ProviderSetupError.SAVE_FAILED
        }
}
