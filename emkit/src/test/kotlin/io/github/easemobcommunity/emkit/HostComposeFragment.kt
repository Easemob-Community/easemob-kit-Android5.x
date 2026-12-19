package io.github.easemobcommunity.emkit

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.easemobcommunity.emkit.ui.BaseStepFragment

/**
 * Host-provided step Fragment used in T5.
 * Simulates a host page registered under a custom stepId.
 * The test drives vm.submitPageResult directly — this Fragment only needs to exist
 * as a registered class.
 */
class HostComposeFragment : BaseStepFragment() {
    override val stepId = "hostCompose"

    @Composable
    override fun StepContent() {
        Text("Host page — complete('from host')")
    }
}
