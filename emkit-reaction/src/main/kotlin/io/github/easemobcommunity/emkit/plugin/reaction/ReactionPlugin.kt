package io.github.easemobcommunity.emkit.plugin.reaction

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageLongPressActions
import io.github.easemobcommunity.emkit.catalog.MessageReactionAddInput
import io.github.easemobcommunity.emkit.catalog.MessageReactionDetailInput
import io.github.easemobcommunity.emkit.catalog.MessageReactionRemoveInput
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.ReactionItem
import io.github.easemobcommunity.emkit.catalog.SlotIds
import io.github.easemobcommunity.emkit.core.EmAction
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.EmKitPlugin
import io.github.easemobcommunity.emkit.core.EmPluginApi
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.ui.compose.EmKitColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** 回应成员详情弹窗请求参数 */
private data class ReactionDetailRequest(
    val messageId: String,
    val reaction: String,
    val fallbackUsers: List<String>
)

/**
 * 独立表情回应插件（id = "plugin.reaction"）。
 * - 消息长按菜单激活「表情回应」，弹出快捷表情栏一键切换回应；
 * - SlotIds.MESSAGE_BUBBLE_BOTTOM 渲染回应胶囊（计数 / 己方高亮 / 单击切换 / 长按查看成员详情）；
 * - 支持宿主通过构造函数自定义快捷表情集合。
 */
