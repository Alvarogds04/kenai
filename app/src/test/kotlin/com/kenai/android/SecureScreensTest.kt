package com.kenai.android

import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasPlace
import com.kenai.android.core.Nav
import com.kenai.android.core.Screen
import com.kenai.android.core.SecureScreens
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecureScreensTest {
    private fun needed(
        screen: Screen, pairing: Boolean = false, approval: Boolean = false, confirm: Boolean = false,
        pending: Boolean = false, figures: Boolean = false, abitobots: Boolean = false,
    ) = SecureScreens.needed(
        screen, pairing, approval, confirm, approvalPending = pending, finanzasFigures = figures, abitobotsApproval = abitobots,
    )

    @Test fun pairingChatApprovalAndQuestionAreHidden() {
        assertTrue("pairing screen", needed(Screen.HOME, pairing = true))
        assertTrue("scanning the code", needed(Screen.SCAN))
        assertTrue("chat", needed(Screen.CHAT))
        assertTrue("approval over Home", needed(Screen.HOME, approval = true))
        assertTrue("approval over Settings", needed(Screen.SETTINGS, approval = true))
        assertTrue("the question screen (kenai-0.1 S9, T15)", needed(Screen.QUESTION))
        assertTrue("pair confirmation", needed(Screen.HOME, confirm = true))
    }

    /** kenai-0.1 S9, L21 «a»: the exact command is on Home while a request waits, so Home hides like the sheet. */
    @Test fun homeIsHiddenWhileARequestIsPending() {
        assertTrue(needed(Screen.HOME, pending = true))
        for (s in listOf(Screen.SETTINGS, Screen.HISTORY, Screen.GALLERY, Screen.SESSION, Screen.DIAGNOSTICS, Screen.LICENCES)) {
            assertFalse("$s draws no command", needed(s, pending = true))
            assertTrue("$s with the sheet over it", needed(s, approval = true, pending = true))
        }
    }

    /**
     * KN-24 S5: the detail of a decision shows the request text the phone kept, so it hides like every screen that shows a
     * request for permission. The list draws sentences and no command, so it stays visible, exactly as it was.
     */
    @Test fun theHistoryDetailIsHiddenBecauseItShowsTheRequest() {
        assertTrue("the detail draws the request", needed(Screen.HISTORY_DETAIL))
        assertFalse("the list draws sentences, never the command", needed(Screen.HISTORY))
    }

    @Test fun otherScreensAreNotHidden() {
        for (s in listOf(Screen.HOME, Screen.SETTINGS, Screen.HISTORY, Screen.GALLERY, Screen.SESSION)) {
            assertFalse("$s", needed(s))
        }
    }

    /**
     * KN-38 T5/C3a: the five finanzas pages that draw FIGURES hide from screenshots, screen recording and the recents card
     * like every other screen on which the owner's money is visible. The connect page KN-37 added is NOT extended here: whether
     * the key fields hide is the human's decision, and this unit leaves that page exactly as KN-37 left it.
     */
    @Test fun theFinanzasPagesWithFiguresHideAndTheConnectPageDoesNot() {
        assertFalse("Ajustes, with no finanzas page open", needed(Screen.SETTINGS))
        assertFalse("the connect page is KN-37's, unchanged", needed(Screen.SETTINGS, figures = false))
        for (s in listOf(Screen.SETTINGS, Screen.HOME, Screen.HISTORY, Screen.GALLERY, Screen.DIAGNOSTICS, Screen.LICENCES)) {
            assertTrue("$s shows a figure: it hides wherever it is drawn", needed(s, figures = true))
        }
        assertTrue("and the sheets and the pairing screens keep hiding too", needed(Screen.HOME, pairing = true, figures = true))
    }

    /**
     * The pair (place -> [Nav.finanzasFigures] -> [SecureScreens.needed]) is tested by BEHAVIOUR and not by scanning text — the
     * fix for the mutation that survived the whole suite (M2: the flag made always false): for each page of the read half the
     * pure rule says the place draws figures and the decision then hides EVERY screen the place can be drawn on; for the connect
     * page and for no place at all the rule says no and the decision is exactly what it was without a place, which is why the
     * connect page stays as KN-37 left it (widening it to hide its key fields is the human's decision, option D of the Log).
     */
    @Test fun theFiguresRuleReachesTheDecisionForEveryPlaceAndScreen() {
        val march = FinanzasMonth.parse("2026-03")!!
        for (page in FinanzasPage.entries) {
            for (place in listOf(FinanzasPlace.Page(page, march), FinanzasPlace.Page(page))) {
                val figures = Nav.finanzasFigures(place)
                assertTrue("$place draws the owner's figures", figures)
                for (s in Screen.entries) assertTrue("$s / $place", needed(s, figures = figures))
            }
        }
        for (place in listOf<FinanzasPlace?>(Nav.openFinanzas(), null)) {
            val figures = Nav.finanzasFigures(place)
            assertFalse("$place draws no figure", figures)
            for (s in Screen.entries) {
                assertEquals("$s / $place: the decision is what it was with no place", needed(s), needed(s, figures = figures))
            }
            assertFalse("Ajustes, where the place is drawn, stays visible", needed(Screen.SETTINGS, figures = figures))
        }
    }

    /**
     * KN-43 T4a (S3/C3): the Abitobot approval sheet decides a permission grant on the owner's computer, so it hides from
     * screenshots, screen recording and the recents card — and it hides the page UNDER it while the card is open, whatever that
     * page is, exactly as every other sheet of the app already does. Closed, it adds nothing to any screen.
     */
    @Test fun theAbitobotApprovalSheetHidesItselfAndThePageUnderIt() {
        for (s in Screen.entries) assertTrue("$s under the family's sheet", needed(s, abitobots = true))
        for (s in Screen.entries) {
            assertEquals("$s with no card open: the decision is what it was", needed(s), needed(s, abitobots = false))
        }
    }

    @Test fun theActivityAppliesAndClearsTheFlagFromThatDecision() {
        val src = File("src/main/kotlin/com/kenai/android/MainActivity.kt").readText()
        assertTrue(src.contains("SecureScreens.needed("))
        assertTrue(src.contains("window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)"))
        assertTrue("cleared when the screen is no longer sensitive", src.contains("window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)"))
        // The decision sees every sheet that exists: a new sheet must be added to it.
        for (sheet in listOf("ApprovalSheet(", "PairConfirm(")) assertTrue(sheet, src.contains(sheet))
        assertFalse("the question is a screen now, not a sheet", src.contains("questionSheetShown"))
        assertTrue("Home's hero is part of the decision", src.contains("approvalPending = model.approvals.isNotEmpty()"))
        // KN-38 T5/C3b2b, and M2's fix: a finanzas page of figures reaches the decision, from the gated place, through the pure
        // rule that says which place draws a figure — never from an inline test of the place's type, which this suite could not
        // observe — and from nowhere else.
        assertTrue("the page's figures reach the decision", src.contains("finanzasFigures = finanzasFigures,"))
        assertTrue("and the pure rule is what raises them", src.contains("val finanzasFigures = Nav.finanzasFigures(finanzasPlaceNow)"))
        assertFalse("never an inline test of the place's type, which no behaviour test could see", src.contains("finanzasPlaceNow is FinanzasPlace.Page"))
        assertFalse("and never the raw field", src.contains("finanzasFigures = finanzasPlace is"))
    }
}
