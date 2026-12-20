package io.github.easemobcommunity.emkit.plugin.thread

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageLongPressActions
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.PageIds
import io.github.easemobcommunity.emkit.catalog.SlotIds
import io.github.easemobcommunity.emkit.catalog.ThreadCreateInput
import io.github.easemobcommunity.emkit.core.EmAction
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.EmKitPlugin
import io.github.easemobcommunity.emkit.core.EmPluginApi
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.ui.compose.EmKitColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * 独立群话题插件（id = "plugin.thread"）。
 * - 群消息长按菜单激活「创建话题 / 查看话题」；
 * - SlotIds.MESSAGE_BUBBLE_BOTTOM 渲染群消息下方话题入口条；
 * - 注册 PageIds.THREAD_LIST（ThreadListScreen）与 PageIds.THREAD_CHAT（ThreadChatScreen），
 *   与群详情页「群话题」入口自动联动。
 */
class ThreadPlugin : EmKitPlugin {

    override val id: String = PLUGIN_ID
    override val version: String = "0.3.0"

    // 当前待创建话题的源群消息（非 null 时弹出创建话题命名弹窗）
    private val createDraftMessage = MutableStateFlow<Message?>(null)

    override fun install(api: EmPluginApi) {
        // 1. 消息长按菜单：群消息激活「创建话题 / 查看话题」，单聊消息隐藏该项
        api.customizeMessageActions { msg, defaults ->
            if (msg.conversationType != ConversationType.GROUP) {
                return@customizeMessageActions defaults.filterNot { it.id == MessageLongPressActions.THREAD }
            }
            val existingThread = msg.threadInfo
                ?: DataLayer.getThreadsForGroup(msg.conversationId).find { it.messageId == msg.messageId }
            val threadAction = EmAction(
                id = MessageLongPressActions.THREAD,
                label = if (existingThread != null) "查看话题" else "创建话题",
                perform = {
                    if (existingThread != null) {
                        EmKit.navigateToPage(
                            PageIds.THREAD_CHAT,
                            mapOf(
                                "threadId" to existingThread.threadId,
                                "threadName" to existingThread.threadName
                            )
                        )
                    } else {
                        createDraftMessage.value = msg
                    }
                }
            )
            val idx = defaults.indexOfFirst { it.id == MessageLongPressActions.THREAD }
            if (idx >= 0) {
                defaults.toMutableList().apply { this[idx] = threadAction }
            } else {
                defaults + threadAction
            }
        }

        // 2. 气泡下方插槽：渲染群消息话题入口条
        api.registerSlot(SlotIds.MESSAGE_BUBBLE_BOTTOM) { payload ->
            val msg = payload as? Message ?: return@registerSlot
            if (msg.conversationType != ConversationType.GROUP) return@registerSlot
            val threadsMap by DataLayer.threads.collectAsState()
            val thread = msg.threadInfo
                ?: threadsMap[msg.conversationId].orEmpty().find { it.messageId == msg.messageId }
                ?: return@registerSlot

            Surface(
                color = EmKitColors.BrandSoft,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.6.dp, EmKitColors.BrandAccentSoft),
                modifier = Modifier
                    .padding(top = 4.dp)
                    .widthIn(max = 250.dp)
                    .clickable {
                        EmKit.navigateToPage(
                            PageIds.THREAD_CHAT,
                            mapOf(
                                "threadId" to thread.threadId,
                                "threadName" to thread.threadName
                            )
                        )
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "# ${thread.threadName.ifBlank { "话题" }}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EmKitColors.Brand,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${thread.messageCount} 条回复 >",
                        fontSize = 11.sp,
                        color = EmKitColors.Muted
                    )
                }
            }
        }

        // 3. 在输入框下方插槽挂载创建话题命名弹窗
        api.registerSlot(SlotIds.COMPOSER_BOTTOM) { _ ->
            val draftMsg by createDraftMessage.collectAsState()
            val scope = rememberCoroutineScope()

            draftMsg?.let { sourceMsg ->
                var nameDraft by remember(sourceMsg.messageId) {
                    mutableStateOf(sourceMsg.text?.take(20)?.ifBlank { "新话题" } ?: "新话题")
                }
                AlertDialog(
                    onDismissRequest = { createDraftMessage.value = null },
                    containerColor = EmKitColors.Surface,
                    title = { Text("创建群话题", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
                    text = {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            label = { Text("话题名称") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    confirmButton = {
                        TextButton(
                            enabled = nameDraft.trim().isNotEmpty(),
                            onClick = {
                                val threadName = nameDraft.trim()
                                createDraftMessage.value = null
                                scope.launch {
                                    runCatching {
                                        EmKit.run(
                                            Ops.threadCreate,
                                            ThreadCreateInput(
                                                groupId = sourceMsg.conversationId,
                                                messageId = sourceMsg.messageId,
                                                name = threadName
                                            )
                                        )
                                    }.onSuccess { out ->
                                        EmKit.navigateToPage(
                                            PageIds.THREAD_CHAT,
                                            mapOf(
                                                "threadId" to out.thread.threadId,
                                                "threadName" to out.thread.threadName
                                            )
                                        )
                                    }.onFailure { err ->
                                        EmKit.emitEvent(
                                            EventNames.FEEDBACK,
                                            FeedbackPayload("error", "创建话题失败：${err.message}")
                                        )
                                    }
                                }
                            }
                        ) {
                            Text("创建", color = EmKitColors.Brand, fontWeight = FontWeight.SemiBold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { createDraftMessage.value = null }) {
                            Text("取消", color = EmKitColors.Muted)
                        }
                    }
                )
            }
        }

        // 4. 注册群话题列表页（PageIds.THREAD_LIST）
        api.registerPage(PageIds.THREAD_LIST) { args, onBack, onNavigate ->
            val groupId = args["groupId"] as? String ?: ""
            val groupName = args["groupName"] as? String ?: ""
            ThreadListScreen(
                groupId = groupId,
                groupName = groupName,
                onBack = onBack,
                onThreadClick = { thread ->
                    onNavigate(
                        PageIds.THREAD_CHAT,
                        mapOf(
                            "threadId" to thread.threadId,
                            "threadName" to thread.threadName
                        )
                    )
                }
            )
        }

        // 5. 注册群话题聊天页（PageIds.THREAD_CHAT）
        api.registerPage(PageIds.THREAD_CHAT) { args, onBack, _ ->
            val threadId = args["threadId"] as? String ?: ""
            val threadName = args["threadName"] as? String ?: ""
            ThreadChatScreen(
                threadId = threadId,
                initialName = threadName,
                onBack = onBack
            )
        }
    }

    override fun onLogout() {
        createDraftMessage.value = null
    }

    companion object {
        /** 群话题插件唯一标识 */
        const val PLUGIN_ID = "plugin.thread"
    }
}
