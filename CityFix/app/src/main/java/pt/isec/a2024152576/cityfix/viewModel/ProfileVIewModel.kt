package pt.isec.a2024152576.cityfix.viewmodel

import android.net.Uri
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
import pt.isec.a2024152576.cityfix.model.ProfileType
import pt.isec.a2024152576.cityfix.utils.Validators

data class ProfileUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val profileType: ProfileType = ProfileType.CITIZEN,
    val name: String = "",
    val nif: String = "",
    val email: String = "",
    val phone: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val photoUrl: String? = null,
    val localPhotoUri: Uri? = null,
    val impactDetection: Boolean = false,
    val isMfaEnabled: Boolean = false,
    val isSaveSuccess: Boolean = false,
    @StringRes val errorRes: Int? = null,
    @StringRes val phoneError: Int? = null
)

class ProfileViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    private var hasLoaded = false

    init {
        loadProfile()
    }

    fun loadProfile(force: Boolean = false) {
        if (hasLoaded && !force) {
            viewModelScope.launch {
                val hasMfa = authRepository.isEmail2faEnabled() || authRepository.getVerifiedTotpFactorId() != null
                _state.update { it.copy(isMfaEnabled = hasMfa) }
            }
            return
        }
        hasLoaded = true
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorRes = null) }
            val profile = authRepository.getCurrentProfile()
            if (profile != null) {
                val hasMfa = authRepository.isEmail2faEnabled() || authRepository.getVerifiedTotpFactorId() != null
                _state.update {
                    it.copy(
                        isLoading = false,
                        profileType = profile.profileType,
                        name = profile.name,
                        nif = profile.nif,
                        email = profile.email,
                        phone = profile.phone,
                        latitude = profile.latitude,
                        longitude = profile.longitude,
                        photoUrl = profile.photoUrl,
                        impactDetection = profile.impactDetection,
                        isMfaEnabled = hasMfa
                    )
                }
            } else {
                hasLoaded = false
                _state.update { it.copy(isLoading = false, errorRes = R.string.error_load_profile) }
            }
        }
    }

    fun onPhoneChange(phone: String) {
        _state.update { it.copy(phone = phone, phoneError = null, isSaveSuccess = false) }
    }

    fun onPhotoPicked(uri: Uri, photoBytes: ByteArray) {
        _state.update { it.copy(localPhotoUri = uri, isSaving = true, errorRes = null, isSaveSuccess = false) }
        viewModelScope.launch {
            authRepository.uploadAvatar(photoBytes).onSuccess { uploadedUrl ->
                val current = _state.value
                authRepository.updateProfile(
                    phone = current.phone.trim(),
                    photoUrl = uploadedUrl,
                    impactDetection = current.impactDetection
                ).onSuccess {
                    _state.update {
                        it.copy(
                            isSaving = false,
                            photoUrl = uploadedUrl,
                            localPhotoUri = null,
                            isSaveSuccess = true
                        )
                    }
                }.onFailure {
                    _state.update { it.copy(isSaving = false, errorRes = R.string.error_save_profile) }
                }
            }.onFailure {
                _state.update { it.copy(isSaving = false, errorRes = R.string.error_upload_avatar) }
            }
        }
    }

    fun onImpactDetectionChange(enabled: Boolean) {
        _state.update { it.copy(impactDetection = enabled, isSaveSuccess = false) }
    }

    fun disableMfa() {
        viewModelScope.launch {
            authRepository.setEmail2faEnabled(false)
            authRepository.unenrollMfa()
            _state.update { it.copy(isMfaEnabled = false) }
        }
    }

    fun saveProfile() {
        val currentPhone = _state.value.phone.trim()
        val phoneErr = Validators.phone(currentPhone)
        if (phoneErr != null) {
            _state.update { it.copy(phoneError = phoneErr) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorRes = null, isSaveSuccess = false) }

            val result = authRepository.updateProfile(
                phone = currentPhone,
                photoUrl = _state.value.photoUrl,
                impactDetection = _state.value.impactDetection
            )

            result.onSuccess {
                _state.update {
                    it.copy(
                        isSaving = false,
                        localPhotoUri = null,
                        isSaveSuccess = true
                    )
                }
            }.onFailure {
                _state.update { it.copy(isSaving = false, errorRes = R.string.error_save_profile) }
            }
        }
    }
}