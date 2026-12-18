package io.github.easemobcommunity.emkit.core

import android.content.Context

/** A named intent with a typed payload. */
class Intent<P>(val name: String)

/** System for binding and emitting named intents. */
class IntentSystem {
    private val handlers = mutableMapOf<String, (Any?, Context) -> Unit>()

    @Suppress("UNCHECKED_CAST")
    fun <P> bind(intent: Intent<P>, handler: (P, Context) -> Unit) {
        handlers[intent.name] = handler as (Any?, Context) -> Unit
    }

    @Suppress("UNCHECKED_CAST")
    fun <P> emit(intent: Intent<P>, payload: P, context: Context) {
        val h = handlers[intent.name] ?: error("No handler bound for intent '${intent.name}'")
        h(payload, context)
    }

    fun reset() = handlers.clear()
}
