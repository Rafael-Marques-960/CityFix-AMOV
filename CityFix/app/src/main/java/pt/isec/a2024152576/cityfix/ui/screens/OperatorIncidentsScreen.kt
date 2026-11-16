package pt.isec.a2024152576.cityfix.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.model.Incident
import pt.isec.a2024152576.cityfix.model.IncidentFilter
import pt.isec.a2024152576.cityfix.model.IncidentStatus
import pt.isec.a2024152576.cityfix.model.toSummary
import pt.isec.a2024152576.cityfix.ui.components.IncidentCard
import pt.isec.a2024152576.cityfix.viewmodel.OperatorIncidentsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OperatorIncidentsScreen(
    state: OperatorIncidentsUiState,
    onFilterChange: (IncidentFilter) -> Unit,
    onRefresh: () -> Unit,
    onSelectIncident: (Incident?) -> Unit,
    onUpdateStatus: (Long, IncidentStatus) -> Unit,
    onSignOutClick: () -> Unit,
    bottomBar: @Composable () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_operator_panel)) },
                actions = {
                    IconButton(onClick = onSignOutClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = stringResource(R.string.logout)
                        )
                    }
                }
            )
        },
        bottomBar = bottomBar
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                FilterChip(
                    selected = state.filter == IncidentFilter.ALL,
                    onClick = { onFilterChange(IncidentFilter.ALL) },
                    label = { Text(stringResource(R.string.filter_all)) }
                )
                FilterChip(
                    selected = state.filter == IncidentFilter.OPEN,
                    onClick = { onFilterChange(IncidentFilter.OPEN) },
                    label = { Text(stringResource(R.string.filter_open)) }
                )
                FilterChip(
                    selected = state.filter == IncidentFilter.IN_PROGRESS,
                    onClick = { onFilterChange(IncidentFilter.IN_PROGRESS) },
                    label = { Text(stringResource(R.string.filter_in_progress)) }
                )
                FilterChip(
                    selected = state.filter == IncidentFilter.RESOLVED,
                    onClick = { onFilterChange(IncidentFilter.RESOLVED) },
                    label = { Text(stringResource(R.string.filter_resolved)) }
                )
            }

            PullToRefreshBox(
                isRefreshing = state.isLoading,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize()
            ) {
                val incidents = state.filteredIncidents

                if (incidents.isEmpty() && !state.isLoading) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.my_incidents_filter_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(incidents, key = { it.id }) { incident ->
                            IncidentCard(
                                incident = incident.toSummary(),
                                onClick = { onSelectIncident(incident) }
                            )
                        }
                    }
                }
            }
        }
    }

    state.selectedIncident?.let { incident ->
        AlertDialog(
            onDismissRequest = { onSelectIncident(null) },
            title = { Text(stringResource(R.string.change_status)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = incident.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (incident.status != IncidentStatus.IN_RESOLUTION) {
                        Button(
                            onClick = { onUpdateStatus(incident.id, IncidentStatus.IN_RESOLUTION) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.status_in_resolution))
                        }
                    }
                    if (incident.status != IncidentStatus.RESOLVED) {
                        Button(
                            onClick = { onUpdateStatus(incident.id, IncidentStatus.RESOLVED) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.status_resolved))
                        }
                    }
                    if (incident.status != IncidentStatus.CLOSED) {
                        OutlinedButton(
                            onClick = { onUpdateStatus(incident.id, IncidentStatus.CLOSED) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.status_closed))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { onSelectIncident(null) }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
