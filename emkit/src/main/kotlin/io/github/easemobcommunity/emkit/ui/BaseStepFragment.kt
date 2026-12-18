package io.github.easemobcommunity.emkit.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import io.github.easemobcommunity.emkit.core.FlowContext
import io.github.easemobcommunity.emkit.core.StepResult

/**
 * Base class for all step Fragments.
 *
 * Back-press handling:
 *   The Fragment registers an OnBackPressedCallback while the view is alive.
 *   When fired, it posts StepResult.Back to the ViewModel and then lets the
 *   system pop this Fragment from the back stack.
 *
 * Recreation:
 *   After Activity recreation Android re-creates all Fragments on the back stack.
 *   The new instance finds the same KitViewModel (retained by ViewModelStore) and
 *   submits results through the same stepResultChannel. Draft data is re-read from
 *   the ViewModel's stepDrafts map.
 */
abstract class BaseStepFragment : Fragment() {

    protected val viewModel: KitViewModel by activityViewModels()
    protected val flowCtx: FlowContext get() = viewModel.flowCtx

    abstract val stepId: String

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
        // Register back-press handler; enabled only while this view exists.
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // Disable callback to allow the system to pop this Fragment next.
                    isEnabled = false
                    viewModel.submitStepResult(StepResult.Back)
                    // Trigger system back (pops this Fragment from back stack).
                    requireActivity().onBackPressedDispatcher.onBackPressed()
                }
            }
        )
    }

    protected fun submitOk() = viewModel.submitStepResult(StepResult.Ok(Unit))
    protected fun submitCancel() = viewModel.submitStepResult(StepResult.Cancel)
}
