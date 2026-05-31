package mmarca.tech.wanderer.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import mmarca.tech.wanderer.core.design.EmptyState
import mmarca.tech.wanderer.core.design.ErrorState
import mmarca.tech.wanderer.core.design.LabeledTextField
import mmarca.tech.wanderer.core.design.LoadingState
import mmarca.tech.wanderer.core.design.SectionTitle
import mmarca.tech.wanderer.core.model.ApiTokenDto
import mmarca.tech.wanderer.core.model.IntegrationDto
import mmarca.tech.wanderer.core.model.PrivacyDto
import mmarca.tech.wanderer.core.model.SettingsDto
import mmarca.tech.wanderer.core.model.UserDto
import mmarca.tech.wanderer.core.network.WandererRepository
import mmarca.tech.wanderer.core.storage.AppPreferences
import mmarca.tech.wanderer.core.storage.SettingsStore

@Composable
fun SettingsScreen(
    prefs: AppPreferences,
    repository: WandererRepository,
    settingsStore: SettingsStore,
    onLogin: () -> Unit,
    onServerChanged: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var serverUrl by remember(prefs.serverUrl) { mutableStateOf(prefs.serverUrl) }
    var language by remember(prefs.language) { mutableStateOf(prefs.language) }
    var unit by remember(prefs.unit) { mutableStateOf(prefs.unit) }
    var darkTheme by remember(prefs.darkTheme) { mutableStateOf(prefs.darkTheme) }
    var displayMode by remember(prefs.trailDisplayMode) { mutableStateOf(prefs.trailDisplayMode) }
    var sort by remember(prefs.trailSort) { mutableStateOf(prefs.trailSort) }
    var sortOrder by remember(prefs.trailSortOrder) { mutableStateOf(prefs.trailSortOrder) }
    var nativeMapStyle by remember(prefs.mapStyle) { mutableStateOf(prefs.mapStyle) }

    var user by remember { mutableStateOf<UserDto?>(null) }
    var settings by remember { mutableStateOf<SettingsDto?>(null) }
    var tokens by remember { mutableStateOf<List<ApiTokenDto>>(emptyList()) }
    var integrations by remember { mutableStateOf<List<IntegrationDto>>(emptyList()) }
    var bio by remember { mutableStateOf("") }
    var mapFocus by remember { mutableStateOf("trails") }
    var accountPrivacy by remember { mutableStateOf("public") }
    var trailsPrivacy by remember { mutableStateOf("private") }
    var listsPrivacy by remember { mutableStateOf("private") }
    var tokenName by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun applySettings(value: SettingsDto?) {
        settings = value
        bio = value?.bio.orEmpty()
        mapFocus = value?.mapFocus ?: "trails"
        accountPrivacy = value?.privacy?.account ?: "public"
        trailsPrivacy = value?.privacy?.trails ?: "private"
        listsPrivacy = value?.privacy?.lists ?: "private"
    }

    fun load() {
        scope.launch {
            loading = true
            error = null
            message = null
            runCatching {
                val session = repository.session()
                val sessionUser = session.user
                user = sessionUser
                val sessionSettings = session.settings
                applySettings(sessionSettings)
                if (sessionSettings == null && sessionUser != null) {
                    runCatching { repository.settings(sessionUser.id) }.onSuccess { applySettings(it) }
                }
                tokens = runCatching { repository.apiTokens().items }.getOrDefault(emptyList())
                integrations = runCatching { repository.integrations().items }.getOrDefault(emptyList())
            }.onFailure {
                user = null
                applySettings(null)
                tokens = emptyList()
                integrations = emptyList()
                error = it.message
            }
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionTitle("Settings")
            if (message != null) Text(message ?: "", color = MaterialTheme.colorScheme.primary)
        }

        item {
            SectionTitle("Server")
            LabeledTextField(serverUrl, { serverUrl = it }, "Wanderer server URL")
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val normalized = serverUrl.trim().trimEnd('/')
                    if (normalized.isBlank()) {
                        error = "Server URL is required"
                        return@Button
                    }
                    scope.launch {
                        val changed = normalized != prefs.serverUrl.trim().trimEnd('/')
                        settingsStore.setServerUrl(normalized)
                        if (changed) {
                            repository.logout()
                            onServerChanged()
                        } else {
                            message = "Server saved"
                        }
                    }
                },
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Text(" Save")
            }
        }

        item {
            SectionTitle("Native Preferences")
            Text("Units", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = unit == "metric", onClick = { unit = "metric" }, label = { Text("Metric") })
                FilterChip(selected = unit == "imperial", onClick = { unit = "imperial" }, label = { Text("Imperial") })
            }
            LabeledTextField(language, { language = it }, "Language")
            Text("Trail view", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("cards", "table", "compact").forEach { mode ->
                    FilterChip(selected = displayMode == mode, onClick = { displayMode = mode }, label = { Text(mode.replaceFirstChar { it.uppercase() }) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = sort, onValueChange = { sort = it }, label = { Text("Sort") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = sortOrder, onValueChange = { sortOrder = it }, label = { Text("Order") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Text("Map style", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                mapStyleOptions.take(3).forEach { option ->
                    FilterChip(selected = nativeMapStyle == option.id, onClick = { nativeMapStyle = option.id }, label = { Text(option.label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                mapStyleOptions.drop(3).forEach { option ->
                    FilterChip(selected = nativeMapStyle == option.id, onClick = { nativeMapStyle = option.id }, label = { Text(option.label) })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Dark theme", modifier = Modifier.weight(1f))
                Switch(checked = darkTheme, onCheckedChange = { darkTheme = it })
            }
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    scope.launch {
                        settingsStore.setLanguage(language)
                        settingsStore.setUnit(unit)
                        settingsStore.setDarkTheme(darkTheme)
                        settingsStore.setTrailPreferences(displayMode, sort, sortOrder)
                        settingsStore.setMapStyle(nativeMapStyle)
                        message = "Native preferences saved"
                    }
                },
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Text(" Save preferences")
            }
        }

        if (loading) {
            item { LoadingState() }
            return@LazyColumn
        }

        val currentUser = user
        if (currentUser == null) {
            item {
                if (error != null) ErrorState(error ?: "Unable to restore session", onRetry = { load() })
                EmptyState("Account settings unavailable", "Log in to manage account, privacy, API tokens and integrations.")
                Button(onClick = onLogin, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Login, contentDescription = null)
                    Text(" Log in")
                }
            }
            return@LazyColumn
        }

        item {
            SectionTitle("Account")
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(currentUser.username, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(currentUser.email, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    LabeledTextField(bio, { bio = it }, "Bio", singleLine = false)
                    LabeledTextField(mapFocus, { mapFocus = it }, "Map focus")
                    Text("Privacy", fontWeight = FontWeight.SemiBold)
                    PrivacyRow("Account", accountPrivacy) { accountPrivacy = it }
                    PrivacyRow("Trails", trailsPrivacy) { trailsPrivacy = it }
                    PrivacyRow("Lists", listsPrivacy) { listsPrivacy = it }
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val current = settings
                            if (current == null || current.id == null) {
                                error = "Server settings record is missing"
                                return@Button
                            }
                            scope.launch {
                                runCatching {
                                    repository.updateSettings(
                                        current.copy(
                                            unit = unit,
                                            language = language,
                                            bio = bio,
                                            mapFocus = mapFocus,
                                            privacy = PrivacyDto(account = accountPrivacy, trails = trailsPrivacy, lists = listsPrivacy),
                                        ),
                                    )
                                }.onSuccess {
                                    applySettings(it)
                                    message = "Account settings saved"
                                }.onFailure {
                                    error = it.message
                                }
                            }
                        },
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Text(" Save account")
                    }
                }
            }
        }

        error?.let { currentError ->
            item { ErrorState(currentError, onRetry = { load() }) }
        }

        item {
            SectionTitle("API Tokens")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = tokenName,
                    onValueChange = { tokenName = it },
                    label = { Text("Token name") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                Button(
                    onClick = {
                        if (tokenName.isBlank()) return@Button
                        scope.launch {
                            runCatching { repository.createApiToken(tokenName, expiration = null) }
                                .onSuccess {
                                    tokenName = ""
                                    tokens = repository.apiTokens().items
                                    message = "API token created"
                                }
                                .onFailure { error = it.message }
                        }
                    },
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Create")
                }
            }
        }
        if (tokens.isEmpty()) {
            item { EmptyState("No API tokens", "Create a token for scripts, integrations or external tools.") }
        } else {
            items(tokens, key = { it.id ?: it.name }) { token ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(token.name, fontWeight = FontWeight.SemiBold)
                            Text(token.expiration ?: "No expiration", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(
                            onClick = {
                                val id = token.id ?: return@IconButton
                                scope.launch {
                                    repository.deleteApiToken(id)
                                    tokens = tokens.filterNot { it.id == id }
                                }
                            },
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete token")
                        }
                    }
                }
            }
        }

        item { SectionTitle("Integrations") }
        if (integrations.isEmpty()) {
            item { EmptyState("No integrations", "Connected Strava, Komoot and Hammerhead records will appear here.") }
        } else {
            items(integrations, key = { it.id ?: it.hashCode().toString() }) { integration ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Integration", fontWeight = FontWeight.SemiBold)
                        Text("Strava: ${integration.strava.connectedLabel()}")
                        Text("Komoot: ${integration.komoot.connectedLabel()}")
                        Text("Hammerhead: ${integration.hammerhead.connectedLabel()}")
                    }
                }
            }
        }

        item {
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    repository.logout()
                    onLogin()
                },
            ) {
                Icon(Icons.Default.Logout, contentDescription = null)
                Text(" Log out")
            }
        }
    }
}

@Composable
private fun PrivacyRow(
    label: String,
    value: String,
    onChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("public", "followers", "private").forEach { option ->
                FilterChip(selected = value == option, onClick = { onChange(option) }, label = { Text(option) })
            }
        }
    }
}

private fun kotlinx.serialization.json.JsonElement?.connectedLabel(): String {
    val element = this ?: return "not configured"
    if (element is JsonNull) return "not configured"
    if (element is JsonPrimitive) return element.contentOrNull ?: "configured"
    return "configured"
}

private data class MapStyleOption(val id: String, val label: String)

private val mapStyleOptions = listOf(
    MapStyleOption("openfreemap", "OpenFreeMap"),
    MapStyleOption("carto-light", "Carto Light"),
    MapStyleOption("carto-dark", "Carto Dark"),
    MapStyleOption("opentopo", "OpenTopo"),
    MapStyleOption("openhiking", "OpenHiking"),
    MapStyleOption("cyclosm", "CyclOSM"),
)
