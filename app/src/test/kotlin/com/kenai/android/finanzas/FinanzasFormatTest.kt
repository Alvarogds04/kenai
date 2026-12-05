package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasCapSource
import com.kenai.android.core.FinanzasDashboardDecode
import com.kenai.android.core.FinanzasDashboardMonthSource
import com.kenai.android.core.FinanzasDecode
import com.kenai.android.core.FinanzasFormat
import com.kenai.android.core.FinanzasKind
import com.kenai.android.core.FinanzasMovement
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasPlanDecode
import com.kenai.android.core.FinanzasPlanMonthSource
import com.kenai.android.core.FinanzasProgressStatus
import com.kenai.android.core.FinanzasRowStatus
import com.kenai.android.core.FinanzasTier
import com.kenai.android.core.FinanzasVerdict
import com.kenai.android.core.FinanzasWords
import java.io.File
import java.util.Locale
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 T4 (S1, S2, S5, S10, S11): what a page may DRAW of a figure the decoders already returned — the money in euros, the
 * sign said with a word, and the unknown word for what the answer did not carry. Nothing here recomputes a figure (S4): the
 * values below are the samples' own (`movimientos-mes.json`, `meses.json`, `plan.json`, `dashboard.json`) or a boundary a
 * figure cannot leave; the strings pinned are the whole contract of the formatter, both languages, never a regex.
 *
 * [W] is the detector for a swapped or hard-coded word: every word is unique, none of them is a word any locale would
 * produce, and every test names the one it expects.
 */
class FinanzasFormatTest {
    private class FakeWords : FinanzasWords {
        override val unknown = "W-unknown"
        override val expense = "W-expense"
        override val income = "W-income"
        override val transfer = "W-transfer"
        override val investment = "W-investment"
        override val statusConfirmed = "W-confirmed"
        override val statusSuggested = "W-suggested"
        override val statusUncategorised = "W-uncategorised"
        override val tierEssential = "W-essential"
        override val tierFlexible = "W-flexible"
        override val tierPrescindible = "W-prescindible"
        override val capProposed = "W-proposed"
        override val capChosen = "W-chosen"
        override val verdictPositive = "W-positive"
        override val verdictNegative = "W-negative"
        override val progressWithin = "W-within"
        override val progressPace = "W-pace"
        override val progressOver = "W-over"
        override val monthExplicit = "W-month-explicit"
        override val monthMeta = "W-month-meta"
        override val monthDefault = "W-month-default"
        override val accountCuenta = "W-account-cuenta"
        override val noMovements = "W-empty-month"
        override val noMonths = "W-empty-list"
    }

    private val W = FakeWords()
    private val es: Locale = Locale.forLanguageTag("es")
    private val en: Locale = Locale.ENGLISH

    /** The contract's minus: U+2212. Written as an escape so no keypress hyphen can hide in these expectations. */
    private val minus = "\u2212"

    private fun text(cents: Long?, locale: Locale = es): String = FinanzasFormat.money(cents, locale, W).text

    private fun figure(cents: Long?, locale: Locale = es): FinanzasFormat.Figure = FinanzasFormat.money(cents, locale, W)

    private fun row(name: String): JSONObject = JSONObject(Fixtures.text(name)).getJSONObject("data")

    private fun movement(
        cents: Long,
        internal: Boolean = false,
        status: FinanzasRowStatus = FinanzasRowStatus.Confirmada,
    ): FinanzasMovement = FinanzasMovement(
        id = 1L,
        date = "2026-03-01",
        concept = "Fila de ejemplo",
        amountCents = cents,
        status = status,
        isInternal = internal,
        bank = null,
        accountName = null,
        accountKind = null,
        balanceCents = null,
        categoryId = null,
        categoryName = null,
        categoryKind = null,
        groupKey = null,
    )

    // ── Money, both languages ───────────────────────────────────────────────────────────────────────

