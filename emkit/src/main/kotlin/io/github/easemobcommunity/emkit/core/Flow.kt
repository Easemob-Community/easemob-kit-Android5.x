package io.github.easemobcommunity.emkit.core

/**
 * A named, ordered list of flow steps that supports structural edits by step id.
 */
class KitFlow(val name: String) {
    private val steps = mutableListOf<FlowStepEntry>()

    fun reset() = steps.clear()

    fun addStep(entry: FlowStepEntry) {
        steps.add(entry)
    }

    fun insertBefore(stepId: String, step: FlowStepEntry) {
        val idx = steps.indexOfFirst { it.id == stepId }
        if (idx >= 0) steps.add(idx, step) else steps.add(step)
    }

    fun insertAfter(stepId: String, step: FlowStepEntry) {
        val idx = steps.indexOfFirst { it.id == stepId }
        if (idx >= 0) steps.add(idx + 1, step) else steps.add(step)
    }

    fun replace(stepId: String, entry: FlowStepEntry) {
        val idx = steps.indexOfFirst { it.id == stepId }
        if (idx >= 0) steps[idx] = entry
    }

    fun remove(stepId: String) {
        steps.removeAll { it.id == stepId }
    }

    fun getSteps(): List<FlowStepEntry> = steps.toList()
}

/** Registry of named flows. */
class FlowRegistry {
    val contactAdd = KitFlow("contact.add")

    fun reset() {
        contactAdd.reset()
    }
}
