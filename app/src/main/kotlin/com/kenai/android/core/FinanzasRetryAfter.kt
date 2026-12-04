package com.kenai.android.core

/**
 * How long a `429` makes this app wait (KN-37 S4). finanzas always answers `Retry-After: 60`, but a header is a server's
 * word: a negative, a zero, an absent header, prose, an HTTP-date or an absurd number (a 24-day sleep behind a 32-bit field)
 * is not a wait to honour, so anything outside 1..[MAX_SECONDS] becomes [DEFAULT_SECONDS].
 *
 * It lives here, in the tested half, so the phone's transport only has to hand it what the header said.
 */
object FinanzasRetryAfter {
    /** What a `429` waits when the header says nothing usable: the server's own constant, taken literally. */
    const val DEFAULT_SECONDS = 60

    /** The longest wait this app accepts: an hour. Anything above it is not a wait to honour as given. */
    const val MAX_SECONDS = 3_600

    /**
     * The seconds a `Retry-After` header asks for, or [DEFAULT_SECONDS] when it is not a whole number of seconds in
     * 1..[MAX_SECONDS]: absent, empty, not a number, a number with a fraction, an HTTP-date, a negative or zero, or over the
     * top.
     */
    fun seconds(header: String?): Int = clamped(header?.trim()?.toIntOrNull())

    /** The wait a transport reported, or [DEFAULT_SECONDS] when it is outside 1..[MAX_SECONDS]. */
    fun clamped(value: Int?): Int = value?.takeIf { it in 1..MAX_SECONDS } ?: DEFAULT_SECONDS
}
