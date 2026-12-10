package com.kenai.android

import com.kenai.android.core.BrandMarks
import com.kenai.android.core.PillCategory
import com.kenai.android.core.Pills
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pill IDs are contract values: this fails if the catalog drifts from windows/src/core/pills.ts. */
class PillsTest {
    private data class Ref(val id: String, val name: String, val color: String, val category: String)

    private fun reference(): List<Ref> {
        val src = ReferenceFiles.read("${ReferenceFiles.CORE}/pills.ts")
        val re = Regex("""\{\s*id:\s*"([^"]+)",\s*name:\s*"([^"]+)",\s*color:\s*([^,]+),\s*category:\s*"([^"]+)"""")
        val accents = Regex("""(\w+):\s*"(#[0-9A-Fa-f]{6})"""").findAll(src.substringBefore("export const PILL_CATALOG"))
            .associate { it.groupValues[1] to it.groupValues[2] }
        return re.findAll(src).map { m ->
            val raw = m.groupValues[3].trim()
            val color = if (raw.startsWith("\"")) raw.trim('"') else accents.getValue(raw.removePrefix("ACCENT."))
            Ref(m.groupValues[1], m.groupValues[2], color, m.groupValues[4])
        }.toList()
    }

    /**
     * Pills Kenai shows on purpose although pills.ts does not list them (they are not drift):
     *
     * - `agent_pi`: Kenai shows the Pi agent with its own name and colour, added by Kenai commit 824705b to mirror
     *   Koda. Koda's pills.ts does not list it and handles `agent_pi` separately — see Koda
     *   apps/desktop-tauri/src/phone_link/tests.rs. The exception is El Controlador's technical decision.
     */
    private val kenaiOnly = setOf("agent_pi")

    /**
     * Pills pills.ts lists although Kenai has no use for them: Apple Music has no Android equivalent (support "no"
     * on the desktop ports).
     */
    private val desktopOnly = setOf("integration_music")

    @Test fun catalogMatchesDesktopExceptKenaiOnlyPills() {
        val desktop = reference()
        // The exception lists stay honest: a pill that disappears from either side fails here instead of being
        // filtered away for ever.
        for (id in kenaiOnly) {
            assertTrue("$id is a Kenai-only pill but Pills.catalog has none: drop the exception", Pills.byId(id) != null)
            assertTrue("$id is a Kenai-only pill but pills.ts now lists it: drop the exception", desktop.none { it.id == id })
        }
        for (id in desktopOnly) {
            assertTrue("$id is a desktop-only pill but Pills.catalog has it: drop the exception", Pills.byId(id) == null)
            assertTrue("$id is a desktop-only pill but pills.ts no longer lists it: drop the exception", desktop.any { it.id == id })
        }
        val expected = desktop.filter { it.id !in desktopOnly }
        val actual = Pills.catalog.filter { it.id !in kenaiOnly }
        assertTrue("parsed too few pills from pills.ts", expected.size >= 20)
        assertEquals(expected.map { it.id }, actual.map { it.id })
        for ((ref, mine) in expected.zip(actual)) {
            assertEquals(ref.name, mine.name)
            assertEquals(ref.color.uppercase(), mine.colorHex.uppercase())
            assertEquals(ref.category, mine.category.name.lowercase())
        }
    }

    @Test fun idsAreUniqueAndDefaultExists() {
        assertEquals(Pills.catalog.size, Pills.catalog.map { it.id }.toSet().size)
        assertEquals(PillCategory.WORKSPACE, Pills.byId(Pills.DEFAULT_MAIN_PILL)?.category)
    }

    /**
     * KN-21 PRESERVE: the brand mark is a second colour beside the row's own, never a replacement. The pill colours
     * of the three reviewed agents stay exactly what the desktop publishes (S1 fixes the mark's colour, not the pill's,
     * and S4 leaves the state colours alone).
     */
    @Test fun theBrandMarksLeaveThePillColoursAsTheyWere() {
        assertEquals("#F5F6F8", Pills.byId("integration_claude")!!.colorHex.uppercase())
        assertEquals("#2DD4BF", Pills.byId("agent_codex")!!.colorHex.uppercase())
        assertEquals("#8AB4F8", Pills.byId("agent_gemini")!!.colorHex.uppercase())
        for (mark in BrandMarks.catalog) {
            val pill = Pills.byId(mark.pillId)!!
            assertEquals(mark.pillId, pill.id)
            assertFalse("${pill.id}: the mark's ink is the brand's, not the pill's", pill.colorHex.equals(mark.inkHex, ignoreCase = true))
        }
    }
}
