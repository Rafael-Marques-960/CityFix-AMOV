package pt.isec.a2024152576.cityfix.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.ui.components.AnonymousBottomBar
import pt.isec.a2024152576.cityfix.ui.navigation.AnonymousOutside10kmRoute
import pt.isec.a2024152576.cityfix.ui.navigation.CitizensRoute
import pt.isec.a2024152576.cityfix.ui.navigation.DashboardRoute
import pt.isec.a2024152576.cityfix.ui.navigation.MyIncidentsRoute
import pt.isec.a2024152576.cityfix.ui.navigation.OperatorIncidentsRoute
import pt.isec.a2024152576.cityfix.ui.navigation.LoginRoute
import pt.isec.a2024152576.cityfix.ui.navigation.authGraph
import pt.isec.a2024152576.cityfix.ui.navigation.citizenGraph
import pt.isec.a2024152576.cityfix.ui.navigation.operatorGraph
import pt.isec.a2024152576.cityfix.ui.navigation.publicIncidentsGraph
import pt.isec.a2024152576.cityfix.ui.navigation.PublicIncidentsRoute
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
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "Conta pendente de validação camarária: ${state.profile.name}")
            }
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
            NavHost(
                navController = navController,
                startDestination = LoginRoute
            ) {
                authGraph(
                    navController = navController,
                    authViewModel = authViewModel,
                    onContinueAnonymous = {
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
                                navController.navigate(DashboardRoute)
                            }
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