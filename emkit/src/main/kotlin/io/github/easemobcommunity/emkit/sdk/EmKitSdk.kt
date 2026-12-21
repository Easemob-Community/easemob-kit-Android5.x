package io.github.easemobcommunity.emkit.sdk

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.util.Log
import com.hyphenate.EMCallBack
import com.hyphenate.EMChatThreadChangeListener
import com.hyphenate.EMConnectionListener
import com.hyphenate.EMContactListener
import com.hyphenate.EMConversationListener
import com.hyphenate.EMGroupChangeListener
import com.hyphenate.EMMessageListener
import com.hyphenate.chat.EMChatThread
import com.hyphenate.chat.EMChatThreadEvent
import com.hyphenate.chat.EMClient
import com.hyphenate.chat.EMCombineMessageBody
import com.hyphenate.chat.EMContact
import com.hyphenate.chat.EMConversation
import com.hyphenate.chat.EMCursorResult
import com.hyphenate.chat.EMCustomMessageBody
import com.hyphenate.chat.EMGroup
import com.hyphenate.chat.EMGroupConfigs
import com.hyphenate.chat.EMLocationMessageBody
import com.hyphenate.chat.EMMessage
import com.hyphenate.chat.EMMessagePinInfo
import com.hyphenate.chat.EMMessageReaction
import com.hyphenate.chat.EMMessageReactionChange
import com.hyphenate.chat.EMMucSharedFile
import com.hyphenate.chat.EMOptions
import com.hyphenate.chat.EMPushManager
import com.hyphenate.chat.EMRecallMessageInfo
import com.hyphenate.chat.EMSilentModeParam
import com.hyphenate.chat.EMTextMessageBody
import com.hyphenate.chat.EMUserInfo
import io.github.easemobcommunity.emkit.catalog.AuthLoginInput
import io.github.easemobcommunity.emkit.catalog.ChatThreadInfo
import io.github.easemobcommunity.emkit.catalog.ConnectionChangedPayload
import io.github.easemobcommunity.emkit.catalog.ConnectionState
import io.github.easemobcommunity.emkit.catalog.ContactAcceptRequestInput
import io.github.easemobcommunity.emkit.catalog.ContactDeclineRequestInput
import io.github.easemobcommunity.emkit.catalog.ContactLoadListOutput
import io.github.easemobcommunity.emkit.catalog.ContactLoadRequestsOutput
import io.github.easemobcommunity.emkit.catalog.ContactRemoveInput
import io.github.easemobcommunity.emkit.catalog.ContactRequest
import io.github.easemobcommunity.emkit.catalog.ContactRequestStatus
import io.github.easemobcommunity.emkit.catalog.ContactSearchUserInput
import io.github.easemobcommunity.emkit.catalog.ContactSearchUserOutput
import io.github.easemobcommunity.emkit.catalog.ContactSendRequestInput
import io.github.easemobcommunity.emkit.catalog.ConversationClearMessagesInput
import io.github.easemobcommunity.emkit.catalog.ConversationDeleteInput
import io.github.easemobcommunity.emkit.catalog.ConversationLoadListInput
import io.github.easemobcommunity.emkit.catalog.ConversationLoadListOutput
import io.github.easemobcommunity.emkit.catalog.ConversationMarkReadInput
import io.github.easemobcommunity.emkit.catalog.ConversationSetMutedInput
import io.github.easemobcommunity.emkit.catalog.ConversationSetPinnedInput
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.catalog.Group
import io.github.easemobcommunity.emkit.catalog.GroupAddMembersInput
import io.github.easemobcommunity.emkit.catalog.GroupCreateInput
import io.github.easemobcommunity.emkit.catalog.GroupCreateOutput
import io.github.easemobcommunity.emkit.catalog.GroupDestroyInput
import io.github.easemobcommunity.emkit.catalog.GroupFetchInfoInput
import io.github.easemobcommunity.emkit.catalog.GroupFetchInfoOutput
import io.github.easemobcommunity.emkit.catalog.GroupLeaveInput
import io.github.easemobcommunity.emkit.catalog.GroupLoadJoinedInput
import io.github.easemobcommunity.emkit.catalog.GroupLoadJoinedOutput
import io.github.easemobcommunity.emkit.catalog.GroupLoadMembersInput
import io.github.easemobcommunity.emkit.catalog.GroupLoadMembersOutput
import io.github.easemobcommunity.emkit.catalog.GroupMember
import io.github.easemobcommunity.emkit.catalog.GroupMemberRole
import io.github.easemobcommunity.emkit.catalog.GroupRemoveMembersInput
import io.github.easemobcommunity.emkit.catalog.GroupSetAdminInput
import io.github.easemobcommunity.emkit.catalog.GroupTransferOwnerInput
import io.github.easemobcommunity.emkit.catalog.GroupUpdateInfoInput
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageDeleteInput
import io.github.easemobcommunity.emkit.catalog.MessageDirection
import io.github.easemobcommunity.emkit.catalog.MessageDownloadAttachmentInput
import io.github.easemobcommunity.emkit.catalog.MessageDownloadAttachmentOutput
import io.github.easemobcommunity.emkit.catalog.MessageDownloadCombineInput
import io.github.easemobcommunity.emkit.catalog.MessageDownloadCombineOutput
import io.github.easemobcommunity.emkit.catalog.MessageEditInput
import io.github.easemobcommunity.emkit.catalog.MessageEditOutput
import io.github.easemobcommunity.emkit.catalog.MessageEditedPayload
import io.github.easemobcommunity.emkit.catalog.MessageForwardCombineInput
import io.github.easemobcommunity.emkit.catalog.MessageForwardCombineOutput
import io.github.easemobcommunity.emkit.catalog.MessageForwardInput
import io.github.easemobcommunity.emkit.catalog.MessageForwardOutput
import io.github.easemobcommunity.emkit.catalog.MessageLoadHistoryInput
import io.github.easemobcommunity.emkit.catalog.MessageLoadHistoryOutput
import io.github.easemobcommunity.emkit.catalog.MessageLoadPinnedInput
import io.github.easemobcommunity.emkit.catalog.MessageLoadPinnedOutput
import io.github.easemobcommunity.emkit.catalog.MessagePinInput
import io.github.easemobcommunity.emkit.catalog.MessagePinOutput
import io.github.easemobcommunity.emkit.catalog.MessagePinnedChangedPayload
import io.github.easemobcommunity.emkit.catalog.MessageReactionAddInput
import io.github.easemobcommunity.emkit.catalog.MessageReactionChangedPayload
import io.github.easemobcommunity.emkit.catalog.MessageReactionDetailInput
import io.github.easemobcommunity.emkit.catalog.MessageReactionDetailOutput
import io.github.easemobcommunity.emkit.catalog.MessageReactionListInput
import io.github.easemobcommunity.emkit.catalog.MessageReactionListOutput
import io.github.easemobcommunity.emkit.catalog.MessageReactionRemoveInput
import io.github.easemobcommunity.emkit.catalog.MessageRecallInput
import io.github.easemobcommunity.emkit.catalog.MessageReportInput
import io.github.easemobcommunity.emkit.catalog.MessageResendInput
import io.github.easemobcommunity.emkit.catalog.MessageResendOutput
import io.github.easemobcommunity.emkit.catalog.MessageSendInput
import io.github.easemobcommunity.emkit.catalog.MessageSendOutput
import io.github.easemobcommunity.emkit.catalog.MessageSendReadAckInput
import io.github.easemobcommunity.emkit.catalog.MessageStatus
import io.github.easemobcommunity.emkit.catalog.MessageTranslateInput
import io.github.easemobcommunity.emkit.catalog.MessageTranslateOutput
import io.github.easemobcommunity.emkit.catalog.MessageType
import io.github.easemobcommunity.emkit.catalog.MessageTypeIds
import io.github.easemobcommunity.emkit.catalog.MessageUnpinInput
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.PinnedMessageInfo
import io.github.easemobcommunity.emkit.catalog.ReactionItem
import io.github.easemobcommunity.emkit.catalog.ThreadChangedPayload
import io.github.easemobcommunity.emkit.catalog.ThreadCreateInput
import io.github.easemobcommunity.emkit.catalog.ThreadCreateOutput
import io.github.easemobcommunity.emkit.catalog.ThreadDestroyInput
import io.github.easemobcommunity.emkit.catalog.ThreadFetchDetailInput
import io.github.easemobcommunity.emkit.catalog.ThreadFetchDetailOutput
import io.github.easemobcommunity.emkit.catalog.ThreadLeaveInput
import io.github.easemobcommunity.emkit.catalog.ThreadLoadListInput
import io.github.easemobcommunity.emkit.catalog.ThreadLoadListOutput
import io.github.easemobcommunity.emkit.catalog.ThreadUpdateNameInput
import io.github.easemobcommunity.emkit.catalog.TranslationResult
import io.github.easemobcommunity.emkit.catalog.User
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.EmKitPlugin
import io.github.easemobcommunity.emkit.core.OpContext
import io.github.easemobcommunity.emkit.plugin.BuiltinPlugins
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/**
 * UIKit 初始化配置（在 setup 时一次性集中注入）。
 */
data class KitConfig(
    /** 获取指定用户登录/续期 Token 的回调（由宿主对接 AppServer） */
    val tokenProvider: suspend (userId: String) -> String,
    /** 可选：宿主异步批量提供用户资料（昵称、头像等） */
    val userProvider: (suspend (userIds: List<String>) -> List<User>)? = null,
    /** 可选：宿主显式注入的插件列表（加载在内置插件之后、宿主配置之前） */
    val plugins: List<EmKitPlugin> = emptyList(),
    /** 可选：扩展参数 */
    val extras: Map<String, Any?> = emptyMap()
)

/**
 * 环信 Android SDK 5.x 接入层门面。
 *
 * 使用方式：
 * 1. 宿主先调用 `EMClient.getInstance().init(context, options)` 初始化环信 SDK；
 * 2. 调用 `EmKitSdk.setup(EMClient.getInstance(), config)` 注册数据层 Op、插件与 SDK 监听；
 * 3. 调用 `EmKitSdk.login(userId)` 登录，或由宿主自行登录（kit 通过连接事件自动同步）。
 */
