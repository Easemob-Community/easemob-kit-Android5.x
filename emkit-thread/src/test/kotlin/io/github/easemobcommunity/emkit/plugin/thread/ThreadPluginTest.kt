package io.github.easemobcommunity.emkit.plugin.thread

import io.github.easemobcommunity.emkit.catalog.ChatThreadInfo
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageDirection
import io.github.easemobcommunity.emkit.catalog.MessageLongPressActions
import io.github.easemobcommunity.emkit.catalog.MessageStatus
import io.github.easemobcommunity.emkit.catalog.MessageType
import io.github.easemobcommunity.emkit.catalog.PageIds
import io.github.easemobcommunity.emkit.catalog.SlotIds
import io.github.easemobcommunity.emkit.core.EmAction
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * 独立群话题插件（:emkit-thread）JVM 单元测试。
 */
class ThreadPluginTest {

    @Before
    fun setUp() {
        EmKit.reset()
        DataLayer.reset()
    }

    private fun sampleMsg(convType: ConversationType) = Message(
        messageId = "gm1",
        localId = "gm1",
        conversationId = "g1",
        conversationType = convType,
        from = "u1",
        to = "g1",
        type = MessageType.TEXT,
        text = "讨论一下二期方案",
        timestamp = 1000,
        localTimestamp = 1000,
        status = MessageStatus.SENT,
        direction = MessageDirection.SEND,
        ext = emptyMap()
    )

    @Test
    fun install_registersThreadPagesAndGroupOnlyAction() {
        EmKit.installPlugins(emptyList(), listOf(ThreadPlugin()))

        assertTrue(EmKit.isPluginInstalled(ThreadPlugin.PLUGIN_ID))
        assertTrue(EmKit.hasPage(PageIds.THREAD_LIST))
        assertTrue(EmKit.hasPage(PageIds.THREAD_CHAT))
        assertEquals(1, EmKit.getSlots(SlotIds.MESSAGE_BUBBLE_BOTTOM).size)

        // 单聊消息隐藏话题动作
        val singleActions = EmKit.resolveMessageActions(
            sampleMsg(ConversationType.SINGLE),
            listOf(EmAction(MessageLongPressActions.THREAD, "话题"))
        )
        assertFalse(singleActions.any { it.id == MessageLongPressActions.THREAD })

        // 群聊消息无话题时显示「创建话题」
        val groupMsg = sampleMsg(ConversationType.GROUP)
        DataLayer.upsertMessage(groupMsg)
        val createActions = EmKit.resolveMessageActions(groupMsg, emptyList())
        assertEquals("创建话题", createActions.find { it.id == MessageLongPressActions.THREAD }?.label)

        // 关联话题后同步更新消息 threadInfo，且菜单切换为「查看话题」
        val info = ChatThreadInfo(
            threadId = "th-1",
            threadName = "二期方案讨论",
            parentId = "g1",
            messageId = "gm1",
            ownerId = "u1",
            messageCount = 3,
            memberCount = 2,
            createdAt = 1010
        )
        DataLayer.upsertThread(info)
        assertEquals("th-1", DataLayer.findMessage("gm1")?.threadInfo?.threadId)
        val viewActions = EmKit.resolveMessageActions(groupMsg, emptyList())
        assertEquals("查看话题", viewActions.find { it.id == MessageLongPressActions.THREAD }?.label)
    }
}