    @Test fun spanishGroupsWithADotAndDecimalsWithAComma() {
        assertEquals("0,00 €", text(0))
        assertEquals("0,05 €", text(5))
        assertEquals("0,99 €", text(99))
        assertEquals("1,00 €", text(100))
        assertEquals("1,01 €", text(101))
        assertEquals("12,34 €", text(1234))
        assertEquals("1.234,56 €", text(123456))
        assertEquals("1.234.567,89 €", text(123456789))
        assertEquals("1.000.000.000,01 €", text(100_000_000_001))
        // The document's own example for the sample's `-1234` (T4's line): the sign the cents carry, U+2212 in front.
        assertEquals("${minus}12,34 €", text(-1234))
        assertEquals("${minus}1.234,56 €", text(-123456))
    }

    @Test fun englishGroupsWithACommaAndDecimalsWithADot() {
        assertEquals("0.00 €", text(0, en))
        assertEquals("0.05 €", text(5, en))
        assertEquals("0.99 €", text(99, en))
        assertEquals("1.00 €", text(100, en))
        assertEquals("1.01 €", text(101, en))
        assertEquals("1,234.56 €", text(123456, en))
        assertEquals("1,234,567.89 €", text(123456789, en))
        assertEquals("${minus}12.34 €", text(-1234, en))
        assertEquals("${minus}1,234.56 €", text(-123456, en))
        // The two languages are two strings, never one string with a swapped character.
        assertNotEquals(text(123456789, en), text(123456789, es))
    }

    @Test fun theLargestFigureIsDrawnToTheLastCentAndTheUnreadableExtremeIsNot() {
        // Long.MAX_VALUE is the largest figure this app draws, and it is exact: no `abs`, no `Double`, no clipping.
        assertEquals("92.233.720.368.547.758,07 €", text(Long.MAX_VALUE))
        assertEquals("92,233,720,368,547,758.07 €", text(Long.MAX_VALUE, en))
        assertEquals("${minus}92.233.720.368.547.758,07 €", text(-Long.MAX_VALUE))
        assertEquals("${minus}92,233,720,368,547,758.07 €", text(-Long.MAX_VALUE, en))
        // |Long.MIN_VALUE| is one past Long.MAX_VALUE: it cannot be carried, and no real account holds 9.2e18 cents, so it is
        // the UNKNOWN case — the owner sees the word, never a made-up figure and never a digit of it.
        val unreadable = figure(Long.MIN_VALUE)
        assertTrue("Long.MIN_VALUE is not a figure: it is the unknown case", unreadable is FinanzasFormat.Figure.Unknown)
        assertEquals(W.unknown, unreadable.text)
        assertTrue("no digit of an unreadable figure is ever printed", unreadable.text.none { it.isDigit() })
        assertTrue("nor in English", text(Long.MIN_VALUE, en).none { it.isDigit() })
        // The same rule for a row: a movement whose amount cannot be read says the unknown word, and its sign word still shows.
        assertTrue("an unreadable amount prints no digit", FinanzasFormat.movementAmount(movement(Long.MIN_VALUE), es, W).text.none { it.isDigit() })
        assertEquals(W.unknown, FinanzasFormat.movementAmount(movement(Long.MIN_VALUE), es, W).text)
    }

    @Test fun aFigureBiggerThanADoubleCanHoldIsStillExact() {
        // 2^53 + 1 cents. In `Double` the last cent is gone (the nearest value is …409,921875), so a floating-point formatter
        // answers ,92 here; integer arithmetic answers ,93.
        assertEquals("90.071.992.547.409,93 €", text(9007199254740993))
        assertEquals("90,071,992,547,409.93 €", text(9007199254740993, en))
    }

    // ── Absence is a type, never a zero ─────────────────────────────────────────────────────────────

    @Test fun anAbsentFigureIsTheUnknownWordAndNeverZero() {
        val absent = figure(null)
        assertTrue("a null figure is the unknown case, not a Shown one", absent is FinanzasFormat.Figure.Unknown)
        assertEquals(W.unknown, absent.text)
        assertNotEquals("a null figure is never 0", text(0), absent.text)
        assertNotEquals("a null figure is never an empty string", "", absent.text)
        assertTrue("a null figure is never a dash that could read as zero", absent.text.none { it == '\u2212' } && absent.text != "-" && absent.text != "\u2014")
        // A real zero is Shown: the answer said 0, and that is a figure.
        assertTrue(figure(0) is FinanzasFormat.Figure.Shown)
    }

