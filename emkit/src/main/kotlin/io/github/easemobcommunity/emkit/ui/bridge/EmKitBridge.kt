package io.github.easemobcommunity.emkit.ui.bridge

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import io.github.easemobcommunity.emkit.catalog.Conversation
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.catalog.Group
import io.github.easemobcommunity.emkit.catalog.User
import io.github.easemobcommunity.emkit.ui.compose.ChatScreen
import io.github.easemobcommunity.emkit.ui.compose.ContactListScreen
import io.github.easemobcommunity.emkit.ui.compose.ConversationListScreen
import io.github.easemobcommunity.emkit.ui.compose.EmKitHomeScreen
import io.github.easemobcommunity.emkit.ui.compose.EmKitTheme
import io.github.easemobcommunity.emkit.ui.compose.GroupListScreen

/**
 * View / Fragment 体系桥接工具，供非纯 Compose 的 Android 宿主项目直接嵌入环信 UIKit。
 */
object EmKitViewBridge {

    /** 创建包含完整一站式首页（消息 / 通讯录 / 群聊）的 ComposeView */
    fun createHomeView(context: Context): ComposeView = ComposeView(context).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent { EmKitHomeScreen() }
    }

    /** 创建独立会话列表 ComposeView */
    fun createConversationListView(
        context: Context,
        onConversationClick: (Conversation) -> Unit,
        onCreateGroupClick: () -> Unit = {}
    ): ComposeView = ComposeView(context).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            EmKitTheme {
                ConversationListScreen(
                    onConversationClick = onConversationClick,
                    onCreateGroupClick = onCreateGroupClick
                )
            }
        }
    }

    /** 创建独立聊天页 ComposeView */
    fun createChatView(
        context: Context,
        conversationId: String,
        conversationType: ConversationType,
        title: String? = null,
        onBack: () -> Unit = {},
        onInfoClick: () -> Unit = {}
    ): ComposeView = ComposeView(context).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            EmKitTheme {
                ChatScreen(
                    conversationId = conversationId,
                    conversationType = conversationType,
                    title = title,
                    onBack = onBack,
                    onInfoClick = onInfoClick
                )
            }
        }
    }
}

/** 会话列表 Fragment 桥接封装 */
class EmConversationListFragment : Fragment() {
    var onConversationClick: (Conversation) -> Unit = {}
    var onCreateGroupClick: () -> Unit = {}

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = EmKitViewBridge.createConversationListView(
        context = requireContext(),
        onConversationClick = { onConversationClick(it) },
        onCreateGroupClick = { onCreateGroupClick() }
    )
}

/** 聊天页 Fragment 桥接封装 */
class EmChatFragment : Fragment() {
    var onBack: () -> Unit = { activity?.onBackPressedDispatcher?.onBackPressed() }
    var onInfoClick: () -> Unit = {}

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val convId = requireArguments().getString(ARG_CONVERSATION_ID).orEmpty()
        val typeValue = requireArguments().getString(ARG_CONVERSATION_TYPE) ?: ConversationType.SINGLE.value
        val convType = ConversationType.values().find { it.value == typeValue } ?: ConversationType.SINGLE
        val title = requireArguments().getString(ARG_TITLE)
        return EmKitViewBridge.createChatView(
            context = requireContext(),
            conversationId = convId,
            conversationType = convType,
            title = title,
            onBack = { onBack() },
            onInfoClick = { onInfoClick() }
        )
    }

    companion object {
        private const val ARG_CONVERSATION_ID = "conversation_id"
        private const val ARG_CONVERSATION_TYPE = "conversation_type"
        private const val ARG_TITLE = "title"

        /** 创建带参数的聊天页 Fragment */
        fun newInstance(
            conversationId: String,
            conversationType: ConversationType,
            title: String? = null
        ): EmChatFragment = EmChatFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_CONVERSATION_ID, conversationId)
                putString(ARG_CONVERSATION_TYPE, conversationType.value)
                putString(ARG_TITLE, title)
            }
        }
    }
}

/** 通讯录 Fragment 桥接封装 */
class EmContactListFragment : Fragment() {
    var onContactClick: (User) -> Unit = {}
    var onRequestsClick: () -> Unit = {}
    var onGroupsClick: () -> Unit = {}

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            EmKitTheme {
                ContactListScreen(
                    onContactClick = { onContactClick(it) },
                    onRequestsClick = { onRequestsClick() },
                    onGroupsClick = { onGroupsClick() }
                )
            }
        }
    }
}

/** 群列表 Fragment 桥接封装 */
class EmGroupListFragment : Fragment() {
    var onGroupClick: (Group) -> Unit = {}

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            EmKitTheme {
                GroupListScreen(onGroupClick = { onGroupClick(it) })
            }
        }
    }
}
