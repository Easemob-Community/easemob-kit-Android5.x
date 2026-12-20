package io.github.easemobcommunity.emkit.sdk

import com.hyphenate.EMCallBack
import com.hyphenate.EMValueCallBack
import com.hyphenate.chat.EMChatThread
import com.hyphenate.chat.EMCombineMessageBody
import com.hyphenate.chat.EMConversation
import com.hyphenate.chat.EMCustomMessageBody
import com.hyphenate.chat.EMFileMessageBody
import com.hyphenate.chat.EMGroup
import com.hyphenate.chat.EMImageMessageBody
import com.hyphenate.chat.EMLocationMessageBody
import com.hyphenate.chat.EMMessage
import com.hyphenate.chat.EMMessageReaction
import com.hyphenate.chat.EMNormalFileMessageBody
import com.hyphenate.chat.EMTextMessageBody
import com.hyphenate.chat.EMVideoMessageBody
import com.hyphenate.chat.EMVoiceMessageBody
import io.github.easemobcommunity.emkit.catalog.Attachment
import io.github.easemobcommunity.emkit.catalog.ChatThreadInfo
import io.github.easemobcommunity.emkit.catalog.CombineBody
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
import io.github.easemobcommunity.emkit.catalog.PinnedMessageInfo
import io.github.easemobcommunity.emkit.catalog.QuoteRef
import io.github.easemobcommunity.emkit.catalog.ReactionItem
import io.github.easemobcommunity.emkit.catalog.TranslationResult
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

    // ---- 二期：置顶消息表（conversationId -> 置顶信息列表，按 pinnedAt 降序） ----
    private val _pinnedMessages = MutableStateFlow<Map<String, List<PinnedMessageInfo>>>(emptyMap())
    val pinnedMessages: StateFlow<Map<String, List<PinnedMessageInfo>>> = _pinnedMessages.asStateFlow()

    // ---- 二期：表情回应表（messageId -> 回应汇总列表） ----
    private val _reactions = MutableStateFlow<Map<String, List<ReactionItem>>>(emptyMap())
    val reactions: StateFlow<Map<String, List<ReactionItem>>> = _reactions.asStateFlow()

    // ---- 二期：群话题表（groupId -> 话题列表；threadId -> 话题详情） ----
    private val _threads = MutableStateFlow<Map<String, List<ChatThreadInfo>>>(emptyMap())
    val threads: StateFlow<Map<String, List<ChatThreadInfo>>> = _threads.asStateFlow()

    private val _threadById = MutableStateFlow<Map<String, ChatThreadInfo>>(emptyMap())
    val threadById: StateFlow<Map<String, ChatThreadInfo>> = _threadById.asStateFlow()

    // ---- 二期：消息译文缓存（messageId -> TranslationResult） ----
    private val _translations = MutableStateFlow<Map<String, TranslationResult>>(emptyMap())
    val translations: StateFlow<Map<String, TranslationResult>> = _translations.asStateFlow()

    // ---- 二期插件交互共享状态 ----
    /** 各会话当前正在引用的原消息（conversationId -> Message） */
    private val _quotingMessages = MutableStateFlow<Map<String, Message>>(emptyMap())
    val quotingMessages: StateFlow<Map<String, Message>> = _quotingMessages.asStateFlow()

    /** 当前正在编辑的文本消息（非 null 时展示编辑弹窗） */
    private val _editingMessage = MutableStateFlow<Message?>(null)
    val editingMessage: StateFlow<Message?> = _editingMessage.asStateFlow()

    /** 各会话是否处于多选模式（conversationId -> Boolean） */
    private val _multiSelectActive = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val multiSelectActive: StateFlow<Map<String, Boolean>> = _multiSelectActive.asStateFlow()

    /** 各会话多选已勾选的消息 ID 集合（conversationId -> Set<messageId>） */
    private val _selectedMessageIds = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val selectedMessageIds: StateFlow<Map<String, Set<String>>> = _selectedMessageIds.asStateFlow()

    /** 滚动定位原消息请求（conversationId to targetMessageId，用于点击引用块回跳） */
    private val _scrollToMessageRequest = MutableStateFlow<Pair<String, String>?>(null)
    val scrollToMessageRequest: StateFlow<Pair<String, String>?> = _scrollToMessageRequest.asStateFlow()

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
        _pinnedMessages.value = emptyMap()
        _reactions.value = emptyMap()
        _threads.value = emptyMap()
        _threadById.value = emptyMap()
        _translations.value = emptyMap()
        _quotingMessages.value = emptyMap()
        _editingMessage.value = null
        _multiSelectActive.value = emptyMap()
        _selectedMessageIds.value = emptyMap()
        _scrollToMessageRequest.value = null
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

    // ======================== 二期：消息编辑 / 置顶 / 回应 / 话题 / 译文 ========================

    /** 幂等更新指定消息的编辑态与最新文本内容 */
    fun updateMessageEdited(messageId: String, newText: String, editedAt: Int) {
        val updated = _messageWindows.value.mapValues { (_, list) ->
            var changed = false
            val next = list.map { m ->
                if (m.messageId == messageId || m.localId == messageId) {
                    changed = true
                    m.copy(text = newText, isEdited = true, editedAt = editedAt)
                } else m
            }
            if (changed) next else list
        }
        _messageWindows.value = updated
    }

    /** 覆盖设置指定会话的置顶消息列表，并同步刷新消息窗口内对应消息的 isPinned 标记 */
    fun setPinnedMessages(conversationId: String, items: List<PinnedMessageInfo>) {
        val sorted = items.distinctBy { it.messageId }.sortedByDescending { it.pinnedAt }
        _pinnedMessages.value = _pinnedMessages.value + (conversationId to sorted)
        val pinnedSet = sorted.map { it.messageId }.toSet()
        syncPinnedFlagInWindows(conversationId, pinnedSet)
    }

    /** 幂等新增或更新一条置顶消息 */
    fun addPinnedMessage(info: PinnedMessageInfo) {
        val current = _pinnedMessages.value[info.conversationId].orEmpty()
            .filterNot { it.messageId == info.messageId }
        val next = (listOf(info) + current).sortedByDescending { it.pinnedAt }
        _pinnedMessages.value = _pinnedMessages.value + (info.conversationId to next)
        syncPinnedFlagInWindows(info.conversationId, next.map { it.messageId }.toSet())
    }

    /** 幂等移除一条置顶消息 */
    fun removePinnedMessage(conversationId: String, messageId: String) {
        val current = _pinnedMessages.value[conversationId].orEmpty()
        val next = current.filterNot { it.messageId == messageId }
        _pinnedMessages.value = _pinnedMessages.value + (conversationId to next)
        syncPinnedFlagInWindows(conversationId, next.map { it.messageId }.toSet())
    }

    /** 查询指定会话的置顶消息列表 */
    fun getPinnedMessages(conversationId: String): List<PinnedMessageInfo> =
        _pinnedMessages.value[conversationId].orEmpty()

    /** 判断指定消息是否处于置顶状态 */
    fun isMessagePinned(conversationId: String, messageId: String): Boolean =
        _pinnedMessages.value[conversationId].orEmpty().any { it.messageId == messageId }

    private fun syncPinnedFlagInWindows(conversationId: String, pinnedIds: Set<String>) {
        val updated = _messageWindows.value.mapValues { (key, list) ->
            if (!key.endsWith(":$conversationId")) list
            else list.map { m ->
                val pinned = m.messageId in pinnedIds
                if (m.isPinned == pinned) m else m.copy(isPinned = pinned)
            }
        }
        _messageWindows.value = updated
    }

    /** 幂等设置单条消息的表情回应汇总，并同步刷新消息窗口内的 reactions 字段 */
    fun setMessageReactions(messageId: String, items: List<ReactionItem>) {
        val nonEmpty = items.filter { it.count > 0 }
        _reactions.value = if (nonEmpty.isEmpty()) {
            _reactions.value - messageId
        } else {
            _reactions.value + (messageId to nonEmpty)
        }
        val updated = _messageWindows.value.mapValues { (_, list) ->
            var changed = false
            val next = list.map { m ->
                if (m.messageId == messageId) {
                    changed = true
                    m.copy(reactions = nonEmpty.ifEmpty { null })
                } else m
            }
            if (changed) next else list
        }
        _messageWindows.value = updated
    }

    /** 查询指定消息的表情回应汇总 */
    fun getMessageReactions(messageId: String): List<ReactionItem> =
        _reactions.value[messageId].orEmpty()

    /** 本地乐观更新单条消息的表情回应（添加/移除） */
    fun applyLocalReactionChange(messageId: String, reaction: String, add: Boolean, selfUserId: String) {
        val list = _reactions.value[messageId].orEmpty().toMutableList()
        val idx = list.indexOfFirst { it.reaction == reaction }
        if (add) {
            if (idx >= 0) {
                val old = list[idx]
                if (!old.isAddedBySelf) {
                    val users = (old.userList + selfUserId).filter { it.isNotBlank() }.distinct()
                    list[idx] = old.copy(count = old.count + 1, isAddedBySelf = true, userList = users)
                }
            } else {
                list.add(
                    ReactionItem(
                        reaction = reaction,
                        count = 1,
                        isAddedBySelf = true,
                        userList = if (selfUserId.isNotBlank()) listOf(selfUserId) else emptyList()
                    )
                )
            }
        } else {
            if (idx >= 0) {
                val old = list[idx]
                if (old.isAddedBySelf) {
                    val newCount = (old.count - 1).coerceAtLeast(0)
                    if (newCount == 0) {
                        list.removeAt(idx)
                    } else {
                        list[idx] = old.copy(
                            count = newCount,
                            isAddedBySelf = false,
                            userList = old.userList.filterNot { it == selfUserId }
                        )
                    }
                }
            }
        }
        setMessageReactions(messageId, list)
    }

    /** 批量幂等写入群话题列表 */
    fun upsertThreads(groupId: String, items: List<ChatThreadInfo>) {
        if (items.isEmpty()) return
        val existingMap = _threads.value[groupId].orEmpty().associateBy { it.threadId }.toMutableMap()
        val byIdMap = _threadById.value.toMutableMap()
        for (t in items) {
            existingMap[t.threadId] = t
            byIdMap[t.threadId] = t
        }
        _threads.value = _threads.value + (groupId to existingMap.values.sortedByDescending { it.lastMessageAt ?: it.createdAt })
        _threadById.value = byIdMap
        syncThreadInfoInWindows(items)
    }

    /** 幂等写入单个群话题 */
    fun upsertThread(thread: ChatThreadInfo) = upsertThreads(thread.parentId, listOf(thread))

    /** 幂等移除指定群话题 */
    fun removeThread(groupId: String, threadId: String) {
        val next = _threads.value[groupId].orEmpty().filterNot { it.threadId == threadId }
        _threads.value = _threads.value + (groupId to next)
        _threadById.value = _threadById.value - threadId
    }

    /** 获取指定群组的话题列表 */
    fun getThreadsForGroup(groupId: String): List<ChatThreadInfo> =
        _threads.value[groupId].orEmpty()

    /** 根据 threadId 获取话题详情 */
    fun getThread(threadId: String): ChatThreadInfo? = _threadById.value[threadId]

    private fun syncThreadInfoInWindows(threads: List<ChatThreadInfo>) {
        val byMsgId = threads.filter { it.messageId.isNotBlank() }.associateBy { it.messageId }
        if (byMsgId.isEmpty()) return
        val updated = _messageWindows.value.mapValues { (_, list) ->
            var changed = false
            val next = list.map { m ->
                val info = byMsgId[m.messageId]
                if (info != null && m.threadInfo != info) {
                    changed = true
                    m.copy(threadInfo = info)
                } else m
            }
            if (changed) next else list
        }
        _messageWindows.value = updated
    }

    /** 缓存单条消息的译文结果，并同步刷新消息窗口内的 translation 字段 */
    fun setTranslation(result: TranslationResult) {
        _translations.value = _translations.value + (result.messageId to result)
        val updated = _messageWindows.value.mapValues { (_, list) ->
            var changed = false
            val next = list.map { m ->
                if (m.messageId == result.messageId) {
                    changed = true
                    m.copy(translation = result)
                } else m
            }
            if (changed) next else list
        }
        _messageWindows.value = updated
    }

    /** 收起并清除单条消息的展示译文 */
    fun clearTranslation(messageId: String) {
        if (!_translations.value.containsKey(messageId)) return
        _translations.value = _translations.value - messageId
        val updated = _messageWindows.value.mapValues { (_, list) ->
            var changed = false
            val next = list.map { m ->
                if (m.messageId == messageId && m.translation != null) {
                    changed = true
                    m.copy(translation = null)
                } else m
            }
            if (changed) next else list
        }
        _messageWindows.value = updated
    }

    /** 查询指定消息已缓存的译文 */
    fun getTranslation(messageId: String): TranslationResult? = _translations.value[messageId]

    // ---- 二期插件交互共享状态读写 ----

    /** 设置指定会话当前正在引用的原消息 */
    fun setQuotingMessage(conversationId: String, message: Message) {
        _quotingMessages.value = _quotingMessages.value + (conversationId to message)
    }

    /** 清除指定会话的引用回复草稿 */
    fun clearQuotingMessage(conversationId: String) {
        if (!_quotingMessages.value.containsKey(conversationId)) return
        _quotingMessages.value = _quotingMessages.value - conversationId
    }

    /** 获取指定会话当前正在引用的原消息 */
    fun getQuotingMessage(conversationId: String): Message? = _quotingMessages.value[conversationId]

    /** 设置或清除当前正在编辑的文本消息 */
    fun setEditingMessage(message: Message?) {
        _editingMessage.value = message
    }

    /** 进入指定会话的多选模式，并可预勾选触发长按的消息 */
    fun enterMultiSelect(conversationId: String, initialMessageId: String? = null) {
        _multiSelectActive.value = _multiSelectActive.value + (conversationId to true)
        val initial = if (!initialMessageId.isNullOrBlank()) setOf(initialMessageId) else emptySet()
        _selectedMessageIds.value = _selectedMessageIds.value + (conversationId to initial)
    }

    /** 退出指定会话的多选模式并清空勾选集合 */
    fun exitMultiSelect(conversationId: String) {
        _multiSelectActive.value = _multiSelectActive.value - conversationId
        _selectedMessageIds.value = _selectedMessageIds.value - conversationId
    }

    /** 切换多选模式下某条消息的勾选状态 */
    fun toggleSelectMessage(conversationId: String, messageId: String) {
        val current = _selectedMessageIds.value[conversationId].orEmpty()
        val next = if (messageId in current) current - messageId else current + messageId
        _selectedMessageIds.value = _selectedMessageIds.value + (conversationId to next)
    }

    /** 请求聊天页滚动定位到指定消息（用于点击引用块回跳原消息） */
    fun requestScrollToMessage(conversationId: String, messageId: String) {
        _scrollToMessageRequest.value = conversationId to messageId
    }

    /** 消费并清空滚动定位请求 */
    fun clearScrollToMessageRequest() {
        _scrollToMessageRequest.value = null
    }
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
    var combine: CombineBody? = null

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
        EMMessage.Type.COMBINE -> {
            kitType = MessageType.COMBINE
            val comb = body as? EMCombineMessageBody
            combine = CombineBody(
                title = comb?.title?.takeIf { it.isNotBlank() } ?: "聊天记录",
                summary = comb?.summary.orEmpty(),
                compatibleText = comb?.compatibleText?.takeIf { it.isNotBlank() },
                remoteUrl = comb?.remoteUrl?.takeIf { it.isNotBlank() },
                secret = comb?.secret?.takeIf { it.isNotBlank() },
                localPath = comb?.localUrl?.takeIf { it.isNotBlank() }
            )
        }
        else -> {
            kitType = MessageType.TEXT
            textContent = "[暂不支持的消息类型]"
        }
    }

    // 解析 ext["msgQuote"] 引用回复元数据
    val quoteRef = parseQuoteRefJson(extMap["msgQuote"])

    // 解析消息编辑态（基于环信 SDK operationCount / operationTime）
    val opCount = runCatching { body?.operationCount() ?: 0 }.getOrDefault(0)
    val opTime = runCatching { body?.operationTime() ?: 0L }.getOrDefault(0L)
    val isEdited = if (opCount > 0) true else null
    val editedAt = if (opCount > 0 && opTime > 0L) millisToEpochSeconds(opTime) else null

    // 解析消息置顶态
    val isPinned = runCatching { pinnedInfo() != null }.getOrDefault(false).takeIf { it }

    // 解析消息表情回应汇总
    val kitReactions = runCatching {
        messageReaction?.map { it.toKitReaction() }?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    // 解析群消息绑定的话题概览
    val kitThreadInfo = runCatching { chatThread?.toKitThreadInfo() }.getOrNull()

    // 解析文本消息自带的译文缓存
    val kitTranslation = runCatching {
        val txtBody = body as? EMTextMessageBody
        val firstTrans = txtBody?.translations?.firstOrNull()
        if (firstTrans != null && !firstTrans.translationText.isNullOrBlank()) {
            TranslationResult(
                messageId = msgId,
                languageCode = firstTrans.languageCode.orEmpty(),
                translatedText = firstTrans.translationText.orEmpty()
            )
        } else {
            DataLayer.getTranslation(msgId)
        }
    }.getOrNull()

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
        combine = combine,
        quote = quoteRef,
        isEdited = isEdited,
        editedAt = editedAt,
        isPinned = isPinned,
        reactions = kitReactions,
        threadInfo = kitThreadInfo,
        translation = kitTranslation,
        timestamp = millisToEpochSeconds(msgTime),
        localTimestamp = millisToEpochSeconds(localTime()),
        status = kitStatus,
        direction = direction,
        ext = extMap
    )
}

