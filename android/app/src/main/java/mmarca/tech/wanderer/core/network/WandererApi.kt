package mmarca.tech.wanderer.core.network

import kotlinx.serialization.json.JsonObject
import mmarca.tech.wanderer.core.model.ActorDto
import mmarca.tech.wanderer.core.model.ApiTokenDto
import mmarca.tech.wanderer.core.model.AuthResponse
import mmarca.tech.wanderer.core.model.CategoryDto
import mmarca.tech.wanderer.core.model.CommentDto
import mmarca.tech.wanderer.core.model.FeedItemDto
import mmarca.tech.wanderer.core.model.FollowDto
import mmarca.tech.wanderer.core.model.IntegrationDto
import mmarca.tech.wanderer.core.model.ListResponse
import mmarca.tech.wanderer.core.model.ListShareDto
import mmarca.tech.wanderer.core.model.MultiSearchResponseDto
import mmarca.tech.wanderer.core.model.NotificationDto
import mmarca.tech.wanderer.core.model.SearchResponseDto
import mmarca.tech.wanderer.core.model.SettingsDto
import mmarca.tech.wanderer.core.model.SummitLogDto
import mmarca.tech.wanderer.core.model.TagDto
import mmarca.tech.wanderer.core.model.TrailDto
import mmarca.tech.wanderer.core.model.TrailLikeDto
import mmarca.tech.wanderer.core.model.TrailShareDto
import mmarca.tech.wanderer.core.model.UserDto
import mmarca.tech.wanderer.core.model.WandererListDto
import mmarca.tech.wanderer.core.model.WaypointDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap
import retrofit2.http.Streaming
import retrofit2.http.Url

interface WandererApi {
    @POST("api/v1/auth/login")
    suspend fun login(@Body body: JsonObject): AuthResponse

    @GET("api/v1/auth/oauth")
    suspend fun authMethods(): JsonObject

    @POST("api/v1/auth/oauth")
    suspend fun oauthLogin(@Body body: JsonObject): AuthResponse

    @POST("api/v1/auth/reset")
    suspend fun requestPasswordReset(@Body body: JsonObject): JsonObject

    @POST("api/v1/auth/confirm-reset")
    suspend fun confirmPasswordReset(@Body body: JsonObject): JsonObject

    @PUT("api/v1/user")
    suspend fun createUser(@Body body: JsonObject): UserDto

    @GET("api/v1/user/{id}")
    suspend fun user(@Path("id") id: String): UserDto

    @POST("api/v1/user/{id}")
    suspend fun updateUser(@Path("id") id: String, @Body body: JsonObject): UserDto

    @POST("api/v1/user/{id}/email")
    suspend fun updateEmail(@Path("id") id: String, @Body body: JsonObject): UserDto

    @DELETE("api/v1/user/{id}")
    suspend fun deleteUser(@Path("id") id: String): JsonObject

    @Multipart
    @POST("api/v1/user/{id}/file")
    suspend fun updateUserFile(
        @Path("id") id: String,
        @Part avatar: MultipartBody.Part,
    ): UserDto

    @GET("api/v1/category")
    suspend fun categories(): List<CategoryDto>

    @GET("api/v1/feed")
    suspend fun feed(
        @Query("page") page: Int,
        @Query("perPage") perPage: Int,
    ): ListResponse<FeedItemDto>

    @GET("api/v1/trail")
    suspend fun trails(@QueryMap params: Map<String, String>): ListResponse<TrailDto>

    @GET("api/v1/trail/recommend")
    suspend fun recommendedTrails(@Query("size") size: Int): List<TrailDto>

    @GET("api/v1/trail/filter")
    suspend fun trailFilterValues(): JsonObject

    @GET("api/v1/trail/bounding-box")
    suspend fun trailBoundingBox(): JsonObject

    @GET("api/v1/trail/{id}")
    suspend fun trail(
        @Path("id") id: String,
        @QueryMap params: Map<String, String>,
    ): TrailDto

    @POST("api/v1/trail/{id}")
    suspend fun updateTrailJson(@Path("id") id: String, @Body body: JsonObject): TrailDto

    @DELETE("api/v1/trail/{id}")
    suspend fun deleteTrail(@Path("id") id: String): JsonObject

    @GET("api/v1/trail/{id}/comment")
    suspend fun trailComments(
        @Path("id") id: String,
        @QueryMap params: Map<String, String>,
    ): ListResponse<CommentDto>

    @Multipart
    @PUT("api/v1/trail/form")
    suspend fun createTrail(
        @QueryMap params: Map<String, String>,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part photos: List<MultipartBody.Part>,
        @Part gpx: MultipartBody.Part?,
    ): TrailDto

    @Multipart
    @POST("api/v1/trail/form/{id}")
    suspend fun updateTrail(
        @Path("id") id: String,
        @QueryMap params: Map<String, String>,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part photos: List<MultipartBody.Part>,
        @Part gpx: MultipartBody.Part?,
    ): TrailDto

