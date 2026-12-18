package io.github.easemobcommunity.emkit.scenario

import io.github.easemobcommunity.emkit.core.Op

/** Contact-domain operations. */
object Contact {
    data class SendRequestInput(val userId: String, val reason: String? = null)
    data class SendRequestOutput(val requestId: String)

    val sendRequest = Op<SendRequestInput, SendRequestOutput>("contact.sendRequest")
}
