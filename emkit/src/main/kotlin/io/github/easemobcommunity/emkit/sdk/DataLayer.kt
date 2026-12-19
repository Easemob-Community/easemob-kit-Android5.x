package io.github.easemobcommunity.emkit.sdk

import com.hyphenate.EMCallBack
import com.hyphenate.EMConversationListener
import com.hyphenate.EMMessageListener
import com.hyphenate.EMValueCallBack
import com.hyphenate.chat.EMClient
import com.hyphenate.chat.EMConversation
import com.hyphenate.chat.EMCursorResult
import com.hyphenate.chat.EMFetchMessageOption
import com.hyphenate.chat.EMMessage
import com.hyphenate.chat.EMOptions
import io.github.easemobcommunity.emkit.catalog.Conversation
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/**
 * Data layer: an in-memory view over the Hyphenate Android SDK.
 * SDK has its own SQLite persistence; we only cache what pages need.
 * All writes are done on the caller (main thread) for simplicity;
 * SDK callbacks post to main thread via post/handler are handled via suspending
 * callbacks bridged with Kotlin coroutines.
 */
object DataLayer {

    // ---- Conversation list ----
    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    // ---- Message window per conversation: conversationKey → messages ----
    // conversationKey = "${type.value}:${conversationId}"
    private val _messageWindows = MutableStateFlow<Map<String, List<Message>>>(emptyMap())
    val messageWindows: StateFlow<Map<String, List<Message>>> = _messageWindows.asStateFlow()

    // local-id → server-id alias map
    private val localToServerId = mutableMapOf<String, String>()

    // ---- Active (open) conversation key for auto-markRead logic ----
    @Volatile
    var activeConversationKey: String? = null

    // ---- Reset ----
    fun reset() {
        _conversations.value = emptyList()
        _messageWindows.value = emptyMap()
        localToServerId.clear()
        activeConversationKey = null
    }

    // ---- Helpers ----

    fun conversationKey(type: ConversationType, conversationId: String) =
        "${type.value}:${conversationId}"

    fun upsertConversationList(list: List<Conversation>) {
        val current = _conversations.value.associateBy { conversationKey(it.type, it.conversationId) }.toMutableMap()
        for (c in list) {
            current[conversationKey(c.type, c.conversationId)] = c
        }
        _conversations.value = sortConversations(current.values.toList())
    }

    fun upsertConversation(conv: Conversation) {
        upsertConversationList(listOf(conv))
    }

    private fun sortConversations(list: List<Conversation>): List<Conversation> {
        // pinned first, then last message time desc
        return list.sortedWith(compareByDescending<Conversation> { it.isPinned }
            .thenByDescending { it.lastMessage?.serverTimestamp ?: 0L })
    }

    /**
     * Upsert a message into the window for its conversation.
     * Deduplicates by messageId (server id) and localId alias.
     */
    fun upsertMessage(message: Message) {
        val key = conversationKey(message.conversationType, message.conversationId)
        val current = _messageWindows.value[key]?.toMutableList() ?: mutableListOf()

        // find existing by server id or local id alias
        val idx = current.indexOfFirst { existing ->
            existing.messageId == message.messageId ||
                existing.localId == message.messageId ||
                existing.messageId == message.localId ||
                (message.localId != message.messageId && existing.messageId == message.localId)
        }
        if (idx >= 0) {
            current[idx] = message
        } else {
            current.add(message)
        }

        // sort: sent messages by serverTimestamp asc, sending at the end
        val sorted = sortMessages(current)
        _messageWindows.value = _messageWindows.value + (key to sorted)
    }

    fun upsertMessages(messages: List<Message>) {
        for (m in messages) upsertMessage(m)
    }

    /**
     * Replace a message's local-id entry with the server id.
     * Returns the updated message.
     */
    fun promoteLocalToServer(localId: String, serverMessage: Message): Message {
        localToServerId[localId] = serverMessage.messageId
        // Replace the local placeholder (and any echo the message listener may have
        // inserted under the server id) with a single server-id entry.
        val key = conversationKey(serverMessage.conversationType, serverMessage.conversationId)
        val current = _messageWindows.value[key]?.toMutableList() ?: mutableListOf()
        current.removeAll { it.messageId == localId || it.localId == localId || it.messageId == serverMessage.messageId }
        current.add(serverMessage)
        val sorted = sortMessages(current)
        _messageWindows.value = _messageWindows.value + (key to sorted)
        return serverMessage
    }

