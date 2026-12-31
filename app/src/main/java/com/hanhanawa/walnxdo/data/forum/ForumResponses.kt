package com.hanhanawa.walnxdo.data.forum

import com.hanhanawa.walnxdo.model.TagChoice
import com.hanhanawa.walnxdo.model.TopicTemplate
import com.hanhanawa.walnxdo.model.TopicType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

// The field is omitted on sparse user records. An explicit JSON null removes a previous flair.
private val MissingFlairUrl = JsonObject(emptyMap())
private val MissingUserStatus = JsonObject(emptyMap())

internal interface FlairFields {
    val flairUrl: JsonElement
    val flairName: String?
    val flairColor: String?
    val flairBackground: String?
}

@Serializable
internal data class SessionResponse(@SerialName("current_user") val currentUser: UserDto?)

@Serializable
internal data class UserDto(
    @SerialName("can_create_topic") val canCreateTopic: Boolean = false,
    @SerialName("can_create_poll") val canCreatePoll: Boolean = false,
    @SerialName("can_use_templates") val canUseTemplates: Boolean = false,
    val staff: Boolean = false,
    val id: Long,
    val username: String,
    @SerialName("ignored_users") val ignored: List<String> = emptyList(),
    val name: String? = null,
    val title: String? = null,
    @SerialName("trust_level") val trustLevel: Int? = null,
    @SerialName("featured_topic") val featuredTopic: JsonElement? = null,
    @SerialName("bio_cooked") val bio: String? = null,
    @SerialName("bio_excerpt") val bioExcerpt: String? = null,
    @SerialName("user_option") val options: Map<String, JsonElement>? = null,
    @SerialName("bio_raw") val bioRaw: String? = null,
    val location: String? = null,
    val website: String? = null,
    @SerialName("total_followers") val followers: Int? = null,
    @SerialName("total_following") val following: Int? = null,
    @SerialName("is_followed") val isFollowed: Boolean? = null,
    @SerialName("all_unread_notifications_count") val unread: Int? = null,
    val status: JsonElement = MissingUserStatus,
    @SerialName("avatar_template") val avatarTemplate: String? = null,
    @SerialName("flair_url") override val flairUrl: JsonElement = MissingFlairUrl,
    @SerialName("flair_name") override val flairName: String? = null,
    @SerialName("flair_color") override val flairColor: String? = null,
    @SerialName("flair_bg_color") override val flairBackground: String? = null,
) : FlairFields

@Serializable
internal data class SiteResponse(
    val archetypes: List<TopicType> = emptyList(),
    @SerialName("default_archetype") val defaultArchetype: String? = null,
    @SerialName("can_tag_topics") val canTagTopics: Boolean = false,
    val categories: List<CategoryDto>,
    @SerialName("post_action_types") val actions: List<FlagDto> = emptyList(),
    @SerialName("top_tags") val topTags: List<JsonElement> = emptyList(),
)

@Serializable
internal data class EmojiDto(
    val name: String,
    val url: String,
)

@Serializable
internal data class TemplatesResponse(val templates: List<TopicTemplate>)

@Serializable
internal data class TagSearchResponse(
    val results: List<TagChoice>,
    @SerialName("required_tag_group") val requiredGroup: RequiredTagGroup? = null,
    @SerialName("forbidden_message") val forbiddenMessage: String? = null,
)

@Serializable
internal data class RequiredTagGroup(@SerialName("remaining_count") val remaining: Int)

// A null setting means the plugin is available without a category default.
private val VotingUnavailable = JsonObject(emptyMap())

@Serializable
internal data class CategoryDto(
    val permission: Int? = null,
    @SerialName("read_restricted") val restricted: Boolean = false,
    @SerialName("topic_title_placeholder") val titlePlaceholder: String? = null,
    @SerialName("create_as_post_voting_default") val votingDefault: JsonElement = VotingUnavailable,
    @SerialName("only_post_voting_in_this_category") val votingOnly: Boolean? = null,
    val id: Long,
    val name: String,
    @SerialName("topic_count") val topicCount: Int,
    @SerialName("style_type") val styleType: String? = null,
    val icon: String? = null,
    @SerialName("post_count") val postCount: Int = 0,
    @SerialName("topic_template") val topicTemplate: String? = null,
    @SerialName("minimum_required_tags") val minimumRequiredTags: Int = 0,
)

