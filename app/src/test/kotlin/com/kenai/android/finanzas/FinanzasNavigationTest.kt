package com.kenai.android.finanzas

import com.kenai.android.core.Nav
import com.kenai.android.core.Screen
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-37 WU2b (S1, S3, S4), R2-002/R3-001/R4-003: Ajustes › Finanzas has no [Screen] of its own, so the activity opens it with a
 * flag. That flag means something ONLY while Ajustes is the selected screen: every other screen ignores it — so it cannot hide
 * the bar, cannot eat Back — and it is cleared when the selected screen stops being Ajustes, so returning to Ajustes never
 * reopens the page by itself.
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
