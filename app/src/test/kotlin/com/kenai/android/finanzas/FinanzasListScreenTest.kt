package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasPageLine
import com.kenai.android.core.FinanzasPageRow
import com.kenai.android.core.FinanzasPageView
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 T5, C3b1 (S1, S2, S3, S9, S11): the three LIST pages are DRAWN from the view they are handed, and nothing is decided
 * in the drawing; the month they are about is chosen through ONE reusable field that movimientos and the dashboard share.
 *
 * There is no Robolectric and no `androidTest` in this app, so Compose cannot run in a JVM test: this class reads the SOURCE,
 * the way the repo's other UI guards do (`FinanzasSecretsTest`, `FinanzasNavigationTest`, `NeutralSpanishTest`). **A source scan
 * cannot compose, lay out or recompose anything**, so every claim below is a claim about the code and no larger than that.
 *
 * What it proves is the half a JVM can prove — that every field of every view it can be handed is REFERENCED by the page's
 * code (comments and string literals removed first; the fields are read by REFLECTION, so a field added later fails HERE instead
 * of being silently forgotten — but a reference is not a drawing), that the page is ONE scrolling column with ONE keyed
 * month-field item so the composition holding the typed text is the same one across a Rows/Message switch (R3-001), that no
 * figure is computed, kept or logged, that nothing is remembered across a rotation, that no word is typed into the drawing, that
 * the field hands the typed text over AS IT IS, and that a page that does not choose a month cannot draw the field.
 *
 * **What no test here proves:** that the text really survives a Rows→Message switch, or a scroll out of the viewport. Only a
 * Compose UI test on a device (or Robolectric with Compose, which this app has neither of) could observe the field keeping its
 * characters; the structural claims below are the proxy for it. Layout, scrolling, focus, the keyboard and an IME that appends a
 * space, the TalkBack order, glyph rendering, rotation and a page that does not fit a small screen are equally unprovable here.
 */
class FinanzasListScreenTest {
    private val pagePath = "src/main/kotlin/com/kenai/android/ui/FinanzasListScreen.kt"
    private val fieldPath = "src/main/kotlin/com/kenai/android/ui/FinanzasMonthField.kt"

    private val pageText = File(pagePath).readText()
    private val fieldText = File(fieldPath).readText()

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
    private val field = codeOf(fieldText)

    /** The page without comments or literals: what a claim about a REFERENCE is allowed to read. */
    private val pageBare = bareCode(pageText)

    /** The shell composable's own body — the ONE column every kind of view is drawn into — from its signature to the next one. */
    private val shell = page.substringAfter("fun FinanzasListScreen(").substringBefore("\nprivate fun ")

    /** The two drawing files of this unit, named so a failure says which one it is about. */
    private val sources = listOf(pagePath to (pageText to page), fieldPath to (fieldText to field))

    /**
     * The view a page can be handed, and the NAME its fields are referenced under in the file: one entry per kind, so a field
     * read by reflection is traced to a property access (`view.title`, `line.tone`, `row.lines` …) — a REFERENCE, not a drawing.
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
     * Every field of every kind of view is REFERENCED by the page's code. **Not drawn** (advisory R2-001): a field read and then
     * discarded, used only in a condition, or reached through another property satisfies it just the same, because a source scan
     * cannot see a frame. What it does kill is a field named only in a comment or inside a string literal, which is why the
     * search runs on [pageBare]. A device UI test remains the only thing that could prove the drawing.
     */
    @Test fun everyFieldOfEveryViewIsReferencedByThePageSoAFieldAddedLaterCannotBeForgottenSilently() {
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
        // Both kinds of view are scanned. A third one added to the sealed interface has to grow this table in the same
        // commit, so it cannot arrive on a page nobody draws.
        val kinds = FinanzasPageView::class.java.declaredClasses
            .filter { FinanzasPageView::class.java.isAssignableFrom(it) }
            .map { it.simpleName }
            .toSet()
        assertEquals("every kind of view a page can be handed is scanned here", setOf("Message", "Rows"), kinds)
    }

