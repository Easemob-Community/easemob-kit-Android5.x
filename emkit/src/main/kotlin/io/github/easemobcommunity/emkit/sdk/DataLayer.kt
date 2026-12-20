package io.github.easemobcommunity.emkit.sdk

import com.hyphenate.EMCallBack
import com.hyphenate.EMValueCallBack
import com.hyphenate.chat.EMConversation
import com.hyphenate.chat.EMCustomMessageBody
import com.hyphenate.chat.EMFileMessageBody
import com.hyphenate.chat.EMGroup
import com.hyphenate.chat.EMImageMessageBody
import com.hyphenate.chat.EMLocationMessageBody
import com.hyphenate.chat.EMMessage
import com.hyphenate.chat.EMNormalFileMessageBody
import com.hyphenate.chat.EMTextMessageBody
import com.hyphenate.chat.EMVideoMessageBody
import com.hyphenate.chat.EMVoiceMessageBody
import io.github.easemobcommunity.emkit.catalog.Attachment
import io.github.easemobcommunity.emkit.catalog.ContactRequest
import io.github.easemobcommunity.emkit.catalog.ContactRequestStatus
import io.github.easemobcommunity.emkit.catalog.Conversation
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.Group
import io.github.easemobcommunity.emkit.catalog.GroupMember
import io.github.easemobcommunity.emkit.catalog.GroupMemberRole
import io.github.easemobcommunity.emkit.catalog.Location
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageDirection
import io.github.easemobcommunity.emkit.catalog.MessageStatus
import io.github.easemobcommunity.emkit.catalog.MessageType
import io.github.easemobcommunity.emkit.catalog.MessageTypeIds
import io.github.easemobcommunity.emkit.catalog.User
import io.github.easemobcommunity.emkit.catalog.UserCard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/**
 * 环信 UIKit 内存数据层。
 * 环信 SDK 自身维护 SQLite 持久化，本层负责：
 * - 以 StateFlow 驱动 Compose / View 界面响应式刷新；
 * - 按实体主键幂等写入，确保拦截器回写与 SDK 异步回调不会产生重复条目；
 * - 维护发送中消息的 localId → 服务端 messageId 平滑升级。
 */
object DataLayer {

    // ---- 会话列表 ----
    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    // ---- 消息窗口：conversationKey -> 有序消息列表 ----
    // conversationKey 格式："${type.value}:${conversationId}"
    private val _messageWindows = MutableStateFlow<Map<String, List<Message>>>(emptyMap())
    val messageWindows: StateFlow<Map<String, List<Message>>> = _messageWindows.asStateFlow()

    // ---- 联系人列表 ----
    private val _contacts = MutableStateFlow<List<User>>(emptyList())
    val contacts: StateFlow<List<User>> = _contacts.asStateFlow()

    // ---- 好友申请列表（按 userId 去重，保留最新） ----
    private val _contactRequests = MutableStateFlow<List<ContactRequest>>(emptyList())
    val contactRequests: StateFlow<List<ContactRequest>> = _contactRequests.asStateFlow()

    // ---- 群组列表 ----
    private val _groups = MutableStateFlow<List<Group>>(emptyList())
    val groups: StateFlow<List<Group>> = _groups.asStateFlow()

    // ---- 群成员映射：groupId -> 成员列表 ----
    private val _groupMembers = MutableStateFlow<Map<String, List<GroupMember>>>(emptyMap())
    val groupMembers: StateFlow<Map<String, List<GroupMember>>> = _groupMembers.asStateFlow()

    // ---- 用户资料缓存：userId -> User ----
    private val _users = MutableStateFlow<Map<String, User>>(emptyMap())
    val users: StateFlow<Map<String, User>> = _users.asStateFlow()

    // ---- 附件发送上传实时进度：localId / messageId -> 0..100 ----
    private val _uploadProgressFlow = MutableStateFlow<Map<String, Int>>(emptyMap())
    val uploadProgressFlow: StateFlow<Map<String, Int>> = _uploadProgressFlow.asStateFlow()

