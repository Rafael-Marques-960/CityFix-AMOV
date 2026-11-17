package pt.isec.a2024152576.cityfix.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.data.IncidentRepository
import pt.isec.a2024152576.cityfix.ui.components.MapPin
import java.time.Instant
import java.time.temporal.ChronoUnit

data class DashboardUiState(
    val totalTickets: Int = 0,
    val activeTicketsCount: Int = 0,
    val activeTicketsPercent: Int = 0,
    val avgRepairTime: String = "—",
    val nearbyPins: List<MapPin> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class DashboardViewModel(
    private val incidentRepository: IncidentRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            incidentRepository.dashboardStats().fold(
                onSuccess = { stats ->
                    val activeCount = kotlin.math.round((stats.total * stats.activePct) / 100.0).toInt()
                    val avgString = stats.avgResolutionHours?.let { hours ->
                        val totalHours = hours.toLong()
                        "${totalHours / 24} d ${totalHours % 24} h"
                    } ?: "—"

                    val pins = incidentRepository.publicIncidents()
                        .getOrDefault(emptyList())
                        .filter { it.status.active }
                        .map { MapPin(it.latitude, it.longitude, it.categoryName ?: it.situation.name) }

                    _state.update {
                        it.copy(
                            totalTickets = stats.total,
                            activeTicketsCount = activeCount,
                            activeTicketsPercent = stats.activePct.toInt(),
                            avgRepairTime = avgString,
                            nearbyPins = pins,
                            isLoading = false
                        )
                    }
                },
                onFailure = { err ->
                    _state.update { it.copy(isLoading = false, error = err.message) }
                }
            )
        }
    }
}
