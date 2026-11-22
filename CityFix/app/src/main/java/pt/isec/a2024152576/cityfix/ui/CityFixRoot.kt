package pt.isec.a2024152576.cityfix.ui

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.MainActivity
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.services.ImpactDetector
import pt.isec.a2024152576.cityfix.services.ProximityService
import pt.isec.a2024152576.cityfix.services.RealtimeService
import pt.isec.a2024152576.cityfix.ui.components.AnonymousBottomBar
import pt.isec.a2024152576.cityfix.ui.components.NotificationPermissionRequest
import pt.isec.a2024152576.cityfix.ui.components.OperatorPermissions
import pt.isec.a2024152576.cityfix.ui.navigation.AnonymousOutside10kmRoute
import pt.isec.a2024152576.cityfix.ui.navigation.DashboardRoute
import pt.isec.a2024152576.cityfix.ui.navigation.IncidentDetailRoute
import pt.isec.a2024152576.cityfix.ui.navigation.IncidentFormRoute
import pt.isec.a2024152576.cityfix.ui.navigation.LoginRoute
import pt.isec.a2024152576.cityfix.ui.navigation.MyIncidentsRoute
import pt.isec.a2024152576.cityfix.ui.navigation.OperatorIncidentsRoute
import pt.isec.a2024152576.cityfix.ui.navigation.authGraph
import pt.isec.a2024152576.cityfix.ui.navigation.citizenGraph
import pt.isec.a2024152576.cityfix.ui.navigation.operatorGraph
import pt.isec.a2024152576.cityfix.ui.navigation.publicIncidentsGraph
import pt.isec.a2024152576.cityfix.ui.navigation.resolveErrorMessage
import pt.isec.a2024152576.cityfix.ui.screens.MfaChallengeScreen
import pt.isec.a2024152576.cityfix.utils.GeoUtils
import pt.isec.a2024152576.cityfix.utils.NotificationHelper
import pt.isec.a2024152576.cityfix.utils.factoryOf
import pt.isec.a2024152576.cityfix.viewmodel.AuthViewModel
import pt.isec.a2024152576.cityfix.viewmodel.SessionState
import pt.isec.a2024152576.cityfix.viewmodel.SessionViewModel

