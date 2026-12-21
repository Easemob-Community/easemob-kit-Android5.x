package io.github.easemobcommunity.emkit.ui.compose

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.catalog.ForwardTarget
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageDownloadCombineInput
import io.github.easemobcommunity.emkit.catalog.MessageForwardCombineInput
import io.github.easemobcommunity.emkit.catalog.MessageForwardInput
import io.github.easemobcommunity.emkit.catalog.MessageLoadPinnedInput
import io.github.easemobcommunity.emkit.catalog.MessageReportInput
import io.github.easemobcommunity.emkit.catalog.MessageUnpinInput
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import kotlinx.coroutines.launch

/**
 * 会话置顶消息列表页（PageIds.PINNED_MESSAGES）。
 * 支持查看全部置顶消息、点击回跳原消息以及一键取消置顶。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinnedMessagesScreen(
    conversationId: String,
    conversationType: ConversationType,
    onBack: () -> Unit = {},
    onLocateMessage: (messageId: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pinnedMap by DataLayer.pinnedMessages.collectAsState()
    val users by DataLayer.users.collectAsState()
    val pinnedList = pinnedMap[conversationId].orEmpty()
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }

    // 进入页面时从服务端同步最新置顶消息列表
    LaunchedEffect(conversationId) {
        if (EmKit.hasOp(Ops.messageLoadPinned)) {
            loading = true
            runCatching {
                EmKit.run(Ops.messageLoadPinned, MessageLoadPinnedInput(conversationId, conversationType))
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
                            text = "置顶消息 (${pinnedList.size})",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmKitColors.Ink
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
        if (loading && pinnedList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = EmKitColors.Brand, modifier = Modifier.size(28.dp))
            }
        } else if (pinnedList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("暂无置顶消息", color = EmKitColors.Muted, fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = pinnedList, key = { it.messageId }) { pinInfo ->
                    val msg = DataLayer.findMessage(pinInfo.messageId)
                    val senderId = msg?.from ?: pinInfo.operatorId
                    val senderName = users[senderId]?.nickname ?: senderId.ifBlank { "成员" }
                    val operatorName = users[pinInfo.operatorId]?.nickname ?: pinInfo.operatorId

                    Surface(
                        color = EmKitColors.Surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.5.dp, EmKitColors.Line),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onLocateMessage(pinInfo.messageId)
                                onBack()
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = senderName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmKitColors.Ink
                                )
                                Text(
                                    text = formatEpochSeconds(pinInfo.pinnedAt),
                                    fontSize = 11.sp,
                                    color = EmKitColors.Muted
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = msg?.toPreviewSummary() ?: "[消息 ID: ${pinInfo.messageId}]",
                                fontSize = 14.sp,
                                color = EmKitColors.Ink,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (operatorName.isNotBlank()) "由 $operatorName 置顶" else "已置顶",
                                    fontSize = 11.sp,
                                    color = EmKitColors.Muted
                                )
                                TextButton(
                                    onClick = {
                                        scope.launch {
                                            runCatching {
                                                EmKit.run(Ops.messageUnpin, MessageUnpinInput(pinInfo.messageId))
                                            }.onFailure { err ->
                                                EmKit.emitEvent(
                                                    EventNames.FEEDBACK,
                                                    FeedbackPayload("error", "取消置顶失败：${err.message}")
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Text("取消置顶", fontSize = 12.sp, color = EmKitColors.Badge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 合并转发聊天记录详情页（PageIds.COMBINE_DETAIL）。
 * 自动调用 Ops.messageDownloadCombine 下载并解析原始消息列表展示。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CombineDetailScreen(
    messageId: String,
    title: String = "聊天记录",
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val users by DataLayer.users.collectAsState()
    var messages by remember { mutableStateOf<List<Message>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(messageId) {
        loading = true
        errorMsg = null
        runCatching {
            EmKit.run(Ops.messageDownloadCombine, MessageDownloadCombineInput(messageId))
        }.onSuccess { out ->
            messages = out.messages
        }.onFailure { err ->
            errorMsg = err.message ?: "加载聊天记录失败"
        }
        loading = false
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EmKitColors.Background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = title.ifBlank { "聊天记录" },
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
            loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = EmKitColors.Brand, modifier = Modifier.size(28.dp))
                }
            }
            errorMsg != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = errorMsg.orEmpty(), color = EmKitColors.Muted, fontSize = 14.sp)
                }
            }
            messages.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "暂无聊天记录内容", color = EmKitColors.Muted, fontSize = 14.sp)
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items = messages, key = { it.messageId }) { item ->
                        val senderName = users[item.from]?.nickname ?: item.from
                        Surface(
                            color = EmKitColors.Surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.5.dp, EmKitColors.Line),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                EmAvatar(
                                    label = senderName,
                                    size = 34.dp,
                                    avatarUrl = users[item.from]?.avatarUrl
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = senderName,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = EmKitColors.Ink
                                        )
                                        Text(
                                            text = formatChatTimeDivider(item.timestamp),
                                            fontSize = 11.sp,
                                            color = EmKitColors.Muted
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = item.toPreviewSummary(),
                                        fontSize = 14.sp,
                                        color = EmKitColors.Ink,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 转发目标候选项（统一会话、联系人与群组） */
