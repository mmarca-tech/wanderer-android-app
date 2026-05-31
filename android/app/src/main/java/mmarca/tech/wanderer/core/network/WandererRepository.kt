package mmarca.tech.wanderer.core.network

import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put
import mmarca.tech.wanderer.core.model.ApiTokenDto
import mmarca.tech.wanderer.core.model.AuthResponse
import mmarca.tech.wanderer.core.model.CategoryDto
import mmarca.tech.wanderer.core.model.CommentDto
import mmarca.tech.wanderer.core.model.FeedItemDto
import mmarca.tech.wanderer.core.model.IntegrationDto
import mmarca.tech.wanderer.core.model.ListResponse
import mmarca.tech.wanderer.core.model.MultiSearchResponseDto
import mmarca.tech.wanderer.core.model.NotificationDto
import mmarca.tech.wanderer.core.model.SettingsDto
import mmarca.tech.wanderer.core.model.SummitLogDto
import mmarca.tech.wanderer.core.model.TrailDto
import mmarca.tech.wanderer.core.model.UserDto
import mmarca.tech.wanderer.core.model.WandererListDto
import mmarca.tech.wanderer.core.model.WaypointDto
import mmarca.tech.wanderer.core.storage.SessionSnapshot
import mmarca.tech.wanderer.core.storage.SessionStore
import mmarca.tech.wanderer.core.storage.SettingsStore
import mmarca.tech.wanderer.core.util.TrailFilter
import mmarca.tech.wanderer.core.util.toMeiliFilter
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.File

