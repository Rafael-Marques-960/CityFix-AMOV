package pt.isec.a2024152576.cityfix.ui.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.ui.screens.IncidentFormScreen
import pt.isec.a2024152576.cityfix.ui.screens.MyIncidentsScreen
import pt.isec.a2024152576.cityfix.utils.factoryOf
import pt.isec.a2024152576.cityfix.viewmodel.IncidentFormViewModel
import pt.isec.a2024152576.cityfix.viewmodel.MyIncidentsViewModel

fun NavGraphBuilder.citizenGraph(
    app: CityFixApp,
    navController: NavController,
    onSignOut: () -> Unit
) {
    composable<MyIncidentsRoute> { backStack ->
        val viewModel: MyIncidentsViewModel = viewModel(
            viewModelStoreOwner = backStack,
            factory = factoryOf { MyIncidentsViewModel(app.incidentRepository) }
        )
        val state by viewModel.state.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            viewModel.refresh()
        }

        MyIncidentsScreen(
            state = state,
            onFilterChange = viewModel::onFilterChange,
            onRefresh = viewModel::refresh,
            onIncidentClick = {},
            onNewIncidentClick = { navController.navigate(IncidentFormRoute()) },
            onSignOutClick = onSignOut
        )
    }

    composable<IncidentFormRoute> { backStack ->
        val viewModel: IncidentFormViewModel = viewModel(
            viewModelStoreOwner = backStack,
            factory = factoryOf {
                IncidentFormViewModel(
                    app.categoryRepository,
                    app.incidentRepository,
                    app.locationRepository,
                    app.mediaRepository
                )
            }
        )
        val state by viewModel.state.collectAsStateWithLifecycle()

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
