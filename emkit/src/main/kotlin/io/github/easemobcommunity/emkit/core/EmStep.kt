package io.github.easemobcommunity.emkit.core

/**
 * A single step in an [EmFlow].
 *
 * Two variants:
 *   [UiStep]     — push a named page and await the user's [PageResult].
 *   [ActionStep] — run a suspending action (network call, side effect, etc.); no UI.
 *
 * The name [EmStep] avoids collisions with platform-reserved names (e.g. Flutter's `Flow`).
 */
interface EmStep {
    val id: String
}

/** Pushes the page registered under [id] and awaits the user's [PageResult]. */
class UiStep(override val id: String) : EmStep

/**
 * Runs a suspending [action] with the live [FlowSession].
 * Any exception thrown propagates to the flow runner as [FlowEvent.Failed].
 */
class ActionStep(
    override val id: String,
    val action: suspend (FlowSession) -> Unit
) : EmStep
