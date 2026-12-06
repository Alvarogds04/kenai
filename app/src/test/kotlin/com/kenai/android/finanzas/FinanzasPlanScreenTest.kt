package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasPageLine
import com.kenai.android.core.FinanzasPageRow
import com.kenai.android.core.FinanzasPageView
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 T5, C4a (S1, S2, S4, S5, S9, S11, L5, L6): the PLAN page is DRAWN from the view the presenter decided, and nothing is
 * decided, computed, formatted or typed in the drawing.
 *
 * There is no Robolectric and no `androidTest` in this app, so Compose cannot run in a JVM test: this class reads the SOURCE,
 * the way the repo's other UI guards do ([FinanzasListScreenTest], [FinanzasNavigationTest], [FinanzasSecretsTest]). **A source
 * scan cannot compose, lay out or recompose anything**, so every claim below is a claim about the code and no larger than that,
 * and none of it proves that a row is really drawn, that a figure reaches a pixel, or that a long plan scrolls.
 *
 * What it proves is the half a JVM can prove: that every field of the presenter's view ([com.kenai.android.core.FinanzasPageView])
 * is REFERENCED by the page's code (comments and string literals removed first; the fields are read by REFLECTION, so a field
 * added to the view later fails HERE instead of being silently forgotten — but a reference is not a drawing), that the page is
 * ONE scrolling column fed by the view alone, that no figure is computed, kept, logged or formatted here, that nothing lives in
 * the drawing between two draws, that no word is typed into it, and — L5 — that this page carries NO month at all: no field, no
 * parameter and no month callback, because `/plan` is asked without one and the month it shows is the one finanzas answered.
 */
class FinanzasPlanScreenTest {
    private val pagePath = "src/main/kotlin/com/kenai/android/ui/FinanzasPlanScreen.kt"

    private val pageText = File(pagePath).readText()

    /** A source without its comments: a guard about code must not be satisfied by the prose that talks about the code. */
    private fun codeOf(text: String) = text.lines()
        .filterNot { it.trimStart().startsWith("*") || it.trimStart().startsWith("//") || it.trimStart().startsWith("/*") }
        .joinToString("\n")

    /** [code] with every comment and every string literal gone: a field named only in prose, or inside a literal, is no reference. */
    private fun bareCode(code: String): String {
        val noLiterals = Regex("\"([^\"\\\\]|\\\\.)*\"").replace(code, "\"\"")
        val noBlockComments = Regex("(?s)/\\*.*?\\*/").replace(noLiterals, "")
        return noBlockComments.lines().joinToString("\n") { line -> line.substringBefore("//") }
    }

    private val page = codeOf(pageText)

    /** The page without comments or literals: what a claim about a REFERENCE is allowed to read. */
    private val pageBare = bareCode(pageText)

    /** The composable's own body — the ONE column the page draws into — from its signature to the next declaration. */
    private val shell = page.substringAfter("fun FinanzasPlanScreen(").substringBefore("\nprivate fun ")

    /**
     * The view the presenter hands this page, and the NAME its fields are referenced under: one entry per kind, so a field read
     * by reflection is traced to a property access (`view.title`, `line.tone`, `row.lines` …) — a REFERENCE, not a drawing.
     */
    private val drawn = listOf(
        FinanzasPageView.Rows::class.java to "view",
        FinanzasPageView.Message::class.java to "message",
        FinanzasPageRow::class.java to "row",
        FinanzasPageLine::class.java to "line",
    )

    /** Every string literal of [code] that holds a letter: a word typed into the drawing instead of taken from the view. */
    private fun letteredLiterals(code: String): List<String> =
        Regex("\"([^\"\\\\]|\\\\.)*\"").findAll(code).map { it.value }.filter { literal -> literal.any { it.isLetter() } }.toList()

