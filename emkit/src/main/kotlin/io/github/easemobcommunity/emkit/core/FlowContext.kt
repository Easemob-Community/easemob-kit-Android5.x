package io.github.easemobcommunity.emkit.core

/** Typed data bag for the contact-add flow. No untyped maps. */
class ContactAddData(
    val groupId: String,
    val userId: String,
    var reason: String? = null,
    var requestId: String? = null
)

/**
 * A live session for one flow run.
 * Stored in EmKit; Fragments look it up by [sessionId] after recreation.
 */
class FlowSession(
    val sessionId: String,
    val flowName: String,
    var stepIndex: Int = 0,
    val data: ContactAddData
)
