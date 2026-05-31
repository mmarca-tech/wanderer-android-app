package mmarca.tech.wanderer.core.storage

import android.content.Context
import android.content.SharedPreferences
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import mmarca.tech.wanderer.core.model.AuthResponse
import mmarca.tech.wanderer.core.model.SettingsDto
import mmarca.tech.wanderer.core.model.UserDto

data class SessionSnapshot(
    val user: UserDto? = null,
    val actor: String? = null,
    val settings: SettingsDto? = null,
) {
    val isAuthenticated: Boolean = user != null
}

class SessionStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("wanderer_session", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        isLenient = true
    }
    private val state = MutableStateFlow(readSnapshot())

    val session: StateFlow<SessionSnapshot> = state.asStateFlow()

    fun snapshot(): SessionSnapshot = state.value

    private fun readSnapshot(): SessionSnapshot {
        val user = read<UserDto>(USER_KEY)
        return SessionSnapshot(
            user = user,
            actor = prefs.getString(ACTOR_KEY, null)?.takeIf { it.isNotBlank() } ?: user?.actor,
            settings = read<SettingsDto>(SETTINGS_KEY),
        )
    }

    fun saveAuthResponse(response: AuthResponse) {
        response.record?.let(::saveUser)
    }

    fun saveFromPocketBaseCookie(rawValue: String?) {
        val value = rawValue?.takeIf { it.isNotBlank() } ?: return
        val decoded = URLDecoder.decode(value, StandardCharsets.UTF_8.name()).trim('"')
        runCatching { json.decodeFromString<PocketBaseAuthCookie>(decoded) }
            .getOrNull()
            ?.record
            ?.let(::saveUser)
    }

    fun saveUser(user: UserDto) {
        prefs.edit().putString(USER_KEY, json.encodeToString(user)).apply()
        state.value = readSnapshot()
    }

    fun saveActor(actor: String?) {
        prefs.edit().putString(ACTOR_KEY, actor.orEmpty()).apply()
        state.value = readSnapshot()
    }

    fun saveSettings(settings: SettingsDto?) {
        prefs.edit().putString(SETTINGS_KEY, settings?.let { json.encodeToString(it) }.orEmpty()).apply()
        state.value = readSnapshot()
    }

    fun clear() {
        prefs.edit().clear().apply()
        state.value = readSnapshot()
    }

    private inline fun <reified T> read(key: String): T? {
        val raw = prefs.getString(key, null)?.takeIf { it.isNotBlank() } ?: return null
        return runCatching { json.decodeFromString<T>(raw) }.getOrNull()
    }

    private companion object {
        const val USER_KEY = "user"
        const val ACTOR_KEY = "actor"
        const val SETTINGS_KEY = "settings"
    }
}

@Serializable
private data class PocketBaseAuthCookie(
    val token: String? = null,
    val record: UserDto? = null,
)
