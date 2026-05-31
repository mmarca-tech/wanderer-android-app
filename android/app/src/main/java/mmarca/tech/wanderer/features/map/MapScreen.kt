package mmarca.tech.wanderer.features.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import mmarca.tech.wanderer.core.design.EmptyState
import mmarca.tech.wanderer.core.design.ErrorState
import mmarca.tech.wanderer.core.design.LoadingState
import mmarca.tech.wanderer.core.design.TrailCard
import mmarca.tech.wanderer.core.model.TrailDto
import mmarca.tech.wanderer.core.network.WandererRepository
import mmarca.tech.wanderer.core.storage.AppPreferences
import mmarca.tech.wanderer.core.storage.SettingsStore
import mmarca.tech.wanderer.core.util.TrailFilter
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    prefs: AppPreferences,
    repository: WandererRepository,
    settingsStore: SettingsStore,
    onTrail: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var trails by remember { mutableStateOf<List<TrailDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var actor by remember { mutableStateOf<String?>(null) }
    var showList by remember { mutableStateOf(true) }
    var selectedMapStyle by remember(prefs.mapStyle) { mutableStateOf(prefs.mapStyle) }

    fun load() {
        scope.launch {
            loading = true
            actor = actor ?: repository.currentActor()
            runCatching {
                repository.trails(TrailFilter(query = query), page = 1, perPage = 50, currentActor = actor)
            }.onSuccess {
                trails = it.items
                error = null
            }.onFailure {
                error = it.message
            }
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            WandererMap(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                trails = trails,
                serverUrl = prefs.serverUrl,
                mapStyleId = selectedMapStyle,
            )
            Card(Modifier.fillMaxWidth().padding(12.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Search trails, lists, places") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Button(onClick = { load() }, modifier = Modifier.fillMaxWidth()) { Text("Search map") }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { showList = true }, modifier = Modifier.weight(1f)) { Text("${trails.size} trails in list") }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        items(onlineMapStyles, key = { it.id }) { style ->
                            FilterChip(
                                selected = selectedMapStyle == style.id,
                                onClick = {
                                    selectedMapStyle = style.id
                                    scope.launch { settingsStore.setMapStyle(style.id) }
                                },
                                label = { Text(style.label) },
                            )
                        }
                    }
                }
            }
        }

        if (showList) {
            ModalBottomSheet(onDismissRequest = { showList = false }) {
                Text("Map trails", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp))
                if (loading) {
                    LoadingState()
                } else if (error != null) {
                    ErrorState(error ?: "Unable to load map trails", onRetry = { load() })
                } else if (trails.isEmpty()) {
                    EmptyState("No trails", "Move the map or change filters to search again.")
                } else {
                    LazyColumn(
                        modifier = Modifier.height(420.dp).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(trails, key = { it.id ?: it.name }) { trail ->
                            TrailCard(trail = trail, unit = prefs.unit, onClick = { trail.id?.let(onTrail) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WandererMap(
    trails: List<TrailDto>,
    serverUrl: String,
    mapStyleId: String,
    modifier: Modifier = Modifier,
) {
    val mapView = rememberMapViewWithLifecycle()
    val styleLoaded = remember(serverUrl, mapStyleId) { AtomicBoolean(false) }
    val styleBuilder = remember(serverUrl, mapStyleId) { mapStyleBuilder(serverUrl, mapStyleId) }
    val trailTargets = remember(trails) { trails.mapNotNull { it.latLngOrNull() } }
    val cameraKey = trailTargets.joinToString("|") { "${it.latitude}:${it.longitude}" }

    LaunchedEffect(mapView, styleBuilder, cameraKey) {
        mapView.getMapAsync { map ->
            map.uiSettings.isCompassEnabled = true
            map.uiSettings.isAttributionEnabled = true
            if (styleLoaded.compareAndSet(false, true)) {
                map.setStyle(styleBuilder) { style ->
                    updateTrailLayers(style, trails)
                    moveToTrails(map, trailTargets)
                }
            } else {
                map.getStyle { style ->
                    updateTrailLayers(style, trails)
                    moveToTrails(map, trailTargets)
                }
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { mapView },
    )
}

@Composable
private fun rememberMapViewWithLifecycle(): MapView {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply { onCreate(null) }
    }

    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            mapView.onStart()
        }
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            mapView.onResume()
        }

        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    return mapView
}

private fun mapStyleBuilder(serverUrl: String, mapStyleId: String): Style.Builder {
    return when (mapStyleId) {
        "carto-light" -> Style.Builder().fromUri("https://basemaps.cartocdn.com/gl/positron-gl-style/style.json")
        "carto-dark" -> Style.Builder().fromUri("https://basemaps.cartocdn.com/gl/dark-matter-gl-style/style.json")
        "opentopo" -> Style.Builder().fromJson(
            rasterStyleJson(
                sourceId = "openTopoMap",
                name = "OpenTopoMap",
                tiles = listOf("https://tile.opentopomap.org/{z}/{x}/{y}.png"),
                maxZoom = 17,
                attribution = "OpenTopoMap, OpenStreetMap contributors",
            ),
        )
        "openhiking" -> Style.Builder().fromJson(
            rasterStyleJson(
                sourceId = "openHikingMap",
                name = "OpenHikingMap",
                tiles = listOf("https://maps.refuges.info/hiking/{z}/{x}/{y}.png"),
                maxZoom = 18,
                attribution = "OpenHikingMap, OpenStreetMap contributors",
            ),
        )
        "cyclosm" -> Style.Builder().fromJson(
            rasterStyleJson(
                sourceId = "cyclOSM",
                name = "CyclOSM",
                tiles = listOf(
                    "https://a.tile-cyclosm.openstreetmap.fr/cyclosm/{z}/{x}/{y}.png",
                    "https://b.tile-cyclosm.openstreetmap.fr/cyclosm/{z}/{x}/{y}.png",
                    "https://c.tile-cyclosm.openstreetmap.fr/cyclosm/{z}/{x}/{y}.png",
                ),
                maxZoom = 18,
                attribution = "CyclOSM, OpenStreetMap contributors",
            ),
        )
        else -> {
            val styleUrl = if (serverUrl.isBlank()) {
                "https://basemaps.cartocdn.com/gl/positron-gl-style/style.json"
            } else {
                "${serverUrl.trimEnd('/')}/styles/ofm.json"
            }
            Style.Builder().fromUri(styleUrl)
        }
    }
}

private fun rasterStyleJson(
    sourceId: String,
    name: String,
    tiles: List<String>,
    maxZoom: Int,
    attribution: String,
): String {
    val tileJson = tiles.joinToString(",") { "\"$it\"" }
    return """
        {
          "version": 8,
          "name": "$name",
          "glyphs": "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf",
          "sources": {
            "$sourceId": {
              "type": "raster",
              "tiles": [$tileJson],
              "tileSize": 256,
              "maxzoom": $maxZoom,
              "attribution": "$attribution"
            }
          },
          "layers": [
            {
              "id": "$sourceId",
              "type": "raster",
              "source": "$sourceId"
            }
          ]
        }
    """.trimIndent()
}

private fun moveToTrails(
    map: org.maplibre.android.maps.MapLibreMap,
    targets: List<LatLng>,
) {
    when (targets.size) {
        0 -> {
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(58.75, 25.0))
                .zoom(6.5)
                .build()
        }
        1 -> map.moveCamera(CameraUpdateFactory.newLatLngZoom(targets.first(), 12.0))
        else -> {
            val bounds = LatLngBounds.Builder().includes(targets).build()
            map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 56))
        }
    }
}

private fun updateTrailLayers(style: Style, trails: List<TrailDto>) {
    val pointFeatures = trails.mapNotNull { trail ->
        val lat = trail.lat ?: return@mapNotNull null
        val lon = trail.lon ?: return@mapNotNull null
        Feature.fromGeometry(Point.fromLngLat(lon, lat)).apply {
            addStringProperty("trail", trail.id.orEmpty())
            addStringProperty("name", trail.name)
        }
    }
    val lineFeatures = trails.mapNotNull { trail ->
        val polyline = trail.polyline?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        runCatching {
            Feature.fromGeometry(LineString.fromPolyline(polyline, 5)).apply {
                addStringProperty("trail", trail.id.orEmpty())
                addStringProperty("name", trail.name)
            }
        }.getOrNull()
    }

    upsertGeoJsonSource(style, TRAIL_POINTS_SOURCE_ID, FeatureCollection.fromFeatures(pointFeatures))
    upsertGeoJsonSource(style, TRAIL_PREVIEW_SOURCE_ID, FeatureCollection.fromFeatures(lineFeatures))

    if (style.getLayer(TRAIL_PREVIEW_LAYER_ID) == null) {
        style.addLayer(
            LineLayer(TRAIL_PREVIEW_LAYER_ID, TRAIL_PREVIEW_SOURCE_ID).withProperties(
                lineColor("#2f855a"),
                lineWidth(4.5f),
                lineOpacity(0.85f),
            ),
        )
    }
    if (style.getLayer(TRAIL_POINTS_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(TRAIL_POINTS_LAYER_ID, TRAIL_POINTS_SOURCE_ID).withProperties(
                circleColor("#242734"),
                circleRadius(7f),
                circleStrokeWidth(2.5f),
                circleStrokeColor("#ffffff"),
            ),
        )
    }
}

private fun upsertGeoJsonSource(
    style: Style,
    id: String,
    collection: FeatureCollection,
) {
    val existing = style.getSourceAs<GeoJsonSource>(id)
    if (existing != null) {
        existing.setGeoJson(collection)
    } else {
        style.addSource(GeoJsonSource(id, collection))
    }
}

private fun TrailDto.latLngOrNull(): LatLng? {
    val lat = lat ?: return null
    val lon = lon ?: return null
    if (lat == 0.0 && lon == 0.0) return null
    return LatLng(lat, lon)
}

private const val TRAIL_POINTS_SOURCE_ID = "wanderer-trail-points"
private const val TRAIL_POINTS_LAYER_ID = "wanderer-trail-points"
private const val TRAIL_PREVIEW_SOURCE_ID = "wanderer-trail-previews"
private const val TRAIL_PREVIEW_LAYER_ID = "wanderer-trail-previews"

private data class OnlineMapStyle(val id: String, val label: String)

private val onlineMapStyles = listOf(
    OnlineMapStyle("openfreemap", "OpenFreeMap"),
    OnlineMapStyle("carto-light", "Carto Light"),
    OnlineMapStyle("carto-dark", "Carto Dark"),
    OnlineMapStyle("opentopo", "OpenTopo"),
    OnlineMapStyle("openhiking", "OpenHiking"),
    OnlineMapStyle("cyclosm", "CyclOSM"),
)
