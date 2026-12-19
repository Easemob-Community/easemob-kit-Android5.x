package io.github.easemobcommunity.emkit

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hyphenate.chat.EMClient
import com.hyphenate.chat.EMOptions
import io.github.easemobcommunity.emkit.catalog.ConnectionState
import io.github.easemobcommunity.emkit.catalog.ConversationLoadListInput
import io.github.easemobcommunity.emkit.catalog.ConversationMarkReadInput
import io.github.easemobcommunity.emkit.catalog.ConversationSetPinnedInput
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageLoadHistoryInput
import io.github.easemobcommunity.emkit.catalog.MessageSendInput
import io.github.easemobcommunity.emkit.catalog.MessageStatus
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import io.github.easemobcommunity.emkit.sdk.KitConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * E2E instrumented tests for emkit Round 4 spike.
 * Tests run against real Hyphenate SDK + server-demo + peer-bot.
 *
 * device user: emkit_android_a
 * server-demo: http://10.0.2.2:3917
 * peer-bot:    http://10.0.2.2:3918
 * emulator:    emulator-5556
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class EmKitE2eTest {

    companion object {
        private const val TAG = "EmKitE2eTest"
        private const val DEVICE_USER = "emkit_android_a"
        private const val BOT_USER = "emkit_bot"
        private const val SERVER_BASE = "http://10.0.2.2:3917"
        private const val BOT_BASE = "http://10.0.2.2:3918"
        private const val PASS = "emkit-e2e-pass"
        private const val POLL_TIMEOUT_MS = 20_000L
        private const val POLL_INTERVAL_MS = 500L

        // Mirrored from TestApplication after @BeforeClass runs
        @Volatile private var appKey: String = ""
        @Volatile private var sdkInitialized = false

        @BeforeClass @JvmStatic
        fun suiteSetup() {
            // SDK is already initialized by TestApplication.onCreate() before any test code
            // runs. We just mirror the state here and ensure the device user exists.
            sdkInitialized = TestApplication.sdkInitialized
            appKey = TestApplication.appKey
            Log.d(TAG, "suiteSetup: sdkInitialized=$sdkInitialized appKey=$appKey")

            // Ensure device user exists on the server
            val ensureResp = httpPost("$BOT_BASE/users/ensure", """{"users":["$DEVICE_USER"]}""")
            Log.d(TAG, "users/ensure: $ensureResp")
        }

        // ---- HTTP helpers ----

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
            val json = try { JSONObject(resp) } catch (e: Exception) {
                Log.e(TAG, "botSend: JSON parse failed: $resp")
                JSONObject()
            }
            if (json.has("error")) {
                Log.e(TAG, "botSend error: ${json.optString("error")} text='$text'")
            }
            return json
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

        // Poll until predicate is true or timeout
        fun <T> pollUntil(timeoutMs: Long = POLL_TIMEOUT_MS, intervalMs: Long = POLL_INTERVAL_MS, supplier: () -> T?): T? {
            val deadline = System.currentTimeMillis() + timeoutMs
            while (System.currentTimeMillis() < deadline) {
                val v = supplier()
                if (v != null) return v
                Thread.sleep(intervalMs)
            }
            return null
        }
    }

    private fun setupKit(extraOptions: (() -> Unit)? = null) {
        val cfg = KitConfig(tokenProvider = { userId -> fetchToken(userId) })
        EmKitSdk.setup(EMClient.getInstance(), cfg)
    }

    @Before
    fun setUp() {
        // Ensure SDK is initialized; normally done by TestApplication.onCreate().
        // Assign appKey to a local first: inside apply {} the name `appKey` would bind
        // to EMOptions.appkey (empty) instead of the companion field.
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
        // Logout if logged in
        if (EMClient.getInstance().isLoggedIn) {
            try { EMClient.getInstance().logout(false) } catch (_: Exception) {}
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
    // E1: Login - auth.login via tokenProvider; connection.changed CONNECTED
    // ================================================================
    @Test
    fun e1_login_connection_changed() { runBlocking {
        setupKit()

        val events = mutableListOf<ConnectionState>()
        val cancel = EmKitSdk.onConnectionChanged { events.add(it) }

        EmKitSdk.login(DEVICE_USER)

        // After login, should be connected
        assertTrue("Should be logged in", EMClient.getInstance().isLoggedIn)
        assertEquals("Current user", DEVICE_USER, EMClient.getInstance().currentUser)

        // Poll for CONNECTED event
        val got = pollUntil { if (events.contains(ConnectionState.CONNECTED)) ConnectionState.CONNECTED else null }
        assertNotNull("Should receive connection.changed CONNECTED", got)
        cancel()
        Log.d(TAG, "E1 passed: connection events=$events")
    } }

    // ================================================================
    // E2: Offline messages - bot sends 3 msgs before login; after login
    //     conversation list shows unread=3, last message text correct
    // ================================================================
    @Test
    fun e2_offline_messages_conversation_list() { runBlocking {
        setupKit()

        val since = System.currentTimeMillis()
        // Uniqueness via ext.emkitRun; plain text to avoid content-moderation rejection
        val runId = UUID.randomUUID().toString()

        // Bot sends 3 messages before login
        for (i in 1..3) {
            val sr = botSend(DEVICE_USER, "emkit offline msg", mapOf("emkitRun" to runId, "msgN" to "$i"))
            Log.d(TAG, "E2 botSend $i resp=$sr")
            Thread.sleep(200)
        }
        Thread.sleep(500)

        // Now login
        EmKitSdk.login(DEVICE_USER)

        // Load conversations
        EmKit.run(Ops.conversationLoadList, ConversationLoadListInput())

        // Poll for conversation with emkit_bot to appear with unread >= 3
        val conv = pollUntil {
            DataLayer.conversations.value.find { c ->
                c.conversationId == BOT_USER && c.unreadCount >= 3
            }
        }
        assertNotNull("Conversation with emkit_bot should appear with unread>=3", conv)
        // Last message should be from this run
        val lastMsg = conv!!.lastMessage
        Log.d(TAG, "E2 lastMessage text=${lastMsg?.text} ext=${lastMsg?.ext} unread=${conv.unreadCount}")
        assertTrue("Last message text should be emkit offline msg", lastMsg?.text == "emkit offline msg")
        Log.d(TAG, "E2 passed")
    } }

    // ================================================================
    // E3: Open conversation - load history 3 messages in order;
    //     markRead → unread=0 from SDK
    // ================================================================
    @Test
    fun e3_open_conversation_load_history_mark_read() { runBlocking {
        setupKit()

        // Uniqueness via ext.emkitRun; plain text to avoid content-moderation rejection
        val runId = UUID.randomUUID().toString()

        // Bot sends 3 messages
        for (i in 1..3) {
            val sr = botSend(DEVICE_USER, "emkit history msg", mapOf("emkitRun" to runId, "msgN" to "$i"))
            Log.d(TAG, "E3 botSend $i resp=$sr")
            Thread.sleep(300)
        }
        Thread.sleep(500)

        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(1000) // allow SDK to sync offline messages

        // Load history
        EmKit.run(Ops.messageLoadHistory, MessageLoadHistoryInput(
            conversationId = BOT_USER,
            type = ConversationType.SINGLE,
            limit = 20
        ))

        val window = DataLayer.getWindow(ConversationType.SINGLE, BOT_USER)
        val ourMsgs = window.filter { it.ext["emkitRun"] == runId }
        Log.d(TAG, "E3 window size=${window.size}, ourMsgs=${ourMsgs.size}")
        assertTrue("Should have at least 3 messages from e3", ourMsgs.size >= 3)

        // Check chronological order (serverTimestamp ascending)
        val timestamps = ourMsgs.map { it.serverTimestamp }
        assertEquals("Messages should be sorted by time", timestamps.sorted(), timestamps)

        // markRead
        EmKit.run(Ops.conversationMarkRead, ConversationMarkReadInput(
            conversationId = BOT_USER,
            type = ConversationType.SINGLE
        ))

        // Poll for unread=0 from SDK
        val unreadZero = pollUntil {
            val sdkUnread = EMClient.getInstance().chatManager()
                .getConversation(BOT_USER, com.hyphenate.chat.EMConversation.EMConversationType.Chat)
                ?.getUnreadMsgCount() ?: -1
            if (sdkUnread == 0) 0 else null
        }
        assertNotNull("SDK unread should be 0 after markRead", unreadZero)

        // DataLayer should also show 0
        val dlUnread = DataLayer.conversations.value
            .find { it.conversationId == BOT_USER }?.unreadCount ?: -1
        assertEquals("DataLayer unread should be 0", 0, dlUnread)
        Log.d(TAG, "E3 passed")
    } }

    // ================================================================
    // E4: Send message - window transitions sending→sent; exactly 1 entry;
    //     bot receives text
    // ================================================================
    @Test
    fun e4_send_message() { runBlocking {
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(500)

        val testText = "e4-${UUID.randomUUID()}"
        val since = System.currentTimeMillis()

        // Snapshot before send
        val sendingStates = mutableListOf<MessageStatus>()
        var localIdSeen: String? = null

        // Set active conv so incoming echo is handled
        DataLayer.activeConversationKey = DataLayer.conversationKey(ConversationType.SINGLE, BOT_USER)

        // Build input message (without ext for E4)
        val inputMsg = Message(
            messageId = "local-${UUID.randomUUID()}",
            conversationId = BOT_USER,
            conversationType = ConversationType.SINGLE,
            from = DEVICE_USER,
            to = BOT_USER,
            type = "text",
            text = testText
        )

        // Send
        val output = EmKit.run(Ops.messageSend, MessageSendInput(message = inputMsg))

        val sentMsg = output.message
        Log.d(TAG, "E4 sent: msgId=${sentMsg.messageId} localId=${sentMsg.localId} status=${sentMsg.status}")

        assertEquals("Status should be SENT", MessageStatus.SENT, sentMsg.status)
        assertNotEquals("Server msgId should differ from localId", sentMsg.localId, sentMsg.messageId)

        // Window should have exactly 1 message with this text (no dup local+server)
        val window = DataLayer.getWindow(ConversationType.SINGLE, BOT_USER)
        val matchingInWindow = window.filter { it.text == testText }
        Log.d(TAG, "E4 window size=${window.size} matchingInWindow=${matchingInWindow.size}")
        // With includeSendMessageInMessageListener=true the SDK will also call onMessageReceived
        // DataLayer upsert by messageId deduplicates, so there should be exactly 1
        assertEquals("Should be exactly 1 message with our text", 1, matchingInWindow.size)

        // Bot should receive it
        val botMsg = pollUntil {
            botInbox(DEVICE_USER, since).firstOrNull { it.optString("text") == testText }
        }
        assertNotNull("Bot should receive our message", botMsg)
        Log.d(TAG, "E4 passed: botMsg=$botMsg")
    } }

    // ================================================================
    // E5: Online receive - chat window open, bot sends 1 msg → appears once, unread=0
    // ================================================================
    @Test
    fun e5_online_receive_unread_stays_0() { runBlocking {
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(500)

        // Open conversation (mark as active so incoming marks read)
        DataLayer.activeConversationKey = DataLayer.conversationKey(ConversationType.SINGLE, BOT_USER)
        // Clear unread baseline
        EMClient.getInstance().chatManager().asyncClearConversationUnreadMessageCount(
            BOT_USER, object : com.hyphenate.EMCallBack {
                override fun onSuccess() {}
                override fun onError(code: Int, msg: String?) {}
            }
        )
        Thread.sleep(300)

        val since = System.currentTimeMillis()
        // Uniqueness via ext.emkitRun; plain text to avoid content-moderation rejection
        val runId = UUID.randomUUID().toString()

        // Bot sends 1 message while window is open
        val sendResp = botSend(DEVICE_USER, "emkit test receive", mapOf("emkitRun" to runId))
        Log.d(TAG, "E5 botSend resp=$sendResp")

        // Poll for message in window matching our runId
        val msg = pollUntil {
            DataLayer.getWindow(ConversationType.SINGLE, BOT_USER)
                .firstOrNull { it.ext["emkitRun"] == runId }
        }
        assertNotNull("Message should appear in window", msg)

        // Check no duplicates
        val window = DataLayer.getWindow(ConversationType.SINGLE, BOT_USER)
        val count = window.count { it.ext["emkitRun"] == runId }
        assertEquals("Message should appear exactly once", 1, count)

        // Unread should stay 0 (window is open)
        val sdkUnread = EMClient.getInstance().chatManager()
            .getConversation(BOT_USER, com.hyphenate.chat.EMConversation.EMConversationType.Chat)
            ?.getUnreadMsgCount() ?: -1
        Log.d(TAG, "E5 sdkUnread=$sdkUnread")
        // Allow brief window for async clearUnread to complete
        val unreadZero = pollUntil {
            val u = EMClient.getInstance().chatManager()
                .getConversation(BOT_USER, com.hyphenate.chat.EMConversation.EMConversationType.Chat)
                ?.getUnreadMsgCount() ?: -1
            if (u == 0) 0 else null
        }
        assertNotNull("Unread should be 0 while window open", unreadZero)
        Log.d(TAG, "E5 passed")
    } }

    // ================================================================
    // E6: Intercept + write-back - intercept message.send adds ext.emkitTrace;
    //     bot receives ext; data layer snapshot has ext
    // ================================================================
    @Test
    fun e6_intercept_ext_write_back() { runBlocking {
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(500)

        val traceValue = UUID.randomUUID().toString()

        // Register interceptor
        EmKit.intercept(Ops.messageSend) { input, next ->
            val modified = input.copy(
                message = input.message.copy(
                    ext = input.message.ext + ("emkitTrace" to traceValue)
                )
            )
            next(modified)
        }

        val testText = "e6-${UUID.randomUUID()}"
        val since = System.currentTimeMillis()

        DataLayer.activeConversationKey = DataLayer.conversationKey(ConversationType.SINGLE, BOT_USER)

        val inputMsg = Message(
            messageId = "local-${UUID.randomUUID()}",
            conversationId = BOT_USER,
            conversationType = ConversationType.SINGLE,
            from = DEVICE_USER,
            to = BOT_USER,
            type = "text",
            text = testText
        )
        val output = EmKit.run(Ops.messageSend, MessageSendInput(message = inputMsg))

        // 1. Output message should have emkitTrace
        val outExt = output.message.ext
        Log.d(TAG, "E6 output.message.ext=$outExt")
        assertEquals("Output message should carry emkitTrace", traceValue, outExt["emkitTrace"])

        // 2. DataLayer snapshot should have emkitTrace
        val windowMsg = pollUntil {
            DataLayer.getWindow(ConversationType.SINGLE, BOT_USER)
                .find { it.text == testText && it.ext["emkitTrace"] == traceValue }
        }
        assertNotNull("DataLayer snapshot should have emkitTrace", windowMsg)

        // 3. Bot inbox should show ext.emkitTrace
        val botMsg = pollUntil {
            botInbox(DEVICE_USER, since).firstOrNull { it.optString("text") == testText }
        }
        assertNotNull("Bot should receive our message", botMsg)
        // ext field in bot inbox
        val botExt = botMsg?.optJSONObject("ext")
        Log.d(TAG, "E6 botMsg ext=$botExt")
        assertNotNull("Bot message should have ext", botExt)
        assertEquals("Bot message ext.emkitTrace should match", traceValue, botExt?.optString("emkitTrace"))
        Log.d(TAG, "E6 passed")
    } }

    // ================================================================
    // E7: Reconnect reconciliation - logout; bot sends 2 msgs; login again;
    //     window has the 2 msgs each exactly once
    // ================================================================
    @Test
    fun e7_reconnect_reconcile() { runBlocking {
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(500)

        // Initial load to establish conversation
        EmKit.run(Ops.conversationLoadList, ConversationLoadListInput())
        Thread.sleep(300)

        // Logout (simulates disconnect)
        EMClient.getInstance().logout(false)
        Thread.sleep(500)

        // Clear data layer (logout clears it per spec §7)
        DataLayer.reset()
        EmKit.reset()

        // Bot sends 2 messages while offline; plain text, uniqueness via ext
        val runId = UUID.randomUUID().toString()
        val r1 = botSend(DEVICE_USER, "emkit reconnect one", mapOf("emkitRun" to runId, "which" to "one"))
        Log.d(TAG, "E7 botSend one resp=$r1")
        Thread.sleep(200)
        val r2 = botSend(DEVICE_USER, "emkit reconnect two", mapOf("emkitRun" to runId, "which" to "two"))
        Log.d(TAG, "E7 botSend two resp=$r2")
        Thread.sleep(500)

        // Set active conversation for reconciliation
        DataLayer.activeConversationKey = DataLayer.conversationKey(ConversationType.SINGLE, BOT_USER)

        // Re-setup and login
        setupKit()
        EmKitSdk.login(DEVICE_USER)
        Thread.sleep(1000) // allow SDK to sync offline messages

        // Load history to populate window
        EmKit.run(Ops.messageLoadHistory, MessageLoadHistoryInput(
            conversationId = BOT_USER,
            type = ConversationType.SINGLE,
            limit = 50
        ))

        val window = DataLayer.getWindow(ConversationType.SINGLE, BOT_USER)
        Log.d(TAG, "E7 window size=${window.size}")
        window.forEach { Log.d(TAG, "  msg: ${it.messageId} text=${it.text}") }

        val t1msgs = window.filter { it.ext["emkitRun"] == runId && it.ext["which"] == "one" }
        val t2msgs = window.filter { it.ext["emkitRun"] == runId && it.ext["which"] == "two" }
        Log.d(TAG, "E7 t1 count=${t1msgs.size}, t2 count=${t2msgs.size}")

        assertEquals("t1 message should appear exactly once", 1, t1msgs.size)
        assertEquals("t2 message should appear exactly once", 1, t2msgs.size)
        Log.d(TAG, "E7 passed")
    } }
}
