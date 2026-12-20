package io.github.easemobcommunity.emkit.core

import androidx.compose.runtime.Composable
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.OpFinishedPayload
import io.github.easemobcommunity.emkit.catalog.OpStartedPayload

/**
 * 环信 UIKit 全局核心单例。
 *
 * 统一承载：
 * - 操作注册表（register / override / intercept / on / run）
 * - 意图系统（intents）与流程注册表（flows）
 * - 流程会话表（createSession / getSession / removeSession）
 * - 流程与全局事件总线（onFlowEvent / onEvent / emitEvent）
 * - 消息收发中间件（beforeSend / afterReceive）
 * - 插件管理与冲突检测（installPlugins / notifyPluginLogin / notifyPluginLogout）
 * - UI 扩展点（消息渲染器、菜单动作列表定制、插槽渲染）
 */
object EmKit {
    /** 当前 UIKit 版本号 */
    const val VERSION = "0.2.2"

    /** 意图系统 */
    val intents = IntentSystem()

    /** 流程注册表 */
    val flows = FlowRegistry()

    // ---- 操作表 ----
    private val impls = mutableMapOf<String, suspend (Any?, OpContext) -> Any?>()
    private val opOwners = mutableMapOf<String, String>()
    private val interceptors = mutableMapOf<String, MutableList<suspend (Any?, suspend (Any?) -> Any?) -> Any?>>()
    private val listeners = mutableMapOf<String, MutableList<(Any?, Any?) -> Unit>>()

    // ---- 流程会话表 ----
    /**
     * 存活的流程会话，按 sessionId 索引。
     * 保持 internal 以便单元测试验证流程结束后的会话清理。
     */
    internal val sessions = mutableMapOf<String, FlowSession>()

    // ---- 事件监听 ----
    private val flowEventListeners = mutableListOf<(FlowEvent) -> Unit>()
    private val eventListeners = mutableMapOf<String, MutableList<(Any?) -> Unit>>()

    // ---- 消息收发中间件 ----
    private val beforeSendMiddlewares = mutableListOf<suspend (Message) -> Message?>()
    private val afterReceiveMiddlewares = mutableListOf<suspend (Message) -> Message?>()

    // ---- UI 扩展点 ----
    private val messageRenderers = mutableMapOf<String, @Composable (Message) -> Unit>()
    private val rendererOwners = mutableMapOf<String, String>()
    private val actionCustomizers = mutableMapOf<String, MutableList<(List<EmAction>) -> List<EmAction>>>()
    private val slotRenderers = mutableMapOf<String, @Composable (Any?) -> Unit>()

    // ---- 插件状态 ----
    private val installedPlugins = mutableListOf<EmKitPlugin>()
    private val builtinPluginIds = mutableSetOf<String>()

    // ---- 生命周期 ----

    /** 重置全部状态（主要用于单元测试与退出清理） */
    fun reset() {
        impls.clear()
        opOwners.clear()
        interceptors.clear()
        listeners.clear()
        sessions.clear()
        flowEventListeners.clear()
        eventListeners.clear()
        beforeSendMiddlewares.clear()
        afterReceiveMiddlewares.clear()
        messageRenderers.clear()
        rendererOwners.clear()
        actionCustomizers.clear()
        slotRenderers.clear()
        installedPlugins.clear()
        builtinPluginIds.clear()
        intents.reset()
        flows.reset()
    }

    // ---- 会话管理 ----

    /** 创建并登记流程会话 */
    fun createSession(session: FlowSession) {
        sessions[session.sessionId] = session
    }

    /** 查询流程会话（进程被杀后返回 null） */
    fun getSession(sessionId: String): FlowSession? = sessions[sessionId]

    /** 移除已结束的流程会话 */
    fun removeSession(sessionId: String) {
        sessions.remove(sessionId)
    }

    // ---- 流程事件 ----

    /** 订阅流程生命周期事件（Completed / Cancelled / Failed） */
    fun onFlowEvent(listener: (FlowEvent) -> Unit) {
        flowEventListeners.add(listener)
    }

    /** 向监听者派发流程事件 */
    internal fun emitFlowEvent(event: FlowEvent) {
        flowEventListeners.forEach { it(event) }
    }

    // ---- 全局事件总线 ----

    /**
     * 订阅全局命名事件（如 EventNames.FEATURE_UNAVAILABLE / FEEDBACK / OP_STARTED 等）。
     * 返回取消订阅函数；UIKit 在登出时不会清空宿主注册的监听。
     */
    fun onEvent(eventName: String, listener: (Any?) -> Unit): () -> Unit {
        val list = eventListeners.getOrPut(eventName) { mutableListOf() }
        list.add(listener)
        return { list.remove(listener) }
    }

    /** 发出全局命名事件 */
    fun emitEvent(eventName: String, payload: Any? = null) {
        eventListeners[eventName]?.toList()?.forEach { it(payload) }
    }

    // ---- 消息中间件管道 ----

