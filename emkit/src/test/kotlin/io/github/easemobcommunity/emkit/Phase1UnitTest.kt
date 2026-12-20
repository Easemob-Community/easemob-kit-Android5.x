package io.github.easemobcommunity.emkit

import io.github.easemobcommunity.emkit.catalog.ActionListIds
import io.github.easemobcommunity.emkit.catalog.BuiltinPluginIds
import io.github.easemobcommunity.emkit.catalog.ContactRequest
import io.github.easemobcommunity.emkit.catalog.ContactRequestStatus
import io.github.easemobcommunity.emkit.catalog.Conversation
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.DialogConfirmInput
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeatureCustomPayload
import io.github.easemobcommunity.emkit.catalog.Location
import io.github.easemobcommunity.emkit.catalog.LocationPickOutput
import io.github.easemobcommunity.emkit.catalog.LocationViewInput
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageDirection
import io.github.easemobcommunity.emkit.catalog.MessageStatus
import io.github.easemobcommunity.emkit.catalog.MessageType
import io.github.easemobcommunity.emkit.catalog.OpFinishedPayload
import io.github.easemobcommunity.emkit.catalog.OpStartedPayload
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.core.EmAction
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.EmKitPlugin
import io.github.easemobcommunity.emkit.core.EmPluginApi
import io.github.easemobcommunity.emkit.core.EmPluginConflictException
import io.github.easemobcommunity.emkit.core.EmPluginDependencyException
import io.github.easemobcommunity.emkit.plugin.BuiltinPlugins
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.ui.compose.formatChatTimeDivider
import io.github.easemobcommunity.emkit.ui.compose.formatDurationMmSs
import io.github.easemobcommunity.emkit.ui.compose.formatFileSize
import kotlinx.coroutines.runBlocking
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

/**
 * 一期核心机制单元测试：
 * 覆盖插件安装/替换/冲突/依赖、事件总线、消息中间件、动作定制与数据层幂等逻辑。
 */
class Phase1UnitTest {

    @Before
    fun setUp() {
        EmKit.reset()
        DataLayer.reset()
    }

    @Test
    fun builtinPlugins_installAndRunLocationAndConfirm() = runBlocking {
        EmKit.installPlugins(BuiltinPlugins.all())

        // 内置位置插件返回示例坐标
        val picked = EmKit.run(Ops.locationPick, Unit)
        assertEquals("望京 SOHO", picked.location.name)

        // location.view 触发 feature.custom 事件
        val events = mutableListOf<FeatureCustomPayload>()
        val cancel = EmKit.onEvent(EventNames.FEATURE_CUSTOM) { payload ->
            if (payload is FeatureCustomPayload) events.add(payload)
        }
        EmKit.run(Ops.locationView, LocationViewInput(picked.location, "m1"))
        cancel()
        assertEquals(1, events.size)
        assertEquals("location.view", events[0].actionId)

        // 内置确认框默认返回确认
        val confirm = EmKit.run(Ops.dialogConfirm, DialogConfirmInput("删除", "确认删除？", "删除", true))
        assertTrue(confirm.confirmed)
    }

    @Test
    fun hostPlugin_canReplaceBuiltinPluginWithoutConflict() = runBlocking {
        val amapPlugin = object : EmKitPlugin {
            override val id = "plugin.amap"
            override fun install(api: EmPluginApi) {
                api.overrideOp(Ops.locationPick) { _, _ ->
                    LocationPickOutput(Location(31.2304, 121.4737, "人民广场", "上海市黄浦区"))
                }
            }
        }
        EmKit.installPlugins(BuiltinPlugins.all(), listOf(amapPlugin))
        val out = EmKit.run(Ops.locationPick, Unit)
        assertEquals("人民广场", out.location.name)
    }

    @Test
    fun twoHostPlugins_sameOpWithoutReplaces_throwsConflict() {
        val p1 = object : EmKitPlugin {
            override val id = "plugin.map.a"
            override fun install(api: EmPluginApi) {
                api.overrideOp(Ops.locationPick) { _, _ ->
                    LocationPickOutput(Location(1.0, 1.0, "A", null))
                }
            }
        }
        val p2 = object : EmKitPlugin {
            override val id = "plugin.map.b"
            override fun install(api: EmPluginApi) {
                api.overrideOp(Ops.locationPick) { _, _ ->
                    LocationPickOutput(Location(2.0, 2.0, "B", null))
                }
            }
        }
        try {
            EmKit.installPlugins(BuiltinPlugins.all(), listOf(p1, p2))
            fail("预期应抛出 EmPluginConflictException")
        } catch (e: EmPluginConflictException) {
            assertEquals("plugin.map.a", e.existingOwner)
            assertEquals("plugin.map.b", e.newOwner)
        }
    }

