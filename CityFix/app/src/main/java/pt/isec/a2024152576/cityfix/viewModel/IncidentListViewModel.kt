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
import pt.isec.a2024152576.cityfix.model.IncidentFilter
import pt.isec.a2024152576.cityfix.model.IncidentSummary

data class IncidentListUiState(
    val incidents: List<IncidentSummary> = emptyList(),
    val filter: IncidentFilter = IncidentFilter.ALL,
    val isLoading: Boolean = false,
    @StringRes val error: Int? = null
) {
    val visibleIncidents: List<IncidentSummary>
        get() = incidents.filter { it.status in filter.statuses }
}

class IncidentListViewModel(
    private val load: suspend () -> Result<List<IncidentSummary>>
) : ViewModel() {

    private val _state = MutableStateFlow(IncidentListUiState())
    val state: StateFlow<IncidentListUiState> = _state.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            load()
                .onSuccess { list -> _state.update { it.copy(incidents = list, isLoading = false, error = null) } }
                .onFailure { _state.update { it.copy(isLoading = false, error = R.string.error_load_incidents) } }
        }
    }

    fun onFilterChange(filter: IncidentFilter) = _state.update { it.copy(filter = filter) }
}
