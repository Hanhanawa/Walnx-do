package com.hanhanawa.walnxdo.model

object ChatNotifyLevel {
    const val All = "all"
    const val Mentions = "mentions"
    const val Muted = "muted"
}

object NotificationLevel {
    const val None = "none"
    const val Following = "following"
    const val Tracking = "tracking"
    const val Watching = "watching"
    const val Muted = "muted"
}

object PollResultVisibility {
    const val Always = "always"
    const val AfterVote = "after_vote"
    const val AfterClose = "after_close"
}

object ComposerDefaults {
    const val TopicTypeNormal = "normal"
    const val TopicTypeDiscussion = "discussion"
    const val TopicTypeQuestion = "question"
    const val TopicTypeShare = "share"
    const val TemplateNone = "none"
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
)
