package io.github.easemobcommunity.emkit.ui.compose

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import io.github.easemobcommunity.emkit.catalog.ContactAcceptRequestInput
import io.github.easemobcommunity.emkit.catalog.ContactDeclineRequestInput
import io.github.easemobcommunity.emkit.catalog.ContactRemoveInput
import io.github.easemobcommunity.emkit.catalog.ContactRequestStatus
import io.github.easemobcommunity.emkit.catalog.ContactSearchUserInput
import io.github.easemobcommunity.emkit.catalog.ContactSendRequestInput
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.User
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import kotlinx.coroutines.launch

/**
 * 通讯录页面（对齐设计稿规范）：
 * 顶部搜索框 + 「新的朋友」（带未读红点）与「我的群聊」彩色图标入口 + 好友列表 + 跳转添加好友页。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactListScreen(
    onContactClick: (User) -> Unit,
    onRequestsClick: () -> Unit,
    onGroupsClick: () -> Unit,
    onAddContactClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val contacts by DataLayer.contacts.collectAsState()
    val requests by DataLayer.contactRequests.collectAsState()
    val pendingCount = requests.count { it.status == ContactRequestStatus.PENDING }

    // 顶部搜索关键词
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (EmKit.hasOp(Ops.contactLoadList)) {
            runCatching { EmKit.run(Ops.contactLoadList, Unit) }
        }
    }

    // 按关键词本地过滤联系人
    val filteredContacts = remember(contacts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) contacts
        else contacts.filter { u ->
            u.userId.lowercase().contains(q) || (u.nickname?.lowercase()?.contains(q) == true)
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
                            text = "通讯录",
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
                        IconButton(onClick = onAddContactClick) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "添加好友",
                                tint = EmKitColors.Ink,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    EmSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "搜索联系人"
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 功能入口区（新的朋友 + 我的群聊）
            item {
                Column(modifier = Modifier.background(EmKitColors.Surface)) {
                    // 新的朋友入口（琥珀色圆角图标 + 未读红点）
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onRequestsClick)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmKitColors.Amber),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "新的朋友",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = EmKitColors.Ink,
                            modifier = Modifier.weight(1f)
                        )
                        if (pendingCount > 0) {
                            EmUnreadBadge(count = pendingCount)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(">", color = EmKitColors.Muted, fontSize = 14.sp)
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = EmKitColors.Line,
                        modifier = Modifier.padding(start = 68.dp)
                    )
                    // 我的群聊入口（翡翠绿圆角图标）
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onGroupsClick)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmKitColors.Brand),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "群",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "我的群聊",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = EmKitColors.Ink,
                            modifier = Modifier.weight(1f)
                        )
                        Text(">", color = EmKitColors.Muted, fontSize = 14.sp)
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)
                // 分组标题
                Text(
                    text = "好友 (${filteredContacts.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = EmKitColors.Muted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            if (filteredContacts.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) "暂无好友，点击右上角「+」搜索添加" else "未找到匹配的联系人",
                            color = EmKitColors.Muted,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                items(items = filteredContacts, key = { it.userId }) { user ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(EmKitColors.Surface)
                            .clickable { onContactClick(user) }
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EmAvatar(label = user.nickname ?: user.userId, size = 40.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.nickname ?: user.userId,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = EmKitColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (user.nickname != null && user.nickname != user.userId) {
                                Text(
                                    text = "ID: ${user.userId}",
                                    fontSize = 12.sp,
                                    color = EmKitColors.Muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = EmKitColors.Line,
                        modifier = Modifier.padding(start = 68.dp)
                    )
                }
            }
        }
    }
}

/**
 * 添加好友页面：调用 Ops.contactSearchUser（可由宿主 override 对接 server-demo 真模糊搜索）
 * 展示候选用户列表，支持输入附言发送好友申请。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddContactScreen(
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val contacts by DataLayer.contacts.collectAsState()
    val scope = rememberCoroutineScope()

    var keyword by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var hasSearched by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<User>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var sentUserIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    // 申请附言弹窗目标用户
    var pendingAddUser by remember { mutableStateOf<User?>(null) }
    var reasonText by remember { mutableStateOf("你好，请求添加好友") }

    // 触发搜索
    fun performSearch() {
        val q = keyword.trim()
        if (q.isEmpty()) return
        searching = true
        errorMsg = null
        hasSearched = true
        scope.launch {
            runCatching {
                EmKit.run(Ops.contactSearchUser, ContactSearchUserInput(keyword = q))
            }.onSuccess { out ->
                searching = false
                results = out.items
            }.onFailure { err ->
                searching = false
                results = emptyList()
                errorMsg = err.message ?: "搜索失败，请稍后重试"
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EmKitColors.Background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "添加好友",
                        fontSize = 18.sp,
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
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 搜索输入栏 + 搜索按钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmKitColors.Surface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EmSearchBar(
                    query = keyword,
                    onQueryChange = { keyword = it },
                    placeholder = "输入用户名或昵称搜索",
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { performSearch() },
                    enabled = keyword.isNotBlank() && !searching,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmKitColors.Brand,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Text("搜索", fontSize = 14.sp)
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)

            when {
                searching -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = EmKitColors.Brand)
                    }
                }
                errorMsg != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(errorMsg!!, color = EmKitColors.Badge, fontSize = 14.sp)
                    }
                }
                hasSearched && results.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("未找到匹配的用户", color = EmKitColors.Muted, fontSize = 14.sp)
                    }
                }
                !hasSearched -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("输入对方用户名或昵称后点击搜索", color = EmKitColors.Muted, fontSize = 14.sp)
                    }
                }
                else -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(items = results, key = { it.userId }) { user ->
                            val isFriend = contacts.any { it.userId == user.userId }
                            val isSent = sentUserIds.contains(user.userId)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(EmKitColors.Surface)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EmAvatar(label = user.nickname ?: user.userId, size = 42.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.nickname ?: user.userId,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = EmKitColors.Ink
                                    )
                                    Text(
                                        text = "ID: ${user.userId}",
                                        fontSize = 12.sp,
                                        color = EmKitColors.Muted
                                    )
                                }
                                when {
                                    isFriend -> Text("已是好友", fontSize = 12.sp, color = EmKitColors.Muted)
                                    isSent -> Text("已发送", fontSize = 12.sp, color = EmKitColors.Brand)
                                    else -> Button(
                                        onClick = {
                                            reasonText = "你好，请求添加好友"
                                            pendingAddUser = user
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmKitColors.Brand,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("添加", fontSize = 13.sp)
                                    }
                                }
                            }
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = EmKitColors.Line,
                                modifier = Modifier.padding(start = 70.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // 输入附言发送好友申请弹窗
    pendingAddUser?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingAddUser = null },
            containerColor = EmKitColors.Surface,
            title = {
                Text(
                    text = "添加 ${target.nickname ?: target.userId}",
                    color = EmKitColors.Ink,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                OutlinedTextField(
                    value = reasonText,
                    onValueChange = { reasonText = it },
                    label = { Text("申请附言") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val reason = reasonText.trim().ifEmpty { null }
                    pendingAddUser = null
                    scope.launch {
                        runCatching {
                            EmKit.run(Ops.contactSendRequest, ContactSendRequestInput(target.userId, reason))
                        }.onSuccess {
                            sentUserIds = sentUserIds + target.userId
                            EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("info", "好友申请已发送"))
                        }.onFailure { err ->
                            EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("error", "发送失败：${err.message}"))
                        }
                    }
                }) {
                    Text("发送申请", color = EmKitColors.Brand, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAddUser = null }) {
                    Text("取消", color = EmKitColors.Muted)
                }
            }
        )
    }
}

/**
 * 好友申请列表页面：每条直接展示完整附言以及「同意 / 拒绝」按钮。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactRequestListScreen(
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val requests by DataLayer.contactRequests.collectAsState()
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EmKitColors.Background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "新的朋友",
                        fontSize = 18.sp,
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
        }
    ) { padding ->
        if (requests.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("暂无好友申请", color = EmKitColors.Muted, fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items = requests, key = { it.userId }) { req ->
                    Surface(
                        color = EmKitColors.Surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.5.dp, EmKitColors.Line),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                EmAvatar(label = req.nickname ?: req.userId, size = 44.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = req.nickname ?: req.userId,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmKitColors.Ink
                                    )
                                    Text(
                                        text = "ID: ${req.userId}",
                                        fontSize = 12.sp,
                                        color = EmKitColors.Muted
                                    )
                                }
                                when (req.status) {
                                    ContactRequestStatus.ACCEPTED -> Text(
                                        text = "已同意",
                                        fontSize = 12.sp,
                                        color = EmKitColors.Brand,
                                        fontWeight = FontWeight.Medium
                                    )
                                    ContactRequestStatus.DECLINED -> Text(
                                        text = "已拒绝",
                                        fontSize = 12.sp,
                                        color = EmKitColors.Muted
                                    )
                                    ContactRequestStatus.PENDING -> Unit
                                }
                            }
                            // 完整展示申请附言
                            if (!req.reason.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(EmKitColors.Background)
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "附言：${req.reason}",
                                        fontSize = 13.sp,
                                        color = EmKitColors.Ink
                                    )
                                }
                            }
                            if (req.status == ContactRequestStatus.PENDING) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    EmKit.run(
                                                        Ops.contactAcceptRequest,
                                                        ContactAcceptRequestInput(req.userId)
                                                    )
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmKitColors.Brand,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                    ) {
                                        Text("同意", fontSize = 14.sp)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    EmKit.run(
                                                        Ops.contactDeclineRequest,
                                                        ContactDeclineRequestInput(req.userId)
                                                    )
                                                }
                                            }
                                        },
                                        border = BorderStroke(1.dp, EmKitColors.Line),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                    ) {
                                        Text("拒绝", fontSize = 14.sp, color = EmKitColors.Muted)
                                    }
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
 * 用户资料页：展示圆角头像、昵称、用户 ID，提供发消息、加好友与带二次确认的删除好友。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    userId: String,
    onBack: () -> Unit = {},
    onSendMessage: (userId: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val users by DataLayer.users.collectAsState()
    val contacts by DataLayer.contacts.collectAsState()
    val user = users[userId] ?: User(userId = userId)
    val isContact = contacts.any { it.userId == userId }
    val scope = rememberCoroutineScope()

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAddReasonDialog by remember { mutableStateOf(false) }
    var addReason by remember { mutableStateOf("你好，请求添加好友") }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EmKitColors.Background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "用户资料",
                        fontSize = 18.sp,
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
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 纯白资料卡片
            Surface(
                color = EmKitColors.Surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.5.dp, EmKitColors.Line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EmAvatar(label = user.nickname ?: user.userId, size = 64.dp)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = user.nickname ?: user.userId,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmKitColors.Ink
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "环信 ID: ${user.userId}",
                            fontSize = 13.sp,
                            color = EmKitColors.Muted
                        )
                    }
                }
            }

            // 操作按钮区
            Button(
                onClick = { onSendMessage(userId) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmKitColors.Brand,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text("发消息", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }

            if (isContact) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    border = BorderStroke(1.dp, EmKitColors.Badge.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("删除好友", color = EmKitColors.Badge, fontSize = 15.sp)
                }
            } else {
                OutlinedButton(
                    onClick = { showAddReasonDialog = true },
                    border = BorderStroke(1.dp, EmKitColors.Brand),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("添加好友", color = EmKitColors.Brand, fontSize = 15.sp)
                }
            }
        }
    }

    // 删除好友二次确认弹窗
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = EmKitColors.Surface,
            title = { Text("删除好友", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = { Text("确认将「${user.nickname ?: user.userId}」从好友列表中删除吗？", color = EmKitColors.Muted) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    scope.launch {
                        runCatching {
                            EmKit.run(Ops.contactRemove, ContactRemoveInput(userId))
                            onBack()
                        }
                    }
                }) {
                    Text("删除", color = EmKitColors.Badge, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消", color = EmKitColors.Muted)
                }
            }
        )
    }

    // 加好友附言弹窗
    if (showAddReasonDialog) {
        AlertDialog(
            onDismissRequest = { showAddReasonDialog = false },
            containerColor = EmKitColors.Surface,
            title = { Text("发送好友申请", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = addReason,
                    onValueChange = { addReason = it },
                    label = { Text("申请附言") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showAddReasonDialog = false
                    scope.launch {
                        runCatching {
                            EmKit.run(
                                Ops.contactSendRequest,
                                ContactSendRequestInput(userId, addReason.trim().ifEmpty { null })
                            )
                            EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("info", "好友申请已发送"))
                        }
                    }
                }) {
                    Text("发送", color = EmKitColors.Brand, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddReasonDialog = false }) {
                    Text("取消", color = EmKitColors.Muted)
                }
            }
        )
    }
}
