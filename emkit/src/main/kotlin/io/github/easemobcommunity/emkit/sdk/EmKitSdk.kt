package io.github.easemobcommunity.emkit.sdk

import com.hyphenate.EMCallBack
import com.hyphenate.EMConnectionListener
import com.hyphenate.EMConversationListener
import com.hyphenate.EMMessageListener
import com.hyphenate.EMValueCallBack
import com.hyphenate.chat.EMClient
import com.hyphenate.chat.EMConversation
import com.hyphenate.chat.EMCursorResult
import com.hyphenate.chat.EMFetchMessageOption
import com.hyphenate.chat.EMMessage
import io.github.easemobcommunity.emkit.catalog.AuthLoginInput
import io.github.easemobcommunity.emkit.catalog.Conversation
import io.github.easemobcommunity.emkit.catalog.ConversationLoadListInput
import io.github.easemobcommunity.emkit.catalog.ConversationLoadListOutput
import io.github.easemobcommunity.emkit.catalog.ConversationMarkReadInput
import io.github.easemobcommunity.emkit.catalog.ConversationSetPinnedInput
import io.github.easemobcommunity.emkit.catalog.ConnectionState
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageLoadHistoryInput
import io.github.easemobcommunity.emkit.catalog.MessageLoadHistoryOutput
import io.github.easemobcommunity.emkit.catalog.MessageSendInput
import io.github.easemobcommunity.emkit.catalog.MessageSendOutput
import io.github.easemobcommunity.emkit.catalog.MessageStatus
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.Op
import io.github.easemobcommunity.emkit.core.OpContext
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/** Configuration for kit setup. */
data class KitConfig(
    /** Called by kit's auth.login to fetch a token for a given userId. */
    val tokenProvider: suspend (userId: String) -> String,
    /** Optional: extra options (e.g. override default SDK options) */
    val extras: Map<String, Any?> = emptyMap()
)

/**
 * Kit SDK integration facade.
 * Call EmKitSdk.setup(client, config) once; then EmKitSdk.login(userId).
 */
object EmKitSdk {

    @Volatile private var client: EMClient? = null
    @Volatile private var config: KitConfig? = null

    // Connection event listeners registered by host/tests
    private val connectionListeners = mutableListOf<(ConnectionState) -> Unit>()

    private var sdkConnectionListener: EMConnectionListener? = null
    private var sdkMessageListener: EMMessageListener? = null
    private var sdkConversationListener: EMConversationListener? = null

    /**
     * Subscribe to connection.changed events.
     * Returns a cancel function.
     */
    fun onConnectionChanged(listener: (ConnectionState) -> Unit): () -> Unit {
        connectionListeners.add(listener)
        return { connectionListeners.remove(listener) }
    }

    /**
     * Attach to an already-initialized EMClient and register ops.
     * The host (or test) must have already called EMClient.getInstance().init(context, options).
     */
    fun setup(emClient: EMClient, cfg: KitConfig) {
        client = emClient
        config = cfg

        // Attach SDK listeners
        attachSdkListeners(emClient)

        // Register ops
        EmKit.register(Ops.authLogin) { input: AuthLoginInput, _: OpContext ->
            val token = cfg.tokenProvider(input.userId)
            awaitCallback { cb -> emClient.loginWithToken(input.userId, token, cb) }
        }

        EmKit.register(Ops.authLogout) { _: Unit, _: OpContext ->
            awaitCallback { cb -> emClient.logout(false, cb) }
            DataLayer.reset()
        }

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
            ConversationLoadListOutput(items = items, nextCursor = result.cursor?.takeIf { it.isNotEmpty() })
        }

        EmKit.register(Ops.conversationMarkRead) { input: ConversationMarkReadInput, _: OpContext ->
            awaitCallback { cb ->
                emClient.chatManager().asyncClearConversationUnreadMessageCount(
                    input.conversationId, cb
                )
            }
            DataLayer.updateConversationUnread(input.type, input.conversationId, 0)
        }

