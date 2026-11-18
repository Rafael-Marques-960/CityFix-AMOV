package pt.isec.a2024152576.cityfix.ui.navigation

import kotlinx.coroutines.flow.merge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import pt.isec.a2024152576.cityfix.ui.components.OperatorBottomBar
import pt.isec.a2024152576.cityfix.ui.screens.CategoriesScreen
import pt.isec.a2024152576.cityfix.ui.screens.CitizensScreen
import pt.isec.a2024152576.cityfix.ui.screens.MfaChallengeScreen
import pt.isec.a2024152576.cityfix.ui.screens.MfaEnrollScreen
import pt.isec.a2024152576.cityfix.ui.screens.ProfileScreen
import pt.isec.a2024152576.cityfix.utils.factoryOf
import pt.isec.a2024152576.cityfix.viewmodel.AuthViewModel
import pt.isec.a2024152576.cityfix.viewmodel.CategoriesViewModel
import pt.isec.a2024152576.cityfix.viewmodel.CitizensViewModel
import pt.isec.a2024152576.cityfix.viewmodel.ProfileViewModel

fun NavGraphBuilder.operatorGraph(
    app: CityFixApp,
    navController: NavController,
    onSignOut: () -> Unit
) {
    val bottomBar = @Composable {
        OperatorBottomBar(navController = navController)
    }

    composable<OperatorIncidentsRoute> { backStack ->
        IncidentListDestination(
            owner = backStack,
            title = R.string.operator_panel,
            filters = IncidentFilter.operator,
            load = {
                app.incidentRepository.allIncidents().map { list ->
                    list.map { it.copy(street = app.locationRepository.street(it.latitude, it.longitude)) }
                }
            },
            changes = merge(app.incidentRepository.incidentChanges(), app.uploadQueue.actionChanges()),
            onIncidentClick = { navController.navigateIfResumed(backStack, IncidentDetailRoute(it)) },
            onSignOutClick = onSignOut,
            bottomBar = bottomBar
        )
    }

    composable<IncidentDetailRoute> { backStack ->
        val route = backStack.toRoute<IncidentDetailRoute>()
        IncidentDetailDestination(
            owner = backStack,
            app = app,
            incidentId = route.incidentId,
            view = IncidentView.OPERATOR,
            onBackClick = { navController.popIfResumed(backStack) }
        )
    }

    composable<CitizensRoute> { backStack ->
        val viewModel: CitizensViewModel = viewModel(
            viewModelStoreOwner = backStack,
            factory = factoryOf { CitizensViewModel(app.authRepository) }
        )
        val state by viewModel.state.collectAsStateWithLifecycle()

        CitizensScreen(
            state = state,
            onActivateCitizen = viewModel::activateCitizen,
            onRejectCitizen = viewModel::rejectCitizen,
            onRefresh = viewModel::refresh,
            onSignOutClick = onSignOut,
            bottomBar = bottomBar
        )
    }

    composable<CategoriesRoute> { backStack ->
        val viewModel: CategoriesViewModel = viewModel(
            viewModelStoreOwner = backStack,
            factory = factoryOf { CategoriesViewModel(app.categoryRepository) }
        )
        val state by viewModel.state.collectAsStateWithLifecycle()

        CategoriesScreen(
            state = state,
            onToggleCategory = viewModel::toggleCategory,
            onOpenCreateDialog = viewModel::openCreateDialog,
            onCloseCreateDialog = viewModel::closeCreateDialog,
            onCreateCategory = viewModel::createCategory,
            onOpenEditDialog = viewModel::openEditDialog,
            onCloseEditDialog = viewModel::closeEditDialog,
            onRenameCategory = viewModel::renameCategory,
            onRefresh = viewModel::refresh,
            onSignOutClick = onSignOut,
            bottomBar = bottomBar
        )
    }

    composable<ProfileRoute> { backStack ->
        val viewModel: ProfileViewModel = viewModel(
            viewModelStoreOwner = backStack,
            factory = factoryOf { ProfileViewModel(app.authRepository) }
        )
        val state by viewModel.state.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            viewModel.loadProfile()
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
}
