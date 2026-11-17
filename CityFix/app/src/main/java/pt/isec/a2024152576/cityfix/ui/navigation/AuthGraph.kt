package pt.isec.a2024152576.cityfix.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.model.ProfileType
import pt.isec.a2024152576.cityfix.model.toSummary
import pt.isec.a2024152576.cityfix.ui.components.AnonymousBottomBar
import pt.isec.a2024152576.cityfix.ui.components.IncidentCard
import pt.isec.a2024152576.cityfix.ui.screens.AnonymousOutside10kmScreen
import pt.isec.a2024152576.cityfix.ui.screens.DashboardScreen
import pt.isec.a2024152576.cityfix.ui.screens.LoginScreen
import pt.isec.a2024152576.cityfix.ui.screens.MfaChallengeScreen
import pt.isec.a2024152576.cityfix.ui.screens.MfaEnrollScreen
import pt.isec.a2024152576.cityfix.ui.screens.RegisterScreen
import pt.isec.a2024152576.cityfix.ui.screens.ResetPasswordScreen
import pt.isec.a2024152576.cityfix.utils.GeoUtils
import pt.isec.a2024152576.cityfix.utils.factoryOf
import pt.isec.a2024152576.cityfix.viewmodel.AuthViewModel
import pt.isec.a2024152576.cityfix.viewmodel.DashboardViewModel

@Composable
fun resolveErrorMessage(error: Any?): String? = when (error) {
    is Int -> stringResource(error)
    is String -> error
    else -> null
}

