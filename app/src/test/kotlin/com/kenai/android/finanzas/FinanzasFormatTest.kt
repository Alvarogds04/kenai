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
        override val accountCredito = "W-account-credito"
        override val accountPrepago = "W-account-prepago"
        override val accountDebito = "W-account-debito"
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

    private fun magnitude(cents: Long?, locale: Locale = es): FinanzasFormat.Figure = FinanzasFormat.magnitude(cents, locale, W)

    /** True when [value] draws no number at all: no digit of any script and not the contract's minus (U+2212). */
    private fun noNumber(value: String): Boolean =
        value.none { it.isDigit() } && value.none { it == FinanzasFormat.MINUS }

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

    // ── A magnitude is read as a magnitude, never as a signed figure ──────────────────────────────

    @Test fun aMagnitudeEqualsMoneyForANonNegativeFigureAndANegativeOneIsNeverDrawn() {
        // The samples' magnitudes: `/meses` answers `expenseCents` and `incomeCents` positive (S10).
        val months = requireNotNull(FinanzasDecode.months(row("meses.json"))).months
        val march = months.single { it.month == "2026-03" }
        assertEquals(104234L, march.expenseCents)
        assertEquals(250000L, march.incomeCents)
        assertEquals("1.042,34 €", magnitude(march.expenseCents).text)
        assertEquals("2.500,00 €", magnitude(march.incomeCents).text)
        // For a figure the contract says cannot be negative, `magnitude` IS `money`, character for character, in both languages.
        for (cents in listOf(march.expenseCents, march.incomeCents, 0L, 1L, 99L, 100L, 123456789L, Long.MAX_VALUE)) {
            for (locale in listOf(es, en)) {
                assertTrue("a non-negative magnitude is a figure: $cents in $locale", magnitude(cents, locale) is FinanzasFormat.Figure.Shown)
                assertEquals("magnitude $cents in $locale", text(cents, locale), magnitude(cents, locale).text)
            }
        }
        // Zero is a figure, and it is drawn as one — never as the unknown word.
        assertEquals("0,00 €", magnitude(0L).text)
        assertEquals("0.00 €", magnitude(0L, en).text)
        // A NEGATIVE value in a magnitude family is a broken answer: no made-up magnitude, no minus the contract does not
        // carry, and no digit of it is ever printed.
        for (cents in listOf(-1L, -104234L, -123456789L, Long.MIN_VALUE)) {
            for (locale in listOf(es, en)) {
                val drawn = magnitude(cents, locale)
                assertTrue("a negative magnitude is not a figure: $cents in $locale", drawn is FinanzasFormat.Figure.Unknown)
                assertEquals("a negative magnitude is the unknown word: $cents in $locale", W.unknown, drawn.text)
                assertTrue("no digit of a refused magnitude: $cents in $locale", noNumber(drawn.text))
            }
        }
        // And an absent one is the same absent case as everywhere else.
        val absent = magnitude(null)
        assertTrue("a null magnitude is the unknown case", absent is FinanzasFormat.Figure.Unknown)
        assertEquals(W.unknown, absent.text)
        assertNotEquals("a null magnitude is never 0,00 €", magnitude(0L).text, absent.text)
        // The families are different entries: `money` still draws the sign a signed figure carries, so the two are not one rule.
        assertEquals("${minus}1.042,34 €", text(-104234))
        assertEquals(W.unknown, magnitude(-104234L).text)
    }

    @Test fun aZeroAmountOfANonInternalRowIsAnIngresoOfZeroEurosAndThatIsTheDecision() {
        // The document is silent about an amount of exactly 0. The decision taken here: 0 is not negative, so the row is an
        // ingreso («money in») drawn as `0,00 €` — never a gasto (a minus the cents do not carry) and never a traspaso (a
        // transfer the answer did not claim).
        val zero = FinanzasFormat.movementAmount(movement(0), es, W)
        assertEquals(W.income, zero.word)
        assertEquals("0,00 €", zero.text)
        assertEquals(W.income, FinanzasFormat.movementAmount(movement(0), en, W).word)
        assertEquals("0.00 €", FinanzasFormat.movementAmount(movement(0), en, W).text)
        assertNotEquals(W.expense, zero.word)
        assertNotEquals(W.transfer, zero.word)
        // An internal row of 0 is a traspaso of 0,00 €, as before: internal wins over any sign.
        assertEquals(W.transfer, FinanzasFormat.movementAmount(movement(0, internal = true), es, W).word)
    }

    @Test fun anUnreadableAmountClaimsNoDirectionAtAll() {
        // `Long.MIN_VALUE` cannot be a figure of the owner: the app refuses to read it, so it must not claim a direction the
        // code itself did not read. The word is the unknown one too, never «gasto», and never a digit of the amount.
        val outside = FinanzasFormat.movementAmount(movement(Long.MIN_VALUE), es, W)
        assertEquals(W.unknown, outside.text)
        assertEquals("an unreadable amount has no direction word either", W.unknown, outside.word)
        assertNotEquals(W.expense, outside.word)
        assertNotEquals(W.income, outside.word)
        assertTrue("no digit of an unreadable amount", noNumber(outside.text))
        // An INTERNAL row keeps «traspaso»: it is a transfer whatever its amount, because the answer said so.
        val internalOnly = FinanzasFormat.movementAmount(movement(Long.MIN_VALUE, internal = true), es, W)
        assertEquals("an internal row is a traspaso whatever its amount", W.transfer, internalOnly.word)
        assertEquals(W.unknown, internalOnly.text)
        val byStatus = FinanzasFormat.movementAmount(
            movement(Long.MIN_VALUE, internal = false, status = FinanzasRowStatus.Interno),
            es,
            W,
        )
        assertEquals("the status alone makes it a traspaso", W.transfer, byStatus.word)
        assertEquals(W.unknown, byStatus.text)
    }

    @Test fun theAppSpeaksTwoLanguagesAndAnyOtherLocaleGetsTheEnglishLayout() {
        // The app speaks Spanish and English, and only those two. Only the LANGUAGE decides: any `es` tag is Spanish, and
        // every other locale — including one the app has never seen, ROOT, Arabic, Hindi and a Thai locale asking for Thai
        // digits — gets the English layout with ASCII digits. Nothing here throws.
        val figure = 123456789L
        for (tag in listOf("es", "es-AR", "es-419")) {
            assertEquals("$tag is Spanish", "1.234.567,89 €", text(figure, Locale.forLanguageTag(tag)))
        }
        assertEquals("Locale(\"ES\")", "1.234.567,89 €", text(figure, Locale("ES")))
        for (tag in listOf("en", "en-GB", "pt-BR", "fr", "fr-FR", "de", "ar", "ar-EG", "hi-IN", "th-TH-u-nu-thai")) {
            val english = text(figure, Locale.forLanguageTag(tag))
            assertEquals("$tag gets the English layout", "1,234,567.89 €", english)
            assertTrue("$tag: only ASCII, the minus and the euro", english.all { it.code < 128 || it == FinanzasFormat.MINUS || it == FinanzasFormat.EURO })
        }
        assertEquals("Locale.ROOT gets the English layout", "1,234,567.89 €", text(figure, Locale.ROOT))
        // A negative figure in an exotic locale is the same plus the contract's minus, with ASCII digits.
        val negative = text(-123456789L, Locale.forLanguageTag("th-TH-u-nu-thai"))
        assertEquals("${minus}1,234,567.89 €", negative)
        assertTrue(negative.all { it.code < 128 || it == FinanzasFormat.MINUS || it == FinanzasFormat.EURO })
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

    @Test fun aShareIsAPercentageOfIntegerBasisPointsAndNeverAFloatingPoint() {
        // C2's one addition to the formatter (S4: nothing is formatted by hand): a share arrives in BASIS POINTS, one
        // hundredth of a percent, and is drawn as a percentage with integer arithmetic only.
        fun share(bps: Long?, locale: Locale = es): String = FinanzasFormat.percentage(bps, locale, W).text
        // Pinned: 2500 is 25 %, 1234 is 12,34 %, 0 is 0 %, 10000 is 100 %.
        assertEquals("25 %", share(2500L))
        assertEquals("12,34 %", share(1234L))
        assertEquals("0 %", share(0L))
        assertEquals("100 %", share(10000L))
        assertEquals("0,05 %", share(5L))
        assertEquals("0,5 %", share(50L))
        // A whole share never says «25,00 %»: the trailing decimal zero is not drawn, so an off-by-a-hundred reading of the
        // field cannot hide behind a plausible looking figure.
        assertNotEquals("25,00 %", share(2500L))
        assertNotEquals("0,25 %", share(2500L))
        // The two languages differ exactly as the money does — the decimal mark and the grouping — and the space before the
        // symbol is the Spanish convention alone.
        assertEquals("25%", share(2500L, en))
        assertEquals("12.34%", share(1234L, en))
        assertEquals("1,234.56%", share(123456L, en))
        assertEquals("1.234,56 %", share(123456L))
        // Any other locale is English, exactly as the formatter reads a figure.
        assertEquals("25%", share(2500L, Locale.forLanguageTag("pt-BR")))
        // Absence is the unknown word, never 0 % and never a digit (S2); a NEGATIVE share is a broken answer of a family the
        // contract says has no sign, so it is refused as an absence and never drawn with a minus (S10).
        for (absent in listOf(null, Long.MIN_VALUE, -1L, -2500L)) {
            assertTrue("$absent is not a share: ${share(absent)}", FinanzasFormat.percentage(absent, es, W) is FinanzasFormat.Figure.Unknown)
            assertEquals(W.unknown, share(absent))
            assertTrue(share(absent), noNumber(share(absent)))
        }
        // A real zero is a figure and an unknown is not: the two are never the same string.
        assertTrue(FinanzasFormat.percentage(0L, es, W) is FinanzasFormat.Figure.Shown)
        assertNotEquals(share(0L), share(null))
    }

    @Test fun noFigureIsFormattedOutsideTheFormatter() {
        // T4's own guard: ONE place formats a figure. Comments are stripped first, so a KDoc may still say «0,00 €» and explain.
        //
        // The scan set is every `*.kt` of the app except the formatter itself, and then the files that could hold a figure: a
        // `Finanzas*` file, a file under any `finanzas/` directory, a file that mentions finanzas at all, and any file under
        // any `ui/` directory (at any depth, not only the top one) whose code speaks of cents or of the euro. The forbidden
        // list is a refusal, not a review: a number format, a BigDecimal, a division by 100, a printf pattern, a euro or a
        // minus written in place, `toDouble()`/`toFloat()` and `.format(` on a figure — each of them format a figure by hand.
        val root = File("src/main/kotlin/com/kenai/android")
        assertTrue("the main sources are here: ${root.absolutePath}", root.isDirectory)
        fun code(file: File): String = file.readText()
            .replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
            .split("\n").joinToString("\n") { it.substringBefore("//") }
        fun segments(file: File): List<String> = file.path.split('/', File.separatorChar).filter { it.isNotEmpty() }
        fun speaksOfCents(text: String): Boolean = text.contains("cents") || text.contains("Cents")
        val scanned = root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { it.name != "FinanzasFormat.kt" }
            .filter { file ->
                val directories = segments(file).dropLast(1)
                val text = code(file)
                file.name.startsWith("Finanzas") ||
                    directories.contains("finanzas") ||
                    file.readText().contains("Finanzas") ||
                    (directories.contains("ui") && (speaksOfCents(text) || text.contains(FinanzasFormat.EURO)))
            }
            .sortedBy { it.path }
            .toList()
        // Never vacuous: the decoders, the read model and the screens that will draw these figures are in the scan.
        for (expected in listOf("FinanzasReadModels.kt", "FinanzasPlanModels.kt", "FinanzasDashboardModels.kt", "FinanzasReadModel.kt")) {
            assertTrue("$expected is not in the scan: ${scanned.map { it.name }}", scanned.any { it.name == expected })
        }
        assertTrue("the scan is too small to mean anything: ${scanned.map { it.name }}", scanned.size >= 15)
        // The euro sign anywhere in the scan: a currency is drawn by the formatter, never typed on a page.
        val everywhere = mapOf(
            "a number format of its own" to Regex("NumberFormat|DecimalFormat|java\\.util\\.Formatter|BigDecimal|BigInteger|centsTo|floorDiv"),
            "cents turned into euros by a division" to Regex("\\.div\\(\\s*100"),
            "cents divided by 100" to Regex("[/%]\\s*100\\b(?![0-9])"),
            "a printf pattern for a figure" to Regex("%\\.\\d+f"),
            "a currency written in place" to Regex(Regex.escape(FinanzasFormat.EURO.toString())),
            "a currency written as an escape" to Regex("\\\\u20AC"),
            "a currency built from its code point" to Regex("Char\\(8364\\)"),
        )
        // The same, plus what only a money file can legitimately hold nothing of. The `€`/U+2212 literals are narrowed to the
        // files that speak of cents (a real deviation needs money words; `ui/SettingsScreens.kt` writes a «−» stepper label
        // that is a duration control, not a figure), and `toDouble()`/`toFloat()`/`.format(` to files that name a *figure*.
        val moneyFileOnly = mapOf(
            "the minus written in place" to Regex(Regex.escape(FinanzasFormat.MINUS.toString())),
            "the minus written as an escape" to Regex("\\\\u2212"),
            "cents read as a floating point number" to Regex("toDouble\\(\\)|toFloat\\(\\)"),
        )
        val figureNameOnly = mapOf(
            "a formatted string of its own" to Regex("\\.format\\(|String\\.format"),
        )
        val found = mutableListOf<String>()
        for (file in scanned) {
            val text = code(file)
            val label = file.path.removePrefix(root.path + File.separator).replace(File.separatorChar, '/')
            val checks = everywhere + (if (speaksOfCents(text)) moneyFileOnly else emptyMap()) +
                (if (Regex("cents|Cents|amount|balance").containsMatchIn(text)) figureNameOnly else emptyMap())
            for ((what, pattern) in checks) {
                pattern.find(text)?.let { found += "$label: $what → «${it.value}»" }
            }
        }
        assertEquals(
            "${scanned.size} files scanned: ${scanned.map { it.path }}; a figure is formatted outside FinanzasFormat",
            emptyList<String>(),
            found,
        )
    }

    @Test fun aFreeAccountKindIsNeverShownRaw() {
        // `accountKind` is free text: the samples' field table names FOUR kinds — «always (`cuenta`, `credito`, `prepago`,
        // `debito`)» (README:184 of the samples folder) — so the four get the app's own words and EVERYTHING ELSE, including
        // a `null`, is the unknown word, never the server's string.
        assertEquals(W.accountCuenta, FinanzasFormat.accountKind("cuenta", W))
        assertEquals(W.accountCredito, FinanzasFormat.accountKind("credito", W))
        assertEquals(W.accountPrepago, FinanzasFormat.accountKind("prepago", W))
        assertEquals(W.accountDebito, FinanzasFormat.accountKind("debito", W))
        assertEquals(W.unknown, FinanzasFormat.accountKind("Cuenta de ahorro", W))
        assertEquals(W.unknown, FinanzasFormat.accountKind(null, W))
        assertTrue(FinanzasFormat.accountKind("ZZRAWZZ", W).none { it.isDigit() })
    }

    @Test fun everyFigureIsNonEmptyForBothLanguagesAndAllTheWordsAreDistinct() {
        val all = listOf(0L, 5L, -5L, Long.MAX_VALUE, Long.MIN_VALUE).flatMap { listOf(text(it, es), text(it, en)) }
        assertTrue("an empty figure was drawn: $all", all.none { it.isEmpty() })
        val words = listOf(
            W.unknown, W.expense, W.income, W.transfer, W.investment, W.statusConfirmed, W.statusSuggested,
            W.statusUncategorised, W.tierEssential, W.tierFlexible, W.tierPrescindible, W.capProposed, W.capChosen,
            W.verdictPositive, W.verdictNegative, W.progressWithin, W.progressPace, W.progressOver, W.monthExplicit,
            W.monthMeta, W.monthDefault, W.accountCuenta, W.accountCredito, W.accountPrepago, W.accountDebito,
            W.noMovements, W.noMonths,
        )
        assertEquals("the fake words are not a detector: two of them are the same", words.size, words.distinct().size)
    }
}