    // 本地 id -> 服务端 id 映射表
    private val localToServerId = mutableMapOf<String, String>()

    // 当前正在打开的会话键，用于在线收消息时自动清零未读数
    @Volatile
    var activeConversationKey: String? = null

    /** 清空全部内存状态（登出或切换账号时调用） */
    fun reset() {
        _conversations.value = emptyList()
        _messageWindows.value = emptyMap()
        _contacts.value = emptyList()
        _contactRequests.value = emptyList()
        _groups.value = emptyList()
        _groupMembers.value = emptyMap()
        _users.value = emptyMap()
        _uploadProgressFlow.value = emptyMap()
        localToServerId.clear()
        activeConversationKey = null
    }

    /** 更新指定附件消息的上传实时进度（自动钳位到 0..100） */
    fun updateUploadProgress(messageId: String, progress: Int) {
        if (messageId.isBlank()) return
        val clamped = progress.coerceIn(0, 100)
        // 若当前值未变化则跳过写入，减少不必要的重组
        if (_uploadProgressFlow.value[messageId] == clamped) return
        _uploadProgressFlow.value = _uploadProgressFlow.value + (messageId to clamped)
    }

    /** 清理指定附件消息的上传进度（发送成功或失败后调用） */
    fun clearUploadProgress(messageId: String) {
        if (messageId.isBlank()) return
        if (!_uploadProgressFlow.value.containsKey(messageId)) return
        _uploadProgressFlow.value = _uploadProgressFlow.value - messageId
    }

    /** 构造会话主键 */
    fun conversationKey(type: ConversationType, conversationId: String): String =
        "${type.value}:$conversationId"

    // ======================== 会话操作 ========================

    /** 批量幂等写入会话列表，并按置顶优先 + 最近消息时间降序排列 */
    fun upsertConversationList(list: List<Conversation>) {
        val current = _conversations.value
            .associateBy { conversationKey(it.type, it.conversationId) }
            .toMutableMap()
        for (c in list) {
            val key = conversationKey(c.type, c.conversationId)
            val old = current[key]
            // 保留已有的免打扰与显示名称信息（如果新对象未携带）
            current[key] = if (old != null) {
                c.copy(
                    isMuted = c.isMuted || old.isMuted,
                    name = c.name ?: old.name,
                    avatarUrl = c.avatarUrl ?: old.avatarUrl
                )
            } else c
        }
        _conversations.value = sortConversations(current.values.toList())
    }

    /** 写入或更新单条会话 */
    fun upsertConversation(conv: Conversation) {
        val current = _conversations.value
            .associateBy { conversationKey(it.type, it.conversationId) }
            .toMutableMap()
        current[conversationKey(conv.type, conv.conversationId)] = conv
        _conversations.value = sortConversations(current.values.toList())
    }

    /** 移除指定会话 */
    fun removeConversation(type: ConversationType, conversationId: String) {
        val key = conversationKey(type, conversationId)
        _conversations.value = _conversations.value.filterNot {
            conversationKey(it.type, it.conversationId) == key
        }
    }

    /** 更新指定会话未读数 */
    fun updateConversationUnread(type: ConversationType, conversationId: String, unread: Int) {
        val key = conversationKey(type, conversationId)
        val existing = _conversations.value.find { conversationKey(it.type, it.conversationId) == key }
        if (existing != null) {
            upsertConversation(existing.copy(unreadCount = unread))
        }
    }

    /** 更新指定会话置顶状态 */
    fun updateConversationPinned(type: ConversationType, conversationId: String, pinned: Boolean) {
        val key = conversationKey(type, conversationId)
        val existing = _conversations.value.find { conversationKey(it.type, it.conversationId) == key }
        if (existing != null) {
            upsertConversation(existing.copy(isPinned = pinned))
        }
    }

    /** 更新指定会话免打扰状态 */
    fun updateConversationMuted(type: ConversationType, conversationId: String, muted: Boolean) {
        val key = conversationKey(type, conversationId)
        val existing = _conversations.value.find { conversationKey(it.type, it.conversationId) == key }
        if (existing != null) {
            upsertConversation(existing.copy(isMuted = muted))
        }
    }

