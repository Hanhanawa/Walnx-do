package com.hanhanawa.walnxdo.data.forum

import com.hanhanawa.walnxdo.data.login.LoginSite
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

private const val CurrentSessionPath = "session/current.json"

internal interface ForumApi {
    @GET(CurrentSessionPath)
    suspend fun currentSession(): SessionResponse

    @GET("site.json")
    suspend fun site(): SiteResponse

    @GET("latest.json")
    suspend fun latest(@Query("page") page: Int? = null): LatestResponse

    @GET("t/{id}.json")
    suspend fun topic(@Path("id") id: Long): TopicResponse

    @GET("t/{id}/posts.json")
    suspend fun posts(@Path("id") topicId: Long, @Query("post_ids[]") postIds: List<Long>): PostsResponse
}

internal fun createForumApi(client: OkHttpClient = forumHttpClient()): ForumApi {
    val json = Json { ignoreUnknownKeys = true }
    return Retrofit.Builder()
        .baseUrl("https://linux.do/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(ForumApi::class.java)
}

internal fun forumHttpClient(userApiKey: String? = null): OkHttpClient = OkHttpClient.Builder()
    .callTimeout(15, TimeUnit.SECONDS)
    .followRedirects(false)
    .retryOnConnectionFailure(false)
    .addInterceptor { chain ->
        val request = chain.request()
        if (!LoginSite.permits(request.url.toString())) throw IOException("Unexpected forum origin")
        val builder = request.newBuilder().header("Accept", "application/json")
        if (userApiKey != null) builder.header("User-Api-Key", userApiKey)

        val response = chain.proceed(builder.build())
        val failure = response.forumFailure() ?: return@addInterceptor response
        response.close()
        throw ForumHttpException(failure, response.code, response.header("Retry-After"))
    }
    .build()

internal enum class ForumFailure {
    VerificationRequired,
    SignInRequired,
    Forbidden,
    NotFound,
    RateLimited,
    UnexpectedContent,
    HttpError,
}

internal class ForumHttpException(
    val failure: ForumFailure,
    val status: Int,
    val retryAfter: String?,
) : IOException("Forum HTTP $status: $failure")

private fun Response.forumFailure(): ForumFailure? {
    if (LoginSite.hasChallengeHeader(headers.toMap())) return ForumFailure.VerificationRequired
    if (isRedirect) {
        val target = header("Location")?.let { request.url.resolve(it) }?.toString()
        if (target != null && LoginSite.isChallengePage(target)) return ForumFailure.VerificationRequired
        if (target?.substringBefore('?') == LoginSite.ENTRY) return ForumFailure.SignInRequired
    }
    if (code == 401) return ForumFailure.SignInRequired
    if (code == 403) return ForumFailure.Forbidden
    if (code == 404) {
        // Discourse returns an empty 404 for a guest session.
        if (request.url.encodedPath == "/$CurrentSessionPath" && body.contentLength() == 0L) {
            return ForumFailure.SignInRequired
        }
        return ForumFailure.NotFound
    }
    if (code == 429) return ForumFailure.RateLimited
    if (!isSuccessful) return ForumFailure.HttpError
    if (body.contentType()?.subtype != "json" || body.contentLength() == 0L) return ForumFailure.UnexpectedContent
    return null
}