    @Test fun theDrawingComputesNoFigureAndLogsNothing() {
        for ((path, texts) in sources) {
            val code = texts.second
            for (forbidden in listOf("Double", "Float", "BigDecimal", "Clock", "Locale", "String.format", "NumberFormat", "toString()")) {
                assertFalse("$path: $forbidden is not drawn or computed: the figure arrives written", Regex("\\b${Regex.escape(forbidden)}").containsMatchIn(code))
            }
            // No count, no sum, no division: every number drawn came from the view (S3, S4, S9).
            for (recomputed in listOf(".sum()", ".sumOf", ".count()", "Int.MAX", "Long.MIN")) {
                assertFalse("$path: $recomputed recomputes a figure the view already carries", code.contains(recomputed))
            }
            // Nothing of what is drawn is said twice somewhere else: no log, no console, no crash dump.
            for (call in listOf("Log.", "println", "printStackTrace", "Timber", "System.out", "System.err")) {
                assertFalse("$path: the drawing never logs ($call)", texts.first.contains(call))
            }
            // And no figure is ever formatted here, by either file.
            assertFalse("$path: no money or month is formatted here", code.contains("FinanzasFormat"))
        }
    }

    @Test fun theDrawingKeepsNothingAcrossAPageAndNothingAcrossARotation() {
        for ((path, texts) in sources) {
            val code = texts.second
            for (kept in listOf("rememberSaveable", "savedInstanceState", "Bundle", "putExtra", "Parcelize", "LocalClipboardManager")) {
                assertFalse("$path: nothing of this drawing survives it: $kept", code.contains(kept))
            }
            for (kept in listOf("FinanzasReadModel", "FinanzasReadState", ".cache", "Cache", "SharedPreferences")) {
                assertFalse("$path: the drawing holds no state of its own: $kept", code.contains(kept))
            }
        }
        // The page holds no state at all — it draws what it is handed — and the ONE value the field holds is a plain
        // remember keyed on the month, so a new month re-seeds it and a rotation takes it with it.
        assertFalse("the page holds no state of its own", page.contains("mutableStateOf"))
        assertTrue("the typed month is a plain remember seeded from the month", field.contains("remember(month) { mutableStateOf(month?.value.orEmpty()) }"))
    }

    @Test fun theDrawingTakesValuesAndCallbacksOnlyNeverTheModelAndNeverAnAndroidResource() {
        assertTrue(
            "one stateless composable over the view, the month it is about, the way to choose another and the way back",
            page.contains("fun FinanzasListScreen(view: FinanzasPageView, month: FinanzasMonth?, onChooseMonth: ((String) -> Unit)?, onBack: () -> Unit)"),
        )
        assertTrue(
            "a page that does not choose a month is a null callback, so the page never invents a control",
            page.contains("onChooseMonth: ((String) -> Unit)?"),
        )
        assertTrue(
            "the field is one reusable composable the dashboard can draw too",
            field.contains("fun FinanzasMonthField(month: FinanzasMonth?, onChooseMonth: (String) -> Unit)"),
        )
        for ((path, texts) in sources) {
            val code = texts.second
            for (forbidden in listOf("AppModel", "FinanzasRead", "android.content.res", "Resources", "LocalContext", "Context", "getString", "Modifier.composed")) {
                assertFalse("$path: takes no $forbidden: C3b2 owns the model and the labels", code.contains(forbidden))
            }
        }
        // Neither file carries a month default: the month a page is about is handed in, never assumed.
        for ((path, texts) in sources) {
            assertFalse("$path: no month carries a default", Regex("""month\s*:\s*[^,)]*=""").containsMatchIn(texts.second))
        }
    }

    @Test fun everyWordOnTheDrawingIsTheViewsOrTheCatalogue() {
        // The literal check the adapters use: after the comments are gone, a string literal with a LETTER in it is a word
        // typed into the drawing — the view's words and the catalogue's are not typed here.
        for ((path, texts) in sources) {
            assertEquals("$path: no word is typed into the drawing", emptyList<String>(), letteredLiterals(texts.second))
        }
        // The chrome it does not type: the bar's back button is the app's own, the severity's colour is the palette's, and the
        // field's two words are resource ids.
        assertTrue("the back chrome is the app's own bar", page.contains("ScreenTitle("))
        assertTrue("a severity is drawn with the app's palette", page.contains("StatusPalette."))
        assertTrue("and its sentence in the app's own tokens", page.contains("tokens()"))
        assertTrue("the field's label is the catalogue's", field.contains("stringResource(R.string.finanzas_month_hint)"))
        assertTrue("and its button too", field.contains("stringResource(R.string.finanzas_month_choose)"))
    }

