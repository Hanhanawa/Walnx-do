package com.hanhanawa.walnxdo.data.forum

import android.content.Context
import android.net.Uri
import com.hanhanawa.walnxdo.model.ComposerDefaults
import com.hanhanawa.walnxdo.model.PollResultVisibility
import com.hanhanawa.walnxdo.model.TopicPost
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import retrofit2.Response

internal fun <T : Any> Response<T>.requiredBody(): T = body() ?: throw SerializationException("Missing response body")

// Only files returned by a system picker may be uploaded. Markdown alone is not a read grant.
class PickedAttachment(context: Context, private val uri: Uri, val name: String) {
    private val resolver = context.applicationContext.contentResolver
    val address = uri.toString()

    internal suspend fun upload(api: ForumWriteApi, kind: String): UploadedFile {
        if (uri.scheme != "content") throw SerializationException("Unsupported attachment")
        val mimeType = try {
            resolver.getType(uri)?.toMediaTypeOrNull()
        } catch (error: SecurityException) {
            throw IOException("Attachment permission expired", error)
        }
        val body = object : RequestBody() {
            override fun contentType() = mimeType

            override fun writeTo(sink: BufferedSink) {
                try {
                    val stream = resolver.openInputStream(uri) ?: throw IOException("Attachment unavailable")
                    stream.source().use { sink.writeAll(it) }
                } catch (error: SecurityException) {
                    throw IOException("Attachment permission expired", error)
                }
            }
        }
        return api.upload(
            MultipartBody.Part.createFormData("upload_type", kind),
            MultipartBody.Part.createFormData("synchronous", "true"),
            MultipartBody.Part.createFormData("file", name, body),
        ).requiredBody()
    }
}

private val codeSpanPattern = Regex("""```[\s\S]*?```|`[^`\n]+`""")
private val localAttachmentLink = Regex("""!?\[[^\]]*]\(\s*(?:content|file)://""", RegexOption.IGNORE_CASE)

internal suspend fun ForumWriteApi.prepareBody(raw: String, files: List<PickedAttachment>): String {
    var text = raw
    for (file in files.distinctBy { it.address }) {
        if ("(${file.address})" !in text) continue
        val uploaded = file.upload(this, "composer")
        text = text.replace("(${file.address})", "(${uploaded.shortUrl})")
    }
    if (localAttachmentLink.containsMatchIn(codeSpanPattern.replace(text, ""))) {
        throw SerializationException("Unresolved local attachment")
    }
    return text
}

internal fun forumPoll(
    body: String,
    question: String,
    options: List<String>,
    type: String,
    visibility: String,
    deadline: String,
) = buildString {
    val polls = Regex("""(?im)^\s*\[poll(?:\s[^\]]*)?]""").findAll(body).count()
    append("[poll")
    if (polls > 0) {
        var number = polls + 1
        while (body.contains("name=poll$number", ignoreCase = true)) number++
        append(" name=poll$number")
    }
    append(" type=$type")
    if (type == "number") append(" min=1 max=5 step=1")
    append(" results=").append(when (visibility) {
        PollResultVisibility.AfterVote -> "on_vote"
        PollResultVisibility.AfterClose -> "on_close"
        else -> "always"
    })
    if (deadline != ComposerDefaults.PollDeadlineNever) {
        val duration = if (deadline == ComposerDefaults.PollDeadlineSevenDays) 7.days else 30.days
        append(" close=").append(Clock.System.now() + duration)
    }
    appendLine("]")
    if (question.isNotBlank()) appendLine("# ${question.trim()}")
    if (type != "number") options.forEach { appendLine("* $it") }
    append("[/poll]")
}

private fun JsonObject.published(): JsonObject? {
    if (this["action"] == JsonPrimitive("enqueued")) return null
    return this["post"] as? JsonObject ?: this
}

internal fun Response<JsonObject>.publishedTopicId(): Long? {
    val post = requiredBody().published() ?: return null
    return (post["topic_id"] as? JsonPrimitive)?.longOrNull?.takeIf { it > 0 }
        ?: throw SerializationException("Missing topic ID")
}

internal fun Response<JsonObject>.publishedReply(topicId: Long): TopicPost? {
    val post = requiredBody().published() ?: return null
    val dto = forumJson.decodeFromJsonElement<PostDto>(post)
    if (dto.topicId != topicId) throw SerializationException("Wrong reply topic")
    return listOf(dto).toPosts(topicId).getValue(dto.id)
}

internal suspend fun ForumWriteApi.openChat(names: List<String>, accountId: Long) = directChannel(
    buildJsonObject {
        putJsonArray("target_usernames") { names.forEach { add(JsonPrimitive(it)) } }
        if (names.size == 1) put("upsert", true)
    },
).requiredBody().channel.conversation(SimpleDateFormat("HH:mm", Locale.ROOT), accountId, 0)

internal suspend fun ForumWriteApi.sendChat(
    id: Long,
    text: String,
    quote: Long?,
    edit: Long?,
    file: PickedAttachment?,
    thread: Long? = null,
): Long {
    val upload = file?.upload(this, "chat-composer")
    val data = buildJsonObject {
        put("message", text)
        if (edit == null && thread != null) put("thread_id", thread)
        if (quote != null) put("in_reply_to_id", quote)
        if (upload != null) putJsonArray("upload_ids") { add(JsonPrimitive(upload.id)) }
    }
    if (edit == null) return send(id, data).requiredBody().messageId
    editMessage(id, edit, data)
    return edit
}
