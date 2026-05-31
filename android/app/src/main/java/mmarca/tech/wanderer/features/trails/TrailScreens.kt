package mmarca.tech.wanderer.features.trails

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mmarca.tech.wanderer.core.design.ActionGrid
import mmarca.tech.wanderer.core.design.EmptyState
import mmarca.tech.wanderer.core.design.ErrorState
import mmarca.tech.wanderer.core.design.LabeledTextField
import mmarca.tech.wanderer.core.design.LoadingState
import mmarca.tech.wanderer.core.design.MetricRow
import mmarca.tech.wanderer.core.design.SectionTitle
import mmarca.tech.wanderer.core.design.TrailCard
import mmarca.tech.wanderer.core.design.VerticalSpacer
import mmarca.tech.wanderer.core.design.trailFeatureActions
import mmarca.tech.wanderer.core.model.CommentDto
import mmarca.tech.wanderer.core.model.SummitLogDto
import mmarca.tech.wanderer.core.model.TrailDto
import mmarca.tech.wanderer.core.network.TrailSearchPayload
import mmarca.tech.wanderer.core.network.WandererRepository
import mmarca.tech.wanderer.core.storage.AppPreferences
import mmarca.tech.wanderer.core.util.TrailFilter
import mmarca.tech.wanderer.core.util.formatDistance
import mmarca.tech.wanderer.core.util.formatDuration
import mmarca.tech.wanderer.core.util.formatElevation
import java.io.File

