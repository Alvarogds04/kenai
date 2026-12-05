package com.kenai.android

import com.kenai.android.core.IconKind
import com.kenai.android.core.Nav
import com.kenai.android.core.Screen
import com.kenai.android.core.Tab
import com.kenai.android.ui.ScreenSheet
import com.kenai.android.ui.SheetLayer
import com.kenai.android.ui.tabIcon
import com.kenai.android.ui.tabLabel
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * S7: the bottom bar never covers a sheet's buttons. The sheets a screen opens itself (Pairing's "Paste the link",
 * Home's address) are drawn by the activity in the same layer as the approval sheet, after the bar, and the bar hides
 * while any sheet is up. Compose cannot be rendered in a JVM test, so the wiring is read from the sources.
 */
class BottomBarOverSheetsTest {
    private fun src(name: String) = File("src/main/kotlin/com/kenai/android/$name").readText()
    private val main get() = src("MainActivity.kt")

    @Test fun theBarHidesWhileAnySheetIsOpen() {
        for (s in Screen.entries) for (keyboard in listOf(false, true)) {
            assertFalse("$s", SheetLayer.barVisible(s, keyboard, sheetOpen = true))
            assertEquals("$s without a sheet", Nav.barVisible(s, keyboard), SheetLayer.barVisible(s, keyboard, sheetOpen = false))
        }
    }

    @Test fun aScreenSheetShowsOnlyOnTheScreenThatOpenedIt() {
        assertEquals(ScreenSheet.PASTE, SheetLayer.shown(ScreenSheet.PASTE, Screen.HOME, pairing = true))
        assertNull("paired meanwhile: no paste sheet", SheetLayer.shown(ScreenSheet.PASTE, Screen.HOME, pairing = false))
        assertEquals(ScreenSheet.ADDRESS, SheetLayer.shown(ScreenSheet.ADDRESS, Screen.HOME, pairing = false))
        assertNull("unpaired meanwhile: no address sheet", SheetLayer.shown(ScreenSheet.ADDRESS, Screen.HOME, pairing = true))
        for (s in Screen.entries - Screen.HOME) for (p in listOf(false, true)) {
            assertNull("$s", SheetLayer.shown(ScreenSheet.PASTE, s, p))
            assertNull("$s", SheetLayer.shown(ScreenSheet.ADDRESS, s, p))
        }
        assertNull(SheetLayer.shown(null, Screen.HOME, pairing = true))
    }

    @Test fun theScreensNoLongerDrawTheirOwnSheets() {
        val pairing = src("ui/PairingScreen.kt").substringAfter("fun PairingScreen(").substringBefore("fun PasteSheet(")
        assertFalse("the pairing screen only asks for the paste sheet", pairing.contains("PasteSheet("))
        val home = main.substringAfter("private fun Home(")
        assertFalse("Home only asks for the address sheet", home.contains("AddressSheet("))
    }

    @Test fun theActivityDrawsEverySheetAfterTheBar() {
        val bar = main.indexOf("BottomBar(")
        assertTrue(bar > 0)
        for (sheet in listOf("ApprovalSheet(", "DiffSheet(", "PasteSheet(", "AddressSheet(")) {
            assertTrue("$sheet is drawn after the bar", main.indexOf(sheet, bar) > bar)
        }
        // kenai-0.1 S9, T15: the question left the sheet layer; it is a full screen (Screen.QUESTION) and no longer hides the bar by itself.
        assertFalse(main.contains("QuestionSheet("))
        assertFalse(main.contains("questionPill != null ||"))
    }

    /**
     * The bar's visibility is the sheet layer's rule. KN-38 T5/C3b2b adds the place below Ajustes to it and nothing else: the
     * place is AND-ed on top, so an open sheet still hides the bar, and the activity no longer calls the two-argument
     * `Nav.barVisible`, which knows nothing of any sheet. The place's own rule is tested in `NavigationTest`.
     */
    @Test fun theBarFollowsTheSheetRule() {
        assertTrue(main.contains("SheetLayer.barVisible("))
        assertTrue("the place is AND-ed on top of the sheet rule", main.contains("Nav.barVisible(screen, keyboardOpen, finanzasPlaceNow)"))
        assertFalse("the bar no longer ignores the sheets", main.contains("Nav.barVisible(screen, keyboardOpen)"))
        assertFalse("and the old flag no longer hides it on its own", main.contains("&& !finanzasShown"))
    }

