package mmarca.tech.wanderer.core.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mmarca.tech.wanderer.core.model.TrailDto
import mmarca.tech.wanderer.core.model.WandererListDto
import mmarca.tech.wanderer.core.util.formatDistance
import mmarca.tech.wanderer.core.util.formatDuration
import mmarca.tech.wanderer.core.util.formatElevation

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(bottom = 8.dp),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
fun LoadingState(label: String = "Loading...") {
    Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator()
        Text(label)
    }
}

@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: (() -> Unit)? = null) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Something went wrong", fontWeight = FontWeight.SemiBold)
            Text(message)
            if (onRetry != null) {
                OutlinedButton(onClick = onRetry) { Text("Retry") }
            }
        }
    }
}

@Composable
fun TrailCard(
    trail: TrailDto,
    unit: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Route, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(trail.name.ifBlank { "Untitled trail" }, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(trail.location ?: "-", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            MetricRow(
                items = listOf(
                    formatDistance(trail.distance, unit),
                    formatDuration(trail.duration),
                    formatElevation(trail.elevationGain, unit),
                    trail.difficulty ?: "easy",
                ),
            )
            if (!trail.description.isNullOrBlank()) {
                Text(trail.description, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun ListCard(
    list: WandererListDto,
    unit: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(list.name.ifBlank { "Untitled list" }, fontWeight = FontWeight.SemiBold)
            Text(list.description ?: "", maxLines = 2, overflow = TextOverflow.Ellipsis)
            MetricRow(
                items = listOf(
                    "${list.trails.size} trails",
                    formatDistance(list.distance, unit),
                    formatElevation(list.elevationGain, unit),
                    if (list.public) "Public" else "Private",
                ),
            )
        }
    }
}

@Composable
fun MetricRow(items: List<String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        items.filter { it.isNotBlank() }.take(4).forEach {
            AssistChip(onClick = {}, label = { Text(it, maxLines = 1) })
        }
    }
}

@Composable
fun ActionGrid(actions: List<FeatureAction>, modifier: Modifier = Modifier) {
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(actions) { action ->
            Button(onClick = action.onClick, modifier = Modifier.fillMaxWidth()) {
                Icon(action.icon, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(action.label)
            }
        }
    }
}

@Composable
fun LabeledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
    )
}

data class FeatureAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

fun trailFeatureActions(onAction: (String) -> Unit): List<FeatureAction> = listOf(
    FeatureAction("Edit", Icons.Default.Edit) { onAction("edit") },
    FeatureAction("Show on map", Icons.Default.Map) { onAction("map") },
    FeatureAction("Share", Icons.Default.Share) { onAction("share") },
    FeatureAction("Export", Icons.Default.Download) { onAction("export") },
    FeatureAction("Add to list", Icons.Default.Add) { onAction("list") },
    FeatureAction("Merge / find similar", Icons.Default.Link) { onAction("merge") },
    FeatureAction("Send to integration", Icons.Default.CloudUpload) { onAction("send") },
    FeatureAction("Delete", Icons.Default.Delete) { onAction("delete") },
)

@Composable
fun VerticalSpacer() {
    Spacer(Modifier.height(12.dp))
}
