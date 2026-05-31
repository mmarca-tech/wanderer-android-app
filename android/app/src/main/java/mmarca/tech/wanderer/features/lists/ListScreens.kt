package mmarca.tech.wanderer.features.lists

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mmarca.tech.wanderer.core.design.EmptyState
import mmarca.tech.wanderer.core.design.ErrorState
import mmarca.tech.wanderer.core.design.ListCard
import mmarca.tech.wanderer.core.design.LoadingState
import mmarca.tech.wanderer.core.design.SectionTitle
import mmarca.tech.wanderer.core.design.TrailCard
import mmarca.tech.wanderer.core.model.WandererListDto
import mmarca.tech.wanderer.core.network.ListFilterPayload
import mmarca.tech.wanderer.core.network.WandererRepository
import mmarca.tech.wanderer.core.storage.AppPreferences

@Composable
fun ListsScreen(
    prefs: AppPreferences,
    repository: WandererRepository,
    onList: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var lists by remember { mutableStateOf<List<WandererListDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var newListName by remember { mutableStateOf("") }
    var actor by remember { mutableStateOf<String?>(null) }

    fun load() {
        scope.launch {
            loading = true
            actor = actor ?: repository.currentActor()
            runCatching { repository.lists(ListFilterPayload(query = query), page = 1, perPage = 25) }
                .onSuccess { lists = it.items; error = null }
                .onFailure { error = it.message }
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SectionTitle("Lists")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search lists") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                Button(onClick = { load() }) { Text("Search") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = newListName,
                    onValueChange = { newListName = it },
                    label = { Text("New list") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                Button(
                    onClick = {
                        scope.launch {
                            val author = actor.orEmpty()
                            runCatching { repository.createList(WandererListDto(name = newListName, author = author)) }
                                .onSuccess {
                                    newListName = ""
                                    load()
                                }
                                .onFailure { error = it.message }
                        }
                    },
                ) { Text("Create") }
            }
        }
        if (loading) {
            item { LoadingState() }
        } else if (error != null) {
            item { ErrorState(error ?: "Unable to load lists", onRetry = { load() }) }
        } else if (lists.isEmpty()) {
            item { EmptyState("No lists", "Create custom lists to organize trails.") }
        } else {
            items(lists, key = { it.id ?: it.name }) { list ->
                ListCard(list, prefs.unit, onClick = { list.id?.let(onList) })
            }
        }
    }
}

@Composable
fun ListDetailScreen(
    id: String,
    prefs: AppPreferences,
    repository: WandererRepository,
    onTrail: (String) -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<WandererListDto?>(null) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var public by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }

    fun load() {
        scope.launch {
            loading = true
            runCatching { repository.list(id) }
                .onSuccess {
                    list = it
                    name = it.name
                    description = it.description.orEmpty()
                    public = it.public
                    error = null
                }
                .onFailure { error = it.message }
            loading = false
        }
    }

    LaunchedEffect(id) { load() }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text("List", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
        }
        if (loading) {
            item { LoadingState() }
        } else if (error != null) {
            item { ErrorState(error ?: "Unable to load list", onRetry = { load() }) }
        } else {
            val current = list
            if (current == null) {
                item { EmptyState("Not found", "The list could not be loaded.") }
            } else {
                item {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(description, { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Public")
                        Switch(checked = public, onCheckedChange = { public = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        repository.updateList(current.copy(name = name, description = description, public = public))
                                    }.onSuccess { load() }.onFailure { error = it.message }
                                }
                            },
                        ) {
                            Icon(Icons.Default.Save, null)
                            Text(" Save")
                        }
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                scope.launch {
                                    repository.deleteList(id)
                                    onBack()
                                }
                            },
                        ) {
                            Icon(Icons.Default.Delete, null)
                            Text(" Delete")
                        }
                    }
                    Text("Trails", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                val trails = current.expand?.trails.orEmpty()
                if (trails.isEmpty()) {
                    item { EmptyState("No trails", "Search and add trails from the list editor.") }
                } else {
                    items(trails, key = { it.id ?: it.name }) { trail ->
                        TrailCard(trail, prefs.unit, onClick = { trail.id?.let(onTrail) })
                    }
                }
            }
        }
    }
}
