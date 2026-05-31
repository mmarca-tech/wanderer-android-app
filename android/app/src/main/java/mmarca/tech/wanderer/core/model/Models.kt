package mmarca.tech.wanderer.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class ListResponse<T>(
    val page: Int = 1,
    val perPage: Int = 0,
    val totalItems: Int = 0,
    val totalPages: Int = 0,
    val items: List<T> = emptyList(),
)

@Serializable
data class ApiErrorBody(
    val message: String? = null,
    val detail: JsonElement? = null,
)

@Serializable
data class AuthResponse(
    val token: String? = null,
    val record: UserDto? = null,
)

@Serializable
data class UserDto(
    val id: String = "",
    val username: String = "",
    val email: String = "",
    val avatar: String? = null,
    val verified: Boolean = false,
    val actor: String? = null,
    val language: String? = null,
)

@Serializable
data class ActorDto(
    val id: String = "",
    @SerialName("preferred_username") val preferredUsername: String = "",
    val username: String? = null,
    val domain: String? = null,
    val icon: String? = null,
    val iri: String? = null,
    val user: String? = null,
    val followers: String? = null,
    val following: String? = null,
    @SerialName("follower_count") val followerCount: Int = 0,
    @SerialName("following_count") val followingCount: Int = 0,
    val isLocal: Boolean = true,
)

@Serializable
data class CategoryDto(
    val id: String = "",
    val name: String = "",
    val icon: String? = null,
)

@Serializable
data class TagDto(
    val id: String? = null,
    val name: String = "",
    val author: String? = null,
)

@Serializable
data class TrailDto(
    val id: String? = null,
    val name: String = "",
    val location: String? = null,
    val date: String? = null,
    val public: Boolean = false,
    val completed: Boolean = false,
    val distance: Double? = null,
    @SerialName("elevation_gain") val elevationGain: Double? = null,
    @SerialName("elevation_loss") val elevationLoss: Double? = null,
    val duration: Double? = null,
    val difficulty: String? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val thumbnail: Int? = null,
    val photos: List<String> = emptyList(),
    val gpx: String? = null,
    val created: String? = null,
    val updated: String? = null,
    val category: String? = null,
    val tags: List<String> = emptyList(),
    val polyline: String? = null,
    val domain: String? = null,
    val iri: String? = null,
    @SerialName("like_count") val likeCount: Int = 0,
    val description: String? = null,
    val author: String = "",
    val expand: TrailExpandDto? = null,
)

@Serializable
data class TrailExpandDto(
    val tags: List<TagDto> = emptyList(),
    val category: CategoryDto? = null,
    @SerialName("waypoints_via_trail") val waypoints: List<WaypointDto> = emptyList(),
    @SerialName("summit_logs_via_trail") val summitLogs: List<SummitLogDto> = emptyList(),
    val author: ActorDto? = null,
    @SerialName("comments_via_trail") val comments: List<CommentDto> = emptyList(),
    @SerialName("gpx_data") val gpxData: String? = null,
    @SerialName("trail_share_via_trail") val trailShares: List<TrailShareDto> = emptyList(),
    @SerialName("trail_like_via_trail") val trailLikes: List<TrailLikeDto> = emptyList(),
)

@Serializable
data class WaypointDto(
    val id: String? = null,
    val name: String? = "",
    val description: String? = "",
    val lat: Double,
    val lon: Double,
    @SerialName("distance_from_start") val distanceFromStart: Double? = null,
    val icon: String? = "circle",
    val photos: List<String> = emptyList(),
    val author: String? = null,
    val trail: String? = null,
)

@Serializable
data class SummitLogDto(
    val id: String? = null,
    val date: String = "",
    val text: String? = "",
    val gpx: String? = null,
    val photos: List<String> = emptyList(),
    val distance: Double? = null,
    @SerialName("elevation_gain") val elevationGain: Double? = null,
    @SerialName("elevation_loss") val elevationLoss: Double? = null,
    val duration: Double? = null,
    val author: String = "",
    val trail: String? = null,
    val iri: String? = null,
    val created: String? = null,
    val expand: SummitLogExpandDto? = null,
)

@Serializable
data class SummitLogExpandDto(
    @SerialName("gpx_data") val gpxData: String? = null,
    val trail: TrailDto? = null,
    val author: ActorDto? = null,
)

@Serializable
data class CommentDto(
    val id: String? = null,
    val text: String = "",
    val author: String = "",
    val trail: String = "",
    val created: String? = null,
    val updated: String? = null,
    val expand: CommentExpandDto? = null,
)

@Serializable
data class CommentExpandDto(
    val author: ActorDto? = null,
)

