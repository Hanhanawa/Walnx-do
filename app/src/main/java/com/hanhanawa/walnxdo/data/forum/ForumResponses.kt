package com.hanhanawa.walnxdo.data.forum

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class SessionResponse(@SerialName("current_user") val currentUser: UserDto)

@Serializable
internal data class UserDto(val id: Long, val username: String)

@Serializable
internal data class SiteResponse(val categories: List<CategoryDto>)

@Serializable
internal data class CategoryDto(
    val id: Long,
    val name: String,
    @SerialName("topic_count") val topicCount: Int,
    @SerialName("topic_template") val topicTemplate: String? = null,
    @SerialName("minimum_required_tags") val minimumRequiredTags: Int = 0,
)

@Serializable
internal data class LatestResponse(
    val users: List<UserDto>,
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
)

@Serializable
internal data class PosterDto(@SerialName("user_id") val userId: Long)

@Serializable
internal data class TopicResponse(
    val id: Long,
    val title: String,
    @SerialName("category_id") val categoryId: Long?,
    @SerialName("posts_count") val postsCount: Int,
    @SerialName("like_count") val likeCount: Int,
    val views: Int,
    val pinned: Boolean,
    val details: TopicDetailsDto,
    @SerialName("post_stream") val postStream: PostStreamDto,
)

@Serializable
internal data class TopicDetailsDto(@SerialName("created_by") val createdBy: UserDto)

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
internal data class PostDto(
    val id: Long,
    @SerialName("post_number") val postNumber: Int,
    @SerialName("reply_to_post_number") val replyToPostNumber: Int? = null,
    val username: String,
    @SerialName("created_at") val createdAt: String,
    val cooked: String,
)
