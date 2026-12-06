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
 * KN-37 WU2b (S1, S3, S4), R2-002/R3-001/R4-003, and KN-38 T5/C3b2b: Ajustes › Finanzas has no [Screen] of its own, so the
 * activity keeps it as a PLACE below Ajustes — a nullable [FinanzasPlace], the connect page or one of the pages — and reads it
 * only through [Nav.placeBelow]. That one rule is what makes the place mean something ONLY while Ajustes is the selected
 * screen: every other screen ignores it, so it cannot hide the bar, cannot eat Back and cannot reopen a page, and the activity
 * clears it as soon as Ajustes stops being the screen.
 *
 * Three kinds of test, side by side: the PURE contract the activity consumes (the place, its month, its Back and its bar), a
 * pure test that the place is a figure page or nothing exactly when the secure flag must be raised, and the SOURCE of
 * `MainActivity.kt`, which is the only way here to prove the activity really reads the place through that rule and passes it
 * to the bar, to Back, to the host that draws a page and to [com.kenai.android.core.SecureScreens]. No Compose UI test
 * infrastructure exists in this project and none is added: a source scan is what the previous Boolean wiring was held to, and
 * every assertion of it was replaced by one of at least the same force, never deleted.
 */
class FinanzasNavigationTest {
    private val march = FinanzasMonth.parse("2026-03")!!
    private val places: List<FinanzasPlace> = listOf(
        Nav.openFinanzas(),
        FinanzasPlace.Page(FinanzasPage.MOVIMIENTOS, march),
        FinanzasPlace.Page(FinanzasPage.MESES),
        FinanzasPlace.Page(FinanzasPage.CATEGORIAS),
        FinanzasPlace.Page(FinanzasPage.PLAN),
        FinanzasPlace.Page(FinanzasPage.DASHBOARD, march),
    )

    /**
     * The place counts only under Ajustes, and that is all it needs: no new [Screen], no bar tab, no `Nav.back` arm. The
     * same rule the Boolean it replaced had, carried by the value the pages need — a place left by leaving Ajustes is nothing,
     * so it can neither hide the bar nor eat Back nor reopen by itself.
     */
    @Test fun thePlaceCountsOnlyWhileAjustesIsTheSelectedScreen() {
        for (screen in Screen.entries) {
            assertNull("$screen with no place", Nav.placeBelow(screen, null))
            for (place in places) {
                assertEquals("$screen / $place", if (screen == Screen.SETTINGS) place else null, Nav.placeBelow(screen, place))
            }
        }
    }

    /**
     * KN-38 T5/C3a, F-8/F-12: the place is entered from the connect page and NEVER on a month page without a month — a
     * `/movimientos` or `/dashboard` page with no month would ask finanzas about nothing. The month is kept only where the
     * page chooses one (S11, Q10): `/plan` is asked without it (L5), and `/meses`/`/categorias` never carry one.
     */
    @Test fun aMonthPageIsNeverEnteredWithoutItsMonth() {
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
        val april = FinanzasMonth.parse("2026-04")!!
        val page = Nav.finanzasPage(FinanzasPage.MOVIMIENTOS, march)
        val changed = Nav.finanzasMonth(page, april)
        assertEquals(FinanzasPlace.Page(FinanzasPage.MOVIMIENTOS, april), changed)
        assertEquals("the month walked to is not part of the path back", FinanzasBack.Stays(FinanzasPlace.Connect), Nav.finanzasBack(changed))
        assertEquals("a page without a month keeps none", FinanzasPlace.Page(FinanzasPage.CATEGORIAS), Nav.finanzasMonth(FinanzasPlace.Page(FinanzasPage.CATEGORIAS), april))
        assertEquals("the connect page has no month to change", FinanzasPlace.Connect, Nav.finanzasMonth(FinanzasPlace.Connect, april))
        assertNull("and nothing stays nothing", Nav.finanzasMonth(null, april))
    }