@Serializable
internal data class LatestResponse(
    val users: List<UserDto> = emptyList(),
    @SerialName("topic_list") val topicList: TopicListDto,
)

@Serializable
internal data class TopicListDto(
    val topics: List<TopicSummaryDto>,
    @SerialName("more_topics_url") val moreTopicsUrl: String? = null,
)

@Serializable
internal data class TopicSummaryDto(
    val id: Long,
    val title: String,
    @SerialName("category_id") val categoryId: Long?,
    @SerialName("posts_count") val postsCount: Int,
    @SerialName("like_count") val likeCount: Int,
    val views: Int,
    val pinned: Boolean,
    val posters: List<PosterDto>,
    val excerpt: String? = null,
    val tags: List<JsonElement> = emptyList(),
    @SerialName("unread_posts") val unreadPosts: Int = 0,
    @SerialName("last_visited_at") val lastVisitedAt: String? = null,
)

@Serializable
internal data class PosterDto(
    @SerialName("user_id") val userId: Long? = null,
    val user: UserDto? = null,
)

@Serializable
internal data class TopicResponse(
    val id: Long,
    val title: String,
    @SerialName("category_id") val categoryId: Long?,
    @SerialName("posts_count") val postsCount: Int,
    @SerialName("like_count") val likeCount: Int,
    val views: Int,
    val pinned: Boolean,
    @SerialName("pending_posts") val pending: List<PendingDto> = emptyList(),
    @SerialName("last_read_post_number") val lastRead: Int? = null,
    val details: TopicDetailsDto,
    @SerialName("post_stream") val postStream: PostStreamDto,
    @SerialName("actions_summary") val actions: List<PostActionDto>? = null,
    @SerialName("highest_post_number") val highestPostNumber: Int = 0,
    val tags: List<JsonElement> = emptyList(),
    val closed: Boolean? = null,
    val archived: Boolean? = null,
    @SerialName("slow_mode_seconds") val slowModeSeconds: Int? = null,
    @SerialName("is_post_voting") val postVoting: Boolean = false,
    @SerialName("topic_timer") val timer: TopicTimerDto? = null,
    @SerialName("suggested_topics") val suggestedTopics: List<JsonElement>? = null,
    val users: List<UserDto>? = null,
    val archetype: String? = null,
)

@Serializable
internal data class TopicTimerDto(
    @SerialName("execute_at") val executeAt: String? = null,
    @SerialName("status_type") val type: String,
)

@Serializable
internal data class TopicDetailsDto(
    @SerialName("created_by") val createdBy: UserDto? = null,
    @SerialName("notification_level") val notificationLevel: Int? = null,
    @SerialName("can_create_post") val canReply: Boolean = false,
    @SerialName("can_edit") val canEdit: Boolean = false,
    @SerialName("can_delete") val canDelete: Boolean = false,
)

@Serializable
internal data class PostStreamDto(val posts: List<PostDto>, val stream: List<Long>)

@Serializable
internal data class PostsResponse(
    val id: Long,
    @SerialName("post_stream") val postStream: PostBatchDto,
)

@Serializable
internal data class PostBatchDto(val posts: List<PostDto>)

@Serializable
internal class RawPost(val id: Long, val raw: String)

