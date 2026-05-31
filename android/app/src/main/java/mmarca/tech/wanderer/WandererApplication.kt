package mmarca.tech.wanderer

import android.app.Application
import mmarca.tech.wanderer.core.network.PersistentCookieJar
import mmarca.tech.wanderer.core.network.WandererRepository
import mmarca.tech.wanderer.core.storage.SessionStore
import mmarca.tech.wanderer.core.storage.SettingsStore
import mmarca.tech.wanderer.core.storage.WandererDatabase
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class WandererApplication : Application()

data class AppContainer(
    val settingsStore: SettingsStore,
    val sessionStore: SessionStore,
    val cookieJar: PersistentCookieJar,
    val database: WandererDatabase,
    val repository: WandererRepository,
)