    @Test fun theSampleRowsCarryTheirOwnAbsenceWhereTheAnswerDoes() {
        val rows = requireNotNull(FinanzasDecode.movements(row("movimientos-mes.json"))).movements
        val buy = rows.single { it.id == 13L } // the uncategorised row: `balanceCents: null`
        assertTrue(FinanzasFormat.money(buy.balanceCents, es, W) is FinanzasFormat.Figure.Unknown)
        assertEquals("${minus}12,34 €", FinanzasFormat.money(buy.amountCents, es, W).text)
        val home = rows.single { it.id == 11L } // `balanceCents: 456100`, a real figure
        assertEquals("4.561,00 €", FinanzasFormat.money(home.balanceCents, es, W).text)
    }

    // ── The sign is said with a word (S1, S10) ─────────────────────────────────────────────────────

    @Test fun everySampleMovementSaysItsSignWithTheRightWord() {
        val rows = requireNotNull(FinanzasDecode.movements(row("movimientos-mes.json"))).movements
        // Every row of the sample, newest first, as the page must draw it: the word says the sign — except on the traspaso,
        // whose word names no direction, so its own minus is kept (R3-001).
        val expected = mapOf(
            16L to ("95,00 €" to W.expense),
            15L to ("150,00 €" to W.expense),
            14L to ("85,00 €" to W.expense),
            13L to ("12,34 €" to W.expense),
            12L to ("${minus}500,00 €" to W.transfer),
            11L to ("700,00 €" to W.expense),
            10L to ("2.500,00 €" to W.income),
        )
        for (movement in rows) {
            val drawn = FinanzasFormat.movementAmount(movement, es, W)
            assertEquals("text of ${movement.id}", expected.getValue(movement.id).first, drawn.text)
            assertEquals("word of ${movement.id}", expected.getValue(movement.id).second, drawn.word)
            if (movement.isInternal) {
                assertTrue("the traspaso ${movement.id} keeps the minus its cents carry", drawn.text.startsWith(minus))
            } else {
                assertTrue("no minus in ${movement.id}: the word carries it", drawn.text.none { it == minus[0] || it == '-' })
            }
        }
    }

    @Test fun anInternalMovementIsATraspasoWhateverItsSignAndTheSignIsItsDirection() {
        val out = FinanzasFormat.movementAmount(movement(-50000, internal = true), es, W)
        val incoming = FinanzasFormat.movementAmount(movement(50000, internal = true), es, W)
        // R3-001: «traspaso» names no direction of its own, so the sign the cents carry IS the direction, drawn exactly as
        // `money()` draws it — and the two transfers are therefore two texts, never the same one twice.
        assertEquals("${minus}500,00 €", out.text)
        assertEquals("500,00 €", incoming.text)
        assertEquals("0,00 €", FinanzasFormat.movementAmount(movement(0, internal = true), es, W).text)
        assertEquals("${minus}500.00 €", FinanzasFormat.movementAmount(movement(-50000, internal = true), en, W).text)
        assertEquals("500.00 €", FinanzasFormat.movementAmount(movement(50000, internal = true), en, W).text)
        assertEquals("0.00 €", FinanzasFormat.movementAmount(movement(0, internal = true), en, W).text)
        assertEquals(W.transfer, out.word)
        assertEquals("one word, two directions: the text must tell them apart", W.transfer, incoming.word)
        assertNotEquals("an outgoing and an incoming transfer are not the same amount", out.text, incoming.text)
        // The flag and the status each say it on their own; the sample carries both on the same row.
        val byStatus = FinanzasFormat.movementAmount(movement(-50000, status = FinanzasRowStatus.Interno), es, W)
        assertEquals(W.transfer, byStatus.word)
        assertEquals("${minus}500,00 €", byStatus.text)
        // And nothing else becomes a traspaso, nor gains a minus: a plain row's word carries its direction.
        val expense = FinanzasFormat.movementAmount(movement(-50000), es, W)
        assertEquals(W.expense, expense.word)
        assertEquals("500,00 €", expense.text)
        assertEquals(W.income, FinanzasFormat.movementAmount(movement(250000), es, W).word)
        // An internal row whose amount cannot be read is the unknown word, with no digit of it and no invented sign.
        val unreadable = FinanzasFormat.movementAmount(movement(Long.MIN_VALUE, internal = true), es, W)
        assertEquals(W.unknown, unreadable.text)
        assertTrue("no digit of an unreadable amount", unreadable.text.none { it.isDigit() })
    }

