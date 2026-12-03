package com.kenai.android

import com.kenai.android.core.RetiredWidgets
import com.kenai.android.core.Words
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What the app tells a user who had one of the six Widgets KN-26 retired (S2, S4): each one by the name the home screen showed, and where its
 * function lives now, in both languages. Nothing is dropped silently, and no entry sends the user to a Widget the picker no longer offers.
 */
class RetiredWidgetsTest {
    private val both = listOf(Words.EN, Words.ES)

    /** The labels the picker offers after KN-26, read from the tables the app itself is built from. */
    private val kept = listOf("widget_activity_label", "widget_big_label", "widget_ring_label")
    private val tables = mapOf(
        "en" to File("../i18n/app-strings.json").readText(),
        "es" to File("../i18n/app-strings.es.json").readText(),
    )

    private fun tag(w: Words) = if (w === Words.ES) "es" else "en"
    private fun label(tag: String, key: String) =
        Regex("\"$key\": \"([^\"]*)\"").find(tables.getValue(tag))!!.groupValues[1]

    /** The names of the three Widgets that stay, as the picker shows them in one language. */
    private fun keptNames(w: Words) = kept.map { label(tag(w), it) }

    @Test fun onlyTheWidgetsKn26RetiredAreExplained() {
        for (w in both) assertEquals("six retired in KN-26", 6, RetiredWidgets.of(w).entries.size)
    }

    @Test fun everyRetiredWidgetIsNamedAndSaysWhereItWent() {
        for (w in both) {
            for (e in RetiredWidgets.of(w).entries) {
                assertTrue("a name", e.name.isNotBlank())
                assertTrue("where it went, for ${e.name}", e.where.isNotBlank())
                assertTrue("${e.name} must say it lives in one of the Widgets that stay now: ${e.where}", keptNames(w).any { e.where.contains(it) })
                assertTrue("${e.name} is one short line: ${e.where}", e.where.length <= 90)
            }
        }
    }

    /** The names the home screen showed, in both languages: a user has to recognise the Widget that disappeared from it. */
    @Test fun theNamesAreTheOnesTheHomeScreenShowed() {
        assertEquals(
            listOf("Kenai and your top agent (2x2)", "One-line status (4x1)", "All your agents", "Approvals waiting", "Finished today", "Agents' mood"),
            RetiredWidgets.of(Words.EN).entries.map { it.name },
        )
        assertEquals(
            listOf("Kenai y tu agente principal (2x2)", "Estado en una línea (4x1)", "Todos tus agentes", "Aprobaciones pendientes", "Terminadas hoy", "Ánimo de los agentes"),
            RetiredWidgets.of(Words.ES).entries.map { it.name },
        )
    }

    /** S4, and the advisory R3-001 of KN-26: a destination is a Widget that exists, never one this story took away. */
    @Test fun noEntryPointsAtAWidgetThatNoLongerExists() {
        for (w in both) {
            val live = keptNames(w)
            val retired = RetiredWidgets.of(w).entries.map { it.name }
            for (e in RetiredWidgets.of(w).entries) {
                // Every destination is quoted, and every quoted word is the exact label of a Widget the picker still offers.
                val quoted = Regex("«([^»]*)»").findAll(e.where).map { it.groupValues[1] }.toList()
                assertTrue("${e.name} names no Widget at all: ${e.where}", quoted.isNotEmpty())
                for (q in quoted) assertTrue("${e.name} points at «$q», which the picker no longer offers", q in live)
                // And no entry sends a user back to a Widget that is gone, itself included.
                for (r in retired) assertFalse("${e.name} points back at the retired «$r»: ${e.where}", e.where.contains(r))
            }
        }
    }

    @Test fun theFinishedTodayCountIsExplainedAsApproximateAndPhoneOnly() {
        val today = RetiredWidgets.of(Words.EN).entries.single { it.name == "Finished today" }
        assertTrue(today.where, today.where.contains("approx."))
        val hoy = RetiredWidgets.of(Words.ES).entries.single { it.name == "Terminadas hoy" }
        assertTrue(hoy.where, hoy.where.contains("aprox."))
    }

    @Test fun theSpanishIsSpanishAndNotTheEnglishText() {
        val en = RetiredWidgets.of(Words.EN).entries
        val es = RetiredWidgets.of(Words.ES).entries
        assertEquals(en.size, es.size)
        for (i in es.indices) {
            assertFalse("entry $i is not translated", en[i].name == es[i].name && en[i].where == es[i].where)
            assertFalse("entry $i keeps the English line", en[i].where == es[i].where)
        }
        assertTrue(es.any { it.where.contains("ahora") })
    }

    @Test fun itMeetsTheAskEveryWidgetSourceMustMeet() {
        // The same guard every Widget source has (WidgetSurfacesTest): names and one plain line, nothing else.
        val src = File("src/main/kotlin/com/kenai/android/core/RetiredWidgets.kt").readText()
        for (word in listOf("statusText", "finalLine", "steps", ".command", "files", "project")) assertFalse("$word", src.contains(word))
        for (word in listOf("decide", "allow", "deny", "approve", "answer", "unpair")) assertFalse(word, src.contains(word, ignoreCase = true))
    }
}
