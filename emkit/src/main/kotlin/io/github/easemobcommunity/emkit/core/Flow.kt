package io.github.easemobcommunity.emkit.core

/**
 * A named, ordered list of [EmStep]s that supports structural edits by step id.
 * Renamed from `KitFlow` to `EmFlow` to avoid collisions with platform-reserved names.
 */
class EmFlow(val name: String) {
    private val steps = mutableListOf<EmStep>()

    fun reset() = steps.clear()

    fun addStep(step: EmStep) {
        steps.add(step)
    }

    fun insertBefore(stepId: String, step: EmStep) {
        val idx = steps.indexOfFirst { it.id == stepId }
        if (idx >= 0) steps.add(idx, step) else steps.add(step)
    }

    fun insertAfter(stepId: String, step: EmStep) {
        val idx = steps.indexOfFirst { it.id == stepId }
        if (idx >= 0) steps.add(idx + 1, step) else steps.add(step)
    }

    fun replace(stepId: String, step: EmStep) {
        val idx = steps.indexOfFirst { it.id == stepId }
        if (idx >= 0) steps[idx] = step
    }

    fun remove(stepId: String) {
        steps.removeAll { it.id == stepId }
    }

    fun getSteps(): List<EmStep> = steps.toList()
}

/** Registry of named flows. */
class FlowRegistry {
    val contactAdd = EmFlow("contact.add")

    /** Look up a flow by its [EmFlow.name]. */
    fun getFlow(name: String): EmFlow? = when (name) {
        "contact.add" -> contactAdd
        else -> null
    }

    fun reset() {
        contactAdd.reset()
    }
}