/** 转义 JSON 字符串中的特殊字符 */
private fun escapeJsonString(value: String): String = buildString(value.length + 8) {
    for (ch in value) {
        when (ch) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> append(ch)
        }
    }
}

/** 轻量解析扁平 JSON 对象中的字符串字段（纯 Kotlin 实现，兼容 JVM 单元测试与 Android 真机） */
private fun parseFlatJsonStringMap(raw: String): Map<String, String> {
    val result = mutableMapOf<String, String>()
    val regex = Regex("\"([^\"]+)\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")
    regex.findAll(raw).forEach { match ->
        val key = match.groupValues[1]
        val escapedVal = match.groupValues[2]
        val unescaped = buildString(escapedVal.length) {
            var i = 0
            while (i < escapedVal.length) {
                val c = escapedVal[i]
                if (c == '\\' && i + 1 < escapedVal.length) {
                    when (val next = escapedVal[i + 1]) {
                        '\\' -> append('\\')
                        '"' -> append('"')
                        'n' -> append('\n')
                        'r' -> append('\r')
                        't' -> append('\t')
                        else -> append(next)
                    }
                    i += 2
                } else {
                    append(c)
                    i += 1
                }
            }
        }
        result[key] = unescaped
    }
    return result
}

/** 将 QuoteRef 序列化为标准 msgQuote JSON 字符串（写入消息扩展字段） */
fun encodeQuoteRefJson(quote: QuoteRef): String {
    val id = escapeJsonString(quote.msgId)
    val sender = escapeJsonString(quote.msgSender)
    val type = escapeJsonString(quote.msgType.value)
    val preview = escapeJsonString(quote.msgPreview)
    return """{"msgID":"$id","msgId":"$id","msgSender":"$sender","msgType":"$type","msgPreview":"$preview"}"""
}