class WandererRepository(
    private val settingsStore: SettingsStore,
    private val sessionStore: SessionStore,
    private val apiClientFactory: ApiClientFactory,
    private val cookieJar: PersistentCookieJar,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    suspend fun serverUrl(): String = settingsStore.preferences.first().serverUrl

    suspend fun saveServerUrl(serverUrl: String) {
        settingsStore.setServerUrl(serverUrl)
    }

    suspend fun login(identity: String, password: String): AuthResponse {
        val body = buildJsonObject {
            if (identity.contains("@")) put("email", identity) else put("username", identity)
            put("password", password)
        }
        val response = api().login(body)
        sessionStore.saveAuthResponse(response)
        runCatching { refreshSession() }
        return response
    }

    suspend fun register(username: String, email: String, password: String): UserDto {
        val user = api().createUser(
            buildJsonObject {
                put("username", username)
                put("email", email)
                put("password", password)
                put("passwordConfirm", password)
            },
        )
        runCatching {
            api().createSettings(
                buildJsonObject {
                    put("unit", "metric")
                    put("language", "en")
                    put("mapFocus", "trails")
                    put("user", user.id)
                    put(
                        "privacy",
                        buildJsonObject {
                            put("account", "public")
                            put("trails", "private")
                            put("lists", "private")
                        },
                    )
                },
            )
        }
        return user
    }

    fun logout() {
        cookieJar.clear()
        sessionStore.clear()
    }

    suspend fun session(): SessionSnapshot = refreshSession()

    suspend fun currentActor(): String? {
        return session().actor
    }

    suspend fun requestPasswordReset(email: String) {
        api().requestPasswordReset(buildJsonObject { put("email", email) })
    }

    suspend fun confirmPasswordReset(token: String, password: String) {
        api().confirmPasswordReset(
            buildJsonObject {
                put("token", token)
                put("password", password)
                put("passwordConfirm", password)
            },
        )
    }

    suspend fun home(): HomePayload {
        return HomePayload(
            categories = runCatching { api().categories() }.getOrDefault(emptyList()),
            recommendedTrails = runCatching { api().recommendedTrails(4) }.getOrDefault(emptyList()),
            feed = runCatching { api().feed(1, 10) }.getOrDefault(ListResponse()),
        )
    }

    suspend fun categories(): List<CategoryDto> = api().categories()

    suspend fun trails(filter: TrailFilter, page: Int, perPage: Int, currentActor: String?): TrailSearchPayload {
        val body = trailSearchBody(filter, page, perPage, currentActor)
        val response = api().search("trails", body)
        val trails = response.hits.mapNotNull { decodeTrailSearchHit(it) }
        return TrailSearchPayload(
            items = trails,
            page = response.page,
            totalPages = response.totalPages,
        )
    }

    suspend fun trailsByBoundingBox(
        north: Double,
        east: Double,
        south: Double,
        west: Double,
        filter: TrailFilter,
        page: Int,
        currentActor: String?,
    ): TrailSearchPayload {
        val baseFilter = filter.toMeiliFilter(currentActor, includeGeo = false)
        val filterArray = buildJsonArray {
            add(JsonPrimitive("_geoBoundingBox([$north, $east], [$south, $west])"))
            if (baseFilter.isNotBlank()) add(JsonPrimitive(baseFilter))
        }
        val body = buildJsonObject {
            put("q", filter.query)
            put(
                "options",
                buildJsonObject {
                    put("filter", filterArray)
                    put("hitsPerPage", 500)
                    put("page", page)
                    put("sort", JsonArray(listOf(JsonPrimitive("${filter.sort}:${if (filter.sortOrder == "+") "asc" else "desc"}"))))
                    put("attributesToRetrieve", JsonArray(defaultTrailSearchAttributes.map(::JsonPrimitive)))
                },
            )
        }
        val response = api().search("trails", body)
        return TrailSearchPayload(
            items = response.hits.mapNotNull { decodeTrailSearchHit(it) },
            page = response.page,
            totalPages = response.totalPages,
        )
    }

    suspend fun trail(id: String, handle: String? = null, share: String? = null, loadGpx: Boolean = true): TrailDto {
        val params = mutableMapOf(
            "expand" to "category,waypoints_via_trail,summit_logs_via_trail,summit_logs_via_trail.author,trail_share_via_trail.actor,trail_like_via_trail,tags,author",
        )
        if (handle != null) params["handle"] = handle
        if (share != null) params["share"] = share
        val trail = api().trail(id, params)
        return if (loadGpx && !trail.gpx.isNullOrBlank()) {
            val gpx = downloadText(fileUrl("trails", trail.id, trail.gpx))
            trail.copy(expand = trail.expand?.copy(gpxData = gpx))
        } else {
            trail
        }
    }

    suspend fun createTrailJson(trail: TrailDto): TrailDto {
        return api().createTrail(
            params = mapOf("expand" to "category,waypoints_via_trail,summit_logs_via_trail,trail_share_via_trail,tags"),
            fields = trail.toFormFields(),
            photos = emptyList(),
            gpx = null,
        )
    }

    suspend fun updateTrailJson(trail: TrailDto): TrailDto {
        val id = requireNotNull(trail.id)
        return api().updateTrail(
            id = id,
            params = mapOf("expand" to "category,waypoints_via_trail,summit_logs_via_trail,trail_share_via_trail,tags"),
            fields = trail.toFormFields(),
            photos = emptyList(),
            gpx = null,
        )
    }

    suspend fun uploadTrail(file: File, ignoreDuplicates: Boolean): JsonObject {
        return api().uploadTrail(
            file = file.toMultipart("file"),
            fields = mapOf(
                "name" to file.name.toRequestBody(TEXT),
                "ignoreDuplicates" to ignoreDuplicates.toString().toRequestBody(TEXT),
            ),
        )
    }

    suspend fun deleteTrail(id: String) = api().deleteTrail(id)

    suspend fun likeTrail(trailId: String, actor: String) =
        api().likeTrail(buildJsonObject { put("trail", trailId); put("actor", actor) })

    suspend fun unlikeTrail(trailId: String, actor: String) =
        api().unlikeTrail(buildJsonObject { put("trail", trailId); put("actor", actor) })

    suspend fun comments(trailId: String): ListResponse<CommentDto> =
        api().trailComments(trailId, mapOf("page" to "1", "perPage" to "50", "sort" to "-created"))

    suspend fun createComment(trailId: String, actor: String, text: String): CommentDto =
        api().createComment(
            buildJsonObject {
                put("trail", trailId)
                put("author", actor)
                put("text", text)
            },
        )

    suspend fun updateComment(comment: CommentDto, text: String): CommentDto =
        api().updateComment(requireNotNull(comment.id), buildJsonObject { put("text", text) })

    suspend fun deleteComment(id: String) = api().deleteComment(id)

    suspend fun summitLogs(trailId: String, handle: String? = null): ListResponse<SummitLogDto> {
        val params = mutableMapOf("trail" to trailId, "page" to "1", "perPage" to "100")
        if (handle != null) params["handle"] = handle
        return api().summitLogs(params)
    }

    suspend fun createSummitLog(log: SummitLogDto): SummitLogDto = api().createSummitLogJson(log.toJsonObject())
    suspend fun updateSummitLog(log: SummitLogDto): SummitLogDto = api().updateSummitLogJson(requireNotNull(log.id), log.toJsonObject())
    suspend fun deleteSummitLog(id: String) = api().deleteSummitLog(id)

    suspend fun lists(filter: ListFilterPayload, page: Int = 1, perPage: Int = 20): ListResponse<WandererListDto> {
        val params = mutableMapOf(
            "q" to filter.query,
            "page" to page.toString(),
            "perPage" to perPage.toString(),
            "sort" to "${filter.sortOrder}${filter.sort}",
            "expand" to "trails,author,list_share_via_list",
        )
        filter.author?.let { params["author"] = it }
        filter.public?.let { params["public"] = it.toString() }
        filter.shared?.let { params["shared"] = it.toString() }
        return api().lists(params)
    }

    suspend fun list(id: String, handle: String? = null): WandererListDto {
        val params = mutableMapOf("expand" to "trails,trails.category,trails.author,author,list_share_via_list")
        if (handle != null) params["handle"] = handle
        return api().list(id, params)
    }

    suspend fun createList(list: WandererListDto, avatar: File? = null): WandererListDto {
        return api().createList(list.toFormFields(), avatar?.toMultipart("avatar"))
    }

    suspend fun updateList(list: WandererListDto, avatar: File? = null): WandererListDto {
        return api().updateList(requireNotNull(list.id), list.toFormFields(), avatar?.toMultipart("avatar"))
    }

    suspend fun deleteList(id: String) = api().deleteList(id)

    suspend fun addTrailToList(list: WandererListDto, trail: TrailDto): WandererListDto {
        val trails = (list.trails + requireNotNull(trail.id)).distinct()
        return api().updateListJson(requireNotNull(list.id), buildJsonObject { put("trails", JsonArray(trails.map(::JsonPrimitive))) })
    }

    suspend fun removeTrailFromList(list: WandererListDto, trail: TrailDto): WandererListDto {
        val trails = list.trails.filterNot { it == trail.id }
        return api().updateListJson(requireNotNull(list.id), buildJsonObject { put("trails", JsonArray(trails.map(::JsonPrimitive))) })
    }

    suspend fun multiSearch(query: String): MultiSearchResponseDto {
        return api().multiSearch(
            buildJsonObject {
                put(
                    "queries",
                    JsonArray(
                        listOf(
                            buildJsonObject { put("indexUid", "trails"); put("q", query); put("limit", 5) },
                            buildJsonObject { put("indexUid", "lists"); put("q", query); put("limit", 5) },
                            buildJsonObject { put("indexUid", "locations"); put("q", query); put("limit", 5) },
                        ),
                    ),
                )
            },
        )
    }

    suspend fun geocode(query: String): JsonObject =
        api().geocodingSearch(mapOf("q" to query, "format" to "geojson", "addressdetails" to "1"))

    suspend fun reverseGeocode(lat: Double, lon: Double): JsonObject =
        api().geocodingReverse(mapOf("lat" to lat.toString(), "lon" to lon.toString(), "format" to "geojson", "addressdetails" to "1"))

    suspend fun valhallaRoute(body: JsonObject): JsonObject = api().valhallaRoute(body)
    suspend fun valhallaHeight(encodedPolyline: String): JsonObject =
        api().valhallaHeight(buildJsonObject { put("encoded_polyline", encodedPolyline) })

    suspend fun profile(handle: String): JsonObject = api().profile(handle)
    suspend fun profileFeed(handle: String, page: Int): ListResponse<FeedItemDto> =
        api().profileFeed(handle, mapOf("page" to page.toString(), "perPage" to "10"))

    suspend fun profileStats(handle: String, start: String?, end: String?): JsonObject {
        val params = mutableMapOf<String, String>()
        if (start != null) params["startDate"] = start
        if (end != null) params["endDate"] = end
        return api().profileStats(handle, params)
    }

    suspend fun notifications(actor: String, page: Int): ListResponse<NotificationDto> =
        api().notifications(mapOf("recipient" to actor, "page" to page.toString(), "perPage" to "20", "sort" to "-created"))

    suspend fun markNotificationSeen(id: String): NotificationDto =
        api().markNotificationSeen(id, buildJsonObject { put("seen", true) })

    suspend fun settings(userId: String): SettingsDto = api().settings(userId)
    suspend fun updateSettings(settings: SettingsDto): SettingsDto =
        api().updateSettings(requireNotNull(settings.id), settings.toJsonObject())

    suspend fun apiTokens(): ListResponse<ApiTokenDto> = api().apiTokens(mapOf("page" to "1", "perPage" to "100"))
    suspend fun createApiToken(name: String, expiration: String?): ApiTokenDto =
        api().createApiToken(buildJsonObject { put("name", name); expiration?.let { put("expiration", it) } })
    suspend fun deleteApiToken(id: String) = api().deleteApiToken(id)

    suspend fun integrations(): ListResponse<IntegrationDto> = api().integrations(mapOf("page" to "1", "perPage" to "10"))
    suspend fun updateIntegration(id: String, body: JsonObject): IntegrationDto = api().updateIntegration(id, body)
    suspend fun uploadToHammerhead(gpxFile: File): JsonObject = api().uploadToHammerhead(gpxFile.toMultipart("file"))

    suspend fun shareTrail(trailId: String, actor: String, permission: String) =
        api().createTrailShare(buildJsonObject { put("trail", trailId); put("actor", actor); put("permission", permission) })

    suspend fun shareList(listId: String, actor: String, permission: String) =
        api().createListShare(buildJsonObject { put("list", listId); put("actor", actor); put("permission", permission) })

    suspend fun createTrailLinkShare(trailId: String, permission: String = "view"): JsonObject =
        api().createTrailLinkShare(buildJsonObject { put("trail", trailId); put("permission", permission) })

    suspend fun mergeTrails(sourceTrailId: String, targetTrailId: String, settings: JsonObject): JsonObject =
        api().mergeTrail(
            buildJsonObject {
                put("sourceTrail", sourceTrailId)
                put("targetTrail", targetTrailId)
                put("settings", settings)
            },
        )

    suspend fun similarTrails(sourceTrailId: String): JsonObject =
        api().suggestTrailMerge(buildJsonObject { put("mode", "source"); put("sourceTrail", sourceTrailId) })

    private suspend fun downloadText(url: String?): String {
        if (url == null) return ""
        val response = api().downloadFile(url)
        return if (response.isSuccessful) response.body()?.string().orEmpty() else ""
    }

    private suspend fun api(): WandererApi {
        val baseUrl = serverUrl()
        check(baseUrl.isNotBlank()) { "Server URL is not configured" }
        return apiClientFactory.create(baseUrl)
    }

    private suspend fun refreshSession(): SessionSnapshot {
        sessionStore.saveFromPocketBaseCookie(cookieJar.cookieValue("pb_auth"))
        val cached = sessionStore.snapshot()
        val cachedUser = cached.user ?: return cached
        if (cachedUser.id.isBlank()) return cached

        val refreshedUser = runCatching { api().user(cachedUser.id) }
            .onFailure { error ->
                if (error is HttpException && error.code() in listOf(401, 403)) {
                    logout()
                }
            }
            .getOrElse { return sessionStore.snapshot() }

        sessionStore.saveUser(refreshedUser)
        val actor = refreshedUser.actor
            ?: cached.actor
            ?: resolveActorId(refreshedUser)
        sessionStore.saveActor(actor)

        val settings = runCatching { settings(refreshedUser.id) }
            .getOrElse { cached.settings }
        sessionStore.saveSettings(settings)

        return sessionStore.snapshot()
    }

    private suspend fun resolveActorId(user: UserDto): String? {
        val handle = user.username.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val response = profile(handle)
            (response["actor"] as? JsonObject)?.get("id")?.jsonString
        }.getOrNull()
    }

    private suspend fun fileUrl(collection: String, recordId: String?, file: String?): String? {
        if (recordId.isNullOrBlank() || file.isNullOrBlank()) return null
        return "${serverUrl().trimEnd('/')}/api/v1/files/$collection/$recordId/$file"
    }

    private fun TrailDto.toFormFields(): Map<String, RequestBody> = mapOf(
        "name" to name,
        "location" to (location ?: ""),
        "date" to (date ?: ""),
        "public" to public.toString(),
        "completed" to completed.toString(),
        "distance" to (distance ?: 0.0).toString(),
        "elevation_gain" to (elevationGain ?: 0.0).toString(),
        "elevation_loss" to (elevationLoss ?: 0.0).toString(),
        "duration" to (duration ?: 0.0).toString(),
        "difficulty" to (difficulty ?: "easy"),
        "lat" to (lat ?: 0.0).toString(),
        "lon" to (lon ?: 0.0).toString(),
        "description" to (description ?: ""),
        "author" to author,
        "category" to (category ?: ""),
    ).mapValues { it.value.toRequestBody(TEXT) }

    private fun WandererListDto.toFormFields(): Map<String, RequestBody> = mapOf(
        "name" to name,
        "public" to public.toString(),
        "description" to (description ?: ""),
        "author" to author,
        "trails" to json.encodeToString(trails),
    ).mapValues { it.value.toRequestBody(TEXT) }

    private fun File.toMultipart(name: String): MultipartBody.Part {
        return MultipartBody.Part.createFormData(name, this.name, asRequestBody("application/octet-stream".toMediaType()))
    }

    private fun decodeTrailSearchHit(hit: JsonElement): TrailDto? {
        return runCatching {
            val obj = hit as JsonObject
            TrailDto(
                id = obj["id"]?.jsonString,
                name = obj["name"]?.jsonString.orEmpty(),
                location = obj["location"]?.jsonString,
                distance = obj["distance"]?.jsonDouble,
                elevationGain = obj["elevation_gain"]?.jsonDouble,
                elevationLoss = obj["elevation_loss"]?.jsonDouble,
                duration = obj["duration"]?.jsonDouble,
                difficulty = when (obj["difficulty"]?.jsonInt) {
                    0 -> "easy"
                    1 -> "moderate"
                    2 -> "difficult"
                    else -> null
                },
                completed = obj["completed"]?.jsonBoolean ?: false,
                public = obj["public"]?.jsonBoolean ?: false,
                photos = obj["thumbnail"]?.jsonString?.takeIf { it.isNotBlank() }?.let { listOf(it) } ?: emptyList(),
                gpx = obj["gpx"]?.jsonString,
                polyline = obj["polyline"]?.jsonString,
                likeCount = obj["like_count"]?.jsonInt ?: 0,
                author = obj["author"]?.jsonString.orEmpty(),
                category = obj["category"]?.jsonString,
                lat = (obj["_geo"] as? JsonObject)?.get("lat")?.jsonDouble,
                lon = (obj["_geo"] as? JsonObject)?.get("lng")?.jsonDouble,
            )
        }.getOrNull()
    }

    companion object {
        val TEXT = "text/plain".toMediaType()
        val defaultTrailSearchAttributes = listOf(
            "id", "author", "author_name", "author_avatar", "name", "description", "location",
            "distance", "elevation_gain", "elevation_loss", "duration", "difficulty", "category",
            "completed", "date", "created", "public", "thumbnail", "domain", "gpx", "tags",
            "like_count", "shares", "iri", "_geo", "polyline",
        )

        fun trailSearchBody(filter: TrailFilter, page: Int, perPage: Int, currentActor: String?): JsonObject {
            return buildJsonObject {
                put("q", filter.query)
                put(
                    "options",
                    buildJsonObject {
                        put("filter", filter.toMeiliFilter(currentActor))
                        put("hitsPerPage", perPage)
                        put("page", page)
                        put("sort", JsonArray(listOf(JsonPrimitive("${filter.sort}:${if (filter.sortOrder == "+") "asc" else "desc"}"))))
                        put("attributesToRetrieve", JsonArray(defaultTrailSearchAttributes.map(::JsonPrimitive)))
                    },
                )
            }
        }
    }
}

data class HomePayload(
    val categories: List<CategoryDto>,
    val recommendedTrails: List<TrailDto>,
    val feed: ListResponse<FeedItemDto>,
)

data class TrailSearchPayload(
    val items: List<TrailDto>,
    val page: Int,
    val totalPages: Int,
)

data class ListFilterPayload(
    val query: String = "",
    val sort: String = "created",
    val sortOrder: String = "+",
    val author: String? = null,
    val public: Boolean? = true,
    val shared: Boolean? = true,
)

private val JsonElement.jsonString: String?
    get() = (this as? JsonPrimitive)?.content

private val JsonElement.jsonDouble: Double?
    get() = (this as? JsonPrimitive)?.content?.toDoubleOrNull()

private val JsonElement.jsonInt: Int?
    get() = (this as? JsonPrimitive)?.content?.toIntOrNull()

private val JsonElement.jsonBoolean: Boolean?
    get() = (this as? JsonPrimitive)?.content?.toBooleanStrictOrNull()

private inline fun <reified T> T.toJsonObject(): JsonObject {
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }
    return json.encodeToJsonElement(this) as JsonObject
}
