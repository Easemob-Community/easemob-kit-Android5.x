// 由 tools/catalog/gen.mjs 根据 spec/catalog.json 生成，请勿手工修改。
// catalog version 0.2.0

package io.github.easemobcommunity.emkit.catalog

// 实体类型（Conversation、Message、User、ContactRequest、Group、GroupMember）以及 Op、Intent 由 kit 在同一个包中定义。

/** 会话类型（一期不含聊天室） */
enum class ConversationType(val value: String) {
    SINGLE("single"),
    GROUP("group");
}

/** 选择成员时的候选来源 */
enum class CandidateSource(val value: String) {
    CONTACTS("contacts"),
    GROUP_MEMBERS("groupMembers");
}

/** 拍摄模式 */
enum class CaptureMode(val value: String) {
    PHOTO("photo"),
    VIDEO("video");
}

/** 系统权限 */
enum class PermissionKind(val value: String) {
    CAMERA("camera"),
    PHOTO_LIBRARY("photoLibrary"),
    MICROPHONE("microphone"),
    LOCATION("location");
}

/** 连接状态 */
enum class ConnectionState(val value: String) {
    CONNECTING("connecting"),
    CONNECTED("connected"),
    DISCONNECTED("disconnected");
}

/** 消息类型，取值与 messageTypes 一致 */
enum class MessageType(val value: String) {
    TEXT("text"),
    IMAGE("image"),
    VOICE("voice"),
    VIDEO("video"),
    FILE("file"),
    LOCATION("location"),
    USER_CARD("userCard"),
    COMBINE("combine");
}

/** 消息状态 */
enum class MessageStatus(val value: String) {
    SENDING("sending"),
    SENT("sent"),
    FAILED("failed"),
    RECEIVED("received");
}

/** 消息方向 */
enum class MessageDirection(val value: String) {
    SEND("send"),
    RECEIVE("receive");
}

/** 群成员角色 */
enum class GroupMemberRole(val value: String) {
    OWNER("owner"),
    ADMIN("admin"),
    MEMBER("member");
}

/** 好友申请状态 */
enum class ContactRequestStatus(val value: String) {
    PENDING("pending"),
    ACCEPTED("accepted"),
    DECLINED("declined");
}

/** 会话 */
data class Conversation(
    val conversationId: String,
    val type: ConversationType,
    val unreadCount: Int,
    val lastMessage: Message? = null,
    val lastMessageAt: Int,
    val isPinned: Boolean,
    val isMuted: Boolean,
    val name: String? = null,
    val avatarUrl: String? = null
)

/** 消息（主键 messageId；发送中为本地 id，确认后换成服务端 id，localId 保留为别名） */
data class Message(
    val messageId: String,
    val localId: String,
    val conversationId: String,
    val conversationType: ConversationType,
    val from: String,
    val to: String,
    val type: MessageType,
    val text: String? = null,
    val attachment: Attachment? = null,
    val location: Location? = null,
    val card: UserCard? = null,
    val combine: CombineBody? = null,
    val quote: QuoteRef? = null,
    val isEdited: Boolean? = null,
    val editedAt: Int? = null,
    val isPinned: Boolean? = null,
    val reactions: List<ReactionItem>? = null,
    val threadInfo: ChatThreadInfo? = null,
    val translation: TranslationResult? = null,
    val timestamp: Int,
    val localTimestamp: Int,
    val status: MessageStatus,
    val direction: MessageDirection,
    val ext: Map<String, String>
)

/** 用户资料（主键 userId） */
data class User(
    val userId: String,
    val nickname: String? = null,
    val avatarUrl: String? = null
)

/** 好友申请（主键 userId，同一人多次申请只保留最新一条） */
data class ContactRequest(
    val userId: String,
    val nickname: String? = null,
    val avatarUrl: String? = null,
    val reason: String? = null,
    val timestamp: Int,
    val status: ContactRequestStatus
)

/** 群组（主键 groupId） */
data class Group(
    val groupId: String,
    val name: String? = null,
    val description: String? = null,
    val announcement: String? = null,
    val ownerId: String? = null,
    val memberCount: Int
)

/** 群成员（主键 groupId + userId） */
data class GroupMember(
    val groupId: String,
    val userId: String,
    val role: GroupMemberRole
)

/** 位置，坐标使用 GCJ-02 */
data class Location(
    val latitude: Double,
    val longitude: Double,
    val name: String? = null,
    val address: String? = null
)

/** 消息附件（图片、语音、视频、文件），按消息类型填写需要的字段 */
data class Attachment(
    val remoteUrl: String? = null,
    val localPath: String? = null,
    val thumbnailUrl: String? = null,
    val fileName: String? = null,
    val mimeType: String? = null,
    val sizeBytes: Int? = null,
    val width: Int? = null,
    val height: Int? = null,
    val durationMs: Int? = null
)

/** 选择或录制得到的本地文件 */
data class MediaFile(
    val localPath: String,
    val mimeType: String? = null,
    val fileName: String? = null,
    val sizeBytes: Int? = null,
    val width: Int? = null,
    val height: Int? = null,
    val durationMs: Int? = null
)

/** 名片消息内容（自定义消息 userCard） */
data class UserCard(
    val userId: String,
    val nickname: String? = null,
    val avatarUrl: String? = null
)

/** 合并转发消息体（COMBINE） */
data class CombineBody(
    val title: String,
    val summary: String,
    val compatibleText: String? = null,
    val remoteUrl: String? = null,
    val secret: String? = null,
    val localPath: String? = null
)

/** 引用回复元数据（存入消息扩展字段 msgQuote） */
data class QuoteRef(
    val msgId: String,
    val msgSender: String,
    val msgType: MessageType,
    val msgPreview: String
)

/** 单条消息的表情回应汇总 */
data class ReactionItem(
    val reaction: String,
    val count: Int,
    val isAddedBySelf: Boolean,
    val userList: List<String>
)

/** 会话置顶消息信息 */
data class PinnedMessageInfo(
    val messageId: String,
    val conversationId: String,
    val operatorId: String,
    val pinnedAt: Int
)

/** 群话题信息 */
data class ChatThreadInfo(
    val threadId: String,
    val threadName: String,
    val parentId: String,
    val messageId: String,
    val ownerId: String? = null,
    val messageCount: Int,
    val memberCount: Int,
    val createdAt: Int,
    val lastMessagePreview: String? = null,
    val lastMessageFrom: String? = null,
    val lastMessageAt: Int? = null
)

/** 消息翻译结果 */
data class TranslationResult(
    val messageId: String,
    val languageCode: String,
    val translatedText: String
)

/** 消息转发目标会话 */
data class ForwardTarget(
    val conversationId: String,
    val type: ConversationType
)

/** auth.login 的输入 */
data class AuthLoginInput(
    val userId: String
)

/** conversation.loadList 的输入 */
data class ConversationLoadListInput(
    val cursor: String? = null
)

/** conversation.loadList 的输出 */
data class ConversationLoadListOutput(
    val items: List<Conversation>,
    val nextCursor: String? = null
)

/** conversation.delete 的输入 */
data class ConversationDeleteInput(
    val conversationId: String,
    val type: ConversationType,
    val deleteMessages: Boolean
)

/** conversation.clearMessages 的输入 */
data class ConversationClearMessagesInput(
    val conversationId: String,
    val type: ConversationType
)