/** 从消息扩展字段 msgQuote JSON 字符串反序列化为 QuoteRef */
fun parseQuoteRefJson(raw: String?): QuoteRef? {
    if (raw.isNullOrBlank()) return null
    return runCatching {
        val map = parseFlatJsonStringMap(raw)
        val msgId = map["msgID"].orEmpty().ifBlank { map["msgId"].orEmpty() }
        if (msgId.isBlank()) return null
        val sender = map["msgSender"].orEmpty()
        val typeRaw = map["msgType"].orEmpty().ifBlank { MessageType.TEXT.value }
        val msgType = MessageType.entries.find { it.value.equals(typeRaw, ignoreCase = true) }
            ?: MessageType.TEXT
        val preview = map["msgPreview"].orEmpty()
        QuoteRef(
            msgId = msgId,
            msgSender = sender,
            msgType = msgType,
            msgPreview = preview
        )
    }.getOrNull()
}

/** SDK EMMessageReaction -> Kit ReactionItem */
fun EMMessageReaction.toKitReaction(): ReactionItem = ReactionItem(
    reaction = reaction.orEmpty(),
    count = userCount,
    isAddedBySelf = isAddedBySelf,
    userList = userList?.toList().orEmpty()
)

/** SDK EMChatThread -> Kit ChatThreadInfo */
fun EMChatThread.toKitThreadInfo(): ChatThreadInfo {
    val lastMsg = lastMessage
    val lastPreview = lastMsg?.let { msg ->
        when (msg.type) {
            EMMessage.Type.TXT -> (msg.body as? EMTextMessageBody)?.message.orEmpty()
            EMMessage.Type.IMAGE -> "[图片]"
            EMMessage.Type.VOICE -> "[语音]"
            EMMessage.Type.VIDEO -> "[视频]"
            EMMessage.Type.FILE -> "[文件]"
            EMMessage.Type.LOCATION -> "[位置]"
            EMMessage.Type.COMBINE -> "[聊天记录]"
            else -> "[消息]"
        }
    }
    return ChatThreadInfo(
        threadId = chatThreadId.orEmpty(),
        threadName = chatThreadName.orEmpty(),
        parentId = parentId.orEmpty(),
        messageId = messageId.orEmpty(),
        ownerId = owner?.takeIf { it.isNotBlank() },
        messageCount = messageCount,
        memberCount = memberCount,
        createdAt = millisToEpochSeconds(createAt),
        lastMessagePreview = lastPreview,
        lastMessageFrom = lastMsg?.from?.takeIf { it.isNotBlank() },
        lastMessageAt = lastMsg?.let { millisToEpochSeconds(it.msgTime) }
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