    /**
     * C3b2b, decision A: FLAG_SECURE covers every page that draws figures and NOT the connect page, which KN-37 left as it is.
     * The flag is raised for a PAGE place and for nothing else — not for the connect page, not for no place, and not for a
     * place left behind by leaving Ajustes, which [Nav.placeBelow] turns into nothing everywhere but Ajustes.
     */
    @Test fun aFiguresPageIsAPagePlaceAndNothingElse() {
        for (screen in Screen.entries) {
            assertFalse("$screen, no place", Nav.placeBelow(screen, null) is FinanzasPlace.Page)
            for (place in places) {
                val shown = Nav.placeBelow(screen, place)
                assertEquals(
                    "$screen / $place: a page of figures is a page place shown under Ajustes",
                    screen == Screen.SETTINGS && place is FinanzasPlace.Page,
                    shown is FinanzasPlace.Page,
                )
            }
        }
    }

    /**
     * The activity's own wiring, read in its source because nothing here can compose it: the place is a plain field of the
     * activity — read through the one rule, cleared when Ajustes stops being the screen, and never written down — and the bar,
     * Back, the host and the secure flag all take it from that single gated value. Every one of the assertions the Boolean
     * wiring was held to is here against the place, and the Boolean's own spellings are gone for good.
     */
    @Test fun theActivityReadsThePlaceThroughThatOneRuleAndKeepsItNowhere() {
        assertTrue("the place is the activity's own field", flat().contains("private var finanzasPlace by mutableStateOf<FinanzasPlace?>(null)"))
        assertTrue("and it is read only through the rule", flat().contains("val finanzasPlaceNow = Nav.placeBelow(screen, finanzasPlace)"))
        assertTrue(
            "the place is cleared the moment Ajustes stops being the screen",
            flat().contains("LaunchedEffect(screen, finanzasPlaceNow) { if (finanzasPlaceNow == null) finanzasPlace = null }"),
        )
        assertFalse("the place is never saved with the activity", savedState().contains("finanzas"))
        assertFalse("nor remembered across a recreation", flat().contains("finanzasPlace by rememberSaveable"))
        assertFalse("nor written under a key of its own", flat().contains("KEY_FINANZAS"))
        // The Boolean it replaced is gone: not the field, not the rule, not one spelling of the old wiring.
        for (gone in listOf("finanzasOpen", "Nav.pageBelow(")) assertFalse("$gone is gone: no deprecated leftover", flat().contains(gone))
    }

    @Test fun theActivityHidesTheBarFromThatPlaceAndGivesItBackWhenItCloses() {
        assertTrue(
            "the bar is hidden by the place's own rule, on top of the sheet layer",
            flat().contains(
                "SheetLayer.barVisible(screen, keyboardOpen, sheetOpen = anySheet) && " +
                    "Nav.barVisible(screen, keyboardOpen, finanzasPlaceNow)",
            ),
        )
    }

    /** Back goes one level up through the rule — never a hand-written parent — and from the connect page it closes. */
    @Test fun theActivitySendsBackOneLevelUpAndNeverLeavesTheAppFromAPlace() {
        assertTrue("system Back asks the rule", flat().contains("val placeBack = Nav.finanzasBack(finanzasPlaceNow)"))
        assertTrue(
            "a page or the connect page keep the screen, so Nav.back is unreachable",
            flat().contains("val back = if (placeBack == FinanzasBack.NotAPlace) Nav.back(screen, trail) else null"),
        )
        assertTrue("and its handler is enabled for an open place alone", flat().contains("BackHandler(enabled = placeBack is FinanzasBack.Stays) { finanzasUp(finanzasPlaceNow) }"))
        assertTrue("the one level up is the rule's answer, never an invented parent", flat().contains("finanzasPlace = (Nav.finanzasBack(place) as? FinanzasBack.Stays)?.place"))
        // The on-screen arrow of a page and system Back land on the same place, which for a page is the connect page.
        for (page in listOf(FinanzasPage.MOVIMIENTOS, FinanzasPage.MESES, FinanzasPage.CATEGORIAS)) {
            val place = FinanzasPlace.Page(page, if (page.choosesTheMonth) march else null)
            assertEquals("$page: Back lands on the connect page", FinanzasPlace.Connect, (Nav.finanzasBack(place) as? FinanzasBack.Stays)?.place)
        }
    }

