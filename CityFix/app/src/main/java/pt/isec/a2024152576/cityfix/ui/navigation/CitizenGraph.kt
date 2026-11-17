package pt.isec.a2024152576.cityfix.ui.navigation

import kotlinx.coroutines.flow.merge
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.model.IncidentFilter
import pt.isec.a2024152576.cityfix.model.IncidentView
import pt.isec.a2024152576.cityfix.ui.components.CitizenBottomBar
import pt.isec.a2024152576.cityfix.ui.screens.DashboardScreen
import pt.isec.a2024152576.cityfix.ui.screens.IncidentFormScreen
import pt.isec.a2024152576.cityfix.ui.screens.MfaChallengeScreen
import pt.isec.a2024152576.cityfix.ui.screens.MfaEnrollScreen
import pt.isec.a2024152576.cityfix.ui.screens.ProfileScreen
import pt.isec.a2024152576.cityfix.utils.factoryOf
import pt.isec.a2024152576.cityfix.viewmodel.AuthViewModel
import pt.isec.a2024152576.cityfix.viewmodel.DashboardViewModel
import pt.isec.a2024152576.cityfix.viewmodel.IncidentFormViewModel
import pt.isec.a2024152576.cityfix.viewmodel.ProfileViewModel

fun NavGraphBuilder.citizenGraph(
    app: CityFixApp,
    navController: NavController,
    onSignOut: () -> Unit,
    onProfileUpdated: () -> Unit = {}
) {
    val bottomBar = @Composable {
        CitizenBottomBar(navController = navController)
    }

    composable<MyIncidentsRoute> { backStack ->
        IncidentListDestination(
            owner = backStack,
            title = R.string.my_incidents,
            filters = IncidentFilter.citizen,
            load = app.incidentRepository::myIncidents,
            changes = merge(app.incidentRepository.incidentChanges(), app.uploadQueue.uploadChanges()),
            onIncidentClick = { navController.navigateIfResumed(backStack, IncidentDetailRoute(it)) },
            onPublicClick = { navController.navigateIfResumed(backStack, PublicIncidentsRoute) },
            onSignOutClick = onSignOut,
            onNewIncidentClick = { navController.navigateIfResumed(backStack, IncidentFormRoute()) },
            bottomBar = bottomBar
        )
    }

    composable<IncidentDetailRoute> { backStack ->
        val route = backStack.toRoute<IncidentDetailRoute>()
        IncidentDetailDestination(
            owner = backStack,
            app = app,
            incidentId = route.incidentId,
            view = IncidentView.CITIZEN,
            onBackClick = { navController.popIfResumed(backStack) }
        )
    }

    composable<ProfileRoute> { backStack ->
        val viewModel: ProfileViewModel = viewModel(
            viewModelStoreOwner = backStack,
            factory = factoryOf {
                ProfileViewModel(app.authRepository)
            }
        )
        val state by viewModel.state.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            viewModel.loadProfile()
        }

        LaunchedEffect(state.isSaveSuccess) {
            if (state.isSaveSuccess) {
                onProfileUpdated()
            }
        }

        ProfileScreen(
            state = state,
            onPhoneChange = viewModel::onPhoneChange,
            onPhotoPicked = viewModel::onPhotoPicked,
            onImpactDetectionChange = viewModel::onImpactDetectionChange,
            onMfaToggle = {
                if (state.isMfaEnabled) {
                    viewModel.disableMfa()
                } else {
                    val email = app.authRepository.currentUserEmail() ?: ""
                    navController.navigateIfResumed(backStack, MfaChallengeRoute(email))
                }
            },
            onSaveClick = viewModel::saveProfile,
            onSignOutClick = onSignOut,
            onBackClick = { navController.popIfResumed(backStack) },
            bottomBar = bottomBar
        )
    }

    composable<DashboardRoute> { backStack ->
        val viewModel: DashboardViewModel = viewModel(
            viewModelStoreOwner = backStack,
            factory = factoryOf { DashboardViewModel(app.incidentRepository) }
        )
        val state by viewModel.state.collectAsStateWithLifecycle()

        DashboardScreen(
            state = state,
            isAnonymous = false,
            onRefresh = viewModel::refresh,
            onSignOutClick = onSignOut,
            bottomBar = bottomBar
        )
    }

    composable<MfaEnrollRoute> { backStack ->
        val authViewModel: AuthViewModel = viewModel(
            viewModelStoreOwner = backStack,
            factory = factoryOf { AuthViewModel(app.authRepository) }
        )
        val secretKey by authViewModel.mfaSecretKey.collectAsStateWithLifecycle()
        val isLoading by authViewModel.mfaLoading.collectAsStateWithLifecycle()
        val error by authViewModel.mfaError.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            if (secretKey.isBlank()) {
                authViewModel.startMfaEnroll()
            }
        }

        val ctx = androidx.compose.ui.platform.LocalContext.current
        MfaEnrollScreen(
            secretKey = secretKey,
            isLoading = isLoading,
            errorMessage = resolveErrorMessage(error),
            onConfirmEnroll = { code ->
                authViewModel.confirmMfaEnroll(code) {
                    android.widget.Toast.makeText(
                        ctx,
                        pt.isec.a2024152576.cityfix.R.string.mfa_enable_success,
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                    navController.popBackStack()
                }
            },
            onBackClick = { navController.popBackStack() }
        )
    }

    composable<MfaChallengeRoute> { backStack ->
        val route = backStack.toRoute<MfaChallengeRoute>()
        val authViewModel: AuthViewModel = viewModel(
            viewModelStoreOwner = backStack,
            factory = factoryOf { AuthViewModel(app.authRepository) }
        )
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

        val ctx = androidx.compose.ui.platform.LocalContext.current
        MfaChallengeScreen(
            email = email.ifBlank { route.email },
            timerSeconds = timerSeconds,
            isExpired = isExpired,
            canResend = canResend,
            isLoading = isLoading,
            errorMessage = error,
            onVerify = { code ->
                authViewModel.verifyEmailOtp(code, enable2fa = true) {
                    android.widget.Toast.makeText(
                        ctx,
                        pt.isec.a2024152576.cityfix.R.string.mfa_enable_success,
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                    navController.popBackStack()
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

    publicIncidentsGraph(
        app = app,
        navController = navController,
        onSignOut = onSignOut,
        bottomBar = bottomBar
    )

    composable<IncidentFormRoute> { backStack ->
        val route = backStack.toRoute<IncidentFormRoute>()
        val viewModel: IncidentFormViewModel = viewModel(
            viewModelStoreOwner = backStack,
            factory = factoryOf {
                IncidentFormViewModel(
                    app.categoryRepository,
                    app.incidentRepository,
                    app.locationRepository,
                    app.mediaRepository,
                    app.uploadQueue,
                    route.prefillPavement
                )
            }
        )
        val state by viewModel.state.collectAsStateWithLifecycle()
        val context = LocalContext.current

        LaunchedEffect(state.queued) {
            if (state.queued) {
                val message = if (state.offline) R.string.incident_queued else R.string.sync_sending
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                navController.popBackStack()
            }
        }

        LaunchedEffect(state.submittedId) {
            if (state.submittedId != null) {
                if (state.joinedGroup) {
                    Toast.makeText(context, R.string.incident_joined_group, Toast.LENGTH_LONG).show()
                }
                navController.popBackStack()
            }
        }

        IncidentFormScreen(
            state = state,
            onCategoryChange = viewModel::onCategoryChange,
            onSituationChange = viewModel::onSituationChange,
            onDescriptionChange = viewModel::onDescriptionChange,
            onVisibilityChange = viewModel::onVisibilityChange,
            onLocationSelected = viewModel::onLocationSelected,
            onUseCurrentLocation = viewModel::useCurrentLocation,
            onSubmitClick = viewModel::submit,
            onRetryCategories = viewModel::loadCategories,
            onMediaPicked = viewModel::onMediaPicked,
            onMediaRemoved = viewModel::onMediaRemoved,
            onBackClick = { navController.navigateUp() }
        )
    }
}

fun NavGraphBuilder.publicIncidentsGraph(
    app: CityFixApp,
    navController: NavController,
    onSignOut: (() -> Unit)? = null,
    within10km: Boolean = false,
    bottomBar: @Composable () -> Unit = {}
) {
    composable<PublicIncidentsRoute> { backStack ->
        IncidentListDestination(
            owner = backStack,
            title = R.string.public_incidents,
            filters = IncidentFilter.public,
            load = {
                app.incidentRepository.publicIncidents().map { list ->
                    if (within10km) {
                        list.filter {
                            pt.isec.a2024152576.cityfix.utils.GeoUtils.isInsideMunicipality(
                                it.latitude,
                                it.longitude
                            )
                        }
                    } else {
                        list
                    }
                }
            },
            changes = app.incidentRepository.incidentChanges(),
            onIncidentClick = { navController.navigate(PublicIncidentDetailRoute(it)) },
            onBackClick = null,
            onSignOutClick = onSignOut,
            bottomBar = bottomBar
        )
    }

    composable<PublicIncidentDetailRoute> { backStack ->
        val route = backStack.toRoute<PublicIncidentDetailRoute>()
        IncidentDetailDestination(
            owner = backStack,
            app = app,
            incidentId = route.incidentId,
            view = IncidentView.PUBLIC,
            onBackClick = { navController.navigateUp() }
        )
    }
}