    /**
     * Every field of the presenter's view is REFERENCED by the page's code. **Not drawn** (the same advisory
     * [FinanzasListScreenTest] carries): a field read and then discarded, used only in a condition, or reached through another
     * property satisfies it just the same, because a source scan cannot see a frame. What it does kill is a field named only in
     * a comment or inside a string literal, which is why the search runs on [pageBare]. A device UI test remains the only thing
     * that could prove the drawing.
     */
    @Test fun everyFieldOfThePresentersViewIsReferencedByThePageSoAFieldAddedLaterCannotBeForgottenSilently() {
        for ((type, alias) in drawn) {
            // The Compose compiler adds a `$stable` field to a stable data class; a Kotlin property cannot carry a `$`, so the
            // fields the page has to reference are exactly its plain identifiers.
            val fields = type.declaredFields.filterNot { it.isSynthetic }.map { it.name }
                .filter { name -> !name.contains('$') && Character.isJavaIdentifierStart(name.first()) }.sorted()
            assertTrue("$type carries the fields the page has to reference", fields.isNotEmpty())
            for (name in fields) {
                assertTrue(
                    "$type.$name is not referenced by the page's code (comments and literals excluded), as «$alias.$name»",
                    pageBare.contains("$alias.$name"),
                )
            }
        }
        // Both kinds of view are scanned. A third one added to the sealed interface has to grow this table in the same commit,
        // so it cannot arrive on a page nobody draws.
        val kinds = FinanzasPageView::class.java.declaredClasses
            .filter { FinanzasPageView::class.java.isAssignableFrom(it) }
            .map { it.simpleName }
            .toSet()
        assertEquals("every kind of view a plan page can be handed is scanned here", setOf("Message", "Rows"), kinds)
        // The presenter's own outputs are referenced by name: the title that already carries the month finanzas answered (L5,
        // S11), the two columns, the rows, and the one note (the app's sentence about finanzas' prose, L6).
        for (part in listOf("view.title", "view.header", "view.rows", "view.note")) {
            assertTrue("the page draws $part", pageBare.contains(part))
        }
        // Both kinds of view are DRAWN, each by its own branch of the one column: a Message is a sentence, never a row.
        assertTrue("a Rows view is drawn by its own branch", page.contains("is FinanzasPageView.Rows ->"))
        assertTrue("a Message view is drawn by its own branch", page.contains("is FinanzasPageView.Message ->"))
    }

    @Test fun theDrawingComputesNoFigureAndLogsNothing() {
        for (forbidden in listOf("Double", "Float", "BigDecimal", "Clock", "Locale", "String.format", "NumberFormat", "toString()")) {
            assertFalse("$pagePath: $forbidden is not drawn or computed: the figure arrives written", Regex("\\b${Regex.escape(forbidden)}").containsMatchIn(page))
        }
        // No count, no sum, no division: every number drawn came from the view (S4, S9).
        for (recomputed in listOf(".sum()", ".sumOf", ".count()", "Int.MAX", "Long.MIN")) {
            assertFalse("$pagePath: $recomputed recomputes a figure the view already carries", page.contains(recomputed))
        }
        // Nothing of what is drawn is said twice somewhere else: no log, no console, no crash dump.
        for (call in listOf("Log.", "println", "printStackTrace", "Timber", "System.out", "System.err")) {
            assertFalse("$pagePath: the drawing never logs ($call)", pageText.contains(call))
        }
        // And no figure is ever formatted here: the money and the month arrive already written.
        assertFalse("$pagePath: no money or month is formatted here", page.contains("FinanzasFormat"))
        // Nothing of the answer is read: the page is handed the VIEW — never the plan's own type, never the presenter that
        // built it and never the state the model keeps (S4, L6). The file's own name carries «FinanzasPlan», so the check names
        // the type as a type and the presenter by its call, rather than a substring of the composable's name.
        for (answer in listOf("FinanzasAnswer", "FinanzasMonth", "FinanzasReadState", "FinanzasReadModel", "FinanzasPlanRows.of(", "FinanzasFormat")) {
            assertFalse("$pagePath: the drawing never touches $answer", pageBare.contains(answer))
        }
        assertFalse("$pagePath: no parameter of the plan's own type", Regex(""":\s*FinanzasPlan\b""").containsMatchIn(pageBare))
    }

    @Test fun theDrawingKeepsNothingAcrossAPageAndNothingAcrossARotation() {
        for (kept in listOf("remember", "rememberSaveable", "mutableStateOf", "savedInstanceState", "Bundle", "putExtra", "Parcelize", "LocalClipboardManager")) {
            assertFalse("$pagePath: nothing of this drawing survives it, not even a remember: $kept", page.contains(kept))
        }
        for (kept in listOf("FinanzasReadModel", "FinanzasReadState", ".cache", "Cache", "SharedPreferences", "ViewModel", "LiveData")) {
            assertFalse("$pagePath: the drawing holds no state of its own: $kept", page.contains(kept))
        }
        // Nor does it read the clock: the month of this page is the answer's, and it arrives in the title (L5).
        for (clock in listOf("currentTimeMillis", "Instant", "LocalDate", "Calendar", "elapsedRealtime")) {
            assertFalse("$pagePath: the drawing asks no clock ($clock)", page.contains(clock))
        }
    }