    /**
     * The activity reaches the host of a PAGE place, hands it what its page needs, and reports a month the list host moved to
     * back through the rule. The connect page is drawn for [FinanzasPlace.Connect]; the three list pages go to
     * [com.kenai.android.ui.FinanzasListPageHost] with the page and the month the place carries; the PLAN page goes to its own
     * host (C4a) with NO month, because `/plan` is asked without one (L5); the DASHBOARD page goes to its own host (C4b) WITH
     * the month the place carries, because `/dashboard` is always asked about a month (S11). After C4b every page of
     * [FinanzasPage] has a host behind its place, and the list host still draws none of the two pages that are not its own.
     */
    @Test fun theActivityDrawsTheConnectPageForConnectAndTheHostForAPage() {
        assertTrue("one branch, on the gated place", flat().contains("Screen.SETTINGS -> when (val place = finanzasPlaceNow)"))
        assertTrue(
            "the connect page is KN-37's, and now reports the page it opens",
            flat().contains("FinanzasPlace.Connect -> FinanzasScreen(model, onBack = { finanzasUp(place) }, onOpenPage = ::openFinanzasPage)"),
        )
        assertTrue(
            "a page place is one place arm, and it knows which page it is holding",
            flat().contains("is FinanzasPlace.Page -> when (place.page)"),
        )
        assertTrue(
            "the list host still gets its own page and month",
            flat().contains("else -> FinanzasListPageHost( model, place.page, place.month,"),
        )
        assertTrue(
            "the month the host moved to goes back through the rule",
            flat().contains("onChooseMonth = { month -> finanzasPlace = Nav.finanzasMonth(place, month) }"),
        )
        assertEquals(
            "the three hosts' arrows and the connect page's all go up the same way, never straight out of the place",
            4,
            flat().split("onBack = { finanzasUp(place) }").size - 1,
        )
        // C4a: the PLAN page is wired exactly as the three list pages are — a place, an arm and a host — and carried with no
        // month, because `/plan` is asked without one (L5).
        assertTrue(
            "the plan page has its own arm and its own host, and no month travels with it",
            flat().contains("FinanzasPage.PLAN -> FinanzasPlanPageHost(model, onBack = { finanzasUp(place) })"),
        )
        assertFalse("the plan host is never handed a month", flat().contains("FinanzasPlanPageHost(model, place.month"))
        // C4b, the LAST page of T5: the dashboard is wired exactly as movimientos is — an arm of the same when, a host of its
        // own, the month the place carries and the move reported through the rule — so no page of the read half is left out.
        assertTrue(
            "the dashboard page has its own arm and its own host, with the month the place carries",
            flat().contains("FinanzasPage.DASHBOARD -> FinanzasDashboardPageHost( model, place.month,"),
        )
        assertTrue("the dashboard's entry is on the connect page, with the catalogue's own word", screen().contains("finanzas_page_dashboard"))
        assertTrue("and it reports the dashboard's page up", screen().contains("FinanzasPage.DASHBOARD"))
        // Every page of FinanzasPage is behind a host once its place is drawn: nothing in the read half is unwired now.
        for (page in FinanzasPage.entries) {
            val wired = when (page) {
                FinanzasPage.PLAN -> flat().contains("FinanzasPage.PLAN -> FinanzasPlanPageHost(")
                FinanzasPage.DASHBOARD -> flat().contains("FinanzasPage.DASHBOARD -> FinanzasDashboardPageHost(")
                else -> flat().contains("else -> FinanzasListPageHost(")
            }
            assertTrue("$page has a host behind its place", wired)
        }
    }

