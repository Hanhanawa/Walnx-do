# Linux.do 论坛只读接入

[ForumApi.kt](../app/src/main/java/com/hanhanawa/walnxdo/data/forum/ForumApi.kt) 定义了 5 个只读接口，
[ForumResponses.kt](../app/src/main/java/com/hanhanawa/walnxdo/data/forum/ForumResponses.kt) 定义了响应字段。
应用启动、刷新和打开话题时都不会调用这些接口。`LocalForumStore` 仍以游客和空列表启动。

## 会话与访问验证

`createForumApi()` 默认创建游客客户端。只有调用方提供用户授权的
[User-Api-Key](https://meta.discourse.org/t/user-api-keys-specification/48536) 时，
`forumHttpClient(userApiKey)` 才向 `https://linux.do` 携带该请求头。客户端不跟随重定向，
不读取 WebView 的 Cookie，也不申请或保存密钥。网页登录不会改变原生用户状态。

启用前先核实 Linux.do 允许的游客接口和用户授权范围。
[Linux DO Connect](https://wiki.linux.do/Community/LinuxDoConnect) 提供身份信息，不能据此推断论坛读取权限。
按 [Discourse 授权范围](https://github.com/discourse/discourse/blob/main/app/models/user_api_key_scope.rb)，
`session_info` 可核验会话，`read` 可用于 GET。
[FluxDO 的授权实现](https://github.com/Lingyan000/fluxdo/blob/a8bfb85d4fe5ab5bb851e9f982a96ed40cfa3a27/lib/services/user_api_key_service.dart)
申请的是 `one_time_password`，它本身不授予话题读取权限。不要在 APK 中嵌入站点管理密钥。

OkHttp 在 Retrofit 解析响应前区分以下情况。调用方通过 `ForumHttpException.failure` 判断原因：

| 响应 | 处理 |
| --- | --- |
| [Cloudflare 验证头](https://developers.cloudflare.com/cloudflare-challenges/challenge-types/challenge-pages/detect-response/) `cf-mitigated: challenge` 或跳转到站内 `/challenge` | `VerificationRequired` 优先于 HTTP 状态码。停止请求，保留会话，后续由用户在支持的浏览器中完成验证。 |
| 401、跳转到站内 `/login`、当前会话接口的空 404 | `SignInRequired`，与内容不存在区分。 |
| 普通 403、其他 404 | 分别为 `Forbidden` 和 `NotFound`，不清除账户。 |
| 429 | `RateLimited`，保留 `retryAfter` 原值，不自动重试。 |
| 其他非成功响应、成功但返回网页或空内容 | 分别为 `HttpError` 和 `UnexpectedContent`。普通 HTML 不作为验证成功或登录成功的依据。 |

## 接口与数据归属

以下路径均为 GET。站点和话题操作名对应 [Discourse OpenAPI](https://docs.discourse.org/openapi.json)，
会话行为以 [SessionController.current](https://github.com/discourse/discourse/blob/main/app/controllers/session_controller.rb) 为准。
最后一列是启用请求后的映射目标。

| 请求 | 响应与映射 | Walnx do 落点 |
| --- | --- | --- |
| `/session/current.json` · `currentSession` | 只从 `current_user` 读取 `id` 和 `username`。缺字段是解析失败，不能当成游客。 | 对照 [FluxDO 会话核验](https://github.com/Lingyan000/fluxdo/blob/a8bfb85d4fe5ab5bb851e9f982a96ed40cfa3a27/lib/services/discourse/_auth.dart)，核验成功后再由账户层更新状态。 |
| `/site.json` · `getSite` | `categories[]` 按 `id` 建索引，`name`、`topic_count`、`topic_template` 分别映射名称、话题数、分类模板。 | `ForumCategory` → `LocalForumStore.categories`，供首页和草稿选择分类。 |
| `/latest.json` · `listLatestTopics` | 读取 `topic_list.topics[]`，首位 `posters[].user_id` 关联顶层 `users[].id` 取 `username`；`category_id` 关联分类。不要把 `last_poster_username` 当楼主。 | `TopicSummary` → `LocalForumStore.topics`，分页按话题 ID 去重。 |
| `/t/{id}.json` · `getTopic` | 核对话题 ID；`details.created_by.username` 是楼主，`post_stream.posts` 是已返回的帖子，`post_stream.stream` 是帖子 ID 序列。 | `TopicDetail` → `LocalForumStore.topicDetails[id]`，按话题保存已载入的楼层和待载入的 ID。 |
| `/t/{id}/posts.json` · `getSpecificPostsFromTopic` | 重复传入 `post_ids[]`，只取可见区域附近尚缺的 ID，每批最多取 20 个；按 ID 合并 `post_stream.posts`，恢复原序列。 | 更新对应话题，保持阅读锚点；不要用补页结果覆盖整个话题。 |

- 列表和详情共用 `id`、`title`、`views`、`like_count`、`pinned`。回复总数按 FluxDO 的展示口径取
  `max(posts_count - 1, 0)`，不按首批长度或最高楼号推算。游客未读状态沿用本机记录。
- FluxDO 读取的 `topic_list.more_topics_url`、`excerpt` 和列表标签不在上述列表响应的必填契约内。
  有下一页时仅取站内分页参数；没有摘要就不显示摘要，不为补摘要逐条请求详情。
- 帖子 `id` → `TopicPost.id`，`post_number` → `floor`，`username` → `author`。
  `reply_to_post_number` 是同话题楼号，通过楼号索引解析为 `parentId`。例如 #7 回复 #3，
  若 #3 的帖子 ID 是 92，则 #7 的 `parentId` 是 92；#3 尚未载入时保留楼号，补页后再关联。

## 现有代码的接入点

1. 在 `data/` 调用 Retrofit 接口，将 kotlinx.serialization 解析出的响应映射为本地模型。
   网络和解析在主线程外执行，页面通过状态和回调读写。相同分类请求可共享在途结果，主动刷新不复用旧请求。
2. [首页](../app/src/main/java/com/hanhanawa/walnxdo/ui/screen/main/HomeScreen.kt) 记住了
   `homeFeedPages()` 返回的列表引用。原地更新现有快照列表，保留分类、标签、屏蔽和滚动位置。
   [导航](../app/src/main/java/com/hanhanawa/walnxdo/ui/navigation/WalnxDoNavigation.kt) 中的
   `updates.refresh()` 是应用更新检查。论坛刷新单独按请求完成状态结束，替换模拟的 700 ms 等待。
3. 进入详情先区分「尚未请求」和「确实不存在」。沿用
   [topicDetailFor 和 TopicPostView](../app/src/main/java/com/hanhanawa/walnxdo/model/TopicPostView.kt)
   叠加本地编辑、删除和过滤，不用其他话题代替缺失内容。
4. `cooked` 是 HTML。将 `DocumentFormat.HTML` 随正文传给
   [WearHtmlContent](../app/src/main/java/com/hanhanawa/walnxdo/ui/component/WearHtmlContent.kt)
   和 [ReadingDocument](../app/src/main/java/com/hanhanawa/walnxdo/ui/component/markdown/DocumentContent.kt)；
   两处目前固定按 Markdown 解析。正文和格式一起作为解析缓存键。搜索与过滤使用提取的文本，
   本地草稿仍按 Markdown 处理，正文图片仍不下载远程资源。

## 接通时的验收

- 成功且列表为空才显示「暂无话题」。首次失败显示可重试的错误；刷新失败保留原列表和位置。
- 分别验证游客、权限不足、需要验证和限流；验证页或解析失败不能触发自动登出。
- 切换话题或筛选后，迟到的响应不覆盖当前结果。补页乱序、重复 ID、楼号有缺口时，楼层跳转、引用和书签仍指向同一帖子。
- 用同一篇含引用、代码和表格的正文对照帖子卡片和阅读模式。确认游客无分类时仍可编辑、保存并重新打开草稿。

## 核对依据

- [Discourse 分批获取帖子](https://meta.discourse.org/t/fetch-all-posts-from-a-topic-using-the-api/260886) 说明了按 ID 补页的方法。
- FluxDO `a8bfb85`：[分类](https://github.com/Lingyan000/fluxdo/blob/a8bfb85d4fe5ab5bb851e9f982a96ed40cfa3a27/lib/services/discourse/_categories.dart)、
  [话题请求](https://github.com/Lingyan000/fluxdo/blob/a8bfb85d4fe5ab5bb851e9f982a96ed40cfa3a27/lib/services/discourse/_topics.dart)、
  [响应模型](https://github.com/Lingyan000/fluxdo/blob/a8bfb85d4fe5ab5bb851e9f982a96ed40cfa3a27/lib/models/topic.dart)、
  [回复计数](https://github.com/Lingyan000/fluxdo/blob/a8bfb85d4fe5ab5bb851e9f982a96ed40cfa3a27/lib/widgets/topic/topic_card_layout.dart)、
  [在途请求合并](https://github.com/Lingyan000/fluxdo/blob/a8bfb85d4fe5ab5bb851e9f982a96ed40cfa3a27/lib/services/network/request_coalescer.dart)。
