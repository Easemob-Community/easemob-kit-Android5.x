package io.github.easemobcommunity.emkit.plugin.translate

import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageDirection
import io.github.easemobcommunity.emkit.catalog.MessageLongPressActions
import io.github.easemobcommunity.emkit.catalog.MessageStatus
import io.github.easemobcommunity.emkit.catalog.MessageType
import io.github.easemobcommunity.emkit.catalog.SlotIds
import io.github.easemobcommunity.emkit.catalog.TranslationResult
import io.github.easemobcommunity.emkit.core.EmAction
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * 独立消息翻译插件（:emkit-translate）JVM 单元测试。
 */
class TranslatePluginTest {

    @Before
    fun setUp() {
        EmKit.reset()
        DataLayer.reset()
    }

    private fun sampleMsg(type: MessageType = MessageType.TEXT) = Message(
        messageId = "tm1",
        localId = "tm1",
        conversationId = "u2",
        conversationType = ConversationType.SINGLE,
        from = "u2",
        to = "u1",
        type = type,
        text = if (type == MessageType.TEXT) "Hello Android" else null,
        timestamp = 1000,
        localTimestamp = 1000,
        status = MessageStatus.RECEIVED,
        direction = MessageDirection.RECEIVE,
        ext = emptyMap()
    )

    @Test
    fun install_showsTranslateForTextOnlyAndTogglesCollapse() {
        val plugin = TranslatePlugin(
            targetLanguages = listOf("zh-Hans"),
            translateProvider = { msg, langs ->
                TranslationResult(msg.messageId, langs.first(), "你好 Android")
            }
        )
        EmKit.installPlugins(emptyList(), listOf(plugin))

        assertTrue(EmKit.isPluginInstalled(TranslatePlugin.PLUGIN_ID))
        assertEquals(1, EmKit.getSlots(SlotIds.MESSAGE_BUBBLE_BOTTOM).size)

        // 非文本消息隐藏翻译项
        val imgActions = EmKit.resolveMessageActions(
            sampleMsg(MessageType.IMAGE),
            listOf(EmAction(MessageLongPressActions.TRANSLATE, "翻译"))
        )
        assertFalse(imgActions.any { it.id == MessageLongPressActions.TRANSLATE })

        // 文本消息未翻译时显示「翻译」
        val txtMsg = sampleMsg(MessageType.TEXT)
        DataLayer.upsertMessage(txtMsg)
        val before = EmKit.resolveMessageActions(txtMsg, emptyList())
            .find { it.id == MessageLongPressActions.TRANSLATE }
        assertEquals("翻译", before?.label)

        // 写入译文后菜单切换为「收起译文」，点击收起清除译文
        DataLayer.setTranslation(TranslationResult("tm1", "zh-Hans", "你好 Android"))
        assertEquals("你好 Android", DataLayer.findMessage("tm1")?.translation?.translatedText)
        val after = EmKit.resolveMessageActions(txtMsg, emptyList())
            .find { it.id == MessageLongPressActions.TRANSLATE }
        assertEquals("收起译文", after?.label)

        after!!.perform()
        assertNull(DataLayer.getTranslation("tm1"))
        assertNull(DataLayer.findMessage("tm1")?.translation)
    }
}
