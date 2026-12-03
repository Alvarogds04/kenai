package com.kenai.android

import com.kenai.android.core.BrandMarks
import com.kenai.android.core.SealSize
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-21 (S1, S2, S5) in «Sesiones y actividad» (artboard 01): a row carries the seal of its agent's product — the product's
 * own mark, filled on the round tinted tile — and an agent whose mark nobody has reviewed draws nothing at all: no tile, no
 * initials, no stand-in. The widget draws with RemoteViews, so what a device paints is source-guarded here, as
 * WidgetPreviewTest and ActivityPlanTest already do for the rest of the card; only a device can show how the filled mark
 * looks at density 3 (UNVERIFIED on a device, KN-21 T6).
 */
class BrandSealWidgetTest {
    private val res = "src/main/res/"
    private val main = "src/main/kotlin/com/kenai/android/"
    private fun read(path: String) = File(path).readText()
    private val widget = read(main + "app/GlanceWidget.kt")

    /** The renderer's table: the pill of a reviewed agent to the vector the row's ImageView is given. */
    private val seals: Map<String, String> =
        Regex("""\"(\w+)\" to R\.drawable\.(brand_seal_\w+)""").findAll(widget).associate { it.groupValues[1] to it.groupValues[2] }

    private fun drawable(name: String) = read("${res}drawable/$name.xml")
    private fun pathData(attrs: String) = Regex("""android:pathData="([^"]*)"""").find(attrs)!!.groupValues[1]
    private fun hex(argb: Long) = "#" + argb.toUInt().toString(16).uppercase().padStart(8, '0')

    @Test fun everyReviewedMarkReachesTheWidgetAndNoOneElseDoes() {
        // S1 and S5: the three reviewed agents have a seal and the twenty-two others have none — not even a file to wire in.
        assertEquals("the three reviewed agents, and only them", BrandMarks.catalog.map { it.pillId }.sorted(), seals.keys.sorted())
        for ((pillId, name) in seals) {
            assertEquals(name, pillId, BrandMarks.markOf(pillId)!!.pillId)
            assertTrue("${res}drawable/$name.xml", File("${res}drawable/$name.xml").exists())
        }
        val bundled = File(res + "drawable").listFiles()!!.filter { it.name.startsWith("brand_seal_") }.map { it.nameWithoutExtension }.sorted()
        assertEquals("a seal drawable for an agent no one reviewed", seals.values.sorted(), bundled)
    }

    /** S1: the seal is drawn from the one path of core/BrandMarks.kt, so the row, the detail and the widget cannot drift. */
    @Test fun everySealDrawsTheOnePathOfItsMark() {
        assertEquals("a seal for each of the three marks", BrandMarks.catalog.size, seals.size)
        for ((pillId, name) in seals) {
            val xml = drawable(name)
            val mark = BrandMarks.markOf(pillId)!!
            val glyph = Regex("""<group[^>]*>\s*<path([^>]*)/>""").find(xml)?.groupValues?.get(1)
            assertNotNull("$name: a glyph inside the group that scales it", glyph)
            assertEquals("$name: the same path data as core/BrandMarks.kt", mark.path, pathData(glyph!!))
            // A mark is filled, as its owner publishes it: never a stroke of Kenai's own and never a second colour.
            assertTrue("$name: filled, not stroked", glyph.contains("android:fillColor=") && !glyph.contains("android:strokeColor="))
            // Three paths and no more: the tile, its hairline and the mark.
            assertEquals("$name: the tile, its hairline and the mark", 3, Regex("""<path\b""").findAll(xml).count())
        }
    }

    /** S1: the tile is the brand's colour at 15 % with its 40 % hairline, and the glyph keeps the brand's own colour (artboard 01). */
    @Test fun everySealKeepsTheMarksOwnColours() {
        assertEquals("a seal for each of the three marks", BrandMarks.catalog.size, seals.size)
        for ((pillId, name) in seals) {
            val xml = drawable(name)
            val mark = BrandMarks.markOf(pillId)!!
            val fills = Regex("""android:fillColor="([^"]*)"""").findAll(xml).map { it.groupValues[1] }.toList()
            val strokes = Regex("""android:strokeColor="([^"]*)"""").findAll(xml).map { it.groupValues[1] }.toList()
            assertTrue("$name: the tile, plateOf", fills.contains(hex(BrandMarks.plateOf(mark))))
            assertTrue("$name: the mark, inkOf", fills.contains(hex(BrandMarks.inkOf(mark))))
            assertTrue("$name: the hairline, ringOf", strokes.contains(hex(BrandMarks.ringOf(mark))))
            // The marks ride the icons' 24 x 24 grid and take the seat's 58 %, so one scale serves the app and the widget.
            assertTrue("$name: the shared grid", xml.contains("""android:viewportWidth="24"""") && xml.contains("""android:viewportHeight="24""""))
            assertEquals("$name: the mark's ratio", SealSize.MARK_RATIO, Regex("""android:scaleX="([\d.]+)"""").find(xml)!!.groupValues[1].toFloat(), 0.001f)
        }
    }

    /** S5 and the design: the slot is GONE — not INVISIBLE — so a row without a mark looks exactly as it did, with no 32dp hole. */
    @Test fun theSlotIsHiddenWhenThereIsNoReviewedMarkAndNothingStandsInForIt() {
        val layout = read(res + "layout/widget_glance.xml")
        val rows = Regex("""<LinearLayout\s+android:id="@\+id/glance_row\d".*?</LinearLayout>""", RegexOption.DOT_MATCHES_ALL).findAll(layout).toList()
        assertEquals("one slot per row", 5, rows.size)
        rows.forEachIndexed { i, row ->
            val first = Regex("""<ImageView\s+android:id="@\+id/(\w+)""").find(row.value)!!.groupValues[1]
            assertEquals("the seal leads the row", "glance_seal$i", first)
            assertTrue("the seal is the artboard's 32dp", row.value.contains("""android:layout_height="32dp""""))
            assertTrue("it starts hidden", row.value.contains("""android:visibility="gone""""))
            assertFalse("no 32dp hole", row.value.contains("invisible"))
            // The rest of the row is untouched: the 48dp minimum and its dot, name, state word and counter stay as they were.
            assertTrue("glance_row$i keeps its height", row.value.contains("""android:layout_height="@dimen/widget_row_min""""))
            for (part in listOf("dot$i", "name$i", "state$i", "progress$i")) assertTrue(part, row.value.contains("@+id/glance_$part"))
        }
        // GONE and never INVISIBLE: hiding a slot must not leave its 32dp of empty space beside the dot.
        assertTrue(widget.contains("v.setViewVisibility(r.seal, View.GONE)"))
        assertFalse(widget.contains("View.INVISIBLE"))
        // No placeholder and no initials: the renderer only ever sets an image in that slot, never a letter or a bitmap of one.
        val writes = Regex("""v\.(\w+)\(r\.seal[,)]""").findAll(widget).map { it.groupValues[1] }.toSet()
        assertEquals("the seal slot only takes an image and its visibility", setOf("setImageViewResource", "setViewVisibility"), writes)
        // And no stand-in for the mark: Koda stays where he is Kenai himself (S4).
        assertFalse("Koda", widget.contains("Koda"))
    }

    @Test fun theSealIsAVectorRemoteViewsCanSetAndTheRowStillOpensItsAgent() {
        // A vector resource through setImageViewResource: no bitmap is built for a seal and nothing is fetched (S2).
        assertTrue(widget.contains("v.setImageViewResource(r.seal, seal)"))
        assertTrue(widget.contains("fun sealOf(pillId: String)"))
        assertFalse(widget.contains("setImageViewBitmap(r.seal"))
        for (name in seals.values) assertTrue(name, drawable(name).contains("<vector"))
        assertTrue(widget.contains("WidgetHub.openSession(context, WidgetHub.CODE_GLANCE_ROW + i, row.pillId)"))
    }

    /**
     * The picker preview (KN-21 T3): the still picture carries the same seal, from the same three drawables, and each one sits in the row of
     * its own agent. The sample lists Claude Code, Codex and Gemini CLI — all three reviewed — so every sample row shows its seal and none is
     * hidden; a sample row for an agent without a review would carry no slot at all, exactly as the Widget hides it (S5). Nothing else of the
     * preview moves: a seal has no id (a preview is static), no string and no description, and the rows keep their height.
     */
    @Test fun thePreviewOfTheCardCarriesTheSameThreeSeals() {
        val ofAgent = mapOf(
            "brand_seal_claude" to "widget_sample_claude",
            "brand_seal_codex" to "widget_sample_codex",
            "brand_seal_gemini" to "widget_sample_gemini",
        )
        // KN-26: the retired List's preview went with its provider; the surviving card's preview carries all three seals.
        for (name in listOf("widget_preview_glance")) {
            val xml = read("${res}layout/$name.xml")
            val rows = Regex("""<LinearLayout\s+android:layout_width="match_parent"\s+android:layout_height="@dimen/widget_row_min".*?</LinearLayout>""", RegexOption.DOT_MATCHES_ALL).findAll(xml).toList()
            assertEquals("$name: the three sample rows", 3, rows.size)
            assertEquals("$name: and still three rows of that height", 3, Regex("""android:layout_height="@dimen/widget_row_min""").findAll(xml).count())
            val drawn = rows.map { row ->
                val seal = Regex("""<ImageView\s+android:layout_width="(\S+)".*?android:src="@drawable/(\w+)"""", RegexOption.DOT_MATCHES_ALL).find(row.value)!!
                assertEquals("$name: the seal leads the row, as on artboard 01", "32dp", seal.groupValues[1])
                assertTrue("$name: ${row.value.take(120)}", row.value.contains("""android:importantForAccessibility="no"""))
                assertFalse("$name: a sample row hides its seal", row.value.contains("""android:visibility="gone"""))
                val drawable = seal.groupValues[2]
                assertTrue("$name: $drawable is not the seal of its row", row.value.contains("@string/" + ofAgent.getValue(drawable)))
                drawable
            }
            assertEquals("$name: the three seals of the sample, row by row", ofAgent.keys.toList(), drawn)
            // A still picture stays static and silent: no id to push into, no text and no description of its own.
            assertEquals("$name: no id on a seal", 0, Regex("""@\+id/glance_seal""").findAll(xml).count())
            for (seal in Regex("""<ImageView[^>]*brand_seal_\w+"\s*/>""").findAll(xml)) {
                assertFalse("$name: ${seal.value}", seal.value.contains("android:id=") || seal.value.contains("android:text=") || seal.value.contains("contentDescription"))
            }
        }
    }
}
