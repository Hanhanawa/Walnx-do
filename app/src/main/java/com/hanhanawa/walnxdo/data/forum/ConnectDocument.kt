package com.hanhanawa.walnxdo.data.forum

import org.jsoup.Jsoup
import org.jsoup.nodes.Element

private const val metrics = ".tl3-ring,.tl3-bar-item,.tl3-quota-card,.tl3-veto-item"
private val currentLevel = Regex(
    """(?:当前|當前|目前|current)\s*(?:信任等级|信任等級|trust level|level|TL)\s*[:：]?\s*(?:TL)?(\d+)|(?:当前|當前|目前)\s*(\d+)\s*[级級]|(\d+)\s*[级級]用[户戶]""",
    RegexOption.IGNORE_CASE,
)
private val trustTitle = Regex("""信任[级級等][别別级級]\s*3|trust level\s*3|TL3""", RegexOption.IGNORE_CASE)
private val period = Regex("""(\d+)\s*(?:天|days?\b)|(?:近|过去|過去)\s*(\d+)\s*日""", RegexOption.IGNORE_CASE)
private val limit = Regex("""(?:必须为|必須為|上限|不超[过過]|≤|must be|at most)\s*[:：]?\s*(\d+)""", RegexOption.IGNORE_CASE)
private val count = Regex("""(\d+|\d{1,3}(?:[,，\s]\d{3})+)(?:\.0+)?\s*(?:天|日|個|个|次|人|篇|days?)?""", RegexOption.IGNORE_CASE)
private val separator = Regex("""[/／]|\bof\b""", RegexOption.IGNORE_CASE)
private val variable = Regex("""(?:^|;)\s*--(val|max)\s*:\s*([^;]+)""")
private val whitespace = Regex("""\s+""")

private fun String.number() = count.matchEntire(trim())?.groupValues?.get(1)?.filter(Char::isDigit)?.toIntOrNull()
private fun Element.label(selector: String) = selectFirst(selector)?.text().orEmpty().lowercase().replace(whitespace, "")
private fun String.containsAny(vararg keys: String) = keys.any { contains(it) }

private fun metric(label: String): ConnectField? {
    val received = label.containsAny("获赞", "獲讚", "获得赞", "獲得讚", "获得点赞", "獲得點讚", "收到", "likesreceived")
    return when {
        label.containsAny("访问天数", "訪問天數", "造訪天數", "daysvisited") -> ConnectField.Days
        label.containsAny("回复话题", "回复主题", "回覆話題", "回覆主題", "topicsreplied") -> ConnectField.Replied
        label.containsAny("浏览话题", "浏览主题", "瀏覽話題", "瀏覽主題", "topicsviewed") -> ConnectField.Topics
        label.containsAny("浏览帖子", "已读帖子", "阅读帖子", "瀏覽帖", "已讀帖", "閱讀帖", "貼文", "postsread") -> ConnectField.Posts
        "likeddays" in label || received && label.containsAny("天数", "天數", "days") -> ConnectField.ReceivedDays
        "likedusers" in label || received && label.containsAny("用户", "用戶", "人数", "人數", "users") -> ConnectField.ReceivedUsers
        received -> ConnectField.Received
        label.containsAny("点赞", "點讚", "送出", "送赞", "送讚", "likesgiven") -> ConnectField.Given
        else -> null
    }
}

private fun Element.readMetric(): ConnectRow? {
    val ring = hasClass("tl3-ring")
    val field = metric(label(if (ring) ".tl3-ring-label" else ".tl3-bar-label")) ?: return null
    val fill = selectFirst(if (ring) ".tl3-ring-circle" else ".tl3-bar-fill")
    val css = variable.findAll(fill?.attr("style").orEmpty()).associate { it.groupValues[1] to it.groupValues[2].number() }
    val values = selectFirst(".tl3-bar-nums")?.text()?.split(separator)
    val current = values?.firstOrNull()?.number() ?: css["val"]
    val target = css["max"] ?: values?.getOrNull(1)?.number()
    val met = when {
        fill?.hasClass("unmet") == true -> false
        fill?.hasClass("met") == true -> true
        else -> null
    }
    return ConnectRow(field, current, target, met)
}