    private fun sortConversations(list: List<Conversation>): List<Conversation> {
        return list.sortedWith(
            compareByDescending<Conversation> { it.isPinned }
                .thenByDescending { it.lastMessageAt }
        )
    }

    // ======================== 消息窗口操作 ========================

    /**
     * 幂等写入单条消息，按 messageId 与 localId 去重。
     */
    fun upsertMessage(message: Message) {
        val key = conversationKey(message.conversationType, message.conversationId)
        val current = _messageWindows.value[key]?.toMutableList() ?: mutableListOf()

        val idx = current.indexOfFirst { existing ->
            existing.messageId == message.messageId ||
                existing.localId == message.messageId ||
                existing.messageId == message.localId ||
                (message.localId.isNotEmpty() && existing.localId == message.localId)
        }
        if (idx >= 0) {
            current[idx] = message
        } else {
            current.add(message)
        }
        _messageWindows.value = _messageWindows.value + (key to sortMessages(current))
    }

    /** 批量幂等写入消息 */
    fun upsertMessages(messages: List<Message>) {
        for (m in messages) upsertMessage(m)
    }

    /** 将本地发送占位消息升级为服务端确认消息，并消除任何重复条目 */
    fun promoteLocalToServer(localId: String, serverMessage: Message): Message {
        localToServerId[localId] = serverMessage.messageId
        val key = conversationKey(serverMessage.conversationType, serverMessage.conversationId)
        val current = _messageWindows.value[key]?.toMutableList() ?: mutableListOf()
        current.removeAll {
            it.messageId == localId || it.localId == localId || it.messageId == serverMessage.messageId
        }
        current.add(serverMessage)
        _messageWindows.value = _messageWindows.value + (key to sortMessages(current))
        return serverMessage
    }

    /** 从所有消息窗口中删除指定消息（用于删除或撤回） */
    fun removeMessageById(messageId: String) {
        val updated = _messageWindows.value.mapValues { (_, list) ->
            list.filterNot { it.messageId == messageId || it.localId == messageId }
        }
        _messageWindows.value = updated
    }

    /** 清空指定会话的消息窗口 */
    fun clearMessageWindow(type: ConversationType, conversationId: String) {
        val key = conversationKey(type, conversationId)
        _messageWindows.value = _messageWindows.value + (key to emptyList())
    }

    /** 查找内存中的指定消息 */
    fun findMessage(messageId: String): Message? {
        for (list in _messageWindows.value.values) {
            val found = list.find { it.messageId == messageId || it.localId == messageId }
            if (found != null) return found
        }
        return null
    }

    /** 获取指定会话的当前消息窗口 */
    fun getWindow(type: ConversationType, conversationId: String): List<Message> {
        val key = conversationKey(type, conversationId)
        return _messageWindows.value[key] ?: emptyList()
    }

    /** 直接覆盖设置指定会话的消息窗口 */
    fun setWindow(type: ConversationType, conversationId: String, messages: List<Message>) {
        val key = conversationKey(type, conversationId)
        _messageWindows.value = _messageWindows.value + (key to sortMessages(messages.toMutableList()))
    }

    private fun sortMessages(list: MutableList<Message>): List<Message> {
        val sending = list.filter { it.status == MessageStatus.SENDING }
        val confirmed = list.filter { it.status != MessageStatus.SENDING }
            .sortedWith(compareBy({ it.timestamp }, { it.messageId }))
        return confirmed + sending
    }

    // ======================== 联系人与好友申请 ========================

    /** 替换或更新联系人列表 */
    fun setContacts(list: List<User>) {
        _contacts.value = list.distinctBy { it.userId }.sortedBy { it.userId }
        upsertUsers(list)
    }

    /** 添加单个联系人 */
    fun upsertContact(user: User) {
        val current = _contacts.value.associateBy { it.userId }.toMutableMap()
        current[user.userId] = user
        _contacts.value = current.values.sortedBy { it.userId }
        upsertUsers(listOf(user))
    }

