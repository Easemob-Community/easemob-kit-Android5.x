package io.github.easemobcommunity.emkit.plugin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.BuiltinPluginIds
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageDirection
import io.github.easemobcommunity.emkit.catalog.MessageLongPressActions
import io.github.easemobcommunity.emkit.catalog.MessagePinInput
import io.github.easemobcommunity.emkit.catalog.MessageType
import io.github.easemobcommunity.emkit.catalog.MessageTypeIds
import io.github.easemobcommunity.emkit.catalog.MessageUnpinInput
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.PageIds
import io.github.easemobcommunity.emkit.catalog.QuoteRef
import io.github.easemobcommunity.emkit.catalog.SlotIds
import io.github.easemobcommunity.emkit.core.EmAction
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.EmKitPlugin
import io.github.easemobcommunity.emkit.core.EmPluginApi
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.encodeQuoteRefJson
import io.github.easemobcommunity.emkit.ui.compose.EmKitColors
import io.github.easemobcommunity.emkit.ui.compose.toPreviewSummary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** 内置二期插件专用异步协程作用域 */
private val BuiltinPluginScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

/**
 * 工具方法：替换长按菜单中已有同 id 动作，若不存在则追加到列表末尾。
 */
internal fun replaceOrAppendAction(list: List<EmAction>, action: EmAction): List<EmAction> {
    val idx = list.indexOfFirst { it.id == action.id }
    return if (idx >= 0) {
        list.toMutableList().apply { this[idx] = action }
    } else {
        list + action
    }
}

/**
 * 1. 内置消息引用回复插件（builtin.quote）。
 * - 消息长按菜单注册「引用」动作；
 * - beforeSend 中间件自动写入 quote 与 ext["msgQuote"]；
 * - SlotIds.COMPOSER_TOP 渲染引用预览条（支持关闭）；
 * - SlotIds.MESSAGE_BUBBLE_TOP 渲染气泡顶部引用块（点击回跳定位原消息）。
 */
class BuiltinQuotePlugin : EmKitPlugin {
    override val id: String = BuiltinPluginIds.QUOTE
    override val version: String = "0.3.2"

