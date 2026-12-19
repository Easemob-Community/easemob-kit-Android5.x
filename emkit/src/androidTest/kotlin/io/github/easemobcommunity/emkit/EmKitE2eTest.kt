package io.github.easemobcommunity.emkit

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hyphenate.EMCallBack
import com.hyphenate.chat.EMClient
import com.hyphenate.chat.EMConversation
import com.hyphenate.chat.EMOptions
import io.github.easemobcommunity.emkit.catalog.Attachment
import io.github.easemobcommunity.emkit.catalog.ConnectionState
import io.github.easemobcommunity.emkit.catalog.ContactSendRequestInput
import io.github.easemobcommunity.emkit.catalog.ConversationLoadListInput
import io.github.easemobcommunity.emkit.catalog.ConversationMarkReadInput
import io.github.easemobcommunity.emkit.catalog.ConversationSetPinnedInput
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.GroupCreateInput
import io.github.easemobcommunity.emkit.catalog.GroupDestroyInput
import io.github.easemobcommunity.emkit.catalog.GroupFetchInfoInput
import io.github.easemobcommunity.emkit.catalog.GroupLoadMembersInput
import io.github.easemobcommunity.emkit.catalog.Location
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageDeleteInput
import io.github.easemobcommunity.emkit.catalog.MessageDirection
import io.github.easemobcommunity.emkit.catalog.MessageLoadHistoryInput
import io.github.easemobcommunity.emkit.catalog.MessageRecallInput
import io.github.easemobcommunity.emkit.catalog.MessageSendInput
import io.github.easemobcommunity.emkit.catalog.MessageStatus
import io.github.easemobcommunity.emkit.catalog.MessageType
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.UserCard
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import io.github.easemobcommunity.emkit.sdk.KitConfig
import io.github.easemobcommunity.emkit.sdk.nowEpochSeconds
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * 环信 UIKit 5.x Android 端一期真实端到端仪表盘测试（E1–E13）。
 *
 * 运行环境：
 * - 真实环信 SDK：`io.hyphenate:hyphenate-chat:5.2.1`
 * - 设备账号：`emkit_android_a`
 * - 对端机器人：`emkit_bot`（`http://10.0.2.2:3918`）
 * - 本地 AppServer：`http://10.0.2.2:3000`
 * - 模拟器：`emulator-5556`
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class EmKitE2eTest {

    companion object {
        private const val TAG = "EmKitE2eTest"
        private const val DEVICE_USER = "emkit_android_a"
        private const val BOT_USER = "emkit_bot"
        private const val SERVER_BASE = "http://10.0.2.2:3000"
        private const val BOT_BASE = "http://10.0.2.2:3918"
        private const val PASS = "emkit-e2e-pass"
        private const val POLL_TIMEOUT_MS = 20_000L
        private const val POLL_INTERVAL_MS = 500L

        @Volatile
        private var appKey: String = ""

        @Volatile
        private var sdkInitialized = false

        @BeforeClass
        @JvmStatic
        fun suiteSetup() {
            sdkInitialized = TestApplication.sdkInitialized
            appKey = TestApplication.appKey
            Log.d(TAG, "suiteSetup: sdkInitialized=$sdkInitialized appKey=$appKey")
            val ensureResp = httpPost("$BOT_BASE/users/ensure", """{"users":["$DEVICE_USER"]}""")
            Log.d(TAG, "users/ensure: $ensureResp")
        }

        fun httpPost(url: String, body: String): String {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.doOutput = true
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.outputStream.use { it.write(body.toByteArray()) }
            return try {
                conn.inputStream.bufferedReader().readText()
            } catch (e: Exception) {
                conn.errorStream?.bufferedReader()?.readText() ?: e.message ?: "error"
            } finally {
                conn.disconnect()
            }
        }

        fun httpGet(url: String): String {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            return try {
                conn.inputStream.bufferedReader().readText()
            } catch (e: Exception) {
                conn.errorStream?.bufferedReader()?.readText() ?: e.message ?: "error"
            } finally {
                conn.disconnect()
            }
        }

        fun botSend(toUser: String, text: String, ext: Map<String, String> = emptyMap()): JSONObject {
            val extJson = if (ext.isEmpty()) "" else
                ",\"ext\":{${ext.entries.joinToString(",") { "\"${it.key}\":\"${it.value}\"" }}}"
            val body = """{"to":"$toUser","text":"$text"$extJson}"""
            val resp = httpPost("$BOT_BASE/send", body)
            Log.d(TAG, "botSend to=$toUser text='$text' resp=$resp")
            return try {
                JSONObject(resp)
            } catch (_: Exception) {
                JSONObject()
            }
        }

        fun botInbox(fromUser: String, since: Long): List<JSONObject> {
            val resp = httpGet("$BOT_BASE/inbox?from=$fromUser&since=$since")
            val json = JSONObject(resp)
            val arr = json.getJSONArray("messages")
            return (0 until arr.length()).map { arr.getJSONObject(it) }
        }

        fun fetchToken(userId: String): String {
            val resp = httpPost("$SERVER_BASE/api/login", """{"username":"$userId","password":"$PASS"}""")
            return JSONObject(resp).getString("token")
        }

        fun <T> pollUntil(
            timeoutMs: Long = POLL_TIMEOUT_MS,
            intervalMs: Long = POLL_INTERVAL_MS,
            supplier: () -> T?
        ): T? {
            val deadline = System.currentTimeMillis() + timeoutMs
            while (System.currentTimeMillis() < deadline) {
                val v = supplier()
                if (v != null) return v
                Thread.sleep(intervalMs)
            }
            return null
        }

        /** 构造本地待发送文本消息的快捷方法 */
        fun newLocalTextMessage(
            conversationId: String,
            type: ConversationType = ConversationType.SINGLE,
            text: String,
            ext: Map<String, String> = emptyMap()
        ): Message {
            val localId = "local-${UUID.randomUUID()}"
            val now = nowEpochSeconds()
            return Message(
                messageId = localId,
                localId = localId,
                conversationId = conversationId,
                conversationType = type,
                from = DEVICE_USER,
                to = conversationId,
                type = MessageType.TEXT,
                text = text,
                timestamp = now,
                localTimestamp = now,
                status = MessageStatus.SENDING,
                direction = MessageDirection.SEND,
                ext = ext
            )
        }
    }

    private fun setupKit() {
        val cfg = KitConfig(tokenProvider = { userId -> fetchToken(userId) })
        EmKitSdk.setup(EMClient.getInstance(), cfg)
    }

    @Before
    fun setUp() {
        if (!sdkInitialized) {
            val ctx = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
            if (appKey.isEmpty()) {
                val resp = httpPost("$SERVER_BASE/api/login", """{"username":"$DEVICE_USER","password":"$PASS"}""")
                appKey = JSONObject(resp).optString("appKey")
            }
            val key = appKey
            val options = EMOptions()
            options.setAppKey(key)
            options.setIncludeSendMessageInMessageListener(false)
            EMClient.getInstance().init(ctx, options)
            sdkInitialized = true
        }
        EmKit.reset()
        DataLayer.reset()
        if (EMClient.getInstance().isLoggedIn) {
            try {
                EMClient.getInstance().logout(false)
            } catch (_: Exception) {}
            Thread.sleep(500)
        }
    }

    @After
    fun tearDown() {
        try {
            if (EMClient.getInstance().isLoggedIn) {
                EMClient.getInstance().logout(false)
                Thread.sleep(300)
            }
        } catch (_: Exception) {}
        EmKitSdk.teardown()
        EmKit.reset()
        DataLayer.reset()
    }

    // ================================================================
    // E1: 登录与连接状态事件
    // ================================================================
    @Test
    fun e01_login_connection_changed(): Unit = runBlocking {
        setupKit()
        val events = mutableListOf<ConnectionState>()
        val cancel = EmKitSdk.onConnectionChanged { events.add(it) }

        EmKitSdk.login(DEVICE_USER)

        assertTrue("应已登录", EMClient.getInstance().isLoggedIn)
        assertEquals("当前用户应匹配", DEVICE_USER, EMClient.getInstance().currentUser)

        val got = pollUntil { if (events.contains(ConnectionState.CONNECTED)) ConnectionState.CONNECTED else null }
        assertNotNull("应收到 connection.changed CONNECTED", got)
        cancel()
    }

    // ================================================================
    // E2: 离线消息同步与会话列表展示
    // ================================================================
    @Test
    fun e02_offline_messages_conversation_list(): Unit = runBlocking {
        setupKit()
        val runId = UUID.randomUUID().toString()
        for (i in 1..3) {
            botSend(DEVICE_USER, "emkit offline msg", mapOf("emkitRun" to runId, "msgN" to "$i"))
            Thread.sleep(200)
        }
        Thread.sleep(500)

        EmKitSdk.login(DEVICE_USER)
        EmKit.run(Ops.conversationLoadList, ConversationLoadListInput())

        val conv = pollUntil {
            DataLayer.conversations.value.find { c ->
                c.conversationId == BOT_USER && c.unreadCount >= 3
            }
        }
        assertNotNull("会话列表中应出现 emkit_bot 且未读 >= 3", conv)
        assertEquals("emkit offline msg", conv!!.lastMessage?.text)
    }

    // ================================================================
    // E3: 打开会话加载历史消息 + 标为已读
    // ================================================================
    @Test
    fun e03_open_conversation_load_history_mark_read(): Unit = runBlocking {
        setupKit()
        val runId = UUID.randomUUID().toString()
        for (i in 1..3) {
            botSend(DEVICE_USER, "emkit history msg", mapOf("emkitRun" to runId, "msgN" to "$i"))
            Thread.sleep(300)
        }
        Thread.sleep(500)

        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(1000)

        EmKit.run(
            Ops.messageLoadHistory,
            MessageLoadHistoryInput(conversationId = BOT_USER, type = ConversationType.SINGLE, limit = 20)
        )

        val window = DataLayer.getWindow(ConversationType.SINGLE, BOT_USER)
        val ourMsgs = window.filter { it.ext["emkitRun"] == runId }
        assertTrue("历史消息中应包含本次发送的 3 条消息", ourMsgs.size >= 3)

        val timestamps = ourMsgs.map { it.timestamp }
        assertEquals("历史消息应按时间升序排列", timestamps.sorted(), timestamps)

        EmKit.run(Ops.conversationMarkRead, ConversationMarkReadInput(BOT_USER, ConversationType.SINGLE))

        val unreadZero = pollUntil {
            val u = EMClient.getInstance().chatManager()
                .getConversation(BOT_USER, EMConversation.EMConversationType.Chat)
                ?.unreadMsgCount ?: -1
            if (u == 0) 0 else null
        }
        assertNotNull("标已读后 SDK 未读数应归零", unreadZero)
        val dlUnread = DataLayer.conversations.value.find { it.conversationId == BOT_USER }?.unreadCount ?: -1
        assertEquals("DataLayer 未读数应归零", 0, dlUnread)
    }

    // ================================================================
    // E4: 真实发送文本消息，去重且对端 bot 收到
    // ================================================================
    @Test
    fun e04_send_text_message(): Unit = runBlocking {
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(500)

        val testText = "e4-${UUID.randomUUID()}"
        val since = System.currentTimeMillis()
        DataLayer.activeConversationKey = DataLayer.conversationKey(ConversationType.SINGLE, BOT_USER)

        val inputMsg = newLocalTextMessage(BOT_USER, ConversationType.SINGLE, testText)
        val output = EmKit.run(Ops.messageSend, MessageSendInput(inputMsg))

        assertEquals(MessageStatus.SENT, output.message.status)
        assertNotEquals(output.message.localId, output.message.messageId)

        val window = DataLayer.getWindow(ConversationType.SINGLE, BOT_USER)
        assertEquals("窗口中该消息应只出现一次", 1, window.count { it.text == testText })

        val botMsg = pollUntil {
            botInbox(DEVICE_USER, since).firstOrNull { it.optString("text") == testText }
        }
        assertNotNull("对端 bot 应收到文本消息", botMsg)
    }

    // ================================================================
    // E5: 在线收消息（窗口已打开）→ 仅出现一次且未读保持 0
    // ================================================================
    @Test
    fun e05_online_receive_unread_stays_0(): Unit = runBlocking {
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(500)

        DataLayer.activeConversationKey = DataLayer.conversationKey(ConversationType.SINGLE, BOT_USER)
        EMClient.getInstance().chatManager().asyncClearConversationUnreadMessageCount(
            BOT_USER,
            object : EMCallBack {
                override fun onSuccess() {}
                override fun onError(code: Int, msg: String?) {}
            }
        )
        Thread.sleep(300)

        val runId = UUID.randomUUID().toString()
        botSend(DEVICE_USER, "emkit test receive", mapOf("emkitRun" to runId))

        val msg = pollUntil {
            DataLayer.getWindow(ConversationType.SINGLE, BOT_USER).firstOrNull { it.ext["emkitRun"] == runId }
        }
        assertNotNull("在线消息应实时进入窗口", msg)
        assertEquals(1, DataLayer.getWindow(ConversationType.SINGLE, BOT_USER).count { it.ext["emkitRun"] == runId })

        val unreadZero = pollUntil {
            val u = EMClient.getInstance().chatManager()
                .getConversation(BOT_USER, EMConversation.EMConversationType.Chat)
                ?.unreadMsgCount ?: -1
            if (u == 0) 0 else null
        }
        assertNotNull("会话打开状态下未读数应保持 0", unreadZero)
    }

    // ================================================================
    // E6: 拦截器改写扩展字段 + 写回数据层 + 对端收到扩展字段
    // ================================================================
    @Test
    fun e06_intercept_ext_write_back(): Unit = runBlocking {
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(500)

        val traceValue = UUID.randomUUID().toString()
        EmKit.intercept(Ops.messageSend) { input, next ->
            val modified = input.copy(
                message = input.message.copy(ext = input.message.ext + ("emkitTrace" to traceValue))
            )
            next(modified)
        }

        val testText = "e6-${UUID.randomUUID()}"
        val since = System.currentTimeMillis()
        DataLayer.activeConversationKey = DataLayer.conversationKey(ConversationType.SINGLE, BOT_USER)

        val output = EmKit.run(Ops.messageSend, MessageSendInput(newLocalTextMessage(BOT_USER, text = testText)))
        assertEquals(traceValue, output.message.ext["emkitTrace"])

        val windowMsg = pollUntil {
            DataLayer.getWindow(ConversationType.SINGLE, BOT_USER)
                .find { it.text == testText && it.ext["emkitTrace"] == traceValue }
        }
        assertNotNull("DataLayer 应包含拦截器追加的 emkitTrace", windowMsg)

        val botMsg = pollUntil {
            botInbox(DEVICE_USER, since).firstOrNull { it.optString("text") == testText }
        }
        assertNotNull("对端 bot 应收到消息", botMsg)
        assertEquals(traceValue, botMsg?.optJSONObject("ext")?.optString("emkitTrace"))
    }

    // ================================================================
    // E7: 登出重连对账（离线期间 2 条消息不重不漏）
    // ================================================================
    @Test
    fun e07_reconnect_reconcile(): Unit = runBlocking {
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(500)
        EmKit.run(Ops.conversationLoadList, ConversationLoadListInput())
        Thread.sleep(300)

        EMClient.getInstance().logout(false)
        Thread.sleep(500)
        DataLayer.reset()
        EmKit.reset()

        val runId = UUID.randomUUID().toString()
        botSend(DEVICE_USER, "emkit reconnect one", mapOf("emkitRun" to runId, "which" to "one"))
        Thread.sleep(200)
        botSend(DEVICE_USER, "emkit reconnect two", mapOf("emkitRun" to runId, "which" to "two"))
        Thread.sleep(500)

        DataLayer.activeConversationKey = DataLayer.conversationKey(ConversationType.SINGLE, BOT_USER)
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(1000)

        EmKit.run(Ops.messageLoadHistory, MessageLoadHistoryInput(BOT_USER, ConversationType.SINGLE, limit = 50))
        val window = DataLayer.getWindow(ConversationType.SINGLE, BOT_USER)
        assertEquals(1, window.count { it.ext["emkitRun"] == runId && it.ext["which"] == "one" })
        assertEquals(1, window.count { it.ext["emkitRun"] == runId && it.ext["which"] == "two" })
    }

    // ================================================================
    // E8: 真实发送图片消息（真实上传 image.jpg 至环信服务器）
    // ================================================================
    @Test
    fun e08_send_image_message(): Unit = runBlocking {
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(500)

        // 从 androidTest assets 拷贝真实测试图片到应用缓存目录
        val testCtx = InstrumentationRegistry.getInstrumentation().context
        val targetCtx = InstrumentationRegistry.getInstrumentation().targetContext
        val imgFile = File(targetCtx.cacheDir, "e2e_image_${System.currentTimeMillis()}.jpg")
        testCtx.assets.open("image.jpg").use { input ->
            imgFile.outputStream().use { output -> input.copyTo(output) }
        }
        assertTrue("测试图片文件应存在且非空", imgFile.exists() && imgFile.length() > 0)

        val localId = "local-img-${UUID.randomUUID()}"
        val now = nowEpochSeconds()
        val imgMsg = Message(
            messageId = localId,
            localId = localId,
            conversationId = BOT_USER,
            conversationType = ConversationType.SINGLE,
            from = DEVICE_USER,
            to = BOT_USER,
            type = MessageType.IMAGE,
            attachment = Attachment(localPath = imgFile.absolutePath, fileName = "image.jpg"),
            timestamp = now,
            localTimestamp = now,
            status = MessageStatus.SENDING,
            direction = MessageDirection.SEND,
            ext = emptyMap()
        )

        val out = EmKit.run(Ops.messageSend, MessageSendInput(imgMsg))
        assertEquals(MessageStatus.SENT, out.message.status)
        assertEquals(MessageType.IMAGE, out.message.type)
        assertFalse("图片上传成功后应有 remoteUrl", out.message.attachment?.remoteUrl.isNullOrEmpty())
        imgFile.delete()
    }

    // ================================================================
    // E9: 真实发送位置消息（GCJ-02）与名片消息（userCard）
    // ================================================================
    @Test
    fun e09_send_location_and_user_card_messages(): Unit = runBlocking {
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(500)

        // 1. 位置消息（使用内置位置插件产出坐标）
        val picked = EmKit.run(Ops.locationPick, Unit)
        val locLocalId = "local-loc-${UUID.randomUUID()}"
        val now = nowEpochSeconds()
        val locMsg = Message(
            messageId = locLocalId,
            localId = locLocalId,
            conversationId = BOT_USER,
            conversationType = ConversationType.SINGLE,
            from = DEVICE_USER,
            to = BOT_USER,
            type = MessageType.LOCATION,
            location = picked.location,
            timestamp = now,
            localTimestamp = now,
            status = MessageStatus.SENDING,
            direction = MessageDirection.SEND,
            ext = mapOf("coordType" to "gcj02")
        )
        val locOut = EmKit.run(Ops.messageSend, MessageSendInput(locMsg))
        assertEquals(MessageStatus.SENT, locOut.message.status)
        assertEquals(MessageType.LOCATION, locOut.message.type)
        assertNotNull("返回消息应包含位置信息", locOut.message.location)
        assertEquals("gcj02", locOut.message.ext["coordType"])

        // 2. 名片消息
        val cardLocalId = "local-card-${UUID.randomUUID()}"
        val cardMsg = Message(
            messageId = cardLocalId,
            localId = cardLocalId,
            conversationId = BOT_USER,
            conversationType = ConversationType.SINGLE,
            from = DEVICE_USER,
            to = BOT_USER,
            type = MessageType.USER_CARD,
            card = UserCard(userId = DEVICE_USER, nickname = "Android 测试号", avatarUrl = null),
            timestamp = now,
            localTimestamp = now,
            status = MessageStatus.SENDING,
            direction = MessageDirection.SEND,
            ext = emptyMap()
        )
        val cardOut = EmKit.run(Ops.messageSend, MessageSendInput(cardMsg))
        assertEquals(MessageStatus.SENT, cardOut.message.status)
        assertEquals(MessageType.USER_CARD, cardOut.message.type)
        assertEquals(DEVICE_USER, cardOut.message.card?.userId)
    }

    // ================================================================
    // E10: 真实消息撤回与删除
    // ================================================================
    @Test
    fun e10_message_recall_and_delete(): Unit = runBlocking {
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(500)

        // 发送第一条并撤回
        val msg1 = EmKit.run(
            Ops.messageSend,
            MessageSendInput(newLocalTextMessage(BOT_USER, text = "e10-recall-${UUID.randomUUID()}"))
        ).message
        assertTrue(DataLayer.getWindow(ConversationType.SINGLE, BOT_USER).any { it.messageId == msg1.messageId })

        EmKit.run(Ops.messageRecall, MessageRecallInput(msg1.messageId))
        assertFalse(
            "撤回后消息应从 DataLayer 移除",
            DataLayer.getWindow(ConversationType.SINGLE, BOT_USER).any { it.messageId == msg1.messageId }
        )

        // 发送第二条并本地删除
        val msg2 = EmKit.run(
            Ops.messageSend,
            MessageSendInput(newLocalTextMessage(BOT_USER, text = "e10-delete-${UUID.randomUUID()}"))
        ).message
        assertTrue(DataLayer.getWindow(ConversationType.SINGLE, BOT_USER).any { it.messageId == msg2.messageId })

        EmKit.run(Ops.messageDelete, MessageDeleteInput(msg2.messageId))
        assertFalse(
            "删除后消息应从 DataLayer 移除",
            DataLayer.getWindow(ConversationType.SINGLE, BOT_USER).any { it.messageId == msg2.messageId }
        )
    }

    // ================================================================
    // E11: 真实会话置顶与取消置顶
    // ================================================================
    @Test
    fun e11_conversation_pin_and_unpin(): Unit = runBlocking {
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(500)

        // 先确保与 emkit_bot 存在会话
        EmKit.run(Ops.conversationLoadList, ConversationLoadListInput())

        // 置顶
        EmKit.run(Ops.conversationSetPinned, ConversationSetPinnedInput(BOT_USER, ConversationType.SINGLE, pinned = true))
        val pinnedConv = DataLayer.conversations.value.find { it.conversationId == BOT_USER }
        assertNotNull(pinnedConv)
        assertTrue("置顶后 DataLayer isPinned 应为 true", pinnedConv!!.isPinned)

        // 取消置顶
        EmKit.run(Ops.conversationSetPinned, ConversationSetPinnedInput(BOT_USER, ConversationType.SINGLE, pinned = false))
        val unpinnedConv = DataLayer.conversations.value.find { it.conversationId == BOT_USER }
        assertNotNull(unpinnedConv)
        assertFalse("取消置顶后 DataLayer isPinned 应为 false", unpinnedConv!!.isPinned)
    }

    // ================================================================
    // E12: 真实好友申请与联系人列表加载
    // ================================================================
    @Test
    fun e12_contact_send_request_and_load_list(): Unit = runBlocking {
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(500)

        // 向 emkit_bot 发送好友申请（若已是好友服务端也会正常返回成功或幂等）
        EmKit.run(Ops.contactSendRequest, ContactSendRequestInput(userId = BOT_USER, reason = "E2E 好友测试"))

        // 加载联系人列表不报错
        val listOut = EmKit.run(Ops.contactLoadList, Unit)
        assertNotNull("联系人列表结果不应为空", listOut.items)
    }

    // ================================================================
    // E13: 真实建群、拉群信息/成员、发群消息并解散测试群
    // ================================================================
    @Test
    fun e13_group_create_fetch_send_message_and_destroy(): Unit = runBlocking {
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(500)

        val groupName = "EmKitE2E-${UUID.randomUUID().toString().take(6)}"
        val createOut = EmKit.run(
            Ops.groupCreate,
            GroupCreateInput(
                name = groupName,
                description = "Android 一期 E2E 测试群",
                memberIds = listOf(BOT_USER),
                allowMemberInvite = true
            )
        )
        val groupId = createOut.groupId
        assertTrue("创建群组应返回有效 groupId", groupId.isNotEmpty())

        try {
            // 拉取群详情
            val infoOut = EmKit.run(Ops.groupFetchInfo, GroupFetchInfoInput(groupId))
            assertEquals(groupName, infoOut.group.name)

            // 拉取群成员
            val membersOut = EmKit.run(Ops.groupLoadMembers, GroupLoadMembersInput(groupId))
            assertTrue("群成员中应包含群主", membersOut.items.any { it.userId == DEVICE_USER })

            // 发送群消息
            val groupText = "e13-group-${UUID.randomUUID()}"
            val msgOut = EmKit.run(
                Ops.messageSend,
                MessageSendInput(newLocalTextMessage(groupId, ConversationType.GROUP, groupText))
            )
            assertEquals(MessageStatus.SENT, msgOut.message.status)
            assertEquals(ConversationType.GROUP, msgOut.message.conversationType)
            assertEquals(groupId, msgOut.message.conversationId)
            assertTrue(
                "群消息窗口应包含已发送消息",
                DataLayer.getWindow(ConversationType.GROUP, groupId).any { it.messageId == msgOut.message.messageId }
            )
        } finally {
            // 测试结束务必解散临时测试群，保持测试环境干净
            EmKit.run(Ops.groupDestroy, GroupDestroyInput(groupId))
            assertFalse("解散后群应从 DataLayer 移除", DataLayer.groups.value.any { it.groupId == groupId })
        }
    }
}
