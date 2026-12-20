package io.github.easemobcommunity.emkit

import io.github.easemobcommunity.emkit.catalog.BuiltinPluginIds
import io.github.easemobcommunity.emkit.catalog.CombineBody
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageDirection
import io.github.easemobcommunity.emkit.catalog.MessageLongPressActions
import io.github.easemobcommunity.emkit.catalog.MessageStatus
import io.github.easemobcommunity.emkit.catalog.MessageType
import io.github.easemobcommunity.emkit.catalog.MessageTypeIds
import io.github.easemobcommunity.emkit.catalog.PageIds
import io.github.easemobcommunity.emkit.catalog.PinnedMessageInfo
import io.github.easemobcommunity.emkit.catalog.QuoteRef
import io.github.easemobcommunity.emkit.catalog.SlotIds
import io.github.easemobcommunity.emkit.core.EmAction
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.EmKitPlugin
import io.github.easemobcommunity.emkit.core.EmPluginApi
import io.github.easemobcommunity.emkit.plugin.BuiltinPlugins
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.encodeQuoteRefJson
import io.github.easemobcommunity.emkit.sdk.parseQuoteRefJson
import io.github.easemobcommunity.emkit.ui.compose.toPreviewSummary
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * 二期核心能力与 5 个内置插件单元测试。
 * 覆盖多插件插槽叠加、QuoteRef 编解码与中间件、编辑态、置顶表、多选转发与合并卡片、举报导航以及插件替换。
 */
class Phase2UnitTest {

    @Before
    fun setUp() {
        EmKit.reset()
        DataLayer.reset()
    }

    private fun sampleMessage(
        id: String = "m1",
        convId: String = "u2",
        convType: ConversationType = ConversationType.SINGLE,
        direction: MessageDirection = MessageDirection.SEND,
        type: MessageType = MessageType.TEXT,
        text: String? = "hello world"
    ) = Message(
        messageId = id,
        localId = id,
        conversationId = convId,
        conversationType = convType,
        from = if (direction == MessageDirection.SEND) "u1" else "u2",
        to = convId,
        type = type,
        text = text,
        timestamp = 1000,
        localTimestamp = 1000,
        status = MessageStatus.SENT,
        direction = direction,
        ext = emptyMap()
    )

    @Test
    fun multiPluginSlots_stackWithoutOverwritingAndSupportReplaces() {
        val p1 = object : EmKitPlugin {
            override val id = "plugin.slot.a"
            override fun install(api: EmPluginApi) {
                api.registerSlot(SlotIds.MESSAGE_BUBBLE_BOTTOM) {}
            }
        }
        val p2 = object : EmKitPlugin {
            override val id = "plugin.slot.b"
            override fun install(api: EmPluginApi) {
                api.registerSlot(SlotIds.MESSAGE_BUBBLE_BOTTOM) {}
            }
        }
        EmKit.installPlugins(emptyList(), listOf(p1, p2))
        // 两个插件向同一插槽注册时应叠加保留，互不覆盖
        assertEquals(2, EmKit.getSlots(SlotIds.MESSAGE_BUBBLE_BOTTOM).size)

        // 第三个插件声明 replaces = [plugin.slot.a]，应替换掉旧插槽并保持总数合理
        val p3 = object : EmKitPlugin {
            override val id = "plugin.slot.c"
            override val replaces = listOf("plugin.slot.a")
            override fun install(api: EmPluginApi) {
                api.registerSlot(SlotIds.MESSAGE_BUBBLE_BOTTOM) {}
            }
        }
        EmKit.installPlugins(emptyList(), listOf(p3))
        assertEquals(2, EmKit.getSlots(SlotIds.MESSAGE_BUBBLE_BOTTOM).size)
    }

    @Test
    fun quotePlugin_encodesAndAttachesMsgQuoteInBeforeSend() = runBlocking {
        EmKit.installPlugins(BuiltinPlugins.all())
        assertTrue(EmKit.isPluginInstalled(BuiltinPluginIds.QUOTE))

        val original = sampleMessage(id = "orig-1", convId = "u2", text = "原始消息内容")
        DataLayer.setQuotingMessage("u2", original)

        val outgoing = sampleMessage(id = "new-1", convId = "u2", text = "回复内容")
        val processed = EmKit.runBeforeSend(outgoing)
        assertNotNull(processed)
        assertNotNull(processed!!.quote)
        assertEquals("orig-1", processed.quote!!.msgId)
        assertEquals("原始消息内容", processed.quote!!.msgPreview)
        // 同时验证 ext["msgQuote"] 可正常反序列化
        val parsed = parseQuoteRefJson(processed.ext["msgQuote"])
        assertEquals(processed.quote, parsed)
        // 发送后草稿自动清空
        assertNull(DataLayer.getQuotingMessage("u2"))

        // 单独验证 QuoteRef 编解码往返一致
        val ref = QuoteRef("m99", "alice", MessageType.IMAGE, "[图片]")
        assertEquals(ref, parseQuoteRefJson(encodeQuoteRefJson(ref)))
    }