/** conversation.markRead 的输入 */
data class ConversationMarkReadInput(
    val conversationId: String,
    val type: ConversationType
)

/** conversation.setPinned 的输入 */
data class ConversationSetPinnedInput(
    val conversationId: String,
    val type: ConversationType,
    val pinned: Boolean
)

/** conversation.setMuted 的输入 */
data class ConversationSetMutedInput(
    val conversationId: String,
    val type: ConversationType,
    val muted: Boolean
)

/** message.send 的输入 */
data class MessageSendInput(
    val message: Message
)

/** message.send 的输出 */
data class MessageSendOutput(
    val message: Message
)

/** message.resend 的输入 */
data class MessageResendInput(
    val messageId: String
)

/** message.resend 的输出 */
data class MessageResendOutput(
    val message: Message
)

/** message.loadHistory 的输入 */
data class MessageLoadHistoryInput(
    val conversationId: String,
    val type: ConversationType,
    val beforeMessageId: String? = null,
    val limit: Int
)

/** message.loadHistory 的输出 */
data class MessageLoadHistoryOutput(
    val items: List<Message>
)

/** message.recall 的输入 */
data class MessageRecallInput(
    val messageId: String
)

/** message.delete 的输入 */
data class MessageDeleteInput(
    val messageId: String
)

/** message.sendReadAck 的输入 */
data class MessageSendReadAckInput(
    val conversationId: String,
    val messageId: String
)

/** message.downloadAttachment 的输入 */
data class MessageDownloadAttachmentInput(
    val messageId: String
)

/** message.downloadAttachment 的输出 */
data class MessageDownloadAttachmentOutput(
    val localPath: String
)

/** message.edit 的输入 */
data class MessageEditInput(
    val messageId: String,
    val text: String
)

/** message.edit 的输出 */
data class MessageEditOutput(
    val message: Message
)

/** message.pin 的输入 */
data class MessagePinInput(
    val messageId: String
)

/** message.pin 的输出 */
data class MessagePinOutput(
    val info: PinnedMessageInfo
)

/** message.unpin 的输入 */
data class MessageUnpinInput(
    val messageId: String
)

/** message.loadPinned 的输入 */
data class MessageLoadPinnedInput(
    val conversationId: String,
    val type: ConversationType
)

/** message.loadPinned 的输出 */
data class MessageLoadPinnedOutput(
    val items: List<PinnedMessageInfo>
)

/** message.forward 的输入 */
data class MessageForwardInput(
    val messageIds: List<String>,
    val targets: List<ForwardTarget>
)

/** message.forward 的输出 */
data class MessageForwardOutput(
    val messages: List<Message>
)

/** message.forwardCombine 的输入 */
data class MessageForwardCombineInput(
    val messageIds: List<String>,
    val targets: List<ForwardTarget>,
    val title: String,
    val summary: String,
    val compatibleText: String? = null
)

/** message.forwardCombine 的输出 */
data class MessageForwardCombineOutput(
    val messages: List<Message>
)

/** message.downloadCombine 的输入 */
data class MessageDownloadCombineInput(
    val messageId: String
)

/** message.downloadCombine 的输出 */
data class MessageDownloadCombineOutput(
    val messages: List<Message>
)

/** message.report 的输入 */
data class MessageReportInput(
    val messageId: String,
    val tag: String,
    val reason: String? = null
)

/** message.reactionAdd 的输入 */
data class MessageReactionAddInput(
    val messageId: String,
    val reaction: String
)

/** message.reactionRemove 的输入 */
data class MessageReactionRemoveInput(
    val messageId: String,
    val reaction: String
)

/** message.reactionList 的输入 */
data class MessageReactionListInput(
    val messageIds: List<String>,
    val type: ConversationType,
    val groupId: String? = null
)

/** message.reactionList 的输出 */
data class MessageReactionListOutput(
    val items: List<ReactionItem>
)

/** message.reactionDetail 的输入 */
data class MessageReactionDetailInput(
    val messageId: String,
    val reaction: String,
    val cursor: String? = null,
    val limit: Int
)

/** message.reactionDetail 的输出 */
data class MessageReactionDetailOutput(
    val userIds: List<String>,
    val nextCursor: String? = null
)

/** message.translate 的输入 */
data class MessageTranslateInput(
    val messageId: String,
    val targetLanguages: List<String>
)

/** message.translate 的输出 */
data class MessageTranslateOutput(
    val result: TranslationResult
)

/** contact.loadList 的输出 */
data class ContactLoadListOutput(
    val items: List<User>
)

/** contact.searchUser 的输入 */
data class ContactSearchUserInput(
    val keyword: String
)

/** contact.searchUser 的输出 */
data class ContactSearchUserOutput(
    val items: List<User>
)

/** contact.sendRequest 的输入 */
data class ContactSendRequestInput(
    val userId: String,
    val reason: String? = null
)

/** contact.loadRequests 的输出 */
data class ContactLoadRequestsOutput(
    val items: List<ContactRequest>
)

/** contact.acceptRequest 的输入 */
data class ContactAcceptRequestInput(
    val userId: String
)

/** contact.declineRequest 的输入 */
data class ContactDeclineRequestInput(
    val userId: String
)

/** contact.remove 的输入 */
data class ContactRemoveInput(
    val userId: String
)

/** group.loadJoined 的输入 */
data class GroupLoadJoinedInput(
    val cursor: String? = null
)

/** group.loadJoined 的输出 */
data class GroupLoadJoinedOutput(
    val items: List<Group>,
    val nextCursor: String? = null
)

/** group.fetchInfo 的输入 */
data class GroupFetchInfoInput(
    val groupId: String
)

/** group.fetchInfo 的输出 */
data class GroupFetchInfoOutput(
    val group: Group
)

/** group.create 的输入 */
data class GroupCreateInput(
    val name: String,
    val description: String? = null,
    val memberIds: List<String>,
    val allowMemberInvite: Boolean
)

/** group.create 的输出 */
data class GroupCreateOutput(
    val groupId: String
)

/** group.updateInfo 的输入 */
data class GroupUpdateInfoInput(
    val groupId: String,
    val name: String? = null,
    val description: String? = null,
    val announcement: String? = null
)

/** group.loadMembers 的输入 */
data class GroupLoadMembersInput(
    val groupId: String,
    val cursor: String? = null
)

/** group.loadMembers 的输出 */
data class GroupLoadMembersOutput(
    val items: List<GroupMember>,
    val nextCursor: String? = null
)

/** group.addMembers 的输入 */
data class GroupAddMembersInput(
    val groupId: String,
    val userIds: List<String>
)

/** group.removeMembers 的输入 */
data class GroupRemoveMembersInput(
    val groupId: String,
    val userIds: List<String>
)

/** group.setAdmin 的输入 */
data class GroupSetAdminInput(
    val groupId: String,
    val userId: String,
    val admin: Boolean
)

/** group.leave 的输入 */
data class GroupLeaveInput(
    val groupId: String
)

/** group.destroy 的输入 */
data class GroupDestroyInput(
    val groupId: String
)

/** group.transferOwner 的输入 */
data class GroupTransferOwnerInput(
    val groupId: String,
    val newOwnerId: String
)

/** thread.create 的输入 */
data class ThreadCreateInput(
    val groupId: String,
    val messageId: String,
    val name: String
)

