package com.kenai.android

import com.kenai.android.core.LinkEpoch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * R1-001: which link a frame belongs to — a list from the computer the phone has just left must not apply on the next one.
 * `AppModel` captures and compares (it needs an Android context, so that part is a source guard); the decision is here.
 */
class LinkEpochTest {
    @Test fun nothingIsCurrentUntilALinkIsMade() {
        val epochs = LinkEpoch()
        assertFalse("no link, no frame to keep", epochs.accepts(0))
        assertFalse("and a number nobody handed out is not a link either", epochs.accepts(7))
        assertEquals(0L, epochs.current())
    }

    @Test fun onlyTheNewestLinkCountsAndAReplacedOrClosedOneIsStale() {
        val epochs = LinkEpoch()
        val old = epochs.next()
        assertTrue(epochs.accepts(old))
        val next = epochs.next()
        assertTrue("the link just made", epochs.accepts(next))
        assertFalse("the one it replaced is stale, for good", epochs.accepts(old))
        epochs.next() // what connect() and stopLink() do: closing bumps it too
        assertFalse(epochs.accepts(next))
    }
}
