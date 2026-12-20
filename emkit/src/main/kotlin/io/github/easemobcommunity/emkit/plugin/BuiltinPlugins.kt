package io.github.easemobcommunity.emkit.plugin

import io.github.easemobcommunity.emkit.catalog.BuiltinPluginIds
import io.github.easemobcommunity.emkit.catalog.ContactPickInput
import io.github.easemobcommunity.emkit.catalog.ContactPickOutput
import io.github.easemobcommunity.emkit.catalog.DialogConfirmInput
import io.github.easemobcommunity.emkit.catalog.DialogConfirmOutput
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeatureCustomPayload
import io.github.easemobcommunity.emkit.catalog.FilePickOutput
import io.github.easemobcommunity.emkit.catalog.Location
import io.github.easemobcommunity.emkit.catalog.LocationPickOutput
import io.github.easemobcommunity.emkit.catalog.LocationViewInput
import io.github.easemobcommunity.emkit.catalog.MediaCaptureInput
import io.github.easemobcommunity.emkit.catalog.MediaCaptureOutput
import io.github.easemobcommunity.emkit.catalog.MediaFile
import io.github.easemobcommunity.emkit.catalog.MediaPickImageInput
import io.github.easemobcommunity.emkit.catalog.MediaPickImageOutput
import io.github.easemobcommunity.emkit.catalog.MediaPickVideoOutput
import io.github.easemobcommunity.emkit.catalog.MembersSelectInput
import io.github.easemobcommunity.emkit.catalog.MembersSelectOutput
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.VoiceRecordInput
import io.github.easemobcommunity.emkit.catalog.VoiceRecordOutput
import io.github.easemobcommunity.emkit.core.EmKitPlugin
import io.github.easemobcommunity.emkit.core.EmPluginApi
import io.github.easemobcommunity.emkit.sdk.DataLayer

/**
 * 一期内置插件集合。
 * 环信 UIKit 自身的位置、名片、文件、媒体、语音及通用确认框均以内置插件形态提供，
 * 第三方插件或宿主均可通过 replaces / override 无缝替换。
 */
object BuiltinPlugins {

    /** 返回一期与二期全部默认内置插件 */
    fun all(): List<EmKitPlugin> = listOf(
        BuiltinLocationPlugin(),
        BuiltinCardPlugin(),
        BuiltinFilePlugin(),
        BuiltinMediaPlugin(),
        BuiltinVoicePlugin(),
        BuiltinCommonPlugin(),
        BuiltinQuotePlugin(),
        BuiltinEditPlugin(),
        BuiltinPinPlugin(),
        BuiltinForwardPlugin(),
        BuiltinReportPlugin()
    )
}

/**
 * 内置位置插件（builtin.location）。
 * 提供示例位置选择与查看占位事件；宿主接入高德/腾讯地图插件时声明 replaces = [BuiltinPluginIds.LOCATION] 即可替换。
 */
class BuiltinLocationPlugin : EmKitPlugin {
    override val id: String = BuiltinPluginIds.LOCATION

    override fun install(api: EmPluginApi) {
        // 默认位置选择：返回示例坐标（GCJ-02），方便未接入地图 SDK 时直接体验位置消息
        api.registerOp(Ops.locationPick) { _: Unit, _ ->
            LocationPickOutput(
                location = Location(
                    latitude = 39.996426,
                    longitude = 116.48105,
                    name = "望京 SOHO",
                    address = "北京市朝阳区望京街 10 号"
                )
            )
        }

        // 默认位置查看：发出 feature.custom 事件由宿主提示或跳转地图
        api.registerOp(Ops.locationView) { _: LocationViewInput, _ ->
            api.emitEvent(EventNames.FEATURE_CUSTOM, FeatureCustomPayload(actionId = "location.view"))
        }
    }
}

/**
 * 内置名片插件（builtin.card）。
 * 负责单选联系人用于发送名片消息。
 */
class BuiltinCardPlugin : EmKitPlugin {
    override val id: String = BuiltinPluginIds.CARD

