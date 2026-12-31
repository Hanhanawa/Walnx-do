package com.hanhanawa.walnxdo.data.login

import com.hanhanawa.walnxdo.data.forum.forumJson
import java.security.GeneralSecurityException
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.util.UUID
import javax.crypto.Cipher
import kotlin.io.encoding.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import okhttp3.HttpUrl.Companion.toHttpUrl

@Serializable
private class AuthorizationPayload(val key: String, val nonce: String)

internal class AuthorizationRequest private constructor(
    val entry: String,
    private val nonce: String,
    private val privateKey: PrivateKey,
) {
    companion object {
        suspend fun create(applicationName: String, deviceId: String) = withContext(Dispatchers.Default) {
            val keys = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
            val pem = Base64.encode(keys.public.encoded).chunked(64).joinToString("\n")
            val nonce = UUID.randomUUID().toString()
            val url = "https://linux.do/user-api-key/new".toHttpUrl().newBuilder()
                .addQueryParameter("application_name", applicationName)
                .addQueryParameter("client_id", "$deviceId-web")
                .addQueryParameter("scopes", "one_time_password")
                .addQueryParameter("nonce", nonce)
                .addQueryParameter("padding", "oaep")
                .addQueryParameter("public_key", "-----BEGIN PUBLIC KEY-----\n$pem\n-----END PUBLIC KEY-----")
                .addQueryParameter("expires_in_seconds", browserLoginTimeout.inWholeSeconds.toString())
                .addQueryParameter("auth_redirect", AUTH_REDIRECT)
                .build()
            AuthorizationRequest(url.toString(), nonce, keys.private)
        }
    }

    fun readPassword(payload: String, password: String): String {
        val credential = forumJson.decodeFromString<AuthorizationPayload>(decrypt(payload))
        if (credential.nonce != nonce) throw SerializationException("Authorization nonce mismatch")
        val otp = decrypt(password)
        if (!otp.matches(Regex("[0-9a-f]{32}"))) throw SerializationException("Invalid one-time password")
        return otp
    }

    private fun decrypt(encoded: String): String {
        val bytes = try {
            Base64.decode(encoded.replace("\n", "").replace("\r", ""))
        } catch (_: IllegalArgumentException) {
            throw SerializationException("Invalid authorization payload")
        }
        try {
            // Discourse uses OpenSSL's default OAEP parameters.
            val cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-1AndMGF1Padding")
            cipher.init(Cipher.DECRYPT_MODE, privateKey)
            return cipher.doFinal(bytes).decodeToString()
        } catch (_: GeneralSecurityException) {
            throw SerializationException("Cannot decrypt authorization payload")
        }
    }
}
