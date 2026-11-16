package pt.isec.a2024152576.cityfix.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.data.AuthRepository
import pt.isec.a2024152576.cityfix.utils.GeoUtils
import pt.isec.a2024152576.cityfix.utils.ImageUtils
import pt.isec.a2024152576.cityfix.utils.Validators

data class ProfileUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val name: String = "",
    val nif: String = "",
    val email: String = "",
    val phone: String = "",
    val locationLabel: String = "",
    val photoUrl: String? = null,
    val localPhotoUri: Uri? = null,
    val impactDetection: Boolean = false,
    val isMfaEnabled: Boolean = false,
    val isSaveSuccess: Boolean = false,
    val errorMessage: String? = null,
    val phoneError: Int? = null
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            val profile = authRepository.getCurrentProfile()
            if (profile != null) {
                var locText = ""
                if (profile.latitude != null && profile.longitude != null) {
                    val address = GeoUtils.findAddressFromCoordinates(context, profile.latitude, profile.longitude)
                    locText = address ?: "${profile.latitude}, ${profile.longitude}"
                }

                _state.update {
                    it.copy(
                        isLoading = false,
                        name = profile.name,
                        nif = profile.nif,
                        email = profile.email,
                        phone = profile.phone,
                        locationLabel = locText.ifBlank { "Coimbra" },
                        photoUrl = profile.photoUrl,
                        impactDetection = profile.impactDetection
                    )
                }
            } else {
                _state.update { it.copy(isLoading = false, errorMessage = "Failed to load profile") }
            }
        }
    }

    fun onPhoneChange(phone: String) {
        _state.update { it.copy(phone = phone, phoneError = null, isSaveSuccess = false) }
    }

    fun onPhotoPicked(uri: Uri) {
        _state.update { it.copy(localPhotoUri = uri, isSaveSuccess = false) }
    }

    fun onImpactDetectionChange(enabled: Boolean) {
        _state.update { it.copy(impactDetection = enabled, isSaveSuccess = false) }
    }

    fun saveProfile() {
        val currentPhone = _state.value.phone.trim()
        val phoneErr = Validators.phone(currentPhone)
        if (phoneErr != null) {
            _state.update { it.copy(phoneError = phoneErr) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null, isSaveSuccess = false) }

            var finalPhotoUrl = _state.value.photoUrl
            val localUri = _state.value.localPhotoUri
            if (localUri != null) {
                try {
                    val bytes = ImageUtils.scaledJpeg(context, localUri, ImageUtils.FULL_SIZE, 80)
                    val uploadResult = authRepository.uploadAvatar(bytes)
                    uploadResult.onSuccess { uploadedUrl ->
                        finalPhotoUrl = uploadedUrl
                    }.onFailure {
                        _state.update { s -> s.copy(isSaving = false, errorMessage = "Failed to upload avatar photo") }
                        return@launch
                    }
                } catch (_: Exception) {
                    _state.update { s -> s.copy(isSaving = false, errorMessage = "Failed to process photo") }
                    return@launch
                }
            }

            val result = authRepository.updateProfile(
                phone = currentPhone,
                photoUrl = finalPhotoUrl,
                impactDetection = _state.value.impactDetection
            )

            result.onSuccess {
                _state.update { it.copy(isSaving = false, photoUrl = finalPhotoUrl, localPhotoUri = null, isSaveSuccess = true) }
            }.onFailure { e ->
                _state.update { it.copy(isSaving = false, errorMessage = e.localizedMessage ?: "Failed to save profile") }
            }
        }
    }
}