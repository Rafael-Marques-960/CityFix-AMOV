package pt.isec.a2024152576.cityfix.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.data.IncidentRepository
import pt.isec.a2024152576.cityfix.model.Incident
import pt.isec.a2024152576.cityfix.model.IncidentFilter

data class MyIncidentsUiState(
    val incidents: List<Incident> = emptyList(),
    val filter: IncidentFilter = IncidentFilter.ALL,
    val isLoading: Boolean = false,
    @StringRes val error: Int? = null
) {
    val visibleIncidents: List<Incident>
        get() = incidents.filter { it.status in filter.statuses }
}

class MyIncidentsViewModel(
    private val incidentRepository: IncidentRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MyIncidentsUiState())
    val state: StateFlow<MyIncidentsUiState> = _state.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            incidentRepository.myIncidents()
                .onSuccess { list -> _state.update { it.copy(incidents = list, isLoading = false, error = null) } }
                .onFailure { _state.update { it.copy(isLoading = false, error = R.string.error_load_incidents) } }
        }
    }

    fun onFilterChange(filter: IncidentFilter) = _state.update { it.copy(filter = filter) }
}
