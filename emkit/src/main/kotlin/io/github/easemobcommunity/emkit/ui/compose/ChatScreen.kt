package io.github.easemobcommunity.emkit.ui.compose

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.ActionListIds
import io.github.easemobcommunity.emkit.catalog.Attachment
import io.github.easemobcommunity.emkit.catalog.CandidateSource
import io.github.easemobcommunity.emkit.catalog.CaptureMode
import io.github.easemobcommunity.emkit.catalog.ComposerPlusActions
import io.github.easemobcommunity.emkit.catalog.ContactPickInput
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
import io.github.easemobcommunity.emkit.catalog.VoiceRecordInput
import io.github.easemobcommunity.emkit.core.EmAction
import io.github.easemobcommunity.emkit.core.EmActionStyle
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import io.github.easemobcommunity.emkit.sdk.nowEpochSeconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/** 底部扩展面板类型 */
private enum class ComposerPanel { NONE, EMOJI, PLUS }

/** 常用快捷表情表 */
private val QuickEmojis = listOf(
    "😀", "😄", "😁", "😂", "😊", "😉", "😍", "😘",
    "😎", "🤔", "😮", "😢", "😭", "😡", "👍", "👎",
    "👏", "🙏", "🤝", "🎉", "❤️", "🔥", "✨", "🚀"
)

