package io.github.easemobcommunity.emkit.ui.compose

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.LruCache
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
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
import io.github.easemobcommunity.emkit.catalog.MessageEditInput
import io.github.easemobcommunity.emkit.catalog.MessageLoadHistoryInput
import io.github.easemobcommunity.emkit.catalog.MessageLoadPinnedInput
import io.github.easemobcommunity.emkit.catalog.MessageLongPressActions
import io.github.easemobcommunity.emkit.catalog.MessageRecallInput
import io.github.easemobcommunity.emkit.catalog.MessageResendInput
import io.github.easemobcommunity.emkit.catalog.MessageSendInput
import io.github.easemobcommunity.emkit.catalog.MessageStatus
import io.github.easemobcommunity.emkit.catalog.MessageType
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.PageIds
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

/** 内存缩略图缓存（最多缓存 48 张采样图，避免列表滚动重复 IO） */
private val MediaBitmapCache = LruCache<String, Bitmap>(48)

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
    val theme = LocalEmKitTheme.current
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

    // 二期状态：多选模式、编辑弹窗、引用定位高亮
    val multiSelectMap by DataLayer.multiSelectActive.collectAsState()
    val selectedIdsMap by DataLayer.selectedMessageIds.collectAsState()
    val editingTarget by DataLayer.editingMessage.collectAsState()
    val scrollToRequest by DataLayer.scrollToMessageRequest.collectAsState()
    val isMultiSelect = multiSelectMap[conversationId] == true
    val selectedIds = selectedIdsMap[conversationId].orEmpty()
    var highlightedMessageId by remember { mutableStateOf<String?>(null) }
    var editDraftText by remember(editingTarget?.messageId) { mutableStateOf(editingTarget?.text.orEmpty()) }

    // 附件发送上传实时进度表（localId / messageId -> 0..100）
    val uploadProgressMap by DataLayer.uploadProgressFlow.collectAsState()
    // 附件下载实时进度表（messageId -> 0..100）
    val downloadProgressMap = remember { mutableStateMapOf<String, Int>() }
    // 当前正在播放的语音消息 ID 及 MediaPlayer 实例
    var playingVoiceId by remember { mutableStateOf<String?>(null) }
    var voicePlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    // 停止并释放当前语音播放器
    fun stopVoicePlayback() {
        runCatching {
            voicePlayer?.stop()
            voicePlayer?.release()
        }
        voicePlayer = null
        playingVoiceId = null
    }

    // 离开聊天页时自动释放音频资源
    DisposableEffect(Unit) {
        onDispose {
            stopVoicePlayback()
        }
    }

    // 使用 MediaPlayer 播放本地语音文件，播完自动停止声波律动动画
    fun playLocalVoice(messageId: String, filePath: String) {
        stopVoicePlayback()
        try {
            val player = MediaPlayer().apply {
                setDataSource(filePath)
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (playingVoiceId == messageId) {
                        voicePlayer = null
                        playingVoiceId = null
                    }
                }
                setOnErrorListener { mp, _, _ ->
                    runCatching { mp.release() }
                    if (playingVoiceId == messageId) {
                        voicePlayer = null
                        playingVoiceId = null
                    }
                    true
                }
                prepare()
                start()
            }
            voicePlayer = player
            playingVoiceId = messageId
        } catch (err: Exception) {
            stopVoicePlayback()
            EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("error", "语音播放失败：${err.message}"))
        }
    }

    // 带实时进度回调下载附件（下载完成自动清理进度并在主线程回调本地路径）
    fun downloadMessageAttachment(msg: Message, onDownloaded: (String) -> Unit = {}) {
        if (downloadProgressMap.containsKey(msg.messageId)) return
        downloadProgressMap[msg.messageId] = 0
        scope.launch {
            runCatching {
                EmKitSdk.downloadAttachment(msg.messageId) { pct ->
                    scope.launch(Dispatchers.Main.immediate) {
                        downloadProgressMap[msg.messageId] = pct
                    }
                }
            }.onSuccess { path ->
                downloadProgressMap.remove(msg.messageId)
                if (path.isNotBlank() && File(path).exists()) {
                    onDownloaded(path)
                }
            }.onFailure { err ->
                downloadProgressMap.remove(msg.messageId)
                EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("error", "下载失败：${err.message}"))
            }
        }
    }

    // 点击视频气泡：本地已有直接拉起系统播放器；未下载则带进度下载
    fun handleVideoClick(msg: Message) {
        val localPath = msg.attachment?.localPath
        if (!localPath.isNullOrBlank() && File(localPath).exists()) {
            openLocalFileWithSystem(context, localPath, "video/*")
        } else {
            downloadMessageAttachment(msg)
        }
    }

    // 点击文件卡片：本地已有直接系统预览；未下载则带进度下载
    fun handleFileClick(msg: Message) {
        val localPath = msg.attachment?.localPath
        if (!localPath.isNullOrBlank() && File(localPath).exists()) {
            openLocalFileWithSystem(context, localPath, guessMimeType(msg.attachment.fileName ?: localPath))
        } else {
            downloadMessageAttachment(msg)
        }
    }

    // 点击图片气泡：本地已有直接系统看图；未下载则自动下载后查看
    fun handleImageClick(msg: Message) {
        val localPath = msg.attachment?.localPath
        if (!localPath.isNullOrBlank() && File(localPath).exists()) {
            openLocalFileWithSystem(context, localPath, "image/*")
        } else {
            downloadMessageAttachment(msg) { downloadedPath ->
                openLocalFileWithSystem(context, downloadedPath, "image/*")
            }
        }
    }

    // 点击语音条：正在播放则停止；本地已有直接播放；未下载则自动下载后播放
    fun handleVoiceClick(msg: Message) {
        if (playingVoiceId == msg.messageId) {
            stopVoicePlayback()
            return
        }
        val localPath = msg.attachment?.localPath
        if (!localPath.isNullOrBlank() && File(localPath).exists()) {
            playLocalVoice(msg.messageId, localPath)
        } else {
            downloadMessageAttachment(msg) { downloadedPath ->
                playLocalVoice(msg.messageId, downloadedPath)
            }
        }
    }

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
        // 异步同步当前会话的置顶消息列表
        if (EmKit.hasOp(Ops.messageLoadPinned)) {
            runCatching {
                EmKit.run(
                    Ops.messageLoadPinned,
                    MessageLoadPinnedInput(conversationId, conversationType)
                )
            }
        }
    }

    // 进入聊天页及消息列表变化时，自动对缺失资料的 userId（含自己、单聊对端及全部消息发送者）批量拉取资料
    LaunchedEffect(key, messages) {
        val neededIds = buildList {
            val selfId = EmKitSdk.currentUserId()
            if (selfId.isNotBlank()) add(selfId)
            if (conversationType == ConversationType.SINGLE && conversationId.isNotBlank()) {
                add(conversationId)
            }
            messages.forEach { msg ->
                if (msg.from.isNotBlank()) add(msg.from)
            }
        }.distinct()
        if (neededIds.isNotEmpty()) {
            runCatching { EmKitSdk.fetchUsers(neededIds) }
        }
    }

    // 响应点击引用块/置顶消息后的滚动定位请求，并短时高亮目标消息
    LaunchedEffect(scrollToRequest, messages) {
        val req = scrollToRequest ?: return@LaunchedEffect
        if (req.first != conversationId) return@LaunchedEffect
        val targetIndex = messages.indexOfFirst { it.messageId == req.second || it.localId == req.second }
        if (targetIndex >= 0) {
            listState.animateScrollToItem(targetIndex + 1)
            highlightedMessageId = messages[targetIndex].messageId
            DataLayer.clearScrollToMessageRequest()
            delay(1600)
            if (highlightedMessageId == messages[targetIndex].messageId) {
                highlightedMessageId = null
            }
        } else {
            DataLayer.clearScrollToMessageRequest()
            EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("info", "原消息不在当前已加载记录中"))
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
        containerColor = theme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = if (isMultiSelect) {
                                    "已选择 ${selectedIds.size} 条"
                                } else {
                                    if (conversationType == ConversationType.GROUP) {
                                        title ?: "群聊 $conversationId"
                                    } else {
                                        users[conversationId]?.nickname?.takeIf { it.isNotBlank() }
                                            ?: title
                                            ?: conversationId
                                    }
                                },
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            if (isMultiSelect) {
                                DataLayer.exitMultiSelect(conversationId)
                            } else {
                                onBack()
                            }
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = EmKitColors.Ink
                            )
                        }
                    },
                    actions = {
                        if (isMultiSelect) {
                            TextButton(onClick = { DataLayer.exitMultiSelect(conversationId) }) {
                                Text("取消", color = theme.brand, fontWeight = FontWeight.Medium)
                            }
                        } else {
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
            // 聊天页顶部横幅插槽（支持多插件叠加渲染，如置顶消息横幅）
            EmKit.RenderSlot(SlotIds.CHAT_BANNER, conversationId to conversationType)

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
                itemsIndexed(items = messages, key = { _, it -> it.messageId }) { index, msg ->
                    // 相邻消息间隔超过 5 分钟（300 秒）或首条消息时，显示一条居中时间分组条
                    val showTimeDivider = index == 0 ||
                        abs(msg.timestamp - messages[index - 1].timestamp) > 300
                    val senderUser = users[msg.from]
                    val senderName = senderUser?.nickname?.takeIf { it.isNotBlank() } ?: msg.from
                    val senderAvatarUrl = senderUser?.avatarUrl
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (showTimeDivider) {
                            ChatTimeDivider(timestampSec = msg.timestamp)
                        }
                        val uploadProgress = uploadProgressMap[msg.localId] ?: uploadProgressMap[msg.messageId]
                        val isHighlighted = highlightedMessageId == msg.messageId
                        val isSelected = msg.messageId in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isHighlighted) {
                                        Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(theme.brandAccentSoft.copy(alpha = 0.7f))
                                            .padding(vertical = 4.dp)
                                    } else {
                                        Modifier
                                    }
                                )
                                .then(
                                    if (isMultiSelect) {
                                        Modifier.clickable {
                                            DataLayer.toggleSelectMessage(conversationId, msg.messageId)
                                        }
                                    } else {
                                        Modifier
                                    }
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isMultiSelect) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = {
                                        DataLayer.toggleSelectMessage(conversationId, msg.messageId)
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = theme.brand),
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                MessageRow(
                                    message = msg,
                                    senderName = senderName,
                                    senderAvatarUrl = senderAvatarUrl,
                                    showSenderName = conversationType == ConversationType.GROUP && msg.direction == MessageDirection.RECEIVE,
                                    uploadProgress = uploadProgress,
                                    downloadProgress = downloadProgressMap[msg.messageId],
                                    isVoicePlaying = playingVoiceId == msg.messageId,
                                    onLongPress = {
                                        if (!isMultiSelect) {
                                            longPressedMessage = msg
                                        }
                                    },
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
                                    },
                                    onVideoClick = { handleVideoClick(msg) },
                                    onFileClick = { handleFileClick(msg) },
                                    onImageClick = { handleImageClick(msg) },
                                    onVoiceClick = { handleVoiceClick(msg) }
                                )
                                // 多选模式下在消息内容上方叠加透明点击拦截层，防止气泡/自定义卡片内部 clickable 吞掉点击事件
                                if (isMultiSelect) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) {
                                                DataLayer.toggleSelectMessage(conversationId, msg.messageId)
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(6.dp)) }
            }

            // 输入框上方插槽（多插件叠加，如引用预览条）
            if (!isMultiSelect) {
                EmKit.RenderSlot(SlotIds.COMPOSER_TOP, conversationId)
            }

            HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)

            // 多选模式底部工具栏：逐条转发 / 合并转发 / 批量删除
            if (isMultiSelect) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmKitColors.Surface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val hasSelection = selectedIds.isNotEmpty()
                    TextButton(
                        enabled = hasSelection,
                        onClick = {
                            val orderedIds = messages.filter { it.messageId in selectedIds }.map { it.messageId }
                            DataLayer.exitMultiSelect(conversationId)
                            EmKit.navigateToPage(
                                PageIds.FORWARD_TARGET,
                                mapOf("messageIds" to orderedIds, "isCombine" to false)
                            )
                        }
                    ) {
                        Text(
                            text = "逐条转发",
                            color = if (hasSelection) EmKitColors.Brand else EmKitColors.Muted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    TextButton(
                        enabled = hasSelection,
                        onClick = {
                            val selectedMsgs = messages.filter { it.messageId in selectedIds }
                            val orderedIds = selectedMsgs.map { it.messageId }
                            val combineTitle = if (conversationType == ConversationType.GROUP) {
                                "群聊的聊天记录"
                            } else {
                                "${title ?: conversationId}的聊天记录"
                            }
                            val combineSummary = selectedMsgs.take(4).joinToString("\n") { m ->
                                val sender = users[m.from]?.nickname ?: m.from
                                "$sender: ${m.toPreviewSummary()}"
                            }
                            DataLayer.exitMultiSelect(conversationId)
                            EmKit.navigateToPage(
                                PageIds.FORWARD_TARGET,
                                mapOf(
                                    "messageIds" to orderedIds,
                                    "isCombine" to true,
                                    "combineTitle" to combineTitle,
                                    "combineSummary" to combineSummary
                                )
                            )
                        }
                    ) {
                        Text(
                            text = "合并转发",
                            color = if (hasSelection) EmKitColors.Brand else EmKitColors.Muted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    TextButton(
                        enabled = hasSelection,
                        onClick = {
                            val toDelete = selectedIds.toList()
                            DataLayer.exitMultiSelect(conversationId)
                            scope.launch {
                                toDelete.forEach { mid ->
                                    runCatching { EmKit.run(Ops.messageDelete, MessageDeleteInput(mid)) }
                                }
                                EmKit.emitEvent(
                                    EventNames.FEEDBACK,
                                    FeedbackPayload("info", "已删除 ${toDelete.size} 条消息")
                                )
                            }
                        }
                    ) {
                        Text(
                            text = "批量删除",
                            color = if (hasSelection) EmKitColors.Badge else EmKitColors.Muted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
            // 底部输入栏：语音切换 | 输入框/按住说话 | 表情 | + 或 发送（多行增高时按钮统一底对齐）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmKitColors.Surface)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // 语音/键盘切换按钮（统一 36dp 触控区 + 24dp 图标视觉尺寸）
                Box(
                    modifier = Modifier
                        .size(36.dp)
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
                    ComposerVoiceToggleIcon(
                        isVoiceMode = voiceMode,
                        tint = EmKitColors.Ink,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 中间区域：文本输入框（最多 4 行自动增高）或 按住说话按钮
                if (voiceMode) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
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
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmKitColors.Background)
                            .border(0.5.dp, EmKitColors.Line, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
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
                            textStyle = TextStyle(color = theme.ink, fontSize = 14.sp, lineHeight = 20.sp),
                            cursorBrush = SolidColor(theme.brand),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 表情快捷面板按钮（统一 36dp 触控区 + 24dp 图标视觉尺寸）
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
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Face,
                        contentDescription = "表情",
                        tint = if (activePanel == ComposerPanel.EMOJI) theme.brand else theme.ink,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // 动态右侧按钮：有文字显示主题色「发送」，无文字显示「+」（统一 36dp 高度 + 24dp 图标）
                if (inputText.isNotBlank() && !voiceMode) {
                    Button(
                        onClick = { sendTextMessage() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.brand,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("发送", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (activePanel == ComposerPanel.PLUS) theme.brand else theme.background
                            )
                            .border(
                                1.dp,
                                if (activePanel == ComposerPanel.PLUS) theme.brand else theme.line,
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
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // 输入框下方插槽（多插件叠加）
            EmKit.RenderSlot(SlotIds.COMPOSER_BOTTOM, conversationId)
            } // 结束非多选模式输入栏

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
        val actions = EmKit.resolveMessageActions(msg, defaultActions)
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

    // 二期：消息编辑弹窗（由 builtin.edit 插件触发）
    editingTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { DataLayer.setEditingMessage(null) },
            containerColor = EmKitColors.Surface,
            title = { Text("编辑消息", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = editDraftText,
                    onValueChange = { editDraftText = it },
                    label = { Text("消息内容") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = editDraftText.trim().isNotEmpty(),
                    onClick = {
                        val newText = editDraftText.trim()
                        DataLayer.setEditingMessage(null)
                        scope.launch {
                            runCatching {
                                EmKit.run(Ops.messageEdit, MessageEditInput(target.messageId, newText))
                            }.onFailure { err ->
                                EmKit.emitEvent(
                                    EventNames.FEEDBACK,
                                    FeedbackPayload("error", "编辑失败：${err.message}")
                                )
                            }
                        }
                    }
                ) {
                    Text("保存", color = EmKitColors.Brand, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { DataLayer.setEditingMessage(null) }) {
                    Text("取消", color = EmKitColors.Muted)
                }
            }
        )
    }
}

/**
 * 底部输入栏语音/键盘切换矢量图标（24dp 视觉尺寸，与表情、加号图标保持一致）。
 */
@Composable
private fun ComposerVoiceToggleIcon(
    isVoiceMode: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 1.7.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        if (isVoiceMode) {
            // 键盘图标：外框 + 两排按键点 + 底部空格条
            val left = size.width * 0.14f
            val top = size.height * 0.24f
            val rectW = size.width * 0.72f
            val rectH = size.height * 0.52f
            drawRoundRect(
                color = tint,
                topLeft = Offset(left, top),
                size = Size(rectW, rectH),
                cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
                style = Stroke(width = strokeWidth)
            )
            // 第一排 3 个按键点
            val dotR = 1.dp.toPx()
            val row1Y = top + rectH * 0.34f
            listOf(0.28f, 0.50f, 0.72f).forEach { rx ->
                drawCircle(color = tint, radius = dotR, center = Offset(left + rectW * rx, row1Y))
            }
            // 底部空格键横线
            val spaceY = top + rectH * 0.68f
            drawLine(
                color = tint,
                start = Offset(left + rectW * 0.28f, spaceY),
                end = Offset(left + rectW * 0.72f, spaceY),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        } else {
            // 语音声波图标：左侧圆点 + 两道向右扩散声波弧线，居中排布
            val originX = size.width * 0.28f
            drawCircle(
                color = tint,
                radius = 1.6.dp.toPx(),
                center = Offset(originX, cy)
            )
            val r1 = size.width * 0.24f
            drawArc(
                color = tint,
                startAngle = -42f,
                sweepAngle = 84f,
                useCenter = false,
                topLeft = Offset(originX - r1, cy - r1),
                size = Size(r1 * 2f, r1 * 2f),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            val r2 = size.width * 0.44f
            drawArc(
                color = tint,
                startAngle = -42f,
                sweepAngle = 84f,
                useCenter = false,
                topLeft = Offset(originX - r2, cy - r2),
                size = Size(r2 * 2f, r2 * 2f),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * 附件上传/下载通用 48dp 环形进度徽标（半透明暗底 + 白色进度弧 + 中央百分比）。
 */
@Composable
private fun AttachmentCircularProgressBadge(
    progress: Int,
    modifier: Modifier = Modifier
) {
    val pct = progress.coerceIn(0, 100)
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.48f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 2.8.dp.toPx()
            val inset = strokePx / 2f + 1.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            // 底层半透明轨道
            drawArc(
                color = Color.White.copy(alpha = 0.28f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx)
            )
            // 实时进度弧线
            drawArc(
                color = Color.White,
                startAngle = -90f,
                sweepAngle = 360f * (pct / 100f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$pct%",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** 居中时间分组条（相邻消息间隔超过 5 分钟时显示） */
@Composable
private fun ChatTimeDivider(timestampSec: Int) {
    val label = remember(timestampSec) { formatChatTimeDivider(timestampSec) }
    if (label.isEmpty()) return
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            color = EmKitColors.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(EmKitColors.Line.copy(alpha = 0.55f))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

/** 单条消息气泡行（支持富媒体卡片、微信风语音/视频/文件/纯净图片与自定义消息渲染器） */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageRow(
    message: Message,
    senderName: String,
    senderAvatarUrl: String?,
    showSenderName: Boolean,
    uploadProgress: Int?,
    downloadProgress: Int?,
    isVoicePlaying: Boolean,
    onLongPress: () -> Unit,
    onAvatarClick: () -> Unit,
    onRetry: () -> Unit,
    onLocationClick: () -> Unit,
    onVideoClick: () -> Unit,
    onFileClick: () -> Unit,
    onImageClick: () -> Unit,
    onVoiceClick: () -> Unit
) {
    val theme = LocalEmKitTheme.current
    val isSelf = message.direction == MessageDirection.SEND
    val bubbleColor = if (isSelf) theme.brand else theme.surface
    val textColor = if (isSelf) Color.White else theme.ink
    val cornerRadius = theme.bubbleCornerRadius
    val bubbleShape = if (isSelf) {
        // 己方右上微直角气泡
        RoundedCornerShape(topStart = cornerRadius, topEnd = 4.dp, bottomStart = cornerRadius, bottomEnd = cornerRadius)
    } else {
        // 对方左上微直角气泡
        RoundedCornerShape(topStart = 4.dp, topEnd = cornerRadius, bottomStart = cornerRadius, bottomEnd = cornerRadius)
    }
    val bubbleBorder = if (isSelf) null else BorderStroke(0.5.dp, theme.line)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isSelf) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isSelf) {
            EmAvatar(
                label = senderName,
                size = 36.dp,
                avatarUrl = senderAvatarUrl,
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

            // 气泡上方插槽（多插件叠加，如引用块）
            EmKit.RenderSlot(SlotIds.MESSAGE_BUBBLE_TOP, message)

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
                    Box(
                        modifier = Modifier.combinedClickable(
                            onClick = {
                                if (message.type == MessageType.LOCATION) onLocationClick()
                            },
                            onLongClick = onLongPress
                        )
                    ) {
                        customRenderer(message)
                    }
                } else {
                    when (message.type) {
                        // 纯净圆角图片气泡：无外层多余绿/白框，支持上传/下载实时环形进度遮罩
                        MessageType.IMAGE -> ImageMessageBubble(
                            message = message,
                            uploadProgress = uploadProgress,
                            downloadProgress = downloadProgress,
                            onClick = onImageClick,
                            onLongPress = onLongPress
                        )
                        // 微信风视频三态气泡：封面 + 渐变 + 时长 + 中央播放/下载/上传与下载环形进度
                        MessageType.VIDEO -> VideoMessageBubble(
                            message = message,
                            isSelf = isSelf,
                            uploadProgress = uploadProgress,
                            downloadProgress = downloadProgress,
                            onClick = onVideoClick,
                            onLongPress = onLongPress
                        )
                        // 微信风纯白圆角文件卡片：2 行文件名 + 区分收发方状态文案与实时上传/下载进度条 + 扩展名文档图标
                        MessageType.FILE -> FileMessageBubble(
                            message = message,
                            isSelf = isSelf,
                            uploadProgress = uploadProgress,
                            downloadProgress = downloadProgress,
                            onClick = onFileClick,
                            onLongPress = onLongPress
                        )
                        // 微信风语音条：弹性宽度 + Canvas 三道声波弧线律动动画 + 秒数/实时上传下载进度
                        MessageType.VOICE -> VoiceMessageBubble(
                            message = message,
                            isSelf = isSelf,
                            bubbleColor = bubbleColor,
                            textColor = textColor,
                            bubbleShape = bubbleShape,
                            bubbleBorder = bubbleBorder,
                            isPlaying = isVoicePlaying,
                            uploadProgress = uploadProgress,
                            downloadProgress = downloadProgress,
                            onClick = onVoiceClick,
                            onLongPress = onLongPress
                        )
                        // 合并转发消息默认兜底卡片（正常情况下由 builtin.forward 注册的全局渲染器接管）
                        MessageType.COMBINE -> {
                            Surface(
                                color = EmKitColors.Surface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.5.dp, EmKitColors.Line),
                                modifier = Modifier
                                    .widthIn(max = 240.dp)
                                    .combinedClickable(
                                        onClick = {
                                            EmKit.navigateToPage(
                                                PageIds.COMBINE_DETAIL,
                                                mapOf(
                                                    "messageId" to message.messageId,
                                                    "title" to (message.combine?.title ?: "聊天记录")
                                                )
                                            )
                                        },
                                        onLongClick = onLongPress
                                    )
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                    Text(
                                        text = message.combine?.title ?: "聊天记录",
                                        color = EmKitColors.Ink,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = message.combine?.summary?.takeIf { it.isNotBlank() } ?: "[聊天记录]",
                                        color = EmKitColors.Muted,
                                        fontSize = 12.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        // 文本 / 位置默认样式 / 名片：沿用标准翡翠绿/白底微直角气泡
                        MessageType.TEXT, MessageType.LOCATION, MessageType.USER_CARD -> {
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
                                        else -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 发送中状态提示与状态/底部插槽（附件消息上传进度已在气泡内展示，避免重复提示）
            val statusSlots = EmKit.getSlots(SlotIds.MESSAGE_STATUS)
            val showInlineSendingText = isSelf && message.status == MessageStatus.SENDING && uploadProgress == null
            if (showInlineSendingText || statusSlots.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 3.dp)
                ) {
                    if (showInlineSendingText) {
                        Text(
                            text = "发送中...",
                            fontSize = 10.sp,
                            color = EmKitColors.Muted
                        )
                    }
                    EmKit.RenderSlot(SlotIds.MESSAGE_STATUS, message)
                }
            }
            // 气泡下方插槽（多插件叠加渲染：表情回应胶囊、话题入口条、译文卡片互不覆盖）
            EmKit.RenderSlot(SlotIds.MESSAGE_BUBBLE_BOTTOM, message)
        }

        if (isSelf) {
            Spacer(modifier = Modifier.width(8.dp))
            EmAvatar(
                label = senderName.ifEmpty { "我" },
                size = 36.dp,
                avatarUrl = senderAvatarUrl
            )
        }
    }
}

/**
 * 纯净圆角图片气泡：无外层绿/白框，优先加载本地原图，其次异步加载远程缩略图/原图；
 * 上传中或下载中时在图片上方叠加半透明暗层与实时环形进度百分比。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ImageMessageBubble(
    message: Message,
    uploadProgress: Int?,
    downloadProgress: Int?,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val att = message.attachment
    val activeProgress = uploadProgress ?: downloadProgress
    val bitmap = rememberAsyncBitmap(
        cacheKey = "img:${message.messageId}:${att?.localPath}:${att?.thumbnailUrl}:${att?.remoteUrl}",
        localPath = att?.localPath,
        remoteUrl = att?.thumbnailUrl?.takeIf { it.isNotBlank() } ?: att?.remoteUrl,
        videoFallbackPath = null
    )
    Box(
        modifier = Modifier
            .size(width = 186.dp, height = 146.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(EmKitColors.BrandSoft)
            .border(0.5.dp, EmKitColors.Line, RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongPress),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = att?.fileName ?: "图片",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = "图片加载中",
                fontSize = 12.sp,
                color = EmKitColors.Muted
            )
        }

        // 上传中或下载中：半透明遮罩 + 环形进度徽标
        if (activeProgress != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f)),
                contentAlignment = Alignment.Center
            ) {
                AttachmentCircularProgressBadge(progress = activeProgress)
            }
        }
    }
}

/**
 * 微信风视频三态气泡：
 * - 圆角视频封面缩略图 + 底部渐变 + 右下角格式化时长 `M:SS`；
 * - 上传中或下载中：环形进度条 + 中央百分比数字，完成后自动切换播放态；
 * - 发送方已上传或本地已有视频：中央白色播放按钮（点击拉起系统播放器）；
 * - 接收方未下载：中央白色下载按钮。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoMessageBubble(
    message: Message,
    isSelf: Boolean,
    uploadProgress: Int?,
    downloadProgress: Int?,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val att = message.attachment
    val localPath = att?.localPath
    val hasLocalVideo = !localPath.isNullOrBlank() && File(localPath).exists()
    // 上传或下载中优先展示实时环形进度
    val activeProgress = uploadProgress ?: downloadProgress
    // 发送方或本地已存在视频文件均直接进入可播放态
    val isReadyToPlay = isSelf || hasLocalVideo
    val durationLabel = remember(att?.durationMs) { formatDurationMmSs(att?.durationMs) }

    // 封面来源：优先本地封面路径或远程缩略图 URL，兜底从本地视频抽首帧
    val thumbLocal = att?.thumbnailUrl?.takeIf { !it.startsWith("http://") && !it.startsWith("https://") }
    val thumbRemote = att?.thumbnailUrl?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
    val coverBitmap = rememberAsyncBitmap(
        cacheKey = "vid:${message.messageId}:$thumbLocal:$thumbRemote:$localPath",
        localPath = thumbLocal,
        remoteUrl = thumbRemote,
        videoFallbackPath = if (hasLocalVideo) localPath else null
    )

    Box(
        modifier = Modifier
            .size(width = 196.dp, height = 152.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1C2422))
            .combinedClickable(onClick = onClick, onLongClick = onLongPress)
    ) {
        // 视频封面图层
        if (coverBitmap != null) {
            Image(
                bitmap = coverBitmap.asImageBitmap(),
                contentDescription = att?.fileName ?: "视频封面",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 底部半透明渐变遮罩，保证右下角时长可读性
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.55f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.58f)
                    )
                )
        )

        // 中央 48dp 三态圆形指示按钮
        if (activeProgress != null) {
            // 状态 1：上传中 / 下载中 -> 环形进度条 + 百分比
            AttachmentCircularProgressBadge(
                progress = activeProgress,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.40f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.92f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isReadyToPlay) {
                    // 状态 2：已就绪 -> 中央白色实心播放三角
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val path = Path().apply {
                            moveTo(size.width * 0.26f, size.height * 0.14f)
                            lineTo(size.width * 0.88f, size.height * 0.50f)
                            lineTo(size.width * 0.26f, size.height * 0.86f)
                            close()
                        }
                        drawPath(path = path, color = Color.White)
                    }
                } else {
                    // 状态 3：接收方未下载 -> 中央白色向下下载箭头
                    Canvas(modifier = Modifier.size(20.dp)) {
                        val stroke = 2.dp.toPx()
                        val cx = size.width / 2f
                        // 竖杆
                        drawLine(
                            color = Color.White,
                            start = Offset(cx, size.height * 0.16f),
                            end = Offset(cx, size.height * 0.68f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                        // 左右箭头翼
                        drawLine(
                            color = Color.White,
                            start = Offset(size.width * 0.28f, size.height * 0.48f),
                            end = Offset(cx, size.height * 0.70f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.White,
                            start = Offset(size.width * 0.72f, size.height * 0.48f),
                            end = Offset(cx, size.height * 0.70f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                        // 底部托盘横线
                        drawLine(
                            color = Color.White,
                            start = Offset(size.width * 0.22f, size.height * 0.85f),
                            end = Offset(size.width * 0.78f, size.height * 0.85f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        // 右下角格式化视频时长 M:SS
        Text(
            text = durationLabel,
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 8.dp, bottom = 6.dp)
        )
    }
}

/** 根据文件扩展名返回文档徽标短文本与配色 */
private fun resolveFileBadgeStyle(fileName: String): Pair<String, Color> {
    val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
    return when (ext) {
        "pdf" -> "PDF" to Color(0xFFD94848)
        "doc", "docx" -> "DOC" to Color(0xFF2B6CB0)
        "xls", "xlsx", "csv" -> "XLS" to Color(0xFF2F855A)
        "ppt", "pptx" -> "PPT" to Color(0xFFDD6B20)
        "zip", "rar", "7z", "tar", "gz" -> "ZIP" to EmKitColors.Amber
        "mp3", "m4a", "wav", "aac" -> "AUD" to EmKitColors.Indigo
        "md", "txt", "json", "kt", "swift", "ts", "js", "xml" -> ext.uppercase(Locale.US).take(3) to EmKitColors.Teal
        else -> (ext.uppercase(Locale.US).take(3).ifEmpty { "DOC" }) to EmKitColors.Brand
    }
}

/**
 * 微信风纯白圆角文件卡片：
 * 左侧 2 行文件名 + 格式化大小 + 收发方区分状态文案与实时进度条，右侧按扩展名着色的文档图标。
 * - 发送方：上传中 xx%（带进度条）/ 已上传 / 上传失败；
 * - 接收方：点击下载 / 下载中 xx%（带进度条）/ 已下载。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileMessageBubble(
    message: Message,
    isSelf: Boolean,
    uploadProgress: Int?,
    downloadProgress: Int?,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val att = message.attachment
    val fileName = att?.fileName?.takeIf { it.isNotBlank() } ?: "未知文件"
    val localPath = att?.localPath
    val isDownloaded = !isSelf && !localPath.isNullOrBlank() && File(localPath).exists()
    val sizeText = remember(att?.sizeBytes) { formatFileSize(att?.sizeBytes) }
    // 发送方跟踪上传进度，接收方跟踪下载进度
    val activeProgress = if (isSelf) uploadProgress else downloadProgress
    val statusText = if (isSelf) {
        when {
            uploadProgress != null -> "上传中 ${uploadProgress.coerceIn(0, 100)}%"
            message.status == MessageStatus.SENDING -> "上传中 0%"
            message.status == MessageStatus.FAILED -> "上传失败"
            else -> "已上传"
        }
    } else {
        when {
            downloadProgress != null -> "下载中 ${downloadProgress.coerceIn(0, 100)}%"
            isDownloaded -> "已下载"
            else -> "点击下载"
        }
    }
    val (extLabel, badgeColor) = remember(fileName) { resolveFileBadgeStyle(fileName) }

    Surface(
        color = EmKitColors.Surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.8.dp, EmKitColors.Line),
        modifier = Modifier
            .width(236.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fileName,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = EmKitColors.Ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "$sizeText · $statusText",
                    fontSize = 11.5.sp,
                    color = EmKitColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // 发送方上传中或接收方下载中均展示线性进度条
                if (activeProgress != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { activeProgress.coerceIn(0, 100) / 100f },
                        color = EmKitColors.Brand,
                        trackColor = EmKitColors.Line,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            // 右侧按扩展名着色的文档图标盒
            Box(
                modifier = Modifier
                    .size(width = 42.dp, height = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = extLabel,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 微信风语音条气泡：
 * 宽度随秒数弹性伸展 + Canvas 三道声波弧线（播放期间 1→2→3 逐级律动动画）+ 秒数 `3"`；
 * 上传中或下载中时实时展示进度百分比（如 `上传 45%` / `下载 60%`）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VoiceMessageBubble(
    message: Message,
    isSelf: Boolean,
    bubbleColor: Color,
    textColor: Color,
    bubbleShape: RoundedCornerShape,
    bubbleBorder: BorderStroke?,
    isPlaying: Boolean,
    uploadProgress: Int?,
    downloadProgress: Int?,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val durationSec = ((message.attachment?.durationMs ?: 1000) / 1000).coerceAtLeast(1)
    // 上传/下载中展示明确百分比文案，其余时间展示秒数
    val displayLabel = when {
        uploadProgress != null -> "上传 ${uploadProgress.coerceIn(0, 100)}%"
        downloadProgress != null -> "下载 ${downloadProgress.coerceIn(0, 100)}%"
        else -> "$durationSec\""
    }
    // 宽度随秒数弹性伸展（最小 92dp，进度态放宽至至少 118dp 防止文案截断，最大 220dp）
    val minWidth = if (uploadProgress != null || downloadProgress != null) 118f else 92f
    val bubbleWidth = (86f + durationSec.coerceAtMost(60) * 2.4f).coerceIn(minWidth, 220f).dp
    val waveColor = if (isSelf) Color.White else EmKitColors.Brand

    Surface(
        color = bubbleColor,
        shape = bubbleShape,
        border = bubbleBorder,
        modifier = Modifier
            .width(bubbleWidth)
            .height(40.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (isSelf) Arrangement.End else Arrangement.Start
        ) {
            if (isSelf) {
                Text(
                    text = displayLabel,
                    color = textColor,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(8.dp))
                VoiceWaveIndicator(
                    isSelf = true,
                    color = waveColor,
                    isPlaying = isPlaying
                )
            } else {
                VoiceWaveIndicator(
                    isSelf = false,
                    color = waveColor,
                    isPlaying = isPlaying
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = displayLabel,
                    color = textColor,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Canvas 绘制的三道声波弧线指示器：
 * 未播放时静态展示全部 3 道弧线；播放期间以 320ms 步进 1→2→3 逐级律动。
 */
@Composable
private fun VoiceWaveIndicator(
    isSelf: Boolean,
    color: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    var activeLevel by remember(isPlaying) { mutableIntStateOf(if (isPlaying) 1 else 3) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) {
            activeLevel = 3
            return@LaunchedEffect
        }
        var phase = 1
        while (true) {
            activeLevel = phase
            delay(320)
            phase = if (phase >= 3) 1 else phase + 1
        }
    }

    Canvas(modifier = modifier.size(18.dp)) {
        val strokeWidth = 1.8.dp.toPx()
        val cy = size.height / 2f
        // 发送方声波从右向左扩散，接收方声波从左向右扩散
        val originX = if (isSelf) size.width * 0.86f else size.width * 0.14f
        val startAngle = if (isSelf) 138f else -42f
        val sweepAngle = 84f

        // 第 1 道（内侧圆点/小弧）
        if (activeLevel >= 1) {
            drawCircle(
                color = color,
                radius = 1.8.dp.toPx(),
                center = Offset(originX, cy)
            )
        }
        // 第 2 道（中弧）
        if (activeLevel >= 2) {
            val r2 = size.width * 0.34f
            drawArc(
                color = color,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(originX - r2, cy - r2),
                size = Size(r2 * 2f, r2 * 2f),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        // 第 3 道（外弧）
        if (activeLevel >= 3) {
            val r3 = size.width * 0.62f
            drawArc(
                color = color,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(originX - r3, cy - r3),
                size = Size(r3 * 2f, r3 * 2f),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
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

/** 异步加载并缓存本地/远程图片或本地视频首帧 */
@Composable
private fun rememberAsyncBitmap(
    cacheKey: String,
    localPath: String?,
    remoteUrl: String?,
    videoFallbackPath: String?
): Bitmap? {
    var bitmap by remember(cacheKey) { mutableStateOf(MediaBitmapCache.get(cacheKey)) }
    LaunchedEffect(cacheKey) {
        if (bitmap != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            loadMediaBitmap(localPath, remoteUrl, videoFallbackPath)
        }
        if (loaded != null) {
            MediaBitmapCache.put(cacheKey, loaded)
            bitmap = loaded
        }
    }
    return bitmap
}

/** 在后台线程依次尝试本地图片 -> 远程 URL -> 本地视频首帧解码 */
private fun loadMediaBitmap(
    localPath: String?,
    remoteUrl: String?,
    videoFallbackPath: String?
): Bitmap? {
    if (!localPath.isNullOrBlank() && File(localPath).exists()) {
        decodeSampledBitmap(localPath, 480)?.let { return it }
    }
    if (!remoteUrl.isNullOrBlank() && (remoteUrl.startsWith("http://") || remoteUrl.startsWith("https://"))) {
        try {
            val conn = (URL(remoteUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = true
            }
            conn.inputStream.use { stream ->
                val bytes = stream.readBytes()
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 480 || bounds.outHeight / sample > 480) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)?.let { return it }
            }
        } catch (_: Exception) {
            // 忽略网络拉取异常，继续尝试兜底方案
        }
    }
    if (!videoFallbackPath.isNullOrBlank() && File(videoFallbackPath).exists()) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(videoFallbackPath)
            retriever.getFrameAtTime(0)?.let { return it }
        } catch (_: Exception) {
            // 忽略抽帧异常
        } finally {
            runCatching { retriever.release() }
        }
    }
    return null
}

/** 根据文件名推断 MIME 类型 */
private fun guessMimeType(fileNameOrPath: String): String {
    val ext = fileNameOrPath.substringAfterLast('.', "").lowercase(Locale.US)
    return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
}

/** 通过内置 FileProvider 拉起系统播放器或文档查看器打开本地附件 */
private fun openLocalFileWithSystem(context: Context, localPath: String, mimeType: String) {
    val file = File(localPath)
    if (!file.exists()) {
        EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("error", "本地文件不存在"))
        return
    }
    try {
        val authority = "${context.packageName}.emkit.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("info", "暂无可打开此文件的系统应用"))
    }
}
