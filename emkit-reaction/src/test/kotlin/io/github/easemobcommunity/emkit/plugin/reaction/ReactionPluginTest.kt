package io.github.easemobcommunity.emkit.plugin.reaction

import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageDirection
import io.github.easemobcommunity.emkit.catalog.MessageLongPressActions
import io.github.easemobcommunity.emkit.catalog.MessageStatus
import io.github.easemobcommunity.emkit.catalog.MessageType
import io.github.easemobcommunity.emkit.catalog.SlotIds
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * 独立表情回应插件（:emkit-reaction）JVM 单元测试。
 */
class ReactionPluginTest {

    @Before
    fun setUp() {
        EmKit.reset()
        DataLayer.reset()
    }

    private fun sampleMsg() = Message(
        messageId = "m100",
        localId = "m100",
        conversationId = "u2",
        conversationType = ConversationType.SINGLE,
        from = "u1",
        to = "u2",
        type = MessageType.TEXT,
        text = "hi",
        timestamp = 1000,
        localTimestamp = 1000,
        status = MessageStatus.SENT,
        direction = MessageDirection.SEND,
        ext = emptyMap()
    )

    @Test
    fun install_registersSlotsAndMessageAction() {
        val plugin = ReactionPlugin()
        EmKit.installPlugins(emptyList(), listOf(plugin))

        assertTrue(EmKit.isPluginInstalled(ReactionPlugin.PLUGIN_ID))
        assertEquals(1, EmKit.getSlots(SlotIds.MESSAGE_BUBBLE_BOTTOM).size)
        assertEquals(1, EmKit.getSlots(SlotIds.COMPOSER_BOTTOM).size)

        val actions = EmKit.resolveMessageActions(sampleMsg(), emptyList())
        assertTrue(actions.any { it.id == MessageLongPressActions.REACTION && it.label == "表情回应" })
    }

    @Test
    fun dataLayerReactionToggle_updatesCountAndSelfFlag() {
        val msg = sampleMsg()
        DataLayer.upsertMessage(msg)

        DataLayer.applyLocalReactionChange("m100", "👍", add = true, selfUserId = "u1")
        val added = DataLayer.getMessageReactions("m100")
        assertEquals(1, added.size)
        assertEquals("👍", added[0].reaction)
        assertEquals(1, added[0].count)
        assertTrue(added[0].isAddedBySelf)

        DataLayer.applyLocalReactionChange("m100", "👍", add = false, selfUserId = "u1")
        val removed = DataLayer.getMessageReactions("m100")
        assertTrue(removed.isEmpty())
        assertFalse(DataLayer.findMessage("m100")?.reactions?.isNotEmpty() == true)
    }
}