object EmKitSdk {

    @Volatile
    private var client: EMClient? = null

    @Volatile
    private var config: KitConfig? = null

    // 内部协程作用域，用于 SDK 回调中的异步续期与接收后中间件处理
    private val sdkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // 宿主订阅的连接状态监听（登出时不清空）
    private val connectionListeners = mutableListOf<(ConnectionState) -> Unit>()

    // 记录本次会话已尝试拉取过资料的 userId，避免对无资料账号重复发起网络请求
    private val attemptedUserFetches = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    private var sdkConnectionListener: EMConnectionListener? = null
    private var sdkMessageListener: EMMessageListener? = null
    private var sdkConversationListener: EMConversationListener? = null
    private var sdkContactListener: EMContactListener? = null
    private var sdkGroupListener: EMGroupChangeListener? = null
    private var sdkThreadListener: EMChatThreadChangeListener? = null

    /** 获取当前已绑定的 EMClient（未 setup 时返回 null） */
    fun currentClient(): EMClient? = client

    /** 获取当前登录用户 ID */
    fun currentUserId(): String = client?.currentUser ?: ""

    /**
     * 订阅连接状态变化事件（connection.changed）。
     * 返回取消订阅函数。
     */
    fun onConnectionChanged(listener: (ConnectionState) -> Unit): () -> Unit {
        connectionListeners.add(listener)
        return { connectionListeners.remove(listener) }
    }

    /**
     * 接入已初始化的 EMClient，完成数据层 Op 注册、内置与宿主插件安装及 SDK 事件挂载。
     */
    fun setup(emClient: EMClient, cfg: KitConfig) {
        client = emClient
        config = cfg

        // 1. 挂载 SDK 监听器
        attachSdkListeners(emClient, cfg)

        // 2. 注册全量一期与二期数据层 Op
        registerAuthOps(emClient, cfg)
        registerConversationOps(emClient)
        registerMessageOps(emClient)
        registerContactOps(emClient)
        registerGroupOps(emClient)
        registerThreadOps(emClient)

        // 3. 安装内置插件与宿主插件（严格按 内置 → 宿主插件 顺序，自动执行依赖与冲突检查）
        EmKit.installPlugins(
            builtinPlugins = BuiltinPlugins.all(),
            hostPlugins = cfg.plugins
        )
    }

    /** 便捷登录入口（底层执行 Ops.authLogin，可被宿主 intercept / override） */
    suspend fun login(userId: String) {
        EmKit.run(Ops.authLogin, AuthLoginInput(userId))
    }

    /** 便捷登出入口（底层执行 Ops.authLogout） */
    suspend fun logout() {
        EmKit.run(Ops.authLogout, Unit)
    }

    /**
     * 异步批量拉取缺失的用户资料并写入数据层：
     * 1. 优先通过宿主配置的 `KitConfig.userProvider` 拉取；
     * 2. 未提供 `userProvider` 或未返回的用户，自动回退调用环信 SDK `userInfoManager().fetchUserInfoByUserId` 分批补齐。
     */
    suspend fun fetchUsers(userIds: List<String>) {
        // 过滤空 ID、已有完整资料或本轮已尝试拉取的用户
        val missing = userIds.map { it.trim() }
            .filter { uid ->
                uid.isNotEmpty() &&
                    DataLayer.getUser(uid) == null &&
                    !attemptedUserFetches.contains(uid)
            }
            .distinct()
        if (missing.isEmpty()) return

        // 先登记已尝试拉取，避免列表高频重组触发并发重复请求
        attemptedUserFetches.addAll(missing)

        val resolvedIds = mutableSetOf<String>()

        // 1. 优先向宿主 userProvider 批量索取资料
        val provider = config?.userProvider
        if (provider != null) {
            val fromHost = runCatching { provider(missing) }.getOrDefault(emptyList())
            if (fromHost.isNotEmpty()) {
                DataLayer.upsertUsers(fromHost)
                resolvedIds.addAll(fromHost.map { it.userId })
            }
        }

        // 2. 宿主未提供或未命中的用户，回退从环信 SDK 服务端批量拉取用户属性
        val remaining = missing.filterNot { it in resolvedIds }
        val emClient = client
        if (remaining.isNotEmpty() && emClient != null && emClient.isLoggedIn) {
            val fetched = mutableListOf<User>()
            // 环信 fetchUserInfoByUserId 单次上限 100 个用户，按块分批拉取
            for (chunk in remaining.chunked(100)) {
                val infoMap = runCatching {
                    awaitValueCallback<Map<String, EMUserInfo>> { cb ->
                        emClient.userInfoManager().fetchUserInfoByUserId(chunk.toTypedArray(), cb)
                    }
                }.getOrNull() ?: continue
                infoMap.forEach { (uid, info) ->
                    val existing = DataLayer.getUser(uid)
                    val serverNick = info.nickname?.takeIf { it.isNotBlank() }
                    val serverAvatar = info.avatarUrl?.takeIf { it.isNotBlank() }
                    if (serverNick != null || serverAvatar != null) {
                        fetched.add(
                            User(
                                userId = uid,
                                nickname = serverNick ?: existing?.nickname,
                                avatarUrl = serverAvatar ?: existing?.avatarUrl
                            )
                        )
                    }
                }
            }
            if (fetched.isNotEmpty()) {
                DataLayer.upsertUsers(fetched)
            }
        }
    }

    /**
     * 下载指定消息的附件并返回本地文件路径，支持 0..100 实时进度回调。
     * 下载完成后自动回写 DataLayer 刷新对应会话窗口，驱动气泡切换至可播放/可预览状态。
     */
    suspend fun downloadAttachment(
        messageId: String,
        onProgress: ((Int) -> Unit)? = null
    ): String {
        val emClient = client ?: throw IllegalStateException("EmKitSdk 尚未完成 setup")
        val sdkMsg = emClient.chatManager().getMessage(messageId)
            ?: throw IllegalArgumentException("未找到带附件的消息: $messageId")

        // 使用 EMCallBack 接收实时下载进度与完成状态
        suspendCoroutine<Unit> { cont ->
            emClient.chatManager().downloadAttachment(sdkMsg, object : EMCallBack {
                override fun onSuccess() = cont.resume(Unit)

                override fun onError(code: Int, error: String?) =
                    cont.resumeWithException(RuntimeException("附件下载失败 $code: $error"))

                override fun onProgress(progress: Int, status: String?) {
                    onProgress?.invoke(progress.coerceIn(0, 100))
                }
            })
        }

        // 重新映射 SDK 消息并幂等更新数据层，保证 attachment.localPath 立即生效
        val convType = if (sdkMsg.chatType == EMMessage.ChatType.GroupChat) {
            ConversationType.GROUP
        } else {
            ConversationType.SINGLE
        }
        val updated = sdkMsg.toKitMessage(convType)
        DataLayer.upsertMessage(updated)
        val fileBody = sdkMsg.body as? com.hyphenate.chat.EMFileMessageBody
        return fileBody?.localUrl ?: updated.attachment?.localPath.orEmpty()
    }

    /** 彻底拆除 SDK 绑定与内存数据（主要用于测试清理） */
    fun teardown() {
        client?.let { c ->
            sdkConnectionListener?.let { c.removeConnectionListener(it) }
            sdkMessageListener?.let { c.chatManager()?.removeMessageListener(it) }
            sdkConversationListener?.let { c.chatManager()?.removeConversationListener(it) }
            sdkContactListener?.let { c.contactManager()?.removeContactListener(it) }
            sdkGroupListener?.let { c.groupManager()?.removeGroupChangeListener(it) }
            sdkThreadListener?.let { c.chatThreadManager()?.removeChatThreadChangeListener(it) }
        }
        client = null
        config = null
        attemptedUserFetches.clear()
        DataLayer.reset()
        EmKit.reset()
        connectionListeners.clear()
    }

    // ======================== 认证 Op ========================

    private fun registerAuthOps(emClient: EMClient, cfg: KitConfig) {
        EmKit.register(Ops.authLogin) { input: AuthLoginInput, _: OpContext ->
            // 切换用户时先清空上一个用户的内存数据
            val prevUser = emClient.currentUser
            if (prevUser != null && prevUser.isNotEmpty() && prevUser != input.userId) {
                attemptedUserFetches.clear()
                DataLayer.reset()
            }
            val token = cfg.tokenProvider(input.userId)
            awaitCallback { cb -> emClient.loginWithToken(input.userId, token, cb) }
            EmKit.notifyPluginLogin(input.userId)
        }

        EmKit.register(Ops.authLogout) { _: Unit, _: OpContext ->
            awaitCallback { cb -> emClient.logout(false, cb) }
            attemptedUserFetches.clear()
            DataLayer.reset()
            EmKit.notifyPluginLogout()
        }
    }

    // ======================== 会话 Op ========================

