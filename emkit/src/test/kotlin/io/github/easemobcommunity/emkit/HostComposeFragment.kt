package io.github.easemobcommunity.emkit

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.easemobcommunity.emkit.ui.BaseStepFragment

/**
 * Host-provided step Fragment used in T5.
 * Simulates a host page that completes immediately with "from host".
 * In a real app the host would show UI and call complete() on user action.
 */
class HostComposeFragment : BaseStepFragment() {
    override val stepId = "hostCompose"

    // Set reason and submit when the view is ready.
    // The actual submitOk() call happens from onViewCreated (via super) through
    // the test driving vm.submitStepResult directly — so this Fragment only needs
    // to exist as a registered class; the test drives the ViewModel.
    @Composable
    override fun StepContent() {
        Text("Host page — complete('from host')")
    }
}