    /**
     * Decision A in the activity, and the fix for the mutation that survived the whole suite (M2: the flag made always false).
     * The flag is no longer an inline test the suite could never see: it is [Nav.finanzasFigures]'s answer — the pure rule whose
     * every page, the connect page and `null` are exercised by BEHAVIOUR in NavigationTest and SecureScreensTest — so breaking the
     * rule now breaks a behaviour test, and breaking this wiring breaks this scan. Every appearance of `finanzasFigures =` is
     * read, so a hand-written expression cannot feed the decision beside the rule's answer.
     */
    @Test fun theActivityHidesTheFiguresExactlyOnAPage() {
        val main = flat()
        assertTrue(
            "a page of figures is exactly what the pure rule says it is",
            main.contains("val finanzasFigures = Nav.finanzasFigures(finanzasPlaceNow)"),
        )
        assertTrue("and the secure decision receives it", main.contains("finanzasFigures = finanzasFigures,"))
        assertEquals(
            "the flag is the rule's answer fed to the one decision, and nothing else feeds it",
            listOf("Nav.finanzasFigures(finanzasPlaceNow)", "finanzasFigures,"),
            Regex("""finanzasFigures = (\S+)""").findAll(main).map { it.groupValues[1] }.toList(),
        )
        assertFalse("never from the raw field, which a foreign screen does not clear in time", main.contains("finanzasFigures = finanzasPlace is"))
        assertFalse("the connect page is not covered", main.contains("finanzasFigures = finanzasPlaceNow != null"))
        assertFalse("nor by an inline test of the place's type, which no behaviour test could observe", main.contains("finanzasPlaceNow is FinanzasPlace.Page"))
        assertFalse("and never a constant", main.contains("finanzasFigures = false") || main.contains("finanzasFigures = true"))
    }

    /**
     * C3b2b, option 1 (the orchestrator's product decision of 4 Dec, in the Log): the movimientos page opens on the PHONE'S
     * CALENDAR MONTH at the tap. The two numbers a calendar gives become a [FinanzasMonth] through the same
     * [FinanzasMonth.parse] every read call already goes through, so nothing can reach `/movimientos` with a month the parser
     * would refuse: zero-padded, one to twelve, four digits of year and no arithmetic of its own. The clock read itself never
     * happens here — this is a pure function of the two numbers, which is why the new year needs no case.
     */
    @Test fun theCalendarMonthBecomesAMonthThroughTheSameParser() {
        assertEquals(FinanzasMonth.parse("2026-03"), Nav.finanzasMonthOf(2026, 3))
        assertEquals("March is padded, not «2026-3»", "2026-03", Nav.finanzasMonthOf(2026, 3).toString())
        assertEquals("January is padded too", FinanzasMonth.parse("2026-01"), Nav.finanzasMonthOf(2026, 1))
        assertEquals("December has no month after it", FinanzasMonth.parse("2026-12"), Nav.finanzasMonthOf(2026, 12))
        for (month in 1..12) {
            assertEquals("2026, month $month", FinanzasMonth.parse("2026-" + month.toString().padStart(2, '0')), Nav.finanzasMonthOf(2026, month))
        }
        // The new year: January 2027 is January 2027 and December 2025 is December 2025 — the calendar's own numbers, no rollover here.
        assertEquals(FinanzasMonth.parse("2027-01"), Nav.finanzasMonthOf(2027, 1))
        assertEquals(FinanzasMonth.parse("2025-12"), Nav.finanzasMonthOf(2025, 12))
        assertEquals("a year under a thousand keeps its four digits", FinanzasMonth.parse("0999-11"), Nav.finanzasMonthOf(999, 11))
        assertNull("no month zero", Nav.finanzasMonthOf(2026, 0))
        assertNull("no month thirteen", Nav.finanzasMonthOf(2026, 13))
        assertNull("and no year zero", Nav.finanzasMonthOf(0, 1))
        // What the activity does with it: the movements entry carries it, and the page can be entered with it.
        val month = Nav.finanzasMonthOf(2026, 3)!!
        assertEquals(FinanzasPlace.Page(FinanzasPage.MOVIMIENTOS, month), Nav.finanzasPage(FinanzasPage.MOVIMIENTOS, month))
    }

