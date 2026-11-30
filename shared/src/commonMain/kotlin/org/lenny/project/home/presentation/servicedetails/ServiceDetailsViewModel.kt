package org.lenny.project.home.presentation.servicedetails

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.lenny.project.core.db.DistrictDao
import org.lenny.project.home.domain.model.HomeCategory
import org.lenny.project.home.domain.repository.CustomerHomeRepository
import org.lenny.project.jobs.domain.model.serviceLocationAddress
import org.lenny.project.jobs.domain.model.serviceLocationLink

class ServiceDetailsViewModel(
    private val repository: CustomerHomeRepository,
    private val districtDao: DistrictDao? = null
) : ViewModel() {

    private val defaultDistricts = listOf(
        "Bole",
        "Kirkos",
        "Yeka",
        "Nifas Silk",
        "Arada",
        "Lideta",
        "Kolfe Keranio",
        "Akaki Kality",
        "Gullele",
        "Addis Ketema"
    )

    private val _uiState = MutableStateFlow(
        ServiceDetailsUiState(
            isLoadingCategories = true,
            availableDistricts = defaultDistricts
        )
    )
    val uiState: StateFlow<ServiceDetailsUiState> = _uiState.asStateFlow()

    private var initialized = false

    init {
        viewModelScope.launch {
            repository.observeCategories()
                .catch { error ->
                    if (error is CancellationException) throw error
                    _uiState.update { it.copy(isLoadingCategories = false, categoriesLoadFailed = true) }
                }
                .collect { categories ->
                    if (categories.isEmpty() && _uiState.value.isLoadingCategories) refreshCategories()
                    else updateCategories(categories)
                }
        }

        if (districtDao != null) {
            viewModelScope.launch {
                districtDao.observeAll().collect { districts ->
                    val districtNames = districts.map { it.name }.filter(String::isNotBlank)
                    if (districtNames.isNotEmpty()) {
                        _uiState.update { current ->
                            current.copy(availableDistricts = districtNames)
                        }
                    }
                }
            }
        }
    }

    private fun updateCategories(categories: List<HomeCategory>) {
        _uiState.update { current ->
            val selected = categories.firstOrNull { it.id == current.categoryId }
                ?: categories.firstOrNull { it.name.equals(current.category, true) || it.englishName.equals(current.category, true) }
                ?: categories.firstOrNull()
            val name = selected?.name.orEmpty()
            val services = getServicesForCategory(name, categories)
            current.copy(
                categories = categories,
                category = name,
                categoryId = selected?.id.orEmpty(),
                availableServices = if (selected == null) emptyList() else services,
                service = current.service.takeIf { it in services }
                    ?: services.firstOrNull().orEmpty().takeIf { selected != null }.orEmpty(),
                isLoadingCategories = false,
                categoriesLoadFailed = false
            )
        }
    }

    private suspend fun refreshCategories() {
        _uiState.update { it.copy(isLoadingCategories = true, categoriesLoadFailed = false) }
        try {
            updateCategories(repository.getCategories())
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            _uiState.update { it.copy(isLoadingCategories = false, categoriesLoadFailed = true) }
        }
    }

    private val navigationEffects = Channel<ServiceDetailsNavigation>(Channel.BUFFERED)
    val effects = navigationEffects.receiveAsFlow()

    fun onEvent(event: ServiceDetailsUiEvent) {
        when (event) {
            ServiceDetailsUiEvent.ContinueClicked -> _uiState.update { current ->
                if (current.canContinue && current.step != ServiceDetailsStep.ADDITIONAL) {
                    current.copy(step = ServiceDetailsStep.entries[current.step.ordinal + 1])
                } else current
            }
            ServiceDetailsUiEvent.RetryCategories -> if (!_uiState.value.isLoadingCategories) {
                viewModelScope.launch { refreshCategories() }
            }
            is ServiceDetailsUiEvent.InitDraft -> {
                if (!initialized) {
                    initialized = true
                    _uiState.update { current ->
                        val initialCat = event.draft.category.ifBlank {
                            current.categories.firstOrNull()?.name.orEmpty()
                        }
                        val selected = current.categories.firstOrNull { it.id == event.draft.categoryId }
                            ?: current.categories.firstOrNull { it.name.equals(initialCat, true) || it.englishName.equals(initialCat, true) }
                        val services = getServicesForCategory(selected?.name ?: initialCat, current.categories)
                        val initialService = event.draft.service.ifBlank {
                            services.firstOrNull().orEmpty()
                        }
                        current.copy(
                            title = event.draft.title,
                            category = selected?.name ?: initialCat,
                            categoryId = selected?.id ?: event.draft.categoryId,
                            service = initialService,
                            availableServices = services,
                            tags = event.draft.tags,
                            description = event.draft.description,
                            preferredDate = event.draft.preferredDate.ifBlank { "Tomorrow" },
                            timeWindow = event.draft.timeWindow.ifBlank { "8:00 AM – 11:00 AM" },
                            urgency = event.draft.urgency.ifBlank { "Normal" },
                            budgetMin = event.draft.budgetMin.ifBlank { "800" },
                            budgetMax = event.draft.budgetMax.ifBlank { "1200" },
                            area = event.draft.area.ifBlank { "Bole, Addis Ababa" },
                            instructions = event.draft.instructions,
                            exactLocation = serviceLocationAddress(event.draft.exactLocation),
                            mapsLink = event.draft.locationUrl ?: serviceLocationLink(event.draft.exactLocation).orEmpty(),
                            mapsOpenFailed = false,
                            photos = event.draft.photos,
                            isPostJob = event.isPostJob,
                            aiPrefilled = event.draft.aiPrefilled
                        )
                    }
                }
            }
            is ServiceDetailsUiEvent.TitleChanged -> _uiState.update { it.copy(title = event.title) }
            is ServiceDetailsUiEvent.CategoryChanged -> {
                val services = getServicesForCategory(event.category, _uiState.value.categories)
                _uiState.update { current ->
                    current.copy(
                        category = event.category,
                        categoryId = current.categories.firstOrNull { it.name == event.category }?.id.orEmpty(),
                        availableServices = services,
                        service = services.firstOrNull().orEmpty(),
                        tags = emptyList(),
                        aiPrefilled = false
                    )
                }
            }
            is ServiceDetailsUiEvent.ServiceChanged -> _uiState.update {
                it.copy(service = event.service)
            }
            is ServiceDetailsUiEvent.TagAdded -> _uiState.update {
                if (event.tag !in it.tags) it.copy(tags = it.tags + event.tag) else it
            }
            is ServiceDetailsUiEvent.TagRemoved -> _uiState.update {
                it.copy(tags = it.tags - event.tag)
            }
            is ServiceDetailsUiEvent.DescriptionChanged -> _uiState.update { it.copy(description = event.description) }
            is ServiceDetailsUiEvent.DateChanged -> _uiState.update { it.copy(preferredDate = event.date) }
            is ServiceDetailsUiEvent.TimeWindowChanged -> _uiState.update { it.copy(timeWindow = event.timeWindow) }
            is ServiceDetailsUiEvent.UrgencyChanged -> {
                _uiState.update { current ->
                    if (event.urgency == "Urgent") {
                        current.copy(
                            urgency = "Urgent",
                            preferredDate = "Today",
                            showDatePicker = false
                        )
                    } else {
                        current.copy(
                            urgency = "Normal",
                            preferredDate = if (current.preferredDate == "Today") "Tomorrow" else current.preferredDate
                        )
                    }
                }
            }
            is ServiceDetailsUiEvent.BudgetMinChanged -> _uiState.update { it.copy(budgetMin = event.budgetMin) }
            is ServiceDetailsUiEvent.BudgetMaxChanged -> _uiState.update { it.copy(budgetMax = event.budgetMax) }
            is ServiceDetailsUiEvent.AreaChanged -> _uiState.update { it.copy(area = event.area, showAreaPicker = false) }
            is ServiceDetailsUiEvent.ExactLocationChanged -> _uiState.update { it.copy(exactLocation = event.address) }
            is ServiceDetailsUiEvent.MapsLinkChanged -> _uiState.update { it.copy(mapsLink = event.link) }
            is ServiceDetailsUiEvent.MapsOpenResult -> _uiState.update { it.copy(mapsOpenFailed = !event.opened) }
            is ServiceDetailsUiEvent.InstructionsChanged -> _uiState.update { it.copy(instructions = event.instructions) }
            is ServiceDetailsUiEvent.PhotoAdded -> _uiState.update { it.copy(photos = it.photos + event.photo) }
            is ServiceDetailsUiEvent.PhotoRemoved -> _uiState.update {
                it.copy(photos = it.photos.filterNot { p -> p.id == event.photoId })
            }
            is ServiceDetailsUiEvent.SetDatePickerVisible -> _uiState.update { it.copy(showDatePicker = event.visible) }
            is ServiceDetailsUiEvent.SetTimePickerVisible -> _uiState.update { it.copy(showTimePicker = event.visible) }
            is ServiceDetailsUiEvent.SetAreaPickerVisible -> _uiState.update { it.copy(showAreaPicker = event.visible) }
            ServiceDetailsUiEvent.ChangeAreaClicked -> {
                _uiState.update { it.copy(showAreaPicker = true) }
            }
            ServiceDetailsUiEvent.FindProvidersClicked -> {
                if (!_uiState.value.canSubmit || _uiState.value.step != ServiceDetailsStep.ADDITIONAL) return
                val draft = _uiState.value.toJobDraft()
                _uiState.update {
                    it.copy(
                        budgetMin = draft.budgetMin,
                        budgetMax = draft.budgetMax
                    )
                }
                navigationEffects.trySend(ServiceDetailsNavigation.MatchingProviders(draft))
            }
            ServiceDetailsUiEvent.PostJobClicked -> {
                if (!_uiState.value.canSubmit) return
                val draft = _uiState.value.toJobDraft()
                _uiState.update {
                    it.copy(
                        budgetMin = draft.budgetMin,
                        budgetMax = draft.budgetMax
                    )
                }
                navigationEffects.trySend(ServiceDetailsNavigation.PostJobDetails(draft))
            }
            ServiceDetailsUiEvent.BackClicked -> {
                if (_uiState.value.step == ServiceDetailsStep.DESCRIPTION) {
                    navigationEffects.trySend(ServiceDetailsNavigation.Back)
                } else {
                    _uiState.update { current ->
                        current.copy(
                            step = ServiceDetailsStep.entries[current.step.ordinal - 1],
                            showDatePicker = false, showTimePicker = false, showAreaPicker = false
                        )
                    }
                }
            }
        }
    }

    private fun getServicesForCategory(categoryName: String, categories: List<HomeCategory>): List<String> {
        val matched = categories.firstOrNull {
            it.name.equals(categoryName, ignoreCase = true) || it.englishName.equals(categoryName, ignoreCase = true)
        }
        if (matched != null && matched.subServices.isNotEmpty()) {
            return matched.subServices
        }
        return when (categoryName.lowercase().trim()) {
            "plumbing" -> listOf(
                "Pipe Leak Repair",
                "Drain Cleaning & Unclogging",
                "Faucet & Sink Installation",
                "Toilet Repair & Installation",
                "Water Heater Repair",
                "General Plumbing"
            )
            "electrical" -> listOf(
                "Wiring & Circuit Repair",
                "Lighting & Fixture Installation",
                "Circuit Breaker Repair",
                "Outlet & Switch Replacement",
                "Appliance Hookup",
                "General Electrical"
            )
            "cleaning" -> listOf(
                "Deep Home Cleaning",
                "Standard Maintenance Cleaning",
                "Move-In / Move-Out Cleaning",
                "Carpet & Upholstery Cleaning",
                "Window Cleaning"
            )
            "appliances" -> listOf(
                "Refrigerator & Freezer Repair",
                "Washing Machine & Dryer Repair",
                "Oven & Stove Repair",
                "Microwave Repair",
                "General Appliance Repair"
            )
            "painting" -> listOf(
                "Interior Room Painting",
                "Exterior House Painting",
                "Drywall Patching & Plaster Repair",
                "Fence & Deck Staining"
            )
            "carpentry" -> listOf(
                "Furniture Assembly & Repair",
                "Door & Lock Installation",
                "Cabinet Repair & Installation",
                "Wood Flooring Repair"
            )
            else -> listOf(
                "General Service",
                "Inspection & Repair",
                "Installation",
                "Maintenance"
            )
        }
    }
}
