package com.hanhanawa.walnxdo.model

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import com.hanhanawa.walnxdo.ui.state.LocalDraft
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

object LocalProfileData {
    data class GroupInfo(
        val name: String,
        val role: String,
        val description: String,
        val memberCount: Int,
        val permissions: List<Pair<String, String>> = emptyList(),
        val members: List<ForumUser> = emptyList(),
    )

    data class PendingEntry(
        val draft: LocalDraft,
        val submittedAt: Long = System.currentTimeMillis(),
    )

    data class TrustRequirement(val label: String, val progress: Float, val detail: String)

    val groups = mutableStateListOf<GroupInfo>()
    val trustRequirements = mutableStateListOf<TrustRequirement>()
    val badges = mutableStateMapOf<String, List<Pair<String, String>>>()
    val votedTopicIds = mutableStateMapOf<String, Set<Long>>()
    val pinnedTopics = mutableStateMapOf<String, List<Long>>()
    val featuredTopics = mutableStateMapOf<String, List<Long>>()
    val pending = mutableStateListOf<PendingEntry>()

    fun submitTopic(draft: LocalDraft) {
        val index = pending.indexOfFirst { it.draft.key == draft.key }
        val entry = PendingEntry(draft)
        if (index >= 0) {
            pending[index] = entry
            return
        }
        pending.add(0, entry)
        LocalForumStore.drafts.removeAll { it.key == draft.key }
    }

    fun withdrawForEdit(entry: PendingEntry): String {
        LocalForumStore.saveDraft(entry.draft)
        pending.remove(entry)
        return entry.draft.key
    }
}