    /**
     * L5: `/plan` is asked WITHOUT a month (`Nav.finanzasPage(PLAN)` carries none), so this page has no month to show, to edit
     * or to report: no month parameter, no month field, and no callback that could move it. The month the page IS about comes
     * from the answer, and the presenter puts it in the view's own title — so removing the title is what this test forbids.
     */
    @Test fun thePageCarriesNoMonthAtAllBecauseThePlanIsAskedWithoutOne() {
        assertTrue(
            "one stateless composable over the presenter's view and the way back",
            page.contains("fun FinanzasPlanScreen(view: FinanzasPageView, onBack: () -> Unit)"),
        )
        for (absent in listOf("FinanzasMonth", "onChooseMonth", "FinanzasMonthField", "month =", "month:")) {
            assertFalse("$pagePath: the plan page has no month of its own (L5): $absent", page.contains(absent))
        }
        // No month carries a default in this file either: nothing here can invent one.
        assertFalse("$pagePath: no parameter carries a default", Regex("""=\s*null""").containsMatchIn(page))
        // The title the presenter wrote — the one that carries the answered month — is the app's own bar, never a heading of
        // this layer's own: the page draws the view's title and types none.
        assertTrue("the title is the presenter's, drawn by the app's own bar", page.contains("ScreenTitle(title, onBack)"))
        assertTrue("and it is the view's title when there is one", pageBare.contains("view.title"))
    }

    @Test fun theDrawingTakesValuesAndCallbacksOnlyNeverTheModelAndNeverAnAndroidResource() {
        for (forbidden in listOf("AppModel", "FinanzasRead", "android.content.res", "Resources", "LocalContext", "Context", "getString", "stringResource", "Modifier.composed")) {
            assertFalse("$pagePath: takes no $forbidden: the host owns the model and the catalogue", page.contains(forbidden))
        }
    }

    @Test fun everyWordOnTheDrawingIsTheViewsOrTheCatalogue() {
        // The literal check the adapters use: after the comments are gone, a string literal with a LETTER in it is a word typed
        // into the drawing — the view's words and the catalogue's are not typed here.
        assertEquals("$pagePath: no word is typed into the drawing", emptyList<String>(), letteredLiterals(page))
        // The chrome it does not type: the back button is the app's own bar, the severity's colour is the palette's, and the
        // colours are the app's tokens.
        assertTrue("the back chrome is the app's own bar", page.contains("ScreenTitle("))
        assertTrue("a severity is drawn with the app's palette", page.contains("StatusPalette."))
        assertTrue("and its sentence in the app's own tokens", page.contains("tokens()"))
    }

    @Test fun aLongPlanScrollsAndUsesTheAppsDesignSystemInsteadOfInventingOne() {
        assertTrue("a plan of many rows scrolls, it is not made to fit", page.contains("LazyColumn("))
        for (reused in listOf("TypeScale.", "Spacing.", "Panel(")) {
            assertTrue("the page reuses the app's design system: $reused", page.contains(reused))
        }
        // Rows are drawn lazily, one item per row: the plan of a year keeps the whole table off the heap.
        assertTrue("the rows are lazy items, not one composable column", page.contains("items(view.rows)"))
        // ONE column, whatever kind of view arrives: the same composition draws the rows and the one sentence, so no state of
        // the surrounding page can be re-made by a switch between them.
        assertEquals("the page draws ONE LazyColumn, whatever kind of view it is handed", 1, Regex("""\bLazyColumn\(""").findAll(page).count())
        assertTrue("the one column is the shell's: the page's own parts emit items into it", shell.contains("LazyColumn("))
        for (part in listOf("LazyListScope.planOf(", "LazyListScope.sentenceOf(")) {
            assertTrue("the page's own items are emitted into that one column: $part", page.contains(part))
        }
        // The note is the ONE sentence a page adds under its list, and it is the view's.
        assertTrue("the page draws the one note it was handed", pageBare.contains("view.note"))
    }
}
