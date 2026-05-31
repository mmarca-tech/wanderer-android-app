package mmarca.tech.wanderer.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import mmarca.tech.wanderer.AppContainer
import mmarca.tech.wanderer.core.network.ApiClientFactory
import mmarca.tech.wanderer.core.network.PersistentCookieJar
import mmarca.tech.wanderer.core.network.WandererRepository
import mmarca.tech.wanderer.core.storage.SessionStore
import mmarca.tech.wanderer.core.storage.SettingsStore
import mmarca.tech.wanderer.core.storage.WandererDatabase

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideSettingsStore(@ApplicationContext context: Context): SettingsStore = SettingsStore(context)

    @Provides
    @Singleton
    fun provideSessionStore(@ApplicationContext context: Context): SessionStore = SessionStore(context)

    @Provides
    @Singleton
    fun provideCookieJar(@ApplicationContext context: Context): PersistentCookieJar = PersistentCookieJar(context)

    @Provides
    @Singleton
    fun provideApiClientFactory(cookieJar: PersistentCookieJar): ApiClientFactory = ApiClientFactory(cookieJar)

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): WandererDatabase = WandererDatabase.create(context)

    @Provides
    @Singleton
    fun provideRepository(
        settingsStore: SettingsStore,
        sessionStore: SessionStore,
        apiClientFactory: ApiClientFactory,
        cookieJar: PersistentCookieJar,
    ): WandererRepository = WandererRepository(settingsStore, sessionStore, apiClientFactory, cookieJar)

    @Provides
    @Singleton
    fun provideAppContainer(
        settingsStore: SettingsStore,
        sessionStore: SessionStore,
        cookieJar: PersistentCookieJar,
        database: WandererDatabase,
        repository: WandererRepository,
    ): AppContainer = AppContainer(settingsStore, sessionStore, cookieJar, database, repository)
}