    @Test fun aMagnitudeIsNeverDrawnWithAMinusItDoesNotCarry() {
        // `/meses` answers expenses and income as POSITIVE magnitudes (S10), and `netCents` is what may be negative.
        val months = requireNotNull(FinanzasDecode.months(row("meses.json"))).months
        val march = months.single { it.month == "2026-03" }
        assertEquals(104234L, march.expenseCents)
        assertEquals("1.042,34 €", text(march.expenseCents))
        assertEquals("2.500,00 €", text(march.incomeCents))
        assertEquals("1.457,66 €", text(march.netCents))
        // A signed figure keeps the sign the bytes carry, and only that one.
        assertEquals("${minus}20,00 €", text(-2000))
        assertEquals("${minus}0,01 €", text(-1))
        assertEquals("${minus}1,00 €", text(-100))
        assertEquals("${minus}0,99 €", text(-99))
        for (month in months) assertTrue("no minus in a magnitude of ${month.month}", text(month.expenseCents).none { it == minus[0] })
    }

    @Test fun thePlanAndTheDashboardDrawTheFiguresTheAnswerCarries() {
        val plan = requireNotNull(FinanzasPlanDecode.plan(row("plan.json")))
        assertEquals(-2000L, plan.result.roomCents)
        assertEquals("${minus}20,00 €", text(plan.result.roomCents))
        assertEquals(FinanzasPlanMonthSource.Explicito, plan.monthSource)
        assertEquals(W.monthExplicit, FinanzasFormat.word(plan.monthSource, W))

        val dashboard = requireNotNull(FinanzasDashboardDecode.dashboard(row("dashboard.json")))
        // `cards[].limitCents` is always null (the schema stores no credit limit): «desconocido», never «0,00 €».
        assertTrue(FinanzasFormat.money(dashboard.cards[0].limitCents, es, W) is FinanzasFormat.Figure.Unknown)
        assertEquals("${minus}300,00 €", text(dashboard.cards[0].statementBalanceCents))
        assertEquals("600,00 €", text(dashboard.cards[0].declaredDebtCents))
        // A category line's `amountCents` is a magnitude; its `medianCents` is null when it has no history.
        val vivienda = dashboard.categories.lines.single { it.category == "Vivienda" }
        assertEquals("700,00 €", text(vivienda.amountCents))
        assertTrue(FinanzasFormat.money(vivienda.medianCents, es, W) is FinanzasFormat.Figure.Unknown)
        val ocio = dashboard.categories.lines.single { it.category == "Ocio" }
        assertEquals("60,00 €", text(ocio.medianCents))
        assertEquals("5.776,00 €", text(dashboard.headline.availableToSpendCents))
        assertEquals(W.monthExplicit, FinanzasFormat.word(dashboard.headline.monthSource, W))
        assertEquals(W.verdictPositive, FinanzasFormat.word(dashboard.headline.verdict, W))
        assertEquals(W.progressWithin, FinanzasFormat.word(dashboard.plan.progress.lines[0].status, W))
    }

    // ── Words: the app's own, never the bytes (L6, S5, S11) ────────────────────────────────────────

