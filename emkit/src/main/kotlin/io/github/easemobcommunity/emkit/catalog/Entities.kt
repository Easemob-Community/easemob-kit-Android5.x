package io.github.easemobcommunity.emkit.catalog

// 实体类与 Op / Intent 类型别名，供 Catalog.kt 在同包内引用。
// copied catalog version: 0.1.0

import io.github.easemobcommunity.emkit.core.Op as CoreOp
import io.github.easemobcommunity.emkit.core.Intent as CoreIntent

// ----- Type aliases so Catalog.kt's bare Op<I,O> and Intent<P> resolve in this package -----

typealias Op<I, O> = CoreOp<I, O>
typealias Intent<P> = CoreIntent<P>

// ----- Entity data classes (spec §2 primary keys noted in comments) -----

/** 消息状态 */
enum class MessageStatus { SENDING, SENT, FAILED, RECEIVED }

/** 会话实体。PK: (type, conversationId) */
data class Conversation(
    val conversationId: String,
    val type: ConversationType,
    val lastMessage: Message? = null,
    val unreadCount: Int = 0,
    val isPinned: Boolean = false
)

/** 消息实体。PK: messageId (服务端 id)；发送中时 messageId 为本地 id */
data class Message(
    /** 服务端 id（发送确认前为本地 id） */
    val messageId: String,
    /** 本地 id（发送中时与 messageId 相同；确认后作为别名） */
    val localId: String = messageId,
    val conversationId: String,
    val conversationType: ConversationType,
    val from: String,
    val to: String,
    /** 消息类型标识，如 "text" / "image" 等 */
    val type: String,
    /** 文本内容，text 类型时有效 */
    val text: String? = null,
    val serverTimestamp: Long = 0L,
    val localTimestamp: Long = 0L,
    val status: MessageStatus = MessageStatus.RECEIVED,
    /** 额外扩展字段 */
    val ext: Map<String, Any?> = emptyMap()
)

/** 用户资料实体。PK: userId */
data class User(
    val userId: String,
    val nickname: String? = null,
    val avatarUrl: String? = null
)

/** 好友申请实体。PK: userId（同一人只保留最新） */
data class ContactRequest(
    val userId: String,
    val reason: String? = null,
    val timestamp: Long = 0L
)

/** 群组实体。PK: groupId */
data class Group(
    val groupId: String,
    val name: String? = null,
    val description: String? = null,
    val memberCount: Int = 0
)

/** 群成员实体。PK: (groupId, userId) */
data class GroupMember(
    val groupId: String,
    val userId: String,
    val role: String = "member"
)