/**
 * 聊天页核心 Compose 页面（单聊 / 群聊通用，严格对齐设计稿视觉与交互规范）。
 * 支持 imePadding 键盘避让、左右圆角头像、翡翠绿/白底微直角气泡、长按消息菜单、
 * 语音/输入框/表情/动态 `+`或发送栏以及 4×2 白底图标卡片加号面板。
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
    val users by DataLayer.users.collectAsState()
    val contacts by DataLayer.contacts.collectAsState()
    val key = DataLayer.conversationKey(conversationType, conversationId)
    val messages = windows[key].orEmpty()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var voiceMode by remember { mutableStateOf(false) }
    var activePanel by remember { mutableStateOf(ComposerPanel.NONE) }
    var longPressedMessage by remember { mutableStateOf<Message?>(null) }
    // 名片选择弹窗与语音发送弹窗状态
    var showCardPicker by remember { mutableStateOf(false) }
    var manualCardUserId by remember { mutableStateOf("") }
    var showVoicePicker by remember { mutableStateOf(false) }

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

    // 有新消息时自动滚动到底部
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size)
        }
    }

    // 发送文本消息
    fun sendTextMessage() {
        val content = inputText.trim()
        if (content.isEmpty()) return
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
                .onFailure { err ->
                    EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("error", "发送失败：${err.message}"))
                }
        }
    }

    // 统一发送附件类消息（图片 / 语音 / 视频 / 文件）
    fun sendAttachmentMessage(
        type: MessageType,
        localPath: String,
        fileName: String?,
        sizeBytes: Int? = null,
        durationMs: Int? = null,
        thumbnailPath: String? = null
    ) {
        if (localPath.isBlank()) return
        val localId = UUID.randomUUID().toString()
        val now = nowEpochSeconds()
        val msg = Message(
            messageId = localId,
            localId = localId,
            conversationId = conversationId,
            conversationType = conversationType,
            from = EmKitSdk.currentUserId(),
            to = conversationId,
            type = type,
            attachment = Attachment(
                localPath = localPath,
                thumbnailUrl = thumbnailPath,
                fileName = fileName,
                sizeBytes = sizeBytes,
                durationMs = durationMs
            ),
            timestamp = now,
            localTimestamp = now,
            status = MessageStatus.SENDING,
            direction = MessageDirection.SEND,
            ext = emptyMap()
        )
        scope.launch {
            runCatching { EmKit.run(Ops.messageSend, MessageSendInput(msg)) }
                .onFailure { err ->
                    EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("error", "附件发送失败：${err.message}"))
                }
        }
    }

    // 发送名片消息
    fun sendCardMessage(targetUserId: String) {
        val uid = targetUserId.trim()
        if (uid.isEmpty()) return
        val user = DataLayer.getUser(uid)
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
                userId = uid,
                nickname = user?.nickname ?: uid,
                avatarUrl = user?.avatarUrl
            ),
            timestamp = now,
            localTimestamp = now,
            status = MessageStatus.SENDING,
            direction = MessageDirection.SEND,
            ext = emptyMap()
        )
        scope.launch {
            runCatching { EmKit.run(Ops.messageSend, MessageSendInput(msg)) }
                .onFailure { err ->
                    EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("error", "名片发送失败：${err.message}"))
                }
        }
    }

    // 系统文档/媒体选择器：图片、视频、文件、音频（通过 SAF 拷贝到 cacheDir 获取真实路径后上传发送）
    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val cached = withContext(Dispatchers.IO) { copyUriToCache(context, uri, "image.jpg") }
                if (cached != null) {
                    sendAttachmentMessage(MessageType.IMAGE, cached.path, cached.fileName, cached.sizeBytes)
                }
            }
        }
    }
    val videoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val cached = withContext(Dispatchers.IO) { copyUriToCache(context, uri, "video.mp4") }
                if (cached != null) {
                    val meta = withContext(Dispatchers.IO) { extractMediaMeta(context, cached.path, isVideo = true) }
                    sendAttachmentMessage(
                        type = MessageType.VIDEO,
                        localPath = cached.path,
                        fileName = cached.fileName,
                        sizeBytes = cached.sizeBytes,
                        durationMs = meta.durationMs,
                        thumbnailPath = meta.thumbnailPath
                    )
                }
            }
        }
    }
    val filePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val cached = withContext(Dispatchers.IO) { copyUriToCache(context, uri, "file.bin") }
                if (cached != null) {
                    sendAttachmentMessage(MessageType.FILE, cached.path, cached.fileName, cached.sizeBytes)
                }
            }
        }
    }
    val audioPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val cached = withContext(Dispatchers.IO) { copyUriToCache(context, uri, "voice.mp3") }
                if (cached != null) {
                    val meta = withContext(Dispatchers.IO) { extractMediaMeta(context, cached.path, isVideo = false) }
                    sendAttachmentMessage(
                        type = MessageType.VOICE,
                        localPath = cached.path,
                        fileName = cached.fileName,
                        sizeBytes = cached.sizeBytes,
                        durationMs = meta.durationMs
                    )
                }
            }
        }
    }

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
                                text = title ?: if (conversationType == ConversationType.GROUP) {
                                    "群聊 $conversationId"
                                } else {
                                    users[conversationId]?.nickname ?: conversationId
                                },
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EmKitColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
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
                        IconButton(onClick = {
                            EmKit.emitEvent(
                                EventNames.FEATURE_UNAVAILABLE,
                                FeatureUnavailablePayload(FeatureIds.CALL_AUDIO)
                            )
                        }) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "通话",
                                tint = EmKitColors.Ink
                            )
                        }
                        IconButton(onClick = onInfoClick) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "详情",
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 聊天页顶部横幅插槽
            EmKit.getSlot(SlotIds.CHAT_BANNER)?.invoke(conversationId)

            // 消息列表区（点击空白区域收起键盘与面板）
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        focusManager.clearFocus()
                        activePanel = ComposerPanel.NONE
                    }
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(modifier = Modifier.height(6.dp)) }
                items(items = messages, key = { it.messageId }) { msg ->
                    val senderName = users[msg.from]?.nickname ?: msg.from
                    MessageRow(
                        message = msg,
                        senderName = senderName,
                        showSenderName = conversationType == ConversationType.GROUP && msg.direction == MessageDirection.RECEIVE,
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

            HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)

            // 底部输入栏：语音切换 | 输入框/按住说话 | 表情 | + 或 发送
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmKitColors.Surface)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 语音/键盘切换按钮
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(1.dp, EmKitColors.Line, CircleShape)
                        .clickable {
                            voiceMode = !voiceMode
                            if (voiceMode) {
                                focusManager.clearFocus()
                                activePanel = ComposerPanel.NONE
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (voiceMode) "键" else "语",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = EmKitColors.Ink
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 中间区域：文本输入框 或 按住说话按钮
                if (voiceMode) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmKitColors.Background)
                            .border(0.5.dp, EmKitColors.Line, RoundedCornerShape(10.dp))
                            .clickable {
                                scope.launch {
                                    // 优先调用可拦截/覆盖的 voice.record Op；若为默认空路径则弹出本地音频发送弹窗
                                    val result = runCatching {
                                        EmKit.run(Ops.voiceRecord, VoiceRecordInput(maxDurationMs = 60_000))
                                    }.getOrNull()
                                    if (result != null && result.file.localPath.isNotBlank() && File(result.file.localPath).exists()) {
                                        sendAttachmentMessage(
                                            type = MessageType.VOICE,
                                            localPath = result.file.localPath,
                                            fileName = result.file.fileName,
                                            sizeBytes = result.file.sizeBytes,
                                            durationMs = result.file.durationMs
                                        )
                                    } else {
                                        showVoicePicker = true
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "按住 说话",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = EmKitColors.Ink
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmKitColors.Background)
                            .border(0.5.dp, EmKitColors.Line, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (inputText.isEmpty()) {
                            Text(
                                text = "输入消息...",
                                color = EmKitColors.Muted,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            maxLines = 4,
                            textStyle = TextStyle(color = EmKitColors.Ink, fontSize = 14.sp),
                            cursorBrush = SolidColor(EmKitColors.Brand),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 表情快捷面板按钮
                IconButton(
                    onClick = {
                        voiceMode = false
                        focusManager.clearFocus()
                        activePanel = if (activePanel == ComposerPanel.EMOJI) {
                            ComposerPanel.NONE
                        } else {
                            ComposerPanel.EMOJI
                        }
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Face,
                        contentDescription = "表情",
                        tint = if (activePanel == ComposerPanel.EMOJI) EmKitColors.Brand else EmKitColors.Ink,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // 动态右侧按钮：有文字显示翡翠绿「发送」，无文字显示「+」
                if (inputText.isNotBlank() && !voiceMode) {
                    Button(
                        onClick = { sendTextMessage() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmKitColors.Brand,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("发送", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (activePanel == ComposerPanel.PLUS) EmKitColors.Brand else EmKitColors.Background
                            )
                            .border(
                                1.dp,
                                if (activePanel == ComposerPanel.PLUS) EmKitColors.Brand else EmKitColors.Line,
                                CircleShape
                            )
                            .clickable {
                                voiceMode = false
                                focusManager.clearFocus()
                                activePanel = if (activePanel == ComposerPanel.PLUS) {
                                    ComposerPanel.NONE
                                } else {
                                    ComposerPanel.PLUS
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "更多功能",
                            tint = if (activePanel == ComposerPanel.PLUS) Color.White else EmKitColors.Ink,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 输入框下方插槽
            EmKit.getSlot(SlotIds.COMPOSER_BOTTOM)?.invoke(conversationId)

            // 常用 Emoji 面板
            if (activePanel == ComposerPanel.EMOJI) {
                HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmKitColors.Background)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickEmojis.chunked(8).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            row.forEach { emoji ->
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { inputText += emoji },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = emoji, fontSize = 22.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 加号 4×2 白底图标卡片分页网格
            if (activePanel == ComposerPanel.PLUS) {
                HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)
                ComposerPlusGrid(
                    conversationId = conversationId,
                    conversationType = conversationType,
                    onPickImage = { imagePickerLauncher.launch(arrayOf("image/*")) },
                    onPickVideo = { videoPickerLauncher.launch(arrayOf("video/*")) },
                    onPickFile = { filePickerLauncher.launch(arrayOf("*/*")) },
                    onPickCard = {
                        manualCardUserId = ""
                        showCardPicker = true
                    },
                    onSendAttachment = { type, localPath, fileName, sizeBytes, durationMs, thumbPath ->
                        sendAttachmentMessage(type, localPath, fileName, sizeBytes, durationMs, thumbPath)
                    },
                    onActionDone = { activePanel = ComposerPanel.NONE }
                )
            }
        }
    }

    // 语音发送弹窗（支持通过系统选择器挑选本地音频文件如 voice.mp3 发送）
    if (showVoicePicker) {
        AlertDialog(
            onDismissRequest = { showVoicePicker = false },
            containerColor = EmKitColors.Surface,
            title = { Text("发送语音消息", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    text = "请选择本地音频文件（如 voice.mp3）作为语音消息上传发送。",
                    color = EmKitColors.Muted,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showVoicePicker = false
                    audioPickerLauncher.launch(arrayOf("audio/*"))
                }) {
                    Text("选择音频文件", color = EmKitColors.Brand, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showVoicePicker = false }) {
                    Text("取消", color = EmKitColors.Muted)
                }
            }
        )
    }

    // 名片选择弹窗（展示好友、已知用户与当前对话方，也支持手动输入 userId）
    if (showCardPicker) {
        val candidates = remember(contacts, users, conversationId) {
            val map = LinkedHashMap<String, String>()
            contacts.forEach { map[it.userId] = it.nickname ?: it.userId }
            users.values.forEach { if (!map.containsKey(it.userId)) map[it.userId] = it.nickname ?: it.userId }
            if (conversationType == ConversationType.SINGLE && !map.containsKey(conversationId)) {
                map[conversationId] = conversationId
            }
            val me = EmKitSdk.currentUserId()
            if (me.isNotBlank() && !map.containsKey(me)) {
                map[me] = me
            }
            map.entries.toList()
        }
        AlertDialog(
            onDismissRequest = { showCardPicker = false },
            containerColor = EmKitColors.Surface,
            title = { Text("选择要发送的名片", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    candidates.take(6).forEach { (uid, nick) ->
                        OutlinedButton(
                            onClick = {
                                showCardPicker = false
                                sendCardMessage(uid)
                            },
                            border = BorderStroke(0.5.dp, EmKitColors.Line),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (nick != uid) "$nick ($uid)" else uid,
                                color = EmKitColors.Ink,
                                fontSize = 14.sp
                            )
                        }
                    }
                    OutlinedTextField(
                        value = manualCardUserId,
                        onValueChange = { manualCardUserId = it },
                        label = { Text("或输入用户 ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = manualCardUserId.isNotBlank(),
                    onClick = {
                        val uid = manualCardUserId.trim()
                        showCardPicker = false
                        sendCardMessage(uid)
                    }
                ) {
                    Text("发送名片", color = EmKitColors.Brand, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCardPicker = false }) {
                    Text("取消", color = EmKitColors.Muted)
                }
            }
        )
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
                MessageLongPressActions.TRANSLATE to ("翻译" to FeatureIds.MESSAGE_TRANSLATE),
                MessageLongPressActions.FORWARD to ("转发" to FeatureIds.MESSAGE_FORWARD),
                MessageLongPressActions.REACTION to ("表情回应" to FeatureIds.MESSAGE_REACTION),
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
            containerColor = EmKitColors.Surface,
            title = { Text("消息操作", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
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
                TextButton(onClick = { longPressedMessage = null }) { Text("取消", color = EmKitColors.Muted) }
            }
        )
    }
}

/** 单条消息气泡行（翡翠绿/白底微直角气泡 + 左右圆角彩色头像） */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageRow(
    message: Message,
    senderName: String,
    showSenderName: Boolean,
    onLongPress: () -> Unit,
    onAvatarClick: () -> Unit,
    onRetry: () -> Unit,
    onLocationClick: () -> Unit
) {
    val isSelf = message.direction == MessageDirection.SEND
    val bubbleColor = if (isSelf) EmKitColors.Brand else EmKitColors.Surface
    val textColor = if (isSelf) Color.White else EmKitColors.Ink
    val bubbleShape = if (isSelf) {
        // 己方右上微直角气泡
        RoundedCornerShape(topStart = 14.dp, topEnd = 4.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
    } else {
        // 对方左上微直角气泡
        RoundedCornerShape(topStart = 4.dp, topEnd = 14.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
    }
    val bubbleBorder = if (isSelf) null else BorderStroke(0.5.dp, EmKitColors.Line)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isSelf) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isSelf) {
            EmAvatar(
                label = senderName,
                size = 36.dp,
                modifier = Modifier.clickable(onClick = onAvatarClick)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(horizontalAlignment = if (isSelf) Alignment.End else Alignment.Start) {
            if (showSenderName) {
                Text(
                    text = senderName,
                    fontSize = 11.sp,
                    color = EmKitColors.Muted,
                    modifier = Modifier.padding(bottom = 2.dp, start = 2.dp)
                )
            }

            // 气泡上方插槽
            EmKit.getSlot(SlotIds.MESSAGE_BUBBLE_TOP)?.invoke(message)

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isSelf && message.status == MessageStatus.FAILED) {
                    Text(
                        text = "重发",
                        color = EmKitColors.Badge,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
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
                        shape = bubbleShape,
                        border = bubbleBorder,
                        modifier = Modifier
                            .widthIn(max = 260.dp)
                            .combinedClickable(
                                onClick = {
                                    if (message.type == MessageType.LOCATION) onLocationClick()
                                },
                                onLongClick = onLongPress
                            )
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                            when (message.type) {
                                MessageType.TEXT -> Text(
                                    text = message.text.orEmpty(),
                                    color = textColor,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                )
                                MessageType.IMAGE -> {
                                    val localPath = message.attachment?.localPath
                                    val bitmap = remember(localPath) {
                                        if (!localPath.isNullOrBlank() && File(localPath).exists()) {
                                            decodeSampledBitmap(localPath, 480)
                                        } else null
                                    }
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap.asImageBitmap(),
                                            contentDescription = message.attachment?.fileName ?: "图片",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(width = 160.dp, height = 120.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                    Text(
                                        text = "[图片] ${message.attachment?.fileName ?: "image.jpg"}",
                                        color = textColor,
                                        fontSize = 12.sp
                                    )
                                }
                                MessageType.VOICE -> Text(
                                    text = "[语音] ${((message.attachment?.durationMs ?: 1000) / 1000).coerceAtLeast(1)}s",
                                    color = textColor,
                                    fontSize = 14.sp
                                )
                                MessageType.VIDEO -> Text(
                                    text = "[视频] ${message.attachment?.fileName.orEmpty()}",
                                    color = textColor,
                                    fontSize = 14.sp
                                )
                                MessageType.FILE -> Text(
                                    text = "[文件] ${message.attachment?.fileName ?: "未知文件"}",
                                    color = textColor,
                                    fontSize = 14.sp
                                )
                                MessageType.LOCATION -> {
                                    Text(
                                        text = "[位置] ${message.location?.name ?: "共享位置"}",
                                        color = textColor,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    message.location?.address?.let {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(text = it, color = textColor.copy(alpha = 0.85f), fontSize = 12.sp)
                                    }
                                }
                                MessageType.USER_CARD -> {
                                    Text(
                                        text = "个人名片",
                                        color = textColor.copy(alpha = 0.8f),
                                        fontSize = 11.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = message.card?.nickname ?: message.card?.userId.orEmpty(),
                                        color = textColor,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 状态区域与气泡下方插槽
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 3.dp)
            ) {
                Text(
                    text = buildString {
                        append(formatEpochSeconds(message.timestamp))
                        if (isSelf && message.status == MessageStatus.SENDING) append(" · 发送中")
                    },
                    fontSize = 10.sp,
                    color = EmKitColors.Muted
                )
                EmKit.getSlot(SlotIds.MESSAGE_STATUS)?.invoke(message)
            }
            EmKit.getSlot(SlotIds.MESSAGE_BUBBLE_BOTTOM)?.invoke(message)
        }

        if (isSelf) {
            Spacer(modifier = Modifier.width(8.dp))
            EmAvatar(label = senderName.ifEmpty { "我" }, size = 36.dp)
        }
    }
}

/** 加号项对应的展示图标徽标 */
private fun plusActionBadge(actionId: String): Pair<String, Color> = when (actionId) {
    ComposerPlusActions.IMAGE -> "图" to EmKitColors.Brand
    ComposerPlusActions.CAMERA -> "拍" to EmKitColors.Teal
    ComposerPlusActions.VIDEO -> "视" to EmKitColors.Indigo
    ComposerPlusActions.FILE -> "文" to EmKitColors.Amber
    ComposerPlusActions.LOCATION -> "位" to EmKitColors.Olive
    ComposerPlusActions.CARD -> "名" to EmKitColors.Rose
    ComposerPlusActions.QUICK_REPLY -> "快" to EmKitColors.Brand
    ComposerPlusActions.CALL_AUDIO -> "语" to EmKitColors.Teal
    ComposerPlusActions.CALL_VIDEO -> "通" to EmKitColors.Indigo
    else -> "扩" to EmKitColors.Brand
}

/**
 * 4×2 白底图标卡片加号分页网格（每行 4 个、每页 2 行 = 8 项，支持左右滑动翻页）。
 */
@Composable
fun ComposerPlusGrid(
    conversationId: String,
    conversationType: ConversationType,
    onPickImage: () -> Unit = {},
    onPickVideo: () -> Unit = {},
    onPickFile: () -> Unit = {},
    onPickCard: () -> Unit = {},
    onSendAttachment: (
        type: MessageType,
        localPath: String,
        fileName: String?,
        sizeBytes: Int?,
        durationMs: Int?,
        thumbPath: String?
    ) -> Unit = { _, _, _, _, _, _ -> },
    onActionDone: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()

    val defaultActions = listOf(
        EmAction(ComposerPlusActions.IMAGE, "相册", perform = {
            scope.launch {
                val out = runCatching { EmKit.run(Ops.mediaPickImage, MediaPickImageInput(maxCount = 9)) }.getOrNull()
                val valid = out?.files?.filter { it.localPath.isNotBlank() && File(it.localPath).exists() }.orEmpty()
                if (valid.isNotEmpty()) {
                    valid.forEach { f ->
                        onSendAttachment(MessageType.IMAGE, f.localPath, f.fileName, f.sizeBytes, null, null)
                    }
                } else {
                    onPickImage()
                }
                onActionDone()
            }
        }),
        EmAction(ComposerPlusActions.CAMERA, "拍摄", perform = {
            scope.launch {
                val out = runCatching { EmKit.run(Ops.mediaCapture, MediaCaptureInput(CaptureMode.PHOTO)) }.getOrNull()
                val file = out?.file
                if (file != null && file.localPath.isNotBlank() && File(file.localPath).exists()) {
                    onSendAttachment(MessageType.IMAGE, file.localPath, file.fileName, file.sizeBytes, null, null)
                } else {
                    onPickImage()
                }
                onActionDone()
            }
        }),
        EmAction(ComposerPlusActions.VIDEO, "视频", perform = {
            scope.launch {
                val out = runCatching { EmKit.run(Ops.mediaPickVideo, Unit) }.getOrNull()
                val file = out?.file
                if (file != null && file.localPath.isNotBlank() && File(file.localPath).exists()) {
                    onSendAttachment(MessageType.VIDEO, file.localPath, file.fileName, file.sizeBytes, file.durationMs, null)
                } else {
                    onPickVideo()
                }
                onActionDone()
            }
        }),
        EmAction(ComposerPlusActions.FILE, "文件", perform = {
            scope.launch {
                val out = runCatching { EmKit.run(Ops.filePick, Unit) }.getOrNull()
                val file = out?.file
                if (file != null && file.localPath.isNotBlank() && File(file.localPath).exists()) {
                    onSendAttachment(MessageType.FILE, file.localPath, file.fileName, file.sizeBytes, null, null)
                } else {
                    onPickFile()
                }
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
            onPickCard()
            onActionDone()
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
            .background(EmKitColors.Background)
            .padding(vertical = 14.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp)
        ) { pageIndex ->
            val pageItems = pages.getOrElse(pageIndex) { emptyList() }
            val rows = pageItems.chunked(4)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        rowItems.forEach { action ->
                            val (glyph, tint) = plusActionBadge(action.id)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { action.perform() }
                                    .padding(vertical = 4.dp)
                            ) {
                                // 纯白圆角图标卡片
                                Surface(
                                    color = EmKitColors.Surface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(0.5.dp, EmKitColors.Line),
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = glyph,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tint
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = action.label,
                                    fontSize = 12.sp,
                                    color = EmKitColors.Muted,
                                    maxLines = 1
                                )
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
                                if (pagerState.currentPage == idx) EmKitColors.Brand
                                else EmKitColors.Line
                            )
                    )
                }
            }
        }
    }
}

/** 拷贝至本地缓存目录的附件信息 */
private data class CachedMedia(
    val path: String,
    val fileName: String,
    val sizeBytes: Int
)

/** 提取出的音视频元数据（时长与视频首帧缩略图） */
private data class ExtractedMediaMeta(
    val durationMs: Int,
    val thumbnailPath: String?
)

/** 将系统选择器返回的 SAF Uri 拷贝到应用缓存目录，保留原文件名供环信 SDK 上传 */
private fun copyUriToCache(context: Context, uri: Uri, fallbackName: String): CachedMedia? {
    return try {
        var displayName = fallbackName
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val name = cursor.getString(0)
                if (!name.isNullOrBlank()) displayName = name
            }
        }
        val safeName = displayName.replace(Regex("[/\\\\]"), "_")
        val dir = File(context.cacheDir, "emkit_media").apply { mkdirs() }
        val target = File(dir, "${System.currentTimeMillis()}_$safeName")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output)
            }
        } ?: return null
        CachedMedia(
            path = target.absolutePath,
            fileName = safeName,
            sizeBytes = target.length().toInt()
        )
    } catch (_: Exception) {
        null
    }
}