@Serializable
internal data class PostDto(
    val id: Long,
    val version: Int = 1,
    @SerialName("can_view_edit_history") val canViewHistory: Boolean = false,
    @SerialName("post_number") val postNumber: Int,
    @SerialName("post_type") val postType: Int? = null,
    @SerialName("reply_to_post_number") val replyToPostNumber: Int? = null,
    val username: String,
    val name: String? = null,
    @SerialName("created_at") val createdAt: String,
    val cooked: String,
    @SerialName("topic_id") val topicId: Long? = null,
    @SerialName("user_title") val userTitle: String? = null,
    @SerialName("user_status") val userStatus: JsonElement = MissingUserStatus,
    val yours: Boolean? = null,
    val admin: Boolean? = null,
    val moderator: Boolean? = null,
    val staff: Boolean? = null,
    @SerialName("badges_granted") val badgesGranted: JsonElement? = null,
    @SerialName("actions_summary") val actions: List<PostActionDto> = emptyList(),
    @SerialName("accepted_answer") val acceptedAnswer: Boolean = false,
    @SerialName("public_version") val publicVersion: Int? = null,
    @SerialName("can_edit") val canEdit: Boolean = false,
    @SerialName("can_delete") val canDelete: Boolean = false,
    @SerialName("post_voting_vote_count") val votes: Int? = null,
    @SerialName("post_voting_user_voted_direction") val direction: String? = null,
    val polls: List<PollDto> = emptyList(),
    @SerialName("polls_votes") val pollVotes: Map<String, List<JsonElement>> = emptyMap(),
    @SerialName("link_counts") val links: List<PostLinkDto> = emptyList(),
    val boosts: List<PostBoostDto> = emptyList(),
    val reactions: List<PostReactionDto> = emptyList(),
    @SerialName("current_user_reaction") val myReaction: PostReactionDto? = null,
    @SerialName("avatar_template") val avatarTemplate: String? = null,
    @SerialName("user_id") val userId: Long? = null,
    @SerialName("flair_url") override val flairUrl: JsonElement = MissingFlairUrl,
    @SerialName("flair_name") override val flairName: String? = null,
    @SerialName("flair_color") override val flairColor: String? = null,
    @SerialName("flair_bg_color") override val flairBackground: String? = null,
) : FlairFields {
    val isSmallAction get() = postType == 3
}

@Serializable
internal class PollResponse(val poll: PollDto, val vote: List<JsonElement>? = null)

@Serializable
internal class PollDto(
    val name: String,
    val title: String? = null,
    val type: String = "regular",
    val status: String = "open",
    val results: String = "always",
    val min: Int? = null,
    val close: String? = null,
    val max: Int? = null,
    val options: List<PollOptionDto>,
)

@Serializable
internal class PollOptionDto(val id: String, val html: String, val votes: Int? = null)

@Serializable
internal data class PostLinkDto(
    val url: String,
    val title: String? = null,
    val reflection: Boolean = false,
    val clicks: Int = 0,
)

@Serializable
internal data class PostBoostDto(val id: Long, val user: UserDto? = null, val cooked: String)

@Serializable
internal data class ReactionUsersResponse(@SerialName("reaction_users") val reactions: List<PostReactionDto>)

@Serializable
internal data class PostReactionDto(val id: String, val count: Int = 0, val users: List<ReactionUserDto> = emptyList())

@Serializable
internal data class ReactionUserDto(val username: String)

@Serializable
internal data class PostActionDto(
    val id: Int,
    val count: Int = 0,
    @SerialName("can_act") val canAct: Boolean = false,
)

@Serializable
internal data class FlagDto(
    val id: Int,
    val name: String,
    @SerialName("name_key") val key: String,
    @SerialName("is_flag") val isFlag: Boolean = false,
    @SerialName("applies_to") val targets: List<String> = emptyList(),
    @SerialName("require_message") val requiresText: Boolean = false,
    val enabled: Boolean = true,
)

@Serializable
internal data class SearchResponse(
    val posts: List<SearchPostDto> = emptyList(),
    val topics: List<SearchTopicDto> = emptyList(),
    val users: List<UserDto> = emptyList(),
    @SerialName("grouped_search_result") val grouped: SearchGroupDto,
)

@Serializable
internal data class SearchGroupDto(
    @SerialName("more_full_page_results") val moreFullPageResults: Boolean? = null,
    @SerialName("more_posts") val morePosts: Boolean? = null,
    val error: String? = null,
)

@Serializable
internal data class SearchTopicDto(
    val id: Long,
    val title: String,
    @SerialName("category_id") val categoryId: Long? = null,
    @SerialName("posts_count") val postsCount: Int = 0,
    val views: Int = 0,
    @SerialName("like_count") val likeCount: Int? = null,
    val tags: List<JsonElement> = emptyList(),
    val excerpt: String? = null,
    val pinned: Boolean? = null,
    val visible: Boolean? = null,
    val deleted: Boolean? = null,
    val hidden: Boolean? = null,
    val posters: List<PosterDto>? = null,
) {
    val displayable get() = id > 0 && title.isNotBlank() && visible != false && deleted != true && hidden != true
}

