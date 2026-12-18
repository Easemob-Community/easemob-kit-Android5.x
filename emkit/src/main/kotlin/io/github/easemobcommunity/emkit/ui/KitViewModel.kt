package io.github.easemobcommunity.emkit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.easemobcommunity.emkit.core.FlowContext
import io.github.easemobcommunity.emkit.core.FlowStep
import io.github.easemobcommunity.emkit.core.FlowUiDelegate
import io.github.easemobcommunity.emkit.core.StepResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Navigation command emitted by the ViewModel and consumed once by KitActivity. */
sealed class NavCommand {
    data class Push(val stepId: String) : NavCommand()
    object Finish : NavCommand()
}

/**
 * Hosts the running flow coroutine.
 *
 * Activity recreation survival design:
 *   - ViewModel outlives configuration changes (standard lifecycle guarantee).
 *   - [_navChannel] is a Channel(UNLIMITED): events are buffered → survive the brief gap
 *     when the old Activity is destroyed and the new one subscribes.
 *   - [stepResultChannel] is awaited by the flow coroutine; after recreation the same
 *     Channel object exists (ViewModel retained) so the new Fragment instances can
 *     submit their results to the same suspended coroutine.
 *   - [stepDrafts] stores per-step in-progress text input so recreated Fragment instances
 *     can restore what the user typed without relying on SavedInstanceState.
 *   - Fragment back stack is restored by Android automatically; no re-push is needed.
 *
 * Process death: NOT handled — the ViewModel is destroyed together with the process,
 * so the flow must restart. SavedStateHandle wiring is left as future work.
 */
class KitViewModel : ViewModel(), FlowUiDelegate {

    // ---- Navigation ----

    private val _navChannel = Channel<NavCommand>(capacity = Channel.UNLIMITED)
    /** KitActivity collects this to perform Fragment transactions. */
    val navCommands: Flow<NavCommand> = _navChannel.receiveAsFlow()

    /** Id of the step currently shown. Used by tests and Fragments to know their role. */
    private val _currentStepId = MutableStateFlow<String?>(null)
    val currentStepId: StateFlow<String?> = _currentStepId

    // ---- Flow execution ----

    lateinit var flowCtx: FlowContext
        private set

    private var flowStarted = false

    /**
     * Per-step draft storage keyed by (stepId → fieldKey → value).
     * Survives Activity recreation because the ViewModel is retained.
     */
    private val stepDrafts = mutableMapOf<String, MutableMap<String, Any?>>()

    /**
     * Channel through which Fragments post their step results.
     * The flow coroutine calls [receive] once per UI step and suspends until the Fragment submits.
     */
    internal val stepResultChannel = Channel<StepResult<Any?>>(capacity = Channel.UNLIMITED)

    fun startFlow(steps: List<FlowStep>, ctx: FlowContext) {
        if (flowStarted) return
        flowStarted = true
        flowCtx = ctx
        viewModelScope.launch { runFlow(steps, ctx) }
    }

    private suspend fun runFlow(steps: List<FlowStep>, ctx: FlowContext) {
        var i = 0
        var lastI = -1

        while (i in steps.indices) {
            val forward = i > lastI
            lastI = i
            when (val result = steps[i].execute(ctx, ui = this, forward = forward)) {
                is StepResult.Ok    -> i++
                is StepResult.Back  -> {
                    lastI = i; i--
                    if (i < 0) { _navChannel.send(NavCommand.Finish); return }
                }
                is StepResult.Cancel -> { _navChannel.send(NavCommand.Finish); return }
            }
        }
        _navChannel.send(NavCommand.Finish)
    }

    // ---- FlowUiDelegate ----

    /**
     * Called by UI steps. Emits a Push command only when moving forward (new Fragment pushed).
     * When re-entering a step after Back, the Fragment is already on the back stack — no push needed.
     * Suspends until the Fragment calls [submitStepResult].
     */
    @Suppress("UNCHECKED_CAST")
    override suspend fun showStep(stepId: String, ctx: FlowContext, forward: Boolean): StepResult<Unit> {
        _currentStepId.value = stepId
        if (forward) _navChannel.send(NavCommand.Push(stepId))
        return stepResultChannel.receive() as StepResult<Unit>
    }

    /** Fragments call this to deliver their result to the suspended flow coroutine. */
    fun submitStepResult(result: StepResult<Unit>) {
        stepResultChannel.trySend(result)
    }

    // ---- Draft storage ----

    fun saveDraft(stepId: String, key: String, value: Any?) {
        stepDrafts.getOrPut(stepId) { mutableMapOf() }[key] = value
    }

    fun getDraft(stepId: String, key: String): Any? = stepDrafts[stepId]?.get(key)
}