    /**
     * C3b2b, C4a and C4b, the entries: once there is a connection, the connect page offers ONE entry per page the build can
     * draw — the three list pages, the plan and the dashboard, each with the catalogue's existing word and no word typed here
     * (L6) — and it offers them only then: with no connection there is no page to read and the block is not drawn at all. That
     * is now every page of [FinanzasPage], so no tap leads to a page this build cannot draw and none of them is left unreached.
     */
    @Test fun theConnectPageOffersOneEntryPerPageAndOnlyOnceConnected() {
        val connect = screen()
        val guard = connect.indexOf("if (state.status == FinanzasStatus.CONNECTED) item {")
        assertTrue("the entries hang off the connection being there", guard > 0)
        val before = connect.substring(0, guard)
        val after = connect.substring(guard)
        for ((page, key) in listOf(
            FinanzasPage.MOVIMIENTOS to "finanzas_page_movimientos",
            FinanzasPage.MESES to "finanzas_page_meses",
            FinanzasPage.CATEGORIAS to "finanzas_page_categorias",
            // C4a: the plan is a page of the read half too, and its entry is the very same kind of row.
            FinanzasPage.PLAN to "finanzas_page_plan",
            // C4b: and so is the dashboard, the last page of the read half.
            FinanzasPage.DASHBOARD to "finanzas_page_dashboard",
        )) {
            assertEquals("$key names one entry and one only", 1, after.split(key).size - 1)
            assertFalse("$key is never drawn without a connection", before.contains(key))
            assertEquals("$page is offered once", 1, after.split("FinanzasPage.$page").size - 1)
        }
        assertTrue("the page the owner tapped is reported up", after.contains("onOpenPage("))
        // C4b closes the read half: every page has its row, so an entry added to FinanzasPage later cannot stay unreachable.
        assertEquals(
            "one entry per page of the read half, and no page missing",
            FinanzasPage.entries.size,
            FinanzasPage.entries.count { after.contains("FinanzasPage.$it") },
        )
    }

    /**
     * The clock, and where it is allowed to be read: at the TAP on the connect page, inside the activity, with `java.time`
     * (`minSdk` is 30, so no desugaring is needed) in the phone's own zone. No page, no host, no presenter, no read model and
     * not the pure rule in [Nav] ever asks what day it is, and the month is not kept in a field: that is what keeps «this
     * month» from being a cached answer that goes stale (S8, Q8).
     */
    @Test fun theClockIsReadOnlyInTheActivityAtTheTap() {
        val main = flat()
        assertTrue("the connect page reports the page up to the activity", main.contains("FinanzasScreen(model, onBack = { finanzasUp(place) }, onOpenPage = ::openFinanzasPage)"))
        assertTrue("the tap reads the phone's own calendar, there and nowhere else", main.contains("private fun openFinanzasPage(page: FinanzasPage)"))
        assertTrue("with java.time, which this minSdk has", main.contains("val today = LocalDate.now()"))
        assertTrue("the month is the pure rule's answer, never a hand-built string", main.contains("Nav.finanzasMonthOf(today.year, today.monthValue)"))
        for (quiet in listOf(
            "ui/FinanzasScreen.kt", "ui/FinanzasPagesHost.kt", "ui/FinanzasListScreen.kt",
            "ui/FinanzasPlanPageHost.kt", "ui/FinanzasPlanScreen.kt",
            "ui/FinanzasDashboardPageHost.kt", "ui/FinanzasDashboardScreen.kt",
            "core/FinanzasReadModel.kt", "core/FinanzasPageRows.kt", "core/FinanzasFormat.kt", "core/Navigation.kt",
        )) {
            val src = src(quiet)
            for (clock in listOf("now(", "currentTimeMillis", "Calendar.getInstance", "elapsedRealtime")) {
                assertFalse("$quiet reads the clock ($clock)", src.contains(clock))
            }
        }
    }

