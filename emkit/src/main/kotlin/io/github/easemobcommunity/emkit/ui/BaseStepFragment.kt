package io.github.easemobcommunity.emkit.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.FlowSession
import io.github.easemobcommunity.emkit.core.PageResult

/**
 * Base class for all step Fragments.
 *
 * Session access:
 *   Each Fragment receives [sessionId] via its Bundle arguments (set by [KitActivity]).
 *   It resolves the live [FlowSession] by calling [EmKit.getSession] on every access.
 *   This is the single point where platform navigation touches the session table;
 *   no business state is duplicated into the Fragment or the ViewModel.
 *
 * Back-press handling (single site):
 *   The Fragment registers an [OnBackPressedCallback] while its view is alive.
 *   On back, it posts [PageResult.Back] to the ViewModel and then lets the system
 *   pop this Fragment from the back stack. This is the ONLY place that maps
 *   the system back gesture to a [PageResult].
 *
 * Recreation:
 *   After Activity recreation Android re-creates all Fragments on the back stack.
 *   The new instance reads [sessionId] from its arguments Bundle (which Android
 *   preserves automatically) and resolves the same live session from [EmKit].
 *   The [KitViewModel] coroutine is still suspended in [KitViewModel.pageResultChannel].
 */
abstract class BaseStepFragment : Fragment() {

    protected val viewModel: KitViewModel by activityViewModels()

    /** Step id used for Fragment registration in [KitActivity.stepFragments]. */
    abstract val stepId: String

    /** sessionId passed via Bundle by [KitActivity.pushStepFragment]. */
    protected val sessionId: String?
        get() = arguments?.getString(KitActivity.ARG_SESSION_ID)

    /** Live session looked up fresh from [EmKit] on each access. */
    protected val flowSession: FlowSession?
        get() = sessionId?.let { EmKit.getSession(it) }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = ComposeView(requireContext()).apply {
        setContent { StepContent() }
    }

    @androidx.compose.runtime.Composable
    protected abstract fun StepContent()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Single back-press handler for the entire nav adapter layer.
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // Disable callback so the system can pop this Fragment next.
                    isEnabled = false
                    viewModel.submitPageResult(PageResult.Back)
                    // Trigger system back (pops this Fragment from back stack).
                    requireActivity().onBackPressedDispatcher.onBackPressed()
                }
            }
        )
    }

    /** Signal successful completion of this step. */
    protected fun submitOk() = viewModel.submitPageResult(PageResult.Ok)
}
