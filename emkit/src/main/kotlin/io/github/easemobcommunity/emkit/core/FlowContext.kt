package io.github.easemobcommunity.emkit.core

/** Mutable bag of data shared between flow steps. */
class FlowData {
    var userId: String = ""
    var groupId: String? = null
    var reason: String? = null
    var requestId: String? = null
    /** Host-defined extra data, keyed by string. */
    val extra: MutableMap<String, Any?> = mutableMapOf()
}

/** Execution context for a single flow run. */
class FlowContext(initialUserId: String, initialGroupId: String? = null) {
    val data: FlowData = FlowData().also {
        it.userId = initialUserId
        it.groupId = initialGroupId
    }
}
