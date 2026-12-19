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
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeatureIds
import io.github.easemobcommunity.emkit.catalog.FeatureUnavailablePayload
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
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import kotlinx.coroutines.launch

/**
 * 群组列表页：展示已加入群聊，并提供创建新群弹窗。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupListScreen(
    onGroupClick: (Group) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val groups by DataLayer.groups.collectAsState()
    val scope = rememberCoroutineScope()

    var showCreateDialog by remember { mutableStateOf(false) }
    var groupName by remember { mutableStateOf("") }
    var membersRaw by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (EmKit.hasOp(Ops.groupLoadJoined)) {
            runCatching { EmKit.run(Ops.groupLoadJoined, GroupLoadJoinedInput()) }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("群聊") },
                navigationIcon = {
                    if (onBack != null) {
                        TextButton(onClick = onBack) { Text("返回") }
                    }
                },
                actions = {
                    TextButton(onClick = { showCreateDialog = true }) { Text("建群") }
                }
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
                Text("暂无群聊", color = MaterialTheme.colorScheme.secondary)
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
                            .clickable { onGroupClick(group) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EmAvatar(label = group.name ?: group.groupId, size = 42.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(group.name ?: group.groupId, fontWeight = FontWeight.Medium)
                            Text(
                                text = "${group.memberCount} 人 · ${group.groupId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp)
                }
            }
        }
    }

    // 创建群聊弹窗
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("新建群聊") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("群名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = membersRaw,
                        onValueChange = { membersRaw = it },
                        label = { Text("初始成员 ID（逗号分隔）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = groupName.trim()
                    if (name.isNotEmpty()) {
                        val memberIds = membersRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        showCreateDialog = false
                        groupName = ""
                        membersRaw = ""
                        scope.launch {
                            runCatching {
                                val out = EmKit.run(
                                    Ops.groupCreate,
                                    GroupCreateInput(
                                        name = name,
                                        description = null,
                                        memberIds = memberIds,
                                        allowMemberInvite = true
                                    )
                                )
                                DataLayer.groups.value.find { it.groupId == out.groupId }?.let(onGroupClick)
                            }
                        }
                    }
                }) { Text("创建") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("取消") }
            }
        )
    }
}

/**
 * 群详情页：展示群资料、公告、成员入口及管理操作（邀请、转让、退群、解散）。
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

    LaunchedEffect(groupId) {
        if (EmKit.hasOp(Ops.groupFetchInfo)) {
            runCatching { EmKit.run(Ops.groupFetchInfo, GroupFetchInfoInput(groupId)) }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("群详情") },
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = group?.name ?: groupId,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text("群 ID: $groupId", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            if (!group?.description.isNullOrEmpty()) {
                Text("群简介: ${group?.description}")
            }
            if (!group?.announcement.isNullOrEmpty()) {
                Text("群公告: ${group?.announcement}")
            }

            HorizontalDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onMembersClick(groupId) }
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("群成员", fontWeight = FontWeight.Medium)
                Text("${group?.memberCount ?: 0} 人 >", color = MaterialTheme.colorScheme.secondary)
            }

            HorizontalDivider()

            Button(
                onClick = { showInviteDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) { Text("邀请成员") }

            OutlinedButton(
                onClick = {
                    EmKit.emitEvent(EventNames.FEATURE_UNAVAILABLE, FeatureUnavailablePayload(FeatureIds.MESSAGE_THREAD))
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("群话题") }

            if (isOwner) {
                OutlinedButton(
                    onClick = { showTransferDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("转让群主") }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            runCatching {
                                EmKit.run(Ops.groupDestroy, GroupDestroyInput(groupId))
                                onExitToList()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("解散群聊", color = MaterialTheme.colorScheme.error) }
            } else {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            runCatching {
                                EmKit.run(Ops.groupLeave, GroupLeaveInput(groupId))
                                onExitToList()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("退出群聊", color = MaterialTheme.colorScheme.error) }
            }
        }
    }

    if (showInviteDialog) {
        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            title = { Text("邀请新成员") },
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
                    val ids = inviteUserId.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    showInviteDialog = false
                    inviteUserId = ""
                    if (ids.isNotEmpty()) {
                        scope.launch {
                            runCatching { EmKit.run(Ops.groupAddMembers, GroupAddMembersInput(groupId, ids)) }
                        }
                    }
                }) { Text("邀请") }
            },
            dismissButton = {
                TextButton(onClick = { showInviteDialog = false }) { Text("取消") }
            }
        )
    }

    if (showTransferDialog) {
        AlertDialog(
            onDismissRequest = { showTransferDialog = false },
            title = { Text("转让群主") },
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
                }) { Text("确认转让") }
            },
            dismissButton = {
                TextButton(onClick = { showTransferDialog = false }) { Text("取消") }
            }
        )
    }
}

/**
 * 群成员列表页：展示成员与角色，支持查看资料、设置管理员与移出群聊。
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

    LaunchedEffect(groupId) {
        if (EmKit.hasOp(Ops.groupLoadMembers)) {
            runCatching { EmKit.run(Ops.groupLoadMembers, GroupLoadMembersInput(groupId)) }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("群成员 (${members.size})") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("返回") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            items(items = members, key = { it.userId }) { member ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedMember = member }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EmAvatar(label = member.userId, size = 38.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(member.userId, modifier = Modifier.weight(1f))
                    val roleLabel = when (member.role) {
                        GroupMemberRole.OWNER -> "群主"
                        GroupMemberRole.ADMIN -> "管理员"
                        GroupMemberRole.MEMBER -> "成员"
                    }
                    Text(roleLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
                HorizontalDivider(thickness = 0.5.dp)
            }
        }
    }

    selectedMember?.let { member ->
        AlertDialog(
            onDismissRequest = { selectedMember = null },
            title = { Text(member.userId) },
            text = {
                Column {
                    TextButton(
                        onClick = {
                            selectedMember = null
                            onMemberClick(member.userId)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("查看资料") }
                    if (member.role != GroupMemberRole.OWNER) {
                        val willBeAdmin = member.role != GroupMemberRole.ADMIN
                        TextButton(
                            onClick = {
                                selectedMember = null
                                scope.launch {
                                    runCatching {
                                        EmKit.run(
                                            Ops.groupSetAdmin,
                                            GroupSetAdminInput(groupId, member.userId, willBeAdmin)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (willBeAdmin) "设为管理员" else "取消管理员") }

                        TextButton(
                            onClick = {
                                selectedMember = null
                                scope.launch {
                                    runCatching {
                                        EmKit.run(
                                            Ops.groupRemoveMembers,
                                            GroupRemoveMembersInput(groupId, listOf(member.userId))
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("移出群聊", color = MaterialTheme.colorScheme.error) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMember = null }) { Text("取消") }
            }
        )
    }
}