    /**
     * R3-001, the acceptance bar: the chain from a tap on the connect page to the read, link by link in the sources, because no
     * Compose UI test exists here. An entry reports its [FinanzasPage] up; the activity turns it into a place through the one
     * rule, with the calendar's month for the page that chooses one; the Settings branch draws the host with that place's page
     * and month; and the host is the one that opens the read model once per entry.
     */
    @Test fun anEntryOnTheConnectPageReachesTheListHost() {
        val main = flat()
        val connect = screen()
        assertTrue("1. an entry reports its page", connect.substringAfter("if (state.status == FinanzasStatus.CONNECTED) item {").contains("onOpenPage("))
        assertTrue("2. the activity answers the callback", main.contains("onOpenPage = ::openFinanzasPage"))
        assertTrue("3. the tap becomes a place through the rule", main.contains("Nav.finanzasPage(page, month)"))
        assertTrue("4. and the place is what the screen shows", main.contains("if (place != null) finanzasPlace = place"))
        assertTrue("5. the Settings branch draws the list host with that page", main.contains("else -> FinanzasListPageHost( model, place.page, place.month,"))
        assertTrue("6. the host enters the read model once", src("ui/FinanzasPagesHost.kt").contains("val readModel = remember(page) { model.newFinanzasReadModel(page) { next -> drawn.value = next } }"))
    }

    /**
     * C4a, the same acceptance bar for the PLAN page, link by link and for the same reason: no Compose UI test exists here.
     * An entry on the connect page reports [FinanzasPage.PLAN] up; the activity answers the callback, turns the page into a
     * place through the one rule — with NO month, because the plan does not choose one (L5) — and keeps it; the Settings
     * branch draws the PLAN host for a PLAN page place; and that host is the one that enters its read model once.
     */
    @Test fun anEntryOnTheConnectPageReachesThePlanHost() {
        val main = flat()
        val connect = screen()
        assertTrue(
            "1. the plan's entry is one row of the connected block, with the catalogue's own word",
            connect.substringAfter("if (state.status == FinanzasStatus.CONNECTED) item {")
                .contains("PageRow(R.string.finanzas_page_plan, FinanzasPage.PLAN, onOpenPage)"),
        )
        assertTrue("2. the activity answers the callback", main.contains("onOpenPage = ::openFinanzasPage"))
        assertTrue("3. the tap becomes a place through the rule", main.contains("Nav.finanzasPage(page, month)"))
        assertTrue("4. and the place is what the screen shows", main.contains("if (place != null) finanzasPlace = place"))
        assertTrue(
            "5. the Settings branch sends a PLAN page place to the plan's own host",
            main.contains("FinanzasPage.PLAN -> FinanzasPlanPageHost(model, onBack = { finanzasUp(place) })"),
        )
        assertTrue(
            "6. that host enters the read model once, for the plan page",
            src("ui/FinanzasPlanPageHost.kt").contains("val readModel = remember { model.newFinanzasReadModel(FinanzasPage.PLAN) { next -> drawn.value = next } }"),
        )
        // L5 end to end: no month is read at the tap for this page and none is handed to its host.
        assertTrue("the month is read only for the pages that choose one", main.contains("if (page.choosesTheMonth) Nav.finanzasMonthOf(today.year, today.monthValue) else null"))
        assertFalse("and the plan host is handed none", main.contains("FinanzasPlanPageHost(model, place.month"))
    }