    private fun registerConversationOps(emClient: EMClient) {
        EmKit.register(Ops.conversationLoadList) { input: ConversationLoadListInput, _: OpContext ->
            val result: EMCursorResult<EMConversation> = awaitValueCallback { cb ->
                emClient.chatManager().asyncGetConversationsFromDB(
                    input.cursor ?: "",
                    50,
                    cb
                )
            }
            val items = result.data?.map { it.toKitConversation() } ?: emptyList()
            DataLayer.upsertConversationList(items)
            ConversationLoadListOutput(
                items = items,
                nextCursor = result.cursor?.takeIf { it.isNotEmpty() }
            )
        }

        EmKit.register(Ops.conversationDelete) { input: ConversationDeleteInput, _: OpContext ->
            emClient.chatManager().deleteConversation(input.conversationId, input.deleteMessages)
            DataLayer.removeConversation(input.type, input.conversationId)
            if (input.deleteMessages) {
                DataLayer.clearMessageWindow(input.type, input.conversationId)
            }
        }

        EmKit.register(Ops.conversationClearMessages) { input: ConversationClearMessagesInput, _: OpContext ->
            val conv = emClient.chatManager().getConversation(input.conversationId, input.type.toSdkType(), false)
            conv?.clearAllMessages()
            DataLayer.clearMessageWindow(input.type, input.conversationId)
        }

        EmKit.register(Ops.conversationMarkRead) { input: ConversationMarkReadInput, _: OpContext ->
            awaitCallback { cb ->
                emClient.chatManager().asyncClearConversationUnreadMessageCount(
                    input.conversationId, cb
                )
            }
            DataLayer.updateConversationUnread(input.type, input.conversationId, 0)
        }

        EmKit.register(Ops.conversationSetPinned) { input: ConversationSetPinnedInput, _: OpContext ->
            awaitCallback { cb ->
                emClient.chatManager().asyncPinConversation(input.conversationId, input.pinned, cb)
            }
            DataLayer.updateConversationPinned(input.type, input.conversationId, input.pinned)
        }

        EmKit.register(Ops.conversationSetMuted) { input: ConversationSetMutedInput, _: OpContext ->
            val remindType = if (input.muted) {
                EMPushManager.EMPushRemindType.NONE
            } else {
                EMPushManager.EMPushRemindType.ALL
            }
            val param = EMSilentModeParam(EMSilentModeParam.EMSilentModeParamType.REMIND_TYPE)
                .setRemindType(remindType)
            awaitValueCallback { cb ->
                emClient.pushManager().setSilentModeForConversation(
                    input.conversationId,
                    input.type.toSdkType(),
                    param,
                    cb
                )
            }
            DataLayer.updateConversationMuted(input.type, input.conversationId, input.muted)
        }
    }

    // ======================== 消息 Op ========================