    @Multipart
    @PUT("api/v1/trail/upload")
    suspend fun uploadTrail(
        @Part file: MultipartBody.Part,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
    ): JsonObject

    @POST("api/v1/trail/download")
    suspend fun downloadTrailFromUrl(@Body body: JsonObject): JsonObject

    @GET("api/v1/list")
    suspend fun lists(@QueryMap params: Map<String, String>): ListResponse<WandererListDto>

    @GET("api/v1/list/{id}")
    suspend fun list(
        @Path("id") id: String,
        @QueryMap params: Map<String, String>,
    ): WandererListDto

    @POST("api/v1/list/{id}")
    suspend fun updateListJson(@Path("id") id: String, @Body body: JsonObject): WandererListDto

    @DELETE("api/v1/list/{id}")
    suspend fun deleteList(@Path("id") id: String): JsonObject

    @Multipart
    @PUT("api/v1/list/form")
    suspend fun createList(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part avatar: MultipartBody.Part?,
    ): WandererListDto

    @Multipart
    @POST("api/v1/list/form/{id}")
    suspend fun updateList(
        @Path("id") id: String,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part avatar: MultipartBody.Part?,
    ): WandererListDto

    @GET("api/v1/comment")
    suspend fun comments(@QueryMap params: Map<String, String>): ListResponse<CommentDto>

    @PUT("api/v1/comment")
    suspend fun createComment(@Body body: JsonObject): CommentDto

    @POST("api/v1/comment/{id}")
    suspend fun updateComment(@Path("id") id: String, @Body body: JsonObject): CommentDto

    @DELETE("api/v1/comment/{id}")
    suspend fun deleteComment(@Path("id") id: String): JsonObject

    @GET("api/v1/summit-log")
    suspend fun summitLogs(@QueryMap params: Map<String, String>): ListResponse<SummitLogDto>

    @PUT("api/v1/summit-log")
    suspend fun createSummitLogJson(@Body body: JsonObject): SummitLogDto

    @POST("api/v1/summit-log/{id}")
    suspend fun updateSummitLogJson(@Path("id") id: String, @Body body: JsonObject): SummitLogDto

    @DELETE("api/v1/summit-log/{id}")
    suspend fun deleteSummitLog(@Path("id") id: String): JsonObject

    @GET("api/v1/tag")
    suspend fun tags(@QueryMap params: Map<String, String>): ListResponse<TagDto>

    @PUT("api/v1/tag")
    suspend fun createTag(@Body body: JsonObject): TagDto

    @GET("api/v1/waypoint")
    suspend fun waypoints(@QueryMap params: Map<String, String>): ListResponse<WaypointDto>

    @PUT("api/v1/waypoint")
    suspend fun createWaypoint(@Body body: JsonObject): WaypointDto

    @POST("api/v1/waypoint/{id}")
    suspend fun updateWaypoint(@Path("id") id: String, @Body body: JsonObject): WaypointDto

    @DELETE("api/v1/waypoint/{id}")
    suspend fun deleteWaypoint(@Path("id") id: String): JsonObject

    @POST("api/v1/waypoint/cluster")
    suspend fun clusterWaypoints(@Body body: JsonObject): JsonObject

    @GET("api/v1/trail-like")
    suspend fun trailLikes(@QueryMap params: Map<String, String>): ListResponse<TrailLikeDto>

    @PUT("api/v1/trail-like")
    suspend fun likeTrail(@Body body: JsonObject): TrailLikeDto

    @POST("api/v1/trail-like/delete")
    suspend fun unlikeTrail(@Body body: JsonObject): JsonObject

    @GET("api/v1/trail-share")
    suspend fun trailShares(@QueryMap params: Map<String, String>): ListResponse<TrailShareDto>

    @PUT("api/v1/trail-share")
    suspend fun createTrailShare(@Body body: JsonObject): TrailShareDto

    @POST("api/v1/trail-share/{id}")
    suspend fun updateTrailShare(@Path("id") id: String, @Body body: JsonObject): TrailShareDto

    @DELETE("api/v1/trail-share/{id}")
    suspend fun deleteTrailShare(@Path("id") id: String): JsonObject

    @GET("api/v1/trail-link-share")
    suspend fun trailLinkShares(@QueryMap params: Map<String, String>): JsonObject

    @PUT("api/v1/trail-link-share")
    suspend fun createTrailLinkShare(@Body body: JsonObject): JsonObject

    @POST("api/v1/trail-link-share/{id}")
    suspend fun updateTrailLinkShare(@Path("id") id: String, @Body body: JsonObject): JsonObject

    @DELETE("api/v1/trail-link-share/{id}")
    suspend fun deleteTrailLinkShare(@Path("id") id: String): JsonObject

    @GET("api/v1/list-share")
    suspend fun listShares(@QueryMap params: Map<String, String>): ListResponse<ListShareDto>

    @PUT("api/v1/list-share")
    suspend fun createListShare(@Body body: JsonObject): ListShareDto