/** 提取音视频时长，并在视频场景下截取首帧保存为本地缩略图 */
private fun extractMediaMeta(context: Context, filePath: String, isVideo: Boolean): ExtractedMediaMeta {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(filePath)
        val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toIntOrNull()?.coerceAtLeast(1000) ?: 1000
        var thumbPath: String? = null
        if (isVideo) {
            val frame = retriever.getFrameAtTime(0)
            if (frame != null) {
                val thumbDir = File(context.cacheDir, "emkit_media").apply { mkdirs() }
                val thumbFile = File(thumbDir, "thumb_${System.currentTimeMillis()}.jpg")
                FileOutputStream(thumbFile).use { fos ->
                    frame.compress(Bitmap.CompressFormat.JPEG, 80, fos)
                }
                frame.recycle()
                thumbPath = thumbFile.absolutePath
            }
        }
        ExtractedMediaMeta(durationMs = durationMs, thumbnailPath = thumbPath)
    } catch (_: Exception) {
        ExtractedMediaMeta(durationMs = 1000, thumbnailPath = null)
    } finally {
        runCatching { retriever.release() }
    }
}

/** 按最大边长采样解码本地图片，防止原图过大导致 OOM */
private fun decodeSampledBitmap(path: String, maxPx: Int): Bitmap? {
    return try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        var sample = 1
        while (opts.outWidth / sample > maxPx || opts.outHeight / sample > maxPx) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(path, decodeOpts)
    } catch (_: Exception) {
        null
    }
}
