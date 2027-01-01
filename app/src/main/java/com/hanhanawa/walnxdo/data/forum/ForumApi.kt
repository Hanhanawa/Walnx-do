package com.hanhanawa.walnxdo.data.forum

import retrofit2.http.Headers
import retrofit2.http.FormUrlEncoded
import retrofit2.http.FieldMap
import retrofit2.http.POST
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.SerializationException
import com.hanhanawa.walnxdo.data.login.LoginSite
import com.hanhanawa.walnxdo.data.login.PasswordSessionPath
import com.hanhanawa.walnxdo.data.browser.CloudflareCookieStore
import com.hanhanawa.walnxdo.data.browser.mergeCookieHeader
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

private const val CurrentSessionPath = "session/current.json"

internal interface ForumApi {
    @GET(CurrentSessionPath)
    suspend fun currentSession(): SessionResponse

    @GET("site.json")
    suspend fun site(): SiteResponse

    @GET("emojis.json")
    suspend fun emojis(): Map<String, List<EmojiDto>>

    @GET("discourse_templates")
    suspend fun templates(): TemplatesResponse

    @GET("tags/filter/search.json?filterForInput=true")
    suspend fun tagChoices(
        @Query("categoryId") categoryId: Long?,
        @Query("q") query: String,
        @Query("selected_tag_ids[]") ids: List<Long>,
        @Query("selected_tags[]") names: List<String>,
    ): TagSearchResponse

    @GET("latest.json")
    suspend fun latest(@Query("page") page: Int?, @QueryMap filters: Map<String, String>): LatestResponse

    @GET("unread.json")
    suspend fun unread(@Query("page") page: Int?, @QueryMap filters: Map<String, String> = emptyMap()): LatestResponse

    @GET("read.json")
    suspend fun history(@Query("page") page: Int?): LatestResponse

    @GET("topics/{filter}/{username}.json")
    suspend fun userTopics(
        @Path("filter") filter: String,
        @Path("username") username: String,
        @Query("page") page: Int?,
    ): LatestResponse

    @GET("t/{id}.json")
    suspend fun topic(@Path("id") id: Long): TopicResponse

    @GET("posts/by_number/{topicId}/{floor}.json")
    suspend fun postByNumber(@Path("topicId") topicId: Long, @Path("floor") floor: Int): PostDto

    @GET("posts/{id}/revisions/{revision}.json")
    suspend fun revision(@Path("id") postId: Long, @Path("revision") revision: String): RevisionDto

    @GET("posts/{id}.json")
    suspend fun rawPost(@Path("id") id: Long): RawPost

    @GET("t/{id}/{floor}.json")
    suspend fun topicAt(@Path("id") id: Long, @Path("floor") floor: Int): TopicResponse

    @GET("t/{id}/posts.json")
    suspend fun posts(@Path("id") topicId: Long, @Query("post_ids[]") postIds: List<Long>): PostsResponse

    @GET("search.json")
    suspend fun search(@Query("q") query: String, @Query("page") page: Int?): SearchResponse

    @GET("u/{username}.json")
    suspend fun user(@Path("username") username: String): UserResponse

    @GET("u/{username}/summary.json")
    suspend fun summary(@Path("username") username: String): SummaryResponse

    @GET("user_actions.json")
    suspend fun actions(
        @Query("username") username: String,
        @Query("filter") filter: String,
        @Query("offset") offset: Int,
        @Query("limit") limit: Int,
    ): ActionsResponse

    @GET("discourse-reactions/posts/reactions.json")
    suspend fun reactions(@Query("username") username: String, @Query("before_reaction_user_id") before: Long?): List<InteractionDto>

    @GET("discourse-reactions/posts/{id}/reactions-users.json")
    suspend fun reactionUsers(@Path("id") postId: Long): ReactionUsersResponse

    @GET("discourse-boosts/boosts/{id}")
    suspend fun boost(@Path("id") id: Long): PostBoostDto

    @GET("discourse-boosts/users/{username}/boosts-given.json")
    suspend fun boosts(@Path("username") username: String, @Query("before_boost_id") before: Long?): BoostsResponse

    @GET("u/{username}/follow/{kind}")
    @Headers(
        "Accept: application/json, text/javascript, */*; q=0.01",
        "Accept-Language: zh-CN,zh;q=0.9,en;q=0.8",
        "X-Requested-With: XMLHttpRequest",
        "Referer: https://linux.do/",
    )
    suspend fun follows(@Path("username") username: String, @Path("kind") kind: String): List<UserDto>