    @Test
    fun twoHostPlugins_withExplicitReplaces_succeeds() = runBlocking {
        val p1 = object : EmKitPlugin {
            override val id = "plugin.map.a"
            override fun install(api: EmPluginApi) {
                api.overrideOp(Ops.locationPick) { _, _ ->
                    LocationPickOutput(Location(1.0, 1.0, "A", null))
                }
            }
        }
        val p2 = object : EmKitPlugin {
            override val id = "plugin.map.b"
            override val replaces = listOf("plugin.map.a")
            override fun install(api: EmPluginApi) {
                api.overrideOp(Ops.locationPick) { _, _ ->
                    LocationPickOutput(Location(2.0, 2.0, "B", null))
                }
            }
        }
        EmKit.installPlugins(BuiltinPlugins.all(), listOf(p1, p2))
        val out = EmKit.run(Ops.locationPick, Unit)
        assertEquals("B", out.location.name)
    }

    @Test
    fun pluginMissingDependency_throwsDependencyException() {
        val dependent = object : EmKitPlugin {
            override val id = "plugin.extra"
            override val requires = listOf("plugin.nonexistent")
            override fun install(api: EmPluginApi) {}
        }
        try {
            EmKit.installPlugins(BuiltinPlugins.all(), listOf(dependent))
            fail("预期应抛出 EmPluginDependencyException")
        } catch (e: EmPluginDependencyException) {
            assertEquals("plugin.extra", e.pluginId)
            assertEquals("plugin.nonexistent", e.missingDependency)
        }
    }

    @Test
    fun opExecution_emitsStartedAndFinishedEvents() = runBlocking {
        EmKit.installPlugins(BuiltinPlugins.all())
        val started = mutableListOf<String>()
        val finished = mutableListOf<OpFinishedPayload>()
        EmKit.onEvent(EventNames.OP_STARTED) { if (it is OpStartedPayload) started.add(it.op) }
        EmKit.onEvent(EventNames.OP_FINISHED) { if (it is OpFinishedPayload) finished.add(it) }

        EmKit.run(Ops.locationPick, Unit)
        assertEquals(listOf(Ops.locationPick.name), started)
        assertEquals(1, finished.size)
        assertNull(finished[0].errorCode)
    }

    @Test
    fun messageMiddlewares_modifyAndFilter() = runBlocking {
        val baseMsg = Message(
            messageId = "m1",
            localId = "m1",
            conversationId = "u2",
            conversationType = ConversationType.SINGLE,
            from = "u1",
            to = "u2",
            type = MessageType.TEXT,
            text = "hello",
            timestamp = 100,
            localTimestamp = 100,
            status = MessageStatus.SENDING,
            direction = MessageDirection.SEND,
            ext = emptyMap()
        )
        EmKit.addBeforeSendMiddleware { m -> m.copy(text = "${m.text} [signed]") }
        val modified = EmKit.runBeforeSend(baseMsg)
        assertNotNull(modified)
        assertEquals("hello [signed]", modified!!.text)

        EmKit.addAfterReceiveMiddleware { m -> if (m.text?.contains("spam") == true) null else m }
        assertNull(EmKit.runAfterReceive(baseMsg.copy(text = "spam ad")))
        assertNotNull(EmKit.runAfterReceive(baseMsg.copy(text = "normal")))
    }

    @Test
    fun actionCustomizer_filtersAndAppendsActions() {
        EmKit.customizeActions(ActionListIds.COMPOSER_PLUS) { defaults ->
            defaults.filterNot { it.id == "hidden" } + EmAction(id = "custom", label = "自定义")
        }
        val resolved = EmKit.resolveActions(
            ActionListIds.COMPOSER_PLUS,
            listOf(EmAction("a", "A"), EmAction("hidden", "H"))
        )
        assertEquals(listOf("a", "custom"), resolved.map { it.id })
    }

