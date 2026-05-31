package mmarca.tech.wanderer.core.storage

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "wanderer_settings")

data class AppPreferences(
    val serverUrl: String = "",
    val language: String = "en",
    val unit: String = "metric",
    val darkTheme: Boolean = false,
    val trailDisplayMode: String = "cards",
    val trailSort: String = "created",
    val trailSortOrder: String = "+",
    val mapStyle: String = "openfreemap",
)

class SettingsStore(private val context: Context) {
    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            serverUrl = prefs[SERVER_URL] ?: "",
            language = prefs[LANGUAGE] ?: "en",
            unit = prefs[UNIT] ?: "metric",
            darkTheme = prefs[DARK_THEME] ?: false,
            trailDisplayMode = prefs[TRAIL_DISPLAY_MODE] ?: "cards",
            trailSort = prefs[TRAIL_SORT] ?: "created",
            trailSortOrder = prefs[TRAIL_SORT_ORDER] ?: "+",
            mapStyle = prefs[MAP_STYLE] ?: "openfreemap",
        )
    }

    suspend fun setServerUrl(value: String) {
        context.dataStore.edit { it[SERVER_URL] = value.trim().trimEnd('/') }
    }

    suspend fun setLanguage(value: String) {
        context.dataStore.edit { it[LANGUAGE] = value }
    }

    suspend fun setUnit(value: String) {
        context.dataStore.edit { it[UNIT] = value }
    }

    suspend fun setDarkTheme(value: Boolean) {
        context.dataStore.edit { it[DARK_THEME] = value }
    }

    suspend fun setTrailPreferences(display: String, sort: String, order: String) {
        context.dataStore.edit {
            it[TRAIL_DISPLAY_MODE] = display
            it[TRAIL_SORT] = sort
            it[TRAIL_SORT_ORDER] = order
        }
    }

    suspend fun setMapStyle(value: String) {
        context.dataStore.edit { it[MAP_STYLE] = value }
    }

    private companion object {
        val SERVER_URL = stringPreferencesKey("server_url")
        val LANGUAGE = stringPreferencesKey("language")
        val UNIT = stringPreferencesKey("unit")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val TRAIL_DISPLAY_MODE = stringPreferencesKey("trail_display_mode")
        val TRAIL_SORT = stringPreferencesKey("trail_sort")
        val TRAIL_SORT_ORDER = stringPreferencesKey("trail_sort_order")
        val MAP_STYLE = stringPreferencesKey("map_style")
    }
}
