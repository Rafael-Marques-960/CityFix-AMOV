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
            it.copy(
                password = value,
                confirmPassword = value,
                passwordError = passErr,
                confirmPasswordError = null,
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

    private val _resetPasswordLoading = MutableStateFlow(false)
    val resetPasswordLoading: StateFlow<Boolean> = _resetPasswordLoading.asStateFlow()

    private val _resetPasswordSuccess = MutableStateFlow(false)
    val resetPasswordSuccess: StateFlow<Boolean> = _resetPasswordSuccess.asStateFlow()

    private val _resetPasswordError = MutableStateFlow<String?>(null)
    val resetPasswordError: StateFlow<String?> = _resetPasswordError.asStateFlow()

    fun resetPassword(email: String) {
        if (email.isBlank()) return
        viewModelScope.launch {
            _resetPasswordLoading.value = true
            _resetPasswordError.value = null
            _resetPasswordSuccess.value = false

            val result = authRepository.resetPasswordForEmail(email)
            result.onSuccess {
                _resetPasswordSuccess.value = true
            }.onFailure { e ->
                _resetPasswordError.value = e.localizedMessage ?: "Failed to send reset link"
            }
            _resetPasswordLoading.value = false
        }
    }

    fun clearResetPasswordState() {
        _resetPasswordLoading.value = false
        _resetPasswordSuccess.value = false
        _resetPasswordError.value = null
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
        if (current.name.isBlank() || current.email.isBlank() || current.phone.isBlank() ||
            current.nif.isBlank() || current.password.isBlank()) {
            _registerState.update { it.copy(formError = R.string.error_fill_all_fields) }
            return
        }
        if (current.profileType == ProfileType.CITIZEN && (current.latitude == null || current.longitude == null)) {
            _registerState.update { it.copy(formError = R.string.error_location_required) }
            return
        }
        if (!current.isValid) {
            _registerState.update { it.copy(formError = R.string.error_register_failed) }
            return
        }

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

    private val _mfaLoading = MutableStateFlow(false)
    val mfaLoading: StateFlow<Boolean> = _mfaLoading.asStateFlow()

    private val _mfaError = MutableStateFlow<String?>(null)
    val mfaError: StateFlow<String?> = _mfaError.asStateFlow()

    private val _mfaSecretKey = MutableStateFlow("")
    val mfaSecretKey: StateFlow<String> = _mfaSecretKey.asStateFlow()

    private val _otpEmail = MutableStateFlow("")
    val otpEmail: StateFlow<String> = _otpEmail.asStateFlow()

    private val _otpTimerSeconds = MutableStateFlow(60)
    val otpTimerSeconds: StateFlow<Int> = _otpTimerSeconds.asStateFlow()

    private val _canResendOtp = MutableStateFlow(false)
    val canResendOtp: StateFlow<Boolean> = _canResendOtp.asStateFlow()

    private val _isOtpExpired = MutableStateFlow(false)
    val isOtpExpired: StateFlow<Boolean> = _isOtpExpired.asStateFlow()

    private var currentFactorId: String? = null
    private var otpTimerJob: kotlinx.coroutines.Job? = null

    fun startOtpTimer() {
        otpTimerJob?.cancel()
        _otpTimerSeconds.value = 60
        _canResendOtp.value = false
        _isOtpExpired.value = false
        otpTimerJob = viewModelScope.launch {
            for (sec in 59 downTo 0) {
                kotlinx.coroutines.delay(1000)
                _otpTimerSeconds.value = sec
            }
            _isOtpExpired.value = true
            _canResendOtp.value = true
        }
    }

    fun sendEmailOtp(email: String, onSuccess: () -> Unit = {}) {
        val target = email.trim()
        if (target.isBlank()) return
        _otpEmail.value = target
        viewModelScope.launch {
            _mfaLoading.value = true
            _mfaError.value = null
            authRepository.sendEmailOtp(target).fold(
                onSuccess = {
                    _mfaLoading.value = false
                    startOtpTimer()
                    onSuccess()
                },
                onFailure = { err ->
                    _mfaLoading.value = false
                    val rawMsg = err.message.orEmpty()
                    _mfaError.value = when {
                        rawMsg.contains("unexpected_failure") || rawMsg.contains("Error sending magic link") ->
                            "Falha de envio SMTP. O Resend gratuito apenas envia para o email associado à tua conta Resend."
                        rawMsg.contains("otp_disabled") || rawMsg.contains("Signups not allowed") ->
                            "Utilizador não registado na plataforma."
                        else -> err.localizedMessage ?: "Erro ao enviar código por email"
                    }
                }
            )
        }
    }

    fun resendEmailOtp() {
        val email = _otpEmail.value
        if (email.isNotBlank()) {
            sendEmailOtp(email)
        }
    }

    fun verifyEmailOtp(code: String, onSuccess: () -> Unit = {}) {
        if (_isOtpExpired.value) {
            _mfaError.value = "Código expirado. Por favor solicite um novo código."
            return
        }
        val email = _otpEmail.value
        if (email.isBlank() || code.length != 6) return
        viewModelScope.launch {
            _mfaLoading.value = true
            _mfaError.value = null
            authRepository.verifyEmailOtp(email, code).fold(
                onSuccess = {
                    _mfaLoading.value = false
                    otpTimerJob?.cancel()
                    onSuccess()
                },
                onFailure = { err ->
                    _mfaLoading.value = false
                    _mfaError.value = err.message
                }
            )
        }
    }

    fun clearOtp() {
        otpTimerJob?.cancel()
        _otpEmail.value = ""
        _otpTimerSeconds.value = 60
        _canResendOtp.value = false
        _isOtpExpired.value = false
        _mfaError.value = null
    }

    fun startMfaEnroll() {
        viewModelScope.launch {
            _mfaLoading.value = true
            _mfaError.value = null
            authRepository.enrollTotp().fold(
                onSuccess = { factor ->
                    currentFactorId = factor.id
                    _mfaSecretKey.value = factor.data.secret
                    _mfaLoading.value = false
                },
                onFailure = { err ->
                    _mfaLoading.value = false
                    _mfaError.value = err.message
                }
            )
        }
    }

    fun confirmMfaEnroll(code: String, onSuccess: () -> Unit = {}) {
        val factorId = currentFactorId ?: return
        viewModelScope.launch {
            _mfaLoading.value = true
            _mfaError.value = null
            authRepository.verifyMfaCode(factorId, code).fold(
                onSuccess = {
                    _mfaLoading.value = false
                    onSuccess()
                },
                onFailure = { err ->
                    _mfaLoading.value = false
                    _mfaError.value = err.message
                }
            )
        }
    }

    fun verifyMfa(code: String, onSuccess: () -> Unit = {}) {
        if (_otpEmail.value.isNotBlank()) {
            verifyEmailOtp(code, onSuccess)
            return
        }
        val factorId = currentFactorId ?: "default"
        viewModelScope.launch {
            _mfaLoading.value = true
            _mfaError.value = null
            authRepository.verifyMfaCode(factorId, code).fold(
                onSuccess = {
                    _mfaLoading.value = false
                    onSuccess()
                },
                onFailure = { err ->
                    _mfaLoading.value = false
                    _mfaError.value = err.message
                }
            )
        }
    }
}