    private fun sortMessages(list: MutableList<Message>): List<Message> {
        val sending = list.filter { it.status == MessageStatus.SENDING }
        val confirmed = list.filter { it.status != MessageStatus.SENDING }
            .sortedWith(compareBy({ it.serverTimestamp }, { it.messageId }))
        return confirmed + sending
    }

    fun getWindow(type: ConversationType, conversationId: String): List<Message> {
        val key = conversationKey(type, conversationId)
        return _messageWindows.value[key] ?: emptyList()
    }

    fun setWindow(type: ConversationType, conversationId: String, messages: List<Message>) {
        val key = conversationKey(type, conversationId)
        _messageWindows.value = _messageWindows.value + (key to sortMessages(messages.toMutableList()))
    }

    fun updateConversationUnread(type: ConversationType, conversationId: String, unread: Int) {
        val key = conversationKey(type, conversationId)
        val existing = _conversations.value.find { conversationKey(it.type, it.conversationId) == key }
        if (existing != null) {
            upsertConversation(existing.copy(unreadCount = unread))
        }
    }
}

// ---- SDK conversion helpers ----

fun EMConversation.EMConversationType.toKitType(): ConversationType = when (this) {
    EMConversation.EMConversationType.GroupChat -> ConversationType.GROUP
    else -> ConversationType.SINGLE
}

fun ConversationType.toSdkType(): EMConversation.EMConversationType = when (this) {
    ConversationType.GROUP -> EMConversation.EMConversationType.GroupChat
    ConversationType.SINGLE -> EMConversation.EMConversationType.Chat
}

fun EMMessage.toKitMessage(convType: ConversationType): Message {
    val msgType = when (type) {
        EMMessage.Type.TXT -> "text"
        EMMessage.Type.IMAGE -> "image"
        EMMessage.Type.VIDEO -> "video"
        EMMessage.Type.VOICE -> "voice"
        EMMessage.Type.FILE -> "file"
        EMMessage.Type.LOCATION -> "location"
        EMMessage.Type.CMD -> "cmd"
        EMMessage.Type.CUSTOM -> "custom"
        else -> "unknown"
    }
    val textContent = if (type == EMMessage.Type.TXT) {
        (body as? com.hyphenate.chat.EMTextMessageBody)?.message
    } else null

    val extMap = mutableMapOf<String, Any?>()
    getAttributes()?.let { attrs ->
        for ((key, value) in attrs) {
            extMap[key] = value
        }
    }

    val kitStatus = when (status()) {
        EMMessage.Status.SUCCESS -> if (direct() == EMMessage.Direct.SEND) MessageStatus.SENT else MessageStatus.RECEIVED
        EMMessage.Status.FAIL -> MessageStatus.FAILED
        EMMessage.Status.INPROGRESS, EMMessage.Status.CREATE -> MessageStatus.SENDING
        else -> MessageStatus.RECEIVED
    }

    return Message(
        messageId = getMsgId(),
        localId = getMsgId(),
        conversationId = conversationId(),
        conversationType = convType,
        from = from,
        to = to,
        type = msgType,
        text = textContent,
        serverTimestamp = getMsgTime(),
        localTimestamp = localTime(),
        status = kitStatus,
        ext = extMap
    )
}

fun EMConversation.toKitConversation(): Conversation {
    val type = getType().toKitType()
    val lastMsg = getLastMessage()?.toKitMessage(type)
    return Conversation(
        conversationId = conversationId(),
        type = type,
        lastMessage = lastMsg,
        unreadCount = getUnreadMsgCount(),
        isPinned = isPinned()
    )
}

// ---- Coroutine bridges ----

suspend fun awaitCallback(block: (EMCallBack) -> Unit) =
    suspendCoroutine<Unit> { cont ->
        block(object : EMCallBack {
            override fun onSuccess() = cont.resume(Unit)
            override fun onError(code: Int, msg: String?) =
                cont.resumeWithException(RuntimeException("SDK error $code: $msg"))
        })
    }

suspend fun <T> awaitValueCallback(block: (EMValueCallBack<T>) -> Unit): T =
    suspendCoroutine { cont ->
        block(object : EMValueCallBack<T> {
            override fun onSuccess(value: T) = cont.resume(value)
            override fun onError(code: Int, msg: String?) =
                cont.resumeWithException(RuntimeException("SDK error $code: $msg"))
        })
    }
