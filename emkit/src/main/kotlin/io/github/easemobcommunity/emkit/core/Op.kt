package io.github.easemobcommunity.emkit.core

/**
 * A typed, named operation key. I = input type, O = output type.
 * Example: Op<SendRequestInput, SendRequestOutput>("contact.sendRequest")
 */
data class Op<I, O>(val name: String)

/** Context passed to op implementations (placeholder for future metadata). */
object OpContext