    /** 删除单个联系人 */
    fun removeContact(userId: String) {
        _contacts.value = _contacts.value.filterNot { it.userId == userId }
    }

    /** 写入或更新好友申请（同一 userId 只保留最新一条） */
    fun upsertContactRequest(request: ContactRequest) {
        val current = _contactRequests.value.associateBy { it.userId }.toMutableMap()
        current[request.userId] = request
        _contactRequests.value = current.values.sortedByDescending { it.timestamp }
    }

    /** 更新好友申请状态 */
    fun updateContactRequestStatus(userId: String, status: ContactRequestStatus) {
        val existing = _contactRequests.value.find { it.userId == userId } ?: return
        upsertContactRequest(existing.copy(status = status))
    }

    // ======================== 群组与群成员 ========================

    /** 批量更新群组列表 */
    fun upsertGroups(list: List<Group>) {
        val current = _groups.value.associateBy { it.groupId }.toMutableMap()
        for (g in list) {
            current[g.groupId] = g
        }
        _groups.value = current.values.sortedBy { it.name ?: it.groupId }
    }

    /** 写入或更新单个群组 */
    fun upsertGroup(group: Group) = upsertGroups(listOf(group))

    /** 移除指定群组 */
    fun removeGroup(groupId: String) {
        _groups.value = _groups.value.filterNot { it.groupId == groupId }
        _groupMembers.value = _groupMembers.value - groupId
    }

    /** 设置指定群组的成员列表 */
    fun setGroupMembers(groupId: String, members: List<GroupMember>) {
        _groupMembers.value = _groupMembers.value + (groupId to members.distinctBy { it.userId })
    }

    /** 获取指定群组的成员列表 */
    fun getGroupMembers(groupId: String): List<GroupMember> =
        _groupMembers.value[groupId] ?: emptyList()

    // ======================== 用户资料缓存 ========================

    /** 批量写入用户资料（宿主可主动调用以补充昵称与头像），并同步刷新已加载联系人列表中的对应资料 */
    fun upsertUsers(list: List<User>) {
        if (list.isEmpty()) return
        // 1. 写入用户资料缓存表
        val current = _users.value.toMutableMap()
        val updatedById = HashMap<String, User>(list.size)
        for (u in list) {
            current[u.userId] = u
            updatedById[u.userId] = u
        }
        _users.value = current

        // 2. 若联系人列表中存在对应 userId，同步刷新联系人资料以驱动通讯录 UI 重绘与重排
        val existingContacts = _contacts.value
        if (existingContacts.isNotEmpty()) {
            var changed = false
            val refreshed = existingContacts.map { contact ->
                val updated = updatedById[contact.userId]
                if (updated != null && updated != contact) {
                    changed = true
                    updated
                } else {
                    contact
                }
            }
            if (changed) {
                _contacts.value = refreshed
            }
        }
    }

    /** 获取单个用户资料 */
    fun getUser(userId: String): User? = _users.value[userId]
}

// ======================== SDK 类型转换工具 ========================

/** 毫秒时间戳转为秒级 Int，避免 Catalog 中 Int 时间戳溢出 */
fun millisToEpochSeconds(millis: Long): Int =
    if (millis > 10_000_000_000L) (millis / 1000L).toInt() else millis.toInt()

/** 当前秒级时间戳 */
fun nowEpochSeconds(): Int = (System.currentTimeMillis() / 1000L).toInt()

/** SDK 会话类型 -> Kit 会话类型 */
fun EMConversation.EMConversationType.toKitType(): ConversationType = when (this) {
    EMConversation.EMConversationType.GroupChat -> ConversationType.GROUP
    else -> ConversationType.SINGLE
}

/** Kit 会话类型 -> SDK 会话类型 */
fun ConversationType.toSdkType(): EMConversation.EMConversationType = when (this) {
    ConversationType.GROUP -> EMConversation.EMConversationType.GroupChat
    ConversationType.SINGLE -> EMConversation.EMConversationType.Chat
}

