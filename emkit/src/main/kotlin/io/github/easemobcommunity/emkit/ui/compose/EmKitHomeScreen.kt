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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Person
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.ContactRequestStatus
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.PageIds
import io.github.easemobcommunity.emkit.core.EmKit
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
    data class PinnedMessages(val conversationId: String, val type: ConversationType) : EmKitRoute()
    data class CombineDetail(val messageId: String, val title: String) : EmKitRoute()
    data class ForwardTarget(
        val messageIds: List<String>,
        val isCombine: Boolean,
        val combineTitle: String,
        val combineSummary: String
    ) : EmKitRoute()
    data class ReportMessage(val messageId: String) : EmKitRoute()
    data class PluginPage(val pageId: String, val args: Map<String, Any?>) : EmKitRoute()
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

    // 绑定全局页面导航器，供内置插件与外部插件（如群话题、置顶列表、合并转发详情等）触发跳转
    DisposableEffect(Unit) {
        val navigate: (String, Map<String, Any?>) -> Unit = { pageId, args ->
            when (pageId) {
                PageIds.PINNED_MESSAGES -> {
                    val cid = args["conversationId"] as? String ?: ""
                    val ctype = args["conversationType"] as? ConversationType ?: ConversationType.SINGLE
                    if (cid.isNotBlank()) backStack.add(EmKitRoute.PinnedMessages(cid, ctype))
                }
                PageIds.COMBINE_DETAIL -> {
                    val mid = args["messageId"] as? String ?: ""
                    val t = args["title"] as? String ?: "聊天记录"
                    if (mid.isNotBlank()) backStack.add(EmKitRoute.CombineDetail(mid, t))
                }
                PageIds.FORWARD_TARGET -> {
                    @Suppress("UNCHECKED_CAST")
                    val ids = (args["messageIds"] as? List<String>).orEmpty()
                    val isCombine = args["isCombine"] as? Boolean ?: false
                    val combineTitle = args["combineTitle"] as? String ?: "聊天记录"
                    val combineSummary = args["combineSummary"] as? String ?: ""
                    if (ids.isNotEmpty()) {
                        backStack.add(EmKitRoute.ForwardTarget(ids, isCombine, combineTitle, combineSummary))
                    }
                }
                PageIds.REPORT_MESSAGE -> {
                    val mid = args["messageId"] as? String ?: ""
                    if (mid.isNotBlank()) backStack.add(EmKitRoute.ReportMessage(mid))
                }
                else -> {
                    if (EmKit.hasPage(pageId)) {
                        backStack.add(EmKitRoute.PluginPage(pageId, args))
                    }
                }
            }
        }
        EmKit.setPageNavigator(navigate)
        onDispose {
            EmKit.setPageNavigator(null)
        }
    }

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
                is EmKitRoute.PinnedMessages -> PinnedMessagesScreen(
                    conversationId = topRoute.conversationId,
                    conversationType = topRoute.type,
                    onBack = { backStack.removeLastOrNull() },
                    onLocateMessage = { mid ->
                        DataLayer.requestScrollToMessage(topRoute.conversationId, mid)
                    },
                    modifier = modifier
                )
                is EmKitRoute.CombineDetail -> CombineDetailScreen(
                    messageId = topRoute.messageId,
                    title = topRoute.title,
                    onBack = { backStack.removeLastOrNull() },
                    modifier = modifier
                )
                is EmKitRoute.ForwardTarget -> ForwardTargetScreen(
                    messageIds = topRoute.messageIds,
                    isCombine = topRoute.isCombine,
                    combineTitle = topRoute.combineTitle,
                    combineSummary = topRoute.combineSummary,
                    onBack = { backStack.removeLastOrNull() },
                    modifier = modifier
                )
                is EmKitRoute.ReportMessage -> ReportMessageScreen(
                    messageId = topRoute.messageId,
                    onBack = { backStack.removeLastOrNull() },
                    modifier = modifier
                )
                is EmKitRoute.PluginPage -> {
                    val renderer = EmKit.getPage(topRoute.pageId)
                    if (renderer != null) {
                        renderer(
                            topRoute.args,
                            { backStack.removeLastOrNull() },
                            { nextPageId, nextArgs -> EmKit.navigateToPage(nextPageId, nextArgs) }
                        )
                    } else {
                        backStack.removeLastOrNull()
                    }
                }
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
                            // Tab 0：消息（标准对话气泡图标 + 总未读红点）
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                colors = itemColors,
                                icon = {
                                    Box {
                                        Icon(
                                            imageVector = if (selectedTab == 0) {
                                                TabNavIcons.ChatBubbleFilled
                                            } else {
                                                TabNavIcons.ChatBubbleOutline
                                            },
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
                            // Tab 1：通讯录（标准双人图标 + 好友申请红点）
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                colors = itemColors,
                                icon = {
                                    Box {
                                        Icon(
                                            imageVector = if (selectedTab == 1) {
                                                TabNavIcons.PeopleFilled
                                            } else {
                                                TabNavIcons.PeopleOutline
                                            },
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
                            // Tab 2：我的（单人实心/描边双态图标）
                            NavigationBarItem(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                colors = itemColors,
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == 2) {
                                            Icons.Filled.Person
                                        } else {
                                            Icons.Outlined.Person
                                        },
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
                    EmAvatar(label = displayName, size = 60.dp, avatarUrl = me?.avatarUrl)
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

/**
 * 底部导航栏标准 Material 风格矢量图标集合（零额外扩展库依赖，与 Flutter/iOS/鸿蒙视觉对齐）。
 */
private object TabNavIcons {

    /** 消息 Tab 选中态：标准实心对话气泡（对齐 Material Icons.Filled.ChatBubble） */
    val ChatBubbleFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "ChatBubbleFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                // 外框对话气泡与左下角尾标
                moveTo(20f, 2f)
                horizontalLineTo(4f)
                curveTo(2.9f, 2f, 2f, 2.9f, 2f, 4f)
                verticalLineTo(22f)
                lineTo(6f, 18f)
                horizontalLineTo(20f)
                curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f)
                verticalLineTo(4f)
                curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f)
                close()
            }
        }.build()
    }

    /** 消息 Tab 未选中态：标准描边对话气泡（对齐 Material Icons.Outlined.ChatBubbleOutline） */
    val ChatBubbleOutline: ImageVector by lazy {
        ImageVector.Builder(
            name = "ChatBubbleOutline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                // 外轮廓路径
                moveTo(20f, 2f)
                horizontalLineTo(4f)
                curveTo(2.9f, 2f, 2f, 2.9f, 2f, 4f)
                verticalLineTo(22f)
                lineTo(6f, 18f)
                horizontalLineTo(20f)
                curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f)
                verticalLineTo(4f)
                curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f)
                close()
                // 内部镂空路径
                moveTo(20f, 16f)
                horizontalLineTo(6f)
                lineTo(4f, 18f)
                verticalLineTo(4f)
                horizontalLineTo(20f)
                verticalLineTo(16f)
                close()
            }
        }.build()
    }

    /** 通讯录 Tab 选中态：标准实心双人图标（对齐 Material Icons.Filled.People） */
    val PeopleFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "PeopleFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                // 右侧人物头部
                moveTo(16f, 11f)
                curveTo(17.66f, 11f, 18.99f, 9.66f, 18.99f, 8f)
                curveTo(18.99f, 6.34f, 17.66f, 5f, 16f, 5f)
                curveTo(14.34f, 5f, 13f, 6.34f, 13f, 8f)
                curveTo(13f, 9.66f, 14.34f, 11f, 16f, 11f)
                close()
                // 左侧主人物头部
                moveTo(8f, 11f)
                curveTo(9.66f, 11f, 10.99f, 9.66f, 10.99f, 8f)
                curveTo(10.99f, 6.34f, 9.66f, 5f, 8f, 5f)
                curveTo(6.34f, 5f, 5f, 6.34f, 5f, 8f)
                curveTo(5f, 9.66f, 6.34f, 11f, 8f, 11f)
                close()
                // 左侧主人物肩部
                moveTo(8f, 13f)
                curveTo(5.67f, 13f, 1f, 14.17f, 1f, 16.5f)
                verticalLineTo(19f)
                horizontalLineTo(15f)
                verticalLineTo(16.5f)
                curveTo(15f, 14.17f, 10.33f, 13f, 8f, 13f)
                close()
                // 右侧人物肩部
                moveTo(16f, 13f)
                curveTo(15.71f, 13f, 15.38f, 13.02f, 15.03f, 13.05f)
                curveTo(16.19f, 13.89f, 17f, 15.02f, 17f, 16.5f)
                verticalLineTo(19f)
                horizontalLineTo(23f)
                verticalLineTo(16.5f)
                curveTo(23f, 14.17f, 18.33f, 13f, 16f, 13f)
                close()
            }
        }.build()
    }

    /** 通讯录 Tab 未选中态：标准描边双人图标（对齐 Material Icons.Outlined.PeopleOutline） */
    val PeopleOutline: ImageVector by lazy {
        ImageVector.Builder(
            name = "PeopleOutline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                // 左侧人物头部描边外圆
                moveTo(9f, 13.75f)
                curveTo(6.66f, 13.75f, 2f, 14.92f, 2f, 17.25f)
                verticalLineTo(19f)
                horizontalLineTo(16f)
                verticalLineTo(17.25f)
                curveTo(16f, 14.92f, 11.34f, 13.75f, 9f, 13.75f)
                close()
                // 左侧人物肩部内部镂空
                moveTo(4.34f, 17f)
                curveTo(5.18f, 16.42f, 7.21f, 15.75f, 9f, 15.75f)
                curveTo(10.79f, 15.75f, 12.82f, 16.42f, 13.66f, 17f)
                horizontalLineTo(4.34f)
                close()
                // 左侧人物头部外圆
                moveTo(9f, 12f)
                curveTo(10.93f, 12f, 12.5f, 10.43f, 12.5f, 8.5f)
                curveTo(12.5f, 6.57f, 10.93f, 5f, 9f, 5f)
                curveTo(7.07f, 5f, 5.5f, 6.57f, 5.5f, 8.5f)
                curveTo(5.5f, 10.43f, 7.07f, 12f, 9f, 12f)
                close()
                // 左侧人物头部内圆镂空
                moveTo(9f, 7f)
                curveTo(9.83f, 7f, 10.5f, 7.67f, 10.5f, 8.5f)
                curveTo(10.5f, 9.33f, 9.83f, 10f, 9f, 10f)
                curveTo(8.17f, 10f, 7.5f, 9.33f, 7.5f, 8.5f)
                curveTo(7.5f, 7.67f, 8.17f, 7f, 9f, 7f)
                close()
                // 右侧人物肩部
                moveTo(16.04f, 13.81f)
                curveTo(17.2f, 14.65f, 18f, 15.77f, 18f, 17.25f)
                verticalLineTo(19f)
                horizontalLineTo(22f)
                verticalLineTo(17.25f)
                curveTo(22f, 15.23f, 18.5f, 14.08f, 16.04f, 13.81f)
                close()
                // 右侧人物头部
                moveTo(15f, 12f)
                curveTo(16.93f, 12f, 18.5f, 10.43f, 18.5f, 8.5f)
                curveTo(18.5f, 6.57f, 16.93f, 5f, 15f, 5f)
                curveTo(14.46f, 5f, 13.96f, 5.13f, 13.5f, 5.35f)
                curveTo(14.13f, 6.24f, 14.5f, 7.33f, 14.5f, 8.5f)
                curveTo(14.5f, 9.67f, 14.13f, 10.76f, 13.5f, 11.65f)
                curveTo(13.96f, 11.87f, 14.46f, 12f, 15f, 12f)
                close()
            }
        }.build()
    }
}
