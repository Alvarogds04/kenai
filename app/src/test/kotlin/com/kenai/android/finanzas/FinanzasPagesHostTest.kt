package com.kenai.android.finanzas

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 T5, C3b2a (S1, S2, S3, S5, S8, S9, S11, L5, L17): the ONE factory an `AppModel` offers so a page can build its own read
 * model, and the host that gives the three LIST pages their model, their one read per entry and their words.
 *
 * **A source scan proves the STRUCTURE, and not that the lifecycle runs.** This app has neither a Compose UI test nor
 * Robolectric, so nothing here composes anything: these tests read the sources — with comments and string literals stripped
 * first, the way [FinanzasListScreenTest], [FinanzasNavigationTest] and [FinanzasSecretsTest] do — and every claim below is a
 * claim about the code and no larger. Concretely, no test in this class proves, and none may be read as proving: that
 * `LaunchedEffect` and `DisposableEffect` actually run, that `close()` runs when the page is left, that one read per entry
 * reaches finanzas and no other, that the Keystore is read off the main thread, that `main.post` delivers, that the month the
 * owner types changes the answer, or that a row is really drawn. Those need a device (`UNVERIFIED on device`).
 *
 * What it does pin, and each one is a mutation the source cannot survive: the factory exists with the shape the host needs, it
 * posts through `main` and never `context.mainExecutor`, the read half uses the ONE transport the connect page uses, the
 * credentials are a SUPPLIER of the store the connect flow reads, `AppModel` keeps no model and caches no figure, the host is
 * the only caller of the factory, the model is remembered per entry and closed on leave, the entry is one `LaunchedEffect`
 * keyed on the entry and nowhere near a lifecycle event, a month page is never entered without its month, the month that moved
 * is learned from the model's own state and reported up, and the host types no word and computes no figure.
 */
class FinanzasPagesHostTest {
    private val modelPath = "src/main/kotlin/com/kenai/android/app/AppModel.kt"
    private val hostPath = "src/main/kotlin/com/kenai/android/ui/FinanzasPagesHost.kt"

    /** A source without its comments: a guard about code must not be satisfied by the prose that talks about the code. */
    private fun codeOf(text: String) = text.lines()
        .filterNot { it.trimStart().startsWith("*") || it.trimStart().startsWith("//") || it.trimStart().startsWith("/*") }
        .joinToString("\n")

    /** [code] with every block comment and every string literal gone: a name only a literal or a comment carries is no reference. */
    private fun bareCode(code: String): String {
        val noLiterals = Regex("\"([^\"\\\\]|\\\\.)*\"").replace(code, "\"\"")
        return Regex("(?s)/\\*.*?\\*/").replace(noLiterals, "").lines().joinToString("\n") { it.substringBefore("//") }
    }

    /** Every string literal of [code] that holds a letter: a word typed into the drawing instead of read from the catalogue. */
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

    /** `AppModel` without comments or literals. */
    private fun appModel() = bareCode(File(modelPath).readText())

    /** The factory's OWN text in `AppModel`: its signature and its block body, up to the brace at the method's own indent. */
    private fun factory(): String {
        val code = appModel()
        assertTrue("AppModel declares the one factory the host needs:\n$SIGNATURE", code.contains(SIGNATURE))
        val body = code.substringAfter(SIGNATURE)
        val end = body.indexOf(CLOSE).let { if (it < 0) body.length else it + CLOSE.length }
        return SIGNATURE + body.substring(0, end)
    }

    @Test fun theFactoryBuildsAModelOnTheOneTransportAndNeverThroughTheMainExecutor() {
        val factory = factory()
        assertTrue("the factory hands a model back", factory.contains("FinanzasReadModel("))
        assertTrue(
            "the read half is built on the ONE transport the connect page also builds",
            factory.contains("FinanzasRead(FinanzasHttpsTransport())"),
        )
        assertTrue("and that is the transport the connect wiring names", appModel().contains("FinanzasClient(FinanzasHttpsTransport())"))
        assertTrue("the document's own io thread is the one the connect page uses", factory.contains("io = finanzasIo"))
        assertFalse("context.mainExecutor throws once the looper quits: it is never the way back to a page", factory.contains("mainExecutor"))
        assertTrue("the page is published on through main, never posted to an executor it does not own", factory.contains("ui = { task -> main.post(task) }"))
        assertTrue(
            "the credentials are a SUPPLIER of the store the connect flow reads, so the Keystore is read where the model asks",
            factory.contains("credentials = { KeystoreFinanzasTokenStore(context).read() }"),
        )
        assertTrue("the month is the page's own business, so nothing else of it is built here", factory.contains("page = page"))
    }