fun NavGraphBuilder.authGraph(
    navController: NavController,
    authViewModel: AuthViewModel,
    onContinueAnonymous: () -> Unit
) {
    composable<LoginRoute> { backStack ->
        val state by authViewModel.loginState.collectAsStateWithLifecycle()

        LoginScreen(
            state = state,
            onEmailChange = authViewModel::onLoginEmailChange,
            onPasswordChange = authViewModel::onLoginPasswordChange,
            onLoginClick = authViewModel::login,
            onRegisterCitizenClick = {
                navController.navigateIfResumed(backStack, RegisterRoute(ProfileType.CITIZEN)) {
                    authViewModel.clearLoginState()
                    authViewModel.initRegister(ProfileType.CITIZEN)
                }
            },
            onRegisterOperatorClick = {
                navController.navigateIfResumed(backStack, RegisterRoute(ProfileType.OPERATOR)) {
                    authViewModel.clearLoginState()
                    authViewModel.initRegister(ProfileType.OPERATOR)
                }
            },
            onContinueAnonymousClick = {
                if (backStack.isResumed()) {
                    authViewModel.clearLoginState()
                    onContinueAnonymous()
                }
            },
            onForgotPasswordClick = {
                val email = state.email
                navController.navigateIfResumed(backStack, ResetPasswordRoute(email)) {
                    authViewModel.clearLoginState()
                }
            }
        )
    }

    composable<ResetPasswordRoute> { backStack ->
        val route = backStack.toRoute<ResetPasswordRoute>()
        val isLoading by authViewModel.resetPasswordLoading.collectAsStateWithLifecycle()
        val codeSent by authViewModel.resetPasswordCodeSent.collectAsStateWithLifecycle()
        val isSuccess by authViewModel.resetPasswordSuccess.collectAsStateWithLifecycle()
        val error by authViewModel.resetPasswordError.collectAsStateWithLifecycle()

        ResetPasswordScreen(
            initialEmail = route.email,
            isLoading = isLoading,
            codeSent = codeSent,
            errorMessage = error,
            isSuccess = isSuccess,
            onSendReset = authViewModel::resetPassword,
            onCompleteReset = authViewModel::completePasswordReset,
            onBackClick = {
                navController.popIfResumed(backStack) {
                    authViewModel.clearResetPasswordState()
                }
            }
        )
    }

    composable<RegisterRoute> { backStack ->
        val route = backStack.toRoute<RegisterRoute>()
        val state by authViewModel.registerState.collectAsStateWithLifecycle()
        val context = LocalContext.current
        val coroutineScope = rememberCoroutineScope()

        LaunchedEffect(route.profileType) {
            if (state.profileType != route.profileType) {
                authViewModel.initRegister(route.profileType)
            }
        }

        LaunchedEffect(state.isSuccess) {
            if (state.isSuccess) {
                navController.popBackStack()
            }
        }

        RegisterScreen(
            state = state,
            onNameChange = authViewModel::onRegisterNameChange,
            onEmailChange = authViewModel::onRegisterEmailChange,
            onPhoneChange = authViewModel::onRegisterPhoneChange,
            onNifChange = authViewModel::onRegisterNifChange,
            onPasswordChange = authViewModel::onRegisterPasswordChange,
            onConfirmPasswordChange = authViewModel::onRegisterConfirmPasswordChange,
            onPhotoSelected = authViewModel::onRegisterPhotoSelected,
            onLocationSelected = authViewModel::onRegisterLocationSelected,
            onUseCurrentLocation = {
                val app = context.applicationContext as? pt.isec.a2024152576.cityfix.CityFixApp
                app?.let {
                    coroutineScope.launch {
                        it.locationRepository.current()?.let { loc ->
                            authViewModel.onRegisterLocationSelected(loc.latitude, loc.longitude)
                        }
                    }
                }
            },
            onImpactDetectionChange = authViewModel::onRegisterImpactDetectionChange,
            onSubmitClick = authViewModel::register,
            onBackClick = { navController.popIfResumed(backStack) }
        )
    }

    composable<MfaChallengeRoute> { backStack ->
        val route = backStack.toRoute<MfaChallengeRoute>()
        val email by authViewModel.otpEmail.collectAsStateWithLifecycle()
        val timerSeconds by authViewModel.otpTimerSeconds.collectAsStateWithLifecycle()
        val isExpired by authViewModel.isOtpExpired.collectAsStateWithLifecycle()
        val canResend by authViewModel.canResendOtp.collectAsStateWithLifecycle()
        val isLoading by authViewModel.mfaLoading.collectAsStateWithLifecycle()
        val error by authViewModel.mfaError.collectAsStateWithLifecycle()

        LaunchedEffect(route.email) {
            if (route.email.isNotBlank()) {
                authViewModel.sendEmailOtp(route.email)
            }
        }

        val ctx = LocalContext.current
        MfaChallengeScreen(
            email = email.ifBlank { route.email },
            timerSeconds = timerSeconds,
            isExpired = isExpired,
            canResend = canResend,
            isLoading = isLoading,
            errorMessage = error,
            onVerify = { code ->
                authViewModel.verifyEmailOtp(code) {
                    android.widget.Toast.makeText(
                        ctx,
                        pt.isec.a2024152576.cityfix.R.string.mfa_enable_success,
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onResend = authViewModel::resendEmailOtp,
            onBackClick = {
                navController.popIfResumed(backStack) {
                    authViewModel.clearOtp()
                }
            }
        )
    }

    composable<MfaEnrollRoute> {
        val secretKey by authViewModel.mfaSecretKey.collectAsStateWithLifecycle()
        val isLoading by authViewModel.mfaLoading.collectAsStateWithLifecycle()
        val error by authViewModel.mfaError.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            if (secretKey.isBlank()) {
                authViewModel.startMfaEnroll()
            }
        }

        MfaEnrollScreen(
            secretKey = secretKey,
            isLoading = isLoading,
            errorMessage = resolveErrorMessage(error),
            onConfirmEnroll = { code ->
                authViewModel.confirmMfaEnroll(code) {
                    navController.popBackStack()
                }
            },
            onBackClick = { navController.popBackStack() }
        )
    }

    composable<AnonymousOutside10kmRoute> {
        val coroutineScope = rememberCoroutineScope()
        val context = LocalContext.current

        val retryCheck: () -> Unit = {
            val app = context.applicationContext as? CityFixApp
            app?.let {
                coroutineScope.launch {
                    val loc = it.locationRepository.current()
                    if (loc != null && GeoUtils.isInsideMunicipality(loc.latitude, loc.longitude)) {
                        navController.navigate(DashboardRoute) {
                            popUpTo<LoginRoute>()
                        }
                    }
                }
            }
        }

        val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
        ) {
            retryCheck()
        }

        AnonymousOutside10kmScreen(
            onRetryLocation = {
                val hasFine = androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.ACCESS_FINE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                val hasCoarse = androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                if (hasFine || hasCoarse) {
                    retryCheck()
                } else {
                    permissionLauncher.launch(
                        arrayOf(
                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            },
            onSignInClick = {
                authViewModel.clearLoginState()
                navController.popBackStack()
            }
        )
    }

    composable<DashboardRoute> { backStack ->
        val context = LocalContext.current
        val app = context.applicationContext as CityFixApp
        val viewModel: DashboardViewModel = viewModel(
            viewModelStoreOwner = backStack,
            factory = factoryOf { DashboardViewModel(app.incidentRepository) }
        )
        val state by viewModel.state.collectAsStateWithLifecycle()

        DashboardScreen(
            state = state,
            isAnonymous = true,
            onRefresh = viewModel::refresh,
            onSignOutClick = {
                authViewModel.clearLoginState()
                navController.navigate(LoginRoute) {
                    popUpTo<LoginRoute> { inclusive = true }
                }
            },
            bottomBar = {
                AnonymousBottomBar(navController = navController)
            }
        )
    }
}