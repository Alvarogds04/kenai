package com.kenai.android

import com.kenai.android.core.AbitobotsCard
import com.kenai.android.core.CardActions
import com.kenai.android.core.KnownRing
import com.kenai.android.core.RingMark
import com.kenai.android.core.ShelfState
import com.kenai.android.core.key
import com.kenai.android.ui.AbitobotsFixtures
import com.kenai.android.ui.ringLabelResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-43 T4b (S1, S3, S5, S6): the fixture screens' DATA, built by the real decoder once, and the guards the Compose code cannot
 * give a JVM test — no rendering here, so the screens are read as sources, as `ScreenLayoutTest` reads them. The approval card's
 * own decisions are T4a's and are not repeated: this file proves only that the gallery draws what the pure layer really makes.
 */
class AbitobotsScreensTest {
    @Test fun theFixtureBotsAreWhatTheRealDecoderMakesOfThem() {
        val bots = AbitobotsFixtures.bots
        assertEquals(3, bots.size)
        val noticias = bots.single { it.id == "noticias" }
        assertEquals("an open ring word is drawn as it arrived, never guessed", RingMark.Unknown("sleeping"), noticias.ring)
        assertEquals("one emoji survives the decoder whole", "\uD83D\uDCF0", noticias.avatar)
        assertTrue("an unknown permission is one more chip", noticias.permissions.contains("telepathy"))
        assertEquals("the skills count is drawn only when the row carries one", 1, bots.single { it.id == "finanzas" }.skillsCount)
        assertEquals("the row with no skills field draws no count", null, noticias.skillsCount)
        assertTrue("a known ring beside the open one", bots.any { it.ring is RingMark.Known })
        assertEquals("the model line is the row's own parts", "local-abito", bots.first().model?.provider)
    }

    @Test fun theFourHoyRowsAreTheCardsThePolicyReallyDecides() {
        val rows = AbitobotsFixtures.shelf.rows
        assertEquals(4, rows.size)
        val cards = rows.map { requireNotNull(AbitobotsCard.cardFor(it)) { "no card for ${it.id}" } }
        assertEquals(CardActions.APPROVE_AND_REJECT, cards[0].actions)
        assertEquals("the network grant's host is drawn from grant.host", "api.coingecko.com", cards[1].host)
        assertEquals(CardActions.DESKTOP_ONLY, cards[2].actions)
        assertEquals(CardActions.REJECT_ONLY, cards[3].actions)
        assertNull("the desktop-only card offers no grant of the phone's", cards[2].grant)
    }

    @Test fun theTwoShelfSentencesHaveAShelfOfTheirOwn() {
        assertEquals(ShelfState.LIST, AbitobotsCard.shelfState(AbitobotsFixtures.shelf))
        assertEquals(ShelfState.EMPTY, AbitobotsCard.shelfState(AbitobotsFixtures.emptyShelf))
        assertEquals("an all-skipped frame must not read as an empty one", ShelfState.HAS_UNDRAWABLE, AbitobotsCard.shelfState(AbitobotsFixtures.undrawableShelf))
        assertTrue("and it carries no row to draw", AbitobotsFixtures.undrawableShelf.rows.isEmpty())
    }

    /**
     * R2-001 (S5): ONE mapping and not two. `KnownRing.key()` names the catalogue key and the screen turns each ring into an
     * `R.string`; this walks EVERY ring through the screen's own mapping and compares the resource's generated name with that key,
     * so a ring drawn with another ring's words fails here instead of on a phone. The generated `R.string` is read by reflection
     * because its fields are what carry the names, and a JVM test cannot resolve a resource id any other way.
     */
    @Test fun everyKnownRingIsDrawnWithTheStringNamedAfterItsOwnKey() {
        val named = R.string::class.java.declaredFields.associate { it.getInt(null) to it.name }
        for (ring in KnownRing.entries) {
            assertEquals("ring $ring must draw the string named after ${ring.key()}", ring.key(), named[ringLabelResource(ring)])
        }
        assertEquals("and no two rings share a label", KnownRing.entries.size, KnownRing.entries.map { ringLabelResource(it) }.toSet().size)
    }

    /** S2/S3/S4: the sheet draws and reports, and touches no link, no socket and no verb of its own. */
    @Test fun theApprovalSheetCallsNoLinkAndSendsNothing() {
        val sheet = java.io.File("src/main/kotlin/com/kenai/android/ui/AbitobotsApprovalSheet.kt").readText()
        for (forbidden in listOf("LinkClient", "Protocol.", "hoyApprove(", "hoyReject(", "AppModel")) {
            assertFalse("the sheet must not name $forbidden", sheet.contains(forbidden))
        }
        assertTrue("the tap is decided again from the current row (L6)", sheet.contains("approveAtTap(") && sheet.contains("rejectAtTap("))
    }
}