/** thread.create 的输出 */
data class ThreadCreateOutput(
    val thread: ChatThreadInfo
)

/** thread.loadList 的输入 */
data class ThreadLoadListInput(
    val groupId: String,
    val cursor: String? = null,
    val limit: Int
)

/** thread.loadList 的输出 */
data class ThreadLoadListOutput(
    val items: List<ChatThreadInfo>,
    val nextCursor: String? = null
)

/** thread.fetchDetail 的输入 */
data class ThreadFetchDetailInput(
    val threadId: String
)

/** thread.fetchDetail 的输出 */
data class ThreadFetchDetailOutput(
    val thread: ChatThreadInfo
)

/** thread.updateName 的输入 */
data class ThreadUpdateNameInput(
    val threadId: String,
    val name: String
)

/** thread.leave 的输入 */
data class ThreadLeaveInput(
    val threadId: String
)

/** thread.destroy 的输入 */
data class ThreadDestroyInput(
    val threadId: String
)

/** members.select 的输入 */
data class MembersSelectInput(
    val source: CandidateSource,
    val groupId: String? = null,
    val preselected: List<String>,
    val excluded: List<String>,
    val min: Int,
    val max: Int
)

/** members.select 的输出 */
data class MembersSelectOutput(
    val userIds: List<String>
)

/** contact.pick 的输入 */
data class ContactPickInput(
    val source: CandidateSource,
    val groupId: String? = null
)

/** contact.pick 的输出 */
data class ContactPickOutput(
    val userId: String
)

/** media.pickImage 的输入 */
data class MediaPickImageInput(
    val maxCount: Int
)

/** media.pickImage 的输出 */
data class MediaPickImageOutput(
    val files: List<MediaFile>
)

/** media.pickVideo 的输出 */
data class MediaPickVideoOutput(
    val file: MediaFile
)

/** media.capture 的输入 */
data class MediaCaptureInput(
    val mode: CaptureMode
)

/** media.capture 的输出 */
data class MediaCaptureOutput(
    val file: MediaFile
)

/** file.pick 的输出 */
data class FilePickOutput(
    val file: MediaFile
)

/** location.pick 的输出 */
data class LocationPickOutput(
    val location: Location
)

/** location.view 的输入 */
data class LocationViewInput(
    val location: Location,
    val messageId: String
)

/** voice.record 的输入 */
data class VoiceRecordInput(
    val maxDurationMs: Int
)

/** voice.record 的输出 */
data class VoiceRecordOutput(
    val file: MediaFile
)

/** dialog.confirm 的输入 */
data class DialogConfirmInput(
    val title: String,
    val message: String? = null,
    val confirmText: String? = null,
    val destructive: Boolean
)

/** dialog.confirm 的输出 */
data class DialogConfirmOutput(
    val confirmed: Boolean
)

/** contact.addFlow 的输入 */
data class ContactAddFlowInput(
    val userId: String
)

/** contact.addFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class ContactAddFlowData(
    val userId: String,
    val reason: String? = null,
    val extra: Map<String, String>? = null
)

/** contact.removeFlow 的输入 */
data class ContactRemoveFlowInput(
    val userId: String
)

/** contact.removeFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class ContactRemoveFlowData(
    val userId: String,
    val extra: Map<String, String>? = null
)

/** conversation.deleteFlow 的输入 */
data class ConversationDeleteFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** conversation.deleteFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class ConversationDeleteFlowData(
    val conversationId: String,
    val type: ConversationType,
    val extra: Map<String, String>? = null
)

/** group.createFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class GroupCreateFlowData(
    val memberIds: List<String>,
    val name: String? = null,
    val description: String? = null,
    val allowMemberInvite: Boolean,
    val groupId: String? = null,
    val extra: Map<String, String>? = null
)

/** group.createFlow 的输出 */
data class GroupCreateFlowOutput(
    val groupId: String
)

/** group.inviteFlow 的输入 */
data class GroupInviteFlowInput(
    val groupId: String
)

/** group.inviteFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class GroupInviteFlowData(
    val groupId: String,
    val userIds: List<String>,
    val extra: Map<String, String>? = null
)

/** group.kickFlow 的输入 */
data class GroupKickFlowInput(
    val groupId: String
)

/** group.kickFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class GroupKickFlowData(
    val groupId: String,
    val userIds: List<String>,
    val extra: Map<String, String>? = null
)

/** group.leaveFlow 的输入 */
data class GroupLeaveFlowInput(
    val groupId: String
)

/** group.leaveFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class GroupLeaveFlowData(
    val groupId: String,
    val extra: Map<String, String>? = null
)

/** group.destroyFlow 的输入 */
data class GroupDestroyFlowInput(
    val groupId: String
)

/** group.destroyFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class GroupDestroyFlowData(
    val groupId: String,
    val extra: Map<String, String>? = null
)

/** group.transferFlow 的输入 */
data class GroupTransferFlowInput(
    val groupId: String
)

/** group.transferFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class GroupTransferFlowData(
    val groupId: String,
    val newOwnerId: String? = null,
    val extra: Map<String, String>? = null
)

/** message.sendImageFlow 的输入 */
data class MessageSendImageFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** message.sendImageFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class MessageSendImageFlowData(
    val conversationId: String,
    val type: ConversationType,
    val files: List<MediaFile>,
    val extra: Map<String, String>? = null
)

/** message.sendVideoFlow 的输入 */
data class MessageSendVideoFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** message.sendVideoFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class MessageSendVideoFlowData(
    val conversationId: String,
    val type: ConversationType,
    val file: MediaFile? = null,
    val extra: Map<String, String>? = null
)

/** message.sendCaptureFlow 的输入 */
data class MessageSendCaptureFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** message.sendCaptureFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class MessageSendCaptureFlowData(
    val conversationId: String,
    val type: ConversationType,
    val file: MediaFile? = null,
    val extra: Map<String, String>? = null
)

/** message.sendFileFlow 的输入 */
data class MessageSendFileFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** message.sendFileFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class MessageSendFileFlowData(
    val conversationId: String,
    val type: ConversationType,
    val file: MediaFile? = null,
    val extra: Map<String, String>? = null
)

/** message.sendLocationFlow 的输入 */
data class MessageSendLocationFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** message.sendLocationFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class MessageSendLocationFlowData(
    val conversationId: String,
    val type: ConversationType,
    val location: Location? = null,
    val extra: Map<String, String>? = null
)

/** message.sendCardFlow 的输入 */
data class MessageSendCardFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** message.sendCardFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class MessageSendCardFlowData(
    val conversationId: String,
    val type: ConversationType,
    val userId: String? = null,
    val extra: Map<String, String>? = null
)

/** message.sendVoiceFlow 的输入 */
data class MessageSendVoiceFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** message.sendVoiceFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class MessageSendVoiceFlowData(
    val conversationId: String,
    val type: ConversationType,
    val file: MediaFile? = null,
    val extra: Map<String, String>? = null
)

/** message.recallFlow 的输入 */
data class MessageRecallFlowInput(
    val messageId: String
)

/** message.recallFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class MessageRecallFlowData(
    val messageId: String,
    val extra: Map<String, String>? = null
)

/** message.forwardFlow 的输入 */
data class MessageForwardFlowInput(
    val messageIds: List<String>
)

