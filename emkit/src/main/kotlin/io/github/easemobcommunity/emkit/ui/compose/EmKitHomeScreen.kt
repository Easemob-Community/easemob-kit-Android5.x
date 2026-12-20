package io.github.easemobcommunity.emkit.ui.compose

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.ContactRequestStatus
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.EmKitSdk

/** 内置一站式导航页面路由 */
private sealed class EmKitRoute {
    data class Chat(val conversationId: String, val type: ConversationType, val title: String? = null) : EmKitRoute()
    data object ContactRequests : EmKitRoute()
    data object AddContact : EmKitRoute()
    data object CreateGroup : EmKitRoute()
    data object GroupList : EmKitRoute()
    data class UserProfile(val userId: String) : EmKitRoute()
    data class GroupDetail(val groupId: String) : EmKitRoute()
    data class GroupMembers(val groupId: String) : EmKitRoute()
}

/**
 * 开箱即用的环信 UIKit 一期主页容器（底部三 Tab：消息 / 通讯录 / 我的 + 内置页面栈）。
 * - 宿主可通过 [profileTabContent] 注入业务层「我的」页面（如编辑个人资料、退出登录等）；
 * - 底部导航实时同步消息总未读数与好友申请红点。
 */
@Composable
fun EmKitHomeScreen(
    modifier: Modifier = Modifier,
    profileTabContent: (@Composable () -> Unit)? = null
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val backStack = remember { mutableStateListOf<EmKitRoute>() }

    // 实时聚合未读消息数与待处理好友申请数
    val conversations by DataLayer.conversations.collectAsState()
    val contactRequests by DataLayer.contactRequests.collectAsState()
    val totalUnread = conversations.sumOf { it.unreadCount }
    val pendingRequests = contactRequests.count { it.status == ContactRequestStatus.PENDING }

    // 处理系统返回键：优先回退内置页面栈
    BackHandler(enabled = backStack.isNotEmpty()) {
        backStack.removeLastOrNull()
    }

    EmKitTheme {
        val topRoute = backStack.lastOrNull()
        if (topRoute != null) {
            when (topRoute) {
                is EmKitRoute.Chat -> ChatScreen(
                    conversationId = topRoute.conversationId,
                    conversationType = topRoute.type,
                    title = topRoute.title,
                    onBack = { backStack.removeLastOrNull() },
                    onInfoClick = {
                        if (topRoute.type == ConversationType.GROUP) {
                            backStack.add(EmKitRoute.GroupDetail(topRoute.conversationId))
                        } else {
                            backStack.add(EmKitRoute.UserProfile(topRoute.conversationId))
                        }
                    },
                    onAvatarClick = { uid -> backStack.add(EmKitRoute.UserProfile(uid)) },
                    modifier = modifier
                )
                is EmKitRoute.ContactRequests -> ContactRequestListScreen(
                    onBack = { backStack.removeLastOrNull() },
                    modifier = modifier
                )
                is EmKitRoute.AddContact -> AddContactScreen(
                    onBack = { backStack.removeLastOrNull() },
                    modifier = modifier
                )
                is EmKitRoute.CreateGroup -> CreateGroupScreen(
                    onBack = { backStack.removeLastOrNull() },
                    onGroupCreated = { group ->
                        backStack.removeLastOrNull()
                        backStack.add(EmKitRoute.Chat(group.groupId, ConversationType.GROUP, group.name))
                    },
                    modifier = modifier
                )
                is EmKitRoute.GroupList -> GroupListScreen(
                    onGroupClick = { group ->
                        backStack.add(EmKitRoute.Chat(group.groupId, ConversationType.GROUP, group.name))
                    },
                    onBack = { backStack.removeLastOrNull() },
                    onCreateGroupClick = { backStack.add(EmKitRoute.CreateGroup) },
                    modifier = modifier
                )
                is EmKitRoute.UserProfile -> UserProfileScreen(
                    userId = topRoute.userId,
                    onBack = { backStack.removeLastOrNull() },
                    onSendMessage = { uid ->
                        backStack.clear()
                        backStack.add(EmKitRoute.Chat(uid, ConversationType.SINGLE))
                    },
                    modifier = modifier
                )
                is EmKitRoute.GroupDetail -> GroupDetailScreen(
                    groupId = topRoute.groupId,
                    onBack = { backStack.removeLastOrNull() },
                    onMembersClick = { gid -> backStack.add(EmKitRoute.GroupMembers(gid)) },
                    onExitToList = { backStack.clear() },
                    modifier = modifier
                )
                is EmKitRoute.GroupMembers -> GroupMemberListScreen(
                    groupId = topRoute.groupId,
                    onBack = { backStack.removeLastOrNull() },
                    onMemberClick = { uid -> backStack.add(EmKitRoute.UserProfile(uid)) },
                    modifier = modifier
                )
            }
        } else {
            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = EmKitColors.Background,
                bottomBar = {
                    Column {
                        HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)
                        NavigationBar(
                            containerColor = EmKitColors.Surface,
                            tonalElevation = 0.dp
                        ) {
                            val itemColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = EmKitColors.Brand,
                                selectedTextColor = EmKitColors.Brand,
                                unselectedIconColor = EmKitColors.Muted,
                                unselectedTextColor = EmKitColors.Muted,
                                indicatorColor = EmKitColors.BrandSoft
                            )
                            // Tab 0：消息（带总未读红点）
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                colors = itemColors,
                                icon = {
                                    Box {
                                        Icon(
                                            imageVector = Icons.Default.Email,
                                            contentDescription = "消息",
                                            modifier = Modifier.size(22.dp)
                                        )
                                        if (totalUnread > 0) {
                                            EmUnreadBadge(
                                                count = totalUnread,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .offset(x = 10.dp, y = (-6).dp)
                                            )
                                        }
                                    }
                                },
                                label = { Text("消息", fontSize = 11.sp) }
                            )
                            // Tab 1：通讯录（带好友申请红点）
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                colors = itemColors,
                                icon = {
                                    Box {
                                        Icon(
                                            imageVector = Icons.Default.List,
                                            contentDescription = "通讯录",
                                            modifier = Modifier.size(22.dp)
                                        )
                                        if (pendingRequests > 0) {
                                            EmUnreadBadge(
                                                count = pendingRequests,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .offset(x = 10.dp, y = (-6).dp)
                                            )
                                        }
                                    }
                                },
                                label = { Text("通讯录", fontSize = 11.sp) }
                            )
                            // Tab 2：我的
                            NavigationBarItem(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                colors = itemColors,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = "我的",
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text("我的", fontSize = 11.sp) }
                            )
                        }
                    }
                }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    when (selectedTab) {
                        0 -> ConversationListScreen(
                            onConversationClick = { conv ->
                                backStack.add(EmKitRoute.Chat(conv.conversationId, conv.type, conv.name))
                            },
                            onCreateGroupClick = { backStack.add(EmKitRoute.CreateGroup) },
                            onAddContactClick = { backStack.add(EmKitRoute.AddContact) }
                        )
                        1 -> ContactListScreen(
                            onContactClick = { user -> backStack.add(EmKitRoute.UserProfile(user.userId)) },
                            onRequestsClick = { backStack.add(EmKitRoute.ContactRequests) },
                            onGroupsClick = { backStack.add(EmKitRoute.GroupList) },
                            onAddContactClick = { backStack.add(EmKitRoute.AddContact) }
                        )
                        else -> {
                            if (profileTabContent != null) {
                                profileTabContent()
                            } else {
                                DefaultProfileTabScreen()
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 宿主未自定义「我的」页面时的默认简洁资料展示页 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DefaultProfileTabScreen() {
    val users by DataLayer.users.collectAsState()
    val currentId = EmKitSdk.currentUserId()
    val me = users[currentId]
    val displayName = me?.nickname ?: currentId.ifEmpty { "未登录" }

    Scaffold(
        containerColor = EmKitColors.Background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "我的",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EmKitColors.Ink
                    )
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
                    EmAvatar(label = displayName, size = 60.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = displayName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmKitColors.Ink
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "环信 ID: $currentId",
                            fontSize = 13.sp,
                            color = EmKitColors.Muted
                        )
                    }
                }
            }
        }
    }
}
