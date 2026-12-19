package io.github.easemobcommunity.emkit.ui.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.easemobcommunity.emkit.catalog.ConversationType

/** 内置一站式导航页面路由 */
private sealed class EmKitRoute {
    data class Chat(val conversationId: String, val type: ConversationType, val title: String? = null) : EmKitRoute()
    data object ContactRequests : EmKitRoute()
    data class UserProfile(val userId: String) : EmKitRoute()
    data class GroupDetail(val groupId: String) : EmKitRoute()
    data class GroupMembers(val groupId: String) : EmKitRoute()
}

/**
 * 开箱即用的环信 UIKit 一期主页容器（底部三 Tab：消息 / 通讯录 / 群聊 + 内置页面栈）。
 * 宿主可直接嵌入 Compose 界面，也可单独组合各个 Screen。
 */
@Composable
fun EmKitHomeScreen(modifier: Modifier = Modifier) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val backStack = remember { mutableStateListOf<EmKitRoute>() }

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
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Text("聊") },
                            label = { Text("消息") }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Text("友") },
                            label = { Text("通讯录") }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Text("群") },
                            label = { Text("群聊") }
                        )
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    when (selectedTab) {
                        0 -> ConversationListScreen(
                            onConversationClick = { conv ->
                                backStack.add(EmKitRoute.Chat(conv.conversationId, conv.type, conv.name))
                            },
                            onCreateGroupClick = { selectedTab = 2 }
                        )
                        1 -> ContactListScreen(
                            onContactClick = { user -> backStack.add(EmKitRoute.UserProfile(user.userId)) },
                            onRequestsClick = { backStack.add(EmKitRoute.ContactRequests) },
                            onGroupsClick = { selectedTab = 2 }
                        )
                        else -> GroupListScreen(
                            onGroupClick = { group ->
                                backStack.add(EmKitRoute.Chat(group.groupId, ConversationType.GROUP, group.name))
                            }
                        )
                    }
                }
            }
        }
    }
}