    @GET("follow/posts/{username}.json")
    suspend fun following(@Path("username") username: String, @Query("created_before") before: String?): FollowingResponse

    @GET("user-badges/{username}.json?grouped=true")
    suspend fun badges(@Path("username") username: String): BadgesResponse

    @GET("groups.json")
    suspend fun groups(@Query("username") username: String, @Query("page") page: Int?): GroupsResponse

    @GET("g/{name}/members.json?limit=50")
    suspend fun members(@Path("name") name: String, @Query("offset") offset: Int?): MembersResponse

    @GET("u/{username}/bookmarks.json")
    suspend fun bookmarks(@Path("username") username: String, @Query("page") page: Int?): BookmarksResponse

    @GET("drafts/{key}.json")
    suspend fun draft(@Path("key") key: String): DraftSnapshot

    @GET("drafts.json?limit=20")
    suspend fun drafts(@Query("offset") offset: Int?): DraftsResponse

    @GET("posts/{username}/pending.json")
    suspend fun pending(@Path("username") username: String): PendingResponse

    @GET("notifications.json")
    suspend fun notifications(
        @Query("before_created_at") before: String?,
        @Query("before_id") id: Long?,
    ): NotificationsResponse

    @GET("chat/api/me/channels")
    suspend fun channels(): MyChannelsResponse

    @GET("chat/api/channels?status=open&limit=25")
    suspend fun directory(@Query("offset") offset: Int?): ChannelsResponse

    @GET("chat/api/channels/{id}")
    suspend fun channel(@Path("id") id: Long): ChannelResponse

    @GET("chat/api/channels/{id}/memberships?limit=50")
    suspend fun channelMembers(@Path("id") id: Long, @Query("offset") offset: Int): ChannelMembersResponse

    @GET("chat/api/channels/{id}/pins")
    suspend fun channelPins(@Path("id") id: Long): ChannelPinsResponse

    @GET("chat/api/search?limit=20")
    suspend fun searchMessages(
        @Query("query") query: String,
        @Query("channel_id") channel: Long?,
        @Query("offset") offset: Int,
    ): ChatSearchResponse

    @GET("chat/api/channels/{id}/threads/{thread}/messages")
    suspend fun threadMessages(
        @Path("id") id: Long,
        @Path("thread") thread: Long,
        @Query("direction") direction: String?,
        @Query("target_message_id") target: Long?,
    ): MessagesResponse

    @GET("chat/api/channels/{id}/messages")
    suspend fun messages(
        @Path("id") id: Long,
        @Query("direction") direction: String?,
        @Query("target_message_id") target: Long?,
    ): MessagesResponse

    @FormUrlEncoded
    @Headers("Dont-Chunk: true")
    @POST("message-bus/{client}/poll?dlp=t")
    suspend fun poll(@Path("client") client: String, @FieldMap cursors: Map<String, Long>): List<BusEvent>
}

internal val forumJson = Json { ignoreUnknownKeys = true }

internal fun createForumApi(client: OkHttpClient = forumHttpClient()): ForumApi =
    forumRetrofit(client).create(ForumApi::class.java)

internal fun forumRetrofit(client: OkHttpClient): Retrofit = Retrofit.Builder()
    .baseUrl("https://linux.do/")
    .client(client)
    .addConverterFactory(forumJson.asConverterFactory("application/json".toMediaType()))
    .build()

internal fun forumHttpClient(userApiKey: String? = null): OkHttpClient = OkHttpClient.Builder()
    .callTimeout(15, TimeUnit.SECONDS)
    .followRedirects(false)
    .retryOnConnectionFailure(false)
    .addInterceptor { chain ->
        val request = chain.request()
        if (!LoginSite.permits(request.url.toString())) throw IOException("Unexpected forum origin")
        val builder = request.newBuilder()
        if (request.header("Accept") == null) builder.header("Accept", "application/json")
        if (userApiKey != null) builder.header("User-Api-Key", userApiKey)

        val response = chain.proceed(builder.build())
        val failure = try {
            response.forumFailure()
        } catch (error: Throwable) {
            response.close()
            throw error
        } ?: return@addInterceptor response
        response.close()
        throw ForumHttpException(failure, response.code, response.header("Retry-After"))
    }
    .addNetworkInterceptor { chain ->
        val request = chain.request()
        val builder = request.newBuilder()
        CloudflareCookieStore.userAgent()?.let { builder.header("User-Agent", it) }
        mergeCookieHeader(request.header("Cookie"), CloudflareCookieStore.value())?.let {
            builder.header("Cookie", it)
        }
        chain.proceed(builder.build())
    }
    .build()

