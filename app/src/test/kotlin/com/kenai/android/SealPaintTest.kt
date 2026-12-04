package com.kenai.android

import com.kenai.android.core.BrandMarks
import com.kenai.android.core.SealPaint
import com.kenai.android.core.SealSize
import java.io.File
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-36 S1, the advisory R3-001 of KN-21's reviews: what a seal **paints**, as numbers a JVM test can read. Artboard 20's seal
 * is a round tile of the brand's colour, its hairline and the box the published glyph is scaled into; that is one frame of
 * core/SealFrame.kt, and `ui/AgentSeal` draws that frame instead of working the numbers out itself. A seal that changes anywhere
 * — its tile, its ink, its hairline, the ratio of its glyph or where the glyph sits — changes the frame and fails here.
 *
 * What this cannot be is a pixel render of the Composables: that needs a Compose test rule, which this project does not carry.
 * A change to how a screen paints is caught by the seat's own source guard plus this frame, and the pixels themselves stay
 * UNVERIFIED on a device (KN-21 T6).
 */
class SealPaintTest {
    private val ui by lazy { File("src/main/kotlin/com/kenai/android/ui/BrandMark.kt").readText() }

    /** The seat at density 1: 40 dp is 40 px, so every number of a frame is the artboards' own. */
    private val rowSeat = SealSize.ROW.toFloat()

    @Test fun aSealIsTheArtboardsTileItsHairlineAndItsGlyphBox() {
        for (mark in BrandMarks.catalog) {
            val seal = SealPaint.of(mark, rowSeat, ringWidth = SealSize.RING.toFloat())
            assertEquals("${mark.pillId}: the seat", rowSeat, seal.side, 0f)
            assertEquals("${mark.pillId}: the tile is the brand's own colour", BrandMarks.plateOf(mark), seal.plate)
            assertEquals("${mark.pillId}: its hairline too", BrandMarks.ringOf(mark), seal.ring)
            assertEquals("${mark.pillId}: the hairline's 1 px inset", 1f, seal.ringWidth, 0f)
            assertEquals("${mark.pillId}: the glyph keeps the brand's ink", BrandMarks.inkOf(mark), seal.ink)
            // KN-21 T2: the mark takes the seat's 58 % (40 → 23) and is centred on it, 8.4 from the corner.
            assertEquals("${mark.pillId}: the mark's ratio", SealSize.MARK_RATIO, seal.glyphSide / seal.side, 1e-6f)
            assertEquals("${mark.pillId}: centred", (seal.side - seal.glyphSide) / 2f, seal.left, 1e-4f)
            assertEquals("${mark.pillId}: the same margin down", seal.left, seal.top, 1e-4f)
            assertTrue("${mark.pillId}: the glyph sits inside its tile", seal.glyphSide < seal.side)
        }
    }

    @Test fun everySeatTheAppDrawsIsFramedByTheSameRecipe() {
        val mark = BrandMarks.markOf("integration_claude")!!
        val seats = listOf(SealSize.ROW, SealSize.DETAIL).map { SealPaint.of(mark, it.toFloat(), SealSize.RING.toFloat()) }
        // The artboards' own numbers: 40 → 23 and 84 → 49, each 8.4 and 17.6 from its corner.
        assertEquals("the two seats' glyphs", listOf(23, 49), seats.map { it.glyphSide.roundToInt() })
        assertEquals("and their corners", listOf(8, 18), seats.map { it.left.roundToInt() })
        for (seal in seats) assertEquals("one ratio for every seat", SealSize.MARK_RATIO, seal.glyphSide / seal.side, 1e-6f)
        assertNotEquals("a seat is its own frame", seats[0], seats[1])
    }

    @Test fun theRequestHeroDrawsTheGlyphAloneInTheColourTheSeatCarries() {
        // KN-21 S4: Inicio's request hero keeps the colour it reads, so it has no tile of its own and the glyph takes the seat.
        val mark = BrandMarks.markOf("agent_gemini")!!
        val hero = SealPaint.of(mark, SealSize.HERO.toFloat(), SealSize.RING.toFloat(), plate = false, tint = 0xFF00A0FF)
        assertEquals("no tile", 0L, hero.plate)
        assertEquals("no hairline", 0L, hero.ring)
        assertEquals("and no width for it", 0f, hero.ringWidth, 0f)
        assertEquals("the glyph takes the whole seat", hero.side, hero.glyphSide, 0f)
        assertEquals("from its corner", 0f, hero.left, 0f)
        assertEquals(0f, hero.top, 0f)
        assertEquals("in the seat's own colour, not the brand's", 0xFF00A0FF, hero.ink)
        // Without a tint the hero would draw the brand's ink: nothing else about the frame moves.
        assertEquals(BrandMarks.inkOf(mark), SealPaint.of(mark, SealSize.HERO.toFloat(), 1f, plate = false).ink)
    }

    @Test fun theSeatDrawsTheFrameAndWorksOutNoNumberOfItsOwn() {
        // The frame is worth pinning only while ui/AgentSeal paints it: no ratio, no corner and no brand colour is decided there.
        assertTrue("the seat asks the frame", ui.contains("SealPaint.of("))
        assertTrue("and paints what it says", ui.contains("translate(seal.left, seal.top)"))
        for (own in listOf("MARK_RATIO", "plateOf(", "ringOf(", "inkOf(", "/ 2")) {
            assertFalse("the seat works out «$own» for itself", ui.contains(own))
        }
        assertEquals("one frame per seat, no arithmetic beside it", 1, Regex("""SealPaint\.of\(""").findAll(ui).count())
        // KN-36 R3-001: the side is the canvas's measured one, not the requested one, or a parent that constrains the seat clips it.
        assertTrue("the seat takes the side the canvas measured", ui.contains("this.size.minDimension"))
        assertFalse("and never frames itself from the requested size", ui.contains("size.toPx()"))
    }

    @Test fun aConstrainedSeatIsFramedByTheSideItGotAndNotTheOneItAskedFor() {
        val mark = BrandMarks.markOf("integration_claude")!!
        // The row asks for 40 dp; a parent can hand the canvas any side, so 30 and 100 are framed as their own seats.
        for (side in listOf(30f, 100f)) {
            val seal = SealPaint.of(mark, side, SealSize.RING.toFloat())
            assertEquals("the measured side", side, seal.side, 0f)
            assertEquals("the glyph keeps 58 % of that side", side * SealSize.MARK_RATIO, seal.glyphSide, 1e-4f)
            assertEquals("centred on it", (side - seal.glyphSide) / 2f, seal.left, 1e-4f)
            assertEquals("and the same margin down", seal.left, seal.top, 1e-4f)
            assertTrue("the glyph sits inside its tile", seal.glyphSide < seal.side)
        }
    }
}
