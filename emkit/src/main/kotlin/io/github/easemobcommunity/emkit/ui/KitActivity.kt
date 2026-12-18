package io.github.easemobcommunity.emkit.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.FlowContext
import io.github.easemobcommunity.emkit.core.FlowStep
import kotlinx.coroutines.launch

/**
 * Container Activity that runs a kit flow inside Fragments.
 * launchMode = standard (declared in AndroidManifest).
 *
 * Receives EXTRA_GROUP_ID and EXTRA_USER_ID and runs the contact.add flow.
 *
 * Fragment back-stack: each Push nav command adds a Fragment to the stack.
 * Android restores the back-stack automatically on recreation, so we only push on
 * fresh events (Channel is consumed once; already-processed commands are gone).
 */
class KitActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_GROUP_ID = "kit_group_id"
        const val EXTRA_USER_ID = "kit_user_id"

        /**
         * Maps step ids to Fragment classes. Tests can add custom step Fragments here.
         * Reset between tests via [resetStepFragments].
         */
        val stepFragments: MutableMap<String, Class<out BaseStepFragment>> = mutableMapOf(
            "userProfile" to UserProfileFragment::class.java,
            "requestCompose" to RequestComposeFragment::class.java
        )

        fun resetStepFragments() {
            stepFragments.clear()
            stepFragments["userProfile"] = UserProfileFragment::class.java
            stepFragments["requestCompose"] = RequestComposeFragment::class.java
        }

        fun createIntent(context: Context, groupId: String, userId: String): Intent =
            Intent(context, KitActivity::class.java).apply {
                putExtra(EXTRA_GROUP_ID, groupId)
                putExtra(EXTRA_USER_ID, userId)
            }
    }

    // internal so tests can grab the ViewModel without reflection
    internal lateinit var viewModel: KitViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // No explicit content view — Fragments are hosted in android.R.id.content (AppCompat's root)

        viewModel = ViewModelProvider(this)[KitViewModel::class.java]

        if (savedInstanceState == null) {
            val groupId = intent.getStringExtra(EXTRA_GROUP_ID) ?: ""
            val userId  = intent.getStringExtra(EXTRA_USER_ID)  ?: ""
            val ctx = FlowContext(userId, groupId)
            val steps: List<FlowStep> = EmKit.flows.contactAdd.getSteps().map { it.step }
            viewModel.startFlow(steps, ctx)
        }

        // Consume nav commands emitted by the flow runner.
        // Using Channel(UNLIMITED): events buffered until consumed → survives recreation gap.
        lifecycleScope.launch {
            viewModel.navCommands.collect { cmd ->
                when (cmd) {
                    is NavCommand.Push   -> pushStepFragment(cmd.stepId)
                    is NavCommand.Finish -> finish()
                }
            }
        }
    }

    private fun pushStepFragment(stepId: String) {
        val fragClass = stepFragments[stepId]
            ?: error("No Fragment registered for stepId='$stepId'. Add it to KitActivity.stepFragments.")
        val fragment: Fragment = fragClass.getDeclaredConstructor().newInstance()
        supportFragmentManager.beginTransaction()
            .replace(android.R.id.content, fragment, stepId)
            .addToBackStack(stepId)
            .commit()
        // Force synchronous execution so tests can inspect Fragment state immediately.
        supportFragmentManager.executePendingTransactions()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        super.onBackPressed()
    }
}
