package io.github.easemobcommunity.emkit.plugin.translate

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageLongPressActions
import io.github.easemobcommunity.emkit.catalog.MessageTranslateInput
import io.github.easemobcommunity.emkit.catalog.MessageType
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.SlotIds
import io.github.easemobcommunity.emkit.catalog.TranslationResult
import io.github.easemobcommunity.emkit.core.EmAction
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.EmKitPlugin
import io.github.easemobcommunity.emkit.core.EmPluginApi
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.ui.compose.EmKitColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 独立消息翻译插件（id = "plugin.translate"）。
 * - 默认通过 Ops.messageTranslate 调用环信翻译服务，未开通时优雅发出提示事件；
 * - 支持宿主通过 [translateProvider] 自定义接管翻译（如先走环信 SDK，未开通时回退第三方或示例译文）；
 * - 文本消息长按菜单激活「翻译 / 收起译文」；
 * - SlotIds.MESSAGE_BUBBLE_BOTTOM 渲染气泡下方译文卡片（含收起按钮）。
 */
class TranslatePlugin(
    private val targetLanguages: List<String> = listOf("zh-Hans"),
    private val translateProvider: (suspend (message: Message, targetLanguages: List<String>) -> TranslationResult)? = null
) : EmKitPlugin {

    override val id: String = PLUGIN_ID
    override val version: String = "0.3.2"

    private val pluginScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun install(api: EmPluginApi) {
        // 1. 消息长按菜单：仅文本消息展示「翻译 / 收起译文」
        api.customizeMessageActions { msg, defaults ->
            if (msg.type != MessageType.TEXT) {
                return@customizeMessageActions defaults.filterNot { it.id == MessageLongPressActions.TRANSLATE }
            }
            val existing = DataLayer.getTranslation(msg.messageId) ?: msg.translation
            val translateAction = EmAction(
                id = MessageLongPressActions.TRANSLATE,
                label = if (existing != null) "收起译文" else "翻译",
                perform = {
                    if (existing != null) {
                        DataLayer.clearTranslation(msg.messageId)
                    } else {
                        translateMessage(msg)
                    }
                }
            )
            val idx = defaults.indexOfFirst { it.id == MessageLongPressActions.TRANSLATE }
            if (idx >= 0) {
                defaults.toMutableList().apply { this[idx] = translateAction }
            } else {
                defaults + translateAction
            }
        }

        // 2. 气泡下方插槽：展示译文卡片（含语言标识与「收起」按钮）
        api.registerSlot(SlotIds.MESSAGE_BUBBLE_BOTTOM) { payload ->
            val msg = payload as? Message ?: return@registerSlot
            val translationsMap by DataLayer.translations.collectAsState()
            val result = translationsMap[msg.messageId] ?: msg.translation ?: return@registerSlot

            Surface(
                color = EmKitColors.Surface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.6.dp, EmKitColors.Line),
                modifier = Modifier
                    .padding(top = 4.dp)
                    .widthIn(max = 260.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "译文 (${result.languageCode.ifBlank { targetLanguages.firstOrNull() ?: "zh-Hans" }})",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = EmKitColors.Brand
                        )
                        Text(
                            text = "收起",
                            fontSize = 10.5.sp,
                            color = EmKitColors.Muted,
                            modifier = Modifier.clickable {
                                DataLayer.clearTranslation(msg.messageId)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = result.translatedText,
                        fontSize = 13.sp,
                        color = EmKitColors.Ink,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }

    /** 触发指定文本消息翻译（支持自定义 provider 接管或默认走 Ops.messageTranslate） */
    fun translateMessage(message: Message) {
        pluginScope.launch {
            runCatching {
                val custom = translateProvider
                val result = if (custom != null) {
                    custom(message, targetLanguages)
                } else {
                    EmKit.run(
                        Ops.messageTranslate,
                        MessageTranslateInput(message.messageId, targetLanguages)
                    ).result
                }
                DataLayer.setTranslation(result)
            }.onFailure { err ->
                EmKit.emitEvent(
                    EventNames.FEEDBACK,
                    FeedbackPayload("info", "翻译服务暂不可用（请确认已开通翻译服务）：${err.message}")
                )
            }
        }
    }

    companion object {
        /** 消息翻译插件唯一标识 */
        const val PLUGIN_ID = "plugin.translate"
    }
}
