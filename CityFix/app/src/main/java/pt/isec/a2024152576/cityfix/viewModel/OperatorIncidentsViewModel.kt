package pt.isec.a2024152576.cityfix.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.data.IncidentRepository
import pt.isec.a2024152576.cityfix.model.Incident
import pt.isec.a2024152576.cityfix.model.IncidentFilter
import pt.isec.a2024152576.cityfix.model.IncidentStatus

data class OperatorIncidentsUiState(
    val allIncidents: List<Incident> = emptyList(),
    val filter: IncidentFilter = IncidentFilter.ALL,
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedIncident: Incident? = null
) {
    val filteredIncidents: List<Incident>
        get() = when (filter) {
            IncidentFilter.ALL -> allIncidents
            else -> allIncidents.filter { it.status in filter.statuses }
        }
}

class OperatorIncidentsViewModel(
    private val incidentRepository: IncidentRepository
) : ViewModel() {

    private val _state = MutableStateFlow(OperatorIncidentsUiState())
    val state: StateFlow<OperatorIncidentsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            incidentRepository.allIncidentsEntities().fold(
                onSuccess = { list ->
                    _state.update { it.copy(allIncidents = list, isLoading = false) }
                },
                onFailure = { err ->
                    _state.update { it.copy(isLoading = false, error = err.message) }
                }
            )
        }
    }

    fun onFilterChange(filter: IncidentFilter) {
        _state.update { it.copy(filter = filter) }
    }

    fun onSelectIncident(incident: Incident?) {
        _state.update { it.copy(selectedIncident = incident) }
    }

    fun onUpdateStatus(id: Long, newStatus: IncidentStatus) {
        viewModelScope.launch {
            _state.update { current ->
                val updated = current.allIncidents.map {
                    if (it.id == id) it.copy(status = newStatus) else it
                }
                current.copy(
                    allIncidents = updated,
                    selectedIncident = null
                )
            }
            incidentRepository.updateStatus(id, newStatus).onFailure {
                refresh()
            }
        }
    }
}
