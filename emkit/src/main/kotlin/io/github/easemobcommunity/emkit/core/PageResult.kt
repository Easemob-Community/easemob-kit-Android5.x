package io.github.easemobcommunity.emkit.core

/**
 * Result of a navigation push — the NavAdapter's protocol with the flow runner.
 * Platform back-press detection is centralised in the NavAdapter (BaseStepFragment's
 * OnBackPressedCallback); no other site may interpret "back".
 */
sealed class PageResult {
    /** User completed this step successfully. */
    object Ok : PageResult()
    /** User pressed back (or gestured back). */
    object Back : PageResult()
}
