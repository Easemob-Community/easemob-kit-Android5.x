package io.github.easemobcommunity.emkit.core

/**
 * Interface that steps use to show UI pages.
 * Implemented by KitViewModel. Steps that do not need UI simply never call it.
 */
interface FlowUiDelegate {
    /**
     * Push and show the step UI identified by [stepId].
     * Suspends until the user submits a result.
     * [forward] = true when navigating forward (push Fragment), false when re-entering after back.
     */
    suspend fun showStep(stepId: String, ctx: FlowContext, forward: Boolean): StepResult<Unit>
}

/** A single flow step. */
interface FlowStep {
    val id: String
    suspend fun execute(ctx: FlowContext, ui: FlowUiDelegate, forward: Boolean): StepResult<Unit>
}

/** A step that delegates entirely to the UI delegate (built-in or host Fragment). */
class UiStep(override val id: String) : FlowStep {
    override suspend fun execute(ctx: FlowContext, ui: FlowUiDelegate, forward: Boolean): StepResult<Unit> =
        ui.showStep(id, ctx, forward)
}

data class FlowStepEntry(val id: String, val step: FlowStep)