@Serializable
internal data class SearchPostDto(
    val id: Long,
    @SerialName("topic_id") val topicId: Long,
    @SerialName("post_number") val floor: Int,
    val username: String,
    @SerialName("created_at") val createdAt: String,
    val blurb: String? = null,
    @SerialName("like_count") val likes: Int = 0,
    @SerialName("avatar_template") val avatarTemplate: String? = null,
    @SerialName("user_id") val userId: Long? = null,
    @SerialName("flair_url") override val flairUrl: JsonElement = MissingFlairUrl,
    @SerialName("flair_name") override val flairName: String? = null,
    @SerialName("flair_color") override val flairColor: String? = null,
    @SerialName("flair_bg_color") override val flairBackground: String? = null,
) : FlairFields

@Serializable
internal data class UserResponse(val user: UserDto)

@Serializable
internal data class SummaryResponse(
    @SerialName("user_summary") val summary: SummaryDto,
    val topics: List<SearchTopicDto> = emptyList(),
    val badges: List<BadgeDto> = emptyList(),
)

@Serializable
internal data class SummaryDto(
    @SerialName("days_visited") val daysVisited: Int? = null,
    @SerialName("likes_received") val likesReceived: Int? = null,
    @SerialName("topic_count") val topicCount: Int? = null,
    @SerialName("post_count") val postCount: Int? = null,
    @SerialName("likes_given") val likesGiven: Int? = null,
    @SerialName("topics_entered") val topicsEntered: Int? = null,
    @SerialName("posts_read_count") val postsRead: Int? = null,
    @SerialName("time_read") val timeRead: Int? = null,
    @SerialName("recent_time_read") val recentTimeRead: Int? = null,
    @SerialName("bookmark_count") val bookmarkCount: Int? = null,
    @SerialName("topic_ids") val topicIds: List<Long>? = null,
    @SerialName("most_replied_to_users") val mostRepliedTo: List<SummaryUserDto> = emptyList(),
    @SerialName("most_liked_by_users") val mostLikedBy: List<SummaryUserDto> = emptyList(),
    @SerialName("most_liked_users") val mostLiked: List<SummaryUserDto> = emptyList(),
    @SerialName("top_categories") val categories: List<CategoryDto> = emptyList(),
    val replies: List<SummaryReplyDto> = emptyList(),
    val links: List<SummaryLinkDto> = emptyList(),
    val badges: List<SummaryBadgeDto>? = null,
)

@Serializable
internal data class SummaryUserDto(
    val username: String,
    val count: Int,
    @SerialName("avatar_template") val avatarTemplate: String? = null,
    val id: Long? = null,
    @SerialName("flair_url") override val flairUrl: JsonElement = MissingFlairUrl,
    @SerialName("flair_name") override val flairName: String? = null,
    @SerialName("flair_color") override val flairColor: String? = null,
    @SerialName("flair_bg_color") override val flairBackground: String? = null,
) : FlairFields

@Serializable
internal class SummaryReplyDto(
    @SerialName("topic_id") val topicId: Long? = null,
    val topic: SearchTopicDto? = null,
    @SerialName("post_number") val floor: Int,
    @SerialName("like_count") val likes: Int? = null,
)

@Serializable
internal class SummaryLinkDto(
    @SerialName("topic_id") val topicId: Long? = null,
    val topic: SearchTopicDto? = null,
    @SerialName("post_number") val floor: Int,
    val url: String,
    val title: String? = null,
    val clicks: Int,
)

@Serializable
internal class SummaryBadgeDto(@SerialName("badge_id") val badgeId: Long)

@Serializable
internal data class ActionsResponse(@SerialName("user_actions") val actions: List<ActionDto>)

