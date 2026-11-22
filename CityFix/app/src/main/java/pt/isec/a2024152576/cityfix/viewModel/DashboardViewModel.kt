package pt.isec.a2024152576.cityfix.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.data.IncidentRepository
import pt.isec.a2024152576.cityfix.utils.GeoUtils

data class DashboardUiState(
    val totalTickets: Int = 0,
    val activeTicketsCount: Int = 0,
    val activeTicketsPercent: Int = 0,
    val avgRepairTime: String = "—",
    val nearbyMarkers: List<Pair<Double, Double>> = emptyList(),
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
            val nearby = incidentRepository.publicIncidents()
                .getOrDefault(emptyList())
                .filter { it.status.active && GeoUtils.isInsideMunicipality(it.latitude, it.longitude) }
                .map { it.latitude to it.longitude }
            incidentRepository.dashboardStats().fold(
                onSuccess = { stats ->
                    val activePct = stats.activePct ?: 0.0
                    val activeCount = kotlin.math.round((stats.total * activePct) / 100.0).toInt()
                    val avgString = stats.avgResolutionHours?.let { hours ->
                        val totalHours = hours.toLong()
                        when {
                            hours < 1.0 -> "< 1 h"
                            totalHours < 24 -> "$totalHours h"
                            else -> "${totalHours / 24} d ${totalHours % 24} h"
                        }
                    } ?: "—"

                    _state.update {
                        it.copy(
                            totalTickets = stats.total,
                            activeTicketsCount = activeCount,
                            activeTicketsPercent = activePct.toInt(),
                            avgRepairTime = avgString,
                            nearbyMarkers = nearby,
                            isLoading = false
                        )
                    }
                },
                onFailure = { err ->
                    _state.update { it.copy(nearbyMarkers = nearby, isLoading = false, error = err.message) }
                }
            )
        }
    }
}
