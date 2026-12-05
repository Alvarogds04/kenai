package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasBack
import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasPlace
import com.kenai.android.core.Nav
import com.kenai.android.core.Screen
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-37 WU2b (S1, S3, S4), R2-002/R3-001/R4-003: Ajustes › Finanzas has no [Screen] of its own, so the activity opens it with a
 * flag. That flag means something ONLY while Ajustes is the selected screen: every other screen ignores it — so it cannot hide
 * the bar, cannot eat Back — and it is cleared when the selected screen stops being Ajustes, so returning to Ajustes never
 * reopens the page by itself.
 *
 * **C3a (KN-38 T5) and C3b, side by side.** The three place-based tests of this class describe the PURE contract the activity will
 * consume: a nullable [com.kenai.android.core.FinanzasPlace] changing month, entering a page and closing, and the rule that it
 * means something only under Ajustes. `theActivityGatesTheFlagOnThatOneRuleAndOnNothingElse` is different: it reads
 * MainActivity's SOURCE and still describes the Boolean `finanzasOpen` wiring of KN-37. **That test stays for C3b to rewrite**,
 * together with the activity itself — so it is deliberately left untouched here and no assertion of it was deleted or weakened:
 * C3a changes no `src/main` file that the activity reads, so every one of them still holds.
 */
class FinanzasNavigationTest {
    @Test fun theOpenPageCountsOnlyWhileAjustesIsTheSelectedScreen() {
        for (screen in Screen.entries) {
            assertFalse("$screen with the flag down", Nav.pageBelow(screen, open = false))
            assertTrue("$screen with the flag up", Nav.pageBelow(screen, open = true) == (screen == Screen.SETTINGS))
        }
        assertTrue("the page hides the bar like any page below a tab", Nav.pageBelow(Screen.SETTINGS, open = true))
        assertFalse("and nothing else does", Nav.pageBelow(Screen.HOME, open = true))
    }

    /**
     * KN-38 T5/C3a, F-8/F-12: the place is entered from the connect page and NEVER on a month page without a month — a
     * `/movimientos` or `/dashboard` page with no month would ask finanzas about nothing. The month is kept only where the
     * page chooses one (S11, Q10): `/plan` is asked without it (L5), and `/meses`/`/categorias` never carry one.
     */
    @Test fun aMonthPageIsNeverEnteredWithoutItsMonth() {
        val march = FinanzasMonth.parse("2026-03")!!
        assertEquals(FinanzasPlace.Connect, Nav.openFinanzas())
        assertEquals(FinanzasPlace.Page(FinanzasPage.MOVIMIENTOS, march), Nav.finanzasPage(FinanzasPage.MOVIMIENTOS, march))
        assertEquals(FinanzasPlace.Page(FinanzasPage.DASHBOARD, march), Nav.finanzasPage(FinanzasPage.DASHBOARD, march))
        assertNull("no month, no movements page", Nav.finanzasPage(FinanzasPage.MOVIMIENTOS))
        assertNull("no month, no dashboard page", Nav.finanzasPage(FinanzasPage.DASHBOARD, null))
        assertEquals("a month on a page that does not choose one is dropped", FinanzasPlace.Page(FinanzasPage.CATEGORIAS), Nav.finanzasPage(FinanzasPage.CATEGORIAS, march))
        assertEquals("L5: /plan is asked without a month", FinanzasPlace.Page(FinanzasPage.PLAN), Nav.finanzasPage(FinanzasPage.PLAN, march))
        assertEquals(FinanzasPlace.Page(FinanzasPage.MESES), Nav.finanzasPage(FinanzasPage.MESES, march))
    }

    /**
     * Back from a page goes up one level, to the connect page, and from the connect page it CLOSES the place: Ajustes stays on
     * screen and the app is never left from there. With no place open, Back is the screen's own business — the only path of
     * these three that can leave the app.
     */
    @Test fun backFromAPageGoesToTheConnectPageAndFromItClosesWithoutLeavingTheApp() {
        val march = FinanzasMonth.parse("2026-03")!!
        for (page in FinanzasPage.entries) {
            val place = FinanzasPlace.Page(page, if (page.choosesTheMonth) march else null)
            assertEquals("$page goes up to the connect page", FinanzasBack.Stays(FinanzasPlace.Connect), Nav.finanzasBack(place))
        }
        assertEquals("the connect page closes and Ajustes stays", FinanzasBack.Stays(null), Nav.finanzasBack(FinanzasPlace.Connect))
        assertEquals("no place: Back belongs to the screen", FinanzasBack.NotAPlace, Nav.finanzasBack(null))
    }

    /**
     * Changing the month stays on the same page and leaves no month behind it: Back from a month page goes to the connect page,
     * never back through the months the owner walked.
     */
    @Test fun changingTheMonthStaysOnTheSamePageAndBackNeverWalksTheMonths() {
        val march = FinanzasMonth.parse("2026-03")!!
        val april = FinanzasMonth.parse("2026-04")!!
        val page = Nav.finanzasPage(FinanzasPage.MOVIMIENTOS, march)
        val changed = Nav.finanzasMonth(page, april)
        assertEquals(FinanzasPlace.Page(FinanzasPage.MOVIMIENTOS, april), changed)
        assertEquals("the month walked to is not part of the path back", FinanzasBack.Stays(FinanzasPlace.Connect), Nav.finanzasBack(changed))
        assertEquals("a page without a month keeps none", FinanzasPlace.Page(FinanzasPage.CATEGORIAS), Nav.finanzasMonth(FinanzasPlace.Page(FinanzasPage.CATEGORIAS), april))
        assertEquals("the connect page has no month to change", FinanzasPlace.Connect, Nav.finanzasMonth(FinanzasPlace.Connect, april))
        assertNull("and nothing stays nothing", Nav.finanzasMonth(null, april))
    }

    @Test fun theActivityGatesTheFlagOnThatOneRuleAndOnNothingElse() {
        val main = File("src/main/kotlin/com/kenai/android/MainActivity.kt").readText()
        assertTrue("the flag is read only through the rule", main.contains("val finanzasShown = Nav.pageBelow(screen, finanzasOpen)"))
        assertTrue("the flag is cleared when Ajustes stops being the screen", main.contains("LaunchedEffect(screen, finanzasShown) { if (!finanzasShown) finanzasOpen = false }"))
        assertTrue("the bar is hidden while the page is open", main.contains("sheetOpen = anySheet) && !finanzasShown"))
        assertTrue("Back closes the page instead of leaving", main.contains("val back = if (finanzasShown) null else Nav.back(screen, trail)"))
        assertTrue("and its handler is enabled for the open page alone", main.contains("BackHandler(enabled = finanzasShown) { finanzasOpen = false }"))
        assertTrue("the page is drawn under Ajustes only", main.contains("Screen.SETTINGS -> if (finanzasShown) {"))
        // A second, ungated reader of the flag is the defect again: none of the old ones may come back.
        for (ungated in listOf("BackHandler(enabled = finanzasOpen)", "if (finanzasOpen) null else", "Screen.SETTINGS -> if (finanzasOpen)")) {
            assertFalse("$ungated reads the flag without the rule", main.contains(ungated))
        }
    }
}