    /** 注册发送前中间件：返回修改后的消息，或返回 null 取消发送 */
    fun addBeforeSendMiddleware(middleware: suspend (Message) -> Message?) {
        beforeSendMiddlewares.add(middleware)
    }

    /** 注册接收后中间件：返回修改后的消息，或返回 null 过滤该消息 */
    fun addAfterReceiveMiddleware(middleware: suspend (Message) -> Message?) {
        afterReceiveMiddlewares.add(middleware)
    }

    /** 执行发送前中间件管道 */
    internal suspend fun runBeforeSend(message: Message): Message? {
        var current: Message? = message
        for (mw in beforeSendMiddlewares) {
            current = current?.let { mw(it) } ?: return null
        }
        return current
    }

    /** 执行接收后中间件管道 */
    internal suspend fun runAfterReceive(message: Message): Message? {
        var current: Message? = message
        for (mw in afterReceiveMiddlewares) {
            current = current?.let { mw(it) } ?: return null
        }
        return current
    }

    // ---- UI 扩展点 ----

    /** 全局注册消息气泡渲染器（按消息类型标识，如 MessageTypeIds.LOCATION） */
    fun registerMessageRenderer(
        messageType: String,
        renderer: @Composable (Message) -> Unit
    ) {
        messageRenderers[messageType] = renderer
        rendererOwners[messageType] = "host"
    }

    /** 查询指定消息类型的自定义渲染器 */
    fun getMessageRenderer(messageType: String): (@Composable (Message) -> Unit)? =
        messageRenderers[messageType]

    /** 定制指定菜单列表的动作项（如 ActionListIds.COMPOSER_PLUS / MESSAGE_LONG_PRESS） */
    fun customizeActions(
        listId: String,
        transform: (List<EmAction>) -> List<EmAction>
    ) {
        actionCustomizers.getOrPut(listId) { mutableListOf() }.add(transform)
    }

    /** 结合全部定制器计算最终动作列表 */
    fun resolveActions(listId: String, defaults: List<EmAction>): List<EmAction> {
        var current = defaults
        actionCustomizers[listId]?.forEach { transform ->
            current = transform(current)
        }
        return current.filter { it.visible }
    }

    /** 注册指定插槽的 Compose 渲染器（如 SlotIds.CHAT_BANNER / MESSAGE_BUBBLE_BOTTOM） */
    fun registerSlot(slotId: String, renderer: @Composable (Any?) -> Unit) {
        slotRenderers[slotId] = renderer
    }

    /** 查询指定插槽的渲染器 */
    fun getSlot(slotId: String): (@Composable (Any?) -> Unit)? = slotRenderers[slotId]

    // ---- 插件管理 ----

    /**
     * 按顺序安装内置插件与宿主插件，执行依赖检查与所有权冲突检测。
     * 加载顺序：kit 内置插件 → 宿主插件（按列表顺序）→ 宿主后续自行调用的配置。
     */
    fun installPlugins(
        builtinPlugins: List<EmKitPlugin>,
        hostPlugins: List<EmKitPlugin> = emptyList()
    ) {
        val allToInstall = builtinPlugins + hostPlugins
        val availableIds = (installedPlugins.map { it.id } + allToInstall.map { it.id }).toSet()

        // 1. 依赖声明检查
        for (plugin in allToInstall) {
            for (dep in plugin.requires) {
                if (dep !in availableIds) {
                    throw EmPluginDependencyException(plugin.id, dep)
                }
            }
        }

        // 2. 先安装内置插件
        for (plugin in builtinPlugins) {
            if (installedPlugins.any { it.id == plugin.id }) continue
            builtinPluginIds.add(plugin.id)
            installSinglePlugin(plugin, isBuiltin = true)
        }

        // 3. 再按顺序安装宿主插件
        for (plugin in hostPlugins) {
            if (installedPlugins.any { it.id == plugin.id }) continue
            installSinglePlugin(plugin, isBuiltin = false)
        }
    }

    /** 获取当前已安装插件只读列表 */
    fun getInstalledPlugins(): List<EmKitPlugin> = installedPlugins.toList()

    /** 通知所有已安装插件：用户登录成功 */
    internal fun notifyPluginLogin(userId: String) {
        installedPlugins.forEach { it.onLogin(userId) }
    }

    /** 通知所有已安装插件：用户已登出 */
    internal fun notifyPluginLogout() {
        installedPlugins.forEach { it.onLogout() }
    }

