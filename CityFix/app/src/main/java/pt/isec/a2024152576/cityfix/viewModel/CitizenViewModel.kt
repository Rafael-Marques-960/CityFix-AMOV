package pt.isec.a2024152576.cityfix.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.data.AuthRepository
import pt.isec.a2024152576.cityfix.model.Profile

data class CitizensUiState(
    val isLoading: Boolean = true,
    val pendingCitizens: List<Profile> = emptyList(),
    val activatingId: String? = null,
    val errorMessage: String? = null
)

class CitizensViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CitizensUiState())
    val state: StateFlow<CitizensUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            val list = authRepository.getPendingCitizens()
            _state.update { it.copy(isLoading = false, pendingCitizens = list) }
        }
    }

    fun activateCitizen(citizenId: String) {
        viewModelScope.launch {
            _state.update { it.copy(activatingId = citizenId) }
            val result = authRepository.activateCitizen(citizenId)
            result.onSuccess {
                _state.update { s ->
                    s.copy(
                        activatingId = null,
                        pendingCitizens = s.pendingCitizens.filter { it.id != citizenId }
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(activatingId = null, errorMessage = e.localizedMessage ?: "Failed to activate") }
            }
        }
    }
}