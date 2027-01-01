package com.hanhanawa.walnxdo.data.login

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.TimeSource
import android.net.Uri
import com.hanhanawa.walnxdo.data.forum.ForumFailure
import com.hanhanawa.walnxdo.data.forum.ForumHttpException
import com.hanhanawa.walnxdo.data.forum.forumJson
import com.hanhanawa.walnxdo.model.documentBody
import com.hanhanawa.walnxdo.data.forum.ForumRepository
import com.hanhanawa.walnxdo.data.forum.ForumResult
import com.hanhanawa.walnxdo.data.forum.ForumWriteApi
import com.hanhanawa.walnxdo.data.forum.UserDto
import com.hanhanawa.walnxdo.data.forum.createForumApi
import com.hanhanawa.walnxdo.data.forum.forumHttpClient
import com.hanhanawa.walnxdo.data.forum.forumRetrofit
import com.hanhanawa.walnxdo.data.forum.request
import kotlin.time.Duration.Companion.minutes
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path

internal const val PasswordSessionPath = "session.json"
internal const val AUTH_REDIRECT = "discourse://auth_redirect"
internal val browserLoginTimeout = 10.minutes

@Serializable
private class CsrfResponse(val csrf: String)

@Serializable
private class CaptchaResponse(val success: JsonPrimitive? = null)

@Serializable
private class PasswordResponse(
    val user: UserDto? = null,
    val reason: String? = null,
    @SerialName("error_type") val errorType: String? = null,
    @SerialName("totp_enabled") val totpEnabled: Boolean? = null,
    val error: String? = null,
    val errors: List<String> = emptyList(),
)

private interface SessionApi {
    @GET("session/csrf.json")
    @Headers("X-Requested-With: XMLHttpRequest")
    suspend fun csrf(): CsrfResponse

    @FormUrlEncoded
    @POST("captcha/hcaptcha/create.json")
    @Headers("X-Requested-With: XMLHttpRequest")
    suspend fun verifyCaptcha(
        @Header("X-CSRF-Token") csrf: String,
        @Field("token") token: String,
    ): CaptchaResponse

    @FormUrlEncoded
    @POST(PasswordSessionPath)
    @Headers("X-Requested-With: XMLHttpRequest")
    suspend fun signInWithPassword(
        @Header("X-CSRF-Token") csrf: String,
        @Field("login") login: String,
        @Field("password") password: String,
        @Field("second_factor_token") code: String?,
        @Field("second_factor_method") method: Int?,
    ): Response<PasswordResponse>

    @POST("session/otp/{otp}")
    @Headers("X-Requested-With: XMLHttpRequest")
    suspend fun signInWithOtp(@Path("otp") otp: String, @Header("X-CSRF-Token") csrf: String): Response<Unit>
}

private val forumOrigin = "https://linux.do/".toHttpUrl()

private fun Cookie.isPersistentLogin() = name == "_t" && value.isNotBlank() && domain == forumOrigin.host &&
    secure && persistent && expiresAt > System.currentTimeMillis() && matches(forumOrigin)

// One native jar per authorization, independent of the browser.
internal class ForumCookies(initial: Cookie? = null) : CookieJar {
    private val entries = mutableListOf<Cookie>().apply { if (initial != null) add(initial) }
    private val persistent = MutableStateFlow(initial)
    val login = persistent.asStateFlow()

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val now = System.currentTimeMillis()
        for (cookie in cookies) {
            entries.removeAll { it.name == cookie.name && it.domain == cookie.domain && it.path == cookie.path }
            if (cookie.expiresAt > now) entries.add(cookie)
        }
        persistent.value = entries.singleOrNull { it.isPersistentLogin() }
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        return entries.filter { it.expiresAt > now && it.matches(url) }
    }
}

private class LoginSession(transport: OkHttpClient, private val cookies: ForumCookies = ForumCookies()) {
    private val client = transport.newBuilder().cookieJar(cookies).build()
    val api = forumRetrofit(client).create(SessionApi::class.java)

    suspend fun csrfToken(): String {
        val token = api.csrf().csrf
        if (token.isEmpty() || token.any { it !in '!'..'~' }) throw SerializationException("Invalid sign-in token")
        return token
    }

    fun repository() = ForumRepository(cookies = cookies, writes = {
        // Sign-in rotates the session and its CSRF token.
        val csrf = csrfToken()
        val writer = client.newBuilder().addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("X-Requested-With", "XMLHttpRequest")
                .header("X-CSRF-Token", csrf)
                .build()
            chain.proceed(request)
        }.build()
        forumRetrofit(writer).create(ForumWriteApi::class.java)
    }) { createForumApi(client) }
}

internal fun restoreLoginCookie(value: String, transport: OkHttpClient = forumHttpClient()): ForumRepository? {
    val cookie = Cookie.parse(forumOrigin, value)?.takeIf { it.isPersistentLogin() } ?: return null
    return LoginSession(transport, ForumCookies(cookie)).repository()
}