@Serializable
internal data class ActionDto(
    @SerialName("post_id") val postId: Long?,
    @SerialName("topic_id") val topicId: Long,
    @SerialName("post_number") val floor: Int?,
    @SerialName("created_at") val createdAt: String,
    val title: String,
    val username: String,
    val excerpt: String? = null,
    @SerialName("category_id") val categoryId: Long? = null,
    val deleted: Boolean? = null,
    val hidden: Boolean? = null,
    @SerialName("avatar_template") val avatarTemplate: String? = null,
    @SerialName("user_id") val userId: Long? = null,
    @SerialName("flair_url") override val flairUrl: JsonElement = MissingFlairUrl,
    @SerialName("flair_name") override val flairName: String? = null,
    @SerialName("flair_color") override val flairColor: String? = null,
    @SerialName("flair_bg_color") override val flairBackground: String? = null,
) : FlairFields

@Serializable
internal data class BoostsResponse(val boosts: List<InteractionDto>)

@Serializable
internal data class InteractionDto(
    val id: Long,
    @SerialName("post_id") val postId: Long? = null,
    @SerialName("created_at") val createdAt: String,
    val post: InteractionPostDto? = null,
    val reaction: ReactionDto? = null,
    val cooked: String? = null,
)

@Serializable
internal data class ReactionDto(@SerialName("reaction_value") val value: String)

@Serializable
internal data class InteractionPostDto(
    val id: Long? = null,
    @SerialName("topic_id") val topicId: Long,
    @SerialName("topic_title") val title: String,
    @SerialName("category_id") val categoryId: Long? = null,
    @SerialName("post_number") val floor: Int? = null,
    val url: String? = null,
    val excerpt: String? = null,
    val user: UserDto? = null,
    val username: String? = null,
    @SerialName("avatar_template") val avatarTemplate: String? = null,
    @SerialName("user_id") val userId: Long? = null,
    @SerialName("flair_url") override val flairUrl: JsonElement = MissingFlairUrl,
    @SerialName("flair_name") override val flairName: String? = null,
    @SerialName("flair_color") override val flairColor: String? = null,
    @SerialName("flair_bg_color") override val flairBackground: String? = null,
) : FlairFields

@Serializable
internal data class FollowingResponse(val posts: List<FollowingPostDto>, val extras: FollowingExtrasDto)

@Serializable
internal data class FollowingExtrasDto(@SerialName("has_more") val hasMore: Boolean)

@Serializable
internal data class FollowingPostDto(
    val id: Long,
    @SerialName("topic_id") val topicId: Long,
    @SerialName("post_number") val floor: Int,
    @SerialName("created_at") val createdAt: String,
    val topic: SearchTopicDto,
    val user: UserDto,
    val excerpt: String? = null,
)

@Serializable
internal data class BadgesResponse(val badges: List<BadgeDto>)

@Serializable
internal data class BadgeDto(
    val id: Long,
    val name: String,
    val description: String? = null,
    val icon: String? = null,
    val slug: String? = null,
)

@Serializable
internal data class GroupsResponse(
    val groups: List<GroupDto>,
    @SerialName("total_rows_groups") val total: Int,
    @SerialName("load_more_groups") val more: String? = null,
)

@Serializable
internal data class GroupDto(
    val name: String,
    @SerialName("user_count") val count: Int,
    @SerialName("bio_cooked") val bio: String? = null,
    @SerialName("bio_excerpt") val excerpt: String? = null,
    @SerialName("is_group_owner") val owner: Boolean = false,
    @SerialName("can_see_members") val canSeeMembers: Boolean = false,
)

@Serializable
internal data class MembersResponse(val members: List<UserDto>, val meta: MemberMetaDto)

@Serializable
internal data class MemberMetaDto(val offset: Int, val total: Int)

@Serializable
internal data class BookmarksResponse(
    @SerialName("user_bookmark_list") val list: BookmarkListDto? = null,
    val bookmarks: List<BookmarkDto>? = null,
)

@Serializable
internal data class BookmarkListDto(
    val bookmarks: List<BookmarkDto>,
    @SerialName("more_bookmarks_url") val more: String? = null,
)

@Serializable
internal data class BookmarkDto(
    val id: Long? = null,
    @SerialName("bookmarkable_type") val type: String,
    @SerialName("bookmarkable_id") val targetId: Long,
    @SerialName("topic_id") val topicId: Long? = null,
    @SerialName("linked_post_number") val floor: Int? = null,
    @SerialName("category_id") val categoryId: Long? = null,
    @SerialName("created_at") val createdAt: String,
    val user: UserDto? = null,
    val title: String? = null,
    val name: String? = null,
    val excerpt: String? = null,
    val hidden: Boolean? = null,
    val deleted: Boolean? = null,
)