    @POST("api/v1/list-share/{id}")
    suspend fun updateListShare(@Path("id") id: String, @Body body: JsonObject): ListShareDto

    @DELETE("api/v1/list-share/{id}")
    suspend fun deleteListShare(@Path("id") id: String): JsonObject

    @POST("api/v1/trail-merge/suggest")
    suspend fun suggestTrailMerge(@Body body: JsonObject): JsonObject

    @POST("api/v1/trail-merge")
    suspend fun mergeTrail(@Body body: JsonObject): JsonObject

    @GET("api/v1/profile/{handle}")
    suspend fun profile(@Path("handle") handle: String): JsonObject

    @GET("api/v1/profile/{handle}/feed")
    suspend fun profileFeed(
        @Path("handle") handle: String,
        @QueryMap params: Map<String, String>,
    ): ListResponse<FeedItemDto>

    @POST("api/v1/profile/{handle}/trails")
    suspend fun profileTrails(@Path("handle") handle: String, @Body body: JsonObject): JsonObject

    @POST("api/v1/profile/{handle}/lists")
    suspend fun profileLists(@Path("handle") handle: String, @Body body: JsonObject): JsonObject

    @GET("api/v1/profile/{handle}/stats")
    suspend fun profileStats(@Path("handle") handle: String, @QueryMap params: Map<String, String>): JsonObject

    @GET("api/v1/profile/{handle}/follows")
    suspend fun profileFollows(@Path("handle") handle: String, @QueryMap params: Map<String, String>): JsonObject

    @GET("api/v1/follow")
    suspend fun follows(@QueryMap params: Map<String, String>): ListResponse<FollowDto>

    @PUT("api/v1/follow")
    suspend fun createFollow(@Body body: JsonObject): FollowDto

    @DELETE("api/v1/follow/{id}")
    suspend fun deleteFollow(@Path("id") id: String): JsonObject

    @GET("api/v1/notification")
    suspend fun notifications(@QueryMap params: Map<String, String>): ListResponse<NotificationDto>

    @POST("api/v1/notification/{id}")
    suspend fun markNotificationSeen(@Path("id") id: String, @Body body: JsonObject): NotificationDto

    @GET("api/v1/settings/{id}")
    suspend fun settings(@Path("id") id: String): SettingsDto

    @PUT("api/v1/settings")
    suspend fun createSettings(@Body body: JsonObject): SettingsDto

    @POST("api/v1/settings/{id}")
    suspend fun updateSettings(@Path("id") id: String, @Body body: JsonObject): SettingsDto

    @GET("api/v1/api-token")
    suspend fun apiTokens(@QueryMap params: Map<String, String>): ListResponse<ApiTokenDto>

    @PUT("api/v1/api-token")
    suspend fun createApiToken(@Body body: JsonObject): ApiTokenDto

    @DELETE("api/v1/api-token/{id}")
    suspend fun deleteApiToken(@Path("id") id: String): JsonObject

    @GET("api/v1/integration")
    suspend fun integrations(@QueryMap params: Map<String, String>): ListResponse<IntegrationDto>

    @PUT("api/v1/integration")
    suspend fun createIntegration(@Body body: JsonObject): IntegrationDto

    @POST("api/v1/integration/{id}")
    suspend fun updateIntegration(@Path("id") id: String, @Body body: JsonObject): IntegrationDto

    @DELETE("api/v1/integration/{id}")
    suspend fun deleteIntegration(@Path("id") id: String): JsonObject

    @GET("api/v1/integration/komoot/login")
    suspend fun komootLogin(@QueryMap params: Map<String, String>): JsonObject

    @GET("api/v1/integration/hammerhead/login")
    suspend fun hammerheadLogin(@QueryMap params: Map<String, String>): JsonObject

    @Multipart
    @POST("api/v1/integration/hammerhead/upload")
    suspend fun uploadToHammerhead(@Part file: MultipartBody.Part): JsonObject

    @POST("api/v1/search/{index}")
    suspend fun search(@Path("index") index: String, @Body body: JsonObject): SearchResponseDto

    @POST("api/v1/search/multi")
    suspend fun multiSearch(@Body body: JsonObject): MultiSearchResponseDto

    @GET("api/v1/search/actor")
    suspend fun searchActors(
        @Query("q") query: String,
        @Query("includeSelf") includeSelf: Boolean,
    ): ListResponse<ActorDto>

    @GET("api/v1/geocoding/search")
    suspend fun geocodingSearch(@QueryMap params: Map<String, String>): JsonObject

    @GET("api/v1/geocoding/reverse")
    suspend fun geocodingReverse(@QueryMap params: Map<String, String>): JsonObject

    @POST("api/v1/valhalla/route")
    suspend fun valhallaRoute(@Body body: JsonObject): JsonObject

    @POST("api/v1/valhalla/height")
    suspend fun valhallaHeight(@Body body: JsonObject): JsonObject

    @GET
    @Streaming
    suspend fun downloadFile(@Url url: String): Response<ResponseBody>
}
