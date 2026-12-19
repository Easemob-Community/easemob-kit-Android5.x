package io.github.easemobcommunity.emkit.scenario

import io.github.easemobcommunity.emkit.core.ActionStep
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.OpContext

/**
 * Configure EmKit with default implementations for the contact-add scenario.
 * Tests call this in @Before and then customise as needed.
 *
 * The "send" step is an [ActionStep]: it accesses the live session directly,
 * calls the contact.sendRequest op, and writes the returned requestId back to session.data.
 */
fun setupDefaultScenario() {
    EmKit.register(Contact.sendRequest) { input, _: OpContext ->
        val id = FakeSdk.sendFriendRequest(input.userId, input.reason)
        Contact.SendRequestOutput(id)
    }
    EmKit.flows.contactAdd.apply {
        reset()
        addStep(ActionStep("send") { session ->
            val output = EmKit.run(
                Contact.sendRequest,
                Contact.SendRequestInput(session.data.userId, session.data.reason)
            )
            session.data.requestId = output.requestId
        })
    }
}
