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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.input.ImeAction
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import pt.isec.a2024152576.cityfix.utils.AddressSuggestion
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.utils.GeoUtils
import java.util.Locale

const val ZOOM_STREET = 17.0
const val ZOOM_CITY = 11.5

data class MapPin(
    val latitude: Double,
    val longitude: Double,
    val title: String = ""
)

@Composable
fun OsmMap(
    latitude: Double,
    longitude: Double,
    modifier: Modifier = Modifier,
    zoom: Double = ZOOM_STREET,
    showMarker: Boolean = true,
    insideScroll: Boolean = true,
    pins: List<MapPin> = emptyList(),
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
            pins.forEach { pin ->
                map.overlays.add(Marker(map).apply {
                    this.position = GeoPoint(pin.latitude, pin.longitude)
                    this.title = pin.title
                    icon = ContextCompat.getDrawable(map.context, R.drawable.ic_map_pin)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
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
        shape = RoundedCornerShape(16.dp),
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
    val context = LocalContext.current
    var streetQuery by rememberSaveable { mutableStateOf("") }
    var isUserTyping by remember { mutableStateOf(false) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf(false) }
    var suggestions by remember { mutableStateOf(emptyList<AddressSuggestion>()) }
    var showSuggestions by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(latitude, longitude) {
        if (latitude != null && longitude != null && streetQuery.isBlank()) {
            val resolved = GeoUtils.findAddressFromCoordinates(context, latitude, longitude)
            if (!resolved.isNullOrBlank()) {
                isUserTyping = false
                streetQuery = resolved
            }
        }
    }

    LaunchedEffect(streetQuery, isUserTyping) {
        if (isUserTyping && streetQuery.length >= 3) {
            delay(350)
            isSearching = true
            val results = GeoUtils.searchAddressSuggestions(context, streetQuery)
            suggestions = results
            showSuggestions = results.isNotEmpty()
            isSearching = false
        } else if (streetQuery.length < 3) {
            suggestions = emptyList()
            showSuggestions = false
        }
    }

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
            Box(Modifier.fillMaxSize().padding(padding)) {
                Column(Modifier.fillMaxSize()) {
                    Spacer(Modifier.height(76.dp))
                    OsmMap(
                        latitude = latitude ?: GeoUtils.CENTER_LAT,
                        longitude = longitude ?: GeoUtils.CENTER_LNG,
                        showMarker = latitude != null && longitude != null,
                        insideScroll = false,
                        onPick = { lat, lng ->
                            showSuggestions = false
                            isUserTyping = false
                            onLocationSelected(lat, lng)
                            coroutineScope.launch {
                                val addr = GeoUtils.findAddressFromCoordinates(context, lat, lng)
                                if (!addr.isNullOrBlank()) {
                                    streetQuery = addr
                                    searchError = false
                                }
                            }
                        },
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

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    OutlinedTextField(
                        value = streetQuery,
                        onValueChange = {
                            streetQuery = it
                            isUserTyping = true
                            searchError = false
                        },
                        label = { Text(stringResource(R.string.location_search_street)) },
                        placeholder = { Text(stringResource(R.string.location_search_street_hint)) },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (isSearching) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else if (streetQuery.isNotBlank()) {
                                IconButton(onClick = {
                                    coroutineScope.launch {
                                        isSearching = true
                                        val coords = GeoUtils.findCoordinatesFromAddress(context, streetQuery)
                                        if (coords != null) {
                                            onLocationSelected(coords.first, coords.second)
                                            searchError = false
                                            showSuggestions = false
                                        } else {
                                            searchError = true
                                        }
                                        isSearching = false
                                    }
                                }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = stringResource(R.string.search))
                                }
                            }
                        },
                        singleLine = true,
                        isError = searchError,
                        supportingText = if (searchError) {
                            { Text(stringResource(R.string.location_street_not_found)) }
                        } else null,
                        shape = RoundedCornerShape(24.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            if (streetQuery.isNotBlank()) {
                                coroutineScope.launch {
                                    isSearching = true
                                    val coords = GeoUtils.findCoordinatesFromAddress(context, streetQuery)
                                    if (coords != null) {
                                        onLocationSelected(coords.first, coords.second)
                                        searchError = false
                                        showSuggestions = false
                                    } else {
                                        searchError = true
                                    }
                                    isSearching = false
                                }
                            }
                        }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (showSuggestions && suggestions.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 8.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp)
                            ) {
                                items(suggestions) { suggestion ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                isUserTyping = false
                                                streetQuery = suggestion.title
                                                showSuggestions = false
                                                searchError = false
                                                onLocationSelected(suggestion.latitude, suggestion.longitude)
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = suggestion.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = suggestion.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