/** message.forwardFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class MessageForwardFlowData(
    val messageIds: List<String>,
    val targets: List<ForwardTarget>,
    val extra: Map<String, String>? = null
)

/** message.forwardCombineFlow 的输入 */
data class MessageForwardCombineFlowInput(
    val messageIds: List<String>,
    val title: String,
    val summary: String
)

/** message.forwardCombineFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class MessageForwardCombineFlowData(
    val messageIds: List<String>,
    val title: String,
    val summary: String,
    val targets: List<ForwardTarget>,
    val extra: Map<String, String>? = null
)

/** message.reportFlow 的输入 */
data class MessageReportFlowInput(
    val messageId: String
)

/** message.reportFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class MessageReportFlowData(
    val messageId: String,
    val tag: String? = null,
    val reason: String? = null,
    val extra: Map<String, String>? = null
)

/** thread.createFlow 的输入 */
data class ThreadCreateFlowInput(
    val groupId: String,
    val messageId: String
)

/** thread.createFlow 的会话数据（ctx.data）；extra 是宿主自定义数据 */
data class ThreadCreateFlowData(
    val groupId: String,
    val messageId: String,
    val name: String? = null,
    val threadId: String? = null,
    val extra: Map<String, String>? = null
)

/** thread.createFlow 的输出 */
data class ThreadCreateFlowOutput(
    val threadId: String
)

/** conversation.tap 的载荷 */
data class ConversationTapPayload(
    val conversationId: String,
    val type: ConversationType
)

/** conversation.longPress 的载荷 */
data class ConversationLongPressPayload(
    val conversationId: String,
    val type: ConversationType
)

/** contact.tap 的载荷 */
data class ContactTapPayload(
    val userId: String
)

/** contactRequest.tap 的载荷 */
data class ContactRequestTapPayload(
    val userId: String
)

/** groupMember.tap 的载荷 */
data class GroupMemberTapPayload(
    val groupId: String,
    val userId: String
)

/** groupMember.longPress 的载荷 */
data class GroupMemberLongPressPayload(
    val groupId: String,
    val userId: String
)

/** groupMember.viewProfile 的载荷 */
data class GroupMemberViewProfilePayload(
    val groupId: String,
    val userId: String
)

/** message.avatarTap 的载荷 */
data class MessageAvatarTapPayload(
    val conversationId: String,
    val userId: String
)

/** message.tap 的载荷 */
data class MessageTapPayload(
    val messageId: String
)

/** message.longPress 的载荷 */
data class MessageLongPressPayload(
    val messageId: String
)

/** chat.infoTap 的载荷 */
data class ChatInfoTapPayload(
    val conversationId: String,
    val type: ConversationType
)

/** userProfile.addContact 的载荷 */
data class UserProfileAddContactPayload(
    val userId: String
)

/** userProfile.sendMessage 的载荷 */
data class UserProfileSendMessagePayload(
    val userId: String
)

/** groupDetail.membersTap 的载荷 */
data class GroupDetailMembersTapPayload(
    val groupId: String
)

/** composer.plusAction 的载荷 */
data class ComposerPlusActionPayload(
    val actionId: String,
    val conversationId: String,
    val type: ConversationType
)

/** newChat.contactTap 的载荷 */
data class NewChatContactTapPayload(
    val userId: String
)

/** message.quoteTap 的载荷 */
data class MessageQuoteTapPayload(
    val conversationId: String,
    val messageId: String,
    val quotedMessageId: String
)

/** message.combineTap 的载荷 */
data class MessageCombineTapPayload(
    val messageId: String
)

/** message.threadTap 的载荷 */
data class MessageThreadTapPayload(
    val groupId: String,
    val threadId: String,
    val messageId: String
)

/** chat.pinnedBannerTap 的载荷 */
data class ChatPinnedBannerTapPayload(
    val conversationId: String,
    val type: ConversationType
)

/** groupDetail.threadsTap 的载荷 */
data class GroupDetailThreadsTapPayload(
    val groupId: String
)

/** flow.completed 的载荷 */
data class FlowCompletedPayload(
    val flow: String,
    val sessionId: String
)

/** flow.cancelled 的载荷 */
data class FlowCancelledPayload(
    val flow: String,
    val sessionId: String
)

/** flow.failed 的载荷 */
data class FlowFailedPayload(
    val flow: String,
    val sessionId: String,
    val errorCode: String,
    val errorMessage: String? = null
)

/** op.started 的载荷 */
data class OpStartedPayload(
    val op: String
)

/** op.finished 的载荷 */
data class OpFinishedPayload(
    val op: String,
    val errorCode: String? = null
)

/** feature.unavailable 的载荷 */
data class FeatureUnavailablePayload(
    val feature: String
)

/** feature.custom 的载荷 */
data class FeatureCustomPayload(
    val actionId: String
)

/** permission.denied 的载荷 */
data class PermissionDeniedPayload(
    val permission: PermissionKind
)

/** feedback 的载荷 */
data class FeedbackPayload(
    val kind: String,
    val messageKey: String
)

/** connection.changed 的载荷 */
data class ConnectionChangedPayload(
    val state: ConnectionState
)

/** message.edited 的载荷 */
data class MessageEditedPayload(
    val conversationId: String,
    val messageId: String,
    val text: String,
    val editedAt: Int
)

/** message.pinnedChanged 的载荷 */
data class MessagePinnedChangedPayload(
    val conversationId: String,
    val messageId: String,
    val pinned: Boolean,
    val operatorId: String,
    val timestamp: Int
)

/** message.reactionChanged 的载荷 */
data class MessageReactionChangedPayload(
    val conversationId: String,
    val messageId: String,
    val reactions: List<ReactionItem>
)

/** thread.changed 的载荷 */
data class ThreadChangedPayload(
    val groupId: String,
    val threadId: String,
    val eventType: String
)

object Ops {
    val authLogin = Op<AuthLoginInput, Unit>("auth.login")
    val authLogout = Op<Unit, Unit>("auth.logout")
    val conversationLoadList = Op<ConversationLoadListInput, ConversationLoadListOutput>("conversation.loadList")
    val conversationDelete = Op<ConversationDeleteInput, Unit>("conversation.delete")
    val conversationClearMessages = Op<ConversationClearMessagesInput, Unit>("conversation.clearMessages")
    val conversationMarkRead = Op<ConversationMarkReadInput, Unit>("conversation.markRead")
    val conversationSetPinned = Op<ConversationSetPinnedInput, Unit>("conversation.setPinned")
    val conversationSetMuted = Op<ConversationSetMutedInput, Unit>("conversation.setMuted")
    val messageSend = Op<MessageSendInput, MessageSendOutput>("message.send")
    val messageResend = Op<MessageResendInput, MessageResendOutput>("message.resend")
    val messageLoadHistory = Op<MessageLoadHistoryInput, MessageLoadHistoryOutput>("message.loadHistory")
    val messageRecall = Op<MessageRecallInput, Unit>("message.recall")
    val messageDelete = Op<MessageDeleteInput, Unit>("message.delete")
    val messageSendReadAck = Op<MessageSendReadAckInput, Unit>("message.sendReadAck")
    val messageDownloadAttachment = Op<MessageDownloadAttachmentInput, MessageDownloadAttachmentOutput>("message.downloadAttachment")
    val messageEdit = Op<MessageEditInput, MessageEditOutput>("message.edit")
    val messagePin = Op<MessagePinInput, MessagePinOutput>("message.pin")
    val messageUnpin = Op<MessageUnpinInput, Unit>("message.unpin")
    val messageLoadPinned = Op<MessageLoadPinnedInput, MessageLoadPinnedOutput>("message.loadPinned")
    val messageForward = Op<MessageForwardInput, MessageForwardOutput>("message.forward")
    val messageForwardCombine = Op<MessageForwardCombineInput, MessageForwardCombineOutput>("message.forwardCombine")
    val messageDownloadCombine = Op<MessageDownloadCombineInput, MessageDownloadCombineOutput>("message.downloadCombine")
    val messageReport = Op<MessageReportInput, Unit>("message.report")
    val messageReactionAdd = Op<MessageReactionAddInput, Unit>("message.reactionAdd")
    val messageReactionRemove = Op<MessageReactionRemoveInput, Unit>("message.reactionRemove")
    val messageReactionList = Op<MessageReactionListInput, MessageReactionListOutput>("message.reactionList")
    val messageReactionDetail = Op<MessageReactionDetailInput, MessageReactionDetailOutput>("message.reactionDetail")
    val messageTranslate = Op<MessageTranslateInput, MessageTranslateOutput>("message.translate")
    val contactLoadList = Op<Unit, ContactLoadListOutput>("contact.loadList")
    val contactSearchUser = Op<ContactSearchUserInput, ContactSearchUserOutput>("contact.searchUser")
    val contactSendRequest = Op<ContactSendRequestInput, Unit>("contact.sendRequest")
    val contactLoadRequests = Op<Unit, ContactLoadRequestsOutput>("contact.loadRequests")
    val contactAcceptRequest = Op<ContactAcceptRequestInput, Unit>("contact.acceptRequest")
    val contactDeclineRequest = Op<ContactDeclineRequestInput, Unit>("contact.declineRequest")
    val contactRemove = Op<ContactRemoveInput, Unit>("contact.remove")
    val groupLoadJoined = Op<GroupLoadJoinedInput, GroupLoadJoinedOutput>("group.loadJoined")
    val groupFetchInfo = Op<GroupFetchInfoInput, GroupFetchInfoOutput>("group.fetchInfo")
    val groupCreate = Op<GroupCreateInput, GroupCreateOutput>("group.create")
    val groupUpdateInfo = Op<GroupUpdateInfoInput, Unit>("group.updateInfo")
    val groupLoadMembers = Op<GroupLoadMembersInput, GroupLoadMembersOutput>("group.loadMembers")
    val groupAddMembers = Op<GroupAddMembersInput, Unit>("group.addMembers")
    val groupRemoveMembers = Op<GroupRemoveMembersInput, Unit>("group.removeMembers")
    val groupSetAdmin = Op<GroupSetAdminInput, Unit>("group.setAdmin")
    val groupLeave = Op<GroupLeaveInput, Unit>("group.leave")
    val groupDestroy = Op<GroupDestroyInput, Unit>("group.destroy")
    val groupTransferOwner = Op<GroupTransferOwnerInput, Unit>("group.transferOwner")
    val threadCreate = Op<ThreadCreateInput, ThreadCreateOutput>("thread.create")
    val threadLoadList = Op<ThreadLoadListInput, ThreadLoadListOutput>("thread.loadList")
    val threadFetchDetail = Op<ThreadFetchDetailInput, ThreadFetchDetailOutput>("thread.fetchDetail")
    val threadUpdateName = Op<ThreadUpdateNameInput, Unit>("thread.updateName")
    val threadLeave = Op<ThreadLeaveInput, Unit>("thread.leave")
    val threadDestroy = Op<ThreadDestroyInput, Unit>("thread.destroy")
    val membersSelect = Op<MembersSelectInput, MembersSelectOutput>("members.select")
    val contactPick = Op<ContactPickInput, ContactPickOutput>("contact.pick")
    val mediaPickImage = Op<MediaPickImageInput, MediaPickImageOutput>("media.pickImage")
    val mediaPickVideo = Op<Unit, MediaPickVideoOutput>("media.pickVideo")
    val mediaCapture = Op<MediaCaptureInput, MediaCaptureOutput>("media.capture")
    val filePick = Op<Unit, FilePickOutput>("file.pick")
    val locationPick = Op<Unit, LocationPickOutput>("location.pick")
    val locationView = Op<LocationViewInput, Unit>("location.view")
    val voiceRecord = Op<VoiceRecordInput, VoiceRecordOutput>("voice.record")
    val dialogConfirm = Op<DialogConfirmInput, DialogConfirmOutput>("dialog.confirm")
    val contactAddFlow = Op<ContactAddFlowInput, Unit>("contact.addFlow")
    val contactRemoveFlow = Op<ContactRemoveFlowInput, Unit>("contact.removeFlow")
    val conversationDeleteFlow = Op<ConversationDeleteFlowInput, Unit>("conversation.deleteFlow")
    val groupCreateFlow = Op<Unit, GroupCreateFlowOutput>("group.createFlow")
    val groupInviteFlow = Op<GroupInviteFlowInput, Unit>("group.inviteFlow")
    val groupKickFlow = Op<GroupKickFlowInput, Unit>("group.kickFlow")
    val groupLeaveFlow = Op<GroupLeaveFlowInput, Unit>("group.leaveFlow")
    val groupDestroyFlow = Op<GroupDestroyFlowInput, Unit>("group.destroyFlow")
    val groupTransferFlow = Op<GroupTransferFlowInput, Unit>("group.transferFlow")
    val messageSendImageFlow = Op<MessageSendImageFlowInput, Unit>("message.sendImageFlow")
    val messageSendVideoFlow = Op<MessageSendVideoFlowInput, Unit>("message.sendVideoFlow")
    val messageSendCaptureFlow = Op<MessageSendCaptureFlowInput, Unit>("message.sendCaptureFlow")
    val messageSendFileFlow = Op<MessageSendFileFlowInput, Unit>("message.sendFileFlow")
    val messageSendLocationFlow = Op<MessageSendLocationFlowInput, Unit>("message.sendLocationFlow")
    val messageSendCardFlow = Op<MessageSendCardFlowInput, Unit>("message.sendCardFlow")
    val messageSendVoiceFlow = Op<MessageSendVoiceFlowInput, Unit>("message.sendVoiceFlow")
    val messageRecallFlow = Op<MessageRecallFlowInput, Unit>("message.recallFlow")
    val messageForwardFlow = Op<MessageForwardFlowInput, Unit>("message.forwardFlow")
    val messageForwardCombineFlow = Op<MessageForwardCombineFlowInput, Unit>("message.forwardCombineFlow")
    val messageReportFlow = Op<MessageReportFlowInput, Unit>("message.reportFlow")
    val threadCreateFlow = Op<ThreadCreateFlowInput, ThreadCreateFlowOutput>("thread.createFlow")
}

object Intents {
    val conversationTap = Intent<ConversationTapPayload>("conversation.tap")
    val conversationLongPress = Intent<ConversationLongPressPayload>("conversation.longPress")
    val contactTap = Intent<ContactTapPayload>("contact.tap")
    val contactRequestTap = Intent<ContactRequestTapPayload>("contactRequest.tap")
    val groupMemberTap = Intent<GroupMemberTapPayload>("groupMember.tap")
    val groupMemberLongPress = Intent<GroupMemberLongPressPayload>("groupMember.longPress")
    val groupMemberViewProfile = Intent<GroupMemberViewProfilePayload>("groupMember.viewProfile")
    val messageAvatarTap = Intent<MessageAvatarTapPayload>("message.avatarTap")
    val messageTap = Intent<MessageTapPayload>("message.tap")
    val messageLongPress = Intent<MessageLongPressPayload>("message.longPress")
    val chatInfoTap = Intent<ChatInfoTapPayload>("chat.infoTap")
    val userProfileAddContact = Intent<UserProfileAddContactPayload>("userProfile.addContact")
    val userProfileSendMessage = Intent<UserProfileSendMessagePayload>("userProfile.sendMessage")
    val groupDetailMembersTap = Intent<GroupDetailMembersTapPayload>("groupDetail.membersTap")
    val composerPlusAction = Intent<ComposerPlusActionPayload>("composer.plusAction")
    val contactsAddTap = Intent<Unit>("contacts.addTap")
    val contactListRequestsTap = Intent<Unit>("contactList.requestsTap")
    val contactListGroupsTap = Intent<Unit>("contactList.groupsTap")
    val conversationsCreateGroupTap = Intent<Unit>("conversations.createGroupTap")
    val conversationsNewChatTap = Intent<Unit>("conversations.newChatTap")
    val newChatContactTap = Intent<NewChatContactTapPayload>("newChat.contactTap")
    val newChatCreateGroupTap = Intent<Unit>("newChat.createGroupTap")
    val messageQuoteTap = Intent<MessageQuoteTapPayload>("message.quoteTap")
    val messageCombineTap = Intent<MessageCombineTapPayload>("message.combineTap")
    val messageThreadTap = Intent<MessageThreadTapPayload>("message.threadTap")
    val chatPinnedBannerTap = Intent<ChatPinnedBannerTapPayload>("chat.pinnedBannerTap")
    val groupDetailThreadsTap = Intent<GroupDetailThreadsTapPayload>("groupDetail.threadsTap")
}

object PageIds {
    /** 会话列表 */
    const val CONVERSATION_LIST = "conversationList"
    /** 聊天页（单聊、群聊） */
    const val CHAT = "chat"
    /** 发起聊天：选择联系人或搜索用户 ID，可新建群聊 */
    const val NEW_CHAT = "newChat"
    /** 通讯录 */
    const val CONTACT_LIST = "contactList"
    /** 好友申请列表 */
    const val CONTACT_REQUEST_LIST = "contactRequestList"
    /** 用户资料 */
    const val USER_PROFILE = "userProfile"
    /** 群详情 */
    const val GROUP_DETAIL = "groupDetail"
    /** 群成员列表 */
    const val GROUP_MEMBER_LIST = "groupMemberList"
    /** 群列表 */
    const val GROUP_LIST = "groupList"
    /** 选择成员 */
    const val MEMBER_SELECT = "memberSelect"
    /** 选择联系人（单选） */
    const val CONTACT_PICK = "contactPick"
    /** 填写好友申请附言 */
    const val REQUEST_COMPOSE = "requestCompose"
    /** 填写群名称和简介 */
    const val GROUP_INFO_FORM = "groupInfoForm"
    /** 示例位置页 */
    const val LOCATION_EXAMPLE = "locationExample"
    /** 按住说话浮层 */
    const val VOICE_RECORDER = "voiceRecorder"
    /** 确认框 */
    const val CONFIRM_DIALOG = "confirmDialog"
    /** 合并转发聊天记录详情 */
    const val COMBINE_DETAIL = "combineDetail"
    /** 会话置顶消息列表 */
    const val PINNED_MESSAGES = "pinnedMessages"
    /** 选择举报原因并填写说明 */
    const val REPORT_MESSAGE = "reportMessage"
    /** 群话题列表 */
    const val THREAD_LIST = "threadList"
    /** 群话题聊天页 */
    const val THREAD_CHAT = "threadChat"
    /** 选择转发目标会话（联系人或群组） */
    const val FORWARD_TARGET = "forwardTarget"
}

object EventNames {
    /** 另带流程输出 */
    const val FLOW_COMPLETED = "flow.completed"
    const val FLOW_CANCELLED = "flow.cancelled"
    const val FLOW_FAILED = "flow.failed"
    /** 另带输入 */
    const val OP_STARTED = "op.started"
    /** 另带输出 */
    const val OP_FINISHED = "op.finished"
    /** 后续期入口被点击 */
    const val FEATURE_UNAVAILABLE = "feature.unavailable"
    /** kit 内置占位行为被触发，另带当前页面上下文 */
    const val FEATURE_CUSTOM = "feature.custom"
    const val PERMISSION_DENIED = "permission.denied"
    /** kit 不直接弹 toast，由宿主处理 */
    const val FEEDBACK = "feedback"
    const val CONNECTION_CHANGED = "connection.changed"
    /** kit 会先尝试通过 tokenProvider 续期 */
    const val AUTH_TOKEN_WILL_EXPIRE = "auth.tokenWillExpire"
    const val AUTH_TOKEN_EXPIRED = "auth.tokenExpired"
    /** 消息内容被编辑 */
    const val MESSAGE_EDITED = "message.edited"
    /** 消息置顶状态变更 */
    const val MESSAGE_PINNED_CHANGED = "message.pinnedChanged"
    /** 消息表情回应变更 */
    const val MESSAGE_REACTION_CHANGED = "message.reactionChanged"
    /** 群话题创建、更新、解散或成员变更 */
    const val THREAD_CHANGED = "thread.changed"
}

object FeatureIds {
    /** 转发 */
    const val MESSAGE_FORWARD = "message.forward"
    /** 多选 */
    const val MESSAGE_MULTI_SELECT = "message.multiSelect"
    /** 表情回应 */
    const val MESSAGE_REACTION = "message.reaction"
    /** 翻译 */
    const val MESSAGE_TRANSLATE = "message.translate"
    /** 消息置顶 */
    const val MESSAGE_PIN = "message.pin"
    /** 编辑 */
    const val MESSAGE_EDIT = "message.edit"
    /** 举报 */
    const val MESSAGE_REPORT = "message.report"
    /** 话题 */
    const val MESSAGE_THREAD = "message.thread"
    /** 快捷回复 */
    const val QUICK_REPLY = "quickReply"
    /** 语音通话 */
    const val CALL_AUDIO = "call.audio"
    /** 视频通话 */
    const val CALL_VIDEO = "call.video"
    /** 语音转文字 */
    const val MESSAGE_VOICE_TO_TEXT = "message.voiceToText"
}

object SlotIds {
    /** 气泡上方 */
    const val MESSAGE_BUBBLE_TOP = "message.bubbleTop"
    /** 气泡下方（如表情回应） */
    const val MESSAGE_BUBBLE_BOTTOM = "message.bubbleBottom"
    /** 消息状态区域 */
    const val MESSAGE_STATUS = "message.status"
    /** 输入框上方（如引用预览） */
    const val COMPOSER_TOP = "composer.top"
    /** 输入框下方 */
    const val COMPOSER_BOTTOM = "composer.bottom"
    /** 会话列表项右侧 */
    const val CONVERSATION_ITEM_TRAILING = "conversation.itemTrailing"
    /** 聊天页顶部横幅 */
    const val CHAT_BANNER = "chat.banner"
}

