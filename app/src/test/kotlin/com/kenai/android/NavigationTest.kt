package com.kenai.android

import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasPlace
import com.kenai.android.core.Nav
import com.kenai.android.core.Screen
import com.kenai.android.core.Tab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationTest {
    private val roots = listOf(Screen.HOME, Screen.AGENTS, Screen.CHAT, Screen.SETTINGS)
    private val below = listOf(Screen.HISTORY, Screen.HISTORY_DETAIL, Screen.GALLERY, Screen.DIAGNOSTICS, Screen.LICENCES, Screen.SESSION, Screen.SCAN, Screen.QUESTION)

    /** KN-22 S1: four tabs, the same order and the same shape as artboard 35. */
    @Test fun theBarHasFourTabsInTheArtboardsOrder() {
        assertEquals(listOf(Tab.HOME, Tab.AGENTS, Tab.CHAT, Tab.SETTINGS), Nav.tabs())
    }

    @Test fun theBarShowsOnTheFourRootsOnly() {
        for (s in roots) assertTrue("$s", Nav.barVisible(s, keyboardOpen = false))
        for (s in below) assertFalse("$s", Nav.barVisible(s, false))
    }

    @Test fun theBarHidesWhileTheKeyboardIsOpen() {
        for (s in Screen.entries) assertFalse("$s", Nav.barVisible(s, keyboardOpen = true))
    }

    /** KN-22 S4: Agents is a screen of its own, not a label without a place to go. */
    @Test fun theAgentsTabIsAScreenOfItsOwn() {
        assertEquals(Screen.AGENTS, Nav.screenOf(Tab.AGENTS))
        assertEquals(Tab.AGENTS, Nav.tabOf(Screen.AGENTS))
        assertTrue(Nav.isRoot(Screen.AGENTS))
        for (s in below) assertFalse("$s", Nav.isRoot(s))
    }

    @Test fun everyTabLeadsToItsOwnScreen() {
        for (t in Tab.entries) assertEquals(t, Nav.tabOf(Nav.screenOf(t)))
    }

    @Test fun pagesBelowSettingsKeepSettingsHighlighted() {
        for (s in listOf(Screen.SETTINGS, Screen.HISTORY, Screen.HISTORY_DETAIL, Screen.GALLERY, Screen.DIAGNOSTICS, Screen.LICENCES)) assertEquals(Tab.SETTINGS, Nav.tabOf(s))
        assertNull(Nav.tabOf(Screen.SCAN))
        assertNull(Nav.tabOf(Screen.SESSION))
        assertNull(Nav.tabOf(Screen.QUESTION))
    }

    @Test fun backFromAChildPageReturnsToItsOwnRoot() {
        for (s in listOf(Screen.HISTORY, Screen.GALLERY, Screen.DIAGNOSTICS, Screen.LICENCES)) {
            assertEquals("$s", Screen.SETTINGS, Nav.back(s, listOf(Tab.HOME, Tab.SETTINGS)))
        }
    }

    /**
     * KN-24 S1/S4: the detail of a decision is the list's child, not Settings', so Back walks detail → list → its root, and
     * the list keeps its own way back whatever route brought the user to it.
     */
    @Test fun theHistoryDetailBelongsToTheListAndTheListKeepsItsOwnBack() {
        assertEquals(Screen.HISTORY, Nav.back(Screen.HISTORY_DETAIL, listOf(Tab.HOME, Tab.SETTINGS)))
        assertEquals("the list still goes to its root", Screen.SETTINGS, Nav.back(Screen.HISTORY, listOf(Tab.HOME, Tab.SETTINGS)))
        assertEquals("and that root to where the user came from", Screen.HOME, Nav.back(Screen.SETTINGS, listOf(Tab.HOME, Tab.SETTINGS)))
        assertEquals(Tab.SETTINGS, Nav.tabOf(Screen.HISTORY_DETAIL))
        assertFalse("the bar is not on the detail", Nav.barVisible(Screen.HISTORY_DETAIL, keyboardOpen = false))
    }

    /** S5: «vuelve a la pestaña de la que salí y no siempre a Inicio». */
    @Test fun backFromATabRootReturnsToTheTabTheUserCameFrom() {
        assertEquals(Screen.CHAT, Nav.back(Screen.AGENTS, listOf(Tab.HOME, Tab.CHAT, Tab.AGENTS)))
        assertEquals(Screen.AGENTS, Nav.back(Screen.CHAT, listOf(Tab.HOME, Tab.AGENTS, Tab.CHAT)))
        assertEquals(Screen.HOME, Nav.back(Screen.CHAT, listOf(Tab.HOME, Tab.CHAT)))
        assertEquals(Screen.HOME, Nav.back(Screen.AGENTS, listOf(Tab.HOME, Tab.AGENTS)))
        assertEquals(Screen.AGENTS, Nav.back(Screen.SETTINGS, listOf(Tab.HOME, Tab.AGENTS, Tab.SETTINGS)))
    }

    @Test fun backOnTheFirstTabLeavesTheApp() {
        assertNull(Nav.back(Screen.HOME, listOf(Tab.HOME)))
        assertNull(Nav.back(Screen.AGENTS, listOf(Tab.AGENTS)))
        assertNull(Nav.back(Screen.CHAT, emptyList()))
    }

    @Test fun aFullScreenTaskStillGoesHome() {
        for (s in listOf(Screen.SESSION, Screen.SCAN, Screen.QUESTION)) assertEquals("$s", Screen.HOME, Nav.back(s, listOf(Tab.HOME, Tab.SETTINGS)))
    }

    /**
     * KN-38 T5/C3a: Ajustes › Finanzas is a PLACE below Ajustes and not a new [Screen] (KN-37 L17). The place means something
     * only while Ajustes is the selected screen: anywhere else it is nothing, so a place left behind by leaving Ajustes can
     * never hide the bar, eat Back or reopen the page by itself.
     */
    @Test fun aFinanzasPlaceCountsOnlyWhileAjustesIsTheSelectedScreen() {
        val march = FinanzasMonth.parse("2026-03")!!
        val places = listOf(
            Nav.openFinanzas(),
            FinanzasPlace.Page(FinanzasPage.MOVIMIENTOS, march),
            FinanzasPlace.Page(FinanzasPage.MESES),
            FinanzasPlace.Page(FinanzasPage.CATEGORIAS),
            FinanzasPlace.Page(FinanzasPage.PLAN),
            FinanzasPlace.Page(FinanzasPage.DASHBOARD, march),
        )
        for (screen in Screen.entries) {
            assertNull("$screen: nothing opened, nothing below", Nav.placeBelow(screen, null))
            for (place in places) {
                assertEquals("$screen / $place", if (screen == Screen.SETTINGS) place else null, Nav.placeBelow(screen, place))
            }
        }
    }

    /** A place under Ajustes hides the bar exactly like a page below a tab, and closing it gives the bar back. */
    @Test fun theBarStaysHiddenWhileAPlaceIsOpenAndComesBackWhenItCloses() {
        val march = FinanzasMonth.parse("2026-03")!!
        val open = listOf(Nav.openFinanzas()) + FinanzasPage.entries.map { FinanzasPlace.Page(it, march) }
        for (place in open) {
            for (s in roots) assertFalse("$s with $place", Nav.barVisible(s, keyboardOpen = false, place = place))
        }
        for (s in roots) assertTrue("$s, no place", Nav.barVisible(s, keyboardOpen = false, place = null))
        assertFalse("the keyboard still wins over a closed place", Nav.barVisible(Screen.SETTINGS, keyboardOpen = true, place = null))
        assertFalse("and a page below the bar never shows it", Nav.barVisible(Screen.HISTORY, keyboardOpen = false, place = null))
    }

    /** The trail: a tab already walked drops what came after it (Back landing there), a new one is appended (a tap). */
    @Test fun theTrailGrowsWithATapAndShrinksWithBack() {
        assertEquals(listOf(Tab.HOME, Tab.AGENTS), Nav.trail(listOf(Tab.HOME), Tab.AGENTS))
        assertEquals(listOf(Tab.HOME, Tab.CHAT, Tab.SETTINGS), Nav.trail(listOf(Tab.HOME, Tab.CHAT), Tab.SETTINGS))
        assertEquals("Back landing on a tab drops what came after it", listOf(Tab.HOME, Tab.CHAT), Nav.trail(listOf(Tab.HOME, Tab.CHAT, Tab.SETTINGS), Tab.CHAT))
        assertEquals("the tab on screen is not added twice", listOf(Tab.HOME, Tab.CHAT), Nav.trail(listOf(Tab.HOME, Tab.CHAT), Tab.CHAT))
        assertEquals(listOf(Tab.AGENTS), Nav.trail(emptyList(), Tab.AGENTS))
    }

    @Test fun backWalksTheTrailAndAlwaysEndsOutsideTheApp() {
        for (start in Screen.entries) {
            val tab = Nav.tabOf(start) ?: Tab.HOME
            var trail = listOf(Tab.HOME, tab).distinct()
            var s = start
            var steps = 0
            while (true) {
                val next = Nav.back(s, trail) ?: break
                trail = Nav.trail(trail, Nav.tabOf(next) ?: Tab.HOME)
                s = next
                assertTrue("loop from $start", ++steps < 10)
            }
            assertEquals("from $start", Screen.HOME, s)
        }
    }

    @Test fun aRecreatedActivityReopensTheScreenThatWasOpen() {
        // S4: a light/dark switch, a rotation or a language change must not send the user back to Home.
        assertEquals(Screen.SETTINGS, Nav.restore(Screen.SETTINGS.name, sessionPill = null))
        for (s in Screen.entries) assertEquals("$s", s, Nav.restore(s.name, sessionPill = "pill-1", questionPending = true))
    }

    /** KN-24 S1: the detail comes back after a rotation only while the decision it shows is still in the log. */
    @Test fun aHistoryDetailComesBackOnlyWhileItsDecisionIsStillThere() {
        assertEquals(Screen.HISTORY_DETAIL, Nav.detailOrList(Screen.HISTORY_DETAIL, decisionPresent = true))
        assertEquals("the log changed meanwhile: the list", Screen.HISTORY, Nav.detailOrList(Screen.HISTORY_DETAIL, decisionPresent = false))
        assertEquals("other screens do not care", Screen.SETTINGS, Nav.detailOrList(Screen.SETTINGS, decisionPresent = false))
        assertEquals("nor is the list ever turned into a detail", Screen.HISTORY, Nav.detailOrList(Screen.HISTORY, decisionPresent = true))
    }

    @Test fun nothingOrSomethingUnknownSavedOpensHome() {
        assertEquals(Screen.HOME, Nav.restore(null, null))
        assertEquals(Screen.HOME, Nav.restore("", null))
        assertEquals(Screen.HOME, Nav.restore("PLANETS", null)) // a screen of an older or newer version
        assertEquals(Screen.HOME, Nav.restore("settings", null))
    }

    @Test fun aSessionPageWithoutItsSessionOpensHome() {
        assertEquals(Screen.HOME, Nav.restore(Screen.SESSION.name, sessionPill = null))
    }

    /** kenai-0.1 S9, T15: the question is a full screen; recreated, it comes back only while its question still waits. */
    @Test fun aQuestionScreenComesBackOnlyWhileItsQuestionWaits() {
        assertEquals(Screen.QUESTION, Nav.restore(Screen.QUESTION.name, sessionPill = null, questionPending = true))
        assertEquals("answered or gone meanwhile", Screen.HOME, Nav.restore(Screen.QUESTION.name, sessionPill = null, questionPending = false))
        assertEquals(Screen.HOME, Nav.restore(Screen.QUESTION.name, sessionPill = null))
        assertEquals("other screens do not care", Screen.SETTINGS, Nav.restore(Screen.SETTINGS.name, sessionPill = null, questionPending = false))
    }

    /** S5: the back path survives a rotation or a light/dark switch, like the screen it belongs to. */
    @Test fun aRecreatedActivityKeepsTheBackPath() {
        assertEquals(listOf(Tab.HOME, Tab.CHAT), Nav.restoreTrail("HOME,CHAT", Screen.CHAT))
        assertEquals(listOf(Tab.HOME, Tab.CHAT, Tab.AGENTS), Nav.restoreTrail("HOME,CHAT,AGENTS", Screen.AGENTS))
        assertEquals("a child page keeps its tab's trail", listOf(Tab.HOME, Tab.SETTINGS), Nav.restoreTrail("HOME,SETTINGS", Screen.HISTORY))
        assertEquals("a saved trail that never reached this tab is cut back to it", listOf(Tab.HOME), Nav.restoreTrail("HOME,CHAT", Screen.HOME))
        assertEquals(listOf(Tab.HOME, Tab.CHAT), Nav.restoreTrail("PLANETS,HOME,CHAT", Screen.CHAT))
        assertEquals(listOf(Tab.HOME, Tab.CHAT), Nav.restoreTrail("HOME,HOME,CHAT", Screen.CHAT))
    }

    @Test fun aMissingTrailStillEndsOnTheScreenThatWasOpen() {
        for (s in Screen.entries) {
            for (saved in listOf(null, "", "PLANETS")) {
                val trail = Nav.restoreTrail(saved, s)
                assertEquals("$s", Nav.tabOf(s) ?: Tab.HOME, trail.last())
                assertEquals("$s: no repeats", trail.size, trail.distinct().size)
            }
        }
    }

    /**
     * Decision A, made testable (KN-38 T5, the fix for the mutation that survived the whole suite, M2): whether a place draws
     * the owner's FIGURES is a pure rule of [Nav], beside the rules that decide the place itself, so it is exercised here and not
     * by scanning a source file. It says YES for EVERY page of the read half — the iteration is over [FinanzasPage.entries], so a
     * sixth page is covered the day it exists — and NO for the connect page, which draws the fixed address and the state of the
     * credentials and never a figure (widening it is the human's decision, not this flag's), and NO for no place at all.
     */
    @Test fun everyFinanzasPageDrawsFiguresAndTheConnectPageDoesNot() {
        val march = FinanzasMonth.parse("2026-03")!!
        assertTrue("the five pages of the read half are here", FinanzasPage.entries.size >= 5)
        for (page in FinanzasPage.entries) {
            assertTrue("$page, with the month a page may carry", Nav.finanzasFigures(FinanzasPlace.Page(page, march)))
            assertTrue("$page, with no month", Nav.finanzasFigures(FinanzasPlace.Page(page)))
        }
        assertFalse("the connect page shows the address and the credentials", Nav.finanzasFigures(Nav.openFinanzas()))
        assertFalse("and no place draws nothing", Nav.finanzasFigures(null))
    }

    @Test fun theTrailIsSavedByNameAndComesBackTheSame() {
        val trail = listOf(Tab.HOME, Tab.AGENTS, Tab.CHAT)
        assertEquals(trail, Nav.restoreTrail(Nav.trailOf(trail), Screen.CHAT))
    }
}