class ReactionPlugin(
    private val quickEmojis: List<String> = DEFAULT_QUICK_EMOJIS
) : EmKitPlugin {

    override val id: String = PLUGIN_ID
    override val version: String = "0.3.0"

    // 插件内部弹窗状态（通过 SlotIds.COMPOSER_BOTTOM 挂载渲染，登出时清空）
    private val pickerTargetMessage = MutableStateFlow<Message?>(null)
    private val detailRequest = MutableStateFlow<ReactionDetailRequest?>(null)
    private val pluginScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
    override fun install(api: EmPluginApi) {
        // 1. 消息长按菜单：激活「表情回应」快捷入口
        api.customizeMessageActions { msg, defaults ->
            val reactionAction = EmAction(
                id = MessageLongPressActions.REACTION,
                label = "表情回应",
                perform = { pickerTargetMessage.value = msg }
            )
            val idx = defaults.indexOfFirst { it.id == MessageLongPressActions.REACTION }
            if (idx >= 0) {
                defaults.toMutableList().apply { this[idx] = reactionAction }
            } else {
                defaults + reactionAction
            }
        }

        // 2. 气泡下方插槽：渲染表情回应胶囊（支持计数、己方高亮、单击切换、长按查看详情）
        api.registerSlot(SlotIds.MESSAGE_BUBBLE_BOTTOM) { payload ->
            val msg = payload as? Message ?: return@registerSlot
            val reactionsMap by DataLayer.reactions.collectAsState()
            val items = reactionsMap[msg.messageId] ?: msg.reactions.orEmpty()
            if (items.isEmpty()) return@registerSlot

            FlowRow(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items.forEach { item ->
                    val bgColor = if (item.isAddedBySelf) EmKitColors.BrandSoft else EmKitColors.Surface
                    val borderColor = if (item.isAddedBySelf) EmKitColors.Brand else EmKitColors.Line
                    val countColor = if (item.isAddedBySelf) EmKitColors.Brand else EmKitColors.Muted

                    Surface(
                        color = bgColor,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, borderColor),
                        modifier = Modifier.combinedClickable(
                            onClick = { toggleReaction(msg.messageId, item) },
                            onLongClick = {
                                detailRequest.value = ReactionDetailRequest(
                                    messageId = msg.messageId,
                                    reaction = item.reaction,
                                    fallbackUsers = item.userList
                                )
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = item.reaction, fontSize = 13.sp)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = item.count.toString(),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = countColor
                            )
                        }
                    }
                }
            }
        }

        // 3. 在输入框下方插槽挂载快捷表情栏弹窗与回应成员详情弹窗
        api.registerSlot(SlotIds.COMPOSER_BOTTOM) { _ ->
            val target by pickerTargetMessage.collectAsState()
            val detail by detailRequest.collectAsState()
            val reactionsMap by DataLayer.reactions.collectAsState()
            val users by DataLayer.users.collectAsState()
            val scope = rememberCoroutineScope()

            // 快捷表情选择栏弹窗
            target?.let { msg ->
                val currentReactions = reactionsMap[msg.messageId] ?: msg.reactions.orEmpty()
                AlertDialog(
                    onDismissRequest = { pickerTargetMessage.value = null },
                    containerColor = EmKitColors.Surface,
                    title = { Text("快捷表情回应", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            quickEmojis.forEach { emoji ->
                                val existing = currentReactions.find { it.reaction == emoji }
                                val added = existing?.isAddedBySelf == true
                                Surface(
                                    color = if (added) EmKitColors.BrandSoft else EmKitColors.Background,
                                    shape = RoundedCornerShape(10.dp),
                                    border = if (added) BorderStroke(1.dp, EmKitColors.Brand) else null,
                                    modifier = Modifier.clickable {
                                        pickerTargetMessage.value = null
                                        toggleReactionByEmoji(msg.messageId, emoji, added)
                                    }
                                ) {
                                    Text(
                                        text = emoji,
                                        fontSize = 22.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { pickerTargetMessage.value = null }) {
                            Text("关闭", color = EmKitColors.Muted)
                        }
                    }
                )
            }

            // 回应成员详情弹窗
            detail?.let { req ->
                var memberIds by remember(req) { mutableStateOf(req.fallbackUsers) }
                var loading by remember(req) { mutableStateOf(false) }

                LaunchedEffect(req) {
                    if (EmKit.hasOp(Ops.messageReactionDetail)) {
                        loading = true
                        runCatching {
                            EmKit.run(
                                Ops.messageReactionDetail,
                                MessageReactionDetailInput(
                                    messageId = req.messageId,
                                    reaction = req.reaction,
                                    cursor = null,
                                    limit = 30
                                )
                            )
                        }.onSuccess { out ->
                            if (out.userIds.isNotEmpty()) {
                                memberIds = out.userIds
                            }
                        }
                        loading = false
                    }
                }

                AlertDialog(
                    onDismissRequest = { detailRequest.value = null },
                    containerColor = EmKitColors.Surface,
                    title = {
                        Text(
                            text = "${req.reaction} 回应成员 (${memberIds.size})",
                            color = EmKitColors.Ink,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (loading && memberIds.isEmpty()) {
                                Text("加载中...", fontSize = 13.sp, color = EmKitColors.Muted)
                            } else if (memberIds.isEmpty()) {
                                Text("暂无成员记录", fontSize = 13.sp, color = EmKitColors.Muted)
                            } else {
                                memberIds.forEach { uid ->
                                    val nick = users[uid]?.nickname ?: uid
                                    Text(
                                        text = if (nick != uid) "$nick ($uid)" else uid,
                                        fontSize = 14.sp,
                                        color = EmKitColors.Ink
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            scope.launch { detailRequest.value = null }
                        }) {
                            Text("知道了", color = EmKitColors.Brand, fontWeight = FontWeight.SemiBold)
                        }
                    }
                )
            }
        }
    }

    /** 切换指定回应胶囊的状态（已回应则移除，未回应则添加） */
    fun toggleReaction(messageId: String, item: ReactionItem) {
        toggleReactionByEmoji(messageId, item.reaction, item.isAddedBySelf)
    }

    /** 按表情字符串添加或移除回应 */
    fun toggleReactionByEmoji(messageId: String, emoji: String, currentlyAdded: Boolean) {
        pluginScope.launch {
            runCatching {
                if (currentlyAdded) {
                    EmKit.run(Ops.messageReactionRemove, MessageReactionRemoveInput(messageId, emoji))
                } else {
                    EmKit.run(Ops.messageReactionAdd, MessageReactionAddInput(messageId, emoji))
                }
            }.onFailure { err ->
                EmKit.emitEvent(
                    EventNames.FEEDBACK,
                    FeedbackPayload("error", "表情回应操作失败：${err.message}")
                )
            }
        }
    }

    override fun onLogout() {
        pickerTargetMessage.value = null
        detailRequest.value = null
    }

    companion object {
        /** 表情回应插件唯一标识 */
        const val PLUGIN_ID = "plugin.reaction"

        /** 默认快捷表情列表 */
        val DEFAULT_QUICK_EMOJIS = listOf("👍", "❤️", "😂", "😮", "😢", "🙏")
    }
}