    @Test
    fun dataLayer_sortsPinnedConversationsAndDeduplicatesMessages() {
        DataLayer.upsertConversationList(
            listOf(
                Conversation("c1", ConversationType.SINGLE, 0, null, 100, isPinned = false, isMuted = false),
                Conversation("c2", ConversationType.SINGLE, 1, null, 50, isPinned = true, isMuted = false),
                Conversation("c3", ConversationType.SINGLE, 0, null, 200, isPinned = false, isMuted = false)
            )
        )
        assertEquals(listOf("c2", "c3", "c1"), DataLayer.conversations.value.map { it.conversationId })

        val localMsg = Message(
            messageId = "local-1",
            localId = "local-1",
            conversationId = "c1",
            conversationType = ConversationType.SINGLE,
            from = "me",
            to = "c1",
            type = MessageType.TEXT,
            text = "hi",
            timestamp = 100,
            localTimestamp = 100,
            status = MessageStatus.SENDING,
            direction = MessageDirection.SEND,
            ext = emptyMap()
        )
        DataLayer.upsertMessage(localMsg)
        DataLayer.promoteLocalToServer("local-1", localMsg.copy(messageId = "srv-1", status = MessageStatus.SENT))
        val window = DataLayer.getWindow(ConversationType.SINGLE, "c1")
        assertEquals(1, window.size)
        assertEquals("srv-1", window[0].messageId)

        // 好友申请按 userId 去重，仅保留最新
        DataLayer.upsertContactRequest(ContactRequest("u9", reason = "r1", timestamp = 10, status = ContactRequestStatus.PENDING))
        DataLayer.upsertContactRequest(ContactRequest("u9", reason = "r2", timestamp = 20, status = ContactRequestStatus.PENDING))
        assertEquals(1, DataLayer.contactRequests.value.size)
        assertEquals("r2", DataLayer.contactRequests.value[0].reason)
    }

    @Test
    fun richMediaFormatters_timeDividerDurationAndFileSize() {
        // 基准时间：2026-12-20 14:30:00（星期日）
        val baseCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 20, 14, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowMillis = baseCal.timeInMillis

        // 当天：HH:mm
        val todaySec = (nowMillis / 1000L).toInt()
        assertEquals("14:30", formatChatTimeDivider(todaySec, nowMillis))

        // 昨天：昨天 HH:mm
        val yesterdaySec = ((nowMillis - 86_400_000L) / 1000L).toInt()
        assertEquals("昨天 14:30", formatChatTimeDivider(yesterdaySec, nowMillis))

        // 3 天前（星期四）：星期四 HH:mm
        val threeDaysAgoSec = ((nowMillis - 3L * 86_400_000L) / 1000L).toInt()
        assertEquals("星期四 14:30", formatChatTimeDivider(threeDaysAgoSec, nowMillis))

        // 10 天前（12月10日）：12月10日 HH:mm
        val tenDaysAgoSec = ((nowMillis - 10L * 86_400_000L) / 1000L).toInt()
        assertEquals("12月10日 14:30", formatChatTimeDivider(tenDaysAgoSec, nowMillis))

        // 视频时长 M:SS
        assertEquals("0:01", formatDurationMmSs(500))
        assertEquals("0:05", formatDurationMmSs(5_000))
        assertEquals("1:05", formatDurationMmSs(65_000))

        // 文件大小格式化
        assertEquals("512 B", formatFileSize(512))
        assertEquals("2.0 KB", formatFileSize(2048))
        assertEquals("1.5 MB", formatFileSize((1.5 * 1024 * 1024).toInt()))
    }

    @Test
    fun dataLayer_tracksClampsAndClearsUploadProgress() {
        // 更新上传进度并验证 0..100 钳位
        DataLayer.updateUploadProgress("local-img-1", -10)
        assertEquals(0, DataLayer.uploadProgressFlow.value["local-img-1"])

        DataLayer.updateUploadProgress("local-img-1", 48)
        assertEquals(48, DataLayer.uploadProgressFlow.value["local-img-1"])

        DataLayer.updateUploadProgress("local-img-1", 150)
        assertEquals(100, DataLayer.uploadProgressFlow.value["local-img-1"])

        // 发送完成或失败后清理单条进度
        DataLayer.clearUploadProgress("local-img-1")
        assertNull(DataLayer.uploadProgressFlow.value["local-img-1"])

        // reset 时清空全部上传进度
        DataLayer.updateUploadProgress("local-file-2", 65)
        DataLayer.reset()
        assertTrue(DataLayer.uploadProgressFlow.value.isEmpty())
    }
}
