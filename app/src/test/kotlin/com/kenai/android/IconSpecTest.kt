package com.kenai.android

import com.kenai.android.core.BrandMarks
import com.kenai.android.core.IconKind
import com.kenai.android.core.IconShape
import com.kenai.android.core.IconSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IconSpecTest {
    @Test fun everyIconHasADrawing() {
        for (k in IconKind.entries) assertTrue("$k", IconSpec.shapes(k).isNotEmpty())
    }

    @Test fun everythingStaysOnTheGridWithRoomForTheStroke() {
        val margin = IconSpec.STROKE / 2
        for (k in IconKind.entries) for (v in IconSpec.extent(k)) {
            assertTrue("$k point $v", v >= margin && v <= IconSpec.GRID - margin)
        }
    }

    @Test fun polylinesHavePairsAndAtLeastTwoPoints() {
        for (k in IconKind.entries) for (s in IconSpec.shapes(k)) if (s is IconShape.Poly) {
            assertEquals("$k", 0, s.points.size % 2)
            assertTrue("$k", s.points.size >= 4)
        }
    }

    @Test fun noTwoIconsAreTheSameDrawing() {
        assertEquals(IconKind.entries.size, IconKind.entries.map { IconSpec.shapes(it) }.toSet().size)
    }

    @Test fun theSettingsIconIsNotASunOrAGear() {
        // The old gear was a ring with eight spokes. Settings is two rails with two knobs.
        val s = IconSpec.shapes(IconKind.SLIDERS)
        assertEquals(2, s.count { it is IconShape.Circle })
        assertTrue(s.none { it is IconShape.Arc })
        assertTrue(s.filterIsInstance<IconShape.Poly>().all { p -> p.points[1] == p.points[3] }) // every rail is horizontal
    }

    @Test fun strokeIsTheSameAsThePc() {
        assertEquals(1.9, IconSpec.STROKE, 0.0)
    }

    /**
     * KN-21 S1: the three brand marks are filled paths from Simple Icons, not strokes of this file, but they ride this
     * same grid, so one scale factor serves the icons and the marks alike.
     */
    @Test fun theBrandMarksRideThisGrid() {
        assertEquals(24.0, IconSpec.GRID, 0.0)
        assertEquals(IconSpec.GRID, BrandMarks.GRID, 0.0)
    }

    /** kenai-0.1 S9: the request hero's fingerprint on Allow, the risk line's warning and the expiry clock, drawn in code. */
    @Test fun theRequestHeroIconsExist() {
        for (k in listOf("FINGERPRINT", "WARNING", "CLOCK")) assertTrue(k, IconKind.entries.any { it.name == k })
        assertTrue("a warning is a triangle", IconSpec.shapes(IconKind.WARNING).any { it is IconShape.Poly && it.points.size >= 8 })
        assertTrue("a clock is a circle with hands", IconSpec.shapes(IconKind.CLOCK).any { it is IconShape.Circle })
        assertTrue("a fingerprint is made of arcs", IconSpec.shapes(IconKind.FINGERPRINT).count { it is IconShape.Arc } >= 2)
    }

    /**
     * KN-20 S1: «Conversaciones» in the chat header is the artboards' `list` glyph — three rails with a dot on each row — and
     * not the Agents tab's icon, which is drawn in the same screen's bottom bar.
     */
    @Test fun theConversationsIconIsTheListGlyphAndNotTheAgentsOne() {
        assertTrue("the header's icon has its own kind", IconKind.entries.any { it.name == "LIST" })
        val shapes = IconSpec.shapes(IconKind.LIST)
        val lines = shapes.filterIsInstance<IconShape.Poly>()
        assertEquals("three rails and three dots", 6, lines.size)
        val rails = lines.filter { it.points[2] - it.points[0] > 1.0 }
        val dots = lines.filter { it.points[2] - it.points[0] <= 1.0 }
        assertEquals("three rails", 3, rails.size)
        assertEquals("three dots", 3, dots.size)
        assertEquals("a dot on each rail's row", dots.map { it.points[1] }.sorted(), rails.map { it.points[1] }.sorted())
        assertEquals("all the dots sit on one axis, left of the rails", 1, dots.map { it.points[0] }.toSet().size)
        assertTrue("the dots stay clear of the rails", dots.maxOf { it.points[0] } < rails.minOf { it.points[0] })
        assertTrue("no rings: those are the tab icon's", shapes.none { it is IconShape.Circle })
        assertNotEquals("not the Agents tab's drawing", IconSpec.shapes(IconKind.AGENTS), shapes)
    }

    /** KN-22 S1/T3: the Agents tab, on the artboard's 24 grid: three dots on the left and three rails to their right. */
    @Test fun theAgentsIconIsAThreeRowList() {
        val shapes = IconSpec.shapes(IconKind.AGENTS)
        val dots = shapes.filterIsInstance<IconShape.Circle>()
        val rails = shapes.filterIsInstance<IconShape.Poly>()
        assertEquals("three dots", 3, dots.size)
        assertEquals("three rails", 3, rails.size)
        assertEquals("one dot per row, down the left", listOf(7.0, 12.0, 17.0), dots.map { it.cy })
        assertEquals("all the dots sit on one axis", 1, dots.map { it.cx }.toSet().size)
        for (rail in rails) {
            assertEquals("a rail is horizontal", rail.points[1], rail.points[3], 0.0)
            assertEquals("a rail starts clear of its dot", 11.5, rail.points[0], 0.0)
            assertEquals("a rail ends inside the grid", 19.5, rail.points[2], 0.0)
        }
        assertEquals("a rail on each dot's row", dots.map { it.cy }.sorted(), rails.map { it.points[1] }.sorted())
    }
}
