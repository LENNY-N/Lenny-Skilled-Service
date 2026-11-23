package org.lenny.project.home.presentation.servicedetails

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.lenny.project.core.db.DistrictDao
import org.lenny.project.home.domain.model.HomeCategory
import org.lenny.project.home.domain.repository.CustomerHomeRepository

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
            repository.observeCategories().collect { categories ->
                _uiState.update { current ->
                    val resolvedCategory = current.category.ifBlank {
                        categories.firstOrNull()?.name.orEmpty()
                    }
                    val services = getServicesForCategory(resolvedCategory, categories)
                    val resolvedService = current.service.ifBlank {
                        services.firstOrNull().orEmpty()
                    }
                    current.copy(
                        categories = categories,
                        category = resolvedCategory,
                        availableServices = services,
                        service = resolvedService,
                        isLoadingCategories = false
                    )
                }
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

    fun takeNavigation(): ServiceDetailsNavigation? =
        _uiState.getAndUpdate { it.copy(navigation = null) }.navigation

    fun onEvent(event: ServiceDetailsUiEvent) {
        when (event) {
            is ServiceDetailsUiEvent.InitDraft -> {
                if (!initialized) {
                    initialized = true
                    _uiState.update { current ->
                        val initialCat = event.draft.category.ifBlank {
                            current.categories.firstOrNull()?.name.orEmpty()
                        }
                        val services = getServicesForCategory(initialCat, current.categories)
                        val initialService = event.draft.service.ifBlank {
                            services.firstOrNull().orEmpty()
                        }
                        current.copy(
                            title = event.draft.title,
                            category = initialCat,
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
                val draft = _uiState.value.toJobDraft()
                _uiState.update {
                    it.copy(
                        budgetMin = draft.budgetMin,
                        budgetMax = draft.budgetMax,
                        navigation = ServiceDetailsNavigation.MatchingProviders(draft)
                    )
                }
            }
            ServiceDetailsUiEvent.PostJobClicked -> {
                val draft = _uiState.value.toJobDraft()
                _uiState.update {
                    it.copy(
                        budgetMin = draft.budgetMin,
                        budgetMax = draft.budgetMax,
                        navigation = ServiceDetailsNavigation.PostJobDetails(draft)
                    )
                }
            }
            ServiceDetailsUiEvent.BackClicked -> {
                _uiState.update { it.copy(navigation = ServiceDetailsNavigation.Back) }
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
