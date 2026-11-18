package pt.isec.a2024152576.cityfix.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.model.IncidentView
import pt.isec.a2024152576.cityfix.model.IncidentFilter
import pt.isec.a2024152576.cityfix.model.IncidentSummary
import pt.isec.a2024152576.cityfix.ui.screens.IncidentDetailScreen
import pt.isec.a2024152576.cityfix.ui.screens.IncidentListScreen
import pt.isec.a2024152576.cityfix.utils.factoryOf
import pt.isec.a2024152576.cityfix.viewmodel.IncidentDetailViewModel
import pt.isec.a2024152576.cityfix.viewmodel.IncidentListViewModel

@Composable
fun IncidentListDestination(
    owner: ViewModelStoreOwner,
    @StringRes title: Int,
    filters: List<IncidentFilter>,
    load: suspend () -> Result<List<IncidentSummary>>,
    changes: Flow<Unit> = emptyFlow(),
    onIncidentClick: (Long) -> Unit,
    onBackClick: (() -> Unit)? = null,
    onPublicClick: (() -> Unit)? = null,
    onSignOutClick: (() -> Unit)? = null,
    onNewIncidentClick: (() -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {}
) {
    val viewModel: IncidentListViewModel = viewModel(
        viewModelStoreOwner = owner,
        factory = factoryOf { IncidentListViewModel(load, changes) }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    IncidentListScreen(
        title = title,
        filters = filters,
        state = state,
        onFilterChange = viewModel::onFilterChange,
        onRefresh = viewModel::refresh,
        onIncidentClick = onIncidentClick,
        onBackClick = onBackClick,
        onPublicClick = onPublicClick,
        onSignOutClick = onSignOutClick,
        onNewIncidentClick = onNewIncidentClick,
        bottomBar = bottomBar
    )
}

@Composable
fun IncidentDetailDestination(
    owner: ViewModelStoreOwner,
    app: CityFixApp,
    incidentId: Long,
    view: IncidentView,
    onBackClick: () -> Unit
) {
    val viewModel: IncidentDetailViewModel = viewModel(
        viewModelStoreOwner = owner,
        factory = factoryOf { IncidentDetailViewModel(incidentId, view, app.incidentRepository, app.mediaRepository, app.uploadQueue) }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleResumeEffect(incidentId) {
        app.openIncidentId = incidentId
        onPauseOrDispose {
            if (app.openIncidentId == incidentId) app.openIncidentId = null
        }
    }

    IncidentDetailScreen(
        state = state,
        onRetry = viewModel::refresh,
        onBackClick = onBackClick,
        onMessageChange = viewModel::onMessageChange,
        onSendMessage = viewModel::sendMessage,
        onOpenDialog = viewModel::openDialog,
        onCloseDialog = viewModel::closeDialog,
        onConfirmDialog = viewModel::confirmDialog,
        onStartWork = viewModel::startWork,
        onResolve = viewModel::resolve,
        onProofPicked = viewModel::onProofPicked,
        onProofRemoved = viewModel::onProofRemoved
    )
}
