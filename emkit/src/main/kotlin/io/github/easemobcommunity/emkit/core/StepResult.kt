package io.github.easemobcommunity.emkit.core

/**
 * Result of a single flow step.
 *   Ok(value)  – step completed, advance to next step
 *   Back       – user navigated back; return to previous step (or cancel if first)
 *   Cancel     – user explicitly cancelled the entire flow
 */
sealed class StepResult<out T> {
    data class Ok<T>(val value: T) : StepResult<T>()
    object Back : StepResult<Nothing>()
    object Cancel : StepResult<Nothing>()
}
