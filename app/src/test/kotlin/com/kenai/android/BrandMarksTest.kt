package com.kenai.android

import com.kenai.android.core.BrandMark
import com.kenai.android.core.BrandMarks
import com.kenai.android.core.IconSpec
import com.kenai.android.core.Pills
import com.kenai.android.core.SealSize
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-21 (S1, S2, S5): three agents show the real mark of their product — Claude (#D97757), Codex in white on the
 * brand's green (#10A37F) and Gemini (#8E75B2) — as one path each, unmodified from Simple Icons (CC0) and carried
 * inside the app. Every other pill of the catalog has no reviewed mark, so it draws no logo at all.
 */
class BrandMarksTest {
    private val reviewed = listOf("integration_claude", "agent_codex", "agent_gemini")

    @Test fun onlyTheThreeReviewedAgentsCarryAMark() {
        assertEquals(reviewed, BrandMarks.catalog.map { it.pillId })
        for (id in reviewed) assertTrue("$id", BrandMarks.markOf(id) is BrandMark)
    }

    /** S5: a mark is drawn only where a review exists. The other twenty-two pills have none. */
    @Test fun noOtherPillOfTheCatalogHasAMark() {
        for (pill in Pills.catalog) if (pill.id !in reviewed) assertNull(pill.id, BrandMarks.markOf(pill.id))
        assertEquals("three marks", 3, Pills.catalog.count { BrandMarks.markOf(it.id) != null })
        assertEquals("twenty-two pills without a mark", 22, Pills.catalog.count { BrandMarks.markOf(it.id) == null })
    }

    @Test fun anUnknownPillHasNoMark() {
        for (id in listOf("", "nope", "integration_claude ", "CLAUDE")) assertNull(id, BrandMarks.markOf(id))
    }

    /** S5 again, stated where it can bite: the other Claude and the model vendors of the catalog stay without a mark. */
    @Test fun theOtherClaudeAndTheModelVendorsStayWithoutAMark() {
        for (id in listOf("agent_claude-desktop", "ai_anthropic", "ai_openai", "ai_google")) {
            assertNull("$id is not one of the three reviewed rows", BrandMarks.markOf(id))
        }
    }

    @Test fun theThreeColoursAreTheOnesTheStoryFixes() {
        val claude = BrandMarks.markOf("integration_claude")!!
        val codex = BrandMarks.markOf("agent_codex")!!
        val gemini = BrandMarks.markOf("agent_gemini")!!
        assertEquals("#D97757", claude.colorHex.uppercase())
        assertEquals("#10A37F", codex.colorHex.uppercase())
        assertEquals("#8E75B2", gemini.colorHex.uppercase())
        assertEquals("the mark itself keeps Claude's own colour", "#D97757", claude.inkHex.uppercase())
        assertEquals("the mark itself keeps Gemini's own colour", "#8E75B2", gemini.inkHex.uppercase())
        assertEquals("Codex is white on the brand's green", "#FFFFFF", codex.inkHex.uppercase())
    }

    @Test fun theBrandNamesTheStoryAsksFor() {
        assertEquals(listOf("#D97757", "#10A37F", "#8E75B2"), BrandMarks.catalog.map { it.colorHex.uppercase() })
        assertEquals(BrandMarks.CLAUDE_COLOR, BrandMarks.markOf("integration_claude")!!.colorHex)
        assertEquals(BrandMarks.OPENAI_COLOR, BrandMarks.markOf("agent_codex")!!.colorHex)
        assertEquals(BrandMarks.GEMINI_COLOR, BrandMarks.markOf("agent_gemini")!!.colorHex)
    }

    /** S1: one path per brand, never a stroke or a second colour, so nothing of the published drawing is altered. */
    @Test fun everyMarkIsTheSinglePathItsOwnerPublishes() {
        for (mark in BrandMarks.catalog) {
            val d = mark.path
            assertTrue("${mark.pillId}: a path starts with a move", d.first() == 'M' || d.first() == 'm')
            assertTrue("${mark.pillId}: one line of path data", !d.contains('\n'))
            assertTrue("${mark.pillId}: no XML", !d.contains('<') && !d.contains('>'))
            assertTrue("${mark.pillId}: no fill or stroke attribute", !d.contains('='))
            assertTrue("${mark.pillId}: only path-data characters", Regex("""^[MmLlHhVvCcSsQqTtAaZz0-9 .,+-eE]+$""").matches(d))
            assertEquals("${mark.pillId}: a colour is #RRGGBB", 7, mark.colorHex.length)
            assertEquals("${mark.pillId}: a colour is #RRGGBB", 7, mark.inkHex.length)
        }
        assertEquals("no two brands share a drawing", 3, BrandMarks.catalog.map { it.path }.toSet().size)
    }

    /** S1: the paths ride the same 24 x 24 grid the app's own icons use (core/IconSpec.kt). */
    @Test fun everyMarkStaysOnTheGrid() {
        for (mark in BrandMarks.catalog) {
            val points = onCurvePoints(mark.path)
            assertTrue("${mark.pillId}: a drawing", points.size > 10)
            for ((x, y) in points) {
                assertTrue("${mark.pillId}: x=$x", x >= 0.0 && x <= BrandMarks.GRID)
                assertTrue("${mark.pillId}: y=$y", y >= 0.0 && y <= BrandMarks.GRID)
            }
            val spanX = points.maxOf { it.first } - points.minOf { it.first }
            val spanY = points.maxOf { it.second } - points.minOf { it.second }
            assertTrue("${mark.pillId}: the mark fills its grid ($spanX x $spanY)", spanX >= 12.0 && spanY >= 12.0)
        }
    }

    @Test fun theMarksShareTheIconsGridAndTheirStrokeIsNotUsed() {
        assertEquals(IconSpec.GRID, BrandMarks.GRID, 0.0)
        // A mark is filled, so it may touch the edge the stroked icons keep clear (IconSpecTest holds that margin).
        val gemini = onCurvePoints(BrandMarks.markOf("agent_gemini")!!.path)
        assertTrue("Gemini reaches the edge of the grid", gemini.any { it.first == 0.0 || it.first == BrandMarks.GRID })
    }

    /** S1 and artboard 20: the glyph sits on a round tile of the brand's own colour at 15 % (`${color}26`), with its hairline. */
    @Test fun theTileIsTheBrandColourAtTheArtboardsAlpha() {
        val claude = BrandMarks.markOf("integration_claude")!!
        val gemini = BrandMarks.markOf("agent_gemini")!!
        assertEquals("the tile of artboard 20", 0x26D97757L, BrandMarks.plateOf(claude))
        assertEquals(0x268E75B2L, BrandMarks.plateOf(gemini))
        assertEquals("the tile's hairline, the brand's colour at 40 %", 0x66D97757L, BrandMarks.ringOf(claude))
        assertEquals("the glyph keeps the brand's own colour", 0xFFD97757L, BrandMarks.inkOf(claude))
        assertEquals(0xFF8E75B2L, BrandMarks.inkOf(gemini))
    }

    /** S1: Codex is white on the brand's green, so its tile is the green itself and the white knot reads on it. */
    @Test fun codexIsWhiteOnTheBrandsSolidGreen() {
        val codex = BrandMarks.markOf("agent_codex")!!
        assertEquals("a white glyph", 0xFFFFFFFFL, BrandMarks.inkOf(codex))
        assertEquals("on #10A37F, not a tint of it", 0xFF10A37FL, BrandMarks.plateOf(codex))
        assertEquals(0x6610A37FL, BrandMarks.ringOf(codex))
    }

    /** The seat's sizes are the artboards' and the mark is their 58 % (40 → 23, 84 → 49), as one scale for all three. */
    @Test fun theSeatHasTheArtboardsSizesAndTheMarkTheir58PerCent() {
        assertEquals(40, SealSize.ROW)
        assertEquals(84, SealSize.DETAIL)
        assertEquals(20, SealSize.HERO)
        assertEquals(23, (SealSize.ROW * SealSize.MARK_RATIO).roundToInt())
        assertEquals(49, (SealSize.DETAIL * SealSize.MARK_RATIO).roundToInt())
        assertEquals("the tile's hairline", 1, SealSize.RING)
    }

    /** The data is the same object every time: the renderers of S1 and of the widget read one table. */
    @Test fun markOfReturnsTheOneCatalogEntry() {
        for (mark in BrandMarks.catalog) assertSame(mark, BrandMarks.markOf(mark.pillId))
    }

    /**
     * The on-curve points of path data, tracked through the relative and absolute commands these three drawings use.
     * Control points and arc bulges are not visited: this proves the drawing stays inside the grid, not its curvature.
     */
    private fun onCurvePoints(d: String): List<Pair<Double, Double>> {
        val arity = mapOf('M' to 2, 'L' to 2, 'H' to 1, 'V' to 1, 'C' to 6, 'S' to 4, 'Q' to 4, 'T' to 2, 'A' to 7, 'Z' to 0)
        val tokens = Regex("""[MmLlHhVvCcSsQqTtAaZz]|[+-]?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?""").findAll(d).map { it.value }.toList()
        val points = mutableListOf<Pair<Double, Double>>()
        var x = 0.0
        var y = 0.0
        var startX = 0.0
        var startY = 0.0
        var command = ' '
        var args = mutableListOf<Double>()
        fun moveTo(px: Double, py: Double) {
            x = px
            y = py
            points += x to y
        }
        for (t in tokens) {
            if (t.first().isLetter()) {
                command = t.first()
                if (command.uppercaseChar() == 'Z') moveTo(startX, startY)
                continue
            }
            args += t.toDouble()
            val upper = command.uppercaseChar()
            if (args.size < arity.getValue(upper)) continue
            val rel = command.isLowerCase()
            fun ax(i: Int) = if (rel) x + args[i] else args[i]
            fun ay(i: Int) = if (rel) y + args[i] else args[i]
            when (upper) {
                'M' -> {
                    startX = ax(0)
                    startY = ay(1)
                    moveTo(startX, startY)
                }
                'L' -> moveTo(ax(0), ay(1))
                'H' -> moveTo(ax(0), y)
                'V' -> moveTo(x, ay(0))
                else -> moveTo(ax(args.size - 2), ay(args.size - 1)) // C, S, Q, T and A all end on their last pair
            }
            args = mutableListOf()
        }
        return points
    }
}
