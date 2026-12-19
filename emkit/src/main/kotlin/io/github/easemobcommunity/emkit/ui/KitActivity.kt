package io.github.easemobcommunity.emkit.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import io.github.easemobcommunity.emkit.core.ContactAddData
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.FlowSession
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Container Activity that runs a kit flow inside Fragments.
 * launchMode = standard (declared in AndroidManifest).
 *
 * On fresh launch: creates a [FlowSession], registers it in [EmKit.sessions], and
 * starts the flow in the [KitViewModel].
 *
 * On recreation (config change): detects the existing session via [KitViewModel.sessionId]
 * and skips re-starting the flow. T11: if the session is gone (simulated process death),
 * finishes immediately so the host back-stack becomes the visible content.
 *
 * Back-stack tracking: registers an OnBackStackChangedListener that keeps
 * [KitViewModel.fragmentsOnStack] in sync, so the flow runner can decide whether
 * to push a new Fragment or await the already-visible one.
 */
class KitActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_GROUP_ID = "kit_group_id"
        const val EXTRA_USER_ID  = "kit_user_id"
        const val ARG_SESSION_ID = "session_id"

        /**
         * Maps step ids to Fragment classes. Tests can add custom step Fragments here.
         * Reset between tests via [resetStepFragments].
         */
        val stepFragments: MutableMap<String, Class<out BaseStepFragment>> = mutableMapOf(
            "userProfile"    to UserProfileFragment::class.java,
            "requestCompose" to RequestComposeFragment::class.java
        )

        fun resetStepFragments() {
            stepFragments.clear()
            stepFragments["userProfile"]    = UserProfileFragment::class.java
            stepFragments["requestCompose"] = RequestComposeFragment::class.java
        }

        fun createIntent(context: Context, groupId: String, userId: String): Intent =
            Intent(context, KitActivity::class.java).apply {
                putExtra(EXTRA_GROUP_ID, groupId)
                putExtra(EXTRA_USER_ID,  userId)
            }
    }

    // internal so tests can grab the ViewModel without reflection
    internal lateinit var viewModel: KitViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // No explicit content view — Fragments are hosted in android.R.id.content.

        viewModel = ViewModelProvider(this)[KitViewModel::class.java]

        if (savedInstanceState != null) {
            // Recreation path (config change or return from background).
            val sid = viewModel.sessionId
            if (sid == null || EmKit.getSession(sid) == null) {
                // T11: session was cleared (simulated process death via EmKit.reset()).
                // Finish gracefully so the host's back-stack surfaces.
                finish()
                return
            }
            // Session intact — the flow coroutine is still live in the ViewModel.
            // No need to restart; fall through to register listeners below.
        } else {
            // Fresh launch: create session and start flow.
            val groupId = intent.getStringExtra(EXTRA_GROUP_ID) ?: ""
            val userId  = intent.getStringExtra(EXTRA_USER_ID)  ?: ""
            val session = FlowSession(
                sessionId = UUID.randomUUID().toString(),
                flowName  = "contact.add",
                data      = ContactAddData(groupId = groupId, userId = userId)
            )
            EmKit.createSession(session)
            viewModel.startFlow(session.sessionId)
        }

        // Keep fragmentsOnStack in sync with the real back stack.
        supportFragmentManager.addOnBackStackChangedListener {
            viewModel.onBackStackSizeChanged(supportFragmentManager.backStackEntryCount)
        }

        // Consume nav commands emitted by the flow runner.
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
        // Pass sessionId so the Fragment can look up its FlowSession after recreation.
        fragment.arguments = Bundle().apply {
            putString(ARG_SESSION_ID, viewModel.sessionId)
        }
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