@Composable
fun CityFixRoot(
    app: CityFixApp,
    openImpactForm: Boolean,
    onImpactFormOpened: () -> Unit,
    openIncidentId: Long?,
    onIncidentOpened: () -> Unit
) {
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
            LifecycleResumeEffect(Unit) {
                sessionViewModel.evaluateAuthenticatedSession()
                onPauseOrDispose { }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .systemBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.HourglassEmpty,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Text(
                            text = stringResource(R.string.session_pending_title),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = stringResource(R.string.session_pending_message, state.profile.name),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = stringResource(R.string.register_citizen_pending_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(4.dp))

                        Button(
                            onClick = { sessionViewModel.evaluateAuthenticatedSession() },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.retry))
                        }

                        OutlinedButton(
                            onClick = {
                                authViewModel.clearLoginState()
                                sessionViewModel.signOut()
                            },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.logout))
                        }
                    }
                }
            }
        }
        is SessionState.Rejected -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .systemBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .background(MaterialTheme.colorScheme.errorContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Block,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Text(
                            text = stringResource(R.string.session_rejected_title),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = stringResource(R.string.session_rejected_message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(4.dp))

                        Button(
                            onClick = {
                                authViewModel.clearLoginState()
                                sessionViewModel.signOut()
                            },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.logout))
                        }
                    }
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
                if (isEmailMfa) {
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
                    authViewModel.clearLoginState()
                    sessionViewModel.signOut()
                }
            )
        }
        is SessionState.Citizen -> {
            val citizenNavController = rememberNavController()
            val context = LocalContext.current
            val lifecycleOwner = LocalLifecycleOwner.current
            var showImpactDialog by rememberSaveable { mutableStateOf(false) }

            NotificationPermissionRequest()

            LaunchedEffect(state.profile.id) {
                ContextCompat.startForegroundService(context, Intent(context, RealtimeService::class.java))
            }

            LaunchedEffect(openIncidentId) {
                if (openIncidentId != null) {
                    citizenNavController.navigate(IncidentDetailRoute(openIncidentId))
                    onIncidentOpened()
                }
            }

            if (state.profile.impactDetection) {
                val impactTitle = stringResource(R.string.impact_title)
                val impactText = stringResource(R.string.impact_text)
                val detector = remember(impactTitle, impactText) {
                    ImpactDetector(context) {
                        showImpactDialog = true
                        val intent = Intent(context, MainActivity::class.java).apply {
                            putExtra("openImpactForm", true)
                            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        val pendingIntent = PendingIntent.getActivity(
                            context,
                            NotificationHelper.IMPACT_REQUEST_CODE,
                            intent,
                            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                        )
                        NotificationHelper.notify(
                            context,
                            NotificationHelper.CHANNEL_IMPACT,
                            1,
                            impactTitle,
                            impactText,
                            pendingIntent
                        )
                    }
                }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_START) detector.start()
                        if (event == Lifecycle.Event.ON_STOP) detector.stop()
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        detector.stop()
                    }
                }
            }

            LaunchedEffect(openImpactForm) {
                if (openImpactForm) {
                    citizenNavController.navigate(IncidentFormRoute(prefillPavement = true))
                    onImpactFormOpened()
                }
            }

            if (showImpactDialog) {
                AlertDialog(
                    onDismissRequest = { showImpactDialog = false },
                    icon = {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(MaterialTheme.colorScheme.errorContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    title = { Text(stringResource(R.string.impact_title)) },
                    text = { Text(stringResource(R.string.impact_text)) },
                    dismissButton = {
                        TextButton(onClick = { showImpactDialog = false }) {
                            Text(stringResource(R.string.impact_dismiss))
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            showImpactDialog = false
                            citizenNavController.navigate(IncidentFormRoute(prefillPavement = true))
                        }) {
                            Text(stringResource(R.string.impact_report))
                        }
                    }
                )
            }

            NavHost(
                navController = citizenNavController,
                startDestination = MyIncidentsRoute
            ) {
                citizenGraph(
                    app = app,
                    navController = citizenNavController,
                    onSignOut = {
                        context.stopService(Intent(context, RealtimeService::class.java))
                        authViewModel.clearLoginState()
                        sessionViewModel.signOut()
                    },
                    onProfileUpdated = sessionViewModel::evaluateAuthenticatedSession
                )
            }
        }
        is SessionState.Operator -> {
            val operatorNavController = rememberNavController()
            val context = LocalContext.current
            var locationGranted by remember {
                mutableStateOf(
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED
                )
            }

            OperatorPermissions(onLocationGranted = { locationGranted = true })

            LifecycleResumeEffect(locationGranted) {
                if (locationGranted) {
                    ContextCompat.startForegroundService(context, Intent(context, ProximityService::class.java))
                }
                onPauseOrDispose { }
            }

            LaunchedEffect(state.profile.id) {
                ContextCompat.startForegroundService(context, Intent(context, RealtimeService::class.java))
            }

            LaunchedEffect(openIncidentId) {
                if (openIncidentId != null) {
                    operatorNavController.navigate(IncidentDetailRoute(openIncidentId))
                    onIncidentOpened()
                }
            }

            NavHost(
                navController = operatorNavController,
                startDestination = OperatorIncidentsRoute
            ) {
                operatorGraph(
                    app = app,
                    navController = operatorNavController,
                    onSignOut = {
                        context.stopService(Intent(context, ProximityService::class.java))
                        context.stopService(Intent(context, RealtimeService::class.java))
                        authViewModel.clearLoginState()
                        sessionViewModel.signOut()
                    }
                )
            }
        }
        else -> {
            val context = LocalContext.current
            var isCheckingAnonymous by remember { mutableStateOf(false) }
            val checkAnonymousLocation: () -> Unit = {
                if (!isCheckingAnonymous) {
                    isCheckingAnonymous = true
                    coroutineScope.launch {
                        try {
                            val loc = app.locationRepository.current()
                            if (loc != null) {
                                val dist = GeoUtils.distance(GeoUtils.CENTER_LAT, GeoUtils.CENTER_LNG, loc.latitude, loc.longitude)
                                if (dist > GeoUtils.ANON_RADIUS_M) {
                                    navController.navigate(AnonymousOutside10kmRoute(dist / 1000f)) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    navController.navigate(DashboardRoute) {
                                        launchSingleTop = true
                                    }
                                }
                            } else {
                                navController.navigate(AnonymousOutside10kmRoute(Float.MAX_VALUE)) {
                                    launchSingleTop = true
                                }
                            }
                        } finally {
                            isCheckingAnonymous = false
                        }
                    }
                }
            }
            val locationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                checkAnonymousLocation()
            }

            LifecycleResumeEffect(Unit) {
                val inAnonymousArea = runCatching { navController.getBackStackEntry(DashboardRoute) }.isSuccess
                if (inAnonymousArea) {
                    coroutineScope.launch {
                        val loc = app.locationRepository.current()
                        val dist = loc?.let {
                            GeoUtils.distance(GeoUtils.CENTER_LAT, GeoUtils.CENTER_LNG, it.latitude, it.longitude)
                        }
                        if (dist == null || dist > GeoUtils.ANON_RADIUS_M) {
                            navController.navigate(AnonymousOutside10kmRoute((dist ?: Float.MAX_VALUE) / 1000f)) {
                                popUpTo(LoginRoute)
                                launchSingleTop = true
                            }
                        }
                    }
                }
                onPauseOrDispose { }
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
                publicIncidentsGraph(
                    app = app,
                    navController = navController,
                    within10km = true,
                    bottomBar = anonBottomBar
                )
            }
        }
    }
}