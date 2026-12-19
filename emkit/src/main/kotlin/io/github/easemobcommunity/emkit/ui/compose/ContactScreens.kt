package io.github.easemobcommunity.emkit.ui.compose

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.easemobcommunity.emkit.catalog.ContactAcceptRequestInput
import io.github.easemobcommunity.emkit.catalog.ContactDeclineRequestInput
import io.github.easemobcommunity.emkit.catalog.ContactRemoveInput
import io.github.easemobcommunity.emkit.catalog.ContactRequestStatus
import io.github.easemobcommunity.emkit.catalog.ContactSendRequestInput
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.User
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import kotlinx.coroutines.launch

/**
 * 通讯录页面：包含好友申请入口、群聊入口、联系人列表以及添加好友弹窗。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactListScreen(
    onContactClick: (User) -> Unit,
    onRequestsClick: () -> Unit,
    onGroupsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contacts by DataLayer.contacts.collectAsState()
    val requests by DataLayer.contactRequests.collectAsState()
    val pendingCount = requests.count { it.status == ContactRequestStatus.PENDING }
    val scope = rememberCoroutineScope()

    var showAddDialog by remember { mutableStateOf(false) }
    var targetUserId by remember { mutableStateOf("") }
    var reasonText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (EmKit.hasOp(Ops.contactLoadList)) {
            runCatching { EmKit.run(Ops.contactLoadList, Unit) }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("通讯录") },
                actions = {
                    TextButton(onClick = { showAddDialog = true }) { Text("加好友") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 好友申请入口
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onRequestsClick)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("新的朋友", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    if (pendingCount > 0) {
                        Text(
                            text = "$pendingCount 条待处理",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp)
            }

            // 群聊列表入口
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onGroupsClick)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("群聊", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                }
                HorizontalDivider(thickness = 0.5.dp)
            }

            if (contacts.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("暂无联系人", color = MaterialTheme.colorScheme.secondary)
                    }
                }
            } else {
                items(items = contacts, key = { it.userId }) { user ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onContactClick(user) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EmAvatar(label = user.nickname ?: user.userId, size = 40.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = user.nickname ?: user.userId,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            if (user.nickname != null && user.nickname != user.userId) {
                                Text(
                                    text = user.userId,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp)
                }
            }
        }
    }

    // 添加好友弹窗
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("添加好友") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetUserId,
                        onValueChange = { targetUserId = it },
                        label = { Text("对方用户 ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { reasonText = it },
                        label = { Text("申请附言（可选）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val uid = targetUserId.trim()
                    if (uid.isNotEmpty()) {
                        showAddDialog = false
                        val reason = reasonText.trim().ifEmpty { null }
                        targetUserId = ""
                        reasonText = ""
                        scope.launch {
                            runCatching {
                                EmKit.run(Ops.contactSendRequest, ContactSendRequestInput(uid, reason))
                            }
                        }
                    }
                }) { Text("发送申请") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("取消") }
            }
        )
    }
}

/**
 * 好友申请列表页面：支持同意与拒绝操作。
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
        topBar = {
            TopAppBar(
                title = { Text("好友申请") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("返回") }
                }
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
                Text("暂无好友申请", color = MaterialTheme.colorScheme.secondary)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(items = requests, key = { it.userId }) { req ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EmAvatar(label = req.nickname ?: req.userId, size = 40.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.nickname ?: req.userId, fontWeight = FontWeight.Medium)
                            if (!req.reason.isNullOrEmpty()) {
                                Text(
                                    text = req.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        when (req.status) {
                            ContactRequestStatus.PENDING -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = {
                                        scope.launch {
                                            runCatching {
                                                EmKit.run(Ops.contactAcceptRequest, ContactAcceptRequestInput(req.userId))
                                            }
                                        }
                                    }) { Text("同意") }
                                    TextButton(onClick = {
                                        scope.launch {
                                            runCatching {
                                                EmKit.run(Ops.contactDeclineRequest, ContactDeclineRequestInput(req.userId))
                                            }
                                        }
                                    }) { Text("拒绝") }
                                }
                            }
                            ContactRequestStatus.ACCEPTED -> Text("已同意", color = MaterialTheme.colorScheme.secondary)
                            ContactRequestStatus.DECLINED -> Text("已拒绝", color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp)
                }
            }
        }
    }
}

/**
 * 用户资料页：展示头像、昵称、用户 ID，提供发消息、加好友与删除好友入口。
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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("用户资料") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("返回") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EmAvatar(label = user.nickname ?: user.userId, size = 72.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = user.nickname ?: user.userId,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "ID: ${user.userId}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = { onSendMessage(userId) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("发消息")
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (isContact) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            runCatching {
                                EmKit.run(Ops.contactRemove, ContactRemoveInput(userId))
                                onBack()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("删除好友", color = MaterialTheme.colorScheme.error)
                }
            } else {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            runCatching {
                                EmKit.run(Ops.contactSendRequest, ContactSendRequestInput(userId, "你好，请求添加好友"))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("加好友")
                }
            }
        }
    }
}
