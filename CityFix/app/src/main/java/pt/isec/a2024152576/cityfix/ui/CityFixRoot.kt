package pt.isec.a2024152576.cityfix.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.ui.navigation.MyIncidentsRoute
import pt.isec.a2024152576.cityfix.ui.navigation.LoginRoute
import pt.isec.a2024152576.cityfix.ui.navigation.authGraph
import pt.isec.a2024152576.cityfix.ui.navigation.citizenGraph
import pt.isec.a2024152576.cityfix.ui.navigation.operatorGraph
import pt.isec.a2024152576.cityfix.ui.navigation.publicIncidentsGraph
import pt.isec.a2024152576.cityfix.ui.navigation.PublicIncidentsRoute
import pt.isec.a2024152576.cityfix.ui.navigation.OperatorIncidentsRoute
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
                        navController.navigate(PublicIncidentsRoute)
                    }
                )
                publicIncidentsGraph(app = app, navController = navController)
            }
        }
    }
}