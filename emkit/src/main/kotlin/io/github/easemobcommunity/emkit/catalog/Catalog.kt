// 由 tools/catalog/gen.mjs 根据 spec/catalog.json 生成，请勿手工修改。
// catalog version 0.1.0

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

/** 位置，坐标使用 GCJ-02 */
data class Location(
    val latitude: Double,
    val longitude: Double,
    val name: String? = null,
    val address: String? = null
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
    val description: String? = null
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

/** contact.addFlow 的会话数据（ctx.data） */
data class ContactAddFlowData(
    val userId: String,
    val reason: String? = null
)

/** contact.removeFlow 的输入 */
data class ContactRemoveFlowInput(
    val userId: String
)

/** contact.removeFlow 的会话数据（ctx.data） */
data class ContactRemoveFlowData(
    val userId: String
)

/** conversation.deleteFlow 的输入 */
data class ConversationDeleteFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** conversation.deleteFlow 的会话数据（ctx.data） */
data class ConversationDeleteFlowData(
    val conversationId: String,
    val type: ConversationType
)

/** group.createFlow 的会话数据（ctx.data） */
data class GroupCreateFlowData(
    val memberIds: List<String>,
    val name: String? = null,
    val description: String? = null,
    val allowMemberInvite: Boolean,
    val groupId: String? = null
)

/** group.createFlow 的输出 */
data class GroupCreateFlowOutput(
    val groupId: String
)

/** group.inviteFlow 的输入 */
data class GroupInviteFlowInput(
    val groupId: String
)

/** group.inviteFlow 的会话数据（ctx.data） */
data class GroupInviteFlowData(
    val groupId: String,
    val userIds: List<String>
)

/** group.kickFlow 的输入 */
data class GroupKickFlowInput(
    val groupId: String
)

/** group.kickFlow 的会话数据（ctx.data） */
data class GroupKickFlowData(
    val groupId: String,
    val userIds: List<String>
)

/** group.leaveFlow 的输入 */
data class GroupLeaveFlowInput(
    val groupId: String
)

/** group.leaveFlow 的会话数据（ctx.data） */
data class GroupLeaveFlowData(
    val groupId: String
)

/** group.destroyFlow 的输入 */
data class GroupDestroyFlowInput(
    val groupId: String
)

/** group.destroyFlow 的会话数据（ctx.data） */
data class GroupDestroyFlowData(
    val groupId: String
)

/** group.transferFlow 的输入 */
data class GroupTransferFlowInput(
    val groupId: String
)

/** group.transferFlow 的会话数据（ctx.data） */
data class GroupTransferFlowData(
    val groupId: String,
    val newOwnerId: String? = null
)

/** message.sendImageFlow 的输入 */
data class MessageSendImageFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** message.sendImageFlow 的会话数据（ctx.data） */
data class MessageSendImageFlowData(
    val conversationId: String,
    val type: ConversationType,
    val files: List<MediaFile>
)

/** message.sendVideoFlow 的输入 */
data class MessageSendVideoFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** message.sendVideoFlow 的会话数据（ctx.data） */
data class MessageSendVideoFlowData(
    val conversationId: String,
    val type: ConversationType,
    val file: MediaFile? = null
)

/** message.sendCaptureFlow 的输入 */
data class MessageSendCaptureFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** message.sendCaptureFlow 的会话数据（ctx.data） */
data class MessageSendCaptureFlowData(
    val conversationId: String,
    val type: ConversationType,
    val file: MediaFile? = null
)

/** message.sendFileFlow 的输入 */
data class MessageSendFileFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** message.sendFileFlow 的会话数据（ctx.data） */
data class MessageSendFileFlowData(
    val conversationId: String,
    val type: ConversationType,
    val file: MediaFile? = null
)

/** message.sendLocationFlow 的输入 */
data class MessageSendLocationFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** message.sendLocationFlow 的会话数据（ctx.data） */
data class MessageSendLocationFlowData(
    val conversationId: String,
    val type: ConversationType,
    val location: Location? = null
)

/** message.sendCardFlow 的输入 */
data class MessageSendCardFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** message.sendCardFlow 的会话数据（ctx.data） */
data class MessageSendCardFlowData(
    val conversationId: String,
    val type: ConversationType,
    val userId: String? = null
)

/** message.sendVoiceFlow 的输入 */
data class MessageSendVoiceFlowInput(
    val conversationId: String,
    val type: ConversationType
)

/** message.sendVoiceFlow 的会话数据（ctx.data） */
data class MessageSendVoiceFlowData(
    val conversationId: String,
    val type: ConversationType,
    val file: MediaFile? = null
)

/** message.recallFlow 的输入 */
data class MessageRecallFlowInput(
    val messageId: String
)

/** message.recallFlow 的会话数据（ctx.data） */
data class MessageRecallFlowData(
    val messageId: String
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

object Ops {
    val authLogin = Op<AuthLoginInput, Unit>("auth.login")
    val authLogout = Op<Unit, Unit>("auth.logout")
    val conversationLoadList = Op<ConversationLoadListInput, ConversationLoadListOutput>("conversation.loadList")
    val conversationDelete = Op<ConversationDeleteInput, Unit>("conversation.delete")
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
    val groupLeave = Op<GroupLeaveInput, Unit>("group.leave")
    val groupDestroy = Op<GroupDestroyInput, Unit>("group.destroy")
    val groupTransferOwner = Op<GroupTransferOwnerInput, Unit>("group.transferOwner")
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
}

object Intents {
    val conversationTap = Intent<ConversationTapPayload>("conversation.tap")
    val conversationLongPress = Intent<ConversationLongPressPayload>("conversation.longPress")
    val contactTap = Intent<ContactTapPayload>("contact.tap")
    val contactRequestTap = Intent<ContactRequestTapPayload>("contactRequest.tap")
    val groupMemberTap = Intent<GroupMemberTapPayload>("groupMember.tap")
    val messageAvatarTap = Intent<MessageAvatarTapPayload>("message.avatarTap")
    val messageTap = Intent<MessageTapPayload>("message.tap")
    val messageLongPress = Intent<MessageLongPressPayload>("message.longPress")
    val chatInfoTap = Intent<ChatInfoTapPayload>("chat.infoTap")
    val userProfileAddContact = Intent<UserProfileAddContactPayload>("userProfile.addContact")
    val userProfileSendMessage = Intent<UserProfileSendMessagePayload>("userProfile.sendMessage")
    val groupDetailMembersTap = Intent<GroupDetailMembersTapPayload>("groupDetail.membersTap")
    val composerPlusAction = Intent<ComposerPlusActionPayload>("composer.plusAction")
    val contactsAddTap = Intent<Unit>("contacts.addTap")
    val conversationsCreateGroupTap = Intent<Unit>("conversations.createGroupTap")
}

object PageIds {
    /** 会话列表 */
    const val CONVERSATION_LIST = "conversationList"
    /** 聊天页（单聊、群聊） */
    const val CHAT = "chat"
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
