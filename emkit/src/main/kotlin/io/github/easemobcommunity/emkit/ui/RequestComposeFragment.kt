package io.github.easemobcommunity.emkit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Built-in "requestCompose" step.
 *
 * Draft persistence:
 *   - Within a session (back/forward navigation): draft is stored in [KitViewModel.stepDrafts]
 *     and read as the initial value. Text changes are propagated live to the ViewModel.
 *   - Within an Activity recreation (T8): [rememberSaveable] saves the in-memory text in
 *     the Fragment's SavedInstanceState. After recreation the same text re-appears.
 *
 *   Both mechanisms work together: on first display (forward) the ViewModel's draft is used
 *   as the initial value; rememberSaveable handles the recreation case thereafter.
 */
class RequestComposeFragment : BaseStepFragment() {
    override val stepId = "requestCompose"

    @Composable
    override fun StepContent() {
        // Initial value: saved draft (from ViewModel, survives pop/push) or empty.
        val initial = viewModel.getDraft(stepId, "reason") as? String ?: ""

        // rememberSaveable survives Activity recreation (same Fragment instance lifetime).
        var text by rememberSaveable { mutableStateOf(initial) }

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { newText ->
                    text = newText
                    // Live-save to ViewModel so a re-pushed Fragment picks it up.
                    viewModel.saveDraft(stepId, "reason", newText)
                },
                label = { Text("申请理由") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = {
                flowCtx.data.reason = text
                submitOk()
            }) {
                Text("发送")
            }
        }
    }
}
