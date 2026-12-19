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
 * Reads userId from the live [FlowSession] and shows an "加好友" button.
 */
class UserProfileFragment : BaseStepFragment() {
    override val stepId = "userProfile"

    @Composable
    override fun StepContent() {
        val userId = flowSession?.data?.userId ?: ""
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "User: $userId")
            Spacer(Modifier.height(16.dp))
            Button(onClick = { submitOk() }) {
                Text("加好友")
            }
        }
    }
}
