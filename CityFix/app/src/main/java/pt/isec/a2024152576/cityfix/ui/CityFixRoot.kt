package pt.isec.a2024152576.cityfix.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.ui.components.AnonymousBottomBar
import pt.isec.a2024152576.cityfix.ui.navigation.AnonymousOutside10kmRoute
import pt.isec.a2024152576.cityfix.ui.navigation.DashboardRoute
import pt.isec.a2024152576.cityfix.ui.navigation.LoginRoute
import pt.isec.a2024152576.cityfix.ui.navigation.MyIncidentsRoute
import pt.isec.a2024152576.cityfix.ui.navigation.OperatorIncidentsRoute
import pt.isec.a2024152576.cityfix.ui.navigation.authGraph
import pt.isec.a2024152576.cityfix.ui.navigation.citizenGraph
import pt.isec.a2024152576.cityfix.ui.navigation.operatorGraph
import pt.isec.a2024152576.cityfix.ui.navigation.publicIncidentsGraph
import pt.isec.a2024152576.cityfix.ui.screens.MfaChallengeScreen
import pt.isec.a2024152576.cityfix.utils.GeoUtils
import pt.isec.a2024152576.cityfix.utils.factoryOf
import pt.isec.a2024152576.cityfix.viewmodel.AuthViewModel
import pt.isec.a2024152576.cityfix.viewmodel.SessionState
import pt.isec.a2024152576.cityfix.viewmodel.SessionViewModel

@Composable
fun CityFixRoot(app: CityFixApp) {
    val sessionViewModel: SessionViewModel = viewModel(
        factory = factoryOf { SessionViewModel(app.authRepository) }
    )
    val authViewModel: AuthViewModel = viewModel(
        factory = factoryOf { AuthViewModel(app.authRepository) }
    )

    val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()

    when (val state = sessionState) {
        is SessionState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        is SessionState.Pending -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = stringResource(R.string.session_pending_message, state.profile.name))
                Button(onClick = sessionViewModel::signOut) {
                    Text(stringResource(R.string.logout))
                }
            }
        }
        is SessionState.Rejected -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = stringResource(R.string.session_rejected_message))
                Button(onClick = sessionViewModel::signOut) {
                    Text(stringResource(R.string.logout))
                }
            }
        }
        is SessionState.MfaChallenge -> {
            val isLoading by authViewModel.mfaLoading.collectAsStateWithLifecycle()
            val error by authViewModel.mfaError.collectAsStateWithLifecycle()
            val otpEmail by authViewModel.otpEmail.collectAsStateWithLifecycle()
            val timerSeconds by authViewModel.otpTimerSeconds.collectAsStateWithLifecycle()
            val isExpired by authViewModel.isOtpExpired.collectAsStateWithLifecycle()
            val canResend by authViewModel.canResendOtp.collectAsStateWithLifecycle()
            val userEmail = app.authRepository.currentUserEmail().orEmpty()
            val isEmailMfa = app.authRepository.isEmail2faEnabled() && userEmail.isNotBlank()

            LaunchedEffect(isEmailMfa, userEmail) {
                if (isEmailMfa && otpEmail != userEmail) {
                    authViewModel.sendEmailOtp(userEmail)
                }
            }

            MfaChallengeScreen(
                email = if (isEmailMfa) otpEmail.ifBlank { userEmail } else "",
                timerSeconds = timerSeconds,
                isExpired = if (isEmailMfa) isExpired else false,
                canResend = if (isEmailMfa) canResend else false,
                isLoading = isLoading,
                errorMessage = error,
                onVerify = { code ->
                    authViewModel.verifyMfa(code) {
                        sessionViewModel.evaluateAuthenticatedSession()
                    }
                },
                onResend = if (isEmailMfa) authViewModel::resendEmailOtp else ({}),
                onBackClick = {
                    authViewModel.clearOtp()
                    sessionViewModel.signOut()
                }
            )
        }
        is SessionState.Citizen -> {
            val citizenNavController = rememberNavController()
            NavHost(
                navController = citizenNavController,
                startDestination = MyIncidentsRoute
            ) {
                citizenGraph(app = app, navController = citizenNavController, onSignOut = sessionViewModel::signOut)
            }
        }
        is SessionState.Operator -> {
            val operatorNavController = rememberNavController()
            NavHost(
                navController = operatorNavController,
                startDestination = OperatorIncidentsRoute
            ) {
                operatorGraph(app = app, navController = operatorNavController, onSignOut = sessionViewModel::signOut)
            }
        }
        else -> {
            val context = LocalContext.current
            val checkAnonymousLocation: () -> Unit = {
                coroutineScope.launch {
                    val loc = app.locationRepository.current()
                    if (loc != null) {
                        val dist = GeoUtils.distance(GeoUtils.CENTER_LAT, GeoUtils.CENTER_LNG, loc.latitude, loc.longitude)
                        if (dist > GeoUtils.ANON_RADIUS_M) {
                            navController.navigate(AnonymousOutside10kmRoute(dist / 1000f))
                        } else {
                            navController.navigate(DashboardRoute)
                        }
                    } else {
                        navController.navigate(AnonymousOutside10kmRoute(Float.MAX_VALUE))
                    }
                }
            }
            val locationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                checkAnonymousLocation()
            }

            NavHost(
                navController = navController,
                startDestination = LoginRoute
            ) {
                authGraph(
                    navController = navController,
                    authViewModel = authViewModel,
                    onContinueAnonymous = {
                        val hasFine = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val hasCoarse = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasFine || hasCoarse) {
                            checkAnonymousLocation()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                )
                val anonBottomBar = @Composable {
                    AnonymousBottomBar(navController = navController)
                }
                publicIncidentsGraph(app = app, navController = navController, bottomBar = anonBottomBar)
            }
        }
    }
}