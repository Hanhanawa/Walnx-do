package com.hanhanawa.walnxdo.data.forum

import com.hanhanawa.walnxdo.data.browser.CloudflareCookieStore
import com.hanhanawa.walnxdo.data.browser.mergeCookieHeader
import com.hanhanawa.walnxdo.data.login.ForumCookies
import com.hanhanawa.walnxdo.data.login.LoginSite
import java.util.concurrent.TimeUnit
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Url

private val dashboard = "https://connect.linux.do/".toHttpUrl()

internal interface ConnectApi {
    @GET
    @Headers("Accept: text/html")
    suspend fun document(@Url url: HttpUrl): Response<ResponseBody>
}

// SSO can return to the forum. Never share domain cookies between the two origins.
internal class ConnectCookies(private val forum: CookieJar?) : CookieJar {
    private val connect = ForumCookies()

    private fun jar(url: HttpUrl) = when (url.host) {
        dashboard.host -> connect
        "linux.do" -> forum ?: CookieJar.NO_COOKIES
        else -> CookieJar.NO_COOKIES
    }

    override fun loadForRequest(url: HttpUrl) = jar(url).loadForRequest(url)

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) = jar(url).saveFromResponse(url, cookies)
}

internal fun createConnectApi(forum: ForumCookies?): ConnectApi {
    val client = OkHttpClient.Builder()
        .cookieJar(ConnectCookies(forum))
        .callTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .retryOnConnectionFailure(false)
        .addNetworkInterceptor { chain ->
            val request = chain.request()
            if (request.url.host != "linux.do" && request.url.host != dashboard.host) {
                return@addNetworkInterceptor chain.proceed(request)
            }
            val builder = request.newBuilder()
            CloudflareCookieStore.userAgent()?.let { builder.header("User-Agent", it) }
            mergeCookieHeader(request.header("Cookie"), CloudflareCookieStore.value())?.let {
                builder.header("Cookie", it)
            }
            chain.proceed(builder.build())
        }
        .build()
    return Retrofit.Builder().baseUrl(dashboard).client(client).build().create(ConnectApi::class.java)
}

internal suspend fun ConnectApi.progress(level: Int): ConnectCard {
    var url = dashboard
    var redirects = 0
    while (true) {
        val response = document(url)
        val status = response.code()
        val headers = response.headers()
        response.errorBody()?.close()
        fun fail(reason: ForumFailure): Nothing = throw ForumHttpException(reason, status, headers["Retry-After"])
        if (LoginSite.hasChallengeHeader(headers.toMap())) {
            response.body()?.close()
            fail(ForumFailure.VerificationRequired)
        }
        if (response.raw().isRedirect) {
            val next = headers["Location"]?.let(url::resolve) ?: fail(ForumFailure.UnexpectedContent)
            if (!next.isHttps || next.port != 443 || next.username.isNotEmpty() || next.password.isNotEmpty() ||
                next.host != dashboard.host && next.host != "linux.do"
            ) fail(ForumFailure.Forbidden)
            if (next.encodedPath.trimEnd('/') == "/challenge") fail(ForumFailure.VerificationRequired)
            if (next.encodedPath.trimEnd('/') == "/login" && next.host == "linux.do") fail(ForumFailure.SignInRequired)
            if (++redirects > 5) fail(ForumFailure.SignInRequired)
            url = next
            continue
        }
        when (status) {
            401 -> fail(ForumFailure.SignInRequired)
            403 -> fail(ForumFailure.Forbidden)
            429 -> fail(ForumFailure.RateLimited)
        }
        if (!response.isSuccessful) fail(ForumFailure.HttpError)
        return response.body()?.use { body ->
            if (url != dashboard) fail(ForumFailure.SignInRequired)
            if (status != 200 || body.contentType()?.subtype != "html") fail(ForumFailure.UnexpectedContent)
            parseConnectCard(body.string(), level)
        } ?: fail(ForumFailure.UnexpectedContent)
    }
}