        EmKit.register(Ops.messageSend) { input: MessageSendInput, _: OpContext ->
            val msg = input.message
            val localId = UUID.randomUUID().toString()

            // Build SDK message. Do NOT overwrite sdkMsg's msgId: the native layer
            // tracks the pending send by the msgId it generated at create time and
            // matches the server ACK against it. Calling setMsgId() here makes the
            // ACK lookup fail ("can't find message on sdk, metaId: N") and the send
            // callback times out with error 300.
            val sdkMsg = EMMessage.createTextSendMessage(msg.text ?: "", msg.conversationId)
            if (msg.conversationType == io.github.easemobcommunity.emkit.catalog.ConversationType.GROUP) {
                sdkMsg.setChatType(EMMessage.ChatType.GroupChat)
            }

            // Apply ext fields from input.message.ext
            for ((k, v) in msg.ext) {
                when (v) {
                    is String -> sdkMsg.setAttribute(k, v)
                    is Boolean -> sdkMsg.setAttribute(k, v)
                    is Int -> sdkMsg.setAttribute(k, v)
                    is Long -> sdkMsg.setAttribute(k, v)
                    is Double -> sdkMsg.setAttribute(k, v)
                    is Float -> sdkMsg.setAttribute(k, v)
                    else -> if (v != null) sdkMsg.setAttribute(k, v.toString())
                }
            }

            // Insert local sending message into data layer
            val sendingMsg = Message(
                messageId = localId,
                localId = localId,
                conversationId = msg.conversationId,
                conversationType = msg.conversationType,
                from = emClient.currentUser ?: "",
                to = msg.conversationId,
                type = msg.type,
                text = msg.text,
                serverTimestamp = System.currentTimeMillis(),
                localTimestamp = System.currentTimeMillis(),
                status = MessageStatus.SENDING,
                ext = msg.ext
            )
            DataLayer.upsertMessage(sendingMsg)

            // Send via SDK; await status callback
            val finalServerMsg = suspendCoroutine<Message> { cont ->
                sdkMsg.setMessageStatusCallback(object : EMCallBack {
                    override fun onSuccess() {
                        // After send success, sdkMsg.getMsgId() = server id; local id was localId
                        val convType = if (sdkMsg.chatType == EMMessage.ChatType.GroupChat)
                            io.github.easemobcommunity.emkit.catalog.ConversationType.GROUP
                        else io.github.easemobcommunity.emkit.catalog.ConversationType.SINGLE

                        val extMap = buildExtMap(sdkMsg)
                        val serverMsg = Message(
                            messageId = sdkMsg.getMsgId(),
                            localId = localId,
                            conversationId = sdkMsg.conversationId(),
                            conversationType = convType,
                            from = sdkMsg.from ?: "",
                            to = sdkMsg.to ?: "",
                            type = "text",
                            text = (sdkMsg.body as? com.hyphenate.chat.EMTextMessageBody)?.message,
                            serverTimestamp = sdkMsg.getMsgTime(),
                            localTimestamp = sdkMsg.localTime(),
                            status = MessageStatus.SENT,
                            ext = extMap
                        )
                        DataLayer.promoteLocalToServer(localId, serverMsg)
                        cont.resume(serverMsg)
                    }

                    override fun onError(code: Int, error: String?) {
                        val failedMsg = sendingMsg.copy(status = MessageStatus.FAILED)
                        DataLayer.upsertMessage(failedMsg)
                        cont.resumeWithException(RuntimeException("Send failed $code: $error"))
                    }
                })
                emClient.chatManager().sendMessage(sdkMsg)
            }

            MessageSendOutput(message = finalServerMsg)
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
            // Merge into existing window
            val existing = DataLayer.getWindow(input.type, input.conversationId).toMutableList()
            for (m in kitMessages) {
                val idx = existing.indexOfFirst { it.messageId == m.messageId }
                if (idx >= 0) existing[idx] = m else existing.add(m)
            }
            DataLayer.setWindow(input.type, input.conversationId, existing)
            MessageLoadHistoryOutput(items = kitMessages)
        }
    }

    private fun buildExtMap(sdkMsg: EMMessage): Map<String, Any?> {
        val extMap = mutableMapOf<String, Any?>()
        try {
            sdkMsg.getAttributes()?.let { attrs ->
                for ((key, value) in attrs) {
                    extMap[key] = value
                }
            }
        } catch (_: Exception) {}
        return extMap
    }

    private fun attachSdkListeners(emClient: EMClient) {
        // Remove old listeners if re-setup
        sdkConnectionListener?.let { emClient.removeConnectionListener(it) }
        sdkMessageListener?.let { emClient.chatManager()?.removeMessageListener(it) }
        sdkConversationListener?.let { emClient.chatManager()?.removeConversationListener(it) }

        val connListener = object : EMConnectionListener {
            override fun onConnected() {
                val state = ConnectionState.CONNECTED
                connectionListeners.forEach { it(state) }
                // Reconciliation: reload conversation list on reconnect
                reconnectReconcile(emClient)
            }

            override fun onDisconnected(errorCode: Int) {
                val state = ConnectionState.DISCONNECTED
                connectionListeners.forEach { it(state) }
            }

            override fun onOfflineMessageSyncFinish() {
                reconnectReconcile(emClient)
            }

            // Post-login sync of the conversation list from the server. The SDK fires
            // this on its own (default dataSyncType = CONVERSATIONS); reload after it.
            override fun onDataSyncFinish(
                type: com.hyphenate.chat.EMOptions.EMDataSyncType?,
                errorCode: Int
            ) {
                if (type == com.hyphenate.chat.EMOptions.EMDataSyncType.CONVERSATIONS) {
                    val convList = emClient.chatManager()?.getAllConversationsBySort()
                        ?.map { it.toKitConversation() } ?: emptyList()
                    DataLayer.upsertConversationList(convList)
                }
            }
        }
        sdkConnectionListener = connListener
        emClient.addConnectionListener(connListener)

        val msgListener = object : EMMessageListener {
            override fun onMessageReceived(messages: List<EMMessage>) {
                for (sdkMsg in messages) {
                    // determine conversation type
                    val convType = when (sdkMsg.chatType) {
                        EMMessage.ChatType.GroupChat -> io.github.easemobcommunity.emkit.catalog.ConversationType.GROUP
                        else -> io.github.easemobcommunity.emkit.catalog.ConversationType.SINGLE
                    }
                    val kitMsg = sdkMsg.toKitMessage(convType)
                    DataLayer.upsertMessage(kitMsg)

                    // Update conversation unread: if this conv is active, mark as read immediately (unread stays 0)
                    val key = DataLayer.conversationKey(convType, sdkMsg.conversationId())
                    if (DataLayer.activeConversationKey == key) {
                        // Auto clear unread
                        emClient.chatManager().asyncClearConversationUnreadMessageCount(
                            sdkMsg.conversationId(), object : EMCallBack {
                                override fun onSuccess() {
                                    DataLayer.updateConversationUnread(convType, sdkMsg.conversationId(), 0)
                                }
                                override fun onError(code: Int, msg: String?) {}
                            }
                        )
                    } else {
                        // Refresh unread from SDK
                        val conv = emClient.chatManager().getConversation(sdkMsg.conversationId(), convType.toSdkType())
                        val unread = conv?.getUnreadMsgCount() ?: 0
                        DataLayer.updateConversationUnread(convType, sdkMsg.conversationId(), unread)
                    }

                    // Upsert conversation with new last message
                    val conv = emClient.chatManager().getConversation(sdkMsg.conversationId(), convType.toSdkType())
                    if (conv != null) {
                        DataLayer.upsertConversation(conv.toKitConversation())
                    }
                }
            }
        }
        sdkMessageListener = msgListener
        emClient.chatManager()?.addMessageListener(msgListener)

        val convListener = object : EMConversationListener {
            override fun onConversationUpdate() {
                // reload conversation list from SDK
                val convList = emClient.chatManager()?.getAllConversationsBySort()
                    ?.map { it.toKitConversation() } ?: emptyList()
                DataLayer.upsertConversationList(convList)
            }
        }
        sdkConversationListener = convListener
        emClient.chatManager()?.addConversationListener(convListener)
    }

    private fun reconnectReconcile(emClient: EMClient) {
        // Reload conversations
        val convList = emClient.chatManager()?.getAllConversationsBySort()
            ?.map { it.toKitConversation() } ?: emptyList()
        DataLayer.upsertConversationList(convList)

        // If there's an active conversation, re-fetch last page from local DB
        val activeKey = DataLayer.activeConversationKey
        if (activeKey != null) {
            val parts = activeKey.split(":", limit = 2)
            if (parts.size == 2) {
                val typeStr = parts[0]
                val convId = parts[1]
                val convType = io.github.easemobcommunity.emkit.catalog.ConversationType.values()
                    .find { it.value == typeStr } ?: return
                val sdkConvType = convType.toSdkType()
                val conv = emClient.chatManager()?.getConversation(convId, sdkConvType, true) ?: return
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
    }

    /** Convenience: login via kit op */
    suspend fun login(userId: String) {
        EmKit.run(Ops.authLogin, AuthLoginInput(userId))
    }

    /** Cleanup on logout: clear data layer, remove SDK listeners */
    fun teardown() {
        client?.let { c ->
            sdkConnectionListener?.let { c.removeConnectionListener(it) }
            sdkMessageListener?.let { c.chatManager()?.removeMessageListener(it) }
            sdkConversationListener?.let { c.chatManager()?.removeConversationListener(it) }
        }
        client = null
        config = null
        DataLayer.reset()
        EmKit.reset()
        connectionListeners.clear()
    }
}
