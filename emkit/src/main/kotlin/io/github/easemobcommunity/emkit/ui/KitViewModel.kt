package io.github.easemobcommunity.emkit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.easemobcommunity.emkit.core.ActionStep
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.FlowEvent
import io.github.easemobcommunity.emkit.core.PageResult
import io.github.easemobcommunity.emkit.core.UiStep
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
 * Hosts the running flow coroutine and the navigation adapter state.
 *
 * Session-based design (Round 2):
 *   - [sessionId] is set once when the flow starts and survives Activity recreation.
 *   - Business state lives in [EmKit.sessions]; Fragments look it up via sessionId.
 *   - [fragmentsOnStack] is maintained by KitActivity's OnBackStackChangedListener.
 *     The flow runner uses it to decide whether to push a new Fragment or just await
 *     the already-visible one's result (re-entry after back-navigation).
 *
 * Process death (T11):
 *   - Explicitly out of scope. If the process dies, EmKit's in-memory session table is
 *     cleared. KitActivity detects the missing session on recreation and finishes gracefully.
 *   - The ViewModel's flow coroutine is cancelled with the ViewModel's scope.
 */
class KitViewModel : ViewModel() {

    // ---- Session ----

    var sessionId: String? = null
        private set

    // ---- Navigation ----

    private val _navChannel = Channel<NavCommand>(capacity = Channel.UNLIMITED)
    /** KitActivity collects this to perform Fragment transactions. */
    val navCommands: Flow<NavCommand> = _navChannel.receiveAsFlow()

    /** Id of the step currently shown. Used by tests to verify flow progress. */
    private val _currentStepId = MutableStateFlow<String?>(null)
    val currentStepId: StateFlow<String?> = _currentStepId

    /**
     * Number of Fragments currently on the FragmentManager back stack.
     * Updated by KitActivity via [onBackStackSizeChanged].
     * Used by [presentUi] to decide whether to push a new Fragment.
     */
    var fragmentsOnStack: Int = 0
        internal set

    // ---- Page result channel ----

    /**
     * Channel through which Fragments post their [PageResult].
     * The flow coroutine calls [receive] once per UI step.
     * Channel(UNLIMITED) so results buffered during the brief recreation gap.
     */
    internal val pageResultChannel = Channel<PageResult>(capacity = Channel.UNLIMITED)

    private var flowStarted = false

    /** Called once by KitActivity on fresh launch (not recreation). */
    fun startFlow(sid: String) {
        if (flowStarted) return
        flowStarted = true
        sessionId = sid
        viewModelScope.launch { runFlow(sid) }
    }

    // ---- Flow runner ----

    private suspend fun runFlow(sid: String) {
        val session = EmKit.getSession(sid)
        if (session == null) {
            _navChannel.send(NavCommand.Finish)
            return
        }
        val flow = EmKit.flows.getFlow(session.flowName)
        if (flow == null) {
            _navChannel.send(NavCommand.Finish)
            return
        }
        val steps = flow.getSteps()

        try {
            var i = 0
            while (i in steps.indices) {
                session.stepIndex = i
                when (val step = steps[i]) {
                    is UiStep -> when (presentUi(step.id, i)) {
                        PageResult.Ok -> i++
                        PageResult.Back -> {
                            i--
                            if (i < 0) {
                                EmKit.removeSession(sid)
                                EmKit.emitFlowEvent(FlowEvent.Cancelled(session.flowName, sid))
                                _navChannel.send(NavCommand.Finish)
                                return
                            }
                        }
                    }
                    is ActionStep -> {
                        step.action(session)
                        i++
                    }
                    else -> i++ // future step types: skip
                }
            }
            EmKit.removeSession(sid)
            EmKit.emitFlowEvent(FlowEvent.Completed(session.flowName, sid))
            _navChannel.send(NavCommand.Finish)
        } catch (e: Exception) {
            EmKit.removeSession(sid)
            EmKit.emitFlowEvent(FlowEvent.Failed(session.flowName, sid, e))
            _navChannel.send(NavCommand.Finish)
        }
    }

    /**
     * Navigation adapter: the only site that decides whether to push a Fragment.
     *
     * Push only when the back stack doesn't yet contain this step's Fragment.
     * On re-entry after back-navigation the Fragment is already on the stack —
     * we just wait for a new [PageResult] from it.
     */
    private suspend fun presentUi(stepId: String, stepIndex: Int): PageResult {
        _currentStepId.value = stepId
        if (fragmentsOnStack < stepIndex + 1) {
            _navChannel.send(NavCommand.Push(stepId))
        }
        return pageResultChannel.receive()
    }

    /** Called by [BaseStepFragment] to deliver the user's page result. */
    fun submitPageResult(result: PageResult) {
        pageResultChannel.trySend(result)
    }

    /** Called by KitActivity's OnBackStackChangedListener. */
    fun onBackStackSizeChanged(size: Int) {
        fragmentsOnStack = size
    }
}