    private fun registerMessageOps(emClient: EMClient) {
        EmKit.register(Ops.messageSend) { input: MessageSendInput, _: OpContext ->
            // 经过发送前中间件（返回 null 表示取消发送）
            val msg = EmKit.runBeforeSend(input.message)
                ?: throw IllegalStateException("消息发送被 beforeSend 中间件取消")

            val localId = msg.localId.ifEmpty { UUID.randomUUID().toString() }
            val sdkMsg = buildSdkMessage(msg)

            // 写入扩展字段（含引用回复 msgQuote 与话题消息标记）
            for ((k, v) in msg.ext) {
                if (k == "em_is_thread" && v == "true") {
                    sdkMsg.setIsChatThreadMessage(true)
                } else {
                    sdkMsg.setAttribute(k, v)
                }
            }
            if (msg.quote != null && !msg.ext.containsKey("msgQuote")) {
                sdkMsg.setAttribute("msgQuote", encodeQuoteRefJson(msg.quote))
            }

            // 先向数据层写入 SENDING 状态占位消息
            val nowSec = nowEpochSeconds()
            val sendingMsg = msg.copy(
                messageId = localId,
                localId = localId,
                from = emClient.currentUser ?: msg.from,
                to = msg.conversationId,
                timestamp = nowSec,
                localTimestamp = nowSec,
                status = MessageStatus.SENDING,
                direction = MessageDirection.SEND
            )
            DataLayer.upsertMessage(sendingMsg)

            // 附件类消息（图片、视频、文件、语音）在发送前初始化 0% 上传进度
            val tracksUploadProgress = msg.type.isAttachmentMessage()
            if (tracksUploadProgress) {
                DataLayer.updateUploadProgress(localId, 0)
            }

            // 调用 SDK 发送并等待服务端回执
            val finalServerMsg = suspendCoroutine<Message> { cont ->
                sdkMsg.setMessageStatusCallback(object : EMCallBack {
                    override fun onProgress(progress: Int, status: String?) {
                        // 将环信 SDK 0..100 上传进度实时透传至数据层
                        if (tracksUploadProgress) {
                            DataLayer.updateUploadProgress(localId, progress)
                        }
                    }

                    override fun onSuccess() {
                        // 发送完成后立即清理上传进度状态
                        if (tracksUploadProgress) {
                            DataLayer.clearUploadProgress(localId)
                        }
                        val convType = if (sdkMsg.chatType == EMMessage.ChatType.GroupChat) {
                            ConversationType.GROUP
                        } else {
                            ConversationType.SINGLE
                        }
                        val serverMsg = sdkMsg.toKitMessage(convType, overrideLocalId = localId)
                            .copy(status = MessageStatus.SENT, direction = MessageDirection.SEND)
                        if (tracksUploadProgress) {
                            DataLayer.clearUploadProgress(serverMsg.messageId)
                        }
                        DataLayer.promoteLocalToServer(localId, serverMsg)
                        // 记录发送成功日志，便于端到端核验各类型消息状态
                        Log.i(
                            "EmKitSdk",
                            "messageSent id=${serverMsg.messageId} type=${serverMsg.type} conv=${serverMsg.conversationId} status=${serverMsg.status}"
                        )
                        // 刷新会话列表的最后一条消息
                        emClient.chatManager()
                            .getConversation(sdkMsg.conversationId(), convType.toSdkType())
                            ?.let { DataLayer.upsertConversation(it.toKitConversation()) }
                        cont.resume(serverMsg)
                    }

                    override fun onError(code: Int, error: String?) {
                        // 发送失败时清理上传进度，避免气泡停留在上传态
                        if (tracksUploadProgress) {
                            DataLayer.clearUploadProgress(localId)
                        }
                        Log.e("EmKitSdk", "messageSendFailed localId=$localId type=${msg.type} code=$code error=$error")
                        val failedMsg = sendingMsg.copy(status = MessageStatus.FAILED)
                        DataLayer.upsertMessage(failedMsg)
                        cont.resumeWithException(RuntimeException("Send failed $code: $error"))
                    }
                })
                emClient.chatManager().sendMessage(sdkMsg)
            }

            MessageSendOutput(message = finalServerMsg)
        }

        EmKit.register(Ops.messageResend) { input: MessageResendInput, _: OpContext ->
            val sdkMsg = emClient.chatManager().getMessage(input.messageId)
                ?: throw IllegalArgumentException("未找到待重发消息: ${input.messageId}")
            val convType = if (sdkMsg.chatType == EMMessage.ChatType.GroupChat) {
                ConversationType.GROUP
            } else {
                ConversationType.SINGLE
            }
            // 重发附件消息时同步初始化并透传上传进度
            val tracksUploadProgress = sdkMsg.body is com.hyphenate.chat.EMFileMessageBody
            if (tracksUploadProgress) {
                DataLayer.updateUploadProgress(input.messageId, 0)
            }
            val resent = suspendCoroutine<Message> { cont ->
                sdkMsg.setMessageStatusCallback(object : EMCallBack {
                    override fun onProgress(progress: Int, status: String?) {
                        if (tracksUploadProgress) {
                            DataLayer.updateUploadProgress(input.messageId, progress)
                        }
                    }

                    override fun onSuccess() {
                        if (tracksUploadProgress) {
                            DataLayer.clearUploadProgress(input.messageId)
                        }
                        val kitMsg = sdkMsg.toKitMessage(convType)
                            .copy(status = MessageStatus.SENT, direction = MessageDirection.SEND)
                        if (tracksUploadProgress) {
                            DataLayer.clearUploadProgress(kitMsg.messageId)
                        }
                        DataLayer.upsertMessage(kitMsg)
                        cont.resume(kitMsg)
                    }

                    override fun onError(code: Int, error: String?) {
                        if (tracksUploadProgress) {
                            DataLayer.clearUploadProgress(input.messageId)
                        }
                        cont.resumeWithException(RuntimeException("Resend failed $code: $error"))
                    }
                })
                emClient.chatManager().sendMessage(sdkMsg)
            }
            MessageResendOutput(message = resent)
        }

        EmKit.register(Ops.messageLoadHistory) { input: MessageLoadHistoryInput, _: OpContext ->
            val sdkConvType = input.type.toSdkType()
            val conv = emClient.chatManager().getConversation(input.conversationId, sdkConvType, true)
            val limit = if (input.limit > 0) input.limit else 20
            val sdkMessages = conv?.loadMoreMsgFromDB(
                input.beforeMessageId ?: "",
                limit,
                EMConversation.EMSearchDirection.UP
            ) ?: emptyList()

            val kitMessages = sdkMessages.map { it.toKitMessage(input.type) }
            val existing = DataLayer.getWindow(input.type, input.conversationId).toMutableList()
            for (m in kitMessages) {
                val idx = existing.indexOfFirst { it.messageId == m.messageId }
                if (idx >= 0) existing[idx] = m else existing.add(m)
            }
            DataLayer.setWindow(input.type, input.conversationId, existing)
            MessageLoadHistoryOutput(items = kitMessages)
        }

        EmKit.register(Ops.messageRecall) { input: MessageRecallInput, _: OpContext ->
            val sdkMsg = emClient.chatManager().getMessage(input.messageId)
                ?: throw IllegalArgumentException("未找到待撤回消息: ${input.messageId}")
            awaitCallback { cb -> emClient.chatManager().asyncRecallMessage(sdkMsg, cb) }
            DataLayer.removeMessageById(input.messageId)
        }

        EmKit.register(Ops.messageDelete) { input: MessageDeleteInput, _: OpContext ->
            val sdkMsg = emClient.chatManager().getMessage(input.messageId)
            if (sdkMsg != null) {
                val convType = if (sdkMsg.chatType == EMMessage.ChatType.GroupChat) {
                    EMConversation.EMConversationType.GroupChat
                } else {
                    EMConversation.EMConversationType.Chat
                }
                val conv = emClient.chatManager().getConversation(sdkMsg.conversationId(), convType, false)
                conv?.removeMessage(input.messageId)
            }
            DataLayer.removeMessageById(input.messageId)
        }

        EmKit.register(Ops.messageSendReadAck) { input: MessageSendReadAckInput, _: OpContext ->
            val sdkMsg = emClient.chatManager().getMessage(input.messageId)
            if (sdkMsg != null) {
                awaitCallback { cb ->
                    emClient.chatManager().asyncSendMessageReadReceipts(listOf(sdkMsg), cb)
                }
            }
        }

        EmKit.register(Ops.messageDownloadAttachment) { input: MessageDownloadAttachmentInput, _: OpContext ->
            val localPath = downloadAttachment(input.messageId)
            MessageDownloadAttachmentOutput(localPath = localPath)
        }

        // ---- 二期消息 Op ----

        // 编辑己方文本消息（asyncModifyMessage）
        EmKit.register(Ops.messageEdit) { input: MessageEditInput, _: OpContext ->
            val newBody = EMTextMessageBody(input.text)
            val modifiedSdkMsg: EMMessage = awaitValueCallback { cb ->
                emClient.chatManager().asyncModifyMessage(input.messageId, newBody, null, cb)
            }
            val convType = if (modifiedSdkMsg.chatType == EMMessage.ChatType.GroupChat) {
                ConversationType.GROUP
            } else {
                ConversationType.SINGLE
            }
            val editedAt = nowEpochSeconds()
            val updated = modifiedSdkMsg.toKitMessage(convType).copy(
                text = input.text,
                isEdited = true,
                editedAt = editedAt
            )
            DataLayer.upsertMessage(updated)
            DataLayer.updateMessageEdited(updated.messageId, input.text, editedAt)
            EmKit.emitEvent(
                EventNames.MESSAGE_EDITED,
                MessageEditedPayload(
                    conversationId = updated.conversationId,
                    messageId = updated.messageId,
                    text = input.text,
                    editedAt = editedAt
                )
            )
            MessageEditOutput(message = updated)
        }

        // 置顶消息（asyncPinMessage）
        EmKit.register(Ops.messagePin) { input: MessagePinInput, _: OpContext ->
            awaitCallback { cb -> emClient.chatManager().asyncPinMessage(input.messageId, cb) }
            val sdkMsg = emClient.chatManager().getMessage(input.messageId)
            val convId = sdkMsg?.conversationId()
                ?: DataLayer.findMessage(input.messageId)?.conversationId.orEmpty()
            val now = nowEpochSeconds()
            val info = PinnedMessageInfo(
                messageId = input.messageId,
                conversationId = convId,
                operatorId = emClient.currentUser.orEmpty(),
                pinnedAt = now
            )
            DataLayer.addPinnedMessage(info)
            EmKit.emitEvent(
                EventNames.MESSAGE_PINNED_CHANGED,
                MessagePinnedChangedPayload(
                    conversationId = convId,
                    messageId = input.messageId,
                    pinned = true,
                    operatorId = info.operatorId,
                    timestamp = now
                )
            )
            MessagePinOutput(info = info)
        }

        // 取消置顶消息（asyncUnPinMessage）
        EmKit.register(Ops.messageUnpin) { input: MessageUnpinInput, _: OpContext ->
            val sdkMsg = emClient.chatManager().getMessage(input.messageId)
            val convId = sdkMsg?.conversationId()
                ?: DataLayer.findMessage(input.messageId)?.conversationId.orEmpty()
            awaitCallback { cb -> emClient.chatManager().asyncUnPinMessage(input.messageId, cb) }
            DataLayer.removePinnedMessage(convId, input.messageId)
            EmKit.emitEvent(
                EventNames.MESSAGE_PINNED_CHANGED,
                MessagePinnedChangedPayload(
                    conversationId = convId,
                    messageId = input.messageId,
                    pinned = false,
                    operatorId = emClient.currentUser.orEmpty(),
                    timestamp = nowEpochSeconds()
                )
            )
        }

        // 从服务端加载指定会话的置顶消息列表（asyncGetPinnedMessagesFromServer）
        EmKit.register(Ops.messageLoadPinned) { input: MessageLoadPinnedInput, _: OpContext ->
            val sdkPinned: List<EMMessage> = awaitValueCallback { cb ->
                emClient.chatManager().asyncGetPinnedMessagesFromServer(input.conversationId, cb)
            }
            val infos = sdkPinned.map { m ->
                val kitMsg = m.toKitMessage(input.type).copy(isPinned = true)
                DataLayer.upsertMessage(kitMsg)
                val pinInfo = runCatching { m.pinnedInfo() }.getOrNull()
                PinnedMessageInfo(
                    messageId = m.msgId,
                    conversationId = input.conversationId,
                    operatorId = pinInfo?.operatorId().orEmpty(),
                    pinnedAt = pinInfo?.pinTime()?.takeIf { it > 0L }?.let { millisToEpochSeconds(it) }
                        ?: millisToEpochSeconds(m.msgTime)
                )
            }
            DataLayer.setPinnedMessages(input.conversationId, infos)
            MessageLoadPinnedOutput(items = infos)
        }

        // 逐条转发消息到多个目标会话
        EmKit.register(Ops.messageForward) { input: MessageForwardInput, _: OpContext ->
            val sentMessages = mutableListOf<Message>()
            for (target in input.targets) {
                for (msgId in input.messageIds) {
                    val origin = DataLayer.findMessage(msgId)
                        ?: emClient.chatManager().getMessage(msgId)?.toKitMessage(target.type)
                        ?: continue
                    val localId = UUID.randomUUID().toString()
                    val now = nowEpochSeconds()
                    val cloned = origin.copy(
                        messageId = localId,
                        localId = localId,
                        conversationId = target.conversationId,
                        conversationType = target.type,
                        from = emClient.currentUser.orEmpty(),
                        to = target.conversationId,
                        quote = null,
                        isEdited = null,
                        editedAt = null,
                        isPinned = null,
                        reactions = null,
                        threadInfo = null,
                        translation = null,
                        timestamp = now,
                        localTimestamp = now,
                        status = MessageStatus.SENDING,
                        direction = MessageDirection.SEND,
                        ext = origin.ext - "msgQuote" - "em_is_thread"
                    )
                    val out = EmKit.run(Ops.messageSend, MessageSendInput(cloned))
                    sentMessages.add(out.message)
                }
            }
            MessageForwardOutput(messages = sentMessages)
        }

        // 合并转发多条消息为一条 COMBINE 聊天记录消息
        EmKit.register(Ops.messageForwardCombine) { input: MessageForwardCombineInput, _: OpContext ->
            val sentMessages = mutableListOf<Message>()
            val compatible = input.compatibleText ?: "您的客户端版本过低，请升级后查看聊天记录"
            for (target in input.targets) {
                val sdkMsg = EMMessage.createCombinedSendMessage(
                    input.title,
                    input.summary,
                    compatible,
                    input.messageIds,
                    target.conversationId
                )
                if (target.type == ConversationType.GROUP) {
                    sdkMsg.chatType = EMMessage.ChatType.GroupChat
                }
                val localId = UUID.randomUUID().toString()
                val sent = suspendCoroutine<Message> { cont ->
                    sdkMsg.setMessageStatusCallback(object : EMCallBack {
                        override fun onSuccess() {
                            val kitMsg = sdkMsg.toKitMessage(target.type, overrideLocalId = localId)
                                .copy(status = MessageStatus.SENT, direction = MessageDirection.SEND)
                            DataLayer.promoteLocalToServer(localId, kitMsg)
                            emClient.chatManager()
                                .getConversation(sdkMsg.conversationId(), target.type.toSdkType())
                                ?.let { DataLayer.upsertConversation(it.toKitConversation()) }
                            cont.resume(kitMsg)
                        }

                        override fun onError(code: Int, error: String?) {
                            cont.resumeWithException(RuntimeException("合并转发失败 $code: $error"))
                        }
                    })
                    emClient.chatManager().sendMessage(sdkMsg)
                }
                sentMessages.add(sent)
            }
            MessageForwardCombineOutput(messages = sentMessages)
        }

        // 下载并解析合并转发消息内的原始消息列表（downloadAndParseCombineMessage）
        EmKit.register(Ops.messageDownloadCombine) { input: MessageDownloadCombineInput, _: OpContext ->
            val sdkMsg = emClient.chatManager().getMessage(input.messageId)
                ?: throw IllegalArgumentException("未找到合并转发消息: ${input.messageId}")
            val parsed: List<EMMessage> = awaitValueCallback { cb ->
                emClient.chatManager().downloadAndParseCombineMessage(sdkMsg, cb)
            }
            val convType = if (sdkMsg.chatType == EMMessage.ChatType.GroupChat) {
                ConversationType.GROUP
            } else {
                ConversationType.SINGLE
            }
            MessageDownloadCombineOutput(messages = parsed.map { it.toKitMessage(convType) })
        }

        // 举报消息：环信 5.x 客户端 SDK 已不再支持消息举报，默认实现仅派发提示事件，
        // 引导宿主通过 EmKit.override(Ops.messageReport) 对接自身业务 AppServer。
        EmKit.register(Ops.messageReport) { _: MessageReportInput, _: OpContext ->
            // 仅派发清晰反馈事件，不再调用任何 SDK 举报接口或反射残留方法
            EmKit.emitEvent(
                EventNames.FEEDBACK,
                FeedbackPayload(
                    kind = "info",
                    messageKey = "环信 5.x SDK 不支持客户端消息举报，请宿主通过 override(Ops.messageReport) 对接业务 AppServer"
                )
            )
        }

        // 添加表情回应（asyncAddReaction）
        EmKit.register(Ops.messageReactionAdd) { input: MessageReactionAddInput, _: OpContext ->
            awaitCallback { cb ->
                emClient.chatManager().asyncAddReaction(input.messageId, input.reaction, cb)
            }
            DataLayer.applyLocalReactionChange(
                messageId = input.messageId,
                reaction = input.reaction,
                add = true,
                selfUserId = emClient.currentUser.orEmpty()
            )
            val convId = DataLayer.findMessage(input.messageId)?.conversationId.orEmpty()
            EmKit.emitEvent(
                EventNames.MESSAGE_REACTION_CHANGED,
                MessageReactionChangedPayload(
                    conversationId = convId,
                    messageId = input.messageId,
                    reactions = DataLayer.getMessageReactions(input.messageId)
                )
            )
        }

        // 移除表情回应（asyncRemoveReaction）
        EmKit.register(Ops.messageReactionRemove) { input: MessageReactionRemoveInput, _: OpContext ->
            awaitCallback { cb ->
                emClient.chatManager().asyncRemoveReaction(input.messageId, input.reaction, cb)
            }
            DataLayer.applyLocalReactionChange(
                messageId = input.messageId,
                reaction = input.reaction,
                add = false,
                selfUserId = emClient.currentUser.orEmpty()
            )
            val convId = DataLayer.findMessage(input.messageId)?.conversationId.orEmpty()
            EmKit.emitEvent(
                EventNames.MESSAGE_REACTION_CHANGED,
                MessageReactionChangedPayload(
                    conversationId = convId,
                    messageId = input.messageId,
                    reactions = DataLayer.getMessageReactions(input.messageId)
                )
            )
        }

        // 批量拉取消息表情回应列表（asyncGetReactionList）
        EmKit.register(Ops.messageReactionList) { input: MessageReactionListInput, _: OpContext ->
            val chatType = if (input.type == ConversationType.GROUP) {
                EMMessage.ChatType.GroupChat
            } else {
                EMMessage.ChatType.Chat
            }
            val map: Map<String, List<EMMessageReaction>> = awaitValueCallback { cb ->
                emClient.chatManager().asyncGetReactionList(
                    input.messageIds,
                    chatType,
                    input.groupId ?: "",
                    cb
                )
            }
            val allItems = mutableListOf<ReactionItem>()
            map.forEach { (msgId, sdkList) ->
                val kitList = sdkList.map { it.toKitReaction() }
                DataLayer.setMessageReactions(msgId, kitList)
                allItems.addAll(kitList)
            }
            MessageReactionListOutput(items = allItems)
        }

        // 分页拉取单条表情回应的成员详情（asyncGetReactionDetail）
        EmKit.register(Ops.messageReactionDetail) { input: MessageReactionDetailInput, _: OpContext ->
            val cursorResult: EMCursorResult<EMMessageReaction> = awaitValueCallback { cb ->
                emClient.chatManager().asyncGetReactionDetail(
                    input.messageId,
                    input.reaction,
                    input.cursor ?: "",
                    if (input.limit > 0) input.limit else 20,
                    cb
                )
            }
            val userIds = cursorResult.data?.flatMap { it.userList.orEmpty() }?.distinct().orEmpty()
            MessageReactionDetailOutput(
                userIds = userIds,
                nextCursor = cursorResult.cursor?.takeIf { it.isNotEmpty() }
            )
        }

        // 翻译文本消息（translateMessage）
        EmKit.register(Ops.messageTranslate) { input: MessageTranslateInput, _: OpContext ->
            val sdkMsg = emClient.chatManager().getMessage(input.messageId)
                ?: throw IllegalArgumentException("未找到待翻译消息: ${input.messageId}")
            val langs = input.targetLanguages.ifEmpty { listOf("zh-Hans") }
            val translatedSdkMsg: EMMessage = awaitValueCallback { cb ->
                emClient.chatManager().translateMessage(sdkMsg, langs, cb)
            }
            val txtBody = translatedSdkMsg.body as? EMTextMessageBody
            val first = txtBody?.translations?.firstOrNull()
                ?: throw IllegalStateException("翻译服务未返回译文，请确认已开通环信翻译增值服务")
            val result = TranslationResult(
                messageId = input.messageId,
                languageCode = first.languageCode ?: langs.first(),
                translatedText = first.translationText.orEmpty()
            )
            DataLayer.setTranslation(result)
            MessageTranslateOutput(result = result)
        }
    }

