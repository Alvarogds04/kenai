package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasAnswer
import com.kenai.android.core.FinanzasCapSource
import com.kenai.android.core.FinanzasFormat
import com.kenai.android.core.FinanzasLabels
import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasPageRows
import com.kenai.android.core.FinanzasPageView
import com.kenai.android.core.FinanzasPlan
import com.kenai.android.core.FinanzasPlanDecode
import com.kenai.android.core.FinanzasPlanLabels
import com.kenai.android.core.FinanzasPlanLine
import com.kenai.android.core.FinanzasPlanMonthSource
import com.kenai.android.core.FinanzasPlanOpenQuestion
import com.kenai.android.core.FinanzasPlanRows
import com.kenai.android.core.FinanzasReadState
import com.kenai.android.core.FinanzasTier
import com.kenai.android.core.FinanzasWords
import java.io.File
import java.util.Locale
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 T5/C2 (S2, S4, S9, S10, S11, L5, L6): what the PLAN page SAYS, decided in pure code. Every figure below is the
 * sample's own — the tests decode the REAL fixtures with the REAL decoder — and the page's words are unique fakes, so a
 * swapped entry, a recomputed number, a hand-formatted figure, a server sentence or a raw enum cannot pass.
 *
 * The whole page is pinned as an ordered list of `label to value` pairs: a figure the fixture does not carry, a figure drawn
 * through the wrong formatter entry and a figure that vanished all fail the same assertion.
 */
