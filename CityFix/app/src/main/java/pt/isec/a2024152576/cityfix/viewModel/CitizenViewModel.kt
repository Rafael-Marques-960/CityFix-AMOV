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
import pt.isec.a2024152576.cityfix.data.AuthRepository
import pt.isec.a2024152576.cityfix.model.Profile
import pt.isec.a2024152576.cityfix.model.ProfileStatus

data class CitizensUiState(
    val isLoading: Boolean = true,
    val pendingCitizens: List<Profile> = emptyList(),
    val activatingId: String? = null,
    @StringRes val errorRes: Int? = null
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
            _state.update { it.copy(isLoading = true, errorRes = null) }
            val list = authRepository.getPendingCitizens()
            _state.update { it.copy(isLoading = false, pendingCitizens = list) }
        }
    }

    fun activateCitizen(citizenId: String) {
        updateStatus(citizenId, ProfileStatus.ACTIVE)
    }

    fun rejectCitizen(citizenId: String) {
        updateStatus(citizenId, ProfileStatus.REJECTED)
    }

    private fun updateStatus(citizenId: String, status: ProfileStatus) {
        viewModelScope.launch {
            _state.update { it.copy(activatingId = citizenId, errorRes = null) }
            authRepository.setCitizenStatus(citizenId, status).onSuccess {
                _state.update { s ->
                    s.copy(
                        activatingId = null,
                        pendingCitizens = s.pendingCitizens.filter { it.id != citizenId }
                    )
                }
            }.onFailure {
                _state.update { it.copy(activatingId = null, errorRes = R.string.error_citizen_action) }
            }
        }
    }
}