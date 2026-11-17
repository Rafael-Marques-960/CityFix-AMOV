package pt.isec.a2024152576.cityfix.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.location.Geocoder
import android.net.Uri
import android.provider.Settings
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.utils.GeoUtils
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

private data class MapAddressSuggestion(
    val label: String,
    val latitude: Double,
    val longitude: Double
)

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
    markers: List<Pair<Double, Double>> = emptyList(),
    useAreaCircles: Boolean = false,
    onPick: ((latitude: Double, longitude: Double) -> Unit)? = null
) {
    val currentOnPick by rememberUpdatedState(onPick)
    val description = stringResource(R.string.map_description)
    val state = if (showMarker || markers.isNotEmpty()) {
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
            map.overlays.removeAll { it is Marker || it is org.osmdroid.views.overlay.Polygon }
            val pinDrawable = ContextCompat.getDrawable(map.context, R.drawable.ic_map_pin)
            if (markers.isNotEmpty()) {
                if (useAreaCircles) {
                    markers.forEach { (lat, lng) ->
                        map.overlays.add(org.osmdroid.views.overlay.Polygon(map).apply {
                            points = org.osmdroid.views.overlay.Polygon.pointsAsCircle(GeoPoint(lat, lng), 400.0)
                            fillPaint.color = 0x33006A60
                            outlinePaint.color = 0xFF006A60.toInt()
                            outlinePaint.strokeWidth = 3f
                            outlinePaint.pathEffect = android.graphics.DashPathEffect(floatArrayOf(12f, 8f), 0f)
                            setInfoWindow(null)
                        })
                    }
                } else {
                    markers.forEach { (lat, lng) ->
                        map.overlays.add(Marker(map).apply {
                            this.position = GeoPoint(lat, lng)
                            icon = pinDrawable
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            setInfoWindow(null)
                        })
                    }
                }
            } else if (showMarker) {
                map.overlays.add(Marker(map).apply {
                    this.position = position
                    icon = pinDrawable
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    setInfoWindow(null)
                })
            }
            map.invalidate()
        },
        onRelease = { it.onDetach() }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadOnlyFullScreenMap(
    title: String,
    latitude: Double,
    longitude: Double,
    zoom: Double = ZOOM_CITY,
    showMarker: Boolean = false,
    markers: List<Pair<Double, Double>> = emptyList(),
    useAreaCircles: Boolean = false,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(title) },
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
                    latitude = latitude,
                    longitude = longitude,
                    zoom = zoom,
                    showMarker = showMarker,
                    insideScroll = false,
                    markers = markers,
                    useAreaCircles = useAreaCircles,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
                Button(
                    onClick = onClose,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(stringResource(R.string.done))
                }
            }
        }
    }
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
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var suggestions by remember { mutableStateOf(emptyList<MapAddressSuggestion>()) }
    var userTyping by remember { mutableStateOf(false) }
    var lockedSelection by remember { mutableStateOf<String?>(null) }
    var lastResolvedCoords by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    LaunchedEffect(latitude, longitude) {
        if (latitude != null && longitude != null) {
            val coords = latitude to longitude
            if (lastResolvedCoords != coords) {
                lastResolvedCoords = coords
                val address = reverseGeocodeAddress(context, latitude, longitude)
                if (!address.isNullOrBlank()) {
                    userTyping = false
                    searchQuery = address
                }
            }
        }
    }

    LaunchedEffect(searchQuery, userTyping) {
        if (!userTyping) return@LaunchedEffect
        val trimmed = searchQuery.trim()
        if (trimmed.length < 3) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(300L)
        if (!userTyping) return@LaunchedEffect
        suggestions = searchAddressSuggestions(
            context = context,
            query = trimmed,
            biasLat = latitude ?: GeoUtils.CENTER_LAT,
            biasLng = longitude ?: GeoUtils.CENTER_LNG
        )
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
            Column(Modifier.fillMaxSize().padding(padding)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { newValue ->
                        val locked = lockedSelection
                        if (locked != null) {
                            searchQuery = locked
                        } else {
                            userTyping = true
                            searchQuery = newValue
                        }
                    },
                    placeholder = { Text(stringResource(R.string.location_search_hint)) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = {
                                lockedSelection = null
                                userTyping = false
                                searchQuery = ""
                                suggestions = emptyList()
                            }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = stringResource(R.string.location_search_clear)
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    OsmMap(
                        latitude = latitude ?: GeoUtils.CENTER_LAT,
                        longitude = longitude ?: GeoUtils.CENTER_LNG,
                        showMarker = latitude != null && longitude != null,
                        insideScroll = false,
                        onPick = { lat, lng ->
                            lockedSelection = null
                            userTyping = false
                            suggestions = emptyList()
                            lastResolvedCoords = lat to lng
                            focusManager.clearFocus()
                            onLocationSelected(lat, lng)
                            scope.launch {
                                val address = reverseGeocodeAddress(context, lat, lng)
                                if (!address.isNullOrBlank()) {
                                    userTyping = false
                                    searchQuery = address
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize().padding(top = 8.dp)
                    )

                    if (suggestions.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            tonalElevation = 4.dp,
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                        ) {
                            Column(Modifier.verticalScroll(rememberScrollState())) {
                                suggestions.forEachIndexed { index, suggestion ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val chosen = suggestion.label
                                                lockedSelection = chosen
                                                userTyping = false
                                                searchQuery = chosen
                                                suggestions = emptyList()
                                                lastResolvedCoords = suggestion.latitude to suggestion.longitude
                                                onLocationSelected(suggestion.latitude, suggestion.longitude)
                                                focusManager.clearFocus()
                                                scope.launch {
                                                    delay(200L)
                                                    if (lockedSelection == chosen) {
                                                        lockedSelection = null
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = suggestion.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (index < suggestions.lastIndex) {
                                        HorizontalDivider()
                                    }
                                }
                            }
                        }
                    }
                }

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

private suspend fun searchAddressSuggestions(
    context: Context,
    query: String,
    biasLat: Double,
    biasLng: Double
): List<MapAddressSuggestion> = withContext(Dispatchers.IO) {
    val photonResults = try {
        val url = URL("https://photon.komoot.io/api/?q=${Uri.encode(query)}&lat=$biasLat&lon=$biasLng&limit=10")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 4000
            readTimeout = 4000
            setRequestProperty("User-Agent", context.packageName)
        }
        try {
            val response = connection.inputStream.bufferedReader().use { it.readText() }
            val features = Json.parseToJsonElement(response).jsonObject["features"]?.jsonArray.orEmpty()
            features.mapNotNull { element ->
                (element as? JsonObject)?.let(::parsePhotonFeature)
            }.distinctBy { it.label }.take(5)
        } finally {
            connection.disconnect()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        emptyList()
    }

    if (photonResults.isNotEmpty()) return@withContext photonResults

    @Suppress("DEPRECATION")
    val addresses = try {
        Geocoder(context, Locale.getDefault()).getFromLocationName(query, 5).orEmpty()
    } catch (_: Exception) {
        emptyList()
    }
    addresses.mapNotNull { address ->
        val label = address.getAddressLine(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        MapAddressSuggestion(label, address.latitude, address.longitude)
    }.distinctBy { it.label }.take(5)
}

private suspend fun reverseGeocodeAddress(
    context: Context,
    lat: Double,
    lng: Double
): String? = withContext(Dispatchers.IO) {
    val photonAddress = try {
        val url = URL("https://photon.komoot.io/reverse?lat=$lat&lon=$lng")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 4000
            readTimeout = 4000
            setRequestProperty("User-Agent", context.packageName)
        }
        try {
            val response = connection.inputStream.bufferedReader().use { it.readText() }
            val feature = Json.parseToJsonElement(response).jsonObject["features"]?.jsonArray?.firstOrNull()
            (feature as? JsonObject)?.let(::parsePhotonFeature)?.label
        } finally {
            connection.disconnect()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    if (!photonAddress.isNullOrBlank()) return@withContext photonAddress
    GeoUtils.findAddressFromCoordinates(context, lat, lng)
}

private fun parsePhotonFeature(feature: JsonObject): MapAddressSuggestion? {
    val coords = (feature["geometry"] as? JsonObject)?.get("coordinates")?.jsonArray
    val lon = (coords?.getOrNull(0) as? JsonPrimitive)?.doubleOrNull ?: return null
    val lat = (coords.getOrNull(1) as? JsonPrimitive)?.doubleOrNull ?: return null
    val props = feature["properties"] as? JsonObject ?: return null
    val name = props.text("name")
    val street = props.text("street")
    val houseNumber = props.text("housenumber")
    val locality = props.text("locality")
    val district = props.text("district")
    val city = props.text("city")
    val county = props.text("county")

    val streetWithNumber = listOfNotNull(street ?: name, houseNumber)
        .joinToString(" ")
        .ifBlank { null }
    val title = if (name != null && street != null && name != street) {
        listOfNotNull(name, streetWithNumber).joinToString(", ")
    } else {
        streetWithNumber
    }
    val area = locality ?: district
    val town = city ?: county
    val subtitle = listOfNotNull(area, town?.takeIf { it != area })
        .joinToString(", ")
        .ifBlank { null }
    val label = listOfNotNull(
        title,
        subtitle?.takeIf { !it.equals(title, ignoreCase = true) }
    ).joinToString(", ").ifBlank { return null }

    return MapAddressSuggestion(label, lat, lon)
}

private fun JsonObject.text(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