internal enum class ForumFailure {
    VerificationRequired,
    SignInRequired,
    LoginRejected,
    InvalidCredentials,
    IncorrectPassword,
    PasswordExpired,
    AccountNotActivated,
    AccountNotApproved,
    AccountSuspended,
    WriteRejected,
    DraftConflict,
    AuthorizationExpired,
    Forbidden,
    NotFound,
    RateLimited,
    UnexpectedContent,
    HttpError,
    Network,
}

internal class ForumHttpException(
    val failure: ForumFailure,
    val status: Int,
    val retryAfter: String?,
    val detail: String? = null,
) : IOException("Forum HTTP $status: $failure")

private fun ResponseBody.isEmpty(): Boolean =
    contentLength() == 0L || contentLength() < 0L && !source().request(1)

private fun Response.forumFailure(): ForumFailure? {
    val path = request.url.encodedPath
    if (code == 429 && path == "/$CurrentSessionPath") return ForumFailure.RateLimited
    if (LoginSite.hasChallengeHeader(headers.toMap())) return ForumFailure.VerificationRequired
    if (isRedirect) {
        val target = header("Location")?.let { request.url.resolve(it) }?.toString()
        if (target != null && LoginSite.isChallengePage(target)) return ForumFailure.VerificationRequired
        if (target?.substringBefore('?') == LoginSite.ENTRY) return ForumFailure.SignInRequired
        // Discourse confirms an OTP sign-in with a redirect to the forum root.
        if (code == 302 && request.url.encodedPath.startsWith("/session/otp/") && target == "https://linux.do/") return null
    }
    // Password errors use the same JSON fields on HTTP 200 and 4xx.
    if (path == "/$PasswordSessionPath" && request.method == "POST" && code in 400..499 &&
        body.contentType()?.subtype == "json" && !body.isEmpty()
    ) return null
    if (code == 401) return ForumFailure.SignInRequired
    if (code == 403) return ForumFailure.Forbidden
    if (code == 404) {
        // Discourse returns an empty 404 for a guest session.
        if (path == "/$CurrentSessionPath" && body.isEmpty()) {
            return ForumFailure.SignInRequired
        }
        return ForumFailure.NotFound
    }
    if (code == 429) return ForumFailure.RateLimited
    if (code == 409 && request.url.encodedPath == "/drafts.json") return ForumFailure.DraftConflict
    if (code in listOf(400, 409, 422) && request.method != "GET") {
        return if (path.startsWith("/captcha/")) ForumFailure.VerificationRequired else ForumFailure.WriteRejected
    }
    if (!isSuccessful) return ForumFailure.HttpError
    val write = request.method != "GET" && !path.startsWith("/session") && !path.startsWith("/captcha/")
    if (request.url.encodedPath.startsWith("/message-bus/")) {
        return ForumFailure.UnexpectedContent.takeUnless { body.contentType()?.subtype == "json" && code == 200 }
    }
    // Retrofit discards 204/205 bodies. Reads and login requests require a response.
    if (code in 204..205 || body.isEmpty()) return ForumFailure.UnexpectedContent.takeIf { !write }
    if (body.contentType()?.subtype != "json") return ForumFailure.UnexpectedContent
    if (!write) return null
    // Retrofit discards Unit bodies, including application errors returned with HTTP 200.
    val result = try {
        forumJson.parseToJsonElement(peekBody(2L * 1024 * 1024).string())
    } catch (_: SerializationException) {
        return ForumFailure.UnexpectedContent
    }
    if (result !is JsonObject) return ForumFailure.UnexpectedContent
    val errors = result["errors"]
    if (result["success"] == JsonPrimitive(false) || result["failed"] == JsonPrimitive(true)) return ForumFailure.WriteRejected
    if (result["error"] is JsonPrimitive && result["error"] != JsonNull) return ForumFailure.WriteRejected
    if (errors is JsonArray && errors.isNotEmpty() || errors is JsonObject && errors.isNotEmpty() ||
        errors is JsonPrimitive && errors != JsonNull
    ) return ForumFailure.WriteRejected
    return null
}