    /**
     * C4b, the same acceptance bar for the DASHBOARD page, link by link and for the same reason: no Compose UI test exists here.
     * An entry on the connect page reports [FinanzasPage.DASHBOARD] up; the activity answers the callback, reads the PHONE'S
     * CALENDAR MONTH at the tap — the same rule that gives movimientos its month gives the dashboard one, because both are pages
     * that choose a month (S11), and no second clock site is added — turns it into a place and keeps it; the Settings branch
     * draws the DASHBOARD host for a DASHBOARD page place WITH the place's month; that host enters its read model once, only
     * with a month; and the month it moves to goes back through [Nav.finanzasMonth], so Back still goes up one level.
     */
    @Test fun anEntryOnTheConnectPageReachesTheDashboardHostWithItsMonth() {
        val main = flat()
        val connect = screen()
        assertTrue(
            "1. the dashboard's entry is one row of the connected block, with the catalogue's own word",
            connect.substringAfter("if (state.status == FinanzasStatus.CONNECTED) item {")
                .contains("PageRow(R.string.finanzas_page_dashboard, FinanzasPage.DASHBOARD, onOpenPage)"),
        )
        assertTrue("2. the activity answers the callback", main.contains("onOpenPage = ::openFinanzasPage"))
        assertTrue(
            "3. the tap reads the phone's month for the dashboard too, because it chooses one (S11)",
            FinanzasPage.DASHBOARD.choosesTheMonth &&
                main.contains("if (page.choosesTheMonth) Nav.finanzasMonthOf(today.year, today.monthValue) else null"),
        )
        val marchOf = Nav.finanzasMonthOf(2026, 3)!!
        assertEquals(
            "4. and that month is the one the place carries",
            FinanzasPlace.Page(FinanzasPage.DASHBOARD, marchOf),
            Nav.finanzasPage(FinanzasPage.DASHBOARD, marchOf),
        )
        assertNull("4b. with no month there is no dashboard place at all (F-8/F-12)", Nav.finanzasPage(FinanzasPage.DASHBOARD))
        assertTrue("5. and the place is what the screen shows", main.contains("if (place != null) finanzasPlace = place"))
        assertTrue(
            "6. the Settings branch sends a DASHBOARD page place to the dashboard's host, with the place's month",
            main.contains("FinanzasPage.DASHBOARD -> FinanzasDashboardPageHost( model, place.month,"),
        )
        assertTrue(
            "7. the month the dashboard moves to comes back through the one rule",
            main.contains("onChooseMonth = { month -> finanzasPlace = Nav.finanzasMonth(place, month) }"),
        )
        assertTrue(
            "8. that host enters the read model once, for the dashboard page, and only with a month",
            src("ui/FinanzasDashboardPageHost.kt").let { host ->
                host.contains("remember { model.newFinanzasReadModel(FinanzasPage.DASHBOARD) { next -> drawn.value = next } }") &&
                    Regex("""if \(month != null\) readModel\.enter\(month\)""").containsMatchIn(host)
            },
        )
        // The month is never a path and nothing of the place is written down: Back from the dashboard goes up one level.
        val april = FinanzasMonth.parse("2026-04")!!
        assertEquals(
            "Back from the dashboard is the connect page, whatever month it shows",
            FinanzasBack.Stays(FinanzasPlace.Connect),
            Nav.finanzasBack(Nav.finanzasMonth(FinanzasPlace.Page(FinanzasPage.DASHBOARD, march), april)),
        )
        assertFalse("the place is not saved with the activity", savedState().contains("finanzas"))
        assertFalse("and no dashboard month is saved behind its back", savedState().contains("dashboard"))
    }

    private fun flat(): String = MAIN.replace(Regex("""\s+"""), " ")

    /** What the activity writes down for a recreated activity: the place must not be there. */
    private fun savedState(): String = flat()
        .substringAfter("override fun onSaveInstanceState(outState: Bundle)")
        .substringBefore("override fun onStart()")

    private fun src(name: String): String = File("src/main/kotlin/com/kenai/android/$name").readText()

    /** The connect page's own source: where the entries and the words they carry live. */
    private fun screen(): String = src("ui/FinanzasScreen.kt")

    private companion object {
        val MAIN = File("src/main/kotlin/com/kenai/android/MainActivity.kt").readText()
    }
}
