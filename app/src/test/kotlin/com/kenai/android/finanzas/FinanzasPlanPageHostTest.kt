package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasPlace
import com.kenai.android.core.Nav
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 T5, C4a (S1, S2, S4, S5, S8, S11, L5, L6, L17): the PLAN page's host — the seam between the read model (T3), the
 * presenter (C2) and the drawing (C4a) — in the shape of [FinanzasPagesHostTest]'s list host, and with the one difference the
 * document demands: **no month, ever** (L5). `/plan` is asked without `mes`, so the plan page must not inherit the movimientos
 * page's month rule: it is entered without one, it offers no field and it reports no move.
 *
 * **A source scan proves the STRUCTURE, and not that the lifecycle runs.** This app has neither a Compose UI test nor
 * Robolectric, so nothing here composes anything: these tests read the source — comments and string literals stripped first —
 * and every claim is a claim about the code and no larger. Concretely, nothing here proves that `LaunchedEffect` and
 * `DisposableEffect` actually run, that `close()` runs when the page is left, that exactly one read reaches finanzas, that the
 * Keystore is read off the main thread, or that a row is drawn. Those need a device (`UNVERIFIED on device`).
 *
 * What it does pin, and each one is a mutation the source cannot survive: one model and one state per entry, a plain
 * `mutableStateOf` and no saved state, ONE entry effect that calls `enter()` with no month and never near a lifecycle event, a
 * close bound to leaving, the view decided by the presenter and never by this file, the catalogue's words and no word typed
 * here, no clock, no cache, no disk, no log, and — the L5 claim — no `month` name at all in the file.
 */
class FinanzasPlanPageHostTest {
    private val hostPath = "src/main/kotlin/com/kenai/android/ui/FinanzasPlanPageHost.kt"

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

    /**
     * L5, as the pure rule already answers it: the plan page does not choose its month, so the place it enters carries none and
     * no month can be sent. The host is built on that truth instead of guessing: there is no month to hand over.
     */
    @Test fun thePlanPageChoosesNoMonthSoThePlaceItEntersCarriesNoneAndTheHostTakesNone() {
        assertFalse("S11/L5: /plan is not one of the two pages that choose a month", FinanzasPage.PLAN.choosesTheMonth)
        assertEquals("the place for the plan is the rule's answer, with no month", FinanzasPlace.Page(FinanzasPage.PLAN), Nav.finanzasPage(FinanzasPage.PLAN))
        assertTrue(
            "the host is handed the model and the way back, and nothing else — no month, no choice",
            host().contains("fun FinanzasPlanPageHost(model: AppModel, onBack: () -> Unit)"),
        )
    }

    /**
     * The L5 claim the last review set for the list pages: the plan page must NOT be blocked by their month rule. The list host
     * enters a month page only with a month (`if (month != null) readModel.enter(month)`) and a page with none through the other
     * arm; the plan host has no such guard, no such arm and no `month` at all — one unconditional entry, which the model reads
     * as `enter(null)` and which `/plan` is asked with.
     */
    @Test fun theHostNeverNamesAMonthAndItsOneEntryIsUnconditional() {
        val host = host()
        for (named in listOf("month", "FinanzasMonth", "choosesTheMonth", "choose(", "onChooseMonth", "FinanzasMonthField")) {
            assertFalse("the plan host carries no month and no month control (L5): $named", host.contains(named))
        }
        assertEquals("ONE entry effect", 1, Regex("""LaunchedEffect\(""").findAll(host).count())
        assertTrue(
            "the entry is the plan's own, unconditional, and asks nothing else",
            Regex("""LaunchedEffect\(Unit\)\s*\{\s*readModel\.enter\(\)\s*}""").containsMatchIn(host),
        )
        assertEquals("exactly one entry, and it carries no argument", 1, Regex("""\.enter\(\s*\)""").findAll(host).count())
        assertFalse("an entry with a month is never called here", Regex("""\.enter\([^)\s]""").containsMatchIn(host))
    }

    @Test fun theHostBuildsAFreshModelPerEntryAndClosesItWhenThePageLeaves() {
        val host = host()
        for (saved in listOf("rememberSaveable", "ViewModel", "viewModel", "LiveData", "SavedStateHandle", "Bundle", "putExtra")) {
            assertFalse("nothing of the page is saved, bundled or survives a process death ($saved)", host.contains(saved))
        }
        assertTrue(
            "the model is remembered per ENTRY, built for the plan page and for no other (S8, Q8)",
            host.contains("remember { model.newFinanzasReadModel(FinanzasPage.PLAN)"),
        )
        assertTrue("the state it draws is a PLAIN Compose state", host.contains("remember { mutableStateOf"))
        assertEquals("the state starts as nothing asked, so no figure of a page that is gone is drawn first", 1, Regex("""mutableStateOf<FinanzasReadState>\(FinanzasReadState\.NotAsked\)""").findAll(host).count())
        assertEquals("ONE effect carries the close, and it is the page's own", 1, Regex("""DisposableEffect\(""").findAll(host).count())
        assertTrue(
            "leaving the page closes the model, so no figure of a page that is gone stays readable (Q8)",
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
        assertEquals("one entry effect and one close effect, and no third effect", 2, Regex("""\b(Launched|Disposable)Effect\(""").findAll(host).count())
    }

    @Test fun theHostDrawsThePresentersViewWithTheCatalogueWords() {
        val host = host()
        assertTrue(
            "the view is the presenter's, decided in pure code — the host never builds a sentence of its own",
            host.contains("FinanzasPageRows.of(drawn.value, FinanzasPage.PLAN, locale, words, labels, planLabels, dashboardLabels)"),
        )
        assertFalse("and it never reaches around the presenter to the plan's own rows", host.contains("FinanzasPlanRows.of("))
        assertTrue("the page draws it", host.contains("FinanzasPlanScreen("))
        assertTrue("with the way back and nothing else", host.contains("onBack = onBack"))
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
        // A clock is nothing this page has: the month it shows is the answer's (L5), and the model reads no calendar either.
        for (clock in listOf("Clock", "Instant", "LocalDate", "Calendar.getInstance", "elapsedRealtime")) {
            assertFalse("the host asks no clock ($clock)", host.contains(clock))
        }
        assertTrue("the host types no word of its own: every one comes from the catalogue", letteredLiterals(codeOf(hostSource())).isEmpty())
    }
}
