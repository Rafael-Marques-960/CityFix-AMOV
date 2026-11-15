package pt.isec.a2024152576.cityfix.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.utils.GeoUtils
import java.util.Locale

const val ZOOM_STREET = 17.0
const val ZOOM_CITY = 11.5

@Composable
fun OsmMap(
    latitude: Double,
    longitude: Double,
    modifier: Modifier = Modifier,
    zoom: Double = ZOOM_STREET,
    showMarker: Boolean = true,
    insideScroll: Boolean = true,
    onPick: ((latitude: Double, longitude: Double) -> Unit)? = null
) {
    val currentOnPick by rememberUpdatedState(onPick)
    val description = stringResource(R.string.map_description)
    val state = if (showMarker) {
        stringResource(R.string.location_selected, formatCoordinates(latitude, longitude))
    } else {
        stringResource(R.string.location_missing)
    }

    AndroidView(
        modifier = modifier.clip(RoundedCornerShape(12.dp)),
        factory = { context ->
            MapView(context).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(zoom)
                if (insideScroll) {
                    setOnTouchListener { view, event ->
                        val twoFingers = event.pointerCount > 1
                        view.parent.requestDisallowInterceptTouchEvent(twoFingers)
                        !twoFingers && event.actionMasked == MotionEvent.ACTION_MOVE
                    }
                }
                overlays.add(MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(point: GeoPoint): Boolean {
                        currentOnPick?.invoke(point.latitude, point.longitude)
                        return currentOnPick != null
                    }

                    override fun longPressHelper(point: GeoPoint) = false
                }))
            }
        },
        update = { map ->
            map.contentDescription = "$description. $state"
            val position = GeoPoint(latitude, longitude)
            if (map.tag != position) {
                map.controller.setCenter(position)
                map.tag = position
            }
            map.overlays.removeAll { it is Marker }
            if (showMarker) {
                map.overlays.add(Marker(map).apply {
                    this.position = position
                    icon = ContextCompat.getDrawable(map.context, R.drawable.ic_map_pin)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    setInfoWindow(null)
                })
            }
            map.invalidate()
        },
        onRelease = { it.onDetach() }
    )
}

fun formatCoordinates(latitude: Double, longitude: Double): String =
    String.format(Locale.US, "%.5f, %.5f", latitude, longitude)

@Composable
fun LocationPicker(
    latitude: Double?,
    longitude: Double?,
    onLocationSelected: (Double, Double) -> Unit,
    onUseCurrentLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        permissionDenied = result.values.none { it }
        if (!permissionDenied) onUseCurrentLocation()
    }
    val requestLocation = {
        permissionLauncher.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(R.string.location_title, Modifier.weight(1f))
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    IconButton(onClick = { expanded = true }, modifier = Modifier.requiredSize(48.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_expand),
                            contentDescription = stringResource(R.string.map_expand),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (latitude == null || longitude == null) {
                Text(
                    stringResource(R.string.location_missing),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OsmMap(
                latitude = latitude ?: GeoUtils.CENTER_LAT,
                longitude = longitude ?: GeoUtils.CENTER_LNG,
                showMarker = latitude != null && longitude != null,
                onPick = onLocationSelected,
                modifier = Modifier.fillMaxWidth().height(160.dp)
            )
            UseLocationButton(requestLocation)
            if (permissionDenied) {
                Text(
                    stringResource(R.string.location_permission_denied),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
                TextButton(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    )
                }) {
                    Text(stringResource(R.string.open_settings))
                }
            }
            Text(
                stringResource(R.string.location_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (expanded) {
        FullScreenMap(
            latitude = latitude,
            longitude = longitude,
            onLocationSelected = onLocationSelected,
            onUseCurrentLocation = requestLocation,
            onClose = { expanded = false }
        )
    }
}

@Composable
private fun UseLocationButton(onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.location_use_current))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullScreenMap(
    latitude: Double?,
    longitude: Double?,
    onLocationSelected: (Double, Double) -> Unit,
    onUseCurrentLocation: () -> Unit,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.location_title)) },
                    navigationIcon = {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.map_close))
                        }
                    }
                )
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                OsmMap(
                    latitude = latitude ?: GeoUtils.CENTER_LAT,
                    longitude = longitude ?: GeoUtils.CENTER_LNG,
                    showMarker = latitude != null && longitude != null,
                    insideScroll = false,
                    onPick = onLocationSelected,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)
                )
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.location_hint_fullscreen),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    UseLocationButton(onUseCurrentLocation)
                    Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.done))
                    }
                }
            }
        }
    }
}
