package io.github.easemobcommunity.emkit.scenario

/** Minimal fake SDK that records calls and returns deterministic IDs. */
object FakeSdk {
    data class Call(val userId: String, val reason: String?)

    private val _calls = mutableListOf<Call>()
    val calls: List<Call> get() = _calls

    fun reset() = _calls.clear()

    fun sendFriendRequest(userId: String, reason: String?): String {
        _calls.add(Call(userId, reason))
        return "req-${_calls.size}"
    }
}
