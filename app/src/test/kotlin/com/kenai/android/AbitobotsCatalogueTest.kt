package com.kenai.android

import com.kenai.android.core.HoySentence
import com.kenai.android.core.KnownRing
import com.kenai.android.core.key
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-43 T4a (S5, S6 — the text only): the words of the Abitobot card and of the «Hoy» shelf, in es and en, from `i18n/` — the source
 * both `strings.xml` are generated from. The keys the code itself can produce come from [HoySentence.key] and not from a copy of
 * this list; the rest are the labels the screen draws beside them, named here once, because nothing in Kotlin holds them yet.
 */
class AbitobotsCatalogueTest {
    private fun catalogue(path: String): Map<String, String> {
        val strings = JSONObject(File(path).readText()).getJSONObject("strings")
        return strings.keys().asSequence().associateWith { strings.getString(it) }
    }

    private val english by lazy { catalogue("../i18n/app-strings.json") }
    private val spanish by lazy { catalogue("../i18n/app-strings.es.json") }

    /** The card's labels, the shelf's sentences and title, the list's title and empty text, the five rings and the fallbacks. */
    private val labels = listOf(
        "abitobots_title", "abitobots_list_empty", "abitobots_skills", "abitobots_permission_execute",
        "abitobots_card_title", "abitobots_grant_read", "abitobots_grant_write", "abitobots_grant_network", "abitobots_host",
        "abitobots_approve", "abitobots_reject",
        "abitobots_hoy_title", "abitobots_hoy_empty", "abitobots_hoy_undrawable",
        "abitobots_ring_working", "abitobots_ring_waiting", "abitobots_ring_done", "abitobots_ring_idle", "abitobots_ring_error",
        "abitobots_unknown_permission", "abitobots_unknown_ring",
        "abitobots_fixture_decision", "abitobots_fixture_none",
    )

    /** Every key this unit adds: the labels above plus the one sentence the model names, which is read from the model itself. */
    private val keys by lazy { labels + HoySentence.entries.map { it.key() } }

    /** The format tokens of a string, order-independent, as the generator compares them: positional arguments and literal `%`. */
    private fun placeholders(text: String): List<String> = Regex("""%(\d+\$)?[a-zA-Z%]""").findAll(text).map { it.value }.sorted().toList()

    @Test fun everyKeyTheCardAndTheShelfNeedIsInBothLanguages() {
        for (key in keys) {
            assertTrue("$key is missing from app-strings.json", key in english)
            assertTrue("$key is missing from app-strings.es.json", key in spanish)
            assertTrue("$key is blank in English: «${english[key]}»", english[key].orEmpty().isNotBlank())
            assertTrue("$key is blank in Spanish: «${spanish[key]}»", spanish[key].orEmpty().isNotBlank())
        }
    }

    @Test fun bothLanguagesKeepTheSamePlaceholders() {
        for (key in keys) assertEquals("placeholders of $key", placeholders(english.getValue(key)), placeholders(spanish.getValue(key)))
        assertEquals("the host is drawn as a labelled value, the repo's own style", listOf("%1\$s"), placeholders(english.getValue("abitobots_host")))
    }

    /** The model's own key is the catalogue's key: the card draws no string of its own (S2's words are the catalogue's words). */
    @Test fun theSentenceTheCardNamesIsTheKeyTheCatalogueCarries() {
        assertEquals("abitobots_approve_on_computer", HoySentence.APPROVE_ON_COMPUTER.key())
        assertTrue(HoySentence.APPROVE_ON_COMPUTER.key() in english)
    }

    /** T4b: the five rings the screen draws are exactly the model's five, named by the model and not by a copy of the list. */
    @Test fun everyKnownRingResolvesToItsOwnCatalogueKey() {
        assertEquals(
            setOf(
                "abitobots_ring_working", "abitobots_ring_waiting", "abitobots_ring_done", "abitobots_ring_idle", "abitobots_ring_error",
            ),
            KnownRing.entries.map { it.key() }.toSet(),
        )
        for (ring in KnownRing.entries) assertTrue("${ring.key()} in English", ring.key() in english)
    }

    /**
     * The sentence pinned in the one place it is drawn: `execute` is approved on the computer and the card says so. The Spanish wording
     * was set by the human's decision of 8 Dec 2026 (tú, like the rest of the catalogue) and is not S2's own words verbatim; S2 keeps
     * its original quote in the ODD.
     */
    @Test fun theComputerSentenceIsTheOneTheSpecNames() {
        assertEquals("Approve it on the computer", english.getValue("abitobots_approve_on_computer"))
        assertEquals("Apruébalo en la computadora", spanish.getValue("abitobots_approve_on_computer"))
    }

    /** L5's two shelf sentences, which are what keeps a frame this build could not draw from reading as «nothing pending». */
    @Test fun theShelfSaysWhatL5AsksItToSay() {
        assertEquals("There are requests this version cannot show.", english.getValue("abitobots_hoy_undrawable"))
        assertEquals("Hay pedidos que esta versión no puede mostrar.", spanish.getValue("abitobots_hoy_undrawable"))
        assertTrue("and the empty shelf is neutral Spanish, as KN-19 left the catalogue", spanish.getValue("abitobots_hoy_empty").startsWith("No tienes nada pendiente"))
    }
}
