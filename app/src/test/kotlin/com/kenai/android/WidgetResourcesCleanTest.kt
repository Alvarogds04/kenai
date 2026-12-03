package com.kenai.android

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Node

/**
 * KN-13 review finding: a stray literal `None` (a generation artefact) sat as a text node inside two preview layouts. A layout and a
 * drawable of the widgets hold only elements and attributes; any non-blank character data is a defect aapt2 or lint may flag.
 */
class WidgetResourcesCleanTest {
    private val res = File("src/main/res")

    private fun strayText(file: File): List<String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val found = mutableListOf<String>()
        fun walk(n: Node) {
            if ((n.nodeType == Node.TEXT_NODE || n.nodeType == Node.CDATA_SECTION_NODE) && n.nodeValue.isNotBlank()) found += n.nodeValue.trim()
            var c = n.firstChild
            while (c != null) { walk(c); c = c.nextSibling }
        }
        walk(doc.documentElement)
        return found
    }

    private fun widgetFiles(dir: String, prefix: String) =
        (File(res, dir).listFiles() ?: emptyArray()).filter { it.name.startsWith(prefix) && it.name.endsWith(".xml") }

    @Test fun noWidgetLayoutHasCharacterDataOutsideAttributes() {
        val files = widgetFiles("layout", "widget_")
        // KN-26: three cards and their three picker previews; the four retired shells went with their provider files.
        assertTrue("the widget layouts were found", files.size >= 6)
        for (f in files) assertEquals("${f.name} has stray text", emptyList<String>(), strayText(f))
    }

    @Test fun noWidgetDrawableHasCharacterDataOutsideAttributes() {
        val files = widgetFiles("drawable", "widget_") + widgetFiles("drawable", "preview_")
        assertTrue("the widget drawables were found", files.size >= 10)
        for (f in files) assertEquals("${f.name} has stray text", emptyList<String>(), strayText(f))
    }

    /**
     * KN-34 S1 (KN-13 L7): the four shells KN-13 retired and the stripe only the List drew are gone, and nothing may name them again.
     * Their receivers and provider files stay until KN-26, but no layout, drawable or provider of this app reads them any more.
     */
    @Test fun theRetiredWidgetLayoutsAndTheirStripeAreGoneAndNothingNamesThem() {
        for (name in listOf("widget_list.xml", "widget_alert.xml", "widget_today.xml", "widget_mood.xml")) {
            assertFalse("layout/$name is back", File(res, "layout/$name").exists())
        }
        assertFalse("drawable/widget_stripe.xml is back", File(res, "drawable/widget_stripe.xml").exists())
        val dead = listOf("@layout/widget_list", "@layout/widget_alert", "@layout/widget_today", "@layout/widget_mood", "@drawable/widget_stripe")
        for (dir in listOf("layout", "drawable", "xml")) {
            for (f in (File(res, dir).listFiles() ?: emptyArray()).filter { it.name.endsWith(".xml") }) {
                val xml = f.readText()
                for (name in dead) assertFalse("$dir/${f.name} still points at $name", xml.contains(name))
            }
        }
    }

    @Test fun noWidgetProviderHasCharacterDataOutsideAttributes() {
        for (f in (File(res, "xml").listFiles() ?: emptyArray()).filter { it.name.startsWith("kenai_") && it.name.endsWith("_info.xml") }) {
            assertEquals("${f.name} has stray text", emptyList<String>(), strayText(f))
        }
    }
}