    override fun install(api: EmPluginApi) {
        // 1. 消息长按菜单注入「引用」动作
        api.customizeMessageActions { msg, defaults ->
            val quoteAction = EmAction(
                id = MessageLongPressActions.REPLY,
                label = "引用",
                perform = {
                    DataLayer.setQuotingMessage(msg.conversationId, msg)
                }
            )
            replaceOrAppendAction(defaults, quoteAction)
        }

        // 2. beforeSend 中间件：若当前会话存在引用草稿，写入 QuoteRef 与 ext["msgQuote"]
        api.addBeforeSendMiddleware { message ->
            val quoted = DataLayer.getQuotingMessage(message.conversationId) ?: return@addBeforeSendMiddleware message
            val senderName = DataLayer.getUser(quoted.from)?.nickname ?: quoted.from
            val quoteRef = QuoteRef(
                msgId = quoted.messageId,
                msgSender = senderName,
                msgType = quoted.type,
                msgPreview = quoted.toPreviewSummary().take(80)
            )
            DataLayer.clearQuotingMessage(message.conversationId)
            message.copy(
                quote = quoteRef,
                ext = message.ext + ("msgQuote" to encodeQuoteRefJson(quoteRef))
            )
        }

        // 3. 输入框上方插槽：渲染引用预览条
        api.registerSlot(SlotIds.COMPOSER_TOP) { payload ->
            val convId = payload as? String ?: return@registerSlot
            val quotingMap by DataLayer.quotingMessages.collectAsState()
            val users by DataLayer.users.collectAsState()
            val quoted = quotingMap[convId] ?: return@registerSlot
            val senderName = users[quoted.from]?.nickname ?: quoted.from

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmKitColors.BrandSoft)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(EmKitColors.Brand)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "回复 $senderName",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EmKitColors.Brand,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = quoted.toPreviewSummary(),
                        fontSize = 12.sp,
                        color = EmKitColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "取消引用",
                    tint = EmKitColors.Muted,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { DataLayer.clearQuotingMessage(convId) }
                )
            }
        }

        // 4. 气泡上方插槽：渲染引用块，点击请求滚动定位到原消息
        api.registerSlot(SlotIds.MESSAGE_BUBBLE_TOP) { payload ->
            val msg = payload as? Message ?: return@registerSlot
            val quote = msg.quote ?: return@registerSlot
            Surface(
                color = EmKitColors.BrandSoft,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.5.dp, EmKitColors.Line),
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .widthIn(max = 250.dp)
                    .clickable {
                        DataLayer.requestScrollToMessage(msg.conversationId, quote.msgId)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(22.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(EmKitColors.Brand)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = quote.msgSender.ifBlank { "引用消息" },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmKitColors.Brand,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = quote.msgPreview.ifBlank { "[原消息]" },
                            fontSize = 11.5.sp,
                            color = EmKitColors.Muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    override fun onLogout() {
        // 登出时由 DataLayer.reset() 统一清理
    }
}

/**
 * 2. 内置消息编辑插件（builtin.edit）。
 * - 己方文本消息长按菜单激活「编辑」动作，弹出编辑弹窗调用 Ops.messageEdit；
 * - SlotIds.MESSAGE_STATUS 在已编辑消息下方展示「已编辑」角标。
 */
class BuiltinEditPlugin : EmKitPlugin {
    override val id: String = BuiltinPluginIds.EDIT
    override val version: String = "0.3.2"

    override fun install(api: EmPluginApi) {
        api.customizeMessageActions { msg, defaults ->
            // 仅己方发送的文本消息展示「编辑」操作
            if (msg.direction == MessageDirection.SEND && msg.type == MessageType.TEXT) {
                replaceOrAppendAction(
                    defaults,
                    EmAction(
                        id = MessageLongPressActions.EDIT,
                        label = "编辑",
                        perform = { DataLayer.setEditingMessage(msg) }
                    )
                )
            } else {
                defaults.filterNot { it.id == MessageLongPressActions.EDIT }
            }
        }

        // 消息状态区域插槽：展示「已编辑」标注
        api.registerSlot(SlotIds.MESSAGE_STATUS) { payload ->
            val msg = payload as? Message ?: return@registerSlot
            if (msg.isEdited == true) {
                Text(
                    text = "已编辑",
                    fontSize = 10.sp,
                    color = EmKitColors.Muted,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}

/**
 * 3. 内置消息置顶插件（builtin.pin）。
 * - 消息长按菜单激活「置顶 / 取消置顶」动作；
 * - SlotIds.CHAT_BANNER 展示会话置顶横幅，点击跳转 PinnedMessagesScreen。
 */
class BuiltinPinPlugin : EmKitPlugin {
    override val id: String = BuiltinPluginIds.PIN
    override val version: String = "0.3.2"

    override fun install(api: EmPluginApi) {
        api.customizeMessageActions { msg, defaults ->
            val pinned = DataLayer.isMessagePinned(msg.conversationId, msg.messageId) || msg.isPinned == true
            val pinAction = EmAction(
                id = MessageLongPressActions.PIN,
                label = if (pinned) "取消置顶" else "置顶",
                perform = {
                    BuiltinPluginScope.launch {
                        runCatching {
                            if (pinned) {
                                EmKit.run(Ops.messageUnpin, MessageUnpinInput(msg.messageId))
                            } else {
                                EmKit.run(Ops.messagePin, MessagePinInput(msg.messageId))
                            }
                        }.onFailure { err ->
                            EmKit.emitEvent(
                                EventNames.FEEDBACK,
                                FeedbackPayload("error", "${if (pinned) "取消置顶" else "置顶"}失败：${err.message}")
                            )
                        }
                    }
                }
            )
            replaceOrAppendAction(defaults, pinAction)
        }

        // 聊天页顶部横幅插槽：展示最新置顶消息摘要与总数，点击进入置顶消息列表页
        api.registerSlot(SlotIds.CHAT_BANNER) { payload ->
            val convId = when (payload) {
                is String -> payload
                is Pair<*, *> -> payload.first as? String
                else -> null
            } ?: return@registerSlot
            val convType = (payload as? Pair<*, *>)?.second as? ConversationType ?: ConversationType.SINGLE
            val pinnedMap by DataLayer.pinnedMessages.collectAsState()
            val users by DataLayer.users.collectAsState()
            val list = pinnedMap[convId].orEmpty()
            if (list.isEmpty()) return@registerSlot
            val latest = list.first()
            val latestMsg = DataLayer.findMessage(latest.messageId)
            val senderPrefix = latestMsg?.from?.takeIf { it.isNotBlank() }?.let { uid ->
                val nick = users[uid]?.nickname?.takeIf { it.isNotBlank() } ?: uid
                "$nick: "
            }.orEmpty()

            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmKitColors.BrandSoft)
                        .clickable {
                            EmKit.navigateToPage(
                                PageIds.PINNED_MESSAGES,
                                mapOf("conversationId" to convId, "conversationType" to convType)
                            )
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(EmKitColors.Brand)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "置顶",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = latestMsg?.let { "$senderPrefix${it.toPreviewSummary()}" } ?: "已置顶消息",
                            fontSize = 13.sp,
                            color = EmKitColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (list.size > 1) "${list.size} 条 >" else "查看 >",
                        fontSize = 12.sp,
                        color = EmKitColors.Brand,
                        fontWeight = FontWeight.Medium
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)
            }
        }
    }
}

/**
 * 4. 内置消息转发与多选插件（builtin.forward）。
 * - 消息长按菜单激活「转发」与「多选」动作；
 * - 注册 MessageTypeIds.COMBINE 合并转发卡片全局渲染器，点击打开 CombineDetailScreen。
 */
class BuiltinForwardPlugin : EmKitPlugin {
    override val id: String = BuiltinPluginIds.FORWARD
    override val version: String = "0.3.2"

    override fun install(api: EmPluginApi) {
        // 1. 消息长按菜单注入「转发」与「多选」
        api.customizeMessageActions { msg, defaults ->
            var list = replaceOrAppendAction(
                defaults,
                EmAction(
                    id = MessageLongPressActions.FORWARD,
                    label = "转发",
                    perform = {
                        EmKit.navigateToPage(
                            PageIds.FORWARD_TARGET,
                            mapOf(
                                "messageIds" to listOf(msg.messageId),
                                "isCombine" to false
                            )
                        )
                    }
                )
            )
            list = replaceOrAppendAction(
                list,
                EmAction(
                    id = MessageLongPressActions.MULTI_SELECT,
                    label = "多选",
                    perform = {
                        DataLayer.enterMultiSelect(msg.conversationId, msg.messageId)
                    }
                )
            )
            list
        }

        // 2. 全局注册合并转发消息（COMBINE）气泡卡片渲染器
        api.registerMessageRenderer(MessageTypeIds.COMBINE) { message ->
            val combine = message.combine
            val cardTitle = combine?.title?.takeIf { it.isNotBlank() } ?: "聊天记录"
            val summaryLines = combine?.summary.orEmpty()
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(3)

            Surface(
                color = EmKitColors.Surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.5.dp, EmKitColors.Line),
                modifier = Modifier
                    .width(236.dp)
                    .clickable {
                        EmKit.navigateToPage(
                            PageIds.COMBINE_DETAIL,
                            mapOf(
                                "messageId" to message.messageId,
                                "title" to cardTitle
                            )
                        )
                    }
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        text = cardTitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EmKitColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (summaryLines.isEmpty()) {
                        Text(
                            text = "点击查看聊天记录",
                            fontSize = 12.sp,
                            color = EmKitColors.Muted,
                            maxLines = 1
                        )
                    } else {
                        summaryLines.forEach { line ->
                            Text(
                                text = line,
                                fontSize = 12.sp,
                                color = EmKitColors.Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 17.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "聊天记录",
                        fontSize = 11.sp,
                        color = EmKitColors.Muted
                    )
                }
            }
        }
    }
}

/**
 * 5. 内置消息举报插件（builtin.report）。
 * - 消息长按菜单激活「举报」动作，点击打开 ReportMessageScreen 选择分类提交举报。
 */
class BuiltinReportPlugin : EmKitPlugin {
    override val id: String = BuiltinPluginIds.REPORT
    override val version: String = "0.3.2"

    override fun install(api: EmPluginApi) {
        api.customizeMessageActions { msg, defaults ->
            replaceOrAppendAction(
                defaults,
                EmAction(
                    id = MessageLongPressActions.REPORT,
                    label = "举报",
                    perform = {
                        EmKit.navigateToPage(
                            PageIds.REPORT_MESSAGE,
                            mapOf("messageId" to msg.messageId)
                        )
                    }
                )
            )
        }
    }
}
