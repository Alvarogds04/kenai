package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasPlace
import com.kenai.android.core.Nav
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 T5, C4b (S1, S2, S4, S5, S8, S9, S11, L6, L17): the DASHBOARD page's host — the seam between the read model (T3), the
 * presenter (C2b) and the drawing (C4b) — in the shape of the list host ([FinanzasPagesHostTest]) with C4a's discipline
 * ([FinanzasPlanPageHostTest]), and with the ONE difference the document gives this page: it CHOOSES its month (S11). So it is
 * entered ONCE, only ever WITH the month the place carries — never without, because `/dashboard` is always asked for a month
 * (F-8/F-12) and the app validates it before the call — and the month the model moves to is reported up through `onChooseMonth`,
 * exactly as the list host reports movimientos'.
 *
 * **A source scan proves the STRUCTURE, and not that the lifecycle runs.** This app has neither a Compose UI test nor
 * Robolectric, so nothing here composes anything: these tests read the source — comments and string literals stripped first — and
 * every claim is a claim about the code and no larger. Nothing here proves that `LaunchedEffect` and `DisposableEffect` really
 * run, that `close()` runs when the page is left, that exactly one read reaches finanzas, that the Keystore is read off the main
 * thread, or that a row is drawn. Those need a device (`UNVERIFIED on device`).
 */
class FinanzasDashboardPageHostTest {
    private val hostPath = "src/main/kotlin/com/kenai/android/ui/FinanzasDashboardPageHost.kt"
    private val listHostPath = "src/main/kotlin/com/kenai/android/ui/FinanzasPagesHost.kt"

    private val march = FinanzasMonth.parse("2026-03")!!
    private val april = FinanzasMonth.parse("2026-04")!!

    /** A source without its comments: a guard about code must not be satisfied by the prose that talks about the code. */
    private fun codeOf(text: String) = text.lines()
        .filterNot { it.trimStart().startsWith("*") || it.trimStart().startsWith("//") || it.trimStart().startsWith("/*") }
        .joinToString("\n")

    /** [code] with every block comment and every string literal gone: a name only a literal or a comment carries is no reference. */
    private fun bareCode(code: String): String {
        val noLiterals = Regex("\"([^\"\\\\]|\\\\.)*\"").replace(code, "\"\"")
        return Regex("(?s)/\\*.*?\\*/").replace(noLiterals, "").lines().joinToString("\n") { it.substringBefore("//") }
    }

    /** Every string literal of [code] that holds a letter: a word typed into the host instead of read from the catalogue. */
    private fun letteredLiterals(code: String): List<String> =
        Regex("\"([^\"\\\\]|\\\\.)*\"").findAll(code).map { it.value }.filter { literal -> literal.any { it.isLetter() } }.toList()

    /** The host's source, or a failure that names the file: this unit is what creates it. */
    private fun hostSource(): String {
        val file = File(hostPath)
        assertTrue("$hostPath is the file this unit adds", file.isFile)
        return file.readText()
    }

    /** The host without comments or literals: what a claim about a REFERENCE is allowed to read. */
    private fun host() = bareCode(hostSource())

    /** The list host's own source too: the month logic is shared with it, not copied into this file. */
    private fun listHost() = bareCode(File(listHostPath).readText())

    /**
     * S11, as the pure rule already answers it: the dashboard DOES choose its month, so its place is never entered without one,
     * and the host is handed that month. The clock is not read here: the month arrives already chosen, from the activity's tap.
     */
    @Test fun theDashboardChoosesItsMonthSoItsPlaceNeverLacksOneAndTheHostIsHandedIt() {
        assertTrue("S11: /dashboard is one of the two pages that choose a month", FinanzasPage.DASHBOARD.choosesTheMonth)
        assertNull("F-8/F-12: a dashboard place without a month is no place at all", Nav.finanzasPage(FinanzasPage.DASHBOARD))
        assertNull("and an explicit null changes nothing", Nav.finanzasPage(FinanzasPage.DASHBOARD, null))
        assertEquals("with a month it is the month page the host draws", FinanzasPlace.Page(FinanzasPage.DASHBOARD, march), Nav.finanzasPage(FinanzasPage.DASHBOARD, march))
        val signature = "fun FinanzasDashboardPageHost( model: AppModel, month: FinanzasMonth?, onChooseMonth: (FinanzasMonth) -> Unit, onBack: () -> Unit, )"
        assertTrue("the host takes the place's month, the way up, and the way back", host().replace(Regex("\\s+"), " ").contains(signature))
        assertFalse("no month carries a default here", Regex("""month\s*:\s*[^,)]*=""").containsMatchIn(host()))
    }

