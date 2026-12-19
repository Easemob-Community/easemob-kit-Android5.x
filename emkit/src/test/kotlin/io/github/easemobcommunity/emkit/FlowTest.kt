package io.github.easemobcommunity.emkit

import android.os.Looper
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.github.easemobcommunity.emkit.core.ActionStep
import io.github.easemobcommunity.emkit.core.ContactAddData
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.FlowEvent
import io.github.easemobcommunity.emkit.core.FlowSession
import io.github.easemobcommunity.emkit.core.PageResult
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
 * T1–T11 mechanism verification for the emkit spike (Round 2).
 *
 * Key changes from Round 1:
 *   - Business state is in EmKit sessions; tests inject sessions directly when needed.
 *   - [KitViewModel.submitPageResult] replaces submitStepResult.
 *   - No FlowContext / FlowData — ContactAddData is the typed bag.
 *   - T9: flow events (Completed / Cancelled / Failed).
 *   - T10: session table is empty after flow ends.
 *   - T11: kit.reset() mid-recreation → KitActivity finishes gracefully.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FlowTest {

    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before
    fun setUp() {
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
        EmKit.flows.contactAdd.insertBefore("send", UiStep("userProfile"))
        EmKit.flows.contactAdd.insertBefore("send", UiStep("requestCompose"))

        val scenario = launchKit()
        idleMain()

        val vm = scenario.vm()
        assertEquals("userProfile", vm.currentStepId.value)

        // "加好友"
        scenario.onActivity { vm.submitPageResult(PageResult.Ok) }
        idleMain()
        assertEquals("requestCompose", vm.currentStepId.value)

        // Type "hi" directly into session data, then submit
        scenario.onActivity {
            val sid = vm.sessionId!!
            EmKit.getSession(sid)!!.data.reason = "hi"
            vm.submitPageResult(PageResult.Ok)
        }
        idleMain()

        assertEquals(1, FakeSdk.calls.size)
        assertEquals("hi", FakeSdk.calls[0].reason)
        scenario.assertFinishing()
    }

    // ============================================================
    // T3 — Back semantics + draft persistence (session-based)
    // ============================================================
    @Test
    fun t3_backSemantics() {
        EmKit.flows.contactAdd.insertBefore("send", UiStep("userProfile"))
        EmKit.flows.contactAdd.insertBefore("send", UiStep("requestCompose"))

        val scenario = launchKit()
        idleMain()
        val vm = scenario.vm()

        // 1. Advance to requestCompose
        scenario.onActivity { vm.submitPageResult(PageResult.Ok) }
        idleMain()
        assertEquals("requestCompose", vm.currentStepId.value)

        // 2. Type "draft" into session and system back → return to userProfile
        scenario.onActivity {
            EmKit.getSession(vm.sessionId!!)!!.data.reason = "draft"
            vm.submitPageResult(PageResult.Back)
        }
        idleMain()
        assertEquals("userProfile", vm.currentStepId.value)

        // 3. "加好友" again → back to requestCompose
        scenario.onActivity { vm.submitPageResult(PageResult.Ok) }
        idleMain()
        assertEquals("requestCompose", vm.currentStepId.value)

        // 4. Session data.reason is preserved (session-table draft, no ViewModel map)
        scenario.onActivity { activity ->
            val session = EmKit.getSession(vm.sessionId!!)!!
            assertEquals("draft", session.data.reason)
        }

        // 5. First back: requestCompose → userProfile
        scenario.onActivity { vm.submitPageResult(PageResult.Back) }
        idleMain()
        assertEquals("userProfile", vm.currentStepId.value)

        // 6. Second back: userProfile → cancel
        scenario.onActivity { vm.submitPageResult(PageResult.Back) }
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
    // T5 — Host page replaces step
    // ============================================================
    @Test
    fun t5_hostPageReplacesStep() {
        EmKit.flows.contactAdd.insertBefore("send", UiStep("userProfile"))
        EmKit.flows.contactAdd.insertBefore("send", UiStep("requestCompose"))
        EmKit.flows.contactAdd.replace("requestCompose", UiStep("hostCompose"))
        KitActivity.stepFragments["hostCompose"] = HostComposeFragment::class.java

        val scenario = launchKit()
        idleMain()
        val vm = scenario.vm()

        assertEquals("userProfile", vm.currentStepId.value)
        scenario.onActivity { vm.submitPageResult(PageResult.Ok) }
        idleMain()

        assertEquals("hostCompose", vm.currentStepId.value)
        scenario.onActivity {
            EmKit.getSession(vm.sessionId!!)!!.data.reason = "from host"
            vm.submitPageResult(PageResult.Ok)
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
    // T7 — Intent rebinding
    // ============================================================
    @Test
    fun t7_intentRebind() {
        val received = mutableListOf<GroupMember.TapPayload>()
        EmKit.intents.bind(GroupMember.tap) { payload, _ -> received.add(payload) }

        EmKit.intents.emit(GroupMember.tap, GroupMember.TapPayload("g1", "u1"), ctx)

        assertEquals(1, received.size)
        assertEquals("g1", received[0].groupId)
        assertEquals("u1", received[0].userId)
        assertTrue(FakeSdk.calls.isEmpty())
    }

    // ============================================================
    // T8 — Activity recreation mid-flow: session and step state survive
    // ============================================================
    @Test
    fun t8_recreationMidFlow() {
        EmKit.flows.contactAdd.insertBefore("send", UiStep("userProfile"))
        EmKit.flows.contactAdd.insertBefore("send", UiStep("requestCompose"))

        val scenario = launchKit()
        idleMain()
        val vmBefore = scenario.vm()

        // Advance to requestCompose
        scenario.onActivity { vmBefore.submitPageResult(PageResult.Ok) }
        idleMain()
        assertEquals("requestCompose", vmBefore.currentStepId.value)

        // Write "keep" into session data
        scenario.onActivity {
            EmKit.getSession(vmBefore.sessionId!!)!!.data.reason = "keep"
        }

        // Recreate Activity (simulates screen rotation)
        scenario.recreate()
        idleMain()

        val vmAfter = scenario.vm()
        assertSame("ViewModel must be retained across recreation", vmBefore, vmAfter)
        assertEquals("requestCompose", vmAfter.currentStepId.value)

        // Session data survived (session lives in EmKit, not in ViewModel or Activity)
        scenario.onActivity {
            val session = EmKit.getSession(vmAfter.sessionId!!)!!
            assertEquals("keep", session.data.reason)
        }

        // Flow resumes: submit Ok
        scenario.onActivity { vmAfter.submitPageResult(PageResult.Ok) }
        idleMain()

        assertEquals(1, FakeSdk.calls.size)
        assertEquals("keep", FakeSdk.calls[0].reason)
        scenario.assertFinishing()
    }

    // ============================================================
    // T9 — Flow events: Completed / Cancelled / Failed
    // ============================================================
    @Test
    fun t9_flowEvents_completed() {
        val events = mutableListOf<FlowEvent>()
        EmKit.onFlowEvent { events.add(it) }

        val scenario = launchKit()
        idleMain()

        assertEquals(1, events.size)
        assertTrue("Expected Completed event", events[0] is FlowEvent.Completed)
        val e = events[0] as FlowEvent.Completed
        assertEquals("contact.add", e.flowName)
        assertEquals(Lifecycle.State.DESTROYED, scenario.state)
    }

    @Test
    fun t9_flowEvents_cancelled() {
        EmKit.flows.contactAdd.insertBefore("send", UiStep("userProfile"))
        val events = mutableListOf<FlowEvent>()
        EmKit.onFlowEvent { events.add(it) }

        val scenario = launchKit()
        idleMain()
        val vm = scenario.vm()

        // Back from first step → cancel
        scenario.onActivity { vm.submitPageResult(PageResult.Back) }
        idleMain()

        assertEquals(1, events.size)
        assertTrue("Expected Cancelled event", events[0] is FlowEvent.Cancelled)
        val e = events[0] as FlowEvent.Cancelled
        assertEquals("contact.add", e.flowName)
        scenario.assertFinishing()
    }

    @Test
    fun t9_flowEvents_failed() {
        EmKit.override(Contact.sendRequest) { _, _ ->
            throw RuntimeException("sdk error")
        }
        val events = mutableListOf<FlowEvent>()
        EmKit.onFlowEvent { events.add(it) }

        val scenario = launchKit()
        idleMain()

        assertEquals(1, events.size)
        assertTrue("Expected Failed event", events[0] is FlowEvent.Failed)
        val e = events[0] as FlowEvent.Failed
        assertEquals("contact.add", e.flowName)
        assertEquals("sdk error", e.error.message)
        assertEquals(Lifecycle.State.DESTROYED, scenario.state)
    }

    // ============================================================
    // T10 — Session cleanup: session table is empty after flow ends
    // ============================================================
    @Test
    fun t10_sessionCleanup_onComplete() {
        val scenario = launchKit()
        idleMain()

        // Flow completed → session removed
        assertTrue("Session table should be empty after completion", EmKit.sessions.isEmpty())
        assertEquals(Lifecycle.State.DESTROYED, scenario.state)
    }

    @Test
    fun t10_sessionCleanup_onCancel() {
        EmKit.flows.contactAdd.insertBefore("send", UiStep("userProfile"))

        val scenario = launchKit()
        idleMain()
        val vm = scenario.vm()

        // Cancel
        scenario.onActivity { vm.submitPageResult(PageResult.Back) }
        idleMain()

        assertTrue("Session table should be empty after cancellation", EmKit.sessions.isEmpty())
        scenario.assertFinishing()
    }

    // ============================================================
    // T11 — Process death simulation: kit.reset() then recreate → graceful finish
    // ============================================================
    @Test
    fun t11_processDeathGracefulFinish() {
        EmKit.flows.contactAdd.insertBefore("send", UiStep("userProfile"))

        val scenario = launchKit()
        idleMain()
        val vm = scenario.vm()
        assertEquals("userProfile", vm.currentStepId.value)

        // Simulate process death: clear all EmKit state (including session table)
        EmKit.reset()
        setupDefaultScenario()

        // Recreate Activity — session is gone; KitActivity must finish gracefully
        scenario.recreate()
        idleMain()

        // Activity finishes (does not crash)
        scenario.assertFinishing()
    }
}
