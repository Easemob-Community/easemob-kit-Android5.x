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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import kotlinx.coroutines.launch

/**
 * 会话列表核心 Compose 页面（对齐设计稿视觉规范）。
 * 支持顶部搜索过滤、置顶浅绿底、圆角彩色头像、未读红点、长按菜单以及删除/清空二次确认弹窗。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ConversationListScreen(
    onConversationClick: (Conversation) -> Unit,
    onCreateGroupClick: () -> Unit = {},
    onAddContactClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val conversations by DataLayer.conversations.collectAsState()
    val users by DataLayer.users.collectAsState()
    val scope = rememberCoroutineScope()

    // 搜索关键词
    var searchQuery by remember { mutableStateOf("") }
    // 顶部「+」快捷菜单状态
    var showPlusMenu by remember { mutableStateOf(false) }
    // 长按选中的会话（用于展示操作菜单）
    var menuTarget by remember { mutableStateOf<Conversation?>(null) }
    // 待二次确认删除的会话
    var confirmDeleteTarget by remember { mutableStateOf<Conversation?>(null) }
    // 待二次确认清空记录的会话
    var confirmClearTarget by remember { mutableStateOf<Conversation?>(null) }
    // 发起新单聊弹窗状态
    var showNewChatDialog by remember { mutableStateOf(false) }
    var newChatUserId by remember { mutableStateOf("") }

    // 首次进入自动加载本地会话列表
    LaunchedEffect(Unit) {
        if (EmKit.hasOp(Ops.conversationLoadList)) {
            runCatching { EmKit.run(Ops.conversationLoadList, ConversationLoadListInput()) }
        }
    }

    // 会话列表变化时，批量补齐缺失的单聊对端用户资料（昵称与真实头像）
    LaunchedEffect(conversations) {
        val singleUserIds = conversations
            .filter { it.type == ConversationType.SINGLE }
            .map { it.conversationId }
        if (singleUserIds.isNotEmpty()) {
            runCatching { EmKitSdk.fetchUsers(singleUserIds) }
        }
    }

    // 按关键词过滤会话列表
    val filteredConversations = remember(conversations, users, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            conversations
        } else {
            conversations.filter { conv ->
                val userNick = if (conv.type == ConversationType.SINGLE) {
                    users[conv.conversationId]?.nickname?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
                val displayName = (userNick ?: conv.name ?: conv.conversationId).lowercase()
                val preview = conv.lastMessage?.toPreviewSummary().orEmpty().lowercase()
                displayName.contains(q) || conv.conversationId.lowercase().contains(q) || preview.contains(q)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EmKitColors.Background,
        topBar = {
            Column(modifier = Modifier.background(EmKitColors.Surface)) {
                TopAppBar(
                    title = {
                        Text(
                            text = "消息",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmKitColors.Ink
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = EmKitColors.Surface,
                        titleContentColor = EmKitColors.Ink
                    ),
                    actions = {
                        Box {
                            IconButton(onClick = { showPlusMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "更多操作",
                                    tint = EmKitColors.Ink,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showPlusMenu,
                                onDismissRequest = { showPlusMenu = false },
                                containerColor = EmKitColors.Surface
                            ) {
                                DropdownMenuItem(
                                    text = { Text("发起单聊", color = EmKitColors.Ink) },
                                    onClick = {
                                        showPlusMenu = false
                                        showNewChatDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("发起群聊", color = EmKitColors.Ink) },
                                    onClick = {
                                        showPlusMenu = false
                                        onCreateGroupClick()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("添加好友", color = EmKitColors.Ink) },
                                    onClick = {
                                        showPlusMenu = false
                                        onAddContactClick()
                                    }
                                )
                            }
                        }
                    }
                )
                // 顶部搜索框
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    EmSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "搜索会话、联系人或消息"
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)
            }
        }
    ) { padding ->
        if (filteredConversations.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (searchQuery.isBlank()) "暂无会话" else "未找到匹配的会话",
                    color = EmKitColors.Muted,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(
                    items = filteredConversations,
                    key = { "${it.type.value}:${it.conversationId}" }
                ) { conv ->
                    val peerUser = if (conv.type == ConversationType.SINGLE) users[conv.conversationId] else null
                    val displayName = peerUser?.nickname?.takeIf { it.isNotBlank() }
                        ?: conv.name
                        ?: conv.conversationId
                    val avatarUrl = peerUser?.avatarUrl ?: conv.avatarUrl

                    // 置顶会话使用浅灰绿底色，普通会话使用纯白底色
                    val rowBg = if (conv.isPinned) EmKitColors.BrandSoft else EmKitColors.Surface

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .combinedClickable(
                                onClick = { onConversationClick(conv) },
                                onLongClick = { menuTarget = conv }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 头像 + 右上角未读红点
                        Box {
                            EmAvatar(label = displayName, size = 46.dp, avatarUrl = avatarUrl)
                            if (conv.unreadCount > 0) {
                                EmUnreadBadge(
                                    count = conv.unreadCount,
                                    modifier = Modifier.align(Alignment.TopEnd)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (conv.type == ConversationType.GROUP) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(EmKitColors.BrandAccentSoft)
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "群",
                                                color = EmKitColors.Brand,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = displayName,
                                        color = EmKitColors.Ink,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (conv.isPinned) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "置顶",
                                            color = EmKitColors.Brand,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = formatEpochSeconds(conv.lastMessageAt),
                                    fontSize = 11.sp,
                                    color = EmKitColors.Muted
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
                                    fontSize = 13.sp,
                                    color = EmKitColors.Muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (conv.isMuted) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "免打扰",
                                        fontSize = 10.sp,
                                        color = EmKitColors.Muted
                                    )
                                }
                            }
                        }
                        // 预留会话列表项右侧插槽
                        EmKit.getSlot(SlotIds.CONVERSATION_ITEM_TRAILING)?.invoke(conv)
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = EmKitColors.Line,
                        modifier = Modifier.padding(start = 74.dp)
                    )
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
                perform = { confirmClearTarget = conv }
            ),
            EmAction(
                id = ConversationLongPressActions.DELETE,
                label = "删除会话",
                style = EmActionStyle.DESTRUCTIVE,
                perform = { confirmDeleteTarget = conv }
            )
        )
        val actions = EmKit.resolveActions(ActionListIds.CONVERSATION_LONG_PRESS, defaultActions)
        AlertDialog(
            onDismissRequest = { menuTarget = null },
            containerColor = EmKitColors.Surface,
            title = {
                Text(
                    text = conv.name ?: users[conv.conversationId]?.nickname ?: conv.conversationId,
                    color = EmKitColors.Ink,
                    fontWeight = FontWeight.SemiBold
                )
            },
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
                                    EmKitColors.Badge
                                } else {
                                    EmKitColors.Ink
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { menuTarget = null }) { Text("取消", color = EmKitColors.Muted) }
            }
        )
    }

    // 删除会话二次确认弹窗
    confirmDeleteTarget?.let { conv ->
        AlertDialog(
            onDismissRequest = { confirmDeleteTarget = null },
            containerColor = EmKitColors.Surface,
            title = { Text("删除会话", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = { Text("确认删除与「${conv.name ?: conv.conversationId}」的会话及本地消息记录吗？", color = EmKitColors.Muted) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteTarget = null
                    scope.launch {
                        runCatching {
                            EmKit.run(
                                Ops.conversationDelete,
                                ConversationDeleteInput(conv.conversationId, conv.type, deleteMessages = true)
                            )
                        }
                    }
                }) { Text("删除", color = EmKitColors.Badge, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteTarget = null }) { Text("取消", color = EmKitColors.Muted) }
            }
        )
    }

    // 清空聊天记录二次确认弹窗
    confirmClearTarget?.let { conv ->
        AlertDialog(
            onDismissRequest = { confirmClearTarget = null },
            containerColor = EmKitColors.Surface,
            title = { Text("清空聊天记录", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = { Text("确认清空与「${conv.name ?: conv.conversationId}」的全部本地消息吗？", color = EmKitColors.Muted) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearTarget = null
                    scope.launch {
                        runCatching {
                            EmKit.run(
                                Ops.conversationClearMessages,
                                ConversationClearMessagesInput(conv.conversationId, conv.type)
                            )
                        }
                    }
                }) { Text("清空", color = EmKitColors.Badge, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearTarget = null }) { Text("取消", color = EmKitColors.Muted) }
            }
        )
    }

    // 发起新单聊弹窗
    if (showNewChatDialog) {
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            containerColor = EmKitColors.Surface,
            title = { Text("发起单聊", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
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
                ) { Text("开始聊天", color = EmKitColors.Brand, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showNewChatDialog = false }) { Text("取消", color = EmKitColors.Muted) }
            }
        )
    }
}
