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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeatureIds
import io.github.easemobcommunity.emkit.catalog.FeatureUnavailablePayload
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.catalog.Group
import io.github.easemobcommunity.emkit.catalog.GroupAddMembersInput
import io.github.easemobcommunity.emkit.catalog.GroupCreateInput
import io.github.easemobcommunity.emkit.catalog.GroupDestroyInput
import io.github.easemobcommunity.emkit.catalog.GroupFetchInfoInput
import io.github.easemobcommunity.emkit.catalog.GroupLeaveInput
import io.github.easemobcommunity.emkit.catalog.GroupLoadJoinedInput
import io.github.easemobcommunity.emkit.catalog.GroupLoadMembersInput
import io.github.easemobcommunity.emkit.catalog.GroupMember
import io.github.easemobcommunity.emkit.catalog.GroupMemberRole
import io.github.easemobcommunity.emkit.catalog.GroupRemoveMembersInput
import io.github.easemobcommunity.emkit.catalog.GroupSetAdminInput
import io.github.easemobcommunity.emkit.catalog.GroupTransferOwnerInput
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.PageIds
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import kotlinx.coroutines.launch

/**
 * 群组列表页（「我的群聊」）：展示已加入群聊，并提供右上角发起群聊入口。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupListScreen(
    onGroupClick: (Group) -> Unit,
    onBack: (() -> Unit)? = null,
    onCreateGroupClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val groups by DataLayer.groups.collectAsState()
    var showInlineCreate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (EmKit.hasOp(Ops.groupLoadJoined)) {
            runCatching { EmKit.run(Ops.groupLoadJoined, GroupLoadJoinedInput()) }
        }
    }

    if (showInlineCreate) {
        CreateGroupScreen(
            onBack = { showInlineCreate = false },
            onGroupCreated = { group ->
                showInlineCreate = false
                onGroupClick(group)
            },
            modifier = modifier
        )
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EmKitColors.Background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "我的群聊",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EmKitColors.Ink
                    )
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = EmKitColors.Ink
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (onCreateGroupClick != null) onCreateGroupClick() else showInlineCreate = true
                    }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "发起群聊",
                            tint = EmKitColors.Ink
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = EmKitColors.Surface)
            )
        }
    ) { padding ->
        if (groups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("暂无群聊，点击右上角「+」发起群聊", color = EmKitColors.Muted, fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(items = groups, key = { it.groupId }) { group ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(EmKitColors.Surface)
                            .clickable { onGroupClick(group) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EmAvatar(label = group.name ?: group.groupId, size = 44.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = group.name ?: group.groupId,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = EmKitColors.Ink
                            )
                            Text(
                                text = "${group.memberCount} 人 · ID: ${group.groupId}",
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

/**
 * 发起群聊页：群名称输入 + 勾选好友多选列表 + 可选手动补充成员 ID。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateGroupScreen(
    onBack: () -> Unit = {},
    onGroupCreated: (Group) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val contacts by DataLayer.contacts.collectAsState()
    val scope = rememberCoroutineScope()

    var groupName by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var extraMemberIds by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }

    // 进入页面时刷新好友列表
    LaunchedEffect(Unit) {
        if (EmKit.hasOp(Ops.contactLoadList)) {
            runCatching { EmKit.run(Ops.contactLoadList, Unit) }
        }
    }

    val filteredContacts = remember(contacts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) contacts
        else contacts.filter { u ->
            u.userId.lowercase().contains(q) || (u.nickname?.lowercase()?.contains(q) == true)
        }
    }

    val manualIds = remember(extraMemberIds) {
        extraMemberIds.split(",", "，", " ").map { it.trim() }.filter { it.isNotEmpty() }
    }
    val allSelectedIds = remember(selectedIds, manualIds) { (selectedIds + manualIds).toList() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EmKitColors.Background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "发起群聊",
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
        },
        bottomBar = {
            Surface(
                color = EmKitColors.Surface,
                shadowElevation = 2.dp
            ) {
                Column {
                    HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)
                    Button(
                        enabled = groupName.isNotBlank() && !creating,
                        onClick = {
                            val name = groupName.trim()
                            if (name.isEmpty()) return@Button
                            creating = true
                            scope.launch {
                                runCatching {
                                    val out = EmKit.run(
                                        Ops.groupCreate,
                                        GroupCreateInput(
                                            name = name,
                                            description = null,
                                            memberIds = allSelectedIds,
                                            allowMemberInvite = true
                                        )
                                    )
                                    DataLayer.groups.value.find { it.groupId == out.groupId }
                                        ?: Group(
                                            groupId = out.groupId,
                                            name = name,
                                            memberCount = allSelectedIds.size + 1
                                        )
                                }.onSuccess { group ->
                                    creating = false
                                    onGroupCreated(group)
                                }.onFailure { err ->
                                    creating = false
                                    EmKit.emitEvent(
                                        EventNames.FEEDBACK,
                                        FeedbackPayload("error", "建群失败：${err.message}")
                                    )
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmKitColors.Brand,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .height(46.dp)
                    ) {
                        if (creating) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.height(20.dp).width(20.dp)
                            )
                        } else {
                            Text(
                                text = "创建群聊（已选 ${allSelectedIds.size} 人）",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 群名称与手动成员输入卡
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmKitColors.Surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text("群名称（必填）") },
                    placeholder = { Text("例如：产品研发交流群") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = extraMemberIds,
                    onValueChange = { extraMemberIds = it },
                    label = { Text("手动补充成员 ID（选填，逗号分隔）") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                EmSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "筛选好友"
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)

            Text(
                text = "选择好友 (${selectedIds.size}/${contacts.size})",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = EmKitColors.Muted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (filteredContacts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (contacts.isEmpty()) "暂无好友，可在上方手动填写成员 ID 或直接建群" else "未找到匹配好友",
                        color = EmKitColors.Muted,
                        fontSize = 13.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(items = filteredContacts, key = { it.userId }) { user ->
                        val checked = selectedIds.contains(user.userId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(EmKitColors.Surface)
                                .clickable {
                                    selectedIds = if (checked) selectedIds - user.userId else selectedIds + user.userId
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedIds = if (isChecked) selectedIds + user.userId else selectedIds - user.userId
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = EmKitColors.Brand,
                                    uncheckedColor = EmKitColors.Muted
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            EmAvatar(
                                label = user.nickname ?: user.userId,
                                size = 40.dp,
                                avatarUrl = user.avatarUrl
                            )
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
}

/**
 * 群详情页：展示群资料、公告、成员入口及管理操作，所有危险操作（解散/退群/转让）均带二次确认弹窗。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailScreen(
    groupId: String,
    onBack: () -> Unit = {},
    onMembersClick: (groupId: String) -> Unit = {},
    onExitToList: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val groups by DataLayer.groups.collectAsState()
    val group = groups.find { it.groupId == groupId }
    val isOwner = group?.ownerId == EmKitSdk.currentUserId()
    val scope = rememberCoroutineScope()

    var showInviteDialog by remember { mutableStateOf(false) }
    var inviteUserId by remember { mutableStateOf("") }
    var showTransferDialog by remember { mutableStateOf(false) }
    var newOwnerId by remember { mutableStateOf("") }
    var showDestroyConfirm by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(groupId) {
        if (EmKit.hasOp(Ops.groupFetchInfo)) {
            runCatching { EmKit.run(Ops.groupFetchInfo, GroupFetchInfoInput(groupId)) }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EmKitColors.Background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "群详情",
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 群信息纯白卡片
            Surface(
                color = EmKitColors.Surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.5.dp, EmKitColors.Line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmAvatar(label = group?.name ?: groupId, size = 54.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = group?.name ?: groupId,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EmKitColors.Ink
                            )
                            Text(
                                text = "群 ID: $groupId",
                                fontSize = 12.sp,
                                color = EmKitColors.Muted
                            )
                        }
                    }
                    if (!group?.description.isNullOrEmpty()) {
                        Text("群简介：${group?.description}", fontSize = 13.sp, color = EmKitColors.Ink)
                    }
                    if (!group?.announcement.isNullOrEmpty()) {
                        Text("群公告：${group?.announcement}", fontSize = 13.sp, color = EmKitColors.Ink)
                    }
                }
            }

            // 群成员入口卡片
            Surface(
                color = EmKitColors.Surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.5.dp, EmKitColors.Line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onMembersClick(groupId) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("群成员", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = EmKitColors.Ink)
                    Text("${group?.memberCount ?: 0} 人 >", fontSize = 13.sp, color = EmKitColors.Muted)
                }
            }

            Button(
                onClick = { showInviteDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmKitColors.Brand,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text("邀请成员", fontSize = 15.sp)
            }

            OutlinedButton(
                onClick = {
                    // 若已安装群话题插件（注册了 PageIds.THREAD_LIST），直接进入群话题列表；否则发出功能暂未开放事件
                    if (EmKit.hasPage(PageIds.THREAD_LIST)) {
                        EmKit.navigateToPage(
                            PageIds.THREAD_LIST,
                            mapOf("groupId" to groupId, "groupName" to (group?.name ?: groupId))
                        )
                    } else {
                        EmKit.emitEvent(EventNames.FEATURE_UNAVAILABLE, FeatureUnavailablePayload(FeatureIds.MESSAGE_THREAD))
                    }
                },
                border = BorderStroke(1.dp, EmKitColors.Line),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text("群话题", color = EmKitColors.Ink)
            }

            if (isOwner) {
                OutlinedButton(
                    onClick = { showTransferDialog = true },
                    border = BorderStroke(1.dp, EmKitColors.Line),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text("转让群主", color = EmKitColors.Ink)
                }

                OutlinedButton(
                    onClick = { showDestroyConfirm = true },
                    border = BorderStroke(1.dp, EmKitColors.Badge.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text("解散群聊", color = EmKitColors.Badge)
                }
            } else {
                OutlinedButton(
                    onClick = { showLeaveConfirm = true },
                    border = BorderStroke(1.dp, EmKitColors.Badge.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text("退出群聊", color = EmKitColors.Badge)
                }
            }
        }
    }

    // 解散群聊二次确认弹窗
    if (showDestroyConfirm) {
        AlertDialog(
            onDismissRequest = { showDestroyConfirm = false },
            containerColor = EmKitColors.Surface,
            title = { Text("解散群聊", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = { Text("确认解散群聊「${group?.name ?: groupId}」吗？解散后无法恢复。", color = EmKitColors.Muted) },
            confirmButton = {
                TextButton(onClick = {
                    showDestroyConfirm = false
                    scope.launch {
                        runCatching {
                            EmKit.run(Ops.groupDestroy, GroupDestroyInput(groupId))
                            onExitToList()
                        }
                    }
                }) { Text("确认解散", color = EmKitColors.Badge, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showDestroyConfirm = false }) { Text("取消", color = EmKitColors.Muted) }
            }
        )
    }

    // 退出群聊二次确认弹窗
    if (showLeaveConfirm) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirm = false },
            containerColor = EmKitColors.Surface,
            title = { Text("退出群聊", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = { Text("确认退出群聊「${group?.name ?: groupId}」吗？", color = EmKitColors.Muted) },
            confirmButton = {
                TextButton(onClick = {
                    showLeaveConfirm = false
                    scope.launch {
                        runCatching {
                            EmKit.run(Ops.groupLeave, GroupLeaveInput(groupId))
                            onExitToList()
                        }
                    }
                }) { Text("确认退出", color = EmKitColors.Badge, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveConfirm = false }) { Text("取消", color = EmKitColors.Muted) }
            }
        )
    }

    if (showInviteDialog) {
        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            containerColor = EmKitColors.Surface,
            title = { Text("邀请新成员", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = inviteUserId,
                    onValueChange = { inviteUserId = it },
                    label = { Text("用户 ID（逗号分隔）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val ids = inviteUserId.split(",", "，").map { it.trim() }.filter { it.isNotEmpty() }
                    showInviteDialog = false
                    inviteUserId = ""
                    if (ids.isNotEmpty()) {
                        scope.launch {
                            runCatching { EmKit.run(Ops.groupAddMembers, GroupAddMembersInput(groupId, ids)) }
                        }
                    }
                }) { Text("邀请", color = EmKitColors.Brand, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showInviteDialog = false }) { Text("取消", color = EmKitColors.Muted) }
            }
        )
    }

    if (showTransferDialog) {
        AlertDialog(
            onDismissRequest = { showTransferDialog = false },
            containerColor = EmKitColors.Surface,
            title = { Text("转让群主", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = newOwnerId,
                    onValueChange = { newOwnerId = it },
                    label = { Text("新群主用户 ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = newOwnerId.trim()
                    showTransferDialog = false
                    newOwnerId = ""
                    if (target.isNotEmpty()) {
                        scope.launch {
                            runCatching { EmKit.run(Ops.groupTransferOwner, GroupTransferOwnerInput(groupId, target)) }
                        }
                    }
                }) { Text("确认转让", color = EmKitColors.Badge, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showTransferDialog = false }) { Text("取消", color = EmKitColors.Muted) }
            }
        )
    }
}

/**
 * 群成员列表页：展示成员与角色，支持查看资料、设置管理员与带二次确认的移出群聊。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupMemberListScreen(
    groupId: String,
    onBack: () -> Unit = {},
    onMemberClick: (userId: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val membersMap by DataLayer.groupMembers.collectAsState()
    val members = membersMap[groupId].orEmpty()
    val scope = rememberCoroutineScope()
    var selectedMember by remember { mutableStateOf<GroupMember?>(null) }
    var confirmRemoveMember by remember { mutableStateOf<GroupMember?>(null) }

    LaunchedEffect(groupId) {
        if (EmKit.hasOp(Ops.groupLoadMembers)) {
            runCatching { EmKit.run(Ops.groupLoadMembers, GroupLoadMembersInput(groupId)) }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EmKitColors.Background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "群成员 (${members.size})",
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            items(items = members, key = { it.userId }) { member ->
                val memberUser = DataLayer.getUser(member.userId)
                val memberName = memberUser?.nickname?.takeIf { it.isNotBlank() } ?: member.userId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmKitColors.Surface)
                        .clickable { selectedMember = member }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EmAvatar(label = memberName, size = 40.dp, avatarUrl = memberUser?.avatarUrl)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = memberName,
                        fontSize = 15.sp,
                        color = EmKitColors.Ink,
                        modifier = Modifier.weight(1f)
                    )
                    val roleLabel = when (member.role) {
                        GroupMemberRole.OWNER -> "群主"
                        GroupMemberRole.ADMIN -> "管理员"
                        GroupMemberRole.MEMBER -> "成员"
                    }
                    Text(
                        text = roleLabel,
                        fontSize = 12.sp,
                        color = if (member.role == GroupMemberRole.OWNER) EmKitColors.Brand else EmKitColors.Muted
                    )
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = EmKitColors.Line,
                    modifier = Modifier.padding(start = 68.dp)
                )
            }
        }
    }

    selectedMember?.let { m ->
        AlertDialog(
            onDismissRequest = { selectedMember = null },
            containerColor = EmKitColors.Surface,
            title = { Text(m.userId, color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    TextButton(
                        onClick = {
                            selectedMember = null
                            onMemberClick(m.userId)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("查看资料", color = EmKitColors.Ink) }

                    if (m.role != GroupMemberRole.OWNER) {
                        val isAdmin = m.role == GroupMemberRole.ADMIN
                        TextButton(
                            onClick = {
                                selectedMember = null
                                scope.launch {
                                    runCatching {
                                        EmKit.run(
                                            Ops.groupSetAdmin,
                                            GroupSetAdminInput(groupId, m.userId, !isAdmin)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (isAdmin) "取消管理员" else "设为管理员", color = EmKitColors.Ink) }

                        TextButton(
                            onClick = {
                                selectedMember = null
                                confirmRemoveMember = m
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("移出群聊", color = EmKitColors.Badge) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMember = null }) { Text("取消", color = EmKitColors.Muted) }
            }
        )
    }

    // 移出群聊二次确认弹窗
    confirmRemoveMember?.let { m ->
        AlertDialog(
            onDismissRequest = { confirmRemoveMember = null },
            containerColor = EmKitColors.Surface,
            title = { Text("移出群聊", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = { Text("确认将成员「${m.userId}」移出本群吗？", color = EmKitColors.Muted) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRemoveMember = null
                    scope.launch {
                        runCatching {
                            EmKit.run(Ops.groupRemoveMembers, GroupRemoveMembersInput(groupId, listOf(m.userId)))
                        }
                    }
                }) { Text("移出", color = EmKitColors.Badge, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemoveMember = null }) { Text("取消", color = EmKitColors.Muted) }
            }
        )
    }
}