private data class ForwardCandidate(
    val id: String,
    val type: ConversationType,
    val name: String
)

/**
 * 选择转发目标会话页（PageIds.FORWARD_TARGET）。
 * 支持单条转发、多选逐条转发与合并转发，可勾选多个联系人或群组。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForwardTargetScreen(
    messageIds: List<String>,
    isCombine: Boolean = false,
    combineTitle: String = "聊天记录",
    combineSummary: String = "",
    onBack: () -> Unit = {},
    onForwarded: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val conversations by DataLayer.conversations.collectAsState()
    val contacts by DataLayer.contacts.collectAsState()
    val groups by DataLayer.groups.collectAsState()
    val users by DataLayer.users.collectAsState()
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var sending by remember { mutableStateOf(false) }

    // 合并最近会话、联系人与群组，按 type:id 去重
    val candidates = remember(conversations, contacts, groups, users) {
        val map = LinkedHashMap<String, ForwardCandidate>()
        conversations.forEach { c ->
            val key = "${c.type.value}:${c.conversationId}"
            val label = c.name ?: users[c.conversationId]?.nickname ?: c.conversationId
            map[key] = ForwardCandidate(c.conversationId, c.type, label)
        }
        contacts.forEach { u ->
            val key = "${ConversationType.SINGLE.value}:${u.userId}"
            if (!map.containsKey(key)) {
                map[key] = ForwardCandidate(u.userId, ConversationType.SINGLE, u.nickname ?: u.userId)
            }
        }
        groups.forEach { g ->
            val key = "${ConversationType.GROUP.value}:${g.groupId}"
            if (!map.containsKey(key)) {
                map[key] = ForwardCandidate(g.groupId, ConversationType.GROUP, g.name ?: g.groupId)
            }
        }
        map.values.toList()
    }

    val filtered = remember(candidates, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) candidates
        else candidates.filter { it.name.lowercase().contains(q) || it.id.lowercase().contains(q) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EmKitColors.Background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = if (isCombine) "合并转发 (${messageIds.size}条)" else "选择转发目标",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmKitColors.Ink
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
                    actions = {
                        TextButton(
                            enabled = selectedKeys.isNotEmpty() && !sending,
                            onClick = {
                                val targets = candidates.filter { "${it.type.value}:${it.id}" in selectedKeys }
                                    .map { ForwardTarget(it.id, it.type) }
                                if (targets.isEmpty()) return@TextButton
                                sending = true
                                scope.launch {
                                    runCatching {
                                        if (isCombine) {
                                            EmKit.run(
                                                Ops.messageForwardCombine,
                                                MessageForwardCombineInput(
                                                    messageIds = messageIds,
                                                    targets = targets,
                                                    title = combineTitle.ifBlank { "聊天记录" },
                                                    summary = combineSummary.ifBlank { "共 ${messageIds.size} 条聊天记录" }
                                                )
                                            )
                                        } else {
                                            EmKit.run(
                                                Ops.messageForward,
                                                MessageForwardInput(
                                                    messageIds = messageIds,
                                                    targets = targets
                                                )
                                            )
                                        }
                                    }.onSuccess {
                                        EmKit.emitEvent(
                                            EventNames.FEEDBACK,
                                            FeedbackPayload("info", "已转发至 ${targets.size} 个会话")
                                        )
                                        onForwarded()
                                        onBack()
                                    }.onFailure { err ->
                                        EmKit.emitEvent(
                                            EventNames.FEEDBACK,
                                            FeedbackPayload("error", "转发失败：${err.message}")
                                        )
                                    }
                                    sending = false
                                }
                            }
                        ) {
                            Text(
                                text = if (sending) "发送中..." else "发送(${selectedKeys.size})",
                                color = if (selectedKeys.isNotEmpty() && !sending) EmKitColors.Brand else EmKitColors.Muted,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = EmKitColors.Surface)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmKitColors.Surface)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    EmSearchBar(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "搜索联系人或群聊"
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)
            }
        }
    ) { padding ->
        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("暂无可选转发目标", color = EmKitColors.Muted, fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(items = filtered, key = { "${it.type.value}:${it.id}" }) { item ->
                    val key = "${item.type.value}:${item.id}"
                    val checked = key in selectedKeys
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(EmKitColors.Surface)
                            .clickable {
                                selectedKeys = if (checked) selectedKeys - key else selectedKeys + key
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                selectedKeys = if (checked) selectedKeys - key else selectedKeys + key
                            },
                            colors = CheckboxDefaults.colors(checkedColor = EmKitColors.Brand)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        EmAvatar(label = item.name, size = 40.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = EmKitColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (item.type == ConversationType.GROUP) "群聊 · ${item.id}" else "单聊 · ${item.id}",
                                fontSize = 12.sp,
                                color = EmKitColors.Muted
                            )
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = EmKitColors.Line,
                        modifier = Modifier.padding(start = 72.dp)
                    )
                }
            }
        }
    }
}

/** 举报消息预设分类标签 */
private val ReportTags = listOf(
    "spam" to "垃圾广告 / 骚扰",
    "porn" to "色情低俗",
    "fraud" to "欺诈 / 违法违规",
    "abuse" to "人身攻击 / 辱骂",
    "political" to "涉政敏感信息",
    "other" to "其他原因"
)