    @Test fun everyVocabularyMapsToItsOwnWordAndTheUnknownRawTextNeverLeaks() {
        val raw = FinanzasKind.Unknown("ZZRAWZZ")
        val drawn = listOf(
            FinanzasFormat.word(FinanzasKind.Expense, W),
            FinanzasFormat.word(FinanzasKind.Income, W),
            FinanzasFormat.word(FinanzasKind.Transfer, W),
            FinanzasFormat.word(FinanzasKind.Investment, W),
            FinanzasFormat.word(FinanzasRowStatus.Interno, W),
            FinanzasFormat.word(FinanzasRowStatus.Confirmada, W),
            FinanzasFormat.word(FinanzasRowStatus.Sugerida, W),
            FinanzasFormat.word(FinanzasRowStatus.SinCategoria, W),
            FinanzasFormat.word(FinanzasTier.Esencial, W),
            FinanzasFormat.word(FinanzasTier.Flexible, W),
            FinanzasFormat.word(FinanzasTier.Prescindible, W),
            FinanzasFormat.word(FinanzasCapSource.Propuesto, W),
            FinanzasFormat.word(FinanzasCapSource.Elegido, W),
            FinanzasFormat.word(FinanzasVerdict.Positive, W),
            FinanzasFormat.word(FinanzasVerdict.Negative, W),
            FinanzasFormat.word(FinanzasProgressStatus.Dentro, W),
            FinanzasFormat.word(FinanzasProgressStatus.Ritmo, W),
            FinanzasFormat.word(FinanzasProgressStatus.Pasado, W),
            FinanzasFormat.word(FinanzasPlanMonthSource.Explicito, W),
            FinanzasFormat.word(FinanzasPlanMonthSource.Meta, W),
            FinanzasFormat.word(FinanzasPlanMonthSource.Defecto, W),
            FinanzasFormat.word(FinanzasDashboardMonthSource.Explicit, W),
            FinanzasFormat.word(FinanzasDashboardMonthSource.Default, W),
        )
        assertEquals(
            listOf(
                "W-expense", "W-income", "W-transfer", "W-investment",
                "W-transfer", "W-confirmed", "W-suggested", "W-uncategorised",
                "W-essential", "W-flexible", "W-prescindible",
                "W-proposed", "W-chosen",
                "W-positive", "W-negative",
                "W-within", "W-pace", "W-over",
                "W-month-explicit", "W-month-meta", "W-month-default",
                "W-month-explicit", "W-month-default",
            ),
            drawn,
        )
        // Every function, fed the word this build does not know, answers the one app word — and nothing else.
        val unknown = listOf(
            FinanzasFormat.word(raw, W),
            FinanzasFormat.word(FinanzasRowStatus.Unknown("ZZRAWZZ"), W),
            FinanzasFormat.word(FinanzasTier.Unknown("ZZRAWZZ"), W),
            FinanzasFormat.word(FinanzasCapSource.Unknown("ZZRAWZZ"), W),
            FinanzasFormat.word(FinanzasVerdict.Unknown("ZZRAWZZ"), W),
            FinanzasFormat.word(FinanzasProgressStatus.Unknown("ZZRAWZZ"), W),
            FinanzasFormat.word(FinanzasPlanMonthSource.Unknown("ZZRAWZZ"), W),
            FinanzasFormat.word(FinanzasDashboardMonthSource.Unknown("ZZRAWZZ"), W),
            FinanzasFormat.accountKind("ZZRAWZZ", W),
            FinanzasFormat.accountKind(null, W),
            // An absent enum is the same unknown word as an unknown value, never a guess.
            FinanzasFormat.word(null as FinanzasTier?, W),
        )
        assertEquals(W.unknown, unknown.distinct().singleOrNull() ?: "the unknown answers are not one word: $unknown")
        assertTrue("a raw enum value reached a page: $unknown", unknown.none { it.contains("ZZRAWZZ") })
    }

    @Test fun anEmptyMonthAndAnEmptyListSayTheirOwnSentenceAndTheOtherPagesHaveNone() {
        // S2-der: `movements` empty with `total == 0` is «sin movimientos este mes», `months` empty is «sin meses»: a
        // sentence, never «0 movimientos» as if it were a count of nothing.
        assertEquals(W.noMovements, FinanzasFormat.emptyPage(FinanzasPage.MOVIMIENTOS, W))
        assertEquals(W.noMonths, FinanzasFormat.emptyPage(FinanzasPage.MESES, W))
        assertNotEquals(FinanzasFormat.emptyPage(FinanzasPage.MOVIMIENTOS, W), FinanzasFormat.emptyPage(FinanzasPage.MESES, W))
        for (page in listOf(FinanzasPage.MOVIMIENTOS, FinanzasPage.MESES)) {
            val sentence = requireNotNull(FinanzasFormat.emptyPage(page, W))
            assertTrue("no count in $page: a zero would read as a figure", sentence.none { it.isDigit() })
            assertTrue("an empty sentence is drawn as $page: $sentence", sentence.isNotEmpty())
        }
        // The document gives the other three pages no empty sentence, and the app does not invent one.
        for (page in listOf(FinanzasPage.CATEGORIAS, FinanzasPage.PLAN, FinanzasPage.DASHBOARD)) {
            assertNull("no empty sentence for $page", FinanzasFormat.emptyPage(page, W))
        }
    }

    @Test fun noFigureIsFormattedOutsideTheFormatter() {
        // T4's own guard: ONE place formats a figure. The finanzas layer — every `Finanzas*.kt` file of the app plus every
        // file under ui/ that names finanzas — may hand figures to [FinanzasFormat] and draw the text it returns, but may not
        // format one itself: no NumberFormat/DecimalFormat, no String.format, no `.format(` on an amount, no `€` or U+2212
        // literal, no `/ 100`/`% 100` on cents. Comments are stripped first, so a KDoc may still say «0,00 €» and explain.
        val root = File("src/main/kotlin/com/kenai/android")
        assertTrue("the main sources are here: ${root.absolutePath}", root.isDirectory)
        val scanned = root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { it.name != "FinanzasFormat.kt" }
            .filter { it.name.startsWith("Finanzas") || (it.parentFile?.name == "ui" && it.readText().contains("Finanzas")) }
            .sortedBy { it.path }
            .toList()
        // Never vacuous: the decoders, the read model and the screens that will draw these figures are in the scan.
        for (expected in listOf("FinanzasReadModels.kt", "FinanzasPlanModels.kt", "FinanzasDashboardModels.kt", "FinanzasReadModel.kt")) {
            assertTrue("$expected is not in the scan: ${scanned.map { it.name }}", scanned.any { it.name == expected })
        }
        assertTrue("the scan is too small to mean anything: ${scanned.map { it.name }}", scanned.size >= 15)
        val forbidden = mapOf(
            "a number format of its own" to Regex("NumberFormat|DecimalFormat"),
            "a formatted string" to Regex("String\\.format|\\b(cents|euros|amount|balance|importe|saldo)\\w*\\.format\\("),
            "the euro written in place" to Regex("€"),
            "a minus written in place" to Regex("\\\\u2212"),
            "cents turned into euros by hand" to Regex("centsTo"),
            "cents divided by 100 by hand" to Regex("(?i)cent[^\\n]*[/%] ?100(?![0-9])"),
        )
        val found = mutableListOf<String>()
        for (file in scanned) {
            val code = file.readText()
                .replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
                .split("\n").joinToString("\n") { it.substringBefore("//") }
            for ((what, pattern) in forbidden) {
                pattern.find(code)?.let { found += "${file.path.removePrefix("src/main/kotlin/com/kenai/android/")}: $what → «${it.value}»" }
            }
        }
        assertEquals("${scanned.size} files scanned: ${scanned.map { it.name }}; a figure is formatted outside FinanzasFormat", emptyList<String>(), found)
    }

    @Test fun aFreeAccountKindIsNeverShownRaw() {
        // `accountKind` is free text: the samples carry only `cuenta`, so that is the one known word and everything else is
        // the app's unknown, never the server's string.
        assertEquals(W.accountCuenta, FinanzasFormat.accountKind("cuenta", W))
        assertEquals(W.unknown, FinanzasFormat.accountKind("Cuenta de ahorro", W))
        assertTrue(FinanzasFormat.accountKind("ZZRAWZZ", W).none { it.isDigit() })
    }

    @Test fun everyFigureIsNonEmptyForBothLanguagesAndAllTheWordsAreDistinct() {
        val all = listOf(0L, 5L, -5L, Long.MAX_VALUE, Long.MIN_VALUE).flatMap { listOf(text(it, es), text(it, en)) }
        assertTrue("an empty figure was drawn: $all", all.none { it.isEmpty() })
        val words = listOf(
            W.unknown, W.expense, W.income, W.transfer, W.investment, W.statusConfirmed, W.statusSuggested,
            W.statusUncategorised, W.tierEssential, W.tierFlexible, W.tierPrescindible, W.capProposed, W.capChosen,
            W.verdictPositive, W.verdictNegative, W.progressWithin, W.progressPace, W.progressOver, W.monthExplicit,
            W.monthMeta, W.monthDefault, W.accountCuenta, W.noMovements, W.noMonths,
        )
        assertEquals("the fake words are not a detector: two of them are the same", words.size, words.distinct().size)
    }
}
