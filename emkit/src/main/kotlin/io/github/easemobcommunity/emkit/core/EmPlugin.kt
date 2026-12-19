package io.github.easemobcommunity.emkit.core

import androidx.compose.runtime.Composable
import io.github.easemobcommunity.emkit.catalog.Message

/**
 * 插件所有权冲突异常。
 * 当两个非内置插件注册或覆盖同一个 Op、消息渲染器或插槽，且后者未在 replaces 中声明替换前者时抛出。
 */
class EmPluginConflictException(
    val resourceType: String,
    val resourceId: String,
    val existingOwner: String,
    val newOwner: String
) : IllegalStateException(
    "插件冲突：$resourceType '$resourceId' 已被 '$existingOwner' 注册，'$newOwner' 尝试重复注册且未声明 replaces"
)

/**
 * 插件依赖不满足异常。
 * 当插件声明的 requires 依赖未安装时，在 setup 阶段立即报错。
 */
class EmPluginDependencyException(
    val pluginId: String,
    val missingDependency: String
) : IllegalStateException(
    "插件依赖缺失：插件 '$pluginId' 依赖 '$missingDependency'，但未找到该插件"
)

/**
 * 环信 UIKit 插件接口。
 * 新能力（位置、名片、媒体、语音、表情回应、翻译等）以插件形式封装并显式注入。
 */
interface EmKitPlugin {
    /** 插件唯一标识（如 builtin.location、plugin.amap） */
    val id: String

    /** 插件语义化版本 */
    val version: String get() = "0.1.0"

    /** 依赖的其他插件 id 列表 */
    val requires: List<String> get() = emptyList()

    /** 声明替换的已有插件 id 列表（替换内置插件时也建议显式声明） */
    val replaces: List<String> get() = emptyList()

    /** 安装入口：通过公开扩展点 api 完成注册，不接触 kit 内部状态 */
    fun install(api: EmPluginApi)

    /** 登录成功生命周期回调 */
    fun onLogin(userId: String) {}

    /** 登出生命周期回调（如清理插件内部缓存） */
    fun onLogout() {}
}

/**
 * 暴露给插件的公开扩展点接口。
 * 能力与宿主扩展点保持一致，同时由 kit 记录每项注册的归属插件以做冲突检测。
 */
interface EmPluginApi {
    /** 注册或替换一个命名操作 */
    fun <I, O> registerOp(op: Op<I, O>, impl: suspend (I, OpContext) -> O)

    /** 洋葱式拦截一个命名操作 */
    fun <I, O> interceptOp(op: Op<I, O>, fn: suspend (I, suspend (I) -> O) -> O)

    /** 替换一个命名操作（计入所有权） */
    fun <I, O> overrideOp(op: Op<I, O>, impl: suspend (I, OpContext) -> O)

    /** 注册全局消息渲染器（按消息类型标识，如 MessageTypeIds.LOCATION） */
    fun registerMessageRenderer(
        messageType: String,
        renderer: @Composable (Message) -> Unit
    )

    /** 定制指定菜单列表的动作项 */
    fun customizeActions(
        listId: String,
        transform: (List<EmAction>) -> List<EmAction>
    )

    /** 发出公开事件 */
    fun emitEvent(eventName: String, payload: Any? = null)
}
