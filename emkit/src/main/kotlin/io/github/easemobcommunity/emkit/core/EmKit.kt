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
    const val VERSION = "0.3.1"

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
    // 消息长按菜单定制器（按 owner 记录以便 replaces 替换内置插件时清理旧项）
    private val messageActionCustomizers = mutableListOf<Pair<String, (Message, List<EmAction>) -> List<EmAction>>>()
    // 多插件插槽渲染表：同一 slotId 允许多个插件叠加渲染，不互相覆盖
    private val slotRenderers = mutableMapOf<String, MutableList<Pair<String, @Composable (Any?) -> Unit>>>()
    // 插件/宿主命名页面注册表（支持 threadList / threadChat 等独立页面扩展）
    private val pageRenderers = mutableMapOf<String, EmPageRenderer>()
    private val pageOwners = mutableMapOf<String, String>()
    // 全局页面跳转回调（由 EmKitHomeScreen 或宿主路由绑定，供插件直接请求打开命名页面）
    @Volatile
    private var pageNavigator: ((pageId: String, args: Map<String, Any?>) -> Unit)? = null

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
        messageActionCustomizers.clear()
        slotRenderers.clear()
        pageRenderers.clear()
        pageOwners.clear()
        pageNavigator = null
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

    /** 宿主定制消息长按菜单动作列表（可拿到当前长按的 Message 实体） */
    fun customizeMessageActions(
        transform: (Message, List<EmAction>) -> List<EmAction>
    ) {
        messageActionCustomizers.add("host" to transform)
    }

    /** 结合全部插件与宿主定制器计算消息长按菜单的最终动作列表 */
    fun resolveMessageActions(message: Message, defaults: List<EmAction>): List<EmAction> {
        var current = defaults
        messageActionCustomizers.forEach { (_, transform) ->
            current = transform(message, current)
        }
        // 同时兼容通过 ActionListIds.MESSAGE_LONG_PRESS 注册的通用定制器
        return resolveActions(
            io.github.easemobcommunity.emkit.catalog.ActionListIds.MESSAGE_LONG_PRESS,
            current
        )
    }

    /** 向指定插槽追加 Compose 渲染器（多插件叠加渲染，不互相覆盖） */
    fun registerSlot(slotId: String, renderer: @Composable (Any?) -> Unit) {
        slotRenderers.getOrPut(slotId) { mutableListOf() }.add("host" to renderer)
    }

    /** 获取指定插槽的全部已注册渲染器（按注册顺序叠加） */
    fun getSlots(slotId: String): List<@Composable (Any?) -> Unit> =
        slotRenderers[slotId]?.map { it.second }.orEmpty()

    /**
     * 查询指定插槽的组合渲染器（兼容旧调用方）：
     * 若有多个插件注册了同一插槽，将按注册顺序依次叠加渲染。
     */
    fun getSlot(slotId: String): (@Composable (Any?) -> Unit)? {
        val list = getSlots(slotId)
        if (list.isEmpty()) return null
        return { payload ->
            list.forEach { renderer -> renderer(payload) }
        }
    }

    /** 便捷 Compose 渲染辅助：依次叠加渲染指定插槽的所有已注册插件视图 */
    @Composable
    fun RenderSlot(slotId: String, payload: Any? = null) {
        val list = getSlots(slotId)
        list.forEach { renderer -> renderer(payload) }
    }

    /** 注册命名页面（宿主调用优先级最高） */
    fun registerPage(pageId: String, renderer: EmPageRenderer) {
        pageRenderers[pageId] = renderer
        pageOwners[pageId] = "host"
    }

    /** 获取指定命名页面的渲染器 */
    fun getPage(pageId: String): EmPageRenderer? = pageRenderers[pageId]

    /** 判断指定命名页面是否已注册 */
    fun hasPage(pageId: String): Boolean = pageRenderers.containsKey(pageId)

    /** 绑定全局页面导航器（由 EmKitHomeScreen 或宿主路由在进入时绑定） */
    fun setPageNavigator(navigator: ((pageId: String, args: Map<String, Any?>) -> Unit)?) {
        pageNavigator = navigator
    }

    /** 请求打开指定命名页面（供插件在点击入口时触发导航） */
    fun navigateToPage(pageId: String, args: Map<String, Any?> = emptyMap()): Boolean {
        val nav = pageNavigator ?: return false
        nav(pageId, args)
        return true
    }

    /** 查询指定 ID 的插件是否已安装 */
    fun isPluginInstalled(pluginId: String): Boolean =
        installedPlugins.any { it.id == pluginId }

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
        // 若新插件声明了 replaces，则移除被替换插件注册的插槽与消息菜单定制器，避免页面叠加双份 UI
        if (plugin.replaces.isNotEmpty()) {
            val replacedSet = plugin.replaces.toSet()
            slotRenderers.values.forEach { list ->
                list.removeAll { it.first in replacedSet }
            }
            messageActionCustomizers.removeAll { it.first in replacedSet }
        }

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

            override fun customizeMessageActions(
                transform: (Message, List<EmAction>) -> List<EmAction>
            ) {
                messageActionCustomizers.add(plugin.id to transform)
            }

            override fun registerSlot(
                slotId: String,
                renderer: @Composable (Any?) -> Unit
            ) {
                slotRenderers.getOrPut(slotId) { mutableListOf() }.add(plugin.id to renderer)
            }

            override fun registerPage(
                pageId: String,
                renderer: EmPageRenderer
            ) {
                checkOwnership(pageOwners, "Page", pageId, plugin, isBuiltin)
                pageRenderers[pageId] = renderer
                pageOwners[pageId] = plugin.id
            }

            override fun addBeforeSendMiddleware(middleware: suspend (Message) -> Message?) {
                this@EmKit.addBeforeSendMiddleware(middleware)
            }

            override fun addAfterReceiveMiddleware(middleware: suspend (Message) -> Message?) {
                this@EmKit.addAfterReceiveMiddleware(middleware)
            }

            override fun onEvent(eventName: String, listener: (Any?) -> Unit): () -> Unit {
                return this@EmKit.onEvent(eventName, listener)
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
