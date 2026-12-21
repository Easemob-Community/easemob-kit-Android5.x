package io.github.easemobcommunity.emkit.plugin.thread

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.ChatThreadInfo
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageDirection
import io.github.easemobcommunity.emkit.catalog.MessageLoadHistoryInput
import io.github.easemobcommunity.emkit.catalog.MessageSendInput
import io.github.easemobcommunity.emkit.catalog.MessageStatus
import io.github.easemobcommunity.emkit.catalog.MessageType
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.ThreadDestroyInput
import io.github.easemobcommunity.emkit.catalog.ThreadFetchDetailInput
import io.github.easemobcommunity.emkit.catalog.ThreadLeaveInput
import io.github.easemobcommunity.emkit.catalog.ThreadLoadListInput
import io.github.easemobcommunity.emkit.catalog.ThreadUpdateNameInput
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import io.github.easemobcommunity.emkit.sdk.nowEpochSeconds
import io.github.easemobcommunity.emkit.ui.compose.EmAvatar
import io.github.easemobcommunity.emkit.ui.compose.EmKitColors
import io.github.easemobcommunity.emkit.ui.compose.formatEpochSeconds
import io.github.easemobcommunity.emkit.ui.compose.toPreviewSummary
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * 群话题列表页（PageIds.THREAD_LIST）。
 * 自动调用 Ops.threadLoadList 拉取指定群组的子区话题列表，点击条目进入 ThreadChatScreen。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadListScreen(
    groupId: String,
    groupName: String = "",
    onBack: () -> Unit = {},
    onThreadClick: (ChatThreadInfo) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val threadsMap by DataLayer.threads.collectAsState()
    val threadList = threadsMap[groupId].orEmpty()
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(groupId) {
        if (EmKit.hasOp(Ops.threadLoadList)) {
            loading = true
            runCatching {
                EmKit.run(Ops.threadLoadList, ThreadLoadListInput(groupId = groupId, cursor = null, limit = 20))
            }
            loading = false
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EmKitColors.Background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = if (groupName.isNotBlank()) "$groupName · 话题" else "群话题",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmKitColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = EmKitColors.Ink
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = EmKitColors.Surface)
                )
                HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)
            }
        }
    ) { padding ->
        when {
            loading && threadList.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = EmKitColors.Brand, modifier = Modifier.size(28.dp))
                }
            }
            threadList.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "暂无群话题，可在群聊中长按任意消息创建话题",
                        color = EmKitColors.Muted,
                        fontSize = 14.sp
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items = threadList, key = { it.threadId }) { thread ->
                        Surface(
                            color = EmKitColors.Surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.5.dp, EmKitColors.Line),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onThreadClick(thread) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "# ${thread.threadName.ifBlank { thread.threadId }}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmKitColors.Ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = formatEpochSeconds(thread.lastMessageAt ?: thread.createdAt),
                                        fontSize = 11.sp,
                                        color = EmKitColors.Muted
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = thread.lastMessagePreview?.takeIf { it.isNotBlank() }
                                        ?: "共 ${thread.messageCount} 条回复 · ${thread.memberCount} 人参与",
                                    fontSize = 13.sp,
                                    color = EmKitColors.Muted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 群话题聊天页（PageIds.THREAD_CHAT）。
 * 支持查看/发送话题内文本消息、修改话题名称、退出话题及解散话题。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadChatScreen(
    threadId: String,
    initialName: String = "",
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val threadById by DataLayer.threadById.collectAsState()
    val windows by DataLayer.messageWindows.collectAsState()
    val users by DataLayer.users.collectAsState()
    val thread = threadById[threadId]
    val key = DataLayer.conversationKey(ConversationType.GROUP, threadId)
    val messages = windows[key].orEmpty()
    val scope = rememberCoroutineScope()

    var inputText by remember { mutableStateOf("") }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember(thread?.threadName) { mutableStateOf(thread?.threadName ?: initialName) }

    // 进入话题时拉取话题详情与历史消息
    LaunchedEffect(threadId) {
        if (EmKit.hasOp(Ops.threadFetchDetail)) {
            runCatching { EmKit.run(Ops.threadFetchDetail, ThreadFetchDetailInput(threadId)) }
        }
        if (EmKit.hasOp(Ops.messageLoadHistory)) {
            runCatching {
                EmKit.run(Ops.messageLoadHistory, MessageLoadHistoryInput(threadId, ConversationType.GROUP, limit = 30))
            }
        }
    }

    val displayName = thread?.threadName?.takeIf { it.isNotBlank() } ?: initialName.ifBlank { "群话题" }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .navigationBarsPadding(),
        containerColor = EmKitColors.Background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "# $displayName",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EmKitColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (thread != null) {
                                Text(
                                    text = "${thread.memberCount} 人参与 · ${thread.messageCount} 条消息",
                                    fontSize = 11.sp,
                                    color = EmKitColors.Muted
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = EmKitColors.Ink
                            )
                        }
                    },
                    actions = {
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "话题管理",
                                    tint = EmKitColors.Ink
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                containerColor = EmKitColors.Surface
                            ) {
                                DropdownMenuItem(
                                    text = { Text("修改话题名称", color = EmKitColors.Ink) },
                                    onClick = {
                                        showMoreMenu = false
                                        renameDraft = displayName
                                        showRenameDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("退出话题", color = EmKitColors.Ink) },
                                    onClick = {
                                        showMoreMenu = false
                                        scope.launch {
                                            runCatching { EmKit.run(Ops.threadLeave, ThreadLeaveInput(threadId)) }
                                                .onSuccess { onBack() }
                                                .onFailure { err ->
                                                    EmKit.emitEvent(
                                                        EventNames.FEEDBACK,
                                                        FeedbackPayload("error", "退出话题失败：${err.message}")
                                                    )
                                                }
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("解散话题", color = EmKitColors.Badge) },
                                    onClick = {
                                        showMoreMenu = false
                                        scope.launch {
                                            runCatching { EmKit.run(Ops.threadDestroy, ThreadDestroyInput(threadId)) }
                                                .onSuccess { onBack() }
                                                .onFailure { err ->
                                                    EmKit.emitEvent(
                                                        EventNames.FEEDBACK,
                                                        FeedbackPayload("error", "解散话题失败：${err.message}")
                                                    )
                                                }
                                        }
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = EmKitColors.Surface)
                )
                HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = messages, key = { it.messageId }) { msg ->
                    val isSelf = msg.direction == MessageDirection.SEND
                    val senderUser = users[msg.from]
                    val senderName = senderUser?.nickname?.takeIf { it.isNotBlank() } ?: msg.from
                    val senderAvatarUrl = senderUser?.avatarUrl
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isSelf) Arrangement.End else Arrangement.Start,
                        verticalAlignment = Alignment.Top
                    ) {
                        if (!isSelf) {
                            EmAvatar(label = senderName, size = 34.dp, avatarUrl = senderAvatarUrl)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Column(horizontalAlignment = if (isSelf) Alignment.End else Alignment.Start) {
                            if (!isSelf) {
                                Text(text = senderName, fontSize = 11.sp, color = EmKitColors.Muted)
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                            Surface(
                                color = if (isSelf) EmKitColors.Brand else EmKitColors.Surface,
                                shape = RoundedCornerShape(12.dp),
                                border = if (isSelf) null else BorderStroke(0.5.dp, EmKitColors.Line)
                            ) {
                                Text(
                                    text = msg.toPreviewSummary(),
                                    color = if (isSelf) Color.White else EmKitColors.Ink,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                        if (isSelf) {
                            Spacer(modifier = Modifier.width(8.dp))
                            EmAvatar(label = senderName.ifEmpty { "我" }, size = 34.dp, avatarUrl = senderAvatarUrl)
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)

            // 话题底部消息输入栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmKitColors.Surface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("在话题中回复...", fontSize = 14.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    enabled = inputText.isNotBlank(),
                    onClick = {
                        val content = inputText.trim()
                        if (content.isEmpty()) return@Button
                        inputText = ""
                        val localId = UUID.randomUUID().toString()
                        val now = nowEpochSeconds()
                        val msg = Message(
                            messageId = localId,
                            localId = localId,
                            conversationId = threadId,
                            conversationType = ConversationType.GROUP,
                            from = EmKitSdk.currentUserId(),
                            to = threadId,
                            type = MessageType.TEXT,
                            text = content,
                            timestamp = now,
                            localTimestamp = now,
                            status = MessageStatus.SENDING,
                            direction = MessageDirection.SEND,
                            ext = mapOf("em_is_thread" to "true")
                        )
                        scope.launch {
                            runCatching { EmKit.run(Ops.messageSend, MessageSendInput(msg)) }
                                .onFailure { err ->
                                    EmKit.emitEvent(
                                        EventNames.FEEDBACK,
                                        FeedbackPayload("error", "话题消息发送失败：${err.message}")
                                    )
                                }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmKitColors.Brand,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier.height(42.dp)
                ) {
                    Text("发送", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    // 修改话题名称弹窗
    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = EmKitColors.Surface,
            title = { Text("修改话题名称", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text("话题名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameDraft.trim().isNotEmpty(),
                    onClick = {
                        val nextName = renameDraft.trim()
                        showRenameDialog = false
                        scope.launch {
                            runCatching {
                                EmKit.run(Ops.threadUpdateName, ThreadUpdateNameInput(threadId, nextName))
                            }.onFailure { err ->
                                EmKit.emitEvent(
                                    EventNames.FEEDBACK,
                                    FeedbackPayload("error", "修改失败：${err.message}")
                                )
                            }
                        }
                    }
                ) {
                    Text("保存", color = EmKitColors.Brand, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("取消", color = EmKitColors.Muted)
                }
            }
        )
    }
}
