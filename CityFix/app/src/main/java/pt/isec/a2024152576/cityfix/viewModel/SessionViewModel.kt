package pt.isec.a2024152576.cityfix.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.auth.mfa.AuthenticatorAssuranceLevel
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.data.AuthRepository
import pt.isec.a2024152576.cityfix.model.Profile
import pt.isec.a2024152576.cityfix.model.ProfileStatus
import pt.isec.a2024152576.cityfix.model.ProfileType

sealed interface SessionState {
    data object Loading : SessionState
    data object Anonymous : SessionState
    data object MfaEnroll : SessionState
    data object MfaChallenge : SessionState
    data class Pending(val profile: Profile) : SessionState
    data class Rejected(val profile: Profile) : SessionState
    data class Citizen(val profile: Profile) : SessionState
    data class Operator(val profile: Profile) : SessionState
}

class SessionViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Loading)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> evaluateAuthenticatedSession()
                    is SessionStatus.NotAuthenticated -> _sessionState.value = SessionState.Anonymous
                    is SessionStatus.Initializing -> Unit
                    is SessionStatus.RefreshFailure -> {
                        if (authRepository.currentUserId() != null) {
                            evaluateAuthenticatedSession()
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            kotlinx.coroutines.delay(2500)
            if (_sessionState.value == SessionState.Loading) {
                _sessionState.value = SessionState.Anonymous
            }
        }
    }

    fun evaluateAuthenticatedSession() {
        viewModelScope.launch {
            if (authRepository.needsMfaChallenge() ||
                (authRepository.isEmail2faEnabled() && !authRepository.email2faVerifiedInSession)
            ) {
                _sessionState.value = SessionState.MfaChallenge
                return@launch
            }
            val profile = authRepository.getCurrentProfile()
            if (profile == null) {
                // Do not call authRepository.signOut() when offline or when profile cannot be fetched
                if (_sessionState.value == SessionState.Loading) {
                    _sessionState.value = SessionState.Anonymous
                }
                return@launch
            }

            when (profile.status) {
                ProfileStatus.PENDING -> _sessionState.value = SessionState.Pending(profile)
                ProfileStatus.REJECTED -> _sessionState.value = SessionState.Rejected(profile)
                ProfileStatus.ACTIVE -> {
                    when (profile.profileType) {
                        ProfileType.CITIZEN -> _sessionState.value = SessionState.Citizen(profile)
                        ProfileType.OPERATOR -> _sessionState.value = SessionState.Operator(profile)
                    }
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _sessionState.value = SessionState.Anonymous
        }
    }
}