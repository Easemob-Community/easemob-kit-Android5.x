package io.github.easemobcommunity.emkit

import android.os.Looper
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.FlowStepEntry
import io.github.easemobcommunity.emkit.core.StepResult
import io.github.easemobcommunity.emkit.core.UiStep
import io.github.easemobcommunity.emkit.scenario.Contact
import io.github.easemobcommunity.emkit.scenario.FakeSdk
import io.github.easemobcommunity.emkit.scenario.GroupMember
import io.github.easemobcommunity.emkit.scenario.setupDefaultScenario
import io.github.easemobcommunity.emkit.ui.KitActivity
import io.github.easemobcommunity.emkit.ui.KitViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * T1–T8 mechanism verification for the emkit spike.
 *
 * Tests drive the ViewModel directly (submitStepResult / saveDraft) rather than
 * clicking Compose UI elements. This keeps tests focused on the state machine,
 * back-navigation, draft persistence, and recreation invariants.
 *
 * The "page stack returns to group detail" assertion is validated via isFinishing
 * (finish() was called) rather than waiting for Lifecycle.DESTROYED, because the
 * Activity lifecycle transitions require extra looper cycles that can be timing-sensitive
 * in Robolectric. Pure no-UI-step tests (T1,T4,T6) check DESTROYED directly since
 * the Activity finishes during onCreate and the scenario waits for it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FlowTest {

    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before
    fun setUp() {
        // Run ViewModel coroutines synchronously on the test thread.
        Dispatchers.setMain(UnconfinedTestDispatcher())
        EmKit.reset()
        FakeSdk.reset()
        KitActivity.resetStepFragments()
        setupDefaultScenario()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ----- helpers -----

    private fun launchKit(groupId: String = "g1", userId: String = "u1"): ActivityScenario<KitActivity> =
        ActivityScenario.launch(KitActivity.createIntent(ctx, groupId, userId))

    private fun ActivityScenario<KitActivity>.vm(): KitViewModel {
        var vm: KitViewModel? = null
        onActivity { vm = it.viewModel }
        return vm!!
    }

    private fun idleMain() = shadowOf(Looper.getMainLooper()).idle()

    /**
     * Verify that the Activity has called finish() (flow ended and nav stack will clear).
     * We use isFinishing rather than waiting for Lifecycle.DESTROYED because the destruction
     * lifecycle requires additional looper cycles that are timing-sensitive in Robolectric.
     */
    private fun ActivityScenario<KitActivity>.assertFinishing() {
        onActivity { activity -> assertTrue("Activity should be finishing", activity.isFinishing) }
    }

    // ============================================================
    // T1 — Default flow (no UI steps): FakeSdk called, on() notified
    // ============================================================
    @Test
    fun t1_defaultFlow() {
        val received = mutableListOf<Contact.SendRequestOutput>()
        EmKit.on(Contact.sendRequest) { _, out -> received.add(out) }

        // Default flow = [send]. With UnconfinedTestDispatcher, the flow coroutine runs
        // synchronously during launch: EmKit.run → FakeSdk → Finish → finish() in onCreate.
        // The scenario waits for DESTROYED when finish() is called before RESUMED.
        val scenario = launchKit(userId = "u1")
        idleMain()

        assertEquals(1, FakeSdk.calls.size)
        assertEquals("u1", FakeSdk.calls[0].userId)
        assertNull(FakeSdk.calls[0].reason)
        assertEquals(1, received.size)
        assertEquals("req-1", received[0].requestId)
        assertEquals(Lifecycle.State.DESTROYED, scenario.state)
    }

    // ============================================================
    // T2 — Insert steps: userProfile → requestCompose → send
    // ============================================================
    @Test
    fun t2_insertSteps() {
        EmKit.flows.contactAdd.insertBefore("send",
            FlowStepEntry("userProfile", UiStep("userProfile")))
        EmKit.flows.contactAdd.insertBefore("send",
            FlowStepEntry("requestCompose", UiStep("requestCompose")))

        val scenario = launchKit()
        idleMain()

        val vm = scenario.vm()
        assertEquals("userProfile", vm.currentStepId.value)

        // Simulate "加好友" button
        scenario.onActivity { vm.submitStepResult(StepResult.Ok(Unit)) }
        idleMain()
        assertEquals("requestCompose", vm.currentStepId.value)

        // Simulate typing "hi" and "发送"
        scenario.onActivity {
            vm.saveDraft("requestCompose", "reason", "hi")
            vm.flowCtx.data.reason = "hi"
            vm.submitStepResult(StepResult.Ok(Unit))
        }
        idleMain()

        assertEquals(1, FakeSdk.calls.size)
        assertEquals("hi", FakeSdk.calls[0].reason)
        scenario.assertFinishing()
    }

    // ============================================================
    // T3 — Back semantics + draft persistence
    // ============================================================
    @Test
    fun t3_backSemantics() {
        EmKit.flows.contactAdd.insertBefore("send",
            FlowStepEntry("userProfile", UiStep("userProfile")))
        EmKit.flows.contactAdd.insertBefore("send",
            FlowStepEntry("requestCompose", UiStep("requestCompose")))

        val scenario = launchKit()
        idleMain()
        val vm = scenario.vm()

        // 1. Advance to requestCompose
        scenario.onActivity { vm.submitStepResult(StepResult.Ok(Unit)) }
        idleMain()
        assertEquals("requestCompose", vm.currentStepId.value)

        // 2. Type "draft" and system back → return to userProfile
        scenario.onActivity {
            vm.saveDraft("requestCompose", "reason", "draft")
            vm.submitStepResult(StepResult.Back)
        }
        idleMain()
        assertEquals("userProfile", vm.currentStepId.value)

        // 3. "加好友" again on userProfile → back to requestCompose
        scenario.onActivity { vm.submitStepResult(StepResult.Ok(Unit)) }
        idleMain()
        assertEquals("requestCompose", vm.currentStepId.value)

        // 4. Draft is preserved — simulates Fragment re-reading ViewModel draft on re-entry
        assertEquals("draft", vm.getDraft("requestCompose", "reason"))

        // 5. First back: requestCompose → userProfile
        scenario.onActivity { vm.submitStepResult(StepResult.Back) }
        idleMain()
        assertEquals("userProfile", vm.currentStepId.value)

        // 6. Second back: userProfile → cancel (i goes below 0)
        scenario.onActivity { vm.submitStepResult(StepResult.Back) }
        idleMain()

        assertTrue("FakeSdk must not be called when flow is cancelled", FakeSdk.calls.isEmpty())
        scenario.assertFinishing()
    }

    // ============================================================
    // T4 — Intercept: modify reason, capture output
    // ============================================================
    @Test
    fun t4_intercept() {
        var capturedRequestId: String? = null
        EmKit.intercept(Contact.sendRequest) { input, next ->
            val modified = input.copy(reason = (input.reason ?: "") + " [via demo]")
            val out = next(modified)
            capturedRequestId = out.requestId
            out
        }

        val scenario = launchKit()
        idleMain()

        assertEquals(1, FakeSdk.calls.size)
        assertEquals(" [via demo]", FakeSdk.calls[0].reason)
        assertEquals("req-1", capturedRequestId)
        assertEquals(Lifecycle.State.DESTROYED, scenario.state)
    }

    // ============================================================
    // T5 — Host page replaces step (replace + presentForResult mechanism)
    // The host registers a custom UiStep with its own Fragment class.
    // The test drives the ViewModel to simulate the host's page completing.
    // ============================================================
    @Test
    fun t5_hostPageReplacesStep() {
        EmKit.flows.contactAdd.insertBefore("send",
            FlowStepEntry("userProfile", UiStep("userProfile")))
        EmKit.flows.contactAdd.insertBefore("send",
            FlowStepEntry("requestCompose", UiStep("requestCompose")))
        // Replace requestCompose with host's page
        EmKit.flows.contactAdd.replace("requestCompose",
            FlowStepEntry("hostCompose", UiStep("hostCompose")))
        KitActivity.stepFragments["hostCompose"] = HostComposeFragment::class.java

        val scenario = launchKit()
        idleMain()
        val vm = scenario.vm()

        // On userProfile
        assertEquals("userProfile", vm.currentStepId.value)
        scenario.onActivity { vm.submitStepResult(StepResult.Ok(Unit)) }
        idleMain()

        // On hostCompose — host Fragment completes with "from host"
        assertEquals("hostCompose", vm.currentStepId.value)
        scenario.onActivity {
            vm.flowCtx.data.reason = "from host"
            vm.submitStepResult(StepResult.Ok(Unit))
        }
        idleMain()

        assertEquals(1, FakeSdk.calls.size)
        assertEquals("from host", FakeSdk.calls[0].reason)
        scenario.assertFinishing()
    }

    // ============================================================
    // T6 — Override: replace implementation entirely
    // ============================================================
    @Test
    fun t6_override() {
        val received = mutableListOf<Contact.SendRequestOutput>()
        EmKit.on(Contact.sendRequest) { _, out -> received.add(out) }

        EmKit.override(Contact.sendRequest) { _, _ ->
            Contact.SendRequestOutput("host-1")
        }

        val scenario = launchKit()
        idleMain()

        assertTrue(FakeSdk.calls.isEmpty())
        assertEquals(1, received.size)
        assertEquals("host-1", received[0].requestId)
        assertEquals(Lifecycle.State.DESTROYED, scenario.state)
    }

    // ============================================================
    // T7 — Intent rebinding: custom handler fires, flow not run
    // ============================================================
    @Test
    fun t7_intentRebind() {
        val received = mutableListOf<GroupMember.TapPayload>()
        EmKit.intents.bind(GroupMember.tap) { payload, _ ->
            received.add(payload)
        }

        EmKit.intents.emit(GroupMember.tap, GroupMember.TapPayload("g1", "u1"), ctx)

        assertEquals(1, received.size)
        assertEquals("g1", received[0].groupId)
        assertEquals("u1", received[0].userId)
        assertTrue("FakeSdk must not be called when intent is rebound", FakeSdk.calls.isEmpty())
    }

    // ============================================================
    // T8 — Activity recreation mid-flow: draft survives, flow resumes
    // ============================================================
    @Test
    fun t8_recreationMidFlow() {
        EmKit.flows.contactAdd.insertBefore("send",
            FlowStepEntry("userProfile", UiStep("userProfile")))
        EmKit.flows.contactAdd.insertBefore("send",
            FlowStepEntry("requestCompose", UiStep("requestCompose")))

        val scenario = launchKit()
        idleMain()
        val vmBefore = scenario.vm()

        // Advance to requestCompose
        scenario.onActivity { vmBefore.submitStepResult(StepResult.Ok(Unit)) }
        idleMain()
        assertEquals("requestCompose", vmBefore.currentStepId.value)

        // User types "keep" — saved to ViewModel draft map
        scenario.onActivity { vmBefore.saveDraft("requestCompose", "reason", "keep") }

        // Recreate Activity (simulates screen rotation)
        scenario.recreate()
        idleMain()

        // ViewModel is the SAME instance (retained by ViewModelStore across recreation)
        val vmAfter = scenario.vm()
        assertSame("ViewModel must be retained across recreation", vmBefore, vmAfter)

        // Draft and step state survived recreation
        assertEquals("requestCompose", vmAfter.currentStepId.value)
        assertEquals("keep", vmAfter.getDraft("requestCompose", "reason"))

        // Flow resumes: Fragment reads draft and user submits
        scenario.onActivity {
            vmAfter.flowCtx.data.reason = vmAfter.getDraft("requestCompose", "reason") as String
            vmAfter.submitStepResult(StepResult.Ok(Unit))
        }
        idleMain()

        assertEquals(1, FakeSdk.calls.size)
        assertEquals("keep", FakeSdk.calls[0].reason)
        scenario.assertFinishing()
    }
}
