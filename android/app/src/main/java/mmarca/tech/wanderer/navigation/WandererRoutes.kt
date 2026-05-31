package mmarca.tech.wanderer.navigation

sealed class WandererRoute(val route: String) {
    data object Connect : WandererRoute("connect")
    data object Login : WandererRoute("login")
    data object Register : WandererRoute("register")
    data object Home : WandererRoute("home")
    data object Trails : WandererRoute("trails")
    data object Map : WandererRoute("map")
    data object Lists : WandererRoute("lists")
    data object Profile : WandererRoute("profile")
    data object Settings : WandererRoute("settings")
    data object TrailDetail : WandererRoute("trail/{id}") {
        fun create(id: String) = "trail/$id"
    }
    data object TrailEditor : WandererRoute("trail-edit/{id}") {
        fun create(id: String = "new") = "trail-edit/$id"
    }
    data object ListDetail : WandererRoute("list/{id}") {
        fun create(id: String) = "list/$id"
    }
}
