package mmarca.tech.wanderer.features.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import mmarca.tech.wanderer.core.design.LoadingState
import mmarca.tech.wanderer.core.design.SectionTitle
import mmarca.tech.wanderer.core.design.TrailCard
import mmarca.tech.wanderer.core.model.FeedItemDto
import mmarca.tech.wanderer.core.network.HomePayload
import mmarca.tech.wanderer.core.network.WandererRepository
import mmarca.tech.wanderer.core.storage.AppPreferences

@Composable
fun HomeScreen(
    prefs: AppPreferences,
    repository: WandererRepository,
    onTrail: (String) -> Unit,
    onLogin: () -> Unit,
    onConfigureServer: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var payload by remember { mutableStateOf<HomePayload?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var searchSummary by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(prefs.serverUrl) {
        loading = true
        runCatching { repository.home() }
            .onSuccess { payload = it; error = null }
            .onFailure { error = it.message }
        loading = false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Save your adventures", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Search trails, lists, places and users from ${prefs.serverUrl.ifBlank { "your Wanderer server" }}.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Search") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        singleLine = true,
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                runCatching { repository.multiSearch(query) }
                                    .onSuccess { response ->
                                        val count = response.results.sumOf { it.hits.size }
                                        searchSummary = "$count results across trails, lists and places"
                                    }
                                    .onFailure { searchSummary = it.message }
                            }
                        },
                    ) { Text("Go") }
                }
                searchSummary?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onConfigureServer, modifier = Modifier.weight(1f)) { Text("Server") }
                    Button(onClick = onLogin, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Login, null)
                        Text(" Login")
                    }
                }
            }
        }

        if (loading) {
            item { LoadingState() }
        } else if (error != null) {
            item { ErrorState(error ?: "Unable to load home") }
        } else {
            val current = payload
            if (current != null) {
                item { SectionTitle("Trails for you") }
                if (current.recommendedTrails.isEmpty()) {
                    item { EmptyState("No recommendations", "Upload or create trails to populate recommendations.") }
                } else {
                    items(current.recommendedTrails, key = { it.id ?: it.name }) { trail ->
                        TrailCard(trail = trail, unit = prefs.unit, onClick = { trail.id?.let(onTrail) })
                    }
                }

                item {
                    Spacer(Modifier.height(8.dp))
                    SectionTitle("Activity")
                }
                if (current.feed.items.isEmpty()) {
                    item { EmptyState("Your feed is empty", "Activities by you or people you follow will appear here.") }
                } else {
                    items(current.feed.items, key = { it.id ?: it.item }) { feed ->
                        FeedCard(feed)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedCard(feed: FeedItemDto) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(feed.type.ifBlank { "activity" }.replace('_', ' '), fontWeight = FontWeight.SemiBold)
            Text(feed.created ?: "")
            Text(feed.item, style = MaterialTheme.typography.bodySmall)
        }
    }
}