internal class PasswordLogin(
    val login: String,
    val password: String,
    val captcha: String,
    val requestCode: suspend (retry: Boolean) -> String,
)

internal suspend fun passwordSession(
    attempt: PasswordLogin,
    transport: OkHttpClient = forumHttpClient(),
): ForumResult<ForumRepository> = request {
    val session = LoginSession(transport)
    var csrf = session.csrfToken()
    val captcha = session.api.verifyCaptcha(csrf, attempt.captcha)
    if (captcha.success?.contentOrNull != "OK") throw ForumHttpException(ForumFailure.VerificationRequired, 200, null)

    // Captcha verification can rotate the server session and its CSRF token.
    // Do not submit the password with the token used for the captcha request.
    csrf = session.csrfToken()

    var code: String? = null
    while (session.api.signInWithPassword(csrf, attempt.login, attempt.password, code, code?.let { 1 }).needsCode()) {
        code = attempt.requestCode(code != null)
        csrf = session.csrfToken()
    }
    session.repository()
}

private fun Response<PasswordResponse>.needsCode(): Boolean {
    val response = body() ?: errorBody()?.use {
        // Discourse can return ["BAD CSRF"] instead of a session error object.
        when (val body = forumJson.parseToJsonElement(it.string())) {
            is JsonArray -> PasswordResponse(errors = forumJson.decodeFromJsonElement(body))
            else -> forumJson.decodeFromJsonElement<PasswordResponse>(body)
        }
    } ?: throw SerializationException("Missing sign-in response")
    val reason = response.reason ?: response.errorType
    if (isSuccessful && response.error == null && reason == null && response.errors.isEmpty()) {
        if (response.user == null) throw SerializationException("Missing signed-in user")
        return false
    }

    if (code() == 429) throw ForumHttpException(ForumFailure.RateLimited, code(), headers()["Retry-After"])
    if (response.totpEnabled != false && reason in listOf("second_factor", "invalid_second_factor", "invalid_second_factor_method")) {
        return true
    }
    val message = response.error?.takeIf { it.isNotBlank() && it != reason }
        ?: response.errors.firstOrNull { it.isNotBlank() }
    val failure = when (reason) {
        "second_factor", "invalid_second_factor", "invalid_second_factor_method", "not_enabled_second_factor_method",
        "security_key", "invalid_security_key", "hcaptcha", "captcha" -> ForumFailure.VerificationRequired
        "not_activated" -> ForumFailure.AccountNotActivated
        "not_approved" -> ForumFailure.AccountNotApproved
        "expired" -> ForumFailure.PasswordExpired
        "suspended" -> ForumFailure.AccountSuspended
        "invalid_credentials" -> ForumFailure.InvalidCredentials
        "incorrect_password", "invalid_password" -> ForumFailure.IncorrectPassword
        else -> when {
            code() == 403 && (reason == "invalid_access" || message == "BAD CSRF" || message == null) ->
                ForumFailure.VerificationRequired
            code() == 404 -> ForumFailure.NotFound
            else -> ForumFailure.LoginRejected
        }
    }
    val detail = message?.let { documentBody(it).text().ifBlank { null } }
    throw ForumHttpException(failure, code(), headers()["Retry-After"], detail)
}

internal class BrowserAuthorization(private val authorization: AuthorizationRequest) {
    val entry = authorization.entry
    private val deadline = TimeSource.Monotonic.markNow() + browserLoginTimeout
    private val grant = CompletableDeferred<BrowserGrant>()

    val remaining get() = -deadline.elapsedNow()

    suspend fun awaitGrant() = grant.await()

    suspend fun accept(uri: Uri): Boolean {
        if (grant.isCompleted || deadline.hasPassedNow() || uri.fragment != null) return false
        val target = uri.toString().substringBefore('?')
        if (target != AUTH_REDIRECT && target != "$AUTH_REDIRECT/") return false
        val payload = uri.getQueryParameters("payload").singleOrNull() ?: return false
        val password = uri.getQueryParameters("oneTimePassword").singleOrNull() ?: return false

        // Validate the callback before consuming the request.
        val result = request { BrowserGrant(authorization.readPassword(payload, password)) }
        return result is ForumResult.Success && !deadline.hasPassedNow() && grant.complete(result.value)
    }
}

internal class BrowserGrant(private val otp: String) {
    private var repository: ForumRepository? = null
    val canRetryAccount get() = repository != null

    suspend fun openSession(transport: OkHttpClient = forumHttpClient()): ForumResult<ForumRepository> {
        // Retry the account lookup, never the OTP.
        repository?.let { return ForumResult.Success(it) }
        val result = request {
            val session = LoginSession(transport)
            val response = session.api.signInWithOtp(otp, session.csrfToken())
            if (response.code() != 302) throw SerializationException("Sign-in was not confirmed")
            session.repository()
        }
        if (result is ForumResult.Success) repository = result.value
        return result
    }
}
