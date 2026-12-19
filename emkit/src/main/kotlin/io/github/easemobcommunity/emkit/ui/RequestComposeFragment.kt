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
 * Draft persistence (v2 — session-table design):
 *   - On open: reads [ContactAddData.reason] from the live session as the initial value.
 *   - On every keystroke: writes [ContactAddData.reason] directly to [flowSession].
 *   - On "发送": reason is already written; calls [submitOk] to advance the flow.
 *   - On back: [BaseStepFragment]'s callback posts [PageResult.Back] with no data.
 *     The session's reason field retains whatever the user last typed, so reopening the
 *     step (after forward navigation again) sees the previously typed value.
 *
 * No ViewModel draft map — the session is the single source of truth.
 * [rememberSaveable] is NOT needed here: session.data.reason is the durable store.
 */
class RequestComposeFragment : BaseStepFragment() {
    override val stepId = "requestCompose"

    @Composable
    override fun StepContent() {
        val session = flowSession
        // Initial value: whatever was last saved to the session (or empty on first entry).
        val initial = session?.data?.reason ?: ""
        var text by rememberSaveable { mutableStateOf(initial) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { newText ->
                    text = newText
                    // Live-write draft into session data — no ViewModel map needed.
                    session?.data?.reason = newText
                },
                label = { Text("申请理由") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = {
                // Reason is already written; just advance the flow.
                submitOk()
            }) {
                Text("发送")
            }
        }
    }
}
