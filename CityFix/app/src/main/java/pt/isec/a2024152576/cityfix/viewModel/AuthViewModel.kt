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
import pt.isec.a2024152576.cityfix.model.ProfileType
import pt.isec.a2024152576.cityfix.utils.Validators

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    @StringRes val emailError: Int? = null,
    @StringRes val passwordError: Int? = null,
    val isLoading: Boolean = false,
    @StringRes val formError: Int? = null,
    val isSuccess: Boolean = false
) {
    val isValid: Boolean
        get() = email.isNotBlank() && password.isNotBlank() && emailError == null && passwordError == null
}

data class RegisterUiState(
    val profileType: ProfileType = ProfileType.CITIZEN,
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val nif: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val impactDetection: Boolean = false,
    @StringRes val nameError: Int? = null,
    @StringRes val emailError: Int? = null,
    @StringRes val phoneError: Int? = null,
    @StringRes val nifError: Int? = null,
    @StringRes val passwordError: Int? = null,
    @StringRes val confirmPasswordError: Int? = null,
    @StringRes val locationError: Int? = null,
    val isLoading: Boolean = false,
    @StringRes val formError: Int? = null,
    val isSuccess: Boolean = false
) {
    val isValid: Boolean
        get() = name.isNotBlank() && email.isNotBlank() && phone.isNotBlank() &&
                nif.isNotBlank() && password.isNotBlank() && confirmPassword.isNotBlank() &&
                nameError == null && emailError == null && phoneError == null &&
                nifError == null && passwordError == null && confirmPasswordError == null &&
                (profileType == ProfileType.OPERATOR || (latitude != null && longitude != null && locationError == null))
}

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _loginState = MutableStateFlow(LoginUiState())
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    private val _registerState = MutableStateFlow(RegisterUiState())
    val registerState: StateFlow<RegisterUiState> = _registerState.asStateFlow()

    fun onLoginEmailChange(value: String) {
        _loginState.update {
            it.copy(
                email = value,
                emailError = Validators.email(value),
                formError = null
            )
        }
    }

    fun onLoginPasswordChange(value: String) {
        _loginState.update {
            it.copy(
                password = value,
                passwordError = Validators.required(value),
                formError = null
            )
        }
    }

    fun login() {
        val current = _loginState.value
        if (!current.isValid) return

        viewModelScope.launch {
            _loginState.update { it.copy(isLoading = true, formError = null) }
            val result = authRepository.signIn(current.email, current.password)
            result.onSuccess {
                _loginState.update { it.copy(isLoading = false, isSuccess = true) }
            }.onFailure {
                _loginState.update { it.copy(isLoading = false, formError = R.string.error_login_failed) }
            }
        }
    }

    fun initRegister(type: ProfileType) {
        _registerState.update { RegisterUiState(profileType = type) }
    }

    fun onRegisterNameChange(value: String) {
        _registerState.update {
            it.copy(
                name = value,
                nameError = Validators.required(value),
                formError = null
            )
        }
    }

    fun onRegisterEmailChange(value: String) {
        val error = if (_registerState.value.profileType == ProfileType.OPERATOR) {
            Validators.operatorEmail(value)
        } else {
            Validators.email(value)
        }
        _registerState.update {
            it.copy(
                email = value,
                emailError = error,
                formError = null
            )
        }
    }

    fun onRegisterPhoneChange(value: String) {
        _registerState.update {
            it.copy(
                phone = value,
                phoneError = Validators.phone(value),
                formError = null
            )
        }
    }

    fun onRegisterNifChange(value: String) {
        _registerState.update {
            it.copy(
                nif = value,
                nifError = Validators.nif(value),
                formError = null
            )
        }
    }

    fun onRegisterPasswordChange(value: String) {
        _registerState.update {
            val passErr = Validators.password(value)
            val confirmErr = if (it.confirmPassword.isNotEmpty() && value != it.confirmPassword) {
                R.string.error_passwords_do_not_match
            } else null
            it.copy(
                password = value,
                passwordError = passErr,
                confirmPasswordError = confirmErr,
                formError = null
            )
        }
    }

    fun onRegisterConfirmPasswordChange(value: String) {
        _registerState.update {
            val confirmErr = if (value != it.password) R.string.error_passwords_do_not_match else null
            it.copy(
                confirmPassword = value,
                confirmPasswordError = confirmErr,
                formError = null
            )
        }
    }

    fun onRegisterLocationSelected(lat: Double, lng: Double) {
        _registerState.update {
            it.copy(
                latitude = lat,
                longitude = lng,
                locationError = null,
                formError = null
            )
        }
    }

    fun onRegisterImpactDetectionChange(value: Boolean) {
        _registerState.update { it.copy(impactDetection = value) }
    }

    fun register() {
        val current = _registerState.value
        if (!current.isValid) return

        viewModelScope.launch {
            _registerState.update { it.copy(isLoading = true, formError = null) }

            val nifAvailable = authRepository.isNifAvailable(current.profileType, current.nif)
            if (!nifAvailable) {
                _registerState.update {
                    it.copy(isLoading = false, nifError = R.string.error_nif_taken)
                }
                return@launch
            }

            val result = if (current.profileType == ProfileType.CITIZEN) {
                authRepository.signUpCitizen(
                    name = current.name,
                    email = current.email,
                    phone = current.phone,
                    nif = current.nif,
                    password = current.password,
                    latitude = current.latitude ?: 0.0,
                    longitude = current.longitude ?: 0.0,
                    impactDetection = current.impactDetection
                )
            } else {
                authRepository.signUpOperator(
                    name = current.name,
                    email = current.email,
                    phone = current.phone,
                    nif = current.nif,
                    password = current.password
                )
            }

            result.onSuccess {
                _registerState.update { it.copy(isLoading = false, isSuccess = true) }
            }.onFailure {
                _registerState.update {
                    it.copy(isLoading = false, formError = R.string.error_register_failed)
                }
            }
        }
    }
}