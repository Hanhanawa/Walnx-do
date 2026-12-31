package com.hanhanawa.walnxdo.model

object ChatNotifyLevel {
    const val All = "all"
    const val Mentions = "mentions"
    const val Muted = "muted"
}

enum class NotificationLevel(val code: Int) {
    Normal(1),
    Tracking(2),
    Watching(3),
    Muted(0),
}

object PollResultVisibility {
    const val Always = "always"
    const val AfterVote = "after_vote"
    const val AfterClose = "after_close"
}

internal data class ComposerLimits(
    val maxTags: Int? = null,
    val maxPollOptions: Int? = null,
    val pollEnabled: Boolean? = null,
    val postVotingEnabled: Boolean? = null,
)

object ComposerDefaults {
    const val PollDeadlineSevenDays = "7d"
    const val PollDeadlineThirtyDays = "30d"
    const val PollDeadlineNever = "never"
}

data class LocalTopicRevision(
    val id: String,
    val label: String,
    val time: String,
    val author: String,
    val body: String,
    val avatarTemplate: String? = null,
)