    @Test fun appModelKeepsNoModelAndCachesNoFigure() {
        val code = appModel()
        for (declaration in listOf("FinanzasReadModel", "FinanzasReadState", "FinanzasAnswer")) {
            assertFalse(
                "no field of AppModel keeps a $declaration (S8, Q8): the answer lives in the page and dies with it",
                Regex("\\b(val|var)\\b[^\\n]*:\\s*$declaration").containsMatchIn(code),
            )
        }
        assertFalse("and nothing hands a model back lazily", Regex("(?s)FinanzasReadModel[^\\n]*by lazy").containsMatchIn(code))
        // One declaration and one construction and nothing else: a field, or a second construction, would make it three.
        val codeWithoutImports = code.lines().filterNot { it.trimStart().startsWith("import ") }.joinToString("\n")
        assertEquals(
            "a model is built when a page asks for one and kept nowhere else",
            2,
            Regex("\\bFinanzasReadModel\\b").findAll(codeWithoutImports).count(),
        )
    }

    @Test fun theHostIsTheOnlyCallerOfTheFactory() {
        val holders = File("src/main/kotlin").walkTopDown()
            .filter { it.isFile && it.name.endsWith(".kt") }
            .filter { it.readText().contains("newFinanzasReadModel") }
            .map { it.path.removePrefix("src/main/kotlin/com/kenai/android/") }
            .sorted().toList()
        assertEquals(
            "the factory is declared in AppModel and asked for by the three hosts of the read half, and by nothing else",
            listOf("app/AppModel.kt", "ui/FinanzasDashboardPageHost.kt", "ui/FinanzasPagesHost.kt", "ui/FinanzasPlanPageHost.kt"),
            holders,
        )
        assertTrue("the host asks the model it was handed, for the page it draws", host().contains("model.newFinanzasReadModel(page)"))
    }

    @Test fun theHostBuildsAFreshModelPerEntryAndClosesItWhenThePageLeaves() {
        val host = host()
        for (saved in listOf("rememberSaveable", "ViewModel", "viewModel", "LiveData", "SavedStateHandle")) {
            assertFalse("nothing of the page is saved, bundled or survives a process death ($saved)", host.contains(saved))
        }
        assertTrue(
            "the model is remembered per ENTRY, so a page entered again builds a new model and reuses no answer (S8, Q8)",
            host.contains("remember(page) { model.newFinanzasReadModel(page)"),
        )
        assertTrue("the state it draws is a PLAIN Compose state", host.contains("remember(page) { mutableStateOf"))
        assertEquals("ONE effect carries the close, and it is the page's own", 1, Regex("DisposableEffect\\(").findAll(host).count())
        assertTrue(
            "leaving the page closes the model, so no figure of a page that is gone stays readable (Q8)",
            Regex("(?s)DisposableEffect\\(page\\)\\s*\\{\\s*onDispose\\s*\\{[^}]*\\.close\\(\\)").containsMatchIn(host),
        )
    }

    @Test fun theEntryHappensOncePerEntryWithItsMonthAndNeverOnALifecycleEvent() {
        val host = host()
        for (lifecycle in listOf("Lifecycle", "ON_RESUME", "ON_START", "onResume", "onStart", "LifecycleEventObserver", "LocalLifecycleOwner")) {
            assertFalse("a read is never re-fired by a lifecycle or resume callback ($lifecycle)", host.contains(lifecycle))
        }
        assertEquals("ONE entry effect, keyed on the entry", 1, Regex("LaunchedEffect\\(page\\)").findAll(host).count())
        val entry = host.substringAfter("LaunchedEffect(page)").substringBefore("DisposableEffect(page)")
        assertEquals("both kinds of entry live in that ONE effect", 2, Regex("\\.enter\\(").findAll(entry).count())
        assertFalse("and no other place of the host calls enter()", host.replace(entry, "").contains(".enter("))
        assertTrue("a month page is entered WITH its month (F-8/F-12)", entry.contains("if (month != null) readModel.enter(month)"))
        assertTrue("the two pages that have no month are entered without one", entry.contains("readModel.enter()"))
        assertFalse("a page is never entered with a missing month", Regex("enter\\(null\\)").containsMatchIn(host))
    }

