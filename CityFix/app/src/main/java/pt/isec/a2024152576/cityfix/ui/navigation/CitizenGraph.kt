package pt.isec.a2024152576.cityfix.ui.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.ui.screens.IncidentFormScreen
import pt.isec.a2024152576.cityfix.utils.factoryOf
import pt.isec.a2024152576.cityfix.viewmodel.IncidentFormViewModel

fun NavGraphBuilder.citizenGraph(
    app: CityFixApp,
    onSignOut: () -> Unit
) {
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
            onSignOutClick = onSignOut
        )
    }
}