@Composable
fun TrailsScreen(
    prefs: AppPreferences,
    repository: WandererRepository,
    onTrail: (String) -> Unit,
    onNewTrail: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var filter by remember { mutableStateOf(TrailFilter(sort = prefs.trailSort, sortOrder = prefs.trailSortOrder)) }
    var payload by remember { mutableStateOf<TrailSearchPayload?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var actor by remember { mutableStateOf<String?>(null) }

    fun load() {
        scope.launch {
            loading = true
            actor = actor ?: repository.currentActor()
            runCatching { repository.trails(filter, page = 1, perPage = 25, currentActor = actor) }
                .onSuccess { payload = it; error = null }
                .onFailure { error = it.message }
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionTitle("Trails")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = filter.query,
                    onValueChange = { filter = filter.copy(query = it) },
                    label = { Text("Search trails") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                Button(onClick = { load() }) { Text("Search") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filter.completed == true, onClick = { filter = filter.copy(completed = if (filter.completed == true) null else true); load() }, label = { Text("Completed") })
                FilterChip(selected = filter.liked, onClick = { filter = filter.copy(liked = !filter.liked); load() }, label = { Text("Liked") })
                FilterChip(selected = filter.showShared, onClick = { filter = filter.copy(showShared = !filter.showShared); load() }, label = { Text("Shared") })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = filter.showPublic, onCheckedChange = { filter = filter.copy(showPublic = it); load() })
                Text("Public")
                Checkbox(checked = filter.showPrivate, onCheckedChange = { filter = filter.copy(showPrivate = it); load() })
                Text("Private")
            }
            OutlinedButton(onClick = onNewTrail, modifier = Modifier.fillMaxWidth()) { Text("New trail") }
        }
        if (loading) {
            item { LoadingState() }
        } else if (error != null) {
            item { ErrorState(error ?: "Unable to load trails", onRetry = { load() }) }
        } else {
            val trails = payload?.items.orEmpty()
            if (trails.isEmpty()) {
                item { EmptyState("No trails", "Adjust filters, search another area, or create a new trail.") }
            } else {
                items(trails, key = { it.id ?: it.name }) { trail ->
                    TrailCard(trail, prefs.unit, onClick = { trail.id?.let(onTrail) })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrailDetailScreen(
    id: String,
    prefs: AppPreferences,
    repository: WandererRepository,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onMap: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var trail by remember { mutableStateOf<TrailDto?>(null) }
    var comments by remember { mutableStateOf<List<CommentDto>>(emptyList()) }
    var summitLogs by remember { mutableStateOf<List<SummitLogDto>>(emptyList()) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var newComment by remember { mutableStateOf("") }
    var actor by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }

    fun load() {
        scope.launch {
            loading = true
            runCatching {
                actor = repository.currentActor()
                val t = repository.trail(id)
                trail = t
                comments = repository.comments(id).items
                summitLogs = repository.summitLogs(id).items
            }.onFailure { error = it.message }
            loading = false
        }
    }

    LaunchedEffect(id) { load() }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text("Trail", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
        }
        if (loading) {
            item { LoadingState() }
        } else if (error != null) {
            item { ErrorState(error ?: "Unable to load trail", onRetry = { load() }) }
        } else {
            val current = trail
            if (current == null) {
                item { EmptyState("Not found", "The trail could not be loaded.") }
            } else {
                item {
                    Text(current.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(current.location ?: "-")
                    MetricRow(
                        listOf(
                            formatDistance(current.distance, prefs.unit),
                            formatDuration(current.duration),
                            formatElevation(current.elevationGain, prefs.unit),
                            current.difficulty ?: "easy",
                        ),
                    )
                    Text(current.description ?: "", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val actorId = actor
                            val trailId = current.id
                            if (actorId != null && trailId != null) {
                                scope.launch { repository.likeTrail(trailId, actorId) }
                            }
                        }) {
                            Icon(Icons.Default.Favorite, null)
                            Text(" Like (${current.likeCount})")
                        }
                        OutlinedButton(onClick = { current.id?.let(onEdit) }) { Text("Edit") }
                    }
                    ScrollableTabRow(selectedTabIndex = selectedTab) {
                        listOf("Summit book", "Photos", "Comments", "Waypoints", "Actions").forEachIndexed { index, label ->
                            Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(label) })
                        }
                    }
                }
                when (selectedTab) {
                    0 -> {
                        item {
                            Button(
                                onClick = {
                                    val trailId = current.id ?: return@Button
                                    val actorId = actor ?: return@Button
                                    scope.launch {
                                        repository.createSummitLog(SummitLogDto(date = java.time.LocalDate.now().toString(), author = actorId, trail = trailId))
                                        summitLogs = repository.summitLogs(trailId).items
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Default.Flag, null)
                                Text(" Add entry")
                            }
                        }
                        items(summitLogs, key = { it.id ?: it.date }) { log ->
                            androidx.compose.material3.Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(log.date, fontWeight = FontWeight.SemiBold)
                                    Text(log.text ?: "")
                                    MetricRow(listOf(formatDistance(log.distance, prefs.unit), formatDuration(log.duration), formatElevation(log.elevationGain, prefs.unit)))
                                }
                            }
                        }
                    }
                    1 -> item {
                        EmptyState("Photos and videos", "${current.photos.size} media item(s). Native gallery loading is wired through file endpoints and Coil in the next UI refinement pass.")
                    }
                    2 -> {
                        item {
                            LabeledTextField(newComment, { newComment = it }, "Add comment", singleLine = false)
                            Button(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    val actorId = actor
                                    val trailId = current.id
                                    if (actorId != null && trailId != null && newComment.isNotBlank()) {
                                        scope.launch {
                                            repository.createComment(trailId, actorId, newComment)
                                            newComment = ""
                                            comments = repository.comments(trailId).items
                                        }
                                    }
                                },
                            ) { Text("Post comment") }
                        }
                        items(comments, key = { it.id ?: it.created.orEmpty() }) { comment ->
                            androidx.compose.material3.Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(comment.expand?.author?.preferredUsername ?: comment.author, fontWeight = FontWeight.SemiBold)
                                    Text(comment.text)
                                }
                            }
                        }
                    }
                    3 -> {
                        val waypoints = current.expand?.waypoints.orEmpty()
                        if (waypoints.isEmpty()) item { EmptyState("No waypoints", "Waypoints attached to the trail will appear here.") }
                        items(waypoints, key = { it.id ?: "${it.lat},${it.lon}" }) { waypoint ->
                            androidx.compose.material3.Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(waypoint.name.orEmpty().ifBlank { waypoint.icon ?: "Waypoint" }, fontWeight = FontWeight.SemiBold)
                                    Text(waypoint.description.orEmpty())
                                    Text("${waypoint.lat}, ${waypoint.lon}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    4 -> item {
                        ActionGrid(
                            actions = trailFeatureActions { action ->
                                when (action) {
                                    "edit" -> current.id?.let(onEdit)
                                    "map" -> onMap()
                                    "delete" -> current.id?.let { trailId ->
                                        scope.launch {
                                            repository.deleteTrail(trailId)
                                            onBack()
                                        }
                                    }
                                    "merge" -> current.id?.let { trailId ->
                                        scope.launch { runCatching { repository.similarTrails(trailId) } }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TrailEditorScreen(
    id: String,
    repository: WandererRepository,
    onSaved: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var trailId by remember { mutableStateOf(id) }
    var name by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf("easy") }
    var public by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    var actor by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var importStatus by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        importStatus = uri?.toString() ?: "No file selected"
    }

    LaunchedEffect(id) {
        actor = repository.currentActor()
        if (id != "new") {
            runCatching { repository.trail(id) }.onSuccess {
                trailId = it.id ?: id
                name = it.name
                location = it.location.orEmpty()
                description = it.description.orEmpty()
                difficulty = it.difficulty ?: "easy"
                public = it.public
                completed = it.completed
            }.onFailure { error = it.message }
        }
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(if (id == "new") "New trail" else "Edit trail", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            LabeledTextField(name, { name = it }, "Name")
            LabeledTextField(location, { location = it }, "Location")
            LabeledTextField(description, { description = it }, "Description", singleLine = false)
            LabeledTextField(difficulty, { difficulty = it }, "Difficulty: easy, moderate, difficult")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Public")
                Switch(checked = public, onCheckedChange = { public = it })
                Text("Completed")
                Switch(checked = completed, onCheckedChange = { completed = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { importLauncher.launch("*/*") }, modifier = Modifier.weight(1f)) { Text("Import GPX/FIT/KML") }
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
            }
            importStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            Text("Route tools", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = {}, modifier = Modifier.weight(1f)) { Text("Draw") }
                OutlinedButton(onClick = {}, modifier = Modifier.weight(1f)) { Text("Route") }
                OutlinedButton(onClick = {}, modifier = Modifier.weight(1f)) { Text("Crop") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = {}, modifier = Modifier.weight(1f)) { Text("Reverse") }
                OutlinedButton(onClick = {}, modifier = Modifier.weight(1f)) { Text("Elevation") }
                OutlinedButton(onClick = {}, modifier = Modifier.weight(1f)) { Text("Waypoint") }
            }
            VerticalSpacer()
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    scope.launch {
                        val author = actor.orEmpty()
                        val model = TrailDto(
                            id = trailId.takeIf { it != "new" },
                            name = name,
                            location = location,
                            description = description,
                            difficulty = difficulty,
                            public = public,
                            completed = completed,
                            author = author,
                        )
                        runCatching {
                            if (trailId == "new") repository.createTrailJson(model) else repository.updateTrailJson(model)
                        }.onSuccess { saved ->
                            saved.id?.let(onSaved)
                        }.onFailure { error = it.message }
                    }
                },
            ) { Text("Save trail") }
            error?.let { ErrorState(it) }
        }
    }
}