/**
 * 举报消息原因选择页（PageIds.REPORT_MESSAGE）。
 * 选择举报分类并填写补充说明后调用 Ops.messageReport 提交。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportMessageScreen(
    messageId: String,
    onBack: () -> Unit = {},
    onReported: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var selectedTag by remember { mutableStateOf(ReportTags.first().first) }
    var reason by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EmKitColors.Background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "举报消息",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmKitColors.Ink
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "请选择举报原因",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = EmKitColors.Ink
            )
            Surface(
                color = EmKitColors.Surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.5.dp, EmKitColors.Line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    ReportTags.forEachIndexed { idx, (tag, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedTag = tag }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedTag == tag,
                                onClick = { selectedTag = tag },
                                colors = RadioButtonDefaults.colors(selectedColor = EmKitColors.Brand)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = label, fontSize = 14.sp, color = EmKitColors.Ink)
                        }
                        if (idx < ReportTags.lastIndex) {
                            HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text("补充说明（选填）") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.weight(1f))

            Button(
                enabled = !submitting,
                onClick = {
                    submitting = true
                    scope.launch {
                        runCatching {
                            EmKit.run(
                                Ops.messageReport,
                                MessageReportInput(
                                    messageId = messageId,
                                    tag = selectedTag,
                                    reason = reason.trim().ifBlank { null }
                                )
                            )
                        }.onSuccess {
                            onReported()
                            onBack()
                        }.onFailure { err ->
                            EmKit.emitEvent(
                                EventNames.FEEDBACK,
                                FeedbackPayload("error", "举报失败：${err.message}")
                            )
                        }
                        submitting = false
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmKitColors.Brand,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text(if (submitting) "提交中..." else "提交举报", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}
