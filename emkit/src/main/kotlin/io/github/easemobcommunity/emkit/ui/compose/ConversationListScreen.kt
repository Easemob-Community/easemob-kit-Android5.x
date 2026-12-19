package io.github.easemobcommunity.emkit.ui.compose

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.ActionListIds
import io.github.easemobcommunity.emkit.catalog.Conversation
import io.github.easemobcommunity.emkit.catalog.ConversationClearMessagesInput
import io.github.easemobcommunity.emkit.catalog.ConversationDeleteInput
import io.github.easemobcommunity.emkit.catalog.ConversationLoadListInput
import io.github.easemobcommunity.emkit.catalog.ConversationLongPressActions
import io.github.easemobcommunity.emkit.catalog.ConversationMarkReadInput
import io.github.easemobcommunity.emkit.catalog.ConversationSetMutedInput
import io.github.easemobcommunity.emkit.catalog.ConversationSetPinnedInput
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.SlotIds
import io.github.easemobcommunity.emkit.core.EmAction
import io.github.easemobcommunity.emkit.core.EmActionStyle
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import kotlinx.coroutines.launch

/**
 * 会话列表核心 Compose 页面。
 * 支持置顶优先排序、未读角标、免打扰标识、长按菜单操作以及发起单聊入口。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ConversationListScreen(
    onConversationClick: (Conversation) -> Unit,
    onCreateGroupClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val conversations by DataLayer.conversations.collectAsState()
    val users by DataLayer.users.collectAsState()
    val scope = rememberCoroutineScope()

    // 长按选中的会话（用于展示操作菜单）
    var menuTarget by remember { mutableStateOf<Conversation?>(null) }
    // 发起新单聊弹窗状态
    var showNewChatDialog by remember { mutableStateOf(false) }
    var newChatUserId by remember { mutableStateOf("") }

    // 首次进入自动加载本地会话列表
    LaunchedEffect(Unit) {
        if (EmKit.hasOp(Ops.conversationLoadList)) {
            runCatching { EmKit.run(Ops.conversationLoadList, ConversationLoadListInput()) }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("消息") },
                actions = {
                    TextButton(onClick = { showNewChatDialog = true }) {
                        Text("发消息")
                    }
                    TextButton(onClick = onCreateGroupClick) {
                        Text("建群")
                    }
                }
            )
        }
    ) { padding ->
        if (conversations.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("暂无会话", color = MaterialTheme.colorScheme.secondary)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(
                    items = conversations,
                    key = { "${it.type.value}:${it.conversationId}" }
                ) { conv ->
                    val displayName = conv.name
                        ?: users[conv.conversationId]?.nickname
                        ?: conv.conversationId

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (conv.isPinned) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                else Color.Transparent
                            )
                            .combinedClickable(
                                onClick = { onConversationClick(conv) },
                                onLongClick = { menuTarget = conv }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EmAvatar(label = displayName)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = buildString {
                                        if (conv.type == ConversationType.GROUP) append("[群] ")
                                        append(displayName)
                                        if (conv.isPinned) append(" · 置顶")
                                        if (conv.isMuted) append(" · 免打扰")
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = formatEpochSeconds(conv.lastMessageAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = conv.lastMessage?.toPreviewSummary() ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (conv.unreadCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.error)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (conv.unreadCount > 99) "99+" else conv.unreadCount.toString(),
                                            color = Color.White,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                        // 预留会话列表项右侧插槽
                        EmKit.getSlot(SlotIds.CONVERSATION_ITEM_TRAILING)?.invoke(conv)
                    }
                    HorizontalDivider(thickness = 0.5.dp)
                }
            }
        }
    }

    // 会话长按操作菜单弹窗
    menuTarget?.let { conv ->
        val defaultActions = listOf(
            EmAction(
                id = ConversationLongPressActions.PIN,
                label = if (conv.isPinned) "取消置顶" else "置顶会话",
                perform = {
                    scope.launch {
                        runCatching {
                            EmKit.run(
                                Ops.conversationSetPinned,
                                ConversationSetPinnedInput(conv.conversationId, conv.type, !conv.isPinned)
                            )
                        }
                    }
                }
            ),
            EmAction(
                id = ConversationLongPressActions.MUTE,
                label = if (conv.isMuted) "取消免打扰" else "消息免打扰",
                perform = {
                    scope.launch {
                        runCatching {
                            EmKit.run(
                                Ops.conversationSetMuted,
                                ConversationSetMutedInput(conv.conversationId, conv.type, !conv.isMuted)
                            )
                        }
                    }
                }
            ),
            EmAction(
                id = ConversationLongPressActions.MARK_READ,
                label = "标为已读",
                perform = {
                    scope.launch {
                        runCatching {
                            EmKit.run(
                                Ops.conversationMarkRead,
                                ConversationMarkReadInput(conv.conversationId, conv.type)
                            )
                        }
                    }
                }
            ),
            EmAction(
                id = ConversationLongPressActions.CLEAR_MESSAGES,
                label = "清空聊天记录",
                style = EmActionStyle.DESTRUCTIVE,
                perform = {
                    scope.launch {
                        runCatching {
                            EmKit.run(
                                Ops.conversationClearMessages,
                                ConversationClearMessagesInput(conv.conversationId, conv.type)
                            )
                        }
                    }
                }
            ),
            EmAction(
                id = ConversationLongPressActions.DELETE,
                label = "删除会话",
                style = EmActionStyle.DESTRUCTIVE,
                perform = {
                    scope.launch {
                        runCatching {
                            EmKit.run(
                                Ops.conversationDelete,
                                ConversationDeleteInput(conv.conversationId, conv.type, deleteMessages = true)
                            )
                        }
                    }
                }
            )
        )
        val actions = EmKit.resolveActions(ActionListIds.CONVERSATION_LONG_PRESS, defaultActions)
        AlertDialog(
            onDismissRequest = { menuTarget = null },
            title = { Text(conv.name ?: conv.conversationId) },
            text = {
                Column {
                    actions.forEach { action ->
                        TextButton(
                            onClick = {
                                menuTarget = null
                                action.perform()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = action.label,
                                color = if (action.style == EmActionStyle.DESTRUCTIVE) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { menuTarget = null }) { Text("取消") }
            }
        )
    }

    // 发起新单聊弹窗
    if (showNewChatDialog) {
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            title = { Text("发起单聊") },
            text = {
                OutlinedTextField(
                    value = newChatUserId,
                    onValueChange = { newChatUserId = it },
                    label = { Text("对方用户 ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val uid = newChatUserId.trim()
                        if (uid.isNotEmpty()) {
                            showNewChatDialog = false
                            newChatUserId = ""
                            onConversationClick(
                                Conversation(
                                    conversationId = uid,
                                    type = ConversationType.SINGLE,
                                    unreadCount = 0,
                                    lastMessage = null,
                                    lastMessageAt = 0,
                                    isPinned = false,
                                    isMuted = false
                                )
                            )
                        }
                    }
                ) { Text("开始聊天") }
            },
            dismissButton = {
                TextButton(onClick = { showNewChatDialog = false }) { Text("取消") }
            }
        )
    }
}