private fun Element.readRestriction(): ConnectRow? {
    val quota = hasClass("tl3-quota-card")
    val unmet = hasClass("unmet")
    val face = when {
        quota -> this
        unmet -> selectFirst(".tl3-veto-back")
        else -> selectFirst(".tl3-veto-front")
    } ?: return null
    val label = face.label(if (quota) ".tl3-quota-label" else ".tl3-veto-label")
    val field = when {
        quota && label.containsAny("用户", "用戶", "人数", "人數", "users", "flaggers") -> ConnectField.Flaggers
        quota && label.containsAny("帖", "貼文", "posts") -> ConnectField.Flagged
        quota -> ConnectField.Quota
        label.containsAny("禁言", "噤声", "噤聲", "silenc", "muted") -> ConnectField.Silenced
        label.containsAny("封禁", "停权", "停權", "suspend", "banned") -> ConnectField.Suspended
        else -> ConnectField.Veto
    }
    val values = face.selectFirst(if (quota) ".tl3-quota-nums" else ".tl3-veto-value")?.text()?.split(separator)
    val slots = face.select(".tl3-slot").takeIf { it.isNotEmpty() }
    val current = values?.firstOrNull()?.number() ?: slots?.count { it.hasClass("used") }
    val target = values?.getOrNull(1)?.number() ?: slots?.size
        ?: face.selectFirst(".tl3-veto-desc")?.let { limit.find(it.text())?.groupValues?.get(1)?.toIntOrNull() }
    val met = when {
        unmet -> false
        hasClass("met") || !quota && label.isNotEmpty() -> true
        else -> null
    }
    if (current == null && target == null && met == null) return null
    return ConnectRow(field, current, target, met)
}

internal fun parseConnectCard(html: String, level: Int): ConnectCard? {
    val page = Jsoup.parse(html)
    if (page.selectFirst("form#challenge-form") != null) throw ForumHttpException(ForumFailure.VerificationRequired, 200, null)
    if (page.selectFirst("input[type=password],form#login-form") != null) throw ForumHttpException(ForumFailure.SignInRequired, 200, null)
    page.select("form, [hidden], [contenteditable], .hidden, template").remove()
    val card = page.select("div.card").singleOrNull { it.hasClass("empty-state") || it.selectFirst(metrics) != null } ?: return null
    val subtitle = card.selectFirst(".card-subtitle")?.text().orEmpty()
    val context = card.select(".badge, .card-subtitle, h2.card-title, p").text()
    val actual = currentLevel.find(context)?.groupValues?.drop(1)?.firstOrNull { it.isNotEmpty() }
    if (actual != null && actual.toIntOrNull() != level) return null
    val entries = card.select(metrics)
    if (card.hasClass("empty-state")) {
        if (entries.isNotEmpty() || actual == null && !trustTitle.containsMatchIn(context)) return null
        return ConnectCard(level, null, null, emptyList())
    }
    if (entries.size !in 1..32) return null
    val rows = entries.mapNotNull { entry ->
        when {
            entry.hasClass("tl3-quota-card") || entry.hasClass("tl3-veto-item") -> entry.readRestriction()
            else -> entry.readMetric()
        }
    }
    if (rows.none { it.current != null || it.target != null || it.met != null }) return null
    val days = period.find(subtitle)?.groupValues?.drop(1)?.firstNotNullOfOrNull { it.toIntOrNull() }
    val met = card.selectFirst(".status-met,.status-unmet")?.hasClass("status-met")
    return ConnectCard(level, days?.takeIf { it > 0 }, met, rows)
}