object ActionListIds {
    /** 加号面板，网格分页，默认每行 4 个、每页 2 行 */
    const val COMPOSER_PLUS = "composer.plus"
    /** 消息长按菜单 */
    const val MESSAGE_LONG_PRESS = "message.longPress"
    /** 会话长按菜单 */
    const val CONVERSATION_LONG_PRESS = "conversation.longPress"
    /** 会话侧滑（移动端） */
    const val CONVERSATION_SWIPE = "conversation.swipe"
    /** 聊天页标题栏 */
    const val CHAT_HEADER_ACTIONS = "chat.headerActions"
    /** 用户资料页操作 */
    const val USER_PROFILE_ACTIONS = "userProfile.actions"
    /** 群详情页操作 */
    const val GROUP_DETAIL_ACTIONS = "groupDetail.actions"
    /** 群成员操作面板 */
    const val GROUP_MEMBER_ACTIONS = "groupMember.actions"
}

object MessageTypeIds {
    /** 文字 */
    const val TEXT = "text"
    /** 图片 */
    const val IMAGE = "image"
    /** 语音 */
    const val VOICE = "voice"
    /** 视频 */
    const val VIDEO = "video"
    /** 文件 */
    const val FILE = "file"
    /** 位置，消息体为 latitude、longitude、address、buildingName，扩展字段 coordType = gcj02，可选 thumbnailUrl */
    const val LOCATION = "location"
    /** 名片 */
    const val USER_CARD = "userCard"
    /** 合并转发消息，预览为 [聊天记录] */
    const val COMBINE = "combine"
}

object BuiltinPluginIds {
    /** 示例位置页、默认位置气泡、location.view 提示；可被地图插件替换 */
    const val LOCATION = "builtin.location"
    /** 名片消息的选择、发送和气泡 */
    const val CARD = "builtin.card"
    /** 文件消息的选择、发送、气泡和打开 */
    const val FILE = "builtin.file"
    /** 图片、视频、拍摄的选择、发送和气泡 */
    const val MEDIA = "builtin.media"
    /** 录音、发送、语音气泡和播放 */
    const val VOICE = "builtin.voice"
    /** 消息引用回复：输入框引用预览条、气泡内引用块、点击回跳原消息 */
    const val QUOTE = "builtin.quote"
    /** 消息编辑：已发文本消息编辑与“已编辑”角标展示 */
    const val EDIT = "builtin.edit"
    /** 消息置顶：聊天页顶部置顶横幅、置顶/取消置顶与置顶消息列表 */
    const val PIN = "builtin.pin"
    /** 消息转发与多选：单条转发、多选工具栏、逐条/合并转发与聊天记录详情页 */
    const val FORWARD = "builtin.forward"
    /** 消息举报：举报原因选择弹窗与提交举报 */
    const val REPORT = "builtin.report"
}

object FlowNames {
    /** 填写申请附言后发送 */
    const val CONTACT_ADD_FLOW = "contact.addFlow"
    const val CONTACT_REMOVE_FLOW = "contact.removeFlow"
    const val CONVERSATION_DELETE_FLOW = "conversation.deleteFlow"
    /** create 调用 group.create；openChat 打开新群的聊天页 */
    const val GROUP_CREATE_FLOW = "group.createFlow"
    /** 候选为联系人，排除已在群内的成员 */
    const val GROUP_INVITE_FLOW = "group.inviteFlow"
    /** 候选为群成员 */
    const val GROUP_KICK_FLOW = "group.kickFlow"
    const val GROUP_LEAVE_FLOW = "group.leaveFlow"
    const val GROUP_DESTROY_FLOW = "group.destroyFlow"
    const val GROUP_TRANSFER_FLOW = "group.transferFlow"
    const val MESSAGE_SEND_IMAGE_FLOW = "message.sendImageFlow"
    const val MESSAGE_SEND_VIDEO_FLOW = "message.sendVideoFlow"
    /** 拍照或录像后发送 */
    const val MESSAGE_SEND_CAPTURE_FLOW = "message.sendCaptureFlow"
    const val MESSAGE_SEND_FILE_FLOW = "message.sendFileFlow"
    const val MESSAGE_SEND_LOCATION_FLOW = "message.sendLocationFlow"
    const val MESSAGE_SEND_CARD_FLOW = "message.sendCardFlow"
    const val MESSAGE_SEND_VOICE_FLOW = "message.sendVoiceFlow"
    const val MESSAGE_RECALL_FLOW = "message.recallFlow"
    /** 选择转发目标后逐条转发消息 */
    const val MESSAGE_FORWARD_FLOW = "message.forwardFlow"
    /** 选择转发目标后合并转发为一条聊天记录消息 */
    const val MESSAGE_FORWARD_COMBINE_FLOW = "message.forwardCombineFlow"
    /** 选择举报分类与说明后提交举报 */
    const val MESSAGE_REPORT_FLOW = "message.reportFlow"
    /** 基于群消息创建话题并进入话题聊天页 */
    const val THREAD_CREATE_FLOW = "thread.createFlow"
}

object ContactAddFlowSteps {
    const val COMPOSE = "compose"
    const val SEND = "send"
}

object ContactRemoveFlowSteps {
    const val CONFIRM = "confirm"
    const val REMOVE = "remove"
}

object ConversationDeleteFlowSteps {
    const val CONFIRM = "confirm"
    const val DELETE = "delete"
}

object GroupCreateFlowSteps {
    const val SELECT_MEMBERS = "selectMembers"
    const val FILL_INFO = "fillInfo"
    const val CREATE = "create"
    const val OPEN_CHAT = "openChat"
}

object GroupInviteFlowSteps {
    const val SELECT_MEMBERS = "selectMembers"
    const val ADD = "add"
}

object GroupKickFlowSteps {
    const val SELECT_MEMBERS = "selectMembers"
    const val CONFIRM = "confirm"
    const val REMOVE = "remove"
}

object GroupLeaveFlowSteps {
    const val CONFIRM = "confirm"
    const val LEAVE = "leave"
    const val EXIT_TO_LIST = "exitToList"
}

object GroupDestroyFlowSteps {
    const val CONFIRM = "confirm"
    const val DESTROY = "destroy"
    const val EXIT_TO_LIST = "exitToList"
}

object GroupTransferFlowSteps {
    const val SELECT_MEMBER = "selectMember"
    const val CONFIRM = "confirm"
    const val TRANSFER = "transfer"
}

object MessageSendImageFlowSteps {
    const val PICK = "pick"
    const val SEND = "send"
}

object MessageSendVideoFlowSteps {
    const val PICK = "pick"
    const val SEND = "send"
}

object MessageSendCaptureFlowSteps {
    const val CAPTURE = "capture"
    const val SEND = "send"
}

object MessageSendFileFlowSteps {
    const val PICK = "pick"
    const val SEND = "send"
}

object MessageSendLocationFlowSteps {
    const val PICK = "pick"
    const val SEND = "send"
}

object MessageSendCardFlowSteps {
    const val PICK = "pick"
    const val CONFIRM = "confirm"
    const val SEND = "send"
}

object MessageSendVoiceFlowSteps {
    const val RECORD = "record"
    const val SEND = "send"
}

object MessageRecallFlowSteps {
    const val CONFIRM = "confirm"
    const val RECALL = "recall"
}

