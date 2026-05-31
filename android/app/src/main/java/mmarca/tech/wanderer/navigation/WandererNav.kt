package mmarca.tech.wanderer.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.map
import mmarca.tech.wanderer.AppContainer
import mmarca.tech.wanderer.core.storage.AppPreferences
import mmarca.tech.wanderer.core.design.LoadingState
import mmarca.tech.wanderer.features.auth.ConnectScreen
import mmarca.tech.wanderer.features.auth.LoginScreen
import mmarca.tech.wanderer.features.auth.RegisterScreen
import mmarca.tech.wanderer.features.home.HomeScreen
import mmarca.tech.wanderer.features.lists.ListDetailScreen
import mmarca.tech.wanderer.features.lists.ListsScreen
import mmarca.tech.wanderer.features.map.MapScreen
import mmarca.tech.wanderer.features.profile.ProfileScreen
import mmarca.tech.wanderer.features.settings.SettingsScreen
import mmarca.tech.wanderer.features.trails.TrailDetailScreen
import mmarca.tech.wanderer.features.trails.TrailEditorScreen
import mmarca.tech.wanderer.features.trails.TrailsScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WandererRoot(container: AppContainer) {
    val preferences = remember(container.settingsStore) { container.settingsStore.preferences.map { it as AppPreferences? } }
    val prefsOrNull by preferences.collectAsStateWithLifecycle(initialValue = null)
    val session by container.sessionStore.session.collectAsStateWithLifecycle()
    val prefs = prefsOrNull
    if (prefs == null) {
        LoadingState()
        return
    }
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showChrome = route !in setOf(WandererRoute.Connect.route, WandererRoute.Login.route, WandererRoute.Register.route)
    val canShowLogin = prefs.serverUrl.isNotBlank() && !session.isAuthenticated

    Scaffold(
        topBar = {
            if (showChrome) {
                TopAppBar(
                    title = {
                        Text(
                            text = "Wanderer",
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    actions = {
                        if (canShowLogin) {
                            TextButton(
                                onClick = {
                                    navController.navigate(WandererRoute.Login.route) {
                                        launchSingleTop = true
                                    }
                                },
                            ) {
                                Text("Login")
                            }
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (showChrome) {
                NavigationBar {
                    bottomItems.forEach { item ->
                        NavigationBarItem(
                            selected = route == item.route,
                            onClick = {
                                navController.navigate(item.route) {
                                    launchSingleTop = true
                                    restoreState = true
                                    popUpTo(WandererRoute.Home.route) { saveState = true }
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (session.isAuthenticated && (route == WandererRoute.Trails.route || route == WandererRoute.Map.route)) {
                FloatingActionButton(onClick = { navController.navigate(WandererRoute.TrailEditor.create()) }) {
                    Icon(Icons.Default.Add, contentDescription = "New trail")
                }
            }
        },
    ) { padding ->
        WandererNavHost(
            container = container,
            prefs = prefs,
            padding = padding,
            navController = navController,
        )
    }
}

@Composable
private fun WandererNavHost(
    container: AppContainer,
    prefs: AppPreferences,
    padding: PaddingValues,
    navController: androidx.navigation.NavHostController,
) {
    val start = if (prefs.serverUrl.isBlank()) WandererRoute.Connect.route else WandererRoute.Home.route

    NavHost(
        navController = navController,
        startDestination = start,
        modifier = Modifier.padding(padding),
    ) {
        composable(WandererRoute.Connect.route) {
            ConnectScreen(
                initialServerUrl = prefs.serverUrl,
                repository = container.repository,
                onConnected = {
                    navController.navigate(WandererRoute.Home.route) {
                        popUpTo(WandererRoute.Connect.route) { inclusive = true }
                    }
                },
            )
        }
        composable(WandererRoute.Login.route) {
            LoginScreen(
                repository = container.repository,
                onLoggedIn = {
                    navController.navigate(WandererRoute.Home.route) {
                        popUpTo(WandererRoute.Login.route) { inclusive = true }
                    }
                },
                onRegister = { navController.navigate(WandererRoute.Register.route) },
            )
        }
        composable(WandererRoute.Register.route) {
            RegisterScreen(
                repository = container.repository,
                onRegistered = { navController.navigate(WandererRoute.Login.route) },
                onLogin = { navController.navigate(WandererRoute.Login.route) },
            )
        }
        composable(WandererRoute.Home.route) {
            HomeScreen(
                prefs = prefs,
                repository = container.repository,
                onTrail = { navController.navigate(WandererRoute.TrailDetail.create(it)) },
            )
        }
        composable(WandererRoute.Trails.route) {
            TrailsScreen(
                prefs = prefs,
                repository = container.repository,
                onTrail = { navController.navigate(WandererRoute.TrailDetail.create(it)) },
                onNewTrail = { navController.navigate(WandererRoute.TrailEditor.create()) },
            )
        }
        composable(WandererRoute.TrailDetail.route) { entry ->
            TrailDetailScreen(
                id = entry.arguments?.getString("id").orEmpty(),
                prefs = prefs,
                repository = container.repository,
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(WandererRoute.TrailEditor.create(it)) },
                onMap = { navController.navigate(WandererRoute.Map.route) },
            )
        }
        composable(WandererRoute.TrailEditor.route) { entry ->
            TrailEditorScreen(
                id = entry.arguments?.getString("id") ?: "new",
                repository = container.repository,
                onSaved = { trailId ->
                    navController.navigate(WandererRoute.TrailDetail.create(trailId)) {
                        popUpTo(WandererRoute.Trails.route)
                    }
                },
                onCancel = { navController.popBackStack() },
            )
        }
        composable(WandererRoute.Map.route) {
            MapScreen(
                prefs = prefs,
                repository = container.repository,
                settingsStore = container.settingsStore,
                onTrail = { navController.navigate(WandererRoute.TrailDetail.create(it)) },
            )
        }
        composable(WandererRoute.Lists.route) {
            ListsScreen(
                prefs = prefs,
                repository = container.repository,
                onList = { navController.navigate(WandererRoute.ListDetail.create(it)) },
            )
        }
        composable(WandererRoute.ListDetail.route) { entry ->
            ListDetailScreen(
                id = entry.arguments?.getString("id").orEmpty(),
                prefs = prefs,
                repository = container.repository,
                onTrail = { navController.navigate(WandererRoute.TrailDetail.create(it)) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(WandererRoute.Profile.route) {
            ProfileScreen(
                prefs = prefs,
                repository = container.repository,
                onTrail = { navController.navigate(WandererRoute.TrailDetail.create(it)) },
                onLogin = { navController.navigate(WandererRoute.Login.route) },
            )
        }
        composable(WandererRoute.Settings.route) {
            SettingsScreen(
                prefs = prefs,
                repository = container.repository,
                settingsStore = container.settingsStore,
                onLogin = { navController.navigate(WandererRoute.Login.route) },
                onServerChanged = {
                    navController.navigate(WandererRoute.Login.route) {
                        popUpTo(WandererRoute.Settings.route) { inclusive = true }
                    }
                },
            )
        }
    }
}

private data class BottomItem(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

private val bottomItems = listOf(
    BottomItem(WandererRoute.Home.route, "Home", Icons.Default.Home),
    BottomItem(WandererRoute.Trails.route, "Trails", Icons.Default.Route),
    BottomItem(WandererRoute.Map.route, "Map", Icons.Default.Map),
    BottomItem(WandererRoute.Lists.route, "Lists", Icons.Default.List),
    BottomItem(WandererRoute.Profile.route, "Profile", Icons.Default.Person),
    BottomItem(WandererRoute.Settings.route, "Settings", Icons.Default.Settings),
)