@Serializable
data class WandererListDto(
    val id: String? = null,
    val name: String = "",
    val public: Boolean = false,
    val description: String? = null,
    @SerialName("elevation_gain") val elevationGain: Double? = null,
    @SerialName("elevation_loss") val elevationLoss: Double? = null,
    val distance: Double? = null,
    val duration: Double? = null,
    val avatar: String? = null,
    val trails: List<String> = emptyList(),
    val iri: String? = null,
    val created: String? = null,
    val updated: String? = null,
    val author: String = "",
    val expand: ListExpandDto? = null,
)

@Serializable
data class ListExpandDto(
    val trails: List<TrailDto> = emptyList(),
    @SerialName("list_share_via_list") val listShares: List<ListShareDto> = emptyList(),
    val author: ActorDto? = null,
)

@Serializable
data class TrailShareDto(
    val id: String? = null,
    val trail: String = "",
    val actor: String = "",
    val permission: String = "view",
    val expand: ShareExpandDto? = null,
)

@Serializable
data class ListShareDto(
    val id: String? = null,
    val list: String = "",
    val actor: String = "",
    val permission: String = "view",
    val expand: ShareExpandDto? = null,
)

@Serializable
data class ShareExpandDto(
    val actor: ActorDto? = null,
)

@Serializable
data class TrailLikeDto(
    val id: String? = null,
    val trail: String = "",
    val actor: String = "",
)

@Serializable
data class FollowDto(
    val id: String? = null,
    val follower: String = "",
    val followee: String = "",
    val status: String = "",
)

@Serializable
data class NotificationDto(
    val id: String = "",
    val type: String = "",
    val metadata: JsonElement? = null,
    val seen: Boolean = false,
    val recipient: String = "",
    val author: String = "",
    val created: String = "",
    val expand: NotificationExpandDto? = null,
)

@Serializable
data class NotificationExpandDto(
    val recipient: ActorDto? = null,
    val author: ActorDto? = null,
)

@Serializable
data class SettingsDto(
    val id: String? = null,
    val unit: String? = "metric",
    val language: String? = "en",
    val bio: String? = null,
    val mapFocus: String? = "trails",
    val location: LocationPreferenceDto? = null,
    val category: String? = null,
    val tilesets: List<TilesetDto> = emptyList(),
    val terrain: TerrainDto? = null,
    val user: String? = null,
    val privacy: PrivacyDto? = null,
    val notifications: Map<String, NotificationPreferenceDto> = emptyMap(),
    val behavior: BehaviorDto? = null,
)

@Serializable
data class LocationPreferenceDto(
    val name: String,
    val lat: Double,
    val lon: Double,
)

@Serializable
data class TilesetDto(
    val name: String,
    val url: String,
)

@Serializable
data class TerrainDto(
    val terrain: String? = null,
    val hillshading: String? = null,
)

@Serializable
data class PrivacyDto(
    val account: String = "public",
    val trails: String = "private",
    val lists: String = "private",
)

@Serializable
data class NotificationPreferenceDto(
    val web: Boolean = true,
    val email: Boolean = false,
)

@Serializable
data class BehaviorDto(
    val allowAutoGeolocate: Boolean = false,
)

@Serializable
data class FeedItemDto(
    val id: String? = null,
    val type: String = "",
    val item: String = "",
    val created: String? = null,
    val expand: FeedExpandDto? = null,
)

@Serializable
data class FeedExpandDto(
    val author: ActorDto? = null,
    val item: JsonElement? = null,
)

@Serializable
data class LocationSearchDto(
    val name: String = "",
    val description: String = "",
    val lat: Double,
    val lon: Double,
    val category: String = "",
    val type: String = "",
)

@Serializable
data class SearchRequest(
    val q: String,
    val options: JsonElement? = null,
    val queries: List<SearchQueryDto>? = null,
)

@Serializable
data class SearchQueryDto(
    val indexUid: String,
    val q: String = "",
    val limit: Int? = null,
    val filter: JsonElement? = null,
    val attributesToRetrieve: List<String>? = null,
    val sort: List<String>? = null,
    val hitsPerPage: Int? = null,
    val page: Int? = null,
)

@Serializable
data class SearchResponseDto(
    val hits: List<JsonElement> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 0,
)

@Serializable
data class MultiSearchResponseDto(
    val results: List<MultiSearchResultDto> = emptyList(),
)

@Serializable
data class MultiSearchResultDto(
    val indexUid: String = "",
    val query: String = "",
    val hits: List<JsonElement> = emptyList(),
)

@Serializable
data class IntegrationDto(
    val id: String? = null,
    val user: String? = null,
    val strava: JsonElement? = null,
    val komoot: JsonElement? = null,
    val hammerhead: JsonElement? = null,
)

@Serializable
data class ApiTokenDto(
    val id: String? = null,
    val name: String = "",
    val token: String? = null,
    val expiration: String? = null,
    val lastUsed: String? = null,
)
