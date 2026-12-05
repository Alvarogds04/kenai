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
 * the way the repo's other UI guards do (`FinanzasSecretsTest`, `FinanzasNavigationTest`, `NeutralSpanishTest`). What it proves
 * is the half a JVM can prove — that the page draws every field of every view it can be handed (the fields are read by
 * REFLECTION, so a field added to the view later fails HERE instead of being silently not drawn), that no figure is computed,
 * kept or logged, that nothing is remembered across a rotation, that no word is typed into the drawing (the field's two words
 * are the catalogue's and this class reads them from it), that the field hands the typed text over AS IT IS instead of
 * validating it, and that a page that does not choose a month cannot draw the field. What it cannot prove — layout, scrolling,
 * recomposition, focus and the keyboard, an IME that appends a space, the TalkBack order, glyph rendering, rotation, a page
 * that does not fit a small screen — is named in the unit's report and stays UNVERIFIED on device.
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

    private val page = codeOf(pageText)
    private val field = codeOf(fieldText)

    /** The two drawing files of this unit, named so a failure says which one it is about. */
    private val sources = listOf(pagePath to (pageText to page), fieldPath to (fieldText to field))

    /**
     * The view a page can be handed, and the NAME its fields are drawn under in the file: one entry per kind, so a field read
     * by reflection is traced to the property access the page really draws (`view.title`, `line.tone`, `row.lines` …).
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

    @Test fun everyFieldOfEveryViewIsDrawnSoAFieldAddedLaterCannotBeForgottenSilently() {
        for ((type, alias) in drawn) {
            // The Compose compiler adds a `$stable` field to a stable data class; a Kotlin property cannot carry a `$`, so the
            // fields the page has to draw are exactly its plain identifiers.
            val fields = type.declaredFields.filterNot { it.isSynthetic }.map { it.name }
                .filter { name -> !name.contains('$') && Character.isJavaIdentifierStart(name.first()) }.sorted()
            assertTrue("$type carries the fields the page has to draw", fields.isNotEmpty())
            for (name in fields) {
                assertTrue(
                    "$type.$name is not drawn: the page draws every field of the view it is handed, as «$alias.$name»",
                    page.contains("$alias.$name"),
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

    @Test fun thePageDrawsTheFieldOnlyWhenAPageChoosesItsMonth() {
        // S11/Q10: movimientos AND the dashboard choose the month, meses and categorias do not. The page must therefore draw
        // the control through the callback it was handed and never on its own, so a null callback draws no field at all.
        assertEquals(
            "the field is drawn once in each kind of page, and only behind the callback",
            2, Regex("""onChooseMonth\?\.let \{""").findAll(page).count(),
        )
        assertEquals("and it is the same reusable field each time", 2, Regex("""FinanzasMonthField\(month, """).findAll(page).count())
        assertFalse("no page draws the field without being told to", page.contains("FinanzasMonthField(month, onChooseMonth)"))
        // Above the rows: a page that cannot show rows (a bad month, a read on its way) still offers the way to choose another.
        val fieldAt = page.indexOf("FinanzasMonthField(month, ")
        assertTrue("the field comes before the rows", fieldAt in 0 until page.indexOf("items(view.rows)"))
        // And a page whose view is a sentence only — a BadMonth, a read on its way — draws it above that sentence.
        val messageAt = page.indexOf("private fun MessagePage(")
        assertTrue("the message page is where the page is drawn", messageAt > 0)
        assertTrue("and it draws the field as well", page.indexOf("FinanzasMonthField(month, ", messageAt) > messageAt)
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
