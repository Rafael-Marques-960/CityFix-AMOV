package pt.isec.a2024152576.cityfix.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.data.IncidentRepository
import java.time.Instant
import java.time.temporal.ChronoUnit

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
            val nearby = incidentRepository.publicIncidents().getOrDefault(emptyList()).map { it.latitude to it.longitude }
            incidentRepository.allIncidentsEntities().fold(
                onSuccess = { list ->
                    val total = list.size
                    val active = list.count { it.status.active }
                    val percent = if (total > 0) (active * 100) / total else 0

                    val resolvedWithDuration = list.filter { it.resolvedAt != null }.mapNotNull {
                        try {
                            val start = Instant.parse(it.createdAt)
                            val end = Instant.parse(it.resolvedAt)
                            ChronoUnit.HOURS.between(start, end)
                        } catch (_: Exception) {
                            null
                        }
                    }

                    val avgString = if (resolvedWithDuration.isNotEmpty()) {
                        val avgHours = resolvedWithDuration.average().toLong()
                        val days = avgHours / 24
                        val hours = avgHours % 24
                        "${days} d ${hours} h"
                    } else {
                        "3 d 4 h"
                    }

                    _state.update {
                        it.copy(
                            totalTickets = total,
                            activeTicketsCount = active,
                            activeTicketsPercent = percent,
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
