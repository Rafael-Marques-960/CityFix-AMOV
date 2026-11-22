package pt.isec.a2024152576.cityfix.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.ui.components.OsmMap
import pt.isec.a2024152576.cityfix.ui.components.ReadOnlyFullScreenMap
import pt.isec.a2024152576.cityfix.ui.components.ZOOM_CITY
import pt.isec.a2024152576.cityfix.utils.GeoUtils
import pt.isec.a2024152576.cityfix.viewmodel.DashboardUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    isAnonymous: Boolean = false,
    onRefresh: () -> Unit = {},
    onSignOutClick: () -> Unit = {},
    bottomBar: @Composable () -> Unit = {}
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    var mapExpanded by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_dashboard)) },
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
        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isAnonymous) {
                            AnonymousBanner()
                        }
                        StatCard(
                            icon = Icons.Default.Schedule,
                            value = state.avgRepairTime,
                            title = stringResource(R.string.stat_avg_repair_time),
                            subtitle = stringResource(R.string.stat_avg_repair_sub)
                        )
                        StatCard(
                            icon = Icons.AutoMirrored.Filled.Assignment,
                            value = state.totalTickets.toString(),
                            title = stringResource(R.string.stat_total_tickets),
                            subtitle = stringResource(R.string.stat_total_sub)
                        )
                        StatCard(
                            icon = Icons.Default.Warning,
                            value = if (state.totalTickets == 0) "—" else "${state.activeTicketsPercent}%",
                            title = stringResource(R.string.stat_active_tickets),
                            subtitle = stringResource(R.string.stat_active_sub)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DashboardMapHeader(onExpand = { mapExpanded = true })
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            OsmMap(
                                latitude = GeoUtils.CENTER_LAT,
                                longitude = GeoUtils.CENTER_LNG,
                                zoom = ZOOM_CITY,
                                showMarker = !isAnonymous && state.nearbyMarkers.isEmpty(),
                                markers = state.nearbyMarkers,
                                useAreaCircles = isAnonymous,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Spacer(Modifier.height(4.dp))

                    if (isAnonymous) {
                        AnonymousBanner()
                    }

                    StatCard(
                        icon = Icons.Default.Schedule,
                        value = state.avgRepairTime,
                        title = stringResource(R.string.stat_avg_repair_time),
                        subtitle = stringResource(R.string.stat_avg_repair_sub)
                    )

                    StatCard(
                        icon = Icons.AutoMirrored.Filled.Assignment,
                        value = state.totalTickets.toString(),
                        title = stringResource(R.string.stat_total_tickets),
                        subtitle = stringResource(R.string.stat_total_sub)
                    )

                    StatCard(
                        icon = Icons.Default.Warning,
                        value = if (state.totalTickets == 0) "—" else "${state.activeTicketsPercent}%",
                        title = stringResource(R.string.stat_active_tickets),
                        subtitle = stringResource(R.string.stat_active_sub)
                    )

                    LinearProgressIndicator(
                        progress = { state.activeTicketsPercent / 100f },
                        color = Color(0xFF006A60),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )

                    Spacer(Modifier.height(4.dp))

                    DashboardMapHeader(onExpand = { mapExpanded = true })

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    ) {
                        OsmMap(
                            latitude = GeoUtils.CENTER_LAT,
                            longitude = GeoUtils.CENTER_LNG,
                            zoom = ZOOM_CITY,
                            showMarker = !isAnonymous && state.nearbyMarkers.isEmpty(),
                            markers = state.nearbyMarkers,
                            useAreaCircles = isAnonymous,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (mapExpanded) {
        ReadOnlyFullScreenMap(
            title = stringResource(R.string.active_tickets_nearby),
            latitude = GeoUtils.CENTER_LAT,
            longitude = GeoUtils.CENTER_LNG,
            zoom = ZOOM_CITY,
            showMarker = !isAnonymous && state.nearbyMarkers.isEmpty(),
            markers = state.nearbyMarkers,
            useAreaCircles = isAnonymous,
            onClose = { mapExpanded = false }
        )
    }
}

@Composable
private fun DashboardMapHeader(onExpand: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.active_tickets_nearby),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            IconButton(onClick = onExpand, modifier = Modifier.requiredSize(48.dp)) {
                Icon(
                    painterResource(R.drawable.ic_expand),
                    contentDescription = stringResource(R.string.map_expand),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun AnonymousBanner() {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFFD7EFE6),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Place,
                contentDescription = null,
                tint = Color(0xFF006A60),
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.anonymous_access_banner),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF006A60),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    value: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFCCE8E3))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF006A60),
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF006A60)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
private fun DashboardPreview() {
    pt.isec.a2024152576.cityfix.ui.theme.CityFixTheme {
        DashboardScreen(
            state = DashboardUiState(
                totalTickets = 12,
                activeTicketsCount = 5,
                activeTicketsPercent = 42,
                avgRepairTime = "1 d 6 h"
            )
        )
    }
}