    /**
     * F-8/F-12: ONE entry, and it carries the month or asks nothing. A `null` month never reaches the model — it would answer
     * `BadMonth` for a month nobody asked — and the page is still drawn in [com.kenai.android.core.FinanzasReadState.NotAsked],
     * which is exactly the list host's behaviour for movimientos: the field is there, the sentence is the page's own, and no
     * read left the phone.
     */
    @Test fun theOneEntryCarriesTheMonthAndNeverAsksWithoutOne() {
        val host = host()
        assertEquals("ONE entry effect", 1, Regex("""LaunchedEffect\(Unit\)""").findAll(host).count())
        val entry = host.substringAfter("LaunchedEffect(Unit)").substringBefore("DisposableEffect(Unit)")
        assertTrue(
            "entered with the month the place carries, and only with one (F-8/F-12)",
            Regex("""if \(month != null\) readModel\.enter\(month\)""").containsMatchIn(entry),
        )
        assertEquals("one entry, the guarded one", 1, Regex("""\.enter\(""").findAll(entry).count())
        assertFalse("and no other place of the host calls enter()", host.replace(entry, "").contains(".enter("))
        assertFalse("a page is never entered with a missing month", Regex("enter\\(null\\)").containsMatchIn(host))
        assertFalse("nor with a bare enter() that would ask finanzas about nothing", Regex("""\.enter\(\s*\)""").containsMatchIn(host))
        assertTrue("with no month the state is the page's own, so the field is drawn and nothing is asked", host.contains("FinanzasReadState.NotAsked"))
        assertTrue("and the page is drawn in every state", host.contains("FinanzasDashboardScreen("))
    }

    @Test fun theHostBuildsAFreshModelPerEntryForTheDashboardAndClosesItWhenThePageLeaves() {
        val host = host()
        for (saved in listOf("rememberSaveable", "ViewModel", "viewModel", "LiveData", "SavedStateHandle", "Bundle", "putExtra")) {
            assertFalse("nothing of the page is saved, bundled or survives a process death ($saved)", host.contains(saved))
        }
        assertTrue(
            "the model is remembered per ENTRY, built for the dashboard and for no other page (S8, Q8)",
            host.contains("remember { model.newFinanzasReadModel(FinanzasPage.DASHBOARD) { next -> drawn.value = next } }"),
        )
        assertTrue("the state it draws is a PLAIN Compose state", host.contains("remember { mutableStateOf<FinanzasReadState>(FinanzasReadState.NotAsked) }"))
        assertEquals("ONE effect carries the close, and it is the page's own", 1, Regex("""DisposableEffect\(""").findAll(host).count())
        assertTrue(
            "leaving the page closes the model, so the answer and the month kept for it die with the page (Q8)",
            Regex("""(?s)DisposableEffect\(Unit\)\s*\{\s*onDispose\s*\{[^}]*\.close\(\)""").containsMatchIn(host),
        )
    }

    @Test fun theEntryNeverHappensOnALifecycleEventAndNothingIsRetriedOrPolled() {
        val host = host()
        for (lifecycle in listOf("Lifecycle", "ON_RESUME", "ON_START", "onResume", "onStart", "LifecycleEventObserver", "LocalLifecycleOwner")) {
            assertFalse("a read is never re-fired by a lifecycle or resume callback ($lifecycle)", host.contains(lifecycle))
        }
        for (looped in listOf("while (", "Timer", "Scheduled", "Thread.sleep", "repeat(")) {
            assertFalse("nothing polls or retries here ($looped)", host.contains(looped))
        }
        // Two entry ways and one close: the entry, the month report, and the dispose. No fourth effect, no resume hook.
        assertEquals("two LaunchedEffects (entry and month report) and one close", 3, Regex("""\b(Launched|Disposable)Effect\(""").findAll(host).count())
    }