    /** 判断消息类型是否为需要上传进度的附件消息（图片、视频、文件、语音） */
    private fun MessageType.isAttachmentMessage(): Boolean =
        this == MessageType.IMAGE ||
            this == MessageType.VIDEO ||
            this == MessageType.FILE ||
            this == MessageType.VOICE

    /** 根据 Kit Message 构造对应的环信 SDK EMMessage（不覆写 msgId 以保证原生层 ACK 匹配） */
    private fun buildSdkMessage(msg: Message): EMMessage {
        val sdkMsg = when (msg.type) {
            MessageType.TEXT -> EMMessage.createTextSendMessage(msg.text ?: "", msg.conversationId)
            MessageType.IMAGE -> {
                val path = msg.attachment?.localPath
                    ?: throw IllegalArgumentException("图片消息缺少 attachment.localPath")
                EMMessage.createImageSendMessage(path, false, msg.conversationId)
            }
            MessageType.VOICE -> {
                val path = msg.attachment?.localPath
                    ?: throw IllegalArgumentException("语音消息缺少 attachment.localPath")
                val durationSec = ((msg.attachment.durationMs ?: 1000) / 1000).coerceAtLeast(1)
                EMMessage.createVoiceSendMessage(path, durationSec, msg.conversationId)
            }
            MessageType.VIDEO -> {
                val path = msg.attachment?.localPath
                    ?: throw IllegalArgumentException("视频消息缺少 attachment.localPath")
                val durationSec = ((msg.attachment.durationMs ?: 1000) / 1000).coerceAtLeast(1)
                // 确保视频消息具备有效的本地首帧缩略图，避免 SDK 上传封面失败
                val thumbPath = resolveVideoThumbnailPath(path, msg.attachment.thumbnailUrl)
                EMMessage.createVideoSendMessage(path, thumbPath, durationSec, msg.conversationId)
            }
            MessageType.FILE -> {
                val path = msg.attachment?.localPath
                    ?: throw IllegalArgumentException("文件消息缺少 attachment.localPath")
                EMMessage.createFileSendMessage(path, msg.conversationId)
            }
            MessageType.LOCATION -> {
                val loc = msg.location ?: throw IllegalArgumentException("位置消息缺少 location")
                EMMessage.createSendMessage(EMMessage.Type.LOCATION).apply {
                    to = msg.conversationId
                    addBody(
                        EMLocationMessageBody(
                            loc.address ?: "",
                            loc.latitude,
                            loc.longitude,
                            loc.name ?: ""
                        )
                    )
                    // 规范要求附带 GCJ-02 坐标系标识
                    setAttribute("coordType", "gcj02")
                }
            }
            MessageType.USER_CARD -> {
                val card = msg.card ?: throw IllegalArgumentException("名片消息缺少 card")
                val body = EMCustomMessageBody(MessageTypeIds.USER_CARD).apply {
                    params = mutableMapOf(
                        "uid" to card.userId,
                        "nickname" to (card.nickname ?: ""),
                        "avatar" to (card.avatarUrl ?: "")
                    )
                }
                EMMessage.createSendMessage(EMMessage.Type.CUSTOM).apply {
                    to = msg.conversationId
                    addBody(body)
                }
            }
            MessageType.COMBINE -> {
                val comb = msg.combine ?: throw IllegalArgumentException("合并转发消息缺少 combine")
                EMMessage.createSendMessage(EMMessage.Type.COMBINE).apply {
                    to = msg.conversationId
                    addBody(
                        EMCombineMessageBody(
                            comb.title,
                            comb.summary,
                            comb.compatibleText ?: "请升级客户端查看聊天记录",
                            emptyList()
                        )
                    )
                }
            }
        }

        if (msg.conversationType == ConversationType.GROUP) {
            sdkMsg.chatType = EMMessage.ChatType.GroupChat
        }
        return sdkMsg
    }