    private fun installSinglePlugin(plugin: EmKitPlugin, isBuiltin: Boolean) {
        val api = object : EmPluginApi {
            @Suppress("UNCHECKED_CAST")
            override fun <I, O> registerOp(op: Op<I, O>, impl: suspend (I, OpContext) -> O) {
                checkOwnership(opOwners, "Op", op.name, plugin, isBuiltin)
                impls[op.name] = impl as suspend (Any?, OpContext) -> Any?
                opOwners[op.name] = plugin.id
            }

            override fun <I, O> interceptOp(op: Op<I, O>, fn: suspend (I, suspend (I) -> O) -> O) {
                intercept(op, fn)
            }

            @Suppress("UNCHECKED_CAST")
            override fun <I, O> overrideOp(op: Op<I, O>, impl: suspend (I, OpContext) -> O) {
                checkOwnership(opOwners, "Op", op.name, plugin, isBuiltin)
                impls[op.name] = impl as suspend (Any?, OpContext) -> Any?
                opOwners[op.name] = plugin.id
            }

            override fun registerMessageRenderer(
                messageType: String,
                renderer: @Composable (Message) -> Unit
            ) {
                checkOwnership(rendererOwners, "MessageRenderer", messageType, plugin, isBuiltin)
                messageRenderers[messageType] = renderer
                rendererOwners[messageType] = plugin.id
            }

            override fun customizeActions(
                listId: String,
                transform: (List<EmAction>) -> List<EmAction>
            ) {
                this@EmKit.customizeActions(listId, transform)
            }

            override fun emitEvent(eventName: String, payload: Any?) {
                this@EmKit.emitEvent(eventName, payload)
            }
        }
        plugin.install(api)
        installedPlugins.add(plugin)
    }

    /**
     * 所有权冲突检测：
     * - 插件替换 kit 内置插件属于正常情况，不算冲突；
     * - 两个非内置插件同时声明同一资源，且后者未在 replaces 中指明替换前者时直接报错。
     */
    private fun checkOwnership(
        ownerTable: Map<String, String>,
        resourceType: String,
        resourceId: String,
        newPlugin: EmKitPlugin,
        isBuiltin: Boolean
    ) {
        val existing = ownerTable[resourceId] ?: return
        if (existing == newPlugin.id) return
        // 允许宿主插件替换内置插件
        if (!isBuiltin && existing in builtinPluginIds) return
        // 允许显式声明 replaces 的插件替换目标插件
        if (existing in newPlugin.replaces) return
        throw EmPluginConflictException(resourceType, resourceId, existing, newPlugin.id)
    }

    // ---- 操作表（Op） ----

    /** 注册默认操作实现 */
    @Suppress("UNCHECKED_CAST")
    fun <I, O> register(op: Op<I, O>, impl: suspend (I, OpContext) -> O) {
        impls[op.name] = impl as suspend (Any?, OpContext) -> Any?
    }

    /** 宿主替换操作实现（优先级最高） */
    @Suppress("UNCHECKED_CAST")
    fun <I, O> override(op: Op<I, O>, impl: suspend (I, OpContext) -> O) {
        impls[op.name] = impl as suspend (Any?, OpContext) -> Any?
        opOwners[op.name] = "host"
    }

    /** 注册洋葱式拦截器（后注册的位于外层） */
    @Suppress("UNCHECKED_CAST")
    fun <I, O> intercept(op: Op<I, O>, fn: suspend (I, suspend (I) -> O) -> O) {
        interceptors.getOrPut(op.name) { mutableListOf() }
            .add(fn as suspend (Any?, suspend (Any?) -> Any?) -> Any?)
    }

    /** 观察操作执行成功后的结果 */
    @Suppress("UNCHECKED_CAST")
    fun <I, O> on(op: Op<I, O>, listener: (I, O) -> Unit) {
        listeners.getOrPut(op.name) { mutableListOf() }
            .add(listener as (Any?, Any?) -> Unit)
    }

    /** 检查指定操作是否已注册 */
    fun hasOp(op: Op<*, *>): Boolean = impls.containsKey(op.name)

    /**
     * 执行指定命名操作：
     * 1. 发出 op.started 事件；
     * 2. 按洋葱模型穿过全部拦截器并调用基础实现；
     * 3. 成功时通知 on() 监听者并发出 op.finished 事件；
     * 4. 异常时发出带 errorCode 的 op.finished 事件并重新抛出异常。
     */
    @Suppress("UNCHECKED_CAST")
    suspend fun <I, O> run(op: Op<I, O>, input: I): O {
        val base = impls[op.name] ?: error("No implementation registered for op '${op.name}'")
        val chain = interceptors[op.name] ?: emptyList()

        emitEvent(EventNames.OP_STARTED, OpStartedPayload(op = op.name))

        var fn: suspend (Any?) -> Any? = { i -> base(i, OpContext) }
        for (interceptor in chain) {
            val inner = fn
            fn = { i -> interceptor(i, inner) }
        }

        return try {
            val result = fn(input) as O
            listeners[op.name]?.forEach { it(input, result) }
            emitEvent(EventNames.OP_FINISHED, OpFinishedPayload(op = op.name, errorCode = null))
            result
        } catch (t: Throwable) {
            emitEvent(
                EventNames.OP_FINISHED,
                OpFinishedPayload(op = op.name, errorCode = t.message ?: t.javaClass.simpleName)
            )
            throw t
        }
    }
}