    override fun install(api: EmPluginApi) {
        api.registerOp(Ops.contactPick) { input: ContactPickInput, _ ->
            // 优先从联系人或群成员取候选，若暂无好友则回退到已缓存用户，避免空列表崩溃
            val candidate = if (input.groupId != null) {
                DataLayer.getGroupMembers(input.groupId).firstOrNull()?.userId
            } else {
                DataLayer.contacts.value.firstOrNull()?.userId
                    ?: DataLayer.users.value.values.firstOrNull()?.userId
            } ?: throw IllegalStateException("暂无可选联系人")
            ContactPickOutput(userId = candidate)
        }
    }
}

/**
 * 内置文件插件（builtin.file）。
 * 提供文件选择默认入口，宿主或 UI 层可拦截接入系统 SAF 文件选择器。
 */
class BuiltinFilePlugin : EmKitPlugin {
    override val id: String = BuiltinPluginIds.FILE

    override fun install(api: EmPluginApi) {
        api.registerOp(Ops.filePick) { _: Unit, _ ->
            api.emitEvent(EventNames.FEATURE_CUSTOM, FeatureCustomPayload(actionId = "file.pick"))
            FilePickOutput(
                file = MediaFile(
                    localPath = "",
                    mimeType = "application/octet-stream",
                    fileName = "document.txt"
                )
            )
        }
    }
}

/**
 * 内置媒体插件（builtin.media）。
 * 涵盖相册选图、选视频与拍照/录像默认入口。
 */
class BuiltinMediaPlugin : EmKitPlugin {
    override val id: String = BuiltinPluginIds.MEDIA

    override fun install(api: EmPluginApi) {
        api.registerOp(Ops.mediaPickImage) { _: MediaPickImageInput, _ ->
            api.emitEvent(EventNames.FEATURE_CUSTOM, FeatureCustomPayload(actionId = "media.pickImage"))
            MediaPickImageOutput(files = emptyList())
        }

        api.registerOp(Ops.mediaPickVideo) { _: Unit, _ ->
            api.emitEvent(EventNames.FEATURE_CUSTOM, FeatureCustomPayload(actionId = "media.pickVideo"))
            MediaPickVideoOutput(
                file = MediaFile(localPath = "", mimeType = "video/mp4", fileName = "video.mp4")
            )
        }

        api.registerOp(Ops.mediaCapture) { input: MediaCaptureInput, _ ->
            api.emitEvent(EventNames.FEATURE_CUSTOM, FeatureCustomPayload(actionId = "media.capture.${input.mode.value}"))
            MediaCaptureOutput(
                file = MediaFile(
                    localPath = "",
                    mimeType = if (input.mode.value == "video") "video/mp4" else "image/jpeg"
                )
            )
        }
    }
}

/**
 * 内置语音插件（builtin.voice）。
 * 提供语音录制默认入口。
 */
class BuiltinVoicePlugin : EmKitPlugin {
    override val id: String = BuiltinPluginIds.VOICE

    override fun install(api: EmPluginApi) {
        api.registerOp(Ops.voiceRecord) { _: VoiceRecordInput, _ ->
            api.emitEvent(EventNames.FEATURE_CUSTOM, FeatureCustomPayload(actionId = "voice.record"))
            VoiceRecordOutput(
                file = MediaFile(
                    localPath = "",
                    mimeType = "audio/mp3",
                    fileName = "voice.mp3",
                    durationMs = 1000
                )
            )
        }
    }
}

/**
 * 内置通用交互插件（builtin.common）。
 * 提供确认框（dialog.confirm）与成员多选（members.select）的默认实现。
 */
class BuiltinCommonPlugin : EmKitPlugin {
    override val id: String = "builtin.common"

    override fun install(api: EmPluginApi) {
        api.registerOp(Ops.dialogConfirm) { _: DialogConfirmInput, _ ->
            // 默认返回确认，UI 层展示弹窗时可拦截/替换以等待用户点击
            DialogConfirmOutput(confirmed = true)
        }

        api.registerOp(Ops.membersSelect) { input: MembersSelectInput, _ ->
            val selected = input.preselected.filterNot { it in input.excluded }
            MembersSelectOutput(userIds = selected)
        }
    }
}
