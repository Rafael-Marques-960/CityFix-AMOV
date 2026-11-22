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
    val localPhotoUri: android.net.Uri? = null,
    val photoBytes: ByteArray? = null,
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
        if (current.isLoading) return
        val emailErr = Validators.email(current.email)
        val passErr = Validators.required(current.password)
        if (emailErr != null || passErr != null || !current.isValid) {
            _loginState.update {
                it.copy(
                    emailError = emailErr,
                    passwordError = passErr
                )
            }
            return
        }
        _loginState.update { it.copy(isLoading = true, formError = null) }

        viewModelScope.launch {
            val result = authRepository.signIn(current.email, current.password)
            result.onSuccess {
                _loginState.value = LoginUiState(isSuccess = true)
            }.onFailure {
                _loginState.update { it.copy(isLoading = false, formError = R.string.error_login_failed) }
            }
        }
    }

    fun clearLoginState() {
        _loginState.value = LoginUiState()
    }

    fun initRegister(type: ProfileType) {
        _registerState.update { current ->
            if (current.profileType != type || current.isSuccess) {
                RegisterUiState(profileType = type)
            } else {
                current
            }
        }
    }

    fun resetRegister(type: ProfileType = _registerState.value.profileType) {
        _registerState.value = RegisterUiState(profileType = type)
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
            val confirmErr = if (it.confirmPassword.isNotEmpty() && it.confirmPassword != value) {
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

    fun onRegisterPhotoSelected(uri: android.net.Uri, bytes: ByteArray) {
        _registerState.update { it.copy(localPhotoUri = uri, photoBytes = bytes) }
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

    private val _resetPasswordCodeSent = MutableStateFlow(false)
    val resetPasswordCodeSent: StateFlow<Boolean> = _resetPasswordCodeSent.asStateFlow()

    private val _resetPasswordSuccess = MutableStateFlow(false)
    val resetPasswordSuccess: StateFlow<Boolean> = _resetPasswordSuccess.asStateFlow()

    private val _resetPasswordError = MutableStateFlow<Int?>(null)
    val resetPasswordError: StateFlow<Int?> = _resetPasswordError.asStateFlow()

    fun resetPassword(email: String) {
        if (email.isBlank()) return
        val emailErr = Validators.email(email)
        if (emailErr != null) {
            _resetPasswordError.value = emailErr
            return
        }
        viewModelScope.launch {
            _resetPasswordLoading.value = true
            _resetPasswordError.value = null
            _resetPasswordSuccess.value = false

            val result = authRepository.resetPasswordForEmail(email)
            result.onSuccess {
                _resetPasswordCodeSent.value = true
            }.onFailure { e ->
                val rawMsg = e.message.orEmpty().lowercase()
                _resetPasswordError.value = when {
                    rawMsg.contains("unexpected_failure") || rawMsg.contains("error sending") ->
                        R.string.error_smtp_send_failed
                    rawMsg.contains("rate_limit") || rawMsg.contains("429") || rawMsg.contains("seconds") ->
                        R.string.error_otp_rate_limit
                    else -> R.string.error_reset_password_send
                }
            }
            _resetPasswordLoading.value = false
        }
    }

    fun completePasswordReset(email: String, code: String, newPassword: String) {
        if (email.isBlank() || code.isBlank()) return
        if (newPassword.length < 8) {
            _resetPasswordError.value = R.string.error_password_too_short
            return
        }
        viewModelScope.launch {
            _resetPasswordLoading.value = true
            _resetPasswordError.value = null
            val result = authRepository.completePasswordReset(email, code, newPassword)
            result.onSuccess {
                _resetPasswordSuccess.value = true
            }.onFailure { e ->
                val msg = e.message.orEmpty().lowercase()
                _resetPasswordError.value = when {
                    msg.contains("same_password") || msg.contains("different from the old password") ->
                        R.string.error_same_password
                    msg.contains("expired") || msg.contains("invalid") || msg.contains("otp") ||
                        msg.contains("token") || msg.contains("403") || msg.contains("400") ->
                        R.string.mfa_invalid_code
                    msg.contains("weak_password") ->
                        R.string.error_password_too_short
                    else -> R.string.error_reset_password_update
                }
            }
            _resetPasswordLoading.value = false
        }
    }

    fun clearResetPasswordState() {
        _resetPasswordLoading.value = false
        _resetPasswordCodeSent.value = false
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
        if (current.isLoading) return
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

        _registerState.update { it.copy(isLoading = true, formError = null) }
        viewModelScope.launch {
            if (!authRepository.isNifAvailable(current.profileType, current.nif)) {
                _registerState.update { it.copy(isLoading = false, nifError = R.string.error_nif_taken) }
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
                current.photoBytes?.let { bytes ->
                    authRepository.uploadAvatar(bytes).onSuccess { url ->
                        authRepository.updateProfile(
                            phone = current.phone,
                            photoUrl = url,
                            impactDetection = current.impactDetection
                        )
                    }
                }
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

    private val _mfaError = MutableStateFlow<Int?>(null)
    val mfaError: StateFlow<Int?> = _mfaError.asStateFlow()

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

    fun startOtpTimer(email: String = _otpEmail.value) {
        val target = email.trim()
        otpTimerJob?.cancel()
        val initialRemaining = authRepository.remainingOtpSeconds(target).let { if (it > 0) it else 60 }
        if (authRepository.remainingOtpSeconds(target) <= 0 && target.isNotBlank()) {
            authRepository.markOtpActive(target, initialRemaining)
        }
        _otpTimerSeconds.value = initialRemaining
        _canResendOtp.value = false
        _isOtpExpired.value = false
        otpTimerJob = viewModelScope.launch {
            while (true) {
                val rem = authRepository.remainingOtpSeconds(target)
                _otpTimerSeconds.value = rem
                if (rem <= 0) break
                kotlinx.coroutines.delay(250L)
            }
            _otpTimerSeconds.value = 0
            _isOtpExpired.value = true
            _canResendOtp.value = true
        }
    }

    fun sendEmailOtp(email: String, onSuccess: () -> Unit = {}) {
        val target = email.trim()
        if (target.isBlank() || _mfaLoading.value) return
        _otpEmail.value = target

        if (authRepository.remainingOtpSeconds(target) > 0) {
            _mfaError.value = null
            startOtpTimer(target)
            onSuccess()
            return
        }

        _mfaLoading.value = true
        _mfaError.value = null
        viewModelScope.launch {
            authRepository.sendEmailOtp(target).fold(
                onSuccess = {
                    _mfaLoading.value = false
                    startOtpTimer(target)
                    onSuccess()
                },
                onFailure = { err ->
                    _mfaLoading.value = false
                    _canResendOtp.value = true
                    val rawMsg = err.message.orEmpty().lowercase()
                    _mfaError.value = when {
                        rawMsg.contains("unexpected_failure") || rawMsg.contains("error sending") ->
                            R.string.error_smtp_send_failed
                        rawMsg.contains("otp_disabled") || rawMsg.contains("signups not allowed") || rawMsg.contains("user not found") ->
                            R.string.error_user_not_registered
                        rawMsg.contains("rate_limit") || rawMsg.contains("429") || rawMsg.contains("seconds") ->
                            R.string.error_otp_rate_limit
                        else -> R.string.error_send_otp_failed
                    }
                }
            )
        }
    }

    fun resendEmailOtp() {
        val email = _otpEmail.value
        if (email.isBlank() || _mfaLoading.value) return
        if (!_canResendOtp.value && !_isOtpExpired.value && authRepository.remainingOtpSeconds(email) > 0) {
            startOtpTimer(email)
            return
        }
        authRepository.clearActiveOtp()
        _isOtpExpired.value = false
        _canResendOtp.value = false
        _mfaError.value = null
        sendEmailOtp(email)
    }

    fun verifyEmailOtp(code: String, enable2fa: Boolean = false, onSuccess: () -> Unit = {}) {
        if (_mfaLoading.value) return
        if (_isOtpExpired.value) {
            _mfaError.value = R.string.mfa_expired
            return
        }
        val email = _otpEmail.value
        if (email.isBlank() || code.length != 6) return
        _mfaLoading.value = true
        _mfaError.value = null
        viewModelScope.launch {
            authRepository.verifyEmailOtp(email, code).fold(
                onSuccess = {
                    if (enable2fa) {
                        authRepository.setEmail2faEnabled(true)
                    }
                    _mfaLoading.value = false
                    otpTimerJob?.cancel()
                    onSuccess()
                },
                onFailure = { err ->
                    _mfaLoading.value = false
                    _mfaError.value = formatMfaError(err)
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
                    _mfaError.value = formatMfaError(err)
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
                    _mfaError.value = formatMfaError(err)
                }
            )
        }
    }

    fun verifyMfa(code: String, onSuccess: () -> Unit = {}) {
        if (_otpEmail.value.isNotBlank()) {
            verifyEmailOtp(code = code, onSuccess = onSuccess)
            return
        }
        viewModelScope.launch {
            _mfaLoading.value = true
            _mfaError.value = null
            val factorId = currentFactorId ?: authRepository.getVerifiedTotpFactorId()
            if (factorId == null) {
                _mfaLoading.value = false
                _mfaError.value = R.string.mfa_no_factor
                return@launch
            }
            authRepository.verifyMfaCode(factorId, code).fold(
                onSuccess = {
                    _mfaLoading.value = false
                    onSuccess()
                },
                onFailure = { err ->
                    _mfaLoading.value = false
                    _mfaError.value = formatMfaError(err)
                }
            )
        }
    }

    @StringRes
    private fun formatMfaError(err: Throwable): Int {
        val msg = err.message.orEmpty().lowercase()
        return if (msg.contains("expired") || msg.contains("invalid") || msg.contains("otp") || msg.contains("token") || msg.contains("403") || msg.contains("400")) {
            R.string.mfa_invalid_code
        } else {
            R.string.error_verify_otp_failed
        }
    }
}