package com.hanhanawa.walnxdo.data.forum

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.Field
import retrofit2.http.FieldMap
import retrofit2.http.FormUrlEncoded
import retrofit2.http.HTTP
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

internal interface ForumWriteApi {
    @FormUrlEncoded
    @POST("drafts.json")
    suspend fun saveDraft(
        @Field("draft_key") key: String,
        @Field("sequence") sequence: Int,
        @Field("data") data: String,
    ): DraftSnapshot

    @DELETE("drafts/{key}.json")
    suspend fun deleteDraft(@Path("key") key: String, @Query("sequence") sequence: Int)

    @DELETE("review/{id}.json")
    suspend fun withdraw(@Path("id") id: Long)

    @Multipart
    @POST("uploads.json")
    suspend fun upload(@Part type: MultipartBody.Part, @Part sync: MultipartBody.Part, @Part file: MultipartBody.Part): Response<UploadedFile>

    @FormUrlEncoded
    @POST("posts.json")
    suspend fun publish(
        @Field("raw") body: String,
        @Field("title") title: String? = null,
        @Field("category") category: Long? = null,
        @Field("tags[]") tags: List<String> = emptyList(),
        @Field("archetype") archetype: String? = null,
        @Field("create_as_post_voting") voting: Boolean? = null,
        @Field("topic_id") topic: Long? = null,
        @Field("reply_to_post_number") floor: Int? = null,
        @Field("draft_key") draftKey: String? = null,
        @Field("target_recipients") recipients: String? = null,
    ): Response<JsonObject>

    @FormUrlEncoded
    @PUT("posts/{id}.json")
    suspend fun editPost(@Path("id") id: Long, @Field("post[raw]") raw: String): Response<EditedPost>

    @FormUrlEncoded
    @PUT("t/-/{id}.json")
    suspend fun editTitle(@Path("id") id: Long, @Field("title") title: String)

    @DELETE("posts/{id}.json")
    suspend fun deletePost(@Path("id") id: Long)

    @DELETE("t/{id}.json")
    suspend fun deleteTopic(@Path("id") id: Long)

    @FormUrlEncoded
    @POST("t/{id}/notifications")
    suspend fun subscribe(@Path("id") id: Long, @Field("notification_level") level: Int)

    @FormUrlEncoded
    @POST("t/{id}/timings.json")
    suspend fun timings(@Path("id") id: Long, @FieldMap milliseconds: Map<String, Long>)

    @FormUrlEncoded
    @PUT("topics/bulk.json")
    suspend fun bulkTopics(
        @Field("topic_ids[]") ids: List<Long>,
        @Field("operation[type]") operation: String,
    ): ChangedTopics

    @DELETE("t/{id}/timings.json?last=1")
    suspend fun markUnread(@Path("id") id: Long)

    @PUT("discourse-reactions/posts/{id}/custom-reactions/{reaction}/toggle.json")
    suspend fun react(@Path("id") id: Long, @Path("reaction") reaction: String): Response<UpdatedReaction>

    @FormUrlEncoded
    @PUT("polls/vote")
    suspend fun poll(
        @Field("post_id") post: Long,
        @Field("poll_name") name: String,
        @Field("options[]") options: List<String>,
        @FieldMap ranks: Map<String, String> = emptyMap(),
    ): Response<PollResponse>

    @FormUrlEncoded
    @HTTP(method = "DELETE", path = "polls/vote", hasBody = true)
    suspend fun retractPoll(@Field("post_id") post: Long, @Field("poll_name") name: String): Response<PollResponse>

    @FormUrlEncoded
    @POST("post_voting/vote")
    suspend fun vote(@Field("post_id") id: Long, @Field("direction") direction: String)

    @FormUrlEncoded
    @HTTP(method = "DELETE", path = "post_voting/vote", hasBody = true)
    suspend fun unvote(@Field("post_id") id: Long)

    @FormUrlEncoded
    @POST("discourse-boosts/posts/{id}/boosts")
    suspend fun boost(@Path("id") id: Long, @Field("raw") text: String): Response<PostBoostDto>

    @DELETE("discourse-boosts/boosts/{id}")
    suspend fun deleteBoost(@Path("id") id: Long)

    @FormUrlEncoded
    @POST("bookmarks.json")
    suspend fun bookmark(
        @Field("bookmarkable_id") id: Long,
        @Field("bookmarkable_type") type: String,
        @Field("name") name: String,
    ): Response<CreatedBookmark>

    @PUT("bookmarks/{id}.json")
    suspend fun editBookmark(@Path("id") id: Long, @Body fields: Map<String, String>)

    @DELETE("bookmarks/{id}.json")
    suspend fun deleteBookmark(@Path("id") id: Long)

    @PUT("follow/{username}")
    suspend fun follow(@Path("username") username: String)

    @DELETE("follow/{username}")
    suspend fun unfollow(@Path("username") username: String)

    @PUT("notifications/mark-read")
    suspend fun markRead(@Body fields: Map<String, Long>)