class FinanzasPlanRowsTest {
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
        override val accountCuenta = "W-account"
        override val accountCredito = "W-account-credito"
        override val accountPrepago = "W-account-prepago"
        override val accountDebito = "W-account-debito"
        override val noMovements = "W-no-movements"
        override val noMonths = "W-no-months"
    }

    /** The plan page's own words: every one unique, so a swapped member cannot pass. */
    private class FakePlanLabels : FinanzasPlanLabels {
        override val columnFigure = "P-col-figure"
        override val columnAmount = "P-col-amount"
        override val tierNone = "P-tier-none"
        override val noDataYet = "P-no-data"
        override val serverNotice = "P-notice"
        override val goalMeta = "P-goal-meta"
        override val goalSaving = "P-goal-saving"
        override val goalReserved = "P-goal-reserved"
        override val goalTotal = "P-goal-total"
        override val incomeTotal = "P-income-total"
        override val incomeSavings = "P-income-savings"
        override val incomeFixed = "P-income-fixed"
        override val noFixedIncome = "P-no-fixed-income"
        override val fixedTotal = "P-fixed-total"
        override val fixedDuplicates = "P-fixed-duplicates"
        override val essentialTotal = "P-essential-total"
        override val flexibleTotal = "P-flexible-total"
        override val prescindibleTotal = "P-prescindible-total"
        override val nonEssentialTotal = "P-non-essential-total"
        override val unclassifiedTotal = "P-unclassified-total"
        override val excludedTotal = "P-excluded-total"
        override val excludedCategories = "P-excluded-categories"
        override val oneOffTotal = "P-one-off-total"
        override val debtDueTotal = "P-debt-due-total"
        override val priorityDebtsTotal = "P-priority-debts-total"
        override val debtsEndDate = "P-debts-end-date"
        override val debtsMonthlyToClear = "P-debts-monthly-to-clear"
        override val habitualNonEssential = "P-habitual-non-essential"
        override val room = "P-room"
        override val shortfall = "P-shortfall"
        override val shortfallNoFreeSpending = "P-shortfall-no-free"
        override val freeBeforeSpending = "P-free-before-spending"
        override val noCutOutcome = "P-no-cut-outcome"
        override val withCutsOutcome = "P-with-cuts-outcome"
        override val distanceToGoal = "P-distance-to-goal"
        override val cutsNeeded = "P-cuts-needed"
        override val cutsFreed = "P-cuts-freed"
        override val cutsGap = "P-cuts-gap"
        override val optimisticSaving = "P-optimistic-saving"
        override val possibleSaving = "P-possible-saving"
        override val paceDays = "P-pace-days"
        override val roomPerDay = "P-room-per-day"
        override val habitualPerDay = "P-habitual-per-day"
        override val latestDataMonth = "P-latest-data-month"
        override val monthsWithoutData = "P-months-without-data"
        override val confirmedShare = "P-confirmed-share"
        override val monthSource = "P-month-source"
        override fun categoryHabitual(name: String): String = "P-cat-habitual($name)"
        override fun categoryTier(name: String): String = "P-cat-tier($name)"
        override fun cutHabitual(name: String): String = "P-cut-habitual($name)"
        override fun cutCap(name: String): String = "P-cut-cap($name)"
        override fun cutFreed(name: String): String = "P-cut-freed($name)"
        override fun cutTier(name: String): String = "P-cut-tier($name)"
        override fun cutSource(name: String): String = "P-cut-source($name)"
    }

    /** Only the two page-title sentences are read from C1's interface: the plan page draws no list state of its own. */
    private class FakeLabels : FinanzasLabels {
        override fun pageTitle(page: FinanzasPage): String = "L-page-" + page.name.lowercase()
        override fun pageTitleWithMonth(page: FinanzasPage, month: String): String = pageTitle(page) + "@" + month
        override val columnDate = "L-col-date"
        override val columnConcept = "L-col-concept"
        override val columnAmount = "L-col-amount"
        override val columnSign = "L-col-sign"
        override val columnStatus = "L-col-status"
        override val columnCategory = "L-col-category"
        override val columnAccount = "L-col-account"
        override val columnAccountName = "L-col-account-name"
        override val columnBank = "L-col-bank"
        override val columnBalance = "L-col-balance"
        override val columnMonth = "L-col-month"
        override val columnCount = "L-col-count"
        override val columnIncome = "L-col-income"
        override val columnExpense = "L-col-expense"
        override val columnNet = "L-col-net"
        override val columnPending = "L-col-pending"
        override val columnKind = "L-col-kind"
        override val monthsCountMeaning = "L-months-count-meaning"
        override val loading = "L-loading"
        override val noKey = "L-no-key"
        override val keyUnreadable = "L-key-unreadable"
        override val badMonth = "L-bad-month"
        override val inconsistent = "L-inconsistent"
        override val refused = "L-refused"
        override val busyLater = "L-busy-later"
        override val accessDenied = "L-access"
        override val tokenRejected = "L-token"
        override val offline = "L-offline"
        override val notUnderstood = "L-not-understood"
        override fun moreThanShown(shown: Long): String = "L-more($shown)"
        override fun busy(seconds: Long): String = "L-busy($seconds)"
    }

    private val W = FakeWords()
    private val L = FakeLabels()
    private val P = FakePlanLabels()
    private val es: Locale = Locale.forLanguageTag("es")
    private val en: Locale = Locale.ENGLISH
    private val minus = FinanzasFormat.MINUS.toString()

    private fun data(name: String): JSONObject = JSONObject(Fixtures.text(name)).getJSONObject("data")

    private fun plan(name: String): FinanzasPlan = requireNotNull(FinanzasPlanDecode.plan(data(name))) {
        "$name is not the plan answer this app reads"
    }

    private fun march(): FinanzasPlan = plan("plan.json")

    private fun view(
        state: FinanzasReadState,
        locale: Locale = es,
        planLabels: FinanzasPlanLabels = P,
    ): FinanzasPageView = FinanzasPageRows.of(state, FinanzasPage.PLAN, locale, W, L, planLabels, FakeDashboardLabels())

    private fun rows(state: FinanzasReadState, locale: Locale = es): FinanzasPageView.Rows {
        val view = view(state, locale)
        assertTrue("a page of rows was expected, got $view", view is FinanzasPageView.Rows)
        return view as FinanzasPageView.Rows
    }

    private fun loaded(locale: Locale = es): FinanzasPageView.Rows = rows(FinanzasReadState.Loaded(FinanzasAnswer.Plan(march())), locale)

    private fun direct(plan: FinanzasPlan?, locale: Locale = es): FinanzasPageView.Rows =
        FinanzasPlanRows.of(plan, locale, W, L, P)

    /** The page as an ordered list of `label to value`: the whole page, not a sample of it. */
    private fun pairs(view: FinanzasPageView.Rows): List<Pair<String, String>> =
        view.rows.map { row -> row.lines.single().let { it.label to it.value } }

    private fun valueOf(view: FinanzasPageView.Rows, label: String): String =
        requireNotNull(view.rows.firstOrNull { row -> row.lines.any { it.label == label } }) {
            "the page does not draw «$label»: ${pairs(view)}"
        }.lines.first { it.label == label }.value

    private fun strings(view: FinanzasPageView.Rows): List<String> =
        listOf(view.title) + listOfNotNull(view.note) + view.header +
            view.rows.flatMap { row -> row.lines.flatMap { listOf(it.label, it.value) } }

    private fun figures(view: FinanzasPageView.Rows): List<String> = strings(view).filter { text -> text.any { it.isDigit() } }

    // ── F15: the three signed figures keep `money`, value or no value ───────────────────────────────

    /**
     * F15: `result.shortfallWithNoFreeSpendingCents`, `cuts.gapCents` and `pace.roomPerDayCents` belong to a family the
     * contract calls SIGNED («`result.*` (the other keys) | always numbers, **may be negative**», the samples' per-key table),
     * so each one is drawn through `money`. The real `plan.json` answers the first two positive and the third `null`, which is
     * exactly why this page needs an answer that carries them NEGATIVE: a switch to `magnitude` would draw the app's unknown
     * word instead of the minus the answer really carries, and every one of these three assertions fails if that happens.
     */
    @Test fun theThreeFiguresThatMayCarryAMinusGoThroughMoneyEvenWhenTheyArriveNegative() {
        val negative = march().let { m ->
            m.copy(
                result = m.result.copy(shortfallWithNoFreeSpendingCents = -2000),
                cuts = m.cuts.copy(gapCents = -13000),
                pace = m.pace.copy(roomPerDayCents = -677),
            )
        }
        val view = direct(negative)
        assertEquals(minus + "20,00 €", valueOf(view, P.shortfallNoFreeSpending))
        assertEquals(minus + "130,00 €", valueOf(view, P.cutsGap))
        assertEquals(minus + "6,77 €", valueOf(view, P.roomPerDay))
        // The same three in the other language, so the family is not pinned on one locale's output.
        assertEquals(minus + "20.00 €", valueOf(direct(negative, en), P.shortfallNoFreeSpending))
        // The entry the mutations would pick REFUSES these values (it is the family entry for a positive magnitude): the page
        // would say «desconocido» where the answer carried a figure, which is what makes the switch a wrong figure.
        for (cents in listOf(-2000L, -13000L, -677L)) assertEquals(W.unknown, FinanzasFormat.magnitude(cents, es, W).text)
        // And the sample's own positive values are the same two entries, unchanged: the family does not follow the value.
        assertEquals("20,00 €", valueOf(loaded(), P.shortfallNoFreeSpending))
        assertEquals("130,00 €", valueOf(loaded(), P.cutsGap))
    }

    // ── F7: the signed shortfall is an outcome, and «falta» keeps the positive one ────────────────

    /**
     * F7: the page drew two rows whose WORD said the same thing with opposite signs — «Falta: −230,00 €» (`shortfallCents`,
     * the sample's −23000) next to «Falta sin gasto libre: 20,00 €» (`shortfallWithNoFreeSpendingCents`, +2000). The signed
     * field is the month's own no-cut OUTCOME (it is the very figure `noCutOutcomeCents` answers, −23000), so it says so; the
     * word «falta» stays on the figure the answer carries positive, and no row is dropped: the samples' per-key table lists
     * the two keys separately, and the producer's own formula (`src/core/plan.ts:1131-1147`, computed at `:2899-2904`) builds
     * BOTH from `room - nonEssentialTotal` — one number under two keys, which is why the two rows carry the same value here and
     * why neither row may claim the other is gone.
     */
    @Test fun aSignedShortfallIsAnOutcomeAndOnlyThePositiveFigureKeepsTheMissingWord() {
        fun saysMissing(text: String): Boolean = listOf("falta", "shortfall").any { text.contains(it, ignoreCase = true) }
        val catalogues = mapOf(
            "app-strings.json" to catalogue("../i18n/app-strings.json"),
            "app-strings.es.json" to catalogue("../i18n/app-strings.es.json"),
        )
        for ((name, strings) in catalogues) {
            val signed = strings.getValue("finanzas_plan_shortfall")
            val positive = strings.getValue("finanzas_plan_shortfall_no_free")
            // The one rule: a word that says something is MISSING never sits over a figure that carries a minus.
            assertFalse("$name: a «falta» word over the signed figure: $signed", saysMissing(signed))
            assertTrue("$name: the positive figure lost its own word: $positive", saysMissing(positive))
            assertNotEquals("$name: the two fields are one sentence", signed, positive)
        }
        // No row was dropped, and each still says the sign its bytes carry: the signed one through `money`, the positive one
        // without a minus of its own.
        val view = loaded()
        assertEquals(minus + "230,00 €", valueOf(view, P.shortfall))
        assertEquals("20,00 €", valueOf(view, P.shortfallNoFreeSpending))
        assertFalse("the positive figure carries a minus", valueOf(view, P.shortfallNoFreeSpending).startsWith(minus))
        // The sample answers the same figure for the signed shortfall and for the no-cut outcome: two KEYS, two rows, and the
        // equality of one answer is not read as a promise that they will always be one figure.
        assertEquals(valueOf(view, P.noCutOutcome), valueOf(view, P.shortfall))
    }

    // ── F14: the owner's names, in the answer's order, whatever arrives among them ─────────────────

    /** F14: an RLO between two names cannot reorder them once it is dropped, and an entry that is only controls is no name. */
    @Test fun aStrippedControlNeverReordersTheOwnersNamesOrLeavesAnEmptyOneBehind() {
        val hostile = march().let { m ->
            m.copy(excluded = m.excluded.copy(categories = listOf("Suministros", "\u202E", "Suscripciones", "\u200B")))
        }
        assertEquals("Suministros, Suscripciones", valueOf(direct(hostile), P.excludedCategories))
        // The same list without controls is the same sentence: the cleaning changes nothing the owner can see.
        val plain = march().let { m -> m.copy(excluded = m.excluded.copy(categories = listOf("Suministros", "Suscripciones"))) }
        assertEquals(valueOf(direct(plain), P.excludedCategories), valueOf(direct(hostile), P.excludedCategories))
    }

    // ── The whole page, pinned ────────────────────────────────────────────────────────────────────

    @Test fun thePlanPageDrawsTheAnswersOwnFiguresUnderTheirOwnLabels() {
        val view = loaded()
        assertEquals("L-page-plan@marzo de 2026", view.title)
        assertEquals(listOf(P.columnFigure, P.columnAmount), view.header)
        assertEquals(
            listOf(
                P.goalMeta to "1.200,00 €",
                P.goalSaving to "0,00 €",
                P.goalReserved to "1.200,00 €",
                P.goalTotal to "4.800,00 €",
                P.incomeTotal to "2.500,00 €",
                P.incomeSavings to "0,00 €",
                P.fixedTotal to "835,00 €",
                P.fixedDuplicates to "0",
                P.essentialTotal to "365,00 €",
                P.categoryHabitual("Supermercado") to "365,00 €",
                P.categoryTier("Supermercado") to W.tierEssential,
                P.flexibleTotal to "0,00 €",
                P.prescindibleTotal to "210,00 €",
                P.categoryHabitual("Compras") to "150,00 €",
                P.categoryTier("Compras") to W.tierPrescindible,
                P.categoryHabitual("Ocio") to "60,00 €",
                P.categoryTier("Ocio") to W.tierPrescindible,
                P.nonEssentialTotal to "210,00 €",
                P.unclassifiedTotal to "19,50 €",
                P.categoryHabitual("Sin categoría") to "19,50 €",
                P.categoryTier("Sin categoría") to P.tierNone,
                P.excludedTotal to "25,00 €",
                P.excludedCategories to "Suministros, Suscripciones",
                P.oneOffTotal to "120,00 €",
                P.debtDueTotal to "0,00 €",
                P.priorityDebtsTotal to "500,00 €",
                P.debtsEndDate to "2027-06-30",
                P.debtsMonthlyToClear to "31,25 €",
                P.habitualNonEssential to "210,00 €",
                P.room to minus + "20,00 €",
                P.shortfall to minus + "230,00 €",
                P.shortfallNoFreeSpending to "20,00 €",
                P.freeBeforeSpending to minus + "20,00 €",
                P.noCutOutcome to minus + "230,00 €",
                P.withCutsOutcome to minus + "130,00 €",
                P.distanceToGoal to "149,50 €",
                P.cutsNeeded to "210,00 €",
                P.cutsFreed to "100,00 €",
                P.cutsGap to "130,00 €",
                P.optimisticSaving to "1.070,00 €",
                P.possibleSaving to "1.050,50 €",
                P.cutHabitual("Compras") to "150,00 €",
                P.cutCap("Compras") to "50,00 €",
                P.cutFreed("Compras") to "100,00 €",
                P.cutTier("Compras") to W.tierPrescindible,
                P.cutSource("Compras") to W.capChosen,
                P.cutHabitual("Ocio") to "60,00 €",
                P.cutCap("Ocio") to "100,00 €",
                P.cutFreed("Ocio") to "0,00 €",
                P.cutTier("Ocio") to W.tierPrescindible,
                P.cutSource("Ocio") to W.capChosen,
                P.paceDays to "31",
                P.roomPerDay to W.unknown,
                P.habitualPerDay to "6,77 €",
                P.latestDataMonth to "abril de 2026",
                P.monthsWithoutData to "mayo de 2026, junio de 2026",
                P.confirmedShare to "100 %",
                P.monthSource to W.monthExplicit,
            ),
            pairs(view),
        )
        // L6: the answer carries finanzas' own prose (a `plan … incluir` command, its warnings and its open questions) and the
        // page says ONE sentence of its own instead of drawing any of it.
        assertEquals(P.serverNotice, view.note)
    }

    @Test fun thePageDrawsNoFigureTheAnswerDidNotCarry() {
        val answer = march()
        val view = loaded()
        // Every digit-bearing string of the page is the formatter's output for a field of THIS answer, a count of it, or the
        // owner's data it carries. A sum, a difference, a percentage or a total of the app's own would be in neither set.
        val allowed = setOf(
            FinanzasFormat.magnitude(answer.goal.metaCents, es, W).text,
            FinanzasFormat.magnitude(answer.goal.savingCents, es, W).text,
            FinanzasFormat.magnitude(answer.goal.reservedCents, es, W).text,
            FinanzasFormat.magnitude(answer.goal.metaTotalCents, es, W).text,
            FinanzasFormat.magnitude(answer.income.totalCents, es, W).text,
            FinanzasFormat.magnitude(answer.income.savingCents, es, W).text,
            FinanzasFormat.magnitude(answer.fixed.totalCents, es, W).text,
            FinanzasPageRows.digits(answer.fixed.duplicateGroups.toLong()),
            FinanzasFormat.magnitude(answer.essential.totalCents, es, W).text,
            FinanzasFormat.magnitude(answer.nonEssential.flexible.totalCents, es, W).text,
            FinanzasFormat.magnitude(answer.nonEssential.prescindible.totalCents, es, W).text,
            FinanzasFormat.magnitude(answer.nonEssential.totalCents, es, W).text,
            FinanzasFormat.magnitude(answer.unclassified.totalCents, es, W).text,
            FinanzasFormat.magnitude(answer.excluded.totalCents, es, W).text,
            FinanzasFormat.magnitude(answer.oneOffs.totalCents, es, W).text,
            FinanzasFormat.magnitude(answer.oneOffs.debtDue.totalCents, es, W).text,
            FinanzasFormat.magnitude(answer.priorityDebts.totalCents, es, W).text,
            FinanzasFormat.magnitude(answer.priorityDebts.monthlyToClearByEndDateCents, es, W).text,
            FinanzasFormat.magnitude(answer.result.habitualNonEssentialCents, es, W).text,
            FinanzasFormat.money(answer.result.roomCents, es, W).text,
            FinanzasFormat.money(answer.result.shortfallCents, es, W).text,
            FinanzasFormat.money(answer.result.shortfallWithNoFreeSpendingCents, es, W).text,
            FinanzasFormat.money(answer.result.freeBeforeSpendingCents, es, W).text,
            FinanzasFormat.money(answer.result.noCutOutcomeCents, es, W).text,
            FinanzasFormat.money(answer.result.withCutsOutcomeCents, es, W).text,
            FinanzasFormat.money(answer.result.distanceToGoalCents, es, W).text,
            FinanzasFormat.magnitude(answer.cuts.neededCents, es, W).text,
            FinanzasFormat.magnitude(answer.cuts.freedCents, es, W).text,
            FinanzasFormat.money(answer.cuts.gapCents, es, W).text,
            FinanzasFormat.magnitude(answer.cuts.optimisticSavingCents, es, W).text,
            FinanzasFormat.magnitude(answer.cuts.possibleSavingCents, es, W).text,
            FinanzasPageRows.digits(answer.pace.days),
            FinanzasFormat.money(answer.pace.roomPerDayCents, es, W).text,
            FinanzasFormat.magnitude(answer.pace.habitualPerDayCents, es, W).text,
            FinanzasPageRows.monthLabel(answer.latestDataMonth, es, W.unknown),
            FinanzasPageRows.monthLabel("2026-05", es, W.unknown),
            FinanzasPageRows.monthLabel("2026-06", es, W.unknown),
            listOf("2026-05", "2026-06").joinToString(", ") { FinanzasPageRows.monthLabel(it, es, W.unknown) },
            FinanzasFormat.percentage(answer.unknowns.categoryConfidence.confirmedShareBps, es, W).text,
            answer.priorityDebts.endDate,
            // The page's title carries the answer's month, in the owner's language: a figure of the answer, not a new one.
            "L-page-plan@" + FinanzasPageRows.monthLabel(answer.month, es, W.unknown),
        ) + answer.essential.categories.map { FinanzasFormat.magnitude(it.habitualCents, es, W).text } +
            answer.nonEssential.prescindible.categories.map { FinanzasFormat.magnitude(it.habitualCents, es, W).text } +
            answer.unclassified.categories.map { FinanzasFormat.magnitude(it.habitualCents, es, W).text } +
            answer.cuts.lines.flatMap {
                listOf(
                    FinanzasFormat.magnitude(it.habitualCents, es, W).text,
                    FinanzasFormat.magnitude(it.capCents, es, W).text,
                    FinanzasFormat.magnitude(it.freedCents, es, W).text,
                )
            }
        assertEquals(
            "a figure outside the answer's own fields: ${figures(view)}",
            emptyList<String>(),
            figures(view).filter { it !in allowed },
        )
        assertTrue("the page draws figures, so the check is not vacuous", figures(view).size >= 40)
    }

    // ── F11: no fixed income is a fact the answer carries, and the page says it ──────────────────

    /**
     * F11: `income.hasFixedIncome: false` was only IMPLIED — «Ingresos fijos 0,00 €» — and both documents say a `false` has to
     * be told: the samples' README (`README.md:230`, «always boolean; `false` says the output must tell it») and the producer's
     * own KDoc (`src/core/plan.ts:1071-1072`, «`false` means no recurring income is flagged `fijo`: the output has to say it»).
     * The row is the app's own sentence, carries no figure, and is drawn ONLY when the flag is false.
     */
    @Test fun whenTheAnswerSaysThereIsNoFixedIncomeThePageSaysItInItsOwnWords() {
        val empty = plan("empty-db-plan.json")
        assertFalse(empty.income.hasFixedIncome)
        val view = rows(FinanzasReadState.Loaded(FinanzasAnswer.Plan(empty)))
        // One row: the label and the sentence, both the app's own (L6), and no figure in the sentence.
        assertEquals(P.noFixedIncome, valueOf(view, P.incomeFixed))
        assertTrue("the sentence carries no figure", P.noFixedIncome.none { it.isDigit() })
        // The same row in the other language: the catalogue is pinned below, row for row.
        assertEquals(P.noFixedIncome, valueOf(rows(FinanzasReadState.Loaded(FinanzasAnswer.Plan(empty)), en), P.incomeFixed))
        // The figure of the block is untouched: the answer's own zero is still drawn as a zero (S2, S4).
        assertEquals("0,00 €", valueOf(view, P.incomeTotal))
        // NOT drawn when the answer carries fixed income: `plan.json` answers `true`, and its pinned page has no such row.
        assertTrue(march().income.hasFixedIncome)
        assertTrue("no row when there IS fixed income", loaded().rows.none { row -> row.lines.any { it.label == P.incomeFixed } })
        assertTrue("no row in the other language either", loaded(en).rows.none { row -> row.lines.any { it.label == P.incomeFixed } })
        // And the row sits with the income block: right after the two income totals, before the fixed expenses.
        val order = pairs(view).map { it.first }
        assertEquals(P.incomeFixed, order[order.indexOf(P.incomeSavings) + 1])
        assertEquals(P.fixedTotal, order[order.indexOf(P.incomeFixed) + 1])
    }

    /**
     * F11 in the CATALOGUE's own words, both languages: the page is drawn with a labels implementation delegated to C2's fake
     * except for this row's two members, which read the catalogue — so what the owner reads is the exact string the app ships,
     * the label is not the income total's label, and neither language is a copy of the other.
     */
    @Test fun theNoFixedIncomeRowIsTheCataloguesExactWordsInBothLanguages() {
        val english = catalogue("../i18n/app-strings.json")
        val spanish = catalogue("../i18n/app-strings.es.json")
        val empty = plan("empty-db-plan.json")
        for ((locale, strings) in listOf(es to spanish, en to english)) {
            val labels = object : FinanzasPlanLabels by P {
                override val incomeFixed = strings.getValue("finanzas_plan_income_fixed")
                override val noFixedIncome = strings.getValue("finanzas_plan_no_fixed_income")
            }
            val page = FinanzasPlanRows.of(empty, locale, W, L, labels)
            val row = page.rows.single { it.lines.single().value == strings.getValue("finanzas_plan_no_fixed_income") }
            assertEquals(strings.getValue("finanzas_plan_income_fixed"), row.lines.single().label)
            assertTrue("the sentence carries no figure: ${row.lines.single().value}", row.lines.single().value.none { it.isDigit() })
        }
        // The two languages say it differently, and the row is not the figure's label under another spelling.
        assertNotEquals(spanish.getValue("finanzas_plan_no_fixed_income"), english.getValue("finanzas_plan_no_fixed_income"))
        assertNotEquals(spanish.getValue("finanzas_plan_income_total"), spanish.getValue("finanzas_plan_income_fixed"))
    }

    // ── S10: which formatter entry each family got, and why ───────────────────────────────────────

    @Test fun aSignedFigureKeepsItsMinusAndAMagnitudeNeverGetsOne() {
        val view = loaded()
        // `result.roomCents` is -2000 in the sample: a SIGNED figure, drawn through `money`, minus included (U+2212).
        assertEquals(minus + "20,00 €", valueOf(view, P.room))
        assertEquals(FinanzasFormat.MINUS, valueOf(view, P.room).first())
        // The same figure is negative in three more places of the answer, and every one of them says so.
        for (label in listOf(P.shortfall, P.freeBeforeSpending, P.noCutOutcome, P.withCutsOutcome)) {
            assertEquals("$label is signed", minus, valueOf(view, label).take(1))
        }
        // `essential.totalCents` is a POSITIVE magnitude of the contract: its own positive figure, and never a minus.
        assertEquals("365,00 €", valueOf(view, P.essentialTotal))
        assertNotEquals(FinanzasFormat.MINUS, valueOf(view, P.essentialTotal).first())
        // A magnitude's NEGATIVE bytes are refused as an unknown, never drawn with the minus money would draw (S10, S2): the
        // answer is broken, and a made-up figure is worse than the app's word for «this cannot be read».
        val broken = march().let { m ->
            m.copy(
                fixed = m.fixed.copy(totalCents = -83500),
                result = m.result.copy(roomCents = -2000),
            )
        }
        val page = direct(broken)
        assertEquals(W.unknown, valueOf(page, P.fixedTotal))
        assertTrue("a refused magnitude carries no minus", valueOf(page, P.fixedTotal).none { it == FinanzasFormat.MINUS })
        // The goal's `metaCents` is a TARGET and not a balance: a magnitude, so a negative one is refused too (money would
        // draw «−1.200,00 €»).
        val noGoal = march().let { m -> m.copy(goal = m.goal.copy(metaCents = -120000)) }
        assertEquals(W.unknown, valueOf(direct(noGoal), P.goalMeta))
    }

    @Test fun aCountIsDrawnAsDigitsAndNeverAsMoney() {
        val view = loaded()
        assertEquals("0", valueOf(view, P.fixedDuplicates))
        assertEquals("31", valueOf(view, P.paceDays))
        // Neither count carries a currency or a grouping: they are not figures of the owner's money.
        for (label in listOf(P.fixedDuplicates, P.paceDays)) {
            val drawn = valueOf(view, label)
            assertTrue("$label is a count: $drawn", drawn.all { it.isDigit() })
        }
    }

    @Test fun aShareIsAPercentageOfTheAnswersOwnBasisPoints() {
        val view = loaded()
        // `unknowns.categoryConfidence.confirmedShareBps` is 10000 basis points, which is 100 %.
        assertEquals("100 %", valueOf(view, P.confirmedShare))
        // And the empty answer's zero is a real zero, drawn as one, never an unknown.
        assertEquals("0 %", valueOf(rows(FinanzasReadState.Loaded(FinanzasAnswer.Plan(plan("empty-db-plan.json")))), P.confirmedShare))
    }

    // ── S2: an absent figure is the unknown word, never a zero ─────────────────────────────────────

    @Test fun everyAbsentFigureOfThePlanSaysUnknownAndNeverZero() {
        val empty = plan("empty-db-plan.json")
        val view = rows(FinanzasReadState.Loaded(FinanzasAnswer.Plan(empty)))
        // The four nullables of the sample: the goal's target, the distance to it, the debt end date and the monthly amount
        // that would reach it. `goalMmetaCents: null` is «no goal yet», never `0,00 €` (S2).
        assertEquals(null, empty.goal.metaCents)
        assertEquals(W.unknown, valueOf(view, P.goalMeta))
        assertEquals(null, empty.result.distanceToGoalCents)
        assertEquals(W.unknown, valueOf(view, P.distanceToGoal))
        assertEquals(null, empty.priorityDebts.endDate)
        assertEquals(W.unknown, valueOf(view, P.debtsEndDate))
        assertEquals(null, empty.priorityDebts.monthlyToClearByEndDateCents)
        assertEquals(W.unknown, valueOf(view, P.debtsMonthlyToClear))
        // `pace.roomPerDayCents` is null in the OTHER sample, where the room is negative: unknown, never 0,00 €.
        assertEquals(null, march().pace.roomPerDayCents)
        assertEquals(W.unknown, valueOf(loaded(), P.roomPerDay))
        // And a real zero stays a figure: the contract says zero, and zero is a figure (S2).
        assertEquals("0,00 €", valueOf(loaded(), P.goalSaving))
        assertNotEquals(W.unknown, valueOf(loaded(), P.goalSaving))
        // How many absent figures each page carries is pinned: the five `null`s this answer really has, and the one of the
        // other sample. A `null` silently drawn as a zero, or a zero drawn as an unknown, changes one of these counts.
        assertEquals(5, strings(view).count { it == W.unknown })
        assertEquals(1, strings(loaded()).count { it == W.unknown })
    }

    @Test fun anAnswerWithNoDataSaysSoInTheAppsOwnWords() {
        val empty = plan("empty-db-plan.json")
        assertEquals(null, empty.latestDataMonth)
        val view = rows(FinanzasReadState.Loaded(FinanzasAnswer.Plan(empty)))
        // «sin datos todavía», never a figure and never a 0: the answer said nothing, and nothing is not a month (S2-der).
        assertEquals(P.noDataYet, valueOf(view, P.latestDataMonth))
        assertTrue("the no-data word is not a figure", valueOf(view, P.latestDataMonth).none { it.isDigit() })
        // The six months without data are NAMED, in the owner's language, through C1's own month label.
        assertEquals(
            "diciembre de 2026, enero de 2027, febrero de 2027, marzo de 2027, abril de 2027, mayo de 2027",
            valueOf(view, P.monthsWithoutData),
        )
        assertEquals(
            "December 2026, January 2027, February 2027, March 2027, April 2027, May 2027",
            valueOf(rows(FinanzasReadState.Loaded(FinanzasAnswer.Plan(empty)), en), P.monthsWithoutData),
        )
        // An empty list of months is not an empty label: the row is not drawn at all.
        val withMonths = march().copy(unknowns = march().unknowns.copy(monthsWithoutData = emptyList()))
        assertTrue("no empty label is drawn", direct(withMonths).rows.none { it.lines.any { line -> line.value.isBlank() } })
        // The answer's own zeroes ARE figures (the server answered them), and the page says which month finanzas chose.
        assertEquals("0,00 €", valueOf(view, P.essentialTotal))
        assertEquals(W.monthDefault, valueOf(view, P.monthSource))
    }

    // ── L5, S11: which month the plan is about, and why ─────────────────────────────────────────────

    @Test fun theTitleSaysTheMonthThePlanAnsweredForAndTheRowSaysWhy() {
        // L5: the plan page never sends `mes`, so the month is the server's and the page writes it visibly (S11).
        assertEquals("L-page-plan@marzo de 2026", loaded().title)
        assertEquals("L-page-plan@March 2026", loaded(en).title)
        assertEquals(W.monthExplicit, valueOf(loaded(), P.monthSource))
        // The empty database's answer is December 2026 with `monthSource: "defecto"`: its own month, its own reason.
        val emptyView = rows(FinanzasReadState.Loaded(FinanzasAnswer.Plan(plan("empty-db-plan.json"))))
        assertEquals("L-page-plan@diciembre de 2026", emptyView.title)
        assertEquals(W.monthDefault, valueOf(emptyView, P.monthSource))
        // A monthSource this build does not know is the unknown word, never its bytes (S5).
        val weird = march().copy(monthSource = FinanzasPlanMonthSource.Unknown("ZZRAWZZ"))
        val weirdView = direct(weird)
        assertEquals(W.unknown, valueOf(weirdView, P.monthSource))
        assertTrue("a raw monthSource reached the page: ${strings(weirdView)}", strings(weirdView).none { it.contains("ZZRAWZZ") })
        // A malformed month is never drawn raw either: C1's month label answers its unknown word.
        val bad = march().copy(month = "ZZRAWZZ-03")
        assertEquals("L-page-plan@" + W.unknown, direct(bad).title)
    }

    // ── Rule 4: `tier: null` is «sin nivel», and a tier the build does not know is the unknown word ──

    @Test fun anAbsentTierSaysNoTierAndNotUnknown() {
        val view = loaded()
        // `unclassified.tier` is `null` by contract: the tier is ABSENT, not unknown — two different sentences (rule 4).
        assertEquals(null, march().unclassified.categories.single().tier)
        assertEquals(P.tierNone, valueOf(view, P.categoryTier("Sin categoría")))
        assertNotEquals("an absent tier is not the formatter's unknown", W.unknown, valueOf(view, P.categoryTier("Sin categoría")))
        // A tier the answer does state is its own word, and the two are never the same string.
        assertEquals(W.tierEssential, valueOf(view, P.categoryTier("Supermercado")))
        assertEquals(3, setOf(P.tierNone, W.tierEssential, W.tierPrescindible).size)
        // A tier word this build does not know is the unknown word, never its bytes.
        val sentinel = "ZZRAWZZ"
        val unknownTier = march().let { m ->
            m.copy(essential = m.essential.copy(categories = m.essential.categories.map { it.copy(tier = FinanzasTier.Unknown(sentinel)) }))
        }
        assertEquals(W.unknown, valueOf(direct(unknownTier), P.categoryTier("Supermercado")))
    }

    // ── L6: finanzas' prose is data, and the page says only its own sentence ─────────────────────

    @Test fun noServerProseEverReachesThePage() {
        val sentinel = "ZZRAWZZ"
        val answer = march().let { m ->
            m.copy(
                excluded = m.excluded.copy(note = "$sentinel ejecuta «finanzas plan incluir $sentinel»"),
                warnings = listOf("$sentinel warning"),
                assumptions = listOf("$sentinel assumption"),
                openQuestions = listOf(
                    FinanzasPlanOpenQuestion(
                        kind = sentinel,
                        label = "$sentinel label",
                        amountCents = 1234,
                        detail = "$sentinel detail",
                        counted = true,
                    ),
                ),
                income = m.income.copy(
                    lines = listOf(FinanzasPlanLine(sentinel, "$sentinel line", 999, "$sentinel line detail")),
                    savingLines = listOf(FinanzasPlanLine(sentinel, "$sentinel saving", 888, "$sentinel saving detail")),
                ),
                fixed = m.fixed.copy(lines = listOf(FinanzasPlanLine(sentinel, "$sentinel fixed", 777, "$sentinel fixed detail"))),
                oneOffs = m.oneOffs.copy(
                    lines = listOf(FinanzasPlanLine(sentinel, "$sentinel one off", 666, "$sentinel one off detail")),
                    debtDue = m.oneOffs.debtDue.copy(lines = listOf(FinanzasPlanLine(sentinel, "$sentinel due", 555, "$sentinel due detail"))),
                ),
                priorityDebts = m.priorityDebts.copy(
                    lines = listOf(FinanzasPlanLine(sentinel, "$sentinel debt", 444, "$sentinel debt detail")),
                    priorityDebtLine = FinanzasPlanLine(sentinel, "$sentinel priority", 333, "$sentinel priority detail"),
                ),
                cuts = m.cuts.copy(fixedBySize = listOf(FinanzasPlanLine(sentinel, "$sentinel by size", 222, "$sentinel size detail"))),
            )
        }
        val view = direct(answer)
        // Not one character of the server's own prose is drawn — not the note that spells a `finanzas …` command, not a
        // warning, not an assumption, not an open question's label or detail, not a line's label or detail (L6).
        assertTrue("server prose reached the page: ${strings(view)}", strings(view).none { it.contains(sentinel) })
        assertTrue("a finanzas command reached the page", strings(view).none { it.contains("finanzas plan incluir") })
        // The figures of the server's own rows are not drawn either: a line has no app label to stand under, so it is not
        // drawn at all — never a bare number (rule 4) and never the server's label.
        for (figure in listOf("9,99 €", "8,88 €", "7,77 €", "6,66 €", "5,55 €", "4,44 €", "3,33 €", "2,22 €")) {
            assertTrue("a line's figure was drawn without an app label: $figure", strings(view).none { it == figure })
        }
        // The page says ONE sentence of its own instead, and it carries no figure and no name of the server's.
        assertEquals(P.serverNotice, view.note)
        assertTrue("the notice carries no figure", view.note!!.none { it.isDigit() })
    }

    @Test fun anAnswerWithoutProseCarriesNoNotice() {
        val quiet = march().let { m ->
            m.copy(
                excluded = m.excluded.copy(note = ""),
                warnings = emptyList(),
                assumptions = emptyList(),
                openQuestions = emptyList(),
            )
        }
        assertEquals(null, direct(quiet).note)
    }

    // ── Every state C1 owns still decides the page, and a loading page carries no row ──────────────

    @Test fun everyStateThatIsNotAnAnswerIsC1sSentenceAndNeverAFigure() {
        val empty = FinanzasAnswer.Plan(march())
        // Loading draws the one sentence and NO row: no stale figure of the last answer survives (S8).
        val loading = view(FinanzasReadState.Loading(FinanzasMonth.parse("2026-03")))
        assertTrue("a loading page is one sentence: $loading", loading is FinanzasPageView.Message)
        assertEquals("L-loading", (loading as FinanzasPageView.Message).text)
        assertTrue(loading.text.none { it.isDigit() })
        // A read in flight of a page without a month is the same sentence.
        assertEquals("L-loading", (view(FinanzasReadState.Loading(null)) as FinanzasPageView.Message).text)
        // The states that say why there are no rows are C1's, byte for byte, and are not the plan's note.
        assertEquals("L-no-key", (view(FinanzasReadState.NoKey) as FinanzasPageView.Message).text)
        assertEquals("L-key-unreadable", (view(FinanzasReadState.KeyUnreadable) as FinanzasPageView.Message).text)
        assertEquals("L-inconsistent", (view(FinanzasReadState.Inconsistent(empty)) as FinanzasPageView.Message).text)
        // Nothing was asked yet: the page's title and no row at all.
        val notAsked = rows(FinanzasReadState.NotAsked)
        assertEquals("L-page-plan", notAsked.title)
        assertTrue(notAsked.rows.isEmpty())
        assertEquals(null, notAsked.note)
        assertEquals(listOf(P.columnFigure, P.columnAmount), notAsked.header)
    }

    @Test fun anAnswerThatIsNotAPlanIsNotDrawnAsOne() {
        // C1 delegates every PLAN page to the plan presenter, which draws no row for an answer of another route: a categories
        // answer must never become a plan's figure.
        val other = FinanzasReadState.Loaded(FinanzasAnswer.Categories(requireNotNull(com.kenai.android.core.FinanzasDecode.categories(
            data("categorias.json"),
        ))))
        val view = rows(other)
        assertEquals("L-page-plan", view.title)
        assertTrue(view.rows.isEmpty())
    }

    // ── Both languages, pinned ────────────────────────────────────────────────────────────────────

    @Test fun theSameFiguresAndTheSameSentencesInBothLanguages() {
        val spanish = loaded()
        val english = loaded(en)
        // One block of each family, per language: the sign, the thousands separator, the decimal mark, the month label, a
        // percentage and the tier of a category.
        assertEquals(minus + "20,00 €", valueOf(spanish, P.room))
        assertEquals(minus + "20.00 €", valueOf(english, P.room))
        assertEquals("1.070,00 €", valueOf(spanish, P.optimisticSaving))
        assertEquals("1,070.00 €", valueOf(english, P.optimisticSaving))
        assertEquals("abril de 2026", valueOf(spanish, P.latestDataMonth))
        assertEquals("April 2026", valueOf(english, P.latestDataMonth))
        assertEquals("100 %", valueOf(spanish, P.confirmedShare))
        assertEquals("100%", valueOf(english, P.confirmedShare))
        assertEquals("mayo de 2026, junio de 2026", valueOf(spanish, P.monthsWithoutData))
        assertEquals("May 2026, June 2026", valueOf(english, P.monthsWithoutData))
        assertEquals(P.tierNone, valueOf(english, P.categoryTier("Sin categoría")))
        // The page's words are the app's in both languages: the fake labels say the same thing, and the positive figures are
        // the same characters in both. What changes is the layout, and only that.
        assertEquals(spanish.rows.size, english.rows.size)
    }

    // ── The words themselves: the plan page's catalogue, in both languages ─────────────────────────

    private fun catalogue(path: String): Map<String, String> {
        val strings = JSONObject(File(path).readText()).getJSONObject("strings")
        return strings.keys().asSequence().associateWith { strings.getString(it) }
    }

    @Test fun thePlanPagesOwnWordsAreInBothCatalogues() {
        val english = catalogue("../i18n/app-strings.json")
        val spanish = catalogue("../i18n/app-strings.es.json")
        val expected = mapOf(
            "finanzas_plan_tier_none" to ("no tier" to "sin nivel"),
            "finanzas_plan_no_data_yet" to ("no data yet" to "sin datos todavía"),
            "finanzas_plan_month_source" to ("Why this month" to "Por qué este mes"),
            "finanzas_plan_room" to ("Room this month" to "Margen del mes"),
            "finanzas_plan_shortfall" to ("Outcome with your usual non-essential" to "Resultado con tu no esencial habitual"),
            // F7: the «falta» word stays on the figure the answer carries positive.
            "finanzas_plan_shortfall_no_free" to ("Shortfall with no free spending" to "Falta sin gasto libre"),
            "finanzas_plan_confirmed_share" to ("Confirmed share of the usual spend" to "Parte confirmada del gasto habitual"),
            "finanzas_page_plan_month" to ("Plan · %1\$s" to "Plan · %1\$s"),
            "finanzas_plan_category_tier" to ("Tier · %1\$s" to "Nivel · %1\$s"),
            "finanzas_plan_column_figure" to ("Concept" to "Concepto"),
            // F11: `hasFixedIncome: false` said in the app's own words. The label is NOT the income total's label — that is
            // the whole point: «Ingresos fijos 0,00 €» only implied the fact (README `:230`, `plan.ts:1071-1072`).
            "finanzas_plan_income_fixed" to ("Fixed income recorded" to "Ingresos fijos registrados"),
            "finanzas_plan_no_fixed_income" to ("None recorded" to "No hay ninguno registrado"),
        )
        for ((key, pair) in expected) {
            assertEquals("$key (en)", pair.first, english[key])
            assertEquals("$key (es)", pair.second, spanish[key])
        }
        // F11: the new row is not the income total's label under another spelling — that label is exactly what only IMPLIED
        // the fact — and neither of its two strings carries a figure: the flag is a fact, not an amount (S2, S4).
        assertNotEquals(
            "the fixed-income row reused the total's label, so it would still only imply the fact",
            spanish.getValue("finanzas_plan_income_total"),
            spanish.getValue("finanzas_plan_income_fixed"),
        )
        for (key in listOf("finanzas_plan_income_fixed", "finanzas_plan_no_fixed_income")) {
            for ((name, strings) in mapOf("app-strings.json" to english, "app-strings.es.json" to spanish)) {
                val text = strings.getValue(key)
                assertTrue("$name/$key is blank", text.isNotBlank())
                assertTrue("$name/$key carries a figure: $text", text.none { it.isDigit() })
            }
        }
        // L6: the notice is the app's own sentence and names nothing of finanzas' prose, and the two languages say it
        // differently — so a copy-paste between them fails.
        val noticeEn = english.getValue("finanzas_plan_server_notice")
        val noticeEs = spanish.getValue("finanzas_plan_server_notice")
        assertNotEquals(noticeEn, noticeEs)
        assertTrue("$noticeEn", noticeEn.isNotBlank() && noticeEn.none { it.isDigit() })
        assertTrue("$noticeEs", noticeEs.isNotBlank() && noticeEs.none { it.isDigit() })
        // Every key of the page exists in BOTH catalogues with the same placeholders, which is what gen-strings enforces.
        val planKeys = english.keys.filter { it.startsWith("finanzas_plan_") }
        assertTrue("the page's keys are there: $planKeys", planKeys.size >= 45)
        for (key in planKeys) {
            assertTrue("$key is missing from the Spanish catalogue", key in spanish)
            assertEquals(
                "the placeholders of $key differ",
                Regex("""%(\d+\$)?[a-zA-Z%]""").findAll(english.getValue(key)).map { it.value }.toList(),
                Regex("""%(\d+\$)?[a-zA-Z%]""").findAll(spanish.getValue(key)).map { it.value }.toList(),
            )
        }
    }
}
