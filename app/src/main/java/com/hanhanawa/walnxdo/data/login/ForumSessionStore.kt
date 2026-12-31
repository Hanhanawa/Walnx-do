package com.hanhanawa.walnxdo.data.login

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import androidx.core.util.writeBytes
import com.hanhanawa.walnxdo.data.forum.ForumRepository
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.Cookie

private const val SessionAlias = "walnxdo.forum.session"
private const val IvBytes = 12
private const val SessionCipher = "AES/GCM/NoPadding"

private fun sessionKey(): SecretKey {
    val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    val existing = store.getKey(SessionAlias, null)
    if (existing is SecretKey) return existing
    val spec = KeyGenParameterSpec.Builder(SessionAlias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
        init(spec)
    }.generateKey()
}

@Serializable
private class SavedLogin(val accountId: Long, val apiKey: String? = null, val cookie: String? = null)

internal class RestoredLogin(val accountId: Long, val client: ForumRepository)

internal class ForumSessionStore(
    context: Context,
    private val key: () -> SecretKey = ::sessionKey,
) {
    companion object {
        // Serialize writes and logout across successive ViewModels.
        private val disk = Dispatchers.IO.limitedParallelism(1)
        private val writes = CoroutineScope(disk)
    }

    private val file by lazy { AtomicFile(File(context.noBackupFilesDir, "forum.session")) }

    suspend fun restore(repository: (String?) -> ForumRepository): RestoredLogin? = withContext(disk) {
        val saved = try {
            val bytes = file.readFully()
            if (bytes.size <= IvBytes) throw SerializationException("Incomplete session")
            val cipher = Cipher.getInstance(SessionCipher)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, IvBytes))
            val data = cipher.doFinal(bytes, IvBytes, bytes.size - IvBytes)
            Json.decodeFromString<SavedLogin>(data.decodeToString())
        } catch (_: GeneralSecurityException) {
            null
        } catch (_: SerializationException) {
            null
        } catch (_: IOException) {
            return@withContext null
        } catch (_: ProviderException) {
            return@withContext null
        }
        val client = when {
            saved == null || saved.accountId <= 0 -> null
            saved.cookie != null && saved.apiKey == null -> restoreLoginCookie(saved.cookie)
            saved.apiKey != null && saved.cookie == null -> repository(saved.apiKey)
            else -> null
        }
        if (saved != null && client != null) return@withContext RestoredLogin(saved.accountId, client)
        file.delete()
        null
    }

    fun bind(scope: CoroutineScope, accountId: Long, client: ForumRepository, apiKey: String?): Job? {
        if (apiKey != null) return writes.launch { write(SavedLogin(accountId, apiKey = apiKey)) }
        // A restored API key already has a record on disk.
        val login = client.cookies?.login ?: return null
        val first = login.value
        val initial = saveCookie(accountId, first)
        scope.launch {
            var saved = first
            login.collect { cookie ->
                if (saved != cookie) saveCookie(accountId, cookie)
                saved = cookie
            }
        }
        return initial
    }

    private fun saveCookie(accountId: Long, cookie: Cookie?) = writes.launch {
        if (cookie == null) {
            file.delete()
            return@launch
        }
        write(SavedLogin(accountId, cookie = cookie.toString()))
    }

    private fun write(login: SavedLogin) {
        try {
            val cipher = Cipher.getInstance(SessionCipher)
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val ciphertext = cipher.doFinal(Json.encodeToString(login).encodeToByteArray())
            file.writeBytes(cipher.iv + ciphertext)
        } catch (_: GeneralSecurityException) {
            file.delete()
        } catch (_: IOException) {
            file.delete()
        } catch (_: ProviderException) {
            file.delete()
        }
    }

    fun clear() = writes.launch { file.delete() }
}
