package io.github.easemobcommunity.emkit.core

/**
 * Lifecycle events emitted by the kit when a flow run ends.
 * Subscribe via [EmKit.onFlowEvent] before launching a flow.
 */
sealed class FlowEvent {
    /** Flow reached its last step and completed normally. */
    data class Completed(
        val flowName: String,
        val sessionId: String
    ) : FlowEvent()

    /** User pressed back past the first step — flow was abandoned. */
    data class Cancelled(
        val flowName: String,
        val sessionId: String
    ) : FlowEvent()

    /** An action step (or the flow runner itself) threw an exception. */
    data class Failed(
        val flowName: String,
        val sessionId: String,
        val error: Throwable
    ) : FlowEvent()
}
