# Wanderer Android

Native Kotlin and Jetpack Compose client for a self-hosted Wanderer server.

- Package and namespace: `mmarca.tech.wanderer`
- Minimum SDK: 26
- Target/compile SDK: 36
- UI: Jetpack Compose Material 3 with Navigation Compose
- DI: Hilt
- Network: Retrofit, OkHttp cookie session persistence and kotlinx.serialization
- Storage: DataStore for native preferences and Room for cache scaffolding
- Maps: MapLibre Android SDK

The app is online-first. Search, routing, duplicate detection, federation, geocoding and integrations remain server-owned.

Session restore does not require unofficial server endpoints. The app persists the existing `pb_auth`
cookie and the auth record returned by `/api/v1/auth/login`, then validates that session with existing
`/api/v1/user/{id}`, `/api/v1/profile/{handle}` and settings APIs.

## Build

Install Android SDK 36 and set `ANDROID_HOME` or create `android/local.properties` with:

```properties
sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
```

Then run:

```powershell
cd android
.\gradlew.bat :app:assembleDebug
```

Use `docker compose up` from the repository root to run the web/backend stack for manual parity testing.
