package io.github.easemobcommunity.emkit.core

/**
 * Main kit singleton.
 *
 * API surface:
 *   register(op, impl)       – kit-internal default implementation
 *   run(op, input)           – execute with interceptor chain + fire listeners
 *   intercept(op, fn)        – wrap execution (last registered = outermost)
 *   override(op, impl)       – replace default implementation
 *   on(op, listener)         – observe successful results
 *   intents                  – IntentSystem
 *   flows                    – FlowRegistry
 */
object EmKit {
    val intents = IntentSystem()
    val flows = FlowRegistry()

    private val impls = mutableMapOf<String, suspend (Any?, OpContext) -> Any?>()
    private val interceptors = mutableMapOf<String, MutableList<suspend (Any?, suspend (Any?) -> Any?) -> Any?>>()
    private val listeners = mutableMapOf<String, MutableList<(Any?, Any?) -> Unit>>()

    fun reset() {
        impls.clear()
        interceptors.clear()
        listeners.clear()
        intents.reset()
        flows.reset()
    }

    @Suppress("UNCHECKED_CAST")
    fun <I, O> register(op: Op<I, O>, impl: suspend (I, OpContext) -> O) {
        impls[op.name] = impl as suspend (Any?, OpContext) -> Any?
    }

    @Suppress("UNCHECKED_CAST")
    fun <I, O> override(op: Op<I, O>, impl: suspend (I, OpContext) -> O) {
        impls[op.name] = impl as suspend (Any?, OpContext) -> Any?
    }

    @Suppress("UNCHECKED_CAST")
    fun <I, O> intercept(op: Op<I, O>, fn: suspend (I, suspend (I) -> O) -> O) {
        interceptors.getOrPut(op.name) { mutableListOf() }
            .add(fn as suspend (Any?, suspend (Any?) -> Any?) -> Any?)
    }

    @Suppress("UNCHECKED_CAST")
    fun <I, O> on(op: Op<I, O>, listener: (I, O) -> Unit) {
        listeners.getOrPut(op.name) { mutableListOf() }
            .add(listener as (Any?, Any?) -> Unit)
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun <I, O> run(op: Op<I, O>, input: I): O {
        val base = impls[op.name] ?: error("No implementation registered for op '${op.name}'")
        val chain = interceptors[op.name] ?: emptyList()

        // Build chain: last registered = outermost caller
        var fn: suspend (Any?) -> Any? = { i -> base(i, OpContext) }
        for (interceptor in chain) {
            val inner = fn
            fn = { i -> interceptor(i, inner) }
        }

        val result = fn(input) as O

        listeners[op.name]?.forEach { it(input, result) }

        return result
    }
}
