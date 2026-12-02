package com.kenai.android

import com.kenai.android.core.LinkEpoch
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * R1-001: which link a frame belongs to — a list from the computer the phone has just left must not apply on the next one.
 * The number is taken where the link is MADE and travels with its frames, never sampled when a frame arrives: a frame whose
 * link thread was slow reads the number of the computer that replaced it otherwise. That `AppModel` does it that way needs an
 * Android context to run, so it is a source guard here; the decision itself is [LinkEpoch].
 */
class LinkEpochTest {
    @Test fun nothingIsCurrentUntilALinkIsMade() {
        val epochs = LinkEpoch()
        assertFalse("no link, no frame to keep", epochs.accepts(0))
        assertFalse("and a number nobody handed out is not a link either", epochs.accepts(7))
        assertEquals(0L, epochs.current())
    }

    @Test fun aFrameOfTheLinkInForceIsTheOneToApply() {
        val epochs = LinkEpoch()
        val link = epochs.next()
        assertTrue(epochs.accepts(link))
    }

    @Test fun workQueuedBeforeTheReplacementIsDroppedWhenItIsDelivered() {
        // A's frame is already queued on the main thread when B is paired: it runs afterwards, and by then A is stale.
        val epochs = LinkEpoch()
        val a = epochs.next()
        val b = epochs.next()
        assertFalse("A was replaced before its frame ran", epochs.accepts(a))
        assertTrue(epochs.accepts(b))
    }

    @Test fun deliveryAfterTheReplacementIsDroppedToo() {
        // The other order: A's own thread is slow and only hands its frame over once B is in force. The number it carries was
        // A's from the start, so reading it late cannot make A's frame look like B's.
        val epochs = LinkEpoch()
        val a = epochs.next()
        val b = epochs.next()
        assertFalse("delivered late, still born of A", epochs.accepts(a))
        assertTrue("and B's applies", epochs.accepts(b))
        epochs.next() // what stopLink() does: closing the link makes everything it said stale too
        assertFalse("closed link, nothing of it applies afterwards", epochs.accepts(b))
    }

    @Test fun theModelNumbersTheLinkWhenItIsMadeAndChecksItWhereTheFrameIsApplied() {
        val model = File("src/main/kotlin/com/kenai/android/app/AppModel.kt").readText()
        val made = model.substringAfter("private fun newLink(").substringBefore("/**")
        assertTrue("the link is numbered where it is created, not when a frame arrives", made.contains("linkEpoch.next()"))
        assertTrue("and it keeps the computer it talks to", made.contains("certSha256"))
        assertFalse("no frame samples the counter it arrived under", model.contains("linkEpoch.current()"))
        val applies = model.substringAfter("private fun ifCurrentLink(").substringBefore("private val probeExecutor")
        assertTrue("the number is compared where the frame is applied", applies.contains("linkEpoch.accepts("))
        assertTrue("and a deleted conversation forgets its title under the computer that sent the deletion", model.contains("forgetTitleOf(binding.pairing"))
    }

    @Test fun aDeletionForgetsTheTitleItSentEvenWhenTheListOnScreenNoLongerNamesIt() {
        // REG-001: a shorter list keeps titles on purpose (AppModel.forgetTitleOf, ChatTitles.MAX_PER_PAIRING), so a
        // conversation the engine deletes after it stopped listing it still has a name of this phone's to forget. The
        // deletion pairs the computer with the id and that pairing is what removes the name: reading the list on screen to
        // decide would leave the name behind for good, and draw it again if the id ever came back.
        val model = File("src/main/kotlin/com/kenai/android/app/AppModel.kt").readText()
        val deleted = model.substringAfter("private fun onConversationDeleted(").substringBefore("override fun onSessions(")
        assertTrue("the deletion forgets the title under the computer that sent it", deleted.contains("forgetTitleOf(binding.pairing, id)"))
        assertFalse("and the list on screen does not gate it", deleted.contains("chatConversationList"))
    }
}