    @Test fun aLongPageScrollsAndUsesTheAppsDesignSystemInsteadOfInventingOne() {
        assertTrue("a month of rows scrolls, it is not made to fit", page.contains("LazyColumn("))
        for (reused in listOf("TypeScale.", "Spacing.", "Panel(")) {
            assertTrue("the page reuses the app's design system: $reused", page.contains(reused))
        }
        // Rows are drawn lazily, one item per row: a page of hundreds of movements keeps the whole table off the heap.
        assertTrue("the rows are lazy items, not one composable column", page.contains("items(view.rows)"))
        // The field is drawn with the app's own controls and tokens, exactly as the connect page draws its fields.
        for (reused in listOf("OutlinedTextField(", "PillButton(", "OutlinedTextFieldDefaults.colors(", "tokens()", "Spacing.")) {
            assertTrue("the month field reuses the app's design system: $reused", field.contains(reused))
        }
    }

    @Test fun theFieldHandsTheTypedTextOverAsItIsAndNeverValidatesIt() {
        // The model is the only validator (a typed «2026-3» answers BadMonth, which the view already says): the field passes
        // the characters on untouched, so nothing here can turn a valid month into a different one. The forbidden list is read
        // FIRST, so a field that started parsing the text is named as what it is instead of being called «not handed over».
        for (forbidden in listOf(
            "FinanzasMonth.parse", "FinanzasMonth.value", ".trim(", ".replace(", ".filter", ".substring", ".take(", ".padStart",
            ".uppercase", ".lowercase", "Regex(", "isNotEmpty()", "isEmpty()", "matches(",
        )) {
            assertFalse("the field never validates or reformats the month: $forbidden", field.contains(forbidden))
        }
        assertTrue("the button hands over exactly what was typed", field.contains("onChooseMonth(typed)"))
        // The month it is seeded from is the one it was handed, and nothing else is read from it.
        assertEquals("the seed is the month's own text, or nothing", 1, Regex("""month\?\.value""").findAll(field).count())
        // It is not a secret: the connect page's password treatment does not come with the field.
        assertFalse("the month is not a secret", field.contains("PasswordVisualTransformation"))
        for (forbidden in listOf("secret = true", "KeyboardType.Password")) {
            assertFalse("and it is not typed as one: $forbidden", field.contains(forbidden))
        }
    }

    /**
     * The month field is ONE slot of ONE column, and that is the whole fix for R3-001 (review review-5ef0ee6ba3b49883). It used
     * to be drawn once by the Rows column and once by the Message column, so every Rows→Message switch (a mistyped month answers
     * a bad-month sentence; every read passes through its progress sentence) replaced the composition holding the typed text and
     * `remember(month)` re-seeded it from a month that had not changed. **A source scan cannot prove the text is kept** — only a
     * Compose UI test on a device could — so what is proven here is the structure that lets Compose keep it: one column, one
     * field item, one key.
     */
    @Test fun theMonthFieldIsOneKeyedItemOfOneColumnSoATypedMonthIsNotRecomposedAwayByTheViewAroundIt() {
        assertEquals(
            "the page draws ONE LazyColumn, whatever kind of view it is handed",
            1, Regex("""\bLazyColumn\(""").findAll(page).count(),
        )
        assertEquals("the month field is drawn exactly once in the file", 1, Regex("""\bFinanzasMonthField\(""").findAll(page).count())
        val fieldItem = Regex("""item\(\s*key\s*=\s*([A-Za-z_][A-Za-z0-9_.]*)\s*\)\s*\{\s*FinanzasMonthField\(""").find(page)
        assertTrue("the one call is the content of an item carrying an explicit, stable key", fieldItem != null)
        val keyName = fieldItem!!.groupValues[1]
        // The key is a saveable value and not a word typed into the drawing (this file types none, see the words test): a
        // String key would be a lettered literal here, a named Int constant is not one. And it is ONE name, so the two kinds
        // of view cannot drift into two slots.
        assertTrue(
            "the key is one named constant, a value a bundle could carry and no word of this file's own",
            Regex("""private const val $keyName = -?\d+""").containsMatchIn(page),
        )
        assertEquals("and one name is used, not a literal in the item", 1, Regex("""item\(key = $keyName\)""").findAll(page).count())
        // The shell's column holds the heading, then the field (one item, behind the callback), then the page's own items.
        assertTrue("the one column is the shell's: the page's own parts emit items into it", shell.contains("LazyColumn("))
        assertTrue(
            "the field's item comes before the page's own items",
            shell.indexOf("FinanzasMonthField(") in 0 until shell.indexOf("rowsOf("),
        )
        for (part in listOf("LazyListScope.rowsOf(", "LazyListScope.messageOf(")) {
            assertTrue("the page's own items are emitted into that one column: $part", page.contains(part))
        }
        // Structure, never saved state: the typed text stays a plain remember inside the field (S8, Q8).
        for ((path, texts) in sources) {
            assertFalse("$path: the typed text is never saved: rememberSaveable", texts.second.contains("rememberSaveable"))
        }
    }