/** SDK EMMessage -> Kit Message（完整支持一期全部 7 种消息类型） */
fun EMMessage.toKitMessage(convType: ConversationType, overrideLocalId: String? = null): Message {
    val extMap = mutableMapOf<String, String>()
    try {
        ext()?.forEach { (k, v) ->
            if (v != null) extMap[k] = v.toString()
        }
    } catch (_: Exception) {
        // 忽略个别无法序列化的扩展字段
    }

    var kitType = MessageType.TEXT
    var textContent: String? = null
    var attachment: Attachment? = null
    var location: Location? = null
    var card: UserCard? = null

    when (type) {
        EMMessage.Type.TXT -> {
            kitType = MessageType.TEXT
            textContent = (body as? EMTextMessageBody)?.message
        }
        EMMessage.Type.IMAGE -> {
            kitType = MessageType.IMAGE
            val img = body as? EMImageMessageBody
            // 优先使用远程缩略图地址，若为空则回退至本地缩略图路径
            val thumbSource = img?.thumbnailUrl?.takeIf { it.isNotBlank() } ?: img?.thumbnailLocalPath()
            attachment = Attachment(
                remoteUrl = img?.remoteUrl,
                localPath = img?.localUrl,
                thumbnailUrl = thumbSource,
                fileName = img?.fileName,
                sizeBytes = img?.fileSize?.toInt(),
                width = img?.width,
                height = img?.height
            )
        }
        EMMessage.Type.VOICE -> {
            kitType = MessageType.VOICE
            val voice = body as? EMVoiceMessageBody
            attachment = Attachment(
                remoteUrl = voice?.remoteUrl,
                localPath = voice?.localUrl,
                fileName = voice?.fileName,
                sizeBytes = voice?.fileSize?.toInt(),
                durationMs = (voice?.length ?: 0) * 1000
            )
        }
        EMMessage.Type.VIDEO -> {
            kitType = MessageType.VIDEO
            val video = body as? EMVideoMessageBody
            // 优先保留远程缩略图 URL，若本地尚未回填远程地址则回退本地封面路径
            val thumbSource = video?.thumbnailUrl?.takeIf { it.isNotBlank() } ?: video?.localThumb
            attachment = Attachment(
                remoteUrl = video?.remoteUrl,
                localPath = video?.localUrl,
                thumbnailUrl = thumbSource,
                fileName = video?.fileName,
                sizeBytes = video?.videoFileLength?.toInt(),
                width = video?.thumbnailWidth,
                height = video?.thumbnailHeight,
                durationMs = (video?.duration ?: 0) * 1000
            )
        }
        EMMessage.Type.FILE -> {
            kitType = MessageType.FILE
            val file = body as? EMNormalFileMessageBody ?: body as? EMFileMessageBody
            attachment = Attachment(
                remoteUrl = file?.remoteUrl,
                localPath = file?.localUrl,
                fileName = file?.fileName,
                sizeBytes = (file as? EMNormalFileMessageBody)?.fileSize?.toInt()
            )
        }
        EMMessage.Type.LOCATION -> {
            kitType = MessageType.LOCATION
            val loc = body as? EMLocationMessageBody
            if (loc != null) {
                location = Location(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    name = loc.buildingName?.takeIf { it.isNotEmpty() },
                    address = loc.address?.takeIf { it.isNotEmpty() }
                )
            }
        }
        EMMessage.Type.CUSTOM -> {
            val custom = body as? EMCustomMessageBody
            if (custom?.event() == MessageTypeIds.USER_CARD) {
                kitType = MessageType.USER_CARD
                val params = custom.params ?: emptyMap()
                card = UserCard(
                    userId = params["uid"] ?: params["userId"] ?: "",
                    nickname = params["nickname"]?.takeIf { it.isNotEmpty() },
                    avatarUrl = params["avatar"]?.takeIf { it.isNotEmpty() }
                )
            } else {
                kitType = MessageType.TEXT
                textContent = "[自定义消息: ${custom?.event() ?: "unknown"}]"
            }
        }
        else -> {
            kitType = MessageType.TEXT
            textContent = "[暂不支持的消息类型]"
        }
    }

    val direction = if (direct() == EMMessage.Direct.SEND) {
        MessageDirection.SEND
    } else {
        MessageDirection.RECEIVE
    }

    val kitStatus = when (status()) {
        EMMessage.Status.SUCCESS -> if (direction == MessageDirection.SEND) MessageStatus.SENT else MessageStatus.RECEIVED
        EMMessage.Status.FAIL -> MessageStatus.FAILED
        EMMessage.Status.INPROGRESS, EMMessage.Status.CREATE -> MessageStatus.SENDING
        else -> MessageStatus.RECEIVED
    }

    return Message(
        messageId = msgId,
        localId = overrideLocalId ?: msgId,
        conversationId = conversationId(),
        conversationType = convType,
        from = from ?: "",
        to = to ?: "",
        type = kitType,
        text = textContent,
        attachment = attachment,
        location = location,
        card = card,
        timestamp = millisToEpochSeconds(msgTime),
        localTimestamp = millisToEpochSeconds(localTime()),
        status = kitStatus,
        direction = direction,
        ext = extMap
    )
}