    @Test
    fun editPlugin_showsEditOnlyForSelfTextAndUpdatesDataLayer() {
        EmKit.installPlugins(BuiltinPlugins.all())
        val selfText = sampleMessage(id = "m-edit", direction = MessageDirection.SEND, type = MessageType.TEXT, text = "旧内容")
        val peerText = sampleMessage(id = "m-peer", direction = MessageDirection.RECEIVE, type = MessageType.TEXT, text = "对方消息")
        val selfImg = sampleMessage(id = "m-img", direction = MessageDirection.SEND, type = MessageType.IMAGE, text = null)

        val selfActions = EmKit.resolveMessageActions(selfText, emptyList())
        assertTrue(selfActions.any { it.id == MessageLongPressActions.EDIT })

        val peerActions = EmKit.resolveMessageActions(peerText, listOf(EmAction(MessageLongPressActions.EDIT, "编辑")))
        assertFalse(peerActions.any { it.id == MessageLongPressActions.EDIT })

        val imgActions = EmKit.resolveMessageActions(selfImg, listOf(EmAction(MessageLongPressActions.EDIT, "编辑")))
        assertFalse(imgActions.any { it.id == MessageLongPressActions.EDIT })

        // 验证数据层编辑态幂等更新
        DataLayer.upsertMessage(selfText)
        DataLayer.updateMessageEdited("m-edit", "新内容", 2000)
        val updated = DataLayer.findMessage("m-edit")
        assertEquals("新内容", updated?.text)
        assertEquals(true, updated?.isEdited)
        assertEquals(2000, updated?.editedAt)
    }

    @Test
    fun pinPlugin_updatesPinnedStateAndTogglesActionLabel() {
        EmKit.installPlugins(BuiltinPlugins.all())
        val msg = sampleMessage(id = "m-pin", convId = "c1")
        DataLayer.upsertMessage(msg)

        // 置顶前菜单为「置顶」
        val beforePin = EmKit.resolveMessageActions(msg, emptyList()).find { it.id == MessageLongPressActions.PIN }
        assertEquals("置顶", beforePin?.label)

        // 写入置顶状态后，消息 isPinned 同步为 true 且菜单变为「取消置顶」
        DataLayer.addPinnedMessage(PinnedMessageInfo("m-pin", "c1", "u1", 1234))
        assertTrue(DataLayer.isMessagePinned("c1", "m-pin"))
        assertEquals(true, DataLayer.findMessage("m-pin")?.isPinned)
        val afterPin = EmKit.resolveMessageActions(msg, emptyList()).find { it.id == MessageLongPressActions.PIN }
        assertEquals("取消置顶", afterPin?.label)

        // 取消置顶后状态恢复
        DataLayer.removePinnedMessage("c1", "m-pin")
        assertFalse(DataLayer.isMessagePinned("c1", "m-pin"))
        assertEquals(false, DataLayer.findMessage("m-pin")?.isPinned)
    }

    @Test
    fun forwardAndReportPlugins_registerCombineRendererMultiSelectAndNavigation() {
        EmKit.installPlugins(BuiltinPlugins.all())

        // 验证合并转发消息全局渲染器与摘要文案
        assertNotNull(EmKit.getMessageRenderer(MessageTypeIds.COMBINE))
        val combineMsg = sampleMessage(id = "m-comb", type = MessageType.COMBINE, text = null)
            .copy(combine = CombineBody(title = "群聊记录", summary = "a: hi"))
        assertEquals("[聊天记录]", combineMsg.toPreviewSummary())

        // 验证多选状态机
        DataLayer.enterMultiSelect("c1", "m1")
        assertEquals(true, DataLayer.multiSelectActive.value["c1"])
        assertEquals(setOf("m1"), DataLayer.selectedMessageIds.value["c1"])
        DataLayer.toggleSelectMessage("c1", "m2")
        assertEquals(setOf("m1", "m2"), DataLayer.selectedMessageIds.value["c1"])
        DataLayer.toggleSelectMessage("c1", "m1")
        assertEquals(setOf("m2"), DataLayer.selectedMessageIds.value["c1"])
        DataLayer.exitMultiSelect("c1")
        assertNull(DataLayer.multiSelectActive.value["c1"])

        // 验证举报动作触发导航到 PageIds.REPORT_MESSAGE
        var navigatedPage: String? = null
        var navigatedMsgId: Any? = null
        EmKit.setPageNavigator { pageId, args ->
            navigatedPage = pageId
            navigatedMsgId = args["messageId"]
        }
        val reportAction = EmKit.resolveMessageActions(sampleMessage(id = "m-bad"), emptyList())
            .find { it.id == MessageLongPressActions.REPORT }
        assertNotNull(reportAction)
        reportAction!!.perform()
        assertEquals(PageIds.REPORT_MESSAGE, navigatedPage)
        assertEquals("m-bad", navigatedMsgId)
    }

    @Test
    fun hostPlugin_canReplaceBuiltinPhase2PluginWithoutConflict() {
        val customQuote = object : EmKitPlugin {
            override val id = "plugin.custom.quote"
            override val replaces = listOf(BuiltinPluginIds.QUOTE)
            override fun install(api: EmPluginApi) {
                api.registerSlot(SlotIds.COMPOSER_TOP) {}
            }
        }
        EmKit.installPlugins(BuiltinPlugins.all(), listOf(customQuote))
        assertTrue(EmKit.isPluginInstalled("plugin.custom.quote"))
        assertEquals(1, EmKit.getSlots(SlotIds.COMPOSER_TOP).size)
    }
}
