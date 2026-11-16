package pt.isec.a2024152576.cityfix.ui.navigation

import android.widget.Toast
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
import pt.isec.a2024152576.cityfix.ui.screens.IncidentFormScreen
import pt.isec.a2024152576.cityfix.utils.factoryOf
import pt.isec.a2024152576.cityfix.viewmodel.IncidentFormViewModel

fun NavGraphBuilder.citizenGraph(
    app: CityFixApp,
    navController: NavController,
    onSignOut: () -> Unit
) {
    composable<MyIncidentsRoute> { backStack ->
        IncidentListDestination(
            owner = backStack,
            title = R.string.my_incidents,
            filters = IncidentFilter.citizen,
            load = app.incidentRepository::myIncidents,
            changes = app.incidentRepository.incidentChanges(),
            onIncidentClick = { navController.navigate(IncidentDetailRoute(it)) },
            onPublicClick = { navController.navigate(PublicIncidentsRoute) },
            onSignOutClick = onSignOut,
            onNewIncidentClick = { navController.navigate(IncidentFormRoute()) }
        )
    }

    composable<IncidentDetailRoute> { backStack ->
        val route = backStack.toRoute<IncidentDetailRoute>()
        IncidentDetailDestination(
            owner = backStack,
            app = app,
            incidentId = route.incidentId,
            view = IncidentView.CITIZEN,
            onBackClick = { navController.navigateUp() }
        )
    }

    publicIncidentsGraph(app, navController)

    composable<IncidentFormRoute> { backStack ->
        val viewModel: IncidentFormViewModel = viewModel(
            viewModelStoreOwner = backStack,
            factory = factoryOf {
                IncidentFormViewModel(
                    app.categoryRepository,
                    app.incidentRepository,
                    app.locationRepository,
                    app.mediaRepository,
                    app.uploadQueue
                )
            }
        )
        val state by viewModel.state.collectAsStateWithLifecycle()
        val context = LocalContext.current

        LaunchedEffect(state.queued) {
            if (state.queued) {
                Toast.makeText(context, R.string.incident_queued, Toast.LENGTH_LONG).show()
                navController.popBackStack()
            }
        }

        LaunchedEffect(state.submittedId) {
            if (state.submittedId != null) {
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
    onSignOut: (() -> Unit)? = null
) {
    composable<PublicIncidentsRoute> { backStack ->
        IncidentListDestination(
            owner = backStack,
            title = R.string.public_incidents,
            filters = IncidentFilter.public,
            load = app.incidentRepository::publicIncidents,
            onIncidentClick = { navController.navigate(PublicIncidentDetailRoute(it)) },
            onBackClick = if (navController.previousBackStackEntry != null) {
                { navController.navigateUp() }
            } else null,
            onSignOutClick = onSignOut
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
