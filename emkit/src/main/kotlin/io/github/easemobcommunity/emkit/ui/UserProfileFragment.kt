package io.github.easemobcommunity.emkit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Built-in "userProfile" step.
 * Shows the userId and an "加好友" button that advances the flow.
 */
class UserProfileFragment : BaseStepFragment() {
    override val stepId = "userProfile"

    @Composable
    override fun StepContent() {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "User: ${flowCtx.data.userId}", modifier = Modifier)
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { submitOk() },
                modifier = Modifier
            ) {
                Text("加好友")
            }
        }
    }
}
