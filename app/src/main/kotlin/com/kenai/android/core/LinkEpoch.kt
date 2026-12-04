package com.kenai.android.core

import java.util.concurrent.atomic.AtomicLong

/**
 * Which link a frame belongs to (KN-20 WU3b-1 correction, R1-001): a frame from the computer the phone has just left can still be
 * waiting on the main thread when another one is paired, and applied then it would be recorded as the new computer's and own rows
 * and titles that are not its. Each link is numbered when it is made, a frame carries the number it was born with, and only the
 * one in force is accepted — unit-tested here, captured and compared by `AppModel`, thread-safe because frames arrive on the
 * link's thread while the comparison happens on the main one.
 */
class LinkEpoch {
    private val counter = AtomicLong(0)

    /** A new link, or the closing of one: everything born before it is stale from this moment on. */
    fun next(): Long = counter.incrementAndGet()

    /**
     * The generation in force: 0 until a link has been made, and a new number every time one is made **or closed** — so a link that
     * is gone still leaves a non-zero number here. It answers «which one is in force», not «is there one» ([accepts] is where that
     * second question is answered, since a number that was never handed out is not a link).
     */
    fun current(): Long = counter.get()

    /** Is a frame born under [epoch] still the one to listen to? A number nobody handed out is not a link, so it is not one. */
    fun accepts(epoch: Long): Boolean = epoch != 0L && epoch == counter.get()
}
