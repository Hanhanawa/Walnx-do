package com.hanhanawa.walnxdo.data

import android.content.ContentResolver
import android.net.Uri
import com.hanhanawa.walnxdo.model.TopicDetail
import com.hanhanawa.walnxdo.model.plainText
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import org.jsoup.Jsoup
import org.jsoup.safety.Safelist

internal enum class TopicExport(val extension: String, val mime: String) {
    Markdown("md", "text/markdown"),
    Text("txt", "text/plain"),
    Json("json", "application/json"),
}

internal fun TopicDetail.exportContent(format: TopicExport): String {
    if (format == TopicExport.Json) return buildJsonObject {
        put("id", id)
        put("title", title)
        put("reply_count", replyCount)
        putJsonArray("posts") {
            for (post in posts) add(buildJsonObject {
                put("id", post.id)
                put("floor", post.floor)
                put("author", post.author)
                post.parentId?.let { put("parent_id", it) }
                post.replyToFloor?.let { put("reply_to_floor", it) }
                put("format", post.format.name)
                put("content", post.content)
            })
        }
    }.toString()
    val markdown = format == TopicExport.Markdown
    return buildString {
        if (markdown) append("# ")
        appendLine(title)
        appendLine(TopicLink(id).url)
        for (post in posts) {
            appendLine()
            if (markdown) append("## ")
            appendLine("#${post.floor} · ${post.author}")
            appendLine()
            // Discourse delivers cooked HTML, which Markdown supports as a block.
            appendLine(when {
                !markdown -> post.plainText()
                post.cooked != null -> Jsoup.clean(post.cooked, "https://linux.do/", Safelist.relaxed())
                else -> post.markdown
            })
        }
    }
}

internal suspend fun ContentResolver.exportTopic(uri: Uri, detail: TopicDetail, format: TopicExport): Boolean =
    withContext(Dispatchers.IO) {
        try {
            val output = openOutputStream(uri, "wt") ?: return@withContext false
            output.bufferedWriter().use { it.write(detail.exportContent(format)) }
            true
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
