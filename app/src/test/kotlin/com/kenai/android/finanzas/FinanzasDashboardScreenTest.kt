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
 * KN-38 T5, C4b (S1, S2, S4, S5, S9, S11, L6): the DASHBOARD page is DRAWN from the view the presenter decided, and nothing is
 * decided, computed, formatted, relabelled or typed in the drawing. This is C4a's plan scan plus the one difference the document
 * gives the dashboard: it CHOOSES its month (S11), so the month field is drawn on top exactly as movimientos draws it.
 *
 * There is no Robolectric and no `androidTest` in this app, so Compose cannot run in a JVM test: this class reads the SOURCE,
 * the way the repo's other UI guards do ([FinanzasListScreenTest], [FinanzasPlanScreenTest], [FinanzasNavigationTest]). **A
 * source scan cannot compose, lay out or recompose anything**, so every claim below is a claim about the code and no larger, and
 * none of it proves that a row is really drawn, that a figure reaches a pixel, that a long dashboard scrolls, or that the typed
 * month survives a Rows->Message switch. Those need a device (`UNVERIFIED on device`).
 */
class FinanzasDashboardScreenTest {
    private val pagePath = "src/main/kotlin/com/kenai/android/ui/FinanzasDashboardScreen.kt"

    private val pageText = File(pagePath).readText()

    /** A source without its comments: a guard about code must not be satisfied by the prose that talks about the code. */
    private fun codeOf(text: String) = text.lines()
        .filterNot { it.trimStart().startsWith("*") || it.trimStart().startsWith("//") || it.trimStart().startsWith("/*") }
        .joinToString("\n")

    /** [code] with every comment and every string literal gone: a name only in prose, or inside a literal, is no reference. */
    private fun bareCode(code: String): String {
        val noLiterals = Regex("\"([^\"\\\\]|\\\\.)*\"").replace(code, "\"\"")
        val noBlockComments = Regex("(?s)/\\*.*?\\*/").replace(noLiterals, "")
        return noBlockComments.lines().joinToString("\n") { line -> line.substringBefore("//") }
    }

    private val page = codeOf(pageText)

    /** The page without comments or literals: what a claim about a REFERENCE is allowed to read. */
    private val pageBare = bareCode(pageText)

    /** The composable's own body — the ONE column the page draws into — from its signature to the next declaration. */
    private val shell = page.substringAfter("fun FinanzasDashboardScreen(").substringBefore("\nprivate fun ")