    @Test fun theSheetReachesTheBottomEdgeAndKeepsItsButtonsAboveTheNavigationBar() {
        // The window runs from the host to the next function, so it holds the host's own body and nothing else.
        val host = src("ui/Sheets.kt").substringAfter("fun BottomSheetHost(").substringBefore("/**\n * A request for permission")
        assertTrue(host.contains("windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))"))
        assertFalse("the window closes with the host: the approval sheet's body is outside it", host.contains("R.string.approval_caution"))
        // The sheet layer sits outside the inset-padded box of the screens, so nothing light shows under a dark sheet.
        val sheetLayer = main.substringAfter("// The sheet layer")
        assertTrue(sheetLayer.contains("ApprovalSheet(") && sheetLayer.contains("PasteSheet(") && sheetLayer.contains("AddressSheet("))
        assertFalse(sheetLayer.substringBefore("PairConfirm(").contains("windowInsetsPadding("))
    }

    /** kenai-0.1 S9: Inicio carries a count badge (requests and questions) in the sun colour, and TalkBack hears «Inicio, n esperándote». */
    @Test fun homeTabCarriesTheWaitingCount() {
        val bar = src("ui/BottomBar.kt")
        assertTrue(bar.contains("waiting: Int"))
        assertFalse("the old dot is gone", bar.contains("alert: Boolean"))
        assertTrue(bar.contains("KodaRole.SUN") && bar.contains("KodaRole.ON_ROLE"))
        assertTrue(bar.contains("R.string.tab_home_waiting"))
        assertTrue(bar.contains("contentDescription ="))
        assertTrue(main.contains("waiting = HomePanel.waitingCount(model.approvals.size, model.sessions)"))
    }

    /** KN-22 S2: the count is Inicio's alone; nothing about the badge drops a tab. */
    @Test fun theCountIsOnHomeAndOnNoOtherTab() {
        val bar = src("ui/BottomBar.kt")
        assertTrue("the badge is decided per tab", bar.contains("if (tab == Tab.HOME) waiting else 0"))
        assertEquals("no other tab may carry it", 1, Regex("""badge = """).findAll(bar).count())
        assertFalse("a tab is never skipped", bar.contains("filter { tab ->") || bar.contains("drop("))
    }

    /**
     * KN-22 S1/S3: the bar is the same composable on every root, so it takes its four tabs from Nav and no screen can hand
     * it a different list; each tab has its own icon and its own label.
     */
    @Test fun theBarIsTheSameFourTabsEverywhere() {
        val bar = src("ui/BottomBar.kt")
        assertTrue("the bar reads the tabs from Nav", bar.contains("Nav.tabs()"))
        assertFalse("no caller hands it its own list", bar.contains("tabs: List<Tab>"))
        assertTrue("the bar is drawn once, by the activity", main.contains("BottomBar("))
        for (f in listOf("ui/SessionScreen.kt", "ui/QuestionScreen.kt", "ui/DiagnosticsScreen.kt", "ui/ScanScreen.kt", "ui/ChatScreen.kt", "ui/SettingsScreens.kt")) {
            assertFalse("$f must not draw its own bar", src(f).contains("BottomBar("))
        }
        for (t in Tab.entries) {
            assertNotNull("$t has an icon", tabIcon(t))
            assertNotNull("$t has a label", tabLabel(t))
        }
        assertEquals("each tab its own icon", Tab.entries.size, Tab.entries.map { tabIcon(it) }.toSet().size)
        assertEquals("each tab its own label", Tab.entries.size, Tab.entries.map { tabLabel(it) }.toSet().size)
        assertEquals(IconKind.AGENTS, tabIcon(Tab.AGENTS))
    }

    /** T2: four items share one item width, and the rule that keeps the labels on one line knows about four. */
    @Test fun theFourItemsComeFromTheFitRule() {
        val bar = src("ui/BottomBar.kt")
        assertTrue("the bar takes its tab count from Nav", bar.contains("Nav.tabs()"))
        assertTrue("each item keeps its own share", bar.contains("Modifier.weight(1f)"))
        assertTrue(src("core/ChatTab.kt").contains("fun itemWidthDp(screenWidthDp: Int, items: Int)"))
        assertEquals(4, com.kenai.android.core.Nav.tabs().size)
    }
}