@Serializable
internal data class DraftsResponse(val drafts: List<DraftDto>, @SerialName("has_more") val more: Boolean? = null)

@Serializable
internal data class DraftDto(
    @SerialName("category_id") val categoryId: Long? = null,
    @SerialName("draft_key") val key: String,
    val sequence: Int = 0,
    @SerialName("topic_id") val topicId: Long? = null,
    val data: JsonElement,
    val title: String? = null,
)

@Serializable
internal data class DraftSnapshot(@SerialName("draft_sequence") val sequence: Int, val draft: JsonElement? = null)

@Serializable
internal data class DraftBodyDto(
    val archetypeId: String? = null,
    val createAsPostVoting: Boolean? = null,
    @SerialName("reply_to_post_number") val replyFloor: Int? = null,
    val title: String? = null,
    val reply: String? = null,
    val categoryId: Long? = null,
    val tags: List<JsonElement>? = null,
    val action: String? = null,
    val replyToPostNumber: Int? = null,
)

@Serializable
internal data class PendingResponse(@SerialName("pending_posts") val posts: List<PendingDto>)

@Serializable
internal data class PendingDto(
    val id: Long,
    val username: String? = null,
    @SerialName("created_by_id") val createdById: Long? = null,
    @SerialName("avatar_template") val avatarTemplate: String? = null,
    @SerialName("topic_id") val topicId: Long? = null,
    @SerialName("category_id") val categoryId: Long? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val title: String? = null,
    val raw: String? = null,
    @SerialName("raw_text") val rawText: String? = null,
)

@Serializable
internal data class NotificationsResponse(
    val notifications: List<NotificationDto>,
    @SerialName("load_more_notifications") val more: String? = null,
)

@Serializable
internal data class NotificationDto(
    val id: Long,
    @SerialName("user_id") val userId: Long,
    @SerialName("notification_type") val type: Int,
    @SerialName("created_at") val createdAt: String,
    @SerialName("post_number") val floor: Int? = null,
    @SerialName("topic_id") val topicId: Long? = null,
    @SerialName("fancy_title") val title: String? = null,
    val read: Boolean,
    val data: NotificationDataDto,
    @SerialName("acting_user_avatar_template") val avatarTemplate: String? = null,
)

@Serializable
internal data class NotificationDataDto(
    @SerialName("display_username") val displayUsername: String? = null,
    @SerialName("original_username") val originalUsername: String? = null,
    val username: String? = null,
    @SerialName("topic_title") val topicTitle: String? = null,
    @SerialName("badge_name") val badgeName: String? = null,
    @SerialName("boost_raw") val boost: String? = null,
    @SerialName("chat_channel_id") val channelId: Long? = null,
    @SerialName("reviewable_id") val reviewableId: Long? = null,
)

@Serializable
internal data class MyChannelsResponse(
    @SerialName("public_channels") val public: List<ChannelDto>,
    @SerialName("direct_message_channels") val direct: List<ChannelDto>,
    val tracking: TrackingDto? = null,
)

@Serializable
internal data class TrackingDto(@SerialName("channel_tracking") val channels: Map<String, UnreadDto> = emptyMap())

@Serializable
internal data class UnreadDto(@SerialName("unread_count") val count: Int = 0)

@Serializable
internal data class ChannelsResponse(val channels: List<ChannelDto>)

@Serializable
internal class ChannelResponse(val channel: ChannelDto)

@Serializable
internal data class ChannelMetaDto(
    @SerialName("can_join_chat_channel") val canJoin: Boolean = false,
    @SerialName("user_silenced") val silenced: Boolean = false,
    @SerialName("can_delete_others") val canDeleteOthers: Boolean = false,
    @SerialName("can_delete_self") val canDeleteSelf: Boolean = false,
    @SerialName("can_remove_members") val canRemoveMembers: Boolean = false,
    @SerialName("can_manage_pins") val canManagePins: Boolean = false,
    @SerialName("can_flag") val canFlag: Boolean = false,
)

