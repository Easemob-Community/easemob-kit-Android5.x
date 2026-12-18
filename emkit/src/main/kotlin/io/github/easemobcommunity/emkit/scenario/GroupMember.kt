package io.github.easemobcommunity.emkit.scenario

import io.github.easemobcommunity.emkit.core.Intent

/** GroupMember-domain intents. */
object GroupMember {
    data class TapPayload(val groupId: String, val userId: String)

    val tap = Intent<TapPayload>("groupMember.tap")
}
