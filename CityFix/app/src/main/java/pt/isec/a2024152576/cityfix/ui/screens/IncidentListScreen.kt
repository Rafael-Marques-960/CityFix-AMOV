package pt.isec.a2024152576.cityfix.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.model.IncidentFilter
import pt.isec.a2024152576.cityfix.model.IncidentStatus
import pt.isec.a2024152576.cityfix.model.IncidentSummary
import pt.isec.a2024152576.cityfix.model.Situation
import pt.isec.a2024152576.cityfix.ui.components.IncidentCard
import pt.isec.a2024152576.cityfix.ui.label
import pt.isec.a2024152576.cityfix.ui.theme.CityFixTheme
import pt.isec.a2024152576.cityfix.viewmodel.IncidentListUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncidentListScreen(
    @StringRes title: Int,
    filters: List<IncidentFilter>,
    state: IncidentListUiState,
    onFilterChange: (IncidentFilter) -> Unit,
    onRefresh: () -> Unit,
    onIncidentClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    onPublicClick: (() -> Unit)? = null,
    onSignOutClick: (() -> Unit)? = null,
    onNewIncidentClick: (() -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(title)) },
                navigationIcon = {
                    onBackClick?.let {
                        IconButton(onClick = it) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    }
                },
                actions = {
                    onPublicClick?.let {
                        IconButton(onClick = it) {
                            Icon(Icons.Default.Public, contentDescription = stringResource(R.string.public_incidents))
                        }
                    }
                    onSignOutClick?.let {
                        IconButton(onClick = it) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = stringResource(R.string.logout))
                        }
                    }
                }
            )
        },
        bottomBar = bottomBar,
        floatingActionButton = {
            onNewIncidentClick?.let {
                ExtendedFloatingActionButton(
                    onClick = it,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.incident_new)) },
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            }
        },
        modifier = modifier
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                filters.forEach { filter ->
                    val selected = state.filter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterChange(filter) },
                        label = { Text(stringResource(filter.label)) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Default.Check, contentDescription = null) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }

            PullToRefreshBox(
                isRefreshing = state.isLoading,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize()
            ) {
                when {
                    state.error != null && state.incidents.isEmpty() -> CenteredMessage(
                        text = stringResource(state.error),
                        action = { TextButton(onClick = onRefresh) { Text(stringResource(R.string.retry)) } }
                    )
                    state.visibleIncidents.isEmpty() && !state.isLoading -> CenteredMessage(
                        text = stringResource(
                            if (state.incidents.isEmpty()) R.string.incidents_empty else R.string.my_incidents_filter_empty
                        )
                    )
                    else -> LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.visibleIncidents, key = { it.id }) { incident ->
                            IncidentCard(incident, onClick = { onIncidentClick(incident.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CenteredMessage(text: String, action: @Composable (() -> Unit)? = null) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            action?.invoke()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun IncidentListScreenPreview() {
    val sample = IncidentSummary(
        id = 1,
        categoryName = "Public roads",
        situation = Situation.DAMAGE,
        status = IncidentStatus.OPEN,
        createdAt = "2026-11-15T10:00:00Z",
        thumbUrl = null,
        isPrivate = true
    )
    CityFixTheme {
        IncidentListScreen(
            title = R.string.my_incidents,
            filters = IncidentFilter.citizen,
            state = IncidentListUiState(incidents = listOf(sample, sample.copy(id = 2, status = IncidentStatus.RESOLVED))),
            onFilterChange = {},
            onRefresh = {},
            onIncidentClick = {},
            onSignOutClick = {},
            onNewIncidentClick = {}
        )
    }
}