/** SDK EMConversation -> Kit Conversation */
fun EMConversation.toKitConversation(): Conversation {
    val convType = type.toKitType()
    val lastMsg = lastMessage?.toKitMessage(convType)
    return Conversation(
        conversationId = conversationId(),
        type = convType,
        unreadCount = unreadMsgCount,
        lastMessage = lastMsg,
        lastMessageAt = lastMsg?.timestamp ?: 0,
        isPinned = isPinned,
        isMuted = false
    )
}

/** SDK EMGroup -> Kit Group */
fun EMGroup.toKitGroup(): Group = Group(
    groupId = groupId,
    name = groupName?.takeIf { it.isNotEmpty() },
    description = description?.takeIf { it.isNotEmpty() },
    announcement = announcement?.takeIf { it.isNotEmpty() },
    ownerId = owner?.takeIf { it.isNotEmpty() },
    memberCount = memberCount
)

/** 从 EMGroup 中提取已知成员（群主 + 管理员 + 普通成员） */
fun EMGroup.toKitMembers(): List<GroupMember> {
    val result = LinkedHashMap<String, GroupMember>()
    owner?.takeIf { it.isNotEmpty() }?.let {
        result[it] = GroupMember(groupId = groupId, userId = it, role = GroupMemberRole.OWNER)
    }
    adminList?.forEach { admin ->
        if (!result.containsKey(admin)) {
            result[admin] = GroupMember(groupId = groupId, userId = admin, role = GroupMemberRole.ADMIN)
        }
    }
    members?.forEach { m ->
        if (!result.containsKey(m)) {
            result[m] = GroupMember(groupId = groupId, userId = m, role = GroupMemberRole.MEMBER)
        }
    }
    return result.values.toList()
}

// ======================== Coroutine 桥接工具 ========================

/** 将环信 EMCallBack 桥接为 Kotlin 挂起函数 */
suspend fun awaitCallback(block: (EMCallBack) -> Unit) =
    suspendCoroutine<Unit> { cont ->
        block(object : EMCallBack {
            override fun onSuccess() = cont.resume(Unit)
            override fun onError(code: Int, msg: String?) =
                cont.resumeWithException(RuntimeException("SDK error $code: $msg"))
        })
    }

/** 将环信 EMValueCallBack<T> 桥接为 Kotlin 挂起函数 */
suspend fun <T> awaitValueCallback(block: (EMValueCallBack<T>) -> Unit): T =
    suspendCoroutine { cont ->
        block(object : EMValueCallBack<T> {
            override fun onSuccess(value: T) = cont.resume(value)
            override fun onError(code: Int, msg: String?) =
                cont.resumeWithException(RuntimeException("SDK error $code: $msg"))
        })
    }
