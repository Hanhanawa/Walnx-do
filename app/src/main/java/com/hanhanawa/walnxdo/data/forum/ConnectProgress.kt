package com.hanhanawa.walnxdo.data.forum

internal enum class ConnectField(val restriction: Boolean = false) {
    Days,
    Replied,
    Topics,
    Posts,
    Given,
    Received,
    ReceivedDays,
    ReceivedUsers,
    Flagged(true),
    Flaggers(true),
    Silenced(true),
    Suspended(true),
    Quota(true),
    Veto(true),
    Minutes,
    Replies,
}

internal data class ConnectRow(val field: ConnectField, val current: Int?, val target: Int?, val met: Boolean? = null) {
    val progress: Float?
        get() {
            if (this.field.restriction || current == null || target == null || target <= 0) return null
            return (current.toFloat() / target).coerceIn(0f, 1f)
        }
}

internal data class ConnectCard(
    val level: Int,
    val days: Int?,
    val met: Boolean?,
    val rows: List<ConnectRow>,
) {
    val empty get() = rows.isEmpty()
}

// These are all-time reference values, not the site's review-period requirements.
internal fun activityRequirements(level: Int, stats: SummaryDto?): List<ConnectRow> = when (level) {
    0 -> listOf(
        ConnectRow(ConnectField.Topics, stats?.topicsEntered, 5),
        ConnectRow(ConnectField.Posts, stats?.postsRead, 30),
        ConnectRow(ConnectField.Minutes, stats?.timeRead?.div(60), 10),
    )
    1 -> listOf(
        ConnectRow(ConnectField.Days, stats?.daysVisited, 15),
        ConnectRow(ConnectField.Given, stats?.likesGiven, 1),
        ConnectRow(ConnectField.Received, stats?.likesReceived, 1),
        ConnectRow(ConnectField.Replies, stats?.postCount, 3),
        ConnectRow(ConnectField.Topics, stats?.topicsEntered, 20),
        ConnectRow(ConnectField.Posts, stats?.postsRead, 100),
        ConnectRow(ConnectField.Minutes, stats?.timeRead?.div(60), 60),
    )
    2, 3, 4 -> listOf(
        ConnectRow(ConnectField.Days, stats?.daysVisited, 50),
        ConnectRow(ConnectField.Replies, stats?.postCount, 10),
        ConnectRow(ConnectField.Topics, stats?.topicsEntered, 500),
        ConnectRow(ConnectField.Posts, stats?.postsRead, 20000),
        ConnectRow(ConnectField.Given, stats?.likesGiven, 30),
        ConnectRow(ConnectField.Received, stats?.likesReceived, 20),
        ConnectRow(ConnectField.Flagged, null, 5),
        ConnectRow(ConnectField.Flaggers, null, 5),
        ConnectRow(ConnectField.Silenced, null, 0),
        ConnectRow(ConnectField.Suspended, null, 0),
    )
    else -> emptyList()
}