object MessageForwardFlowSteps {
    const val SELECT_TARGET = "selectTarget"
    const val FORWARD = "forward"
}

object MessageForwardCombineFlowSteps {
    const val SELECT_TARGET = "selectTarget"
    const val FORWARD_COMBINE = "forwardCombine"
}

object MessageReportFlowSteps {
    const val FILL_REASON = "fillReason"
    const val REPORT = "report"
}

object ThreadCreateFlowSteps {
    const val CREATE = "create"
    const val OPEN_THREAD = "openThread"
}

object ComposerPlusActions {
    /** 相册 */
    const val IMAGE = "image"
    /** 拍摄 */
    const val CAMERA = "camera"
    /** 视频 */
    const val VIDEO = "video"
    /** 文件 */
    const val FILE = "file"
    /** 位置 */
    const val LOCATION = "location"
    /** 名片 */
    const val CARD = "card"
    /** 快捷回复 */
    const val QUICK_REPLY = "quickReply"
    /** 语音通话 */
    const val CALL_AUDIO = "callAudio"
    /** 视频通话 */
    const val CALL_VIDEO = "callVideo"
}

object MessageLongPressActions {
    /** 复制 */
    const val COPY = "copy"
    /** 引用 */
    const val REPLY = "reply"
    /** 撤回 */
    const val RECALL = "recall"
    /** 删除 */
    const val DELETE = "delete"
    /** 转发 */
    const val FORWARD = "forward"
    /** 多选 */
    const val MULTI_SELECT = "multiSelect"
    /** 表情回应 */
    const val REACTION = "reaction"
    /** 翻译 */
    const val TRANSLATE = "translate"
    /** 转文字 */
    const val VOICE_TO_TEXT = "voiceToText"
    /** 置顶 */
    const val PIN = "pin"
    /** 编辑 */
    const val EDIT = "edit"
    /** 举报 */
    const val REPORT = "report"
    /** 话题 */
    const val THREAD = "thread"
}

object ConversationLongPressActions {
    /** 置顶 */
    const val PIN = "pin"
    /** 免打扰 */
    const val MUTE = "mute"
    /** 标为已读 */
    const val MARK_READ = "markRead"
    /** 清空聊天记录 */
    const val CLEAR_MESSAGES = "clearMessages"
    /** 删除 */
    const val DELETE = "delete"
}

object ConversationSwipeActions {
    /** 置顶 */
    const val PIN = "pin"
    /** 免打扰 */
    const val MUTE = "mute"
    /** 删除 */
    const val DELETE = "delete"
}

object ChatHeaderActionsActions {
    /** 语音通话 */
    const val CALL_AUDIO = "callAudio"
    /** 视频通话 */
    const val CALL_VIDEO = "callVideo"
}

object UserProfileActionsActions {
    /** 发消息 */
    const val SEND_MESSAGE = "sendMessage"
    /** 加好友 */
    const val ADD_CONTACT = "addContact"
    /** 删除好友 */
    const val REMOVE_CONTACT = "removeContact"
}

object GroupDetailActionsActions {
    /** 邀请成员 */
    const val INVITE = "invite"
    /** 移除成员 */
    const val KICK = "kick"
    /** 转让群主 */
    const val TRANSFER = "transfer"
    /** 话题 */
    const val THREAD = "thread"
    /** 退出群聊 */
    const val LEAVE = "leave"
    /** 解散群聊 */
    const val DESTROY = "destroy"
}

object GroupMemberActionsActions {
    /** 发消息 */
    const val SEND_MESSAGE = "sendMessage"
    /** 查看资料 */
    const val VIEW_PROFILE = "viewProfile"
    /** 设为管理员 */
    const val SET_ADMIN = "setAdmin"
    /** 移出群聊 */
    const val REMOVE = "remove"
}

/** 流程的一个步骤：id、类型（op / page / nav）和目标名字 */
data class FlowStepSpec(val id: String, val kind: String, val target: String)

object FlowStepSpecs {
    val contactAddFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("compose", "page", "requestCompose"),
        FlowStepSpec("send", "op", "contact.sendRequest"),
    )
    val contactRemoveFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("confirm", "op", "dialog.confirm"),
        FlowStepSpec("remove", "op", "contact.remove"),
    )
    val conversationDeleteFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("confirm", "op", "dialog.confirm"),
        FlowStepSpec("delete", "op", "conversation.delete"),
    )
    val groupCreateFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("selectMembers", "op", "members.select"),
        FlowStepSpec("fillInfo", "page", "groupInfoForm"),
        FlowStepSpec("create", "op", "group.create"),
        FlowStepSpec("openChat", "nav", "chat"),
    )
    val groupInviteFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("selectMembers", "op", "members.select"),
        FlowStepSpec("add", "op", "group.addMembers"),
    )
    val groupKickFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("selectMembers", "op", "members.select"),
        FlowStepSpec("confirm", "op", "dialog.confirm"),
        FlowStepSpec("remove", "op", "group.removeMembers"),
    )
    val groupLeaveFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("confirm", "op", "dialog.confirm"),
        FlowStepSpec("leave", "op", "group.leave"),
        FlowStepSpec("exitToList", "nav", "conversationList"),
    )
    val groupDestroyFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("confirm", "op", "dialog.confirm"),
        FlowStepSpec("destroy", "op", "group.destroy"),
        FlowStepSpec("exitToList", "nav", "conversationList"),
    )
    val groupTransferFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("selectMember", "op", "members.select"),
        FlowStepSpec("confirm", "op", "dialog.confirm"),
        FlowStepSpec("transfer", "op", "group.transferOwner"),
    )
    val messageSendImageFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("pick", "op", "media.pickImage"),
        FlowStepSpec("send", "op", "message.send"),
    )
    val messageSendVideoFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("pick", "op", "media.pickVideo"),
        FlowStepSpec("send", "op", "message.send"),
    )
    val messageSendCaptureFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("capture", "op", "media.capture"),
        FlowStepSpec("send", "op", "message.send"),
    )
    val messageSendFileFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("pick", "op", "file.pick"),
        FlowStepSpec("send", "op", "message.send"),
    )
    val messageSendLocationFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("pick", "op", "location.pick"),
        FlowStepSpec("send", "op", "message.send"),
    )
    val messageSendCardFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("pick", "op", "contact.pick"),
        FlowStepSpec("confirm", "op", "dialog.confirm"),
        FlowStepSpec("send", "op", "message.send"),
    )
    val messageSendVoiceFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("record", "op", "voice.record"),
        FlowStepSpec("send", "op", "message.send"),
    )
    val messageRecallFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("confirm", "op", "dialog.confirm"),
        FlowStepSpec("recall", "op", "message.recall"),
    )
    val messageForwardFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("selectTarget", "page", "forwardTarget"),
        FlowStepSpec("forward", "op", "message.forward"),
    )
    val messageForwardCombineFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("selectTarget", "page", "forwardTarget"),
        FlowStepSpec("forwardCombine", "op", "message.forwardCombine"),
    )
    val messageReportFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("fillReason", "page", "reportMessage"),
        FlowStepSpec("report", "op", "message.report"),
    )
    val threadCreateFlow: List<FlowStepSpec> = listOf(
        FlowStepSpec("create", "op", "thread.create"),
        FlowStepSpec("openThread", "nav", "threadChat"),
    )
}