    /** The view the presenter hands this page, and the NAME its fields are referenced under. */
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
     * Every field of the presenter's view is REFERENCED by the page's code — the same reflection scan C4a's plan page is held
     * to, so a field added to the view later fails HERE instead of being silently forgotten. **A reference is not a drawing**:
     * only a device UI test could prove the pixels.
     */
    @Test fun everyFieldOfThePresentersViewIsReferencedByThePageSoAFieldAddedLaterCannotBeForgottenSilently() {
        for ((type, alias) in drawn) {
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
        val kinds = FinanzasPageView::class.java.declaredClasses
            .filter { FinanzasPageView::class.java.isAssignableFrom(it) }
            .map { it.simpleName }
            .toSet()
        assertEquals("every kind of view a dashboard page can be handed is scanned here", setOf("Message", "Rows"), kinds)
        for (part in listOf("view.title", "view.header", "view.rows", "view.note", "message.text", "message.severity")) {
            assertTrue("the page draws $part", pageBare.contains(part))
        }
        assertTrue("a Rows view is drawn by its own branch", page.contains("is FinanzasPageView.Rows ->"))
        assertTrue("a Message view is drawn by its own branch", page.contains("is FinanzasPageView.Message ->"))
    }

    @Test fun theDrawingComputesNoFigureAndLogsNothing() {
        for (forbidden in listOf("Double", "Float", "BigDecimal", "Clock", "Locale", "String.format", "NumberFormat", "toString()")) {
            assertFalse("$pagePath: $forbidden is not drawn or computed: the figure arrives written", Regex("\\b${Regex.escape(forbidden)}").containsMatchIn(page))
        }
        for (recomputed in listOf(".sum()", ".sumOf", ".count()", "Int.MAX", "Long.MIN")) {
            assertFalse("$pagePath: $recomputed recomputes a figure the view already carries", page.contains(recomputed))
        }
        for (call in listOf("Log.", "println", "printStackTrace", "Timber", "System.out", "System.err")) {
            assertFalse("$pagePath: the drawing never logs ($call)", pageText.contains(call))
        }
        assertFalse("$pagePath: no money or month is formatted here", page.contains("FinanzasFormat"))
        // Nothing of the answer is read: the page is handed the VIEW — never the dashboard's own type, never its label table,
        // never the presenter that built it and never the state the model keeps (S4, L6).
        for (answer in listOf(
            "FinanzasAnswer", "FinanzasReadState", "FinanzasReadModel", "FinanzasDashboardRows.of(", "FinanzasDashboardLabels",
            "FinanzasDashboard(", "FinanzasFormat",
        )) {
            assertFalse("$pagePath: the drawing never touches $answer", pageBare.contains(answer))
        }
        // The month is a value the page is handed and never one it works out: a parse would be a second validator.
        for (validated in listOf("FinanzasMonth.parse", ".trim(", ".padStart", ".replace(")) {
            assertFalse("$pagePath: the page never validates or reformats the month ($validated)", page.contains(validated))
        }
    }

    /**
     * S11, the central rule of this page: `plan.*` follows the server's clock and not the requested month, and the presenter
     * labels the block «el plan de ahora» and adds its own sentence when the two months differ. The drawing therefore draws the
     * rows' own labels and NEVER relabels, re-heads or re-titles that block: it has no access to the block at all.
     */
    @Test fun thePlanBlockIsDrawnFromTheLabelsThePresenterDecidedAndNeverRelabelledHere() {
        for (reached in listOf("planHeading", "planMonthDiffers", "planMonth", "FinanzasDashboardPlan")) {
            assertFalse("$pagePath: the plan block is the presenter's, never relabelled here ($reached)", pageBare.contains(reached))
        }
        // Every word the page draws is a field of the view it was handed: the title, the columns, a line's label and value, the
        // one note and a message's sentence. Nothing else here is a word of this drawing's own.
        for (word in listOf("view.title", "view.header", "line.label", "line.value", "view.note", "message.text")) {
            assertTrue("the page draws $word", pageBare.contains(word))
        }
    }

    @Test fun theDrawingKeepsNothingAcrossAPageAndNothingAcrossARotation() {
        for (kept in listOf("remember", "rememberSaveable", "mutableStateOf", "savedInstanceState", "Bundle", "putExtra", "Parcelize", "LocalClipboardManager")) {
            assertFalse("$pagePath: nothing of this drawing survives it, not even a remember: $kept", page.contains(kept))
        }
        for (kept in listOf("FinanzasReadModel", "FinanzasReadState", ".cache", "Cache", "SharedPreferences", "ViewModel", "LiveData")) {
            assertFalse("$pagePath: the drawing holds no state of its own: $kept", page.contains(kept))
        }
        for (clock in listOf("currentTimeMillis", "Instant", "LocalDate", "Calendar", "elapsedRealtime")) {
            assertFalse("$pagePath: the drawing asks no clock ($clock)", page.contains(clock))
        }
    }

    /**
     * S11: the dashboard CHOOSES its month, so the month field is drawn — the ONE the list pages already draw, reused as it is —
     * on top of the rows and above BOTH kinds of view: a `BadMonth` or a read on its way must never take away the way to choose
     * another month. The callback is not nullable, because there is no dashboard page without a month to choose.
     */
    @Test fun theMonthFieldIsDrawnOnTopThroughTheOneFieldAndNothingElseDrawsIt() {
        assertTrue(
            "one stateless composable over the view, the month it is about, the way to choose another and the way back",
            page.contains("fun FinanzasDashboardScreen(view: FinanzasPageView, month: FinanzasMonth?, onChooseMonth: (String) -> Unit, onBack: () -> Unit)"),
        )
        assertFalse("the dashboard always chooses its month, so its callback is never nullable", page.contains("((String) -> Unit)?"))
        assertEquals("the month field is drawn exactly once", 1, Regex("""\bFinanzasMonthField\(""").findAll(page).count())
        val fieldItem = Regex("""item\(key = ([A-Z_][A-Z0-9_]*)\)\s*\{\s*FinanzasMonthField\(month, onChooseMonth\)\s*}""").find(page)
        assertTrue("the one call is the content of a keyed item, handed the month and the callback", fieldItem != null)
        assertTrue(
            "the key is one named constant, a value a bundle could carry and no word of this file's own",
            Regex("""private const val ${fieldItem!!.groupValues[1]} = -?\d+""").containsMatchIn(page),
        )
        // The field is above everything the page has to say: the rows and the one sentence are emitted under it.
        val fieldAt = page.indexOf("FinanzasMonthField(month, onChooseMonth)")
        assertTrue("the field comes before the rows", fieldAt in 0 until page.indexOf("items(view.rows)"))
        assertTrue("the field is emitted by the one column, not inside either kind of view", fieldAt < page.indexOf("private fun LazyListScope.sentenceOf("))
        // It is drawn whether or not the month is there: the page never hides the control that would choose it.
        assertFalse("the field is never behind a null check of its own", shell.contains("onChooseMonth != null"))
        // No month carries a default here: the month the page asks about is handed in by the host and never assumed.
        assertFalse("$pagePath: no parameter carries a default month", Regex("""month\s*:\s*[^,)]*=""").containsMatchIn(page))
        assertTrue("the title is the presenter's, drawn by the app's own bar", page.contains("ScreenTitle(title, onBack)"))
    }

    @Test fun theDrawingTakesValuesAndCallbacksOnlyNeverTheModelAndNeverAnAndroidResource() {
        for (forbidden in listOf("AppModel", "FinanzasRead", "android.content.res", "Resources", "LocalContext", "Context", "getString", "stringResource", "Modifier.composed")) {
            assertFalse("$pagePath: takes no $forbidden: the host owns the model and the catalogue", page.contains(forbidden))
        }
    }

    @Test fun everyWordOnTheDrawingIsTheViewsOrTheCatalogue() {
        assertEquals("$pagePath: no word is typed into the drawing", emptyList<String>(), letteredLiterals(page))
        assertTrue("the back chrome is the app's own bar", page.contains("ScreenTitle("))
        assertTrue("a severity is drawn with the app's palette", page.contains("StatusPalette."))
        assertTrue("and its sentence in the app's own tokens", page.contains("tokens()"))
        assertTrue("a line's tone is the app's palette too", page.contains("FinanzasTone."))
    }

    @Test fun aLongDashboardScrollsAndUsesTheAppsDesignSystemInsteadOfInventingOne() {
        assertTrue("a dashboard of many rows scrolls, it is not made to fit", page.contains("LazyColumn("))
        for (reused in listOf("TypeScale.", "Spacing.", "Panel(")) {
            assertTrue("the page reuses the app's design system: $reused", page.contains(reused))
        }
        assertTrue("the rows are lazy items, not one composable column", page.contains("items(view.rows)"))
        assertEquals("the page draws ONE LazyColumn, whatever kind of view it is handed", 1, Regex("""\bLazyColumn\(""").findAll(page).count())
        assertTrue("the one column is the shell's", shell.contains("LazyColumn("))
        for (part in listOf("LazyListScope.panelsOf(", "LazyListScope.sentenceOf(")) {
            assertTrue("the page's own items are emitted into that one column: $part", page.contains(part))
        }
        assertTrue("the page draws the one note it was handed", pageBare.contains("view.note"))
    }
}