    /**
     * S11, F-8/F-12: the month the page is about is the MODEL's own — the month in flight, or the month the server echoed,
     * re-read with the model's parser — and the move is reported up ONCE, from an effect keyed on that month, and never at
     * entry: at entry the two months are the same one, so nothing is reported and the place is not rewritten for nothing.
     *
     * The logic is the LIST host's, not a copy: this host calls the two helpers `FinanzasPagesHost.kt` declares, so a fix to
     * the month rule reaches both page kinds at once.
     */
    @Test fun theMonthIsLearnedFromTheModelsOwnStateThroughTheOneSharedHelperAndReportedOncePerMove() {
        val host = host()
        assertTrue("the shown month is the state's, falling back to the place's", host.contains("val shownMonth = shownMonthOf(drawn.value) ?: month"))
        assertFalse("the host parses no month of its own: that is the shared helper's job", host.contains("FinanzasMonth.parse"))
        assertTrue("the move is an effect keyed on the month itself", host.contains("LaunchedEffect(shownMonth)"))
        assertTrue(
            "reported up only when the month actually moved, so the place follows the page",
            host.contains("if (shownMonth != null && shownMonth != month) onChooseMonth(shownMonth)"),
        )
        // And this file is not where that rule lives: the two helpers are declared once, in the list host's file.
        val pages = listHost()
        for (helper in listOf(
            "internal fun shownMonthOf(state: FinanzasReadState): FinanzasMonth?",
            "internal fun askedMonthOf(answer: FinanzasAnswer): FinanzasMonth?",
        )) {
            assertTrue("the shared helper is declared for both month pages: $helper", pages.contains(helper))
        }
        assertEquals("one declaration, not one per host", 1, Regex("""fun shownMonthOf\(""").findAll(pages).count())
        assertEquals("one declaration, not one per host", 1, Regex("""fun askedMonthOf\(""").findAll(pages).count())
        assertTrue(
            "a dashboard answer carries the month too, and the shared helper reads it with the model's own parser",
            Regex("""is FinanzasAnswer\.Dashboard ->[^\n]*FinanzasMonth\.parse""").containsMatchIn(pages),
        )
        assertEquals("the list host still uses the same helper", 1, Regex("""shownMonthOf\(drawn\.value\)""").findAll(pages).count())
        // What the owner types goes to the model, which validates it before any call (BadMonth is the model's answer).
        assertTrue("the typed text is handed to the model", host.contains("readModel.choose(typed)"))
        // The pure move the activity consumes: same page, new month, no month kept as a path.
        assertEquals(FinanzasPlace.Page(FinanzasPage.DASHBOARD, april), Nav.finanzasMonth(FinanzasPlace.Page(FinanzasPage.DASHBOARD, march), april))
    }

    @Test fun theHostDrawsThePresentersViewWithTheCatalogueWords() {
        val host = host()
        assertTrue(
            "the view is the presenter's, decided in pure code — the host never builds a sentence of its own",
            host.contains("FinanzasPageRows.of(drawn.value, FinanzasPage.DASHBOARD, locale, words, labels, planLabels, dashboardLabels)"),
        )
        assertFalse("and it never reaches around the presenter to the dashboard's own rows", host.contains("FinanzasDashboardRows.of("))
        assertTrue("the page draws it", host.contains("FinanzasDashboardScreen("))
        assertTrue("with the month it is about", host.contains("month = shownMonth"))
        assertTrue("and with the way back", host.contains("onBack = onBack"))
        for (adapter in listOf(
            "ResourcesFinanzasWords.from(strings)",
            "ResourcesFinanzasLabels.from(strings)",
            "ResourcesFinanzasPlanLabels.from(strings)",
            "ResourcesFinanzasDashboardLabels.from(strings)",
        )) {
            assertTrue("$adapter: every word of the page comes from the catalogue (L6)", host.contains(adapter))
        }
        assertTrue("and the words are remembered from the page's own resources", host.contains("remember(strings) { ResourcesFinanzasWords.from(strings) }"))
        assertTrue("the resources are the ones the page draws with", host.contains("LocalContext.current.resources"))
        assertTrue("the month is said in the phone's own language, from those same resources", host.contains("val locale = strings.configuration.locales[0]"))
        for (resolved in listOf("stringResource", "getString(")) {
            assertFalse("the host resolves no word of its own ($resolved)", host.contains(resolved))
        }
    }

    @Test fun theHostComputesNoFigureKeepsNoCacheLogsNothingAndTypesNoWord() {
        val host = host()
        for (forbidden in listOf(
            "Double", "Float", "BigDecimal", "Clock", "Locale.getDefault", "Log.", "println", "printStackTrace", "System.",
            "substring", "SharedPreferences", "putString", "java.io.File", "Timer", "Scheduled", "sumOf", "currentTimeMillis",
        )) {
            assertFalse("the host never names «$forbidden»", host.contains(forbidden))
        }
        for (clock in listOf("Clock", "Instant", "LocalDate", "Calendar.getInstance", "elapsedRealtime")) {
            assertFalse("the host asks no clock: the month is the place's, chosen at the tap ($clock)", host.contains(clock))
        }
        assertTrue("the host types no word of its own: every one comes from the catalogue", letteredLiterals(codeOf(hostSource())).isEmpty())
    }
}
