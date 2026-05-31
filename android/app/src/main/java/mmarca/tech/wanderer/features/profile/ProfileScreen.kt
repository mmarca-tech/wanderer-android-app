package mmarca.tech.wanderer.features.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import mmarca.tech.wanderer.core.design.EmptyState
import mmarca.tech.wanderer.core.design.ErrorState
import mmarca.tech.wanderer.core.design.LoadingState
import mmarca.tech.wanderer.core.design.MetricRow
import mmarca.tech.wanderer.core.design.SectionTitle
import mmarca.tech.wanderer.core.design.TrailCard
import mmarca.tech.wanderer.core.model.FeedItemDto
import mmarca.tech.wanderer.core.model.NotificationDto
import mmarca.tech.wanderer.core.model.TrailDto
import mmarca.tech.wanderer.core.model.UserDto
import mmarca.tech.wanderer.core.network.WandererRepository
import mmarca.tech.wanderer.core.storage.AppPreferences
import mmarca.tech.wanderer.core.util.TrailFilter

@Composable
fun ProfileScreen(
    prefs: AppPreferences,
    repository: WandererRepository,
    onTrail: (String) -> Unit,
    onLogin: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var user by remember { mutableStateOf<UserDto?>(null) }
    var actor by remember { mutableStateOf<String?>(null) }
    var profile by remember { mutableStateOf<JsonObject?>(null) }
    var stats by remember { mutableStateOf<JsonObject?>(null) }
    var trails by remember { mutableStateOf<List<TrailDto>>(emptyList()) }
    var feed by remember { mutableStateOf<List<FeedItemDto>>(emptyList()) }
    var notifications by remember { mutableStateOf<List<NotificationDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    fun load() {
        scope.launch {
            loading = true
            error = null
            runCatching {
                val session = repository.session()
                val sessionUser = session.user
                val sessionActor = session.actor
                user = sessionUser
                actor = sessionActor

                if (sessionUser != null) {
                    val handle = sessionUser.username.ifBlank { sessionActor.orEmpty() }
                    profile = runCatching { repository.profile(handle) }.getOrNull()
                    stats = runCatching { repository.profileStats(handle, start = null, end = null) }.getOrNull()
                    feed = runCatching { repository.profileFeed(handle, page = 1).items }.getOrDefault(emptyList())
                }
                if (!sessionActor.isNullOrBlank()) {
                    trails = runCatching {
                        repository.trails(
                            filter = TrailFilter(author = sessionActor, showPublic = true, showPrivate = true, showShared = false),
                            page = 1,
                            perPage = 20,
                            currentActor = sessionActor,
                        ).items
                    }.getOrDefault(emptyList())
                    notifications = runCatching { repository.notifications(sessionActor, page = 1).items }.getOrDefault(emptyList())
                }
            }.onFailure {
                user = null
                actor = null
                error = it.message
            }
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                SectionTitle("Profile", modifier = Modifier.weight(1f))
                OutlinedButton(onClick = { load() }) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Text(" Refresh")
                }
            }
        }

        if (loading) {
            item { LoadingState() }
            return@LazyColumn
        }

        val currentUser = user
        if (currentUser == null) {
            item {
                if (error != null) {
                    ErrorState(error ?: "Unable to restore session", onRetry = { load() })
                } else {
                    EmptyState("Signed out", "Log in to view profile, feed, stats and notifications.")
                }
                Button(onClick = onLogin, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Login, contentDescription = null)
                    Text(" Log in")
                }
            }
            return@LazyColumn
        }

        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(currentUser.username.ifBlank { currentUser.email }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(currentUser.email, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    MetricRow(
                        listOf(
                            if (currentUser.verified) "Verified" else "Unverified",
                            actor ?: "No actor",
                            prefs.unit,
                            prefs.language,
                        ),
                    )
                    if (currentUser.verified) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Text("Email verification is complete")
                        }
                    }
                }
            }
        }

        item {
            SectionTitle("Stats")
            val statRows = stats?.entries.orEmpty().take(6)
            if (statRows.isEmpty()) {
                EmptyState("No stats", "Stats will appear after trails and summit logs are created.")
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        statRows.forEach { (key, value) ->
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(key.replace('_', ' '), fontWeight = FontWeight.SemiBold)
                                Text(value.asDisplayString(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        item { SectionTitle("Your Trails") }
        if (trails.isEmpty()) {
            item { EmptyState("No trails", "Create, import or share a trail to populate your profile.") }
        } else {
            items(trails, key = { it.id ?: it.name }) { trail ->
                TrailCard(trail = trail, unit = prefs.unit, onClick = { trail.id?.let(onTrail) })
            }
        }

        item { SectionTitle("Activity") }
        if (feed.isEmpty()) {
            item { EmptyState("No activity", "Your profile feed is empty.") }
        } else {
            items(feed, key = { it.id ?: it.item }) { item ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(item.type.replace('_', ' ').ifBlank { "Activity" }, fontWeight = FontWeight.SemiBold)
                        Text(item.created.orEmpty(), style = MaterialTheme.typography.bodySmall)
                        Text(item.item, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        item { SectionTitle("Notifications") }
        if (notifications.isEmpty()) {
            item { EmptyState("No notifications", "Mentions, comments, follows and shares will appear here.") }
        } else {
            items(notifications, key = { it.id }) { notification ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Notifications, contentDescription = null)
                            Text(notification.type.replace('_', ' '), fontWeight = FontWeight.SemiBold)
                        }
                        Text(notification.created, style = MaterialTheme.typography.bodySmall)
                        if (!notification.seen) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        repository.markNotificationSeen(notification.id)
                                        notifications = notifications.map {
                                            if (it.id == notification.id) it.copy(seen = true) else it
                                        }
                                    }
                                },
                            ) { Text("Mark seen") }
                        }
                    }
                }
            }
        }

        profile?.let { rawProfile ->
            item {
                SectionTitle("Profile Data")
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rawProfile.entries.take(8).forEach { (key, value) ->
                            Text("${key.replace('_', ' ')}: ${value.asDisplayString()}", maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

private fun kotlinx.serialization.json.JsonElement.asDisplayString(): String {
    return (this as? JsonPrimitive)?.contentOrNull ?: toString()
}
