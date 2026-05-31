package mmarca.tech.wanderer.features.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mmarca.tech.wanderer.core.design.EmptyState
import mmarca.tech.wanderer.core.design.ErrorState
import mmarca.tech.wanderer.core.design.LoadingState
import mmarca.tech.wanderer.core.design.TrailCard
import mmarca.tech.wanderer.core.model.TrailDto
import mmarca.tech.wanderer.core.network.WandererRepository
import mmarca.tech.wanderer.core.storage.AppPreferences
import mmarca.tech.wanderer.core.util.TrailFilter
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    prefs: AppPreferences,
    repository: WandererRepository,
    onTrail: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var trails by remember { mutableStateOf<List<TrailDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var actor by remember { mutableStateOf<String?>(null) }
    var showList by remember { mutableStateOf(true) }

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
                    Button(onClick = { showList = true }, modifier = Modifier.fillMaxWidth()) { Text("${trails.size} trails in list") }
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
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            MapLibre.getInstance(context)
            MapView(context).apply {
                onCreate(null)
                getMapAsync { map ->
                    map.setStyle(Style.Builder().fromUri("https://demotiles.maplibre.org/style.json"))
                    val first = trails.firstOrNull { it.lat != null && it.lon != null }
                    val target = LatLng(first?.lat ?: 48.137154, first?.lon ?: 11.576124)
                    map.cameraPosition = CameraPosition.Builder()
                        .target(target)
                        .zoom(if (first == null) 3.0 else 11.0)
                        .build()
                }
            }
        },
        update = { mapView ->
            mapView.getMapAsync { map ->
                trails.firstOrNull { it.lat != null && it.lon != null }?.let {
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(it.lat ?: 0.0, it.lon ?: 0.0))
                        .zoom(11.0)
                        .build()
                }
            }
        },
    )

    DisposableEffect(Unit) {
        onDispose { }
    }
}