@Serializable
internal data class ChatMembershipDto(
    val following: Boolean? = null,
    val muted: Boolean = false,
    @SerialName("notification_level") val notificationLevel: String? = null,
)

@Serializable
internal data class ChannelMembersResponse(val memberships: List<ChannelMemberDto>, val meta: ChannelMembersMeta? = null)

@Serializable
internal data class ChannelMemberDto(val user: UserDto)

@Serializable
internal data class ChannelMembersMeta(@SerialName("total_rows") val total: Int? = null)

@Serializable
internal data class ChannelPinsResponse(@SerialName("pinned_messages") val pins: List<ChannelPinDto>)

@Serializable
internal data class ChannelPinDto(val message: ChatMessageDto? = null)

@Serializable
internal data class ChannelDto(
    val id: Long,
    val title: String? = null,
    val chatable: ChatableDto? = null,
    @SerialName("threading_enabled") val threading: Boolean = false,
    @SerialName("last_message") val last: LastMessageDto? = null,
    val description: String? = null,
    val status: String? = null,
    @SerialName("chatable_type") val chatableType: String? = null,
    @SerialName("memberships_count") val memberCount: Int? = null,
    @SerialName("pinned_messages_count") val pinCount: Int? = null,
    @SerialName("current_user_membership") val membership: ChatMembershipDto? = null,
    val meta: ChannelMetaDto? = null,
)

@Serializable
internal data class ChatableDto(val users: List<UserDto> = emptyList(), val group: Boolean = false)

@Serializable
internal data class LastMessageDto(
    val excerpt: String? = null,
    val cooked: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
internal data class BusEvent(
    val channel: String,
    @SerialName("message_id") val id: Long? = null,
    val data: JsonElement? = null,
)

@Serializable
internal data class ChatSearchResponse(val messages: List<ChatMessageDto>, val meta: ChatSearchMeta)

@Serializable
internal data class ChatSearchMeta(@SerialName("has_more") val more: Boolean)

@Serializable
internal data class MessagesResponse(val messages: List<ChatMessageDto>, val meta: MessagesMetaDto)

@Serializable
internal data class MessagesMetaDto(@SerialName("can_load_more_past") val older: Boolean)

@Serializable
internal data class ChatMessageDto(
    val id: Long,
    @SerialName("chat_channel_id") val channelId: Long? = null,
    val channel: ChannelDto? = null,
    @SerialName("thread_id") val threadId: Long? = null,
    @SerialName("available_flags") val flags: List<String>? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null,
    val user: UserDto? = null,
    val cooked: String? = null,
    val message: String? = null,
    val edited: Boolean = false,
    val pinned: Boolean = false,
    val reactions: List<ChatReactionDto> = emptyList(),
    @SerialName("in_reply_to") val reply: ChatReplyDto? = null,
    val uploads: List<ChatUploadDto> = emptyList(),
)

@Serializable
internal data class ChatReplyDto(val excerpt: String? = null, val user: UserDto? = null)

@Serializable
internal data class ChatUploadDto(
    @SerialName("original_filename") val filename: String? = null,
    val url: String? = null,
    val extension: String? = null,
    val thumbnail: ChatThumbnailDto? = null,
)

@Serializable
internal data class ChatThumbnailDto(val url: String? = null)

@Serializable
internal data class ChatReactionDto(
    val emoji: String,
    val users: List<ReactionUserDto> = emptyList(),
    val count: Int = 0,
    val reacted: Boolean = false,
)


@Serializable
internal data class RevisionDto(
    @SerialName("post_id") val postId: Long,
    @SerialName("current_revision") val revision: Int,
    @SerialName("previous_revision") val previous: Int? = null,
    @SerialName("current_version") val version: Int,
    @SerialName("created_at") val created: String,
    val username: String? = null,
    @SerialName("display_username") val displayUsername: String? = null,
    @SerialName("avatar_template") val avatarTemplate: String? = null,
    @SerialName("edit_reason") val reason: String? = null,
    @SerialName("body_changes") val changes: RevisionChanges? = null,
)

@Serializable
internal data class RevisionChanges(@SerialName("side_by_side_markdown") val markdown: String? = null)