    /**
     * S11, F-8/F-12: WHICH month a page is about is decided once, in this file, for the two pages that choose one — movimientos
     * here and the dashboard in its own host (C4b) — so a fix to that rule reaches both kinds and neither host can drift into a
     * second, silently different reading of the model's state.
     */
    @Test fun theMonthLearnedFromTheStateIsOneSharedHelperForTheTwoMonthPages() {
        val host = host()
        val dashboard = bareCode(File("src/main/kotlin/com/kenai/android/ui/FinanzasDashboardPageHost.kt").readText())
        for (helper in listOf(
            "internal fun shownMonthOf(state: FinanzasReadState): FinanzasMonth?",
            "internal fun askedMonthOf(answer: FinanzasAnswer): FinanzasMonth?",
        )) {
            assertTrue("$helper is declared here, for both month pages", host.contains(helper))
        }
        assertEquals("one declaration of each, never a copy per host", 1, Regex("""fun shownMonthOf\(""").findAll(host).count())
        assertEquals("one declaration of each, never a copy per host", 1, Regex("""fun askedMonthOf\(""").findAll(host).count())
        assertTrue("the list host reads the month through it", host.contains("val shownMonth = shownMonthOf(drawn.value) ?: month"))
        assertTrue("and so does the dashboard host", dashboard.contains("val shownMonth = shownMonthOf(drawn.value) ?: month"))
        assertFalse("which parses no month of its own", dashboard.contains("FinanzasMonth.parse"))
        assertTrue("the move is reported up by both, once per move", host.contains("onChooseMonth(shownMonth)"))
        assertTrue("the move is reported up by both, once per move", dashboard.contains("onChooseMonth(shownMonth)"))
        // The extraction does not widen this host: the dashboard is NOT one of the three pages it draws, and a DASHBOARD page
        // handed here still returns before a model is built or a read leaves the phone.
        assertFalse("the dashboard is drawn by its own host, never by this one", host.contains("FinanzasPage.DASHBOARD"))
        assertTrue(
            "the refusal names the three list pages and returns before anything is built",
            host.contains("page != FinanzasPage.MOVIMIENTOS && page != FinanzasPage.MESES && page != FinanzasPage.CATEGORIAS"),
        )
        assertTrue("and it comes first", host.indexOf("page != FinanzasPage.MESES") < host.indexOf("newFinanzasReadModel"))
    }

    @Test fun theHostDrawsThePresentersViewWithTheCatalogueWords() {
        val host = host()
        assertTrue(
            "the view is the presenter's, decided in pure code",
            host.contains("FinanzasPageRows.of(drawn.value, page, locale, words, labels, planLabels, dashboardLabels)"),
        )
        assertTrue("and the page draws it", host.contains("FinanzasListScreen("))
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
        for (resolved in listOf("stringResource", "getString(")) {
            assertFalse("the host resolves no word of its own ($resolved)", host.contains(resolved))
        }
        assertTrue("the month field is drawn on movimientos only", host.contains("onChooseMonth = if (page == FinanzasPage.MOVIMIENTOS)"))
        assertTrue("what the owner types goes to the model, which validates it before any call", host.contains("readModel.choose(typed)"))
        assertTrue(
            "the three pages this host draws are named together",
            host.contains("page != FinanzasPage.MOVIMIENTOS && page != FinanzasPage.MESES && page != FinanzasPage.CATEGORIAS"),
        )
        assertTrue("and the refusal returns before a model is built or a read leaves the phone", host.indexOf("page != FinanzasPage.MESES") < host.indexOf("newFinanzasReadModel"))
    }

    @Test fun theHostComputesNoFigureKeepsNoCacheLogsNothingAndTypesNoWord() {
        val host = host()
        for (forbidden in listOf(
            "Double", "Float", "BigDecimal", "Clock", "Locale.getDefault", "Log.", "println", "printStackTrace", "System.",
            "substring", "SharedPreferences", "putString", "java.io.File", "Timer", "Scheduled", "sumOf",
        )) {
            assertFalse("the host never names «$forbidden»", host.contains(forbidden))
        }
        // The month the page is about is the STATE's, never a re-derivation of it: the month in flight is the model's own and
        // an answer's month is read with the model's own parser, because nothing else may parse a month (S11).
        assertTrue("the month of a read on its way is the model's own", host.contains("is FinanzasReadState.Loading -> state.month"))
        assertTrue(
            "an answer's month is read with the parser the model itself uses",
            Regex("FinanzasMonth(?:::|\\.)parse").containsMatchIn(host),
        )
        assertTrue("the month that moved is reported up, so the place the activity keeps follows it", host.contains("onChooseMonth(shownMonth)"))
        assertTrue("the host types no word of its own: every one comes from the catalogue", letteredLiterals(codeOf(hostSource())).isEmpty())
    }

    private companion object {
        /** The factory's signature, exactly: two parameters in, one model out, and a block body whose end can be found. */
        const val SIGNATURE =
            "fun newFinanzasReadModel(page: FinanzasPage, publish: (FinanzasReadState) -> Unit): FinanzasReadModel {"

        /** The factory's closing brace, at the method indent of a class body: the first one after [SIGNATURE] is its own. */
        const val CLOSE = "\n    }\n"
    }
}
