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
import pt.isec.a2024152576.cityfix.viewmodel.OperatorIncidentsViewModel

fun NavGraphBuilder.authGraph(
    navController: NavController,
    authViewModel: AuthViewModel,
    onContinueAnonymous: () -> Unit
) {
    composable<LoginRoute> {
        val state by authViewModel.loginState.collectAsStateWithLifecycle()

        LoginScreen(
            state = state,
            onEmailChange = authViewModel::onLoginEmailChange,
            onPasswordChange = authViewModel::onLoginPasswordChange,
            onLoginClick = authViewModel::login,
            onRegisterCitizenClick = {
                authViewModel.initRegister(ProfileType.CITIZEN)
                navController.navigate(RegisterRoute(ProfileType.CITIZEN))
            },
            onRegisterOperatorClick = {
                authViewModel.initRegister(ProfileType.OPERATOR)
                navController.navigate(RegisterRoute(ProfileType.OPERATOR))
            },
            onContinueAnonymousClick = onContinueAnonymous,
            onForgotPasswordClick = {
                navController.navigate(ResetPasswordRoute(state.email))
            }
        )
    }

    composable<ResetPasswordRoute> { backStack ->
        val route = backStack.toRoute<ResetPasswordRoute>()
        val isLoading by authViewModel.resetPasswordLoading.collectAsStateWithLifecycle()
        val isSuccess by authViewModel.resetPasswordSuccess.collectAsStateWithLifecycle()
        val error by authViewModel.resetPasswordError.collectAsStateWithLifecycle()

        ResetPasswordScreen(
            initialEmail = route.email,
            isLoading = isLoading,
            errorMessage = error,
            isSuccess = isSuccess,
            onSendReset = authViewModel::resetPassword,
            onBackClick = {
                authViewModel.clearResetPasswordState()
                navController.popBackStack()
            }
        )
    }

    composable<RegisterRoute> { backStack ->
        val route = backStack.toRoute<RegisterRoute>()
        val state by authViewModel.registerState.collectAsStateWithLifecycle()
        val context = LocalContext.current
        val coroutineScope = rememberCoroutineScope()

        LaunchedEffect(route.profileType) {
            authViewModel.initRegister(route.profileType)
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
            onBackClick = { navController.popBackStack() }
        )
    }

    composable<MfaChallengeRoute> {
        val isLoading by authViewModel.mfaLoading.collectAsStateWithLifecycle()
        val error by authViewModel.mfaError.collectAsStateWithLifecycle()

        MfaChallengeScreen(
            isLoading = isLoading,
            errorMessage = error,
            onVerify = { code -> authViewModel.verifyMfa(code) },
            onBackClick = { navController.popBackStack() }
        )
    }

    composable<MfaEnrollRoute> {
        val secretKey by authViewModel.mfaSecretKey.collectAsStateWithLifecycle()
        val isLoading by authViewModel.mfaLoading.collectAsStateWithLifecycle()
        val error by authViewModel.mfaError.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            authViewModel.startMfaEnroll()
        }

        MfaEnrollScreen(
            secretKey = secretKey,
            isLoading = isLoading,
            errorMessage = error,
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

        AnonymousOutside10kmScreen(
            onRetryLocation = {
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
            },
            onSignInClick = {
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
                navController.navigate(LoginRoute) {
                    popUpTo<LoginRoute> { inclusive = true }
                }
            },
            bottomBar = {
                AnonymousBottomBar(navController = navController)
            }
        )
    }

    @OptIn(ExperimentalMaterial3Api::class)
    composable<PublicIncidentsRoute> { backStack ->
        val context = LocalContext.current
        val app = context.applicationContext as CityFixApp
        val viewModel: OperatorIncidentsViewModel = viewModel(
            viewModelStoreOwner = backStack,
            factory = factoryOf { OperatorIncidentsViewModel(app.incidentRepository) }
        )
        val state by viewModel.state.collectAsStateWithLifecycle()

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.public_tickets_title)) },
                    actions = {
                        IconButton(onClick = {
                            navController.navigate(LoginRoute) {
                                popUpTo<LoginRoute> { inclusive = true }
                            }
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = stringResource(R.string.logout)
                            )
                        }
                    }
                )
            },
            bottomBar = {
                AnonymousBottomBar(navController = navController)
            }
        ) { padding ->
            PullToRefreshBox(
                isRefreshing = state.isLoading,
                onRefresh = viewModel::refresh,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.allIncidents, key = { it.id }) { incident ->
                        IncidentCard(
                            incident = incident.toSummary(),
                            onClick = {}
                        )
                    }
                }
            }
        }
    }
}