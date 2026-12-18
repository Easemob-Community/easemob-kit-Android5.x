package io.github.easemobcommunity.emkit.scenario

import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.FlowContext
import io.github.easemobcommunity.emkit.core.FlowStep
import io.github.easemobcommunity.emkit.core.FlowStepEntry
import io.github.easemobcommunity.emkit.core.FlowUiDelegate
import io.github.easemobcommunity.emkit.core.OpContext
import io.github.easemobcommunity.emkit.core.StepResult

/** The non-UI "send" step: calls contact.sendRequest op and stores the requestId. */
class SendStep : FlowStep {
    override val id = "send"

    override suspend fun execute(ctx: FlowContext, ui: FlowUiDelegate, forward: Boolean): StepResult<Unit> {
        val output = EmKit.run(
            Contact.sendRequest,
            Contact.SendRequestInput(ctx.data.userId, ctx.data.reason)
        )
        ctx.data.requestId = output.requestId
        return StepResult.Ok(Unit)
    }
}

/**
 * Configure EmKit with default implementations for the contact-add scenario.
 * Tests call this in @Before and then customise as needed.
 */
fun setupDefaultScenario() {
    EmKit.register(Contact.sendRequest) { input, _: OpContext ->
        val id = FakeSdk.sendFriendRequest(input.userId, input.reason)
        Contact.SendRequestOutput(id)
    }
    EmKit.flows.contactAdd.apply {
        reset()
        addStep(FlowStepEntry("send", SendStep()))
    }
}
