package pt.isec.a2024152576.cityfix.ui.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.model.IncidentFilter
import pt.isec.a2024152576.cityfix.model.IncidentView

fun NavGraphBuilder.operatorGraph(
    app: CityFixApp,
    navController: NavController,
    onSignOut: () -> Unit
) {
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
            changes = app.incidentRepository.incidentChanges(),
            onIncidentClick = { navController.navigate(IncidentDetailRoute(it)) },
            onSignOutClick = onSignOut
        )
    }

    composable<IncidentDetailRoute> { backStack ->
        val route = backStack.toRoute<IncidentDetailRoute>()
        IncidentDetailDestination(
            owner = backStack,
            app = app,
            incidentId = route.incidentId,
            view = IncidentView.OPERATOR,
            onBackClick = { navController.navigateUp() }
        )
    }
}