    @FormUrlEncoded
    @PUT("u/{username}.json")
    suspend fun updateUser(@Path("username") username: String, @FieldMap fields: Map<String, String>)

    @FormUrlEncoded
    @PUT("u/{username}/preferences/avatar/pick")
    suspend fun pickAvatar(
        @Path("username") username: String,
        @Field("upload_id") uploadId: Long,
        @Field("type") type: String = "uploaded",
    )

    @FormUrlEncoded
    @POST("post_actions.json")
    suspend fun flagPost(
        @Field("id") id: Long,
        @Field("flag_topic") topic: Boolean,
        @Field("post_action_type_id") reason: Int,
        @Field("message") message: String?,
    )

    @FormUrlEncoded
    @POST("discourse-boosts/boosts/{id}/flags")
    suspend fun flagBoost(@Path("id") id: Long, @Field("flag_type_id") reason: Int, @Field("message") text: String?)

    @FormUrlEncoded
    @POST("chat/api/channels/{id}/messages/{message}/flags")
    suspend fun flagMessage(
        @Path("id") id: Long,
        @Path("message") message: Long,
        @Field("flag_type_id") reason: Int,
        @Field("message") text: String?,
    )

    @FormUrlEncoded
    @PUT("u/{username}/notification_level.json")
    suspend fun ignore(
        @Path("username") username: String,
        @Field("notification_level") level: String,
        @Field("expiring_at") expires: String?,
    )

    @PUT("t/{id}/archive-message.json")
    suspend fun archiveLetter(@Path("id") id: Long)

    @PUT("t/{id}/move-to-inbox.json")
    suspend fun restoreLetter(@Path("id") id: Long)

    @POST("chat/api/channels/{id}/threads")
    suspend fun createThread(@Path("id") id: Long, @Body data: Map<String, Long>): Response<CreatedThread>

    @PUT("chat/api/channels/{id}/threads/{thread}/read")
    suspend fun readThread(@Path("id") id: Long, @Path("thread") thread: Long)

    @HTTP(method = "DELETE", path = "chat/api/channels/{id}/messages", hasBody = true)
    suspend fun deleteMessages(@Path("id") id: Long, @Body data: Map<String, @JvmSuppressWildcards List<Long>>)

    @POST("chat/api/direct-message-channels")
    suspend fun directChannel(@Body data: JsonObject): Response<ChannelResponse>

    @POST("chat/{id}")
    suspend fun send(@Path("id") id: Long, @Body data: JsonObject): Response<SentMessage>

    @PUT("chat/api/channels/{id}/messages/{message}")
    suspend fun editMessage(@Path("id") id: Long, @Path("message") message: Long, @Body data: JsonObject)

    @DELETE("chat/api/channels/{id}/messages/{message}")
    suspend fun deleteMessage(@Path("id") id: Long, @Path("message") message: Long)

    @PUT("chat/{id}/react/{message}")
    suspend fun reactMessage(@Path("id") id: Long, @Path("message") message: Long, @Body data: Map<String, String>)

    @POST("chat/api/channels/{id}/messages/{message}/pin")
    suspend fun pinMessage(@Path("id") id: Long, @Path("message") message: Long)

    @DELETE("chat/api/channels/{id}/messages/{message}/pin")
    suspend fun unpinMessage(@Path("id") id: Long, @Path("message") message: Long)

    @POST("chat/api/channels/{id}/memberships/me")
    suspend fun join(@Path("id") id: Long)

    @DELETE("chat/api/channels/{id}/memberships/me/follows")
    suspend fun leave(@Path("id") id: Long)

    @PUT("chat/api/channels/{id}")
    suspend fun rename(@Path("id") id: Long, @Body data: Map<String, String>)

    @POST("chat/api/channels/{id}/memberships")
    suspend fun addMembers(@Path("id") id: Long, @Body data: Map<String, @JvmSuppressWildcards List<String>>)

    @DELETE("chat/api/channels/{id}/memberships/{user}")
    suspend fun removeMember(@Path("id") id: Long, @Path("user") user: Long)

    @PUT("chat/api/channels/{id}/notifications-settings/me")
    suspend fun channelSettings(@Path("id") id: Long, @Body settings: JsonObject)

    @PUT("chat/api/channels/{id}/read")
    suspend fun readChannel(@Path("id") id: Long, @Query("message_id") message: Long)
}

@Serializable
internal class UploadedFile(val id: Long, @SerialName("short_url") val shortUrl: String)

@Serializable
internal class EditedPost(val post: PostDto)

@Serializable
internal class UpdatedReaction(@SerialName("current_user_reaction") val current: PostReactionDto? = null)

@Serializable
internal class CreatedBookmark(val id: Long)

@Serializable
internal class CreatedThread(val id: Long)

@Serializable
internal class SentMessage(@SerialName("message_id") val messageId: Long)


@Serializable
internal data class ChangedTopics(@SerialName("topic_ids") val ids: List<Long>)
