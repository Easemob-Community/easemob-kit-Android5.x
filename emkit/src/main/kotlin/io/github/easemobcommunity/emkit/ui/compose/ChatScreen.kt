package io.github.easemobcommunity.emkit.ui.compose

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.ActionListIds
import io.github.easemobcommunity.emkit.catalog.CaptureMode
import io.github.easemobcommunity.emkit.catalog.ComposerPlusActions
import io.github.easemobcommunity.emkit.catalog.ContactPickInput
import io.github.easemobcommunity.emkit.catalog.CandidateSource
import io.github.easemobcommunity.emkit.catalog.ConversationMarkReadInput
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeatureIds
import io.github.easemobcommunity.emkit.catalog.FeatureUnavailablePayload
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.catalog.LocationViewInput
import io.github.easemobcommunity.emkit.catalog.MediaCaptureInput
import io.github.easemobcommunity.emkit.catalog.MediaPickImageInput
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageDeleteInput
import io.github.easemobcommunity.emkit.catalog.MessageDirection
import io.github.easemobcommunity.emkit.catalog.MessageLoadHistoryInput
import io.github.easemobcommunity.emkit.catalog.MessageLongPressActions
import io.github.easemobcommunity.emkit.catalog.MessageRecallInput
import io.github.easemobcommunity.emkit.catalog.MessageResendInput
import io.github.easemobcommunity.emkit.catalog.MessageSendInput
import io.github.easemobcommunity.emkit.catalog.MessageStatus
import io.github.easemobcommunity.emkit.catalog.MessageType
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.SlotIds
import io.github.easemobcommunity.emkit.catalog.UserCard
import io.github.easemobcommunity.emkit.core.EmAction
import io.github.easemobcommunity.emkit.core.EmActionStyle
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import io.github.easemobcommunity.emkit.sdk.nowEpochSeconds
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * 聊天页核心 Compose 页面（单聊 / 群聊通用）。
 * 支持全部 7 种一期消息气泡、长按菜单、重发、以及每行 4 个 / 每页 2 行的加号分页网格。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(
    conversationId: String,
    conversationType: ConversationType,
    title: String? = null,
    onBack: () -> Unit = {},
    onInfoClick: () -> Unit = {},
    onAvatarClick: (userId: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val windows by DataLayer.messageWindows.collectAsState()
    val key = DataLayer.conversationKey(conversationType, conversationId)
    val messages = windows[key].orEmpty()
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var inputText by remember { mutableStateOf("") }
    var showPlusPanel by remember { mutableStateOf(false) }
    var longPressedMessage by remember { mutableStateOf<Message?>(null) }

    // 记录当前活跃会话并自动标已读 + 拉取历史消息
    DisposableEffect(key) {
        DataLayer.activeConversationKey = key
        onDispose {
            if (DataLayer.activeConversationKey == key) {
                DataLayer.activeConversationKey = null
            }
        }
    }

    LaunchedEffect(key) {
        if (EmKit.hasOp(Ops.messageLoadHistory)) {
            runCatching {
                EmKit.run(
                    Ops.messageLoadHistory,
                    MessageLoadHistoryInput(conversationId, conversationType, limit = 30)
                )
            }
        }
        if (EmKit.hasOp(Ops.conversationMarkRead)) {
            runCatching {
                EmKit.run(
                    Ops.conversationMarkRead,
                    ConversationMarkReadInput(conversationId, conversationType)
                )
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title ?: if (conversationType == ConversationType.GROUP) {
                            "群聊 $conversationId"
                        } else {
                            conversationId
                        }
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("返回") }
                },
                actions = {
                    TextButton(onClick = {
                        EmKit.emitEvent(
                            EventNames.FEATURE_UNAVAILABLE,
                            FeatureUnavailablePayload(FeatureIds.CALL_AUDIO)
                        )
                    }) { Text("通话") }
                    TextButton(onClick = onInfoClick) { Text("详情") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 聊天页顶部横幅插槽
            EmKit.getSlot(SlotIds.CHAT_BANNER)?.invoke(conversationId)

            // 消息列表区
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Spacer(modifier = Modifier.height(6.dp)) }
                items(items = messages, key = { it.messageId }) { msg ->
                    MessageRow(
                        message = msg,
                        onLongPress = { longPressedMessage = msg },
                        onAvatarClick = { onAvatarClick(msg.from) },
                        onRetry = {
                            scope.launch {
                                runCatching {
                                    EmKit.run(Ops.messageResend, MessageResendInput(msg.messageId))
                                }
                            }
                        },
                        onLocationClick = {
                            val loc = msg.location ?: return@MessageRow
                            scope.launch {
                                runCatching {
                                    EmKit.run(Ops.locationView, LocationViewInput(loc, msg.messageId))
                                }
                            }
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(6.dp)) }
            }

            // 输入框上方插槽（如引用预览）
            EmKit.getSlot(SlotIds.COMPOSER_TOP)?.invoke(conversationId)

            HorizontalDivider(thickness = 0.5.dp)

            // 底部输入栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showPlusPanel = !showPlusPanel }) {
                    Text(if (showPlusPanel) "×" else "+", fontSize = 20.sp)
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("输入消息...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    enabled = inputText.isNotBlank(),
                    onClick = {
                        val content = inputText.trim()
                        if (content.isNotEmpty()) {
                            inputText = ""
                            val localId = UUID.randomUUID().toString()
                            val now = nowEpochSeconds()
                            val msg = Message(
                                messageId = localId,
                                localId = localId,
                                conversationId = conversationId,
                                conversationType = conversationType,
                                from = EmKitSdk.currentUserId(),
                                to = conversationId,
                                type = MessageType.TEXT,
                                text = content,
                                timestamp = now,
                                localTimestamp = now,
                                status = MessageStatus.SENDING,
                                direction = MessageDirection.SEND,
                                ext = emptyMap()
                            )
                            scope.launch {
                                runCatching { EmKit.run(Ops.messageSend, MessageSendInput(msg)) }
                            }
                        }
                    }
                ) {
                    Text("发送")
                }
            }

            // 输入框下方插槽
            EmKit.getSlot(SlotIds.COMPOSER_BOTTOM)?.invoke(conversationId)

            // 加号分页网格（每行 4 个、每页 2 行）
            if (showPlusPanel) {
                ComposerPlusGrid(
                    conversationId = conversationId,
                    conversationType = conversationType,
                    onActionDone = { showPlusPanel = false }
                )
            }
        }
    }

    // 消息长按菜单弹窗
    longPressedMessage?.let { msg ->
        val defaultActions = buildList {
            if (msg.type == MessageType.TEXT) {
                add(
                    EmAction(
                        id = MessageLongPressActions.COPY,
                        label = "复制",
                        perform = {
                            clipboard.setText(AnnotatedString(msg.text.orEmpty()))
                            EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("info", "copied"))
                        }
                    )
                )
            }
            if (msg.direction == MessageDirection.SEND) {
                add(
                    EmAction(
                        id = MessageLongPressActions.RECALL,
                        label = "撤回",
                        style = EmActionStyle.DESTRUCTIVE,
                        perform = {
                            scope.launch {
                                runCatching { EmKit.run(Ops.messageRecall, MessageRecallInput(msg.messageId)) }
                            }
                        }
                    )
                )
            }
            add(
                EmAction(
                    id = MessageLongPressActions.DELETE,
                    label = "删除",
                    style = EmActionStyle.DESTRUCTIVE,
                    perform = {
                        scope.launch {
                            runCatching { EmKit.run(Ops.messageDelete, MessageDeleteInput(msg.messageId)) }
                        }
                    }
                )
            )
            // 后续期入口：保留展示，点击统一发出 feature.unavailable
            val futureItems = listOf(
                MessageLongPressActions.FORWARD to ("转发" to FeatureIds.MESSAGE_FORWARD),
                MessageLongPressActions.REACTION to ("表情回应" to FeatureIds.MESSAGE_REACTION),
                MessageLongPressActions.TRANSLATE to ("翻译" to FeatureIds.MESSAGE_TRANSLATE),
                MessageLongPressActions.PIN to ("置顶" to FeatureIds.MESSAGE_PIN),
                MessageLongPressActions.EDIT to ("编辑" to FeatureIds.MESSAGE_EDIT),
                MessageLongPressActions.REPORT to ("举报" to FeatureIds.MESSAGE_REPORT),
                MessageLongPressActions.THREAD to ("话题" to FeatureIds.MESSAGE_THREAD)
            )
            futureItems.forEach { (actionId, pair) ->
                add(
                    EmAction(
                        id = actionId,
                        label = pair.first,
                        perform = {
                            EmKit.emitEvent(
                                EventNames.FEATURE_UNAVAILABLE,
                                FeatureUnavailablePayload(pair.second)
                            )
                        }
                    )
                )
            }
        }
        val actions = EmKit.resolveActions(ActionListIds.MESSAGE_LONG_PRESS, defaultActions)
        AlertDialog(
            onDismissRequest = { longPressedMessage = null },
            title = { Text("消息操作") },
            text = {
                Column {
                    actions.forEach { action ->
                        TextButton(
                            onClick = {
                                longPressedMessage = null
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
                TextButton(onClick = { longPressedMessage = null }) { Text("取消") }
            }
        )
    }
}

/** 单条消息气泡行 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageRow(
    message: Message,
    onLongPress: () -> Unit,
    onAvatarClick: () -> Unit,
    onRetry: () -> Unit,
    onLocationClick: () -> Unit
) {
    val isSelf = message.direction == MessageDirection.SEND
    val bubbleColor = if (isSelf) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (isSelf) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isSelf) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isSelf) {
            EmAvatar(
                label = message.from,
                size = 36.dp,
                modifier = Modifier.clickable(onClick = onAvatarClick)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(horizontalAlignment = if (isSelf) Alignment.End else Alignment.Start) {
            // 气泡上方插槽
            EmKit.getSlot(SlotIds.MESSAGE_BUBBLE_TOP)?.invoke(message)

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isSelf && message.status == MessageStatus.FAILED) {
                    Text(
                        text = "重发",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clickable(onClick = onRetry)
                            .padding(end = 6.dp)
                    )
                }

                // 若注册了全局自定义消息渲染器，优先使用
                val customRenderer = EmKit.getMessageRenderer(message.type.value)
                if (customRenderer != null) {
                    Box(modifier = Modifier.combinedClickable(onClick = {}, onLongClick = onLongPress)) {
                        customRenderer(message)
                    }
                } else {
                    Surface(
                        color = bubbleColor,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .widthIn(max = 260.dp)
                            .combinedClickable(
                                onClick = {
                                    if (message.type == MessageType.LOCATION) onLocationClick()
                                },
                                onLongClick = onLongPress
                            )
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            when (message.type) {
                                MessageType.TEXT -> Text(text = message.text.orEmpty(), color = textColor)
                                MessageType.IMAGE -> Text(
                                    text = "[图片] ${message.attachment?.fileName ?: message.attachment?.localPath.orEmpty()}",
                                    color = textColor
                                )
                                MessageType.VOICE -> Text(
                                    text = "[语音] ${((message.attachment?.durationMs ?: 1000) / 1000).coerceAtLeast(1)}s",
                                    color = textColor
                                )
                                MessageType.VIDEO -> Text(
                                    text = "[视频] ${message.attachment?.fileName.orEmpty()}",
                                    color = textColor
                                )
                                MessageType.FILE -> Text(
                                    text = "[文件] ${message.attachment?.fileName ?: "未知文件"}",
                                    color = textColor
                                )
                                MessageType.LOCATION -> {
                                    Text(
                                        text = "[位置] ${message.location?.name ?: "共享位置"}",
                                        color = textColor,
                                        fontWeight = FontWeight.Medium
                                    )
                                    message.location?.address?.let {
                                        Text(text = it, color = textColor.copy(alpha = 0.85f), fontSize = 12.sp)
                                    }
                                }
                                MessageType.USER_CARD -> {
                                    Text(
                                        text = "[个人名片]",
                                        color = textColor.copy(alpha = 0.85f),
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = message.card?.nickname ?: message.card?.userId.orEmpty(),
                                        color = textColor,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 状态区域与气泡下方插槽
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = buildString {
                        append(formatEpochSeconds(message.timestamp))
                        if (isSelf && message.status == MessageStatus.SENDING) append(" · 发送中")
                    },
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
                EmKit.getSlot(SlotIds.MESSAGE_STATUS)?.invoke(message)
            }
            EmKit.getSlot(SlotIds.MESSAGE_BUBBLE_BOTTOM)?.invoke(message)
        }

        if (isSelf) {
            Spacer(modifier = Modifier.width(8.dp))
            EmAvatar(label = message.from.ifEmpty { "我" }, size = 36.dp)
        }
    }
}

/**
 * 加号分页网格组件：默认每行 4 个、每页 2 行（8 个一页），支持左右翻页。
 */
@Composable
fun ComposerPlusGrid(
    conversationId: String,
    conversationType: ConversationType,
    onActionDone: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()

    val defaultActions = listOf(
        EmAction(ComposerPlusActions.IMAGE, "相册", perform = {
            scope.launch {
                runCatching { EmKit.run(Ops.mediaPickImage, MediaPickImageInput(maxCount = 9)) }
                onActionDone()
            }
        }),
        EmAction(ComposerPlusActions.CAMERA, "拍摄", perform = {
            scope.launch {
                runCatching { EmKit.run(Ops.mediaCapture, MediaCaptureInput(CaptureMode.PHOTO)) }
                onActionDone()
            }
        }),
        EmAction(ComposerPlusActions.VIDEO, "视频", perform = {
            scope.launch {
                runCatching { EmKit.run(Ops.mediaPickVideo, Unit) }
                onActionDone()
            }
        }),
        EmAction(ComposerPlusActions.FILE, "文件", perform = {
            scope.launch {
                runCatching { EmKit.run(Ops.filePick, Unit) }
                onActionDone()
            }
        }),
        EmAction(ComposerPlusActions.LOCATION, "位置", perform = {
            scope.launch {
                runCatching {
                    val picked = EmKit.run(Ops.locationPick, Unit)
                    val localId = UUID.randomUUID().toString()
                    val now = nowEpochSeconds()
                    val msg = Message(
                        messageId = localId,
                        localId = localId,
                        conversationId = conversationId,
                        conversationType = conversationType,
                        from = EmKitSdk.currentUserId(),
                        to = conversationId,
                        type = MessageType.LOCATION,
                        location = picked.location,
                        timestamp = now,
                        localTimestamp = now,
                        status = MessageStatus.SENDING,
                        direction = MessageDirection.SEND,
                        ext = mapOf("coordType" to "gcj02")
                    )
                    EmKit.run(Ops.messageSend, MessageSendInput(msg))
                }
                onActionDone()
            }
        }),
        EmAction(ComposerPlusActions.CARD, "名片", perform = {
            scope.launch {
                runCatching {
                    val picked = EmKit.run(Ops.contactPick, ContactPickInput(CandidateSource.CONTACTS))
                    val user = DataLayer.getUser(picked.userId)
                    val localId = UUID.randomUUID().toString()
                    val now = nowEpochSeconds()
                    val msg = Message(
                        messageId = localId,
                        localId = localId,
                        conversationId = conversationId,
                        conversationType = conversationType,
                        from = EmKitSdk.currentUserId(),
                        to = conversationId,
                        type = MessageType.USER_CARD,
                        card = UserCard(
                            userId = picked.userId,
                            nickname = user?.nickname ?: picked.userId,
                            avatarUrl = user?.avatarUrl
                        ),
                        timestamp = now,
                        localTimestamp = now,
                        status = MessageStatus.SENDING,
                        direction = MessageDirection.SEND,
                        ext = emptyMap()
                    )
                    EmKit.run(Ops.messageSend, MessageSendInput(msg))
                }
                onActionDone()
            }
        }),
        EmAction(ComposerPlusActions.QUICK_REPLY, "快捷回复", perform = {
            EmKit.emitEvent(EventNames.FEATURE_UNAVAILABLE, FeatureUnavailablePayload(FeatureIds.QUICK_REPLY))
            onActionDone()
        }),
        EmAction(ComposerPlusActions.CALL_AUDIO, "语音通话", perform = {
            EmKit.emitEvent(EventNames.FEATURE_UNAVAILABLE, FeatureUnavailablePayload(FeatureIds.CALL_AUDIO))
            onActionDone()
        }),
        EmAction(ComposerPlusActions.CALL_VIDEO, "视频通话", perform = {
            EmKit.emitEvent(EventNames.FEATURE_UNAVAILABLE, FeatureUnavailablePayload(FeatureIds.CALL_VIDEO))
            onActionDone()
        })
    )

    val actions = EmKit.resolveActions(ActionListIds.COMPOSER_PLUS, defaultActions)
    val pages = actions.chunked(8) // 每页 2 行 × 4 列 = 8 项
    val pagerState = rememberPagerState(pageCount = { pages.size.coerceAtLeast(1) })

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(vertical = 12.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
        ) { pageIndex ->
            val pageItems = pages.getOrElse(pageIndex) { emptyList() }
            val rows = pageItems.chunked(4)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        rowItems.forEach { action ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { action.perform() }
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = action.label.take(1),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = action.label, fontSize = 12.sp)
                            }
                        }
                        repeat(4 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 页码指示点
        if (pages.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(pages.size) { idx ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (pagerState.currentPage == idx) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)
                                }
                            )
                    )
                }
            }
        }
    }
}