    /** 若未提供有效视频封面，则自动用 MediaMetadataRetriever 抽取视频首帧保存为本地缩略图 */
    private fun resolveVideoThumbnailPath(videoPath: String, existingThumbPath: String?): String {
        if (!existingThumbPath.isNullOrBlank() && File(existingThumbPath).exists()) {
            return existingThumbPath
        }
        val videoFile = File(videoPath)
        if (!videoFile.exists()) return existingThumbPath ?: ""
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(videoPath)
            val frame = retriever.getFrameAtTime(0)
            if (frame != null) {
                val thumbFile = File(videoFile.parentFile, "${videoFile.nameWithoutExtension}_thumb.jpg")
                FileOutputStream(thumbFile).use { fos ->
                    frame.compress(Bitmap.CompressFormat.JPEG, 80, fos)
                }
                frame.recycle()
                thumbFile.absolutePath
            } else {
                ""
            }
        } catch (_: Exception) {
            ""
        } finally {
            runCatching { retriever.release() }
        }
    }

    // ======================== 联系人与好友申请 Op ========================

    private fun registerContactOps(emClient: EMClient) {
        EmKit.register(Ops.contactLoadList) { _: Unit, _: OpContext ->
            // 1. 环信 5.2.1 联系人由 SDK 经 EMDataSyncType.CONTACTS 自动同步至本地 DB，直接读取本地联系人列表
            val contacts: List<EMContact> = runCatching {
                awaitValueCallback<List<EMContact>> { cb ->
                    emClient.contactManager().asyncFetchAllContactsFromLocal(cb)
                }
            }.getOrDefault(emptyList())

            // 2. 记录好友备注映射，构造基础联系人列表并先写入数据层
            val remarkById = contacts.associate { c ->
                c.username to c.remark?.takeIf { it.isNotEmpty() }
            }
            val baseUsers = contacts.map { c ->
                val cached = DataLayer.getUser(c.username)
                val remark = remarkById[c.username]
                if (cached != null) {
                    cached.copy(nickname = remark ?: cached.nickname)
                } else {
                    User(userId = c.username, nickname = remark)
                }
            }
            DataLayer.setContacts(baseUsers)

            // 3. 批量从环信服务端拉取好友的用户属性（昵称、头像等），补齐真实中文昵称并刷新通讯录分组
            val userIds = contacts.map { it.username }.distinct().filter { it.isNotEmpty() }
            if (userIds.isNotEmpty()) {
                val fetchedInfoMap = LinkedHashMap<String, EMUserInfo>()
                // 环信 fetchUserInfoByUserId 单次上限 100 个用户，按块分批拉取
                for (chunk in userIds.chunked(100)) {
                    val chunkResult = runCatching {
                        awaitValueCallback<Map<String, EMUserInfo>> { cb ->
                            emClient.userInfoManager().fetchUserInfoByUserId(chunk.toTypedArray(), cb)
                        }
                    }.getOrNull()
                    if (chunkResult != null) {
                        fetchedInfoMap.putAll(chunkResult)
                    }
                }
                if (fetchedInfoMap.isNotEmpty()) {
                    val enrichedUsers = userIds.mapNotNull { uid ->
                        val info = fetchedInfoMap[uid] ?: return@mapNotNull null
                        val existing = DataLayer.getUser(uid)
                        val remark = remarkById[uid]
                        val serverNick = info.nickname?.takeIf { it.isNotBlank() }
                        val serverAvatar = info.avatarUrl?.takeIf { it.isNotBlank() }
                        User(
                            userId = uid,
                            nickname = remark ?: serverNick ?: existing?.nickname,
                            avatarUrl = serverAvatar ?: existing?.avatarUrl
                        )
                    }
                    if (enrichedUsers.isNotEmpty()) {
                        DataLayer.upsertUsers(enrichedUsers)
                    }
                }
            }

            // 4. 返回最新联系人列表（含已补齐的服务端昵称与头像）
            val latest = DataLayer.contacts.value
            ContactLoadListOutput(items = latest)
        }

        EmKit.register(Ops.contactSearchUser) { input: ContactSearchUserInput, _: OpContext ->
            val keyword = input.keyword.trim()
            if (keyword.isEmpty()) {
                ContactSearchUserOutput(items = emptyList())
            } else {
                // 环信 IM SDK 不提供全局用户搜索，默认按精确 userId 构造候选，宿主可 override 接入业务搜索
                val cached = DataLayer.getUser(keyword)
                val user = cached ?: User(userId = keyword)
                ContactSearchUserOutput(items = listOf(user))
            }
        }

        EmKit.register(Ops.contactSendRequest) { input: ContactSendRequestInput, _: OpContext ->
            awaitCallback { cb ->
                emClient.contactManager().asyncAddContact(input.userId, input.reason ?: "", cb)
            }
        }

        EmKit.register(Ops.contactLoadRequests) { _: Unit, _: OpContext ->
            ContactLoadRequestsOutput(items = DataLayer.contactRequests.value)
        }

        EmKit.register(Ops.contactAcceptRequest) { input: ContactAcceptRequestInput, _: OpContext ->
            awaitCallback { cb ->
                emClient.contactManager().asyncAcceptInvitation(input.userId, cb)
            }
            DataLayer.updateContactRequestStatus(input.userId, ContactRequestStatus.ACCEPTED)
            DataLayer.upsertContact(DataLayer.getUser(input.userId) ?: User(userId = input.userId))
        }

        EmKit.register(Ops.contactDeclineRequest) { input: ContactDeclineRequestInput, _: OpContext ->
            awaitCallback { cb ->
                emClient.contactManager().asyncDeclineInvitation(input.userId, cb)
            }
            DataLayer.updateContactRequestStatus(input.userId, ContactRequestStatus.DECLINED)
        }

        EmKit.register(Ops.contactRemove) { input: ContactRemoveInput, _: OpContext ->
            awaitCallback { cb ->
                emClient.contactManager().asyncDeleteContact(input.userId, cb)
            }
            DataLayer.removeContact(input.userId)
        }
    }

    // ======================== 群组 Op ========================

    private fun registerGroupOps(emClient: EMClient) {
        EmKit.register(Ops.groupLoadJoined) { _: GroupLoadJoinedInput, _: OpContext ->
            // 环信 5.2.1 群列表由 SDK 同步至本地，通过 getAllGroups() 读取
            val sdkGroups: List<EMGroup> = emClient.groupManager().allGroups ?: emptyList()
            val groups = sdkGroups.map { it.toKitGroup() }
            DataLayer.upsertGroups(groups)
            GroupLoadJoinedOutput(items = groups, nextCursor = null)
        }

        EmKit.register(Ops.groupFetchInfo) { input: GroupFetchInfoInput, _: OpContext ->
            val sdkGroup: EMGroup = awaitValueCallback { cb ->
                emClient.groupManager().asyncGetGroupFromServer(input.groupId, cb)
            }
            val group = sdkGroup.toKitGroup()
            DataLayer.upsertGroup(group)
            DataLayer.setGroupMembers(input.groupId, sdkGroup.toKitMembers())
            GroupFetchInfoOutput(group = group)
        }

        EmKit.register(Ops.groupCreate) { input: GroupCreateInput, _: OpContext ->
            val configs = EMGroupConfigs().apply {
                maxUsers = 200
                isPublic = false
                allowInvites = input.allowMemberInvite
                inviteNeedConfirm = false
            }
            val sdkGroup: EMGroup = awaitValueCallback { cb ->
                emClient.groupManager().asyncCreateGroup(
                    input.name,
                    input.description ?: "",
                    "",
                    input.memberIds.toTypedArray(),
                    "",
                    configs,
                    cb
                )
            }
            val group = sdkGroup.toKitGroup()
            DataLayer.upsertGroup(group)
            DataLayer.setGroupMembers(group.groupId, sdkGroup.toKitMembers())
            GroupCreateOutput(groupId = group.groupId)
        }

        EmKit.register(Ops.groupUpdateInfo) { input: GroupUpdateInfoInput, _: OpContext ->
            if (input.name != null) {
                awaitCallback { cb ->
                    emClient.groupManager().asyncChangeGroupName(input.groupId, input.name, cb)
                }
            }
            if (input.description != null) {
                awaitCallback { cb ->
                    emClient.groupManager().asyncChangeGroupDescription(input.groupId, input.description, cb)
                }
            }
            if (input.announcement != null) {
                awaitCallback { cb ->
                    emClient.groupManager().asyncUpdateGroupAnnouncement(input.groupId, input.announcement, cb)
                }
            }
            // 更新后回拉最新群资料写入数据层
            val sdkGroup: EMGroup = awaitValueCallback { cb ->
                emClient.groupManager().asyncGetGroupFromServer(input.groupId, cb)
            }
            DataLayer.upsertGroup(sdkGroup.toKitGroup())
        }

        EmKit.register(Ops.groupLoadMembers) { input: GroupLoadMembersInput, _: OpContext ->
            val cursorResult: EMCursorResult<String> = awaitValueCallback { cb ->
                emClient.groupManager().asyncFetchGroupMembers(input.groupId, input.cursor ?: "", 50, cb)
            }
            val sdkGroup = emClient.groupManager().getGroup(input.groupId)
            val ownerId = sdkGroup?.owner
            val admins = sdkGroup?.adminList?.toSet() ?: emptySet()

            val resultMap = LinkedHashMap<String, GroupMember>()
            if (input.cursor.isNullOrEmpty() && !ownerId.isNullOrEmpty()) {
                resultMap[ownerId] = GroupMember(input.groupId, ownerId, GroupMemberRole.OWNER)
            }
            admins.forEach { a ->
                if (!resultMap.containsKey(a)) {
                    resultMap[a] = GroupMember(input.groupId, a, GroupMemberRole.ADMIN)
                }
            }
            cursorResult.data?.forEach { uid ->
                if (!resultMap.containsKey(uid)) {
                    resultMap[uid] = GroupMember(input.groupId, uid, GroupMemberRole.MEMBER)
                }
            }

            val items = resultMap.values.toList()
            val merged = if (input.cursor.isNullOrEmpty()) {
                items
            } else {
                (DataLayer.getGroupMembers(input.groupId) + items).distinctBy { it.userId }
            }
            DataLayer.setGroupMembers(input.groupId, merged)
            GroupLoadMembersOutput(
                items = items,
                nextCursor = cursorResult.cursor?.takeIf { it.isNotEmpty() }
            )
        }

        EmKit.register(Ops.groupAddMembers) { input: GroupAddMembersInput, _: OpContext ->
            awaitCallback { cb ->
                emClient.groupManager().asyncAddUsersToGroup(input.groupId, input.userIds.toTypedArray(), cb)
            }
            val existing = DataLayer.getGroupMembers(input.groupId).toMutableList()
            for (uid in input.userIds) {
                if (existing.none { it.userId == uid }) {
                    existing.add(GroupMember(input.groupId, uid, GroupMemberRole.MEMBER))
                }
            }
            DataLayer.setGroupMembers(input.groupId, existing)
        }

        EmKit.register(Ops.groupRemoveMembers) { input: GroupRemoveMembersInput, _: OpContext ->
            awaitCallback { cb ->
                emClient.groupManager().asyncRemoveUsersFromGroup(input.groupId, input.userIds, cb)
            }
            val remaining = DataLayer.getGroupMembers(input.groupId).filterNot { it.userId in input.userIds }
            DataLayer.setGroupMembers(input.groupId, remaining)
        }

        EmKit.register(Ops.groupSetAdmin) { input: GroupSetAdminInput, _: OpContext ->
            if (input.admin) {
                awaitValueCallback<EMGroup> { cb ->
                    emClient.groupManager().asyncAddGroupAdmin(input.groupId, input.userId, cb)
                }
            } else {
                awaitValueCallback<EMGroup> { cb ->
                    emClient.groupManager().asyncRemoveGroupAdmin(input.groupId, input.userId, cb)
                }
            }
            val updated = DataLayer.getGroupMembers(input.groupId).map { m ->
                if (m.userId == input.userId) {
                    m.copy(role = if (input.admin) GroupMemberRole.ADMIN else GroupMemberRole.MEMBER)
                } else m
            }
            DataLayer.setGroupMembers(input.groupId, updated)
        }

        EmKit.register(Ops.groupLeave) { input: GroupLeaveInput, _: OpContext ->
            awaitCallback { cb ->
                emClient.groupManager().asyncLeaveGroup(input.groupId, cb)
            }
            DataLayer.removeGroup(input.groupId)
            DataLayer.removeConversation(ConversationType.GROUP, input.groupId)
        }

        EmKit.register(Ops.groupDestroy) { input: GroupDestroyInput, _: OpContext ->
            awaitCallback { cb ->
                emClient.groupManager().asyncDestroyGroup(input.groupId, cb)
            }
            DataLayer.removeGroup(input.groupId)
            DataLayer.removeConversation(ConversationType.GROUP, input.groupId)
        }

        EmKit.register(Ops.groupTransferOwner) { input: GroupTransferOwnerInput, _: OpContext ->
            awaitValueCallback<EMGroup> { cb ->
                emClient.groupManager().asyncChangeOwner(input.groupId, input.newOwnerId, cb)
            }
            val updated = DataLayer.getGroupMembers(input.groupId).map { m ->
                when (m.userId) {
                    input.newOwnerId -> m.copy(role = GroupMemberRole.OWNER)
                    else -> if (m.role == GroupMemberRole.OWNER) m.copy(role = GroupMemberRole.MEMBER) else m
                }
            }
            DataLayer.setGroupMembers(input.groupId, updated)
        }
    }

    // ======================== 群话题 Op ========================

    private fun registerThreadOps(emClient: EMClient) {
        // 基于群消息创建子区话题
        EmKit.register(Ops.threadCreate) { input: ThreadCreateInput, _: OpContext ->
            val sdkThread: EMChatThread = awaitValueCallback { cb ->
                emClient.chatThreadManager().createChatThread(
                    input.groupId,
                    input.messageId,
                    input.name,
                    cb
                )
            }
            val info = sdkThread.toKitThreadInfo()
            DataLayer.upsertThread(info)
            EmKit.emitEvent(
                EventNames.THREAD_CHANGED,
                ThreadChangedPayload(groupId = info.parentId, threadId = info.threadId, eventType = "create")
            )
            ThreadCreateOutput(thread = info)
        }

        // 分页拉取群组下的话题列表
        EmKit.register(Ops.threadLoadList) { input: ThreadLoadListInput, _: OpContext ->
            val limit = if (input.limit > 0) input.limit else 20
            val cursorResult: EMCursorResult<EMChatThread> = awaitValueCallback { cb ->
                emClient.chatThreadManager().getChatThreadsFromServer(
                    input.groupId,
                    limit,
                    input.cursor ?: "",
                    cb
                )
            }
            val items = cursorResult.data?.map { it.toKitThreadInfo() }.orEmpty()
            DataLayer.upsertThreads(input.groupId, items)
            ThreadLoadListOutput(
                items = items,
                nextCursor = cursorResult.cursor?.takeIf { it.isNotEmpty() }
            )
        }

        // 拉取单个话题详情
        EmKit.register(Ops.threadFetchDetail) { input: ThreadFetchDetailInput, _: OpContext ->
            val sdkThread: EMChatThread = awaitValueCallback { cb ->
                emClient.chatThreadManager().getChatThreadFromServer(input.threadId, cb)
            }
            val info = sdkThread.toKitThreadInfo()
            DataLayer.upsertThread(info)
            ThreadFetchDetailOutput(thread = info)
        }

        // 修改话题名称
        EmKit.register(Ops.threadUpdateName) { input: ThreadUpdateNameInput, _: OpContext ->
            awaitCallback { cb ->
                emClient.chatThreadManager().updateChatThreadName(input.threadId, input.name, cb)
            }
            DataLayer.getThread(input.threadId)?.let { old ->
                val updated = old.copy(threadName = input.name)
                DataLayer.upsertThread(updated)
                EmKit.emitEvent(
                    EventNames.THREAD_CHANGED,
                    ThreadChangedPayload(groupId = updated.parentId, threadId = updated.threadId, eventType = "update")
                )
            }
        }

        // 退出话题
        EmKit.register(Ops.threadLeave) { input: ThreadLeaveInput, _: OpContext ->
            awaitCallback { cb ->
                emClient.chatThreadManager().leaveChatThread(input.threadId, cb)
            }
            val existing = DataLayer.getThread(input.threadId)
            if (existing != null) {
                EmKit.emitEvent(
                    EventNames.THREAD_CHANGED,
                    ThreadChangedPayload(groupId = existing.parentId, threadId = existing.threadId, eventType = "leave")
                )
            }
        }

        // 解散话题
        EmKit.register(Ops.threadDestroy) { input: ThreadDestroyInput, _: OpContext ->
            val existing = DataLayer.getThread(input.threadId)
            awaitCallback { cb ->
                emClient.chatThreadManager().destroyChatThread(input.threadId, cb)
            }
            if (existing != null) {
                DataLayer.removeThread(existing.parentId, existing.threadId)
                EmKit.emitEvent(
                    EventNames.THREAD_CHANGED,
                    ThreadChangedPayload(groupId = existing.parentId, threadId = existing.threadId, eventType = "destroy")
                )
            }
        }
    }

    // ======================== SDK 事件监听 ========================

    private fun attachSdkListeners(emClient: EMClient, cfg: KitConfig) {
        // 先移除旧监听，避免重复 setup 产生多重回调
        sdkConnectionListener?.let { emClient.removeConnectionListener(it) }
        sdkMessageListener?.let { emClient.chatManager()?.removeMessageListener(it) }
        sdkConversationListener?.let { emClient.chatManager()?.removeConversationListener(it) }
        sdkContactListener?.let { emClient.contactManager()?.removeContactListener(it) }
        sdkGroupListener?.let { emClient.groupManager()?.removeGroupChangeListener(it) }
        sdkThreadListener?.let { emClient.chatThreadManager()?.removeChatThreadChangeListener(it) }

        val connListener = object : EMConnectionListener {
            override fun onConnected() {
                val state = ConnectionState.CONNECTED
                connectionListeners.toList().forEach { it(state) }
                EmKit.emitEvent(EventNames.CONNECTION_CHANGED, ConnectionChangedPayload(state))
                reconnectReconcile(emClient)
            }

            override fun onDisconnected(errorCode: Int) {
                val state = ConnectionState.DISCONNECTED
                connectionListeners.toList().forEach { it(state) }
                EmKit.emitEvent(EventNames.CONNECTION_CHANGED, ConnectionChangedPayload(state))
            }

            override fun onTokenWillExpire() {
                EmKit.emitEvent(EventNames.AUTH_TOKEN_WILL_EXPIRE)
                val uid = emClient.currentUser ?: return
                sdkScope.launch {
                    runCatching {
                        val newToken = cfg.tokenProvider(uid)
                        awaitCallback { cb -> emClient.renewToken(newToken, cb) }
                    }
                }
            }

            override fun onTokenExpired() {
                EmKit.emitEvent(EventNames.AUTH_TOKEN_EXPIRED)
            }

            override fun onOfflineMessageSyncFinish() {
                reconnectReconcile(emClient)
            }

            override fun onDataSyncFinish(
                type: EMOptions.EMDataSyncType?,
                errorCode: Int
            ) {
                when (type) {
                    EMOptions.EMDataSyncType.CONVERSATIONS -> {
                        val convList = emClient.chatManager()?.allConversationsBySort
                            ?.map { it.toKitConversation() } ?: emptyList()
                        DataLayer.upsertConversationList(convList)
                    }
                    EMOptions.EMDataSyncType.CONTACTS -> {
                        // 环信 5.2.1 SDK 完成服务端联系人自动同步后，立即拉取联系人与服务端昵称刷新通讯录
                        if (errorCode == 0) {
                            sdkScope.launch {
                                runCatching {
                                    if (EmKit.hasOp(Ops.contactLoadList)) {
                                        EmKit.run(Ops.contactLoadList, Unit)
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }
        sdkConnectionListener = connListener
        emClient.addConnectionListener(connListener)

        val msgListener = object : EMMessageListener {
            override fun onMessageReceived(messages: List<EMMessage>) {
                sdkScope.launch {
                    for (sdkMsg in messages) {
                        val convType = when (sdkMsg.chatType) {
                            EMMessage.ChatType.GroupChat -> ConversationType.GROUP
                            else -> ConversationType.SINGLE
                        }
                        val rawKitMsg = sdkMsg.toKitMessage(convType)
                        // 经过接收后中间件（返回 null 表示过滤）
                        val kitMsg = EmKit.runAfterReceive(rawKitMsg) ?: continue
                        DataLayer.upsertMessage(kitMsg)

                        // 若该会话正处于打开状态，自动清零未读数
                        val key = DataLayer.conversationKey(convType, sdkMsg.conversationId())
                        if (DataLayer.activeConversationKey == key) {
                            emClient.chatManager().asyncClearConversationUnreadMessageCount(
                                sdkMsg.conversationId(),
                                object : EMCallBack {
                                    override fun onSuccess() {
                                        DataLayer.updateConversationUnread(convType, sdkMsg.conversationId(), 0)
                                    }
                                    override fun onError(code: Int, msg: String?) {}
                                }
                            )
                        } else {
                            val conv = emClient.chatManager()
                                .getConversation(sdkMsg.conversationId(), convType.toSdkType())
                            val unread = conv?.unreadMsgCount ?: 0
                            DataLayer.updateConversationUnread(convType, sdkMsg.conversationId(), unread)
                        }

                        // 更新会话最后一条消息摘要
                        emClient.chatManager()
                            .getConversation(sdkMsg.conversationId(), convType.toSdkType())
                            ?.let { DataLayer.upsertConversation(it.toKitConversation()) }
                    }
                }
            }

            override fun onMessageRecalledWithExt(recallMessageInfo: List<EMRecallMessageInfo>) {
                for (info in recallMessageInfo) {
                    val recalledId = info.recallMessageId ?: info.recallMessage?.msgId
                    if (!recalledId.isNullOrEmpty()) {
                        DataLayer.removeMessageById(recalledId)
                    }
                }
            }

            override fun onMessageContentChanged(
                messageModified: EMMessage,
                operatorId: String,
                operationTime: Long
            ) {
                val convType = if (messageModified.chatType == EMMessage.ChatType.GroupChat) {
                    ConversationType.GROUP
                } else {
                    ConversationType.SINGLE
                }
                val editedAt = if (operationTime > 0L) millisToEpochSeconds(operationTime) else nowEpochSeconds()
                val newText = (messageModified.body as? EMTextMessageBody)?.message.orEmpty()
                val kitMsg = messageModified.toKitMessage(convType).copy(
                    text = newText,
                    isEdited = true,
                    editedAt = editedAt
                )
                DataLayer.upsertMessage(kitMsg)
                DataLayer.updateMessageEdited(kitMsg.messageId, newText, editedAt)
                EmKit.emitEvent(
                    EventNames.MESSAGE_EDITED,
                    MessageEditedPayload(
                        conversationId = kitMsg.conversationId,
                        messageId = kitMsg.messageId,
                        text = newText,
                        editedAt = editedAt
                    )
                )
            }

            override fun onMessagePinChanged(
                messageId: String,
                conversationId: String,
                pinOperation: EMMessagePinInfo.PinOperation,
                pinInfo: EMMessagePinInfo
            ) {
                val pinned = pinOperation == EMMessagePinInfo.PinOperation.PIN
                val operatorId = runCatching { pinInfo.operatorId() }.getOrDefault("")
                val ts = runCatching { pinInfo.pinTime() }.getOrDefault(0L)
                    .let { if (it > 0L) millisToEpochSeconds(it) else nowEpochSeconds() }
                if (pinned) {
                    DataLayer.addPinnedMessage(
                        PinnedMessageInfo(
                            messageId = messageId,
                            conversationId = conversationId,
                            operatorId = operatorId,
                            pinnedAt = ts
                        )
                    )
                } else {
                    DataLayer.removePinnedMessage(conversationId, messageId)
                }
                EmKit.emitEvent(
                    EventNames.MESSAGE_PINNED_CHANGED,
                    MessagePinnedChangedPayload(
                        conversationId = conversationId,
                        messageId = messageId,
                        pinned = pinned,
                        operatorId = operatorId,
                        timestamp = ts
                    )
                )
            }

            override fun onReactionChanged(messageReactionChangeList: List<EMMessageReactionChange>) {
                for (change in messageReactionChangeList) {
                    val msgId = change.messageId ?: continue
                    val convId = change.conversionID ?: DataLayer.findMessage(msgId)?.conversationId.orEmpty()
                    val items = change.messageReactionList?.map { it.toKitReaction() }.orEmpty()
                    DataLayer.setMessageReactions(msgId, items)
                    EmKit.emitEvent(
                        EventNames.MESSAGE_REACTION_CHANGED,
                        MessageReactionChangedPayload(
                            conversationId = convId,
                            messageId = msgId,
                            reactions = items
                        )
                    )
                }
            }
        }
        sdkMessageListener = msgListener
        emClient.chatManager()?.addMessageListener(msgListener)

        val convListener = object : EMConversationListener {
            override fun onConversationUpdate() {
                val convList = emClient.chatManager()?.allConversationsBySort
                    ?.map { it.toKitConversation() } ?: emptyList()
                DataLayer.upsertConversationList(convList)
            }
        }
        sdkConversationListener = convListener
        emClient.chatManager()?.addConversationListener(convListener)

        val contactListener = object : EMContactListener {
            override fun onContactAdded(username: String) {
                DataLayer.upsertContact(DataLayer.getUser(username) ?: User(userId = username))
            }

            override fun onContactDeleted(username: String) {
                DataLayer.removeContact(username)
            }

            override fun onContactInvited(username: String, reason: String?) {
                val cached = DataLayer.getUser(username)
                DataLayer.upsertContactRequest(
                    ContactRequest(
                        userId = username,
                        nickname = cached?.nickname,
                        avatarUrl = cached?.avatarUrl,
                        reason = reason,
                        timestamp = nowEpochSeconds(),
                        status = ContactRequestStatus.PENDING
                    )
                )
            }

            override fun onFriendRequestAccepted(username: String) {
                DataLayer.updateContactRequestStatus(username, ContactRequestStatus.ACCEPTED)
                DataLayer.upsertContact(DataLayer.getUser(username) ?: User(userId = username))
            }

            override fun onFriendRequestDeclined(username: String) {
                DataLayer.updateContactRequestStatus(username, ContactRequestStatus.DECLINED)
            }
        }
        sdkContactListener = contactListener
        emClient.contactManager()?.setContactListener(contactListener)

        val groupListener = object : EMGroupChangeListener {
            override fun onInvitationReceived(groupId: String, groupName: String?, inviter: String?, reason: String?) {}
            override fun onRequestToJoinReceived(groupId: String, groupName: String?, applicant: String?, reason: String?) {}
            override fun onRequestToJoinAccepted(groupId: String, groupName: String?, accepter: String?) {}
            override fun onRequestToJoinDeclined(
                groupId: String,
                groupName: String?,
                decliner: String?,
                reason: String?,
                applicant: String?
            ) {}
            override fun onInvitationAccepted(groupId: String, invitee: String?, reason: String?) {}
            override fun onInvitationDeclined(groupId: String, invitee: String?, reason: String?) {}
            override fun onUserRemoved(groupId: String, groupName: String?) {
                DataLayer.removeGroup(groupId)
            }
            override fun onGroupDestroyed(groupId: String, groupName: String?) {
                DataLayer.removeGroup(groupId)
            }
            override fun onAutoAcceptInvitationFromGroup(groupId: String, inviter: String?, inviteMessage: String?) {
                emClient.groupManager().getGroup(groupId)?.let { DataLayer.upsertGroup(it.toKitGroup()) }
            }
            override fun onMuteListAdded(groupId: String, mutes: MutableList<String>?, muteExpire: Long) {}
            override fun onMuteListRemoved(groupId: String, mutes: MutableList<String>?) {}
            override fun onWhiteListAdded(groupId: String, whitelist: MutableList<String>?) {}
            override fun onWhiteListRemoved(groupId: String, whitelist: MutableList<String>?) {}
            override fun onAllMemberMuteStateChanged(groupId: String, isMuted: Boolean) {}
            override fun onAdminAdded(groupId: String, administrator: String) {
                val updated = DataLayer.getGroupMembers(groupId).map {
                    if (it.userId == administrator) it.copy(role = GroupMemberRole.ADMIN) else it
                }
                DataLayer.setGroupMembers(groupId, updated)
            }
            override fun onAdminRemoved(groupId: String, administrator: String) {
                val updated = DataLayer.getGroupMembers(groupId).map {
                    if (it.userId == administrator) it.copy(role = GroupMemberRole.MEMBER) else it
                }
                DataLayer.setGroupMembers(groupId, updated)
            }
            override fun onOwnerChanged(groupId: String, newOwner: String, oldOwner: String) {
                val updated = DataLayer.getGroupMembers(groupId).map {
                    when (it.userId) {
                        newOwner -> it.copy(role = GroupMemberRole.OWNER)
                        oldOwner -> it.copy(role = GroupMemberRole.MEMBER)
                        else -> it
                    }
                }
                DataLayer.setGroupMembers(groupId, updated)
            }
            override fun onMembersJoined(groupId: String, members: List<String>) {
                val existing = DataLayer.getGroupMembers(groupId).toMutableList()
                var changed = false
                for (member in members) {
                    if (existing.none { it.userId == member }) {
                        existing.add(GroupMember(groupId, member, GroupMemberRole.MEMBER))
                        changed = true
                    }
                }
                if (changed) {
                    DataLayer.setGroupMembers(groupId, existing)
                }
            }
            override fun onMembersExited(groupId: String, members: List<String>) {
                val exitedSet = members.toSet()
                DataLayer.setGroupMembers(
                    groupId,
                    DataLayer.getGroupMembers(groupId).filterNot { it.userId in exitedSet }
                )
            }
            override fun onAnnouncementChanged(groupId: String, announcement: String?) {
                val current = DataLayer.groups.value.find { it.groupId == groupId } ?: return
                DataLayer.upsertGroup(current.copy(announcement = announcement))
            }
            override fun onSharedFileAdded(groupId: String, sharedFile: EMMucSharedFile?) {}
            override fun onSharedFileDeleted(groupId: String, fileId: String?) {}
        }
        sdkGroupListener = groupListener
        emClient.groupManager()?.addGroupChangeListener(groupListener)

        // 群话题变更监听（创建 / 更新 / 解散 / 成员被移除）
        val threadListener = object : EMChatThreadChangeListener {
            override fun onChatThreadCreated(event: EMChatThreadEvent) {
                val thread = event.chatThread?.toKitThreadInfo() ?: return
                DataLayer.upsertThread(thread)
                EmKit.emitEvent(
                    EventNames.THREAD_CHANGED,
                    ThreadChangedPayload(groupId = thread.parentId, threadId = thread.threadId, eventType = "create")
                )
            }

            override fun onChatThreadUpdated(event: EMChatThreadEvent) {
                val thread = event.chatThread?.toKitThreadInfo() ?: return
                DataLayer.upsertThread(thread)
                EmKit.emitEvent(
                    EventNames.THREAD_CHANGED,
                    ThreadChangedPayload(groupId = thread.parentId, threadId = thread.threadId, eventType = "update")
                )
            }

            override fun onChatThreadDestroyed(event: EMChatThreadEvent) {
                val thread = event.chatThread?.toKitThreadInfo() ?: return
                DataLayer.removeThread(thread.parentId, thread.threadId)
                EmKit.emitEvent(
                    EventNames.THREAD_CHANGED,
                    ThreadChangedPayload(groupId = thread.parentId, threadId = thread.threadId, eventType = "destroy")
                )
            }

            override fun onChatThreadUserRemoved(event: EMChatThreadEvent) {
                val thread = event.chatThread?.toKitThreadInfo() ?: return
                EmKit.emitEvent(
                    EventNames.THREAD_CHANGED,
                    ThreadChangedPayload(groupId = thread.parentId, threadId = thread.threadId, eventType = "userRemoved")
                )
            }
        }
        sdkThreadListener = threadListener
        emClient.chatThreadManager()?.addChatThreadChangeListener(threadListener)
    }

    /** 重连或离线同步完成后刷新会话列表与当前打开的聊天窗口 */
    private fun reconnectReconcile(emClient: EMClient) {
        val convList = emClient.chatManager()?.allConversationsBySort
            ?.map { it.toKitConversation() } ?: emptyList()
        DataLayer.upsertConversationList(convList)

        val activeKey = DataLayer.activeConversationKey ?: return
        val parts = activeKey.split(":", limit = 2)
        if (parts.size != 2) return
        val convType = ConversationType.values().find { it.value == parts[0] } ?: return
        val convId = parts[1]
        val conv = emClient.chatManager()?.getConversation(convId, convType.toSdkType(), true) ?: return
        val sdkMessages = conv.loadMoreMsgFromDB("", 20, EMConversation.EMSearchDirection.UP)
        val kitMessages = sdkMessages.map { it.toKitMessage(convType) }
        val existing = DataLayer.getWindow(convType, convId).toMutableList()
        for (m in kitMessages) {
            val idx = existing.indexOfFirst { it.messageId == m.messageId }
            if (idx >= 0) existing[idx] = m else existing.add(m)
        }
        DataLayer.setWindow(convType, convId, existing)
    }
}
