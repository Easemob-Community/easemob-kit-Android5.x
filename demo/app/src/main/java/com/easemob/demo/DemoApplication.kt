package com.easemob.demo

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyphenate.chat.EMClient
import com.hyphenate.chat.EMOptions
import io.github.easemobcommunity.emkit.catalog.ContactSearchUserInput
import io.github.easemobcommunity.emkit.catalog.ContactSearchUserOutput
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.catalog.Location
import io.github.easemobcommunity.emkit.catalog.LocationViewInput
import io.github.easemobcommunity.emkit.catalog.MessageReportInput
import io.github.easemobcommunity.emkit.catalog.MessageTranslateInput
import io.github.easemobcommunity.emkit.catalog.MessageType
import io.github.easemobcommunity.emkit.catalog.MessageTypeIds
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.TranslationResult
import io.github.easemobcommunity.emkit.catalog.User
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.plugin.reaction.ReactionPlugin
import io.github.easemobcommunity.emkit.plugin.thread.ThreadPlugin
import io.github.easemobcommunity.emkit.plugin.translate.TranslatePlugin
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import io.github.easemobcommunity.emkit.sdk.KitConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.EnumSet
import java.util.Locale

/**
 * Demo 宿主 Application。
 * 职责边界：
 * 1. 初始化本地会话存储（DemoSessionStore）与环信 5.x SDK；
 * 2. 通过 EmKitSdk.setup 接入已初始化的 EMClient，并注入 tokenProvider；
 * 3. 通过 EmKit.override(Ops.contactSearchUser) 接入 server-demo 真模糊搜索；
 * 4. 通过 EmKit.override(Ops.messageReport) 接入 server-demo 业务侧消息举报。
 */
class DemoApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // 0. 初始化持久化会话存储
        DemoSessionStore.init(this)

        // 1. 初始化环信 SDK（显式赋值局部变量避免 Kotlin apply 作用域遮蔽，并开启会话/联系人/群组自动同步）
        val key = EasemobConfig.APP_KEY
        val options = EMOptions().apply {
            setAppKey(key)
            setIncludeSendMessageInMessageListener(false)
            setDataSyncType(
                EnumSet.of(
                    EMOptions.EMDataSyncType.CONVERSATIONS,
                    EMOptions.EMDataSyncType.CONTACTS,
                    EMOptions.EMDataSyncType.JOINED_GROUPS
                )
            )
        }
        EMClient.getInstance().init(this, options)

        // 2. 接入环信 UIKit 5.x，显式注入表情回应、群话题与消息翻译三个独立插件
        EmKitSdk.setup(
            emClient = EMClient.getInstance(),
            cfg = KitConfig(
                tokenProvider = { userId -> resolveEasemobToken(userId) },
                plugins = listOf(
                    ReactionPlugin(),
                    ThreadPlugin(),
                    TranslatePlugin(
                        targetLanguages = listOf("zh-Hans"),
                        // 优先调用环信 SDK 翻译服务；若当前 AppKey 未开通翻译增值服务则优雅回退示例译文便于演示
                        translateProvider = { message, langs ->
                            val targetLang = langs.firstOrNull() ?: "zh-Hans"
                            runCatching {
                                EmKit.run(
                                    Ops.messageTranslate,
                                    MessageTranslateInput(message.messageId, langs)
                                ).result
                            }.getOrElse {
                                val src = message.text.orEmpty()
                                TranslationResult(
                                    messageId = message.messageId,
                                    languageCode = targetLang,
                                    translatedText = "[示例译文·$targetLang] $src"
                                )
                            }
                        }
                    )
                )
            )
        )

        // 3. 覆盖 contact.searchUser，对接 server-demo GET /api/users/search 真模糊搜索
        EmKit.override(Ops.contactSearchUser) { input: ContactSearchUserInput, _ ->
            val keyword = input.keyword.trim()
            if (keyword.isEmpty()) {
                ContactSearchUserOutput(items = emptyList())
            } else {
                val sessionToken = DemoSessionStore.activeSessionToken
                if (sessionToken.isBlank()) {
                    throw IllegalStateException("会话未登录，请重新登录后再搜索")
                }
                val profiles = DemoApiClient.searchUsers(sessionToken, keyword)
                val users = profiles.map { p ->
                    User(
                        userId = p.userId,
                        nickname = p.nickname,
                        avatarUrl = p.avatarUrl.ifBlank { null }
                    )
                }
                DataLayer.upsertUsers(users)
                ContactSearchUserOutput(items = users)
            }
        }

        // 3.5 覆盖 message.report，对接 server-demo POST /api/messages/report 业务侧消息举报
        EmKit.override(Ops.messageReport) { input: MessageReportInput, _ ->
            // 读取当前业务会话凭证，未登录时抛出可读错误由举报页提示
            val sessionToken = DemoSessionStore.activeSessionToken
            if (sessionToken.isBlank()) {
                throw IllegalStateException("会话未登录，请重新登录后再举报")
            }
            // 从数据层补全被举报消息的会话 ID 与会话类型
            val targetMessage = DataLayer.findMessage(input.messageId)
            val conversationId = targetMessage?.conversationId.orEmpty()
            val conversationType = if (targetMessage?.conversationType == ConversationType.GROUP) {
                "group"
            } else {
                "single"
            }
            // 真实调用 server-demo 持久化消息举报记录
            DemoApiClient.reportMessage(
                sessionToken = sessionToken,
                messageId = input.messageId,
                tag = input.tag,
                reason = input.reason.orEmpty(),
                conversationId = conversationId,
                conversationType = conversationType
            )
            // 提交成功后通过标准反馈事件通知宿主提示用户
            EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("info", "举报已提交"))
        }

        // 4. 位置消息扩展点示范：通过 beforeSend/afterReceive 写入 ext.thumbnailUrl，并用自定义位置地图卡片统一渲染
        EmKit.addBeforeSendMiddleware { message ->
            if (message.type != MessageType.LOCATION || message.location == null) return@addBeforeSendMiddleware message
            val loc = message.location!!
            if (!message.ext["thumbnailUrl"].isNullOrBlank()) return@addBeforeSendMiddleware message
            message.copy(ext = message.ext + ("thumbnailUrl" to buildMockMapThumbnailUrl(loc)))
        }

        EmKit.addAfterReceiveMiddleware { message ->
            if (message.type != MessageType.LOCATION || message.location == null) return@addAfterReceiveMiddleware message
            val loc = message.location!!
            if (!message.ext["thumbnailUrl"].isNullOrBlank()) return@addAfterReceiveMiddleware message
            message.copy(ext = message.ext + ("thumbnailUrl" to buildMockMapThumbnailUrl(loc)))
        }

        EmKit.registerMessageRenderer(MessageTypeIds.LOCATION) { message ->
            val loc = message.location
            if (loc != null) {
                val thumbUrl = message.ext["thumbnailUrl"]?.takeIf { it.isNotBlank() }
                    ?: buildMockMapThumbnailUrl(loc)
                DemoLocationMapCard(
                    title = loc.name ?: "示例位置",
                    address = loc.address ?: String.format(Locale.US, "%.4f, %.4f", loc.latitude, loc.longitude),
                    thumbnailUrl = thumbUrl
                )
            }
        }

        EmKit.override(Ops.locationView) { input: LocationViewInput, _ ->
            val loc = input.location
            val summary = buildString {
                append(loc.name ?: "位置")
                if (!loc.address.isNullOrBlank()) append(" · ${loc.address}")
                append(String.format(Locale.US, " (%.4f, %.4f)", loc.latitude, loc.longitude))
            }
            EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("info", summary))
        }
    }

    /** 拼接本地 server-demo 地图缩略图 URL（Android 模拟器使用 10.0.2.2 访问宿主机） */
    private fun buildMockMapThumbnailUrl(loc: Location): String {
        val encodedName = URLEncoder.encode(loc.name ?: "位置", "UTF-8")
        return "${EasemobConfig.SERVER_BASE}/api/mock-map?lat=${loc.latitude}&lng=${loc.longitude}&name=$encodedName"
    }

    /**
     * 获取指定用户的环信 Token：
     * 优先消费登录刚换取的一次性 Token；否则使用 sessionToken 调 /api/easemob/token 续签。
     */
    private suspend fun resolveEasemobToken(userId: String): String {
        DemoSessionStore.consumePendingEasemobToken(userId)?.let { return it }
        val sessionToken = DemoSessionStore.activeSessionToken
        if (sessionToken.isNotBlank()) {
            return DemoApiClient.refreshEasemobToken(sessionToken)
        }
        // 兜底：兼容未走密码登录流程的测试账号
        val loginRes = DemoApiClient.login(userId, EasemobConfig.DEFAULT_PASSWORD)
        DemoSessionStore.saveLogin(loginRes, rememberMe = false)
        return loginRes.token
    }
}

/** 位置地图缩略图内存缓存（避免聊天列表滚动重复拉取） */
private val DemoMapBitmapCache = LruCache<String, Bitmap>(24)

/**
 * 自定义位置消息地图卡片（发送方与接收方统一渲染）：
 * 上方名称 + 地址单行截断，下方加载 `ext["thumbnailUrl"]` 地图 PNG。
 */
@Composable
private fun DemoLocationMapCard(
    title: String,
    address: String,
    thumbnailUrl: String
) {
    var mapBitmap by remember(thumbnailUrl) { mutableStateOf(DemoMapBitmapCache.get(thumbnailUrl)) }

    LaunchedEffect(thumbnailUrl) {
        if (mapBitmap != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            try {
                val conn = (URL(thumbnailUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6_000
                    readTimeout = 6_000
                    instanceFollowRedirects = true
                }
                conn.inputStream.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } catch (_: Exception) {
                null
            }
        }
        if (loaded != null) {
            DemoMapBitmapCache.put(thumbnailUrl, loaded)
            mapBitmap = loaded
        }
    }

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.8.dp, Color(0xFFE4E9E7)),
        modifier = Modifier.width(230.dp)
    ) {
        Column {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF16201E),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = address,
                    fontSize = 11.5.sp,
                    color = Color(0xFF7E8C88),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(Color(0xFFEDF3F1)),
                contentAlignment = Alignment.Center
            ) {
                if (mapBitmap != null) {
                    Image(
                        bitmap = mapBitmap!!.asImageBitmap(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = "地图预览加载中",
                        fontSize = 11.5.sp,
                        color = Color(0xFF7E8C88)
                    )
                }
            }
        }
    }
}