    @Test fun thePageDrawsTheFieldOnlyWhenAPageChoosesItsMonth() {
        // S11/Q10: movimientos AND the dashboard choose the month, meses and categorias do not. The field is drawn from the
        // callback the page was handed, under a null check, and nowhere else, so a null callback draws no field at all. The
        // direct `FinanzasMonthField(month, onChooseMonth)` this test used to forbid is now that call, behind the check: the
        // guarantee is the same one, written the way ONE column has to write it, and it is asserted as such.
        assertTrue(
            "the one field is inside the null check, so a page that chooses no month has none",
            Regex(
                """(?s)if\s*\(\s*onChooseMonth\s*!=\s*null\s*\)\s*item\(key = [A-Z_]+\)\s*\{\s*FinanzasMonthField\(month, onChooseMonth\)\s*}""",
            ).containsMatchIn(shell),
        )
        // Only that one call exists — no second path, nullable or not, can draw the field without the callback.
        assertEquals("the field is handed the callback, and nothing else draws it", 1, Regex("""\bFinanzasMonthField\(""").findAll(page).count())
        // Above the rows: a page that cannot show rows (a bad month, a read on its way) still offers the way to choose another.
        val fieldAt = page.indexOf("FinanzasMonthField(month, ")
        assertTrue("the field comes before the rows", fieldAt in 0 until page.indexOf("items(view.rows)"))
        // And a page whose view is a sentence only — a BadMonth, a read on its way — is drawn under that same field item,
        // because the field is emitted by the one column and not inside either kind of page.
        assertTrue("the sentence page's items are emitted into the one column too", page.contains("LazyListScope.messageOf("))
        assertTrue("and the field is not one of them", fieldAt < page.indexOf("private fun LazyListScope.messageOf("))
    }

    @Test
    fun theCatalogueHasTheFieldWordsInBothLanguages() {
        // The two keys of the field, in the source of truth and in both languages, with the words the owner reads.
        val expected = mapOf(
            "../i18n/app-strings.es.json" to (mapOf("finanzas_month_hint" to "Mes (AAAA-MM)", "finanzas_month_choose" to "Ver el mes")),
            "../i18n/app-strings.json" to (mapOf("finanzas_month_hint" to "Month (YYYY-MM)", "finanzas_month_choose" to "Show month")),
        )
        for ((path, words) in expected) {
            val strings = JSONObject(File(path).readText()).getJSONObject("strings")
            for ((key, word) in words) {
                assertTrue("$path has $key", strings.has(key))
                assertEquals("$path: $key says what the owner reads", word, strings.getString(key))
                assertFalse("$path: $key substitutes nothing", strings.getString(key).contains("%"))
            }
        }
        // And the component draws those two keys and no other word of its own.
        assertEquals("the field names the catalogue twice and nothing else", 2, Regex("""R\.string\.finanzas_month_""").findAll(field).count())
    }
}
