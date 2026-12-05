package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasAnswer
import com.kenai.android.core.FinanzasDashboard
import com.kenai.android.core.FinanzasDashboardCashflow
import com.kenai.android.core.FinanzasDashboardDecode
import com.kenai.android.core.FinanzasDashboardLabels
import com.kenai.android.core.FinanzasDashboardMonthSource
import com.kenai.android.core.FinanzasDashboardRows
import com.kenai.android.core.FinanzasDecode
import com.kenai.android.core.FinanzasFormat
import com.kenai.android.core.FinanzasLabels
import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasPageRows
import com.kenai.android.core.FinanzasPageView
import com.kenai.android.core.FinanzasPlanLabels
import com.kenai.android.core.FinanzasProgressStatus
import com.kenai.android.core.FinanzasReadResult
import com.kenai.android.core.FinanzasReadState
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
 * The dashboard page's own words, one per member, in ONE place because C1's and C2's page tests must hand the dashboard
 * presenter its labels too and draw none of them: their assertions are about the list and plan pages.
 */
internal class FakeDashboardLabels : FinanzasDashboardLabels {
    override val columnFigure = "D-col-figure"
    override val columnAmount = "D-col-amount"
    override val monthSource = "D-month-source"
    override val planHeading = "D-plan-now"
    override fun planMonthDiffers(planMonth: String): String = "D-plan-differs($planMonth)"
    override val planWindow = "D-plan-window"
    override val planWindowEnded = "D-plan-window-ended"
    override val planWindowNotStarted = "D-plan-window-not-started"
    override val noDataYet = "D-no-data-yet"
    override val partial = "D-partial"
    override val serverNotice = "D-notice"
    override val noData = "D-no-data"
    override val monthNoData = "D-month-no-data"
    override val headlineAvailable = "D-available"
    override val headlineMarginAfterVariable = "D-available-after-variable"
    override val headlineVariableEstimate = "D-variable-estimate"
    override val headlineStartingLiquid = "D-starting-liquid"
    override val headlineCommitted = "D-committed"
    override val headlineVerdict = "D-verdict"
    override val planState = "D-plan-state"
    override val planNoGoal = "D-plan-no-goal"
    override val planGoal = "D-plan-goal"
    override val planReserved = "D-plan-reserved"
    override val planRoom = "D-plan-room"
    override val planGap = "D-plan-gap"
    override val planFreeBeforeSpending = "D-plan-free-before"
    override val planNoCutOutcome = "D-plan-no-cut"
    override val planWithCutsOutcome = "D-plan-with-cuts"
    override val planDistanceToGoal = "D-plan-distance"
    override val progressWithoutCapSpent = "D-progress-without-cap"
    override fun progressCap(name: String): String = "D-progress-cap($name)"
    override fun progressSpent(name: String): String = "D-progress-spent($name)"
    override fun progressOver(name: String): String = "D-progress-over($name)"
    override fun progressStatus(name: String): String = "D-progress-status($name)"
    override fun seriesState(month: String): String = "D-series-state($month)"
    override fun seriesIncome(month: String): String = "D-series-income($month)"
    override fun seriesExpense(month: String): String = "D-series-expense($month)"
    override fun seriesActualExpense(month: String): String = "D-series-actual($month)"
    override fun seriesEstimate(month: String): String = "D-series-estimate($month)"
    override fun cashflowIncome(month: String): String = "D-cashflow-income($month)"
    override fun cashflowExpense(month: String): String = "D-cashflow-expense($month)"
    override fun cashflowNet(month: String): String = "D-cashflow-net($month)"
    override val categoriesTotal = "D-categories-total"
    override fun categoryAmount(name: String): String = "D-category-amount($name)"
    override fun categoryShare(name: String): String = "D-category-share($name)"
    override fun categoryMedian(name: String): String = "D-category-median($name)"
    override val categoryNoHistory = "D-no-history"
    override val debtsTotalOutstanding = "D-debts-total"
    override val debtsMonthlyInstallments = "D-debts-installments"
    override val debtsUnknownCount = "D-debts-unknown-count"
    override fun debtOutstanding(name: String): String = "D-debt-outstanding($name)"
    override fun debtInstallment(name: String): String = "D-debt-installment($name)"
    override val debtNoInstallment = "D-no-installment"
    override fun cardDeclaredDebt(name: String): String = "D-card-debt($name)"
    override fun cardLimit(name: String): String = "D-card-limit($name)"
    override val cardLimitUnknown = "D-card-limit-unknown"
    override fun cardStatementBalance(name: String): String = "D-card-statement($name)"
    override fun cardEvidenceDifference(name: String): String = "D-card-difference($name)"
    override val positionTengo = "D-position-tengo"
    override val positionDebo = "D-position-debo"
    override val positionNeto = "D-position-neto"
    override val positionNetoIncomplete = "D-position-neto-incomplete"
    override val positionPorPercibir = "D-position-por-percibir"
    override val positionTengoUnknown = "D-position-tengo-unknown"
    override val positionDeboUnknown = "D-position-debo-unknown"
    override val positionPorPercibirUnknown = "D-position-por-percibir-unknown"
    override val dataPendingMovements = "D-data-pending"
    override val dataAccountsWithoutBalance = "D-data-accounts"
    override val dataUnverifiedDebts = "D-data-unverified"
    override val dataPartialMonths = "D-data-partial-months"
    override val dataIncompleteMonths = "D-data-incomplete-months"
    override val dataCardsWithoutDeclaredDebt = "D-data-cards"
}

/**
 * KN-38 T5/C2b (S1, S2, S4, S9, S10, S11, L4, L6): what the DASHBOARD page SAYS, decided in pure code. Every figure below is
 * the sample's own — the tests decode the REAL fixtures with the REAL decoder — and the page's words are unique fakes, so a
 * swapped entry, a recomputed number, a hand-formatted figure, a server sentence or a raw enum cannot pass.
 *
 * The whole page is pinned as an ordered list of `label to value` pairs: a figure the fixture does not carry, a figure drawn
 * through the wrong formatter entry and a figure that vanished all fail the same assertion.
 */
class FinanzasDashboardRowsTest {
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

    /** Only the two page-title sentences are read from C1's interface: the dashboard draws no list state of its own. */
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
    private val D = FakeDashboardLabels()
    private val P = noopPlan()
    private val es: Locale = Locale.forLanguageTag("es")
    private val en: Locale = Locale.ENGLISH
    private val minus = FinanzasFormat.MINUS.toString()

    private fun data(name: String): JSONObject = JSONObject(Fixtures.text(name)).getJSONObject("data")

    private fun dashboard(name: String): FinanzasDashboard = requireNotNull(FinanzasDashboardDecode.dashboard(data(name))) {
        "$name is not the dashboard answer this app reads"
    }

    private fun march(): FinanzasDashboard = dashboard("dashboard.json")

    private fun direct(dashboard: FinanzasDashboard?, locale: Locale = es): FinanzasPageView.Rows =
        FinanzasDashboardRows.of(dashboard, locale, W, L, D)

    private fun view(
        state: FinanzasReadState,
        locale: Locale = es,
    ): FinanzasPageView = FinanzasPageRows.of(state, FinanzasPage.DASHBOARD, locale, W, L, P, D)

    private fun loaded(locale: Locale = es, answer: FinanzasDashboard = march()): FinanzasPageView.Rows {
        val view = view(FinanzasReadState.Loaded(FinanzasAnswer.Dashboard(answer)), locale)
        assertTrue("a page of rows was expected, got $view", view is FinanzasPageView.Rows)
        return view as FinanzasPageView.Rows
    }

    /** The page as an ordered list of `label to value`: the whole page, not a sample of it. */
    private fun pairs(view: FinanzasPageView.Rows): List<Pair<String, String>> =
        view.rows.flatMap { row -> row.lines.map { it.label to it.value } }

    private fun valueOf(view: FinanzasPageView.Rows, label: String): String =
        requireNotNull(view.rows.firstOrNull { row -> row.lines.any { it.label == label } }) {
            "the page does not draw «$label»: ${pairs(view)}"
        }.lines.first { it.label == label }.value

    private fun values(view: FinanzasPageView.Rows): List<String> =
        listOf(view.title) + listOfNotNull(view.note) + view.rows.flatMap { row -> row.lines.map { it.value } }

    private fun figures(view: FinanzasPageView.Rows): List<String> = values(view).filter { text -> text.any { it.isDigit() } }

    private fun mag(cents: Long?, locale: Locale = es): String = FinanzasFormat.magnitude(cents, locale, W).text

    private fun signed(cents: Long?, locale: Locale = es): String = FinanzasFormat.money(cents, locale, W).text

    private fun month(raw: String?): String = FinanzasPageRows.monthLabel(raw, es, W.unknown)

    // ── The whole page, pinned ────────────────────────────────────────────────────────────────────

    @Test fun theDashboardPageDrawsTheAnswersOwnFiguresUnderTheirOwnLabels() {
        val answer = march()
        val view = loaded()
        assertEquals("L-page-dashboard@marzo de 2026", view.title)
        assertEquals(listOf(D.columnFigure, D.columnAmount), view.header)
        assertEquals(
            listOf(
                D.monthSource to W.monthExplicit,
                D.headlineAvailable to "5.776,00 €",
                // F5: the answer's own breakdown of the figure above — what is really left, then the estimate it subtracts.
                D.headlineMarginAfterVariable to "5.181,50 €",
                D.headlineVariableEstimate to "594,50 €",
                D.headlineStartingLiquid to "4.231,00 €",
                D.headlineCommitted to "955,00 €",
                D.headlineVerdict to W.verdictPositive,
                // S11: the inner plan is the plan of NOW (2026-06), never the asked month's (2026-03), and the page says so.
                D.planHeading to "junio de 2026",
                D.planMonthDiffers("junio de 2026") to "marzo de 2026",
                // F6: the sample answers `afterEnd: true` (now = 2026-12, the window ends 2026-06), so the block says it.
                D.planWindow to D.planWindowEnded,
                D.planState to D.noDataYet,
                D.planGoal to "1.200,00 €",
                D.planReserved to "1.200,00 €",
                D.planRoom to "100,00 €",
                D.planGap to "10,00 €",
                D.planFreeBeforeSpending to "100,00 €",
                D.planNoCutOutcome to minus + "110,00 €",
                D.planWithCutsOutcome to minus + "10,00 €",
                D.planDistanceToGoal to "29,50 €",
                D.progressWithoutCapSpent to D.noDataYet,
                D.progressCap("Compras") to "50,00 €",
                D.progressSpent("Compras") to D.noDataYet,
                D.progressOver("Compras") to D.noDataYet,
                D.progressStatus("Compras") to D.noDataYet,
                D.progressCap("Ocio") to "100,00 €",
                D.progressSpent("Ocio") to D.noDataYet,
                D.progressOver("Ocio") to D.noDataYet,
                D.progressStatus("Ocio") to D.noDataYet,
                D.seriesIncome("enero de 2026") to "2.500,00 €",
                D.seriesExpense("enero de 2026") to "391,00 €",
                D.seriesActualExpense("enero de 2026") to "391,00 €",
                D.seriesEstimate("enero de 2026") to "0,00 €",
                D.seriesIncome("febrero de 2026") to "2.500,00 €",
                D.seriesExpense("febrero de 2026") to "848,00 €",
                D.seriesActualExpense("febrero de 2026") to "848,00 €",
                D.seriesEstimate("febrero de 2026") to "391,00 €",
                D.seriesIncome("marzo de 2026") to "2.500,00 €",
                D.seriesExpense("marzo de 2026") to "1.042,34 €",
                D.seriesActualExpense("marzo de 2026") to "1.042,34 €",
                D.seriesEstimate("marzo de 2026") to "594,50 €",
                // F2/F3: the sample's `2026-04` point is `noDataYet` — its zeros (income, expense, actual) draw the app's own
                // word, and the estimate that is NOT zero (45800) is a real figure and is drawn.
                D.seriesState("abril de 2026") to D.noDataYet,
                D.seriesIncome("abril de 2026") to D.noDataYet,
                D.seriesExpense("abril de 2026") to D.noDataYet,
                D.seriesActualExpense("abril de 2026") to D.noDataYet,
                D.seriesEstimate("abril de 2026") to "458,00 €",
                D.cashflowIncome("enero de 2026") to "2.500,00 €",
                D.cashflowExpense("enero de 2026") to "391,00 €",
                D.cashflowNet("enero de 2026") to "2.109,00 €",
                D.cashflowIncome("febrero de 2026") to "2.500,00 €",
                D.cashflowExpense("febrero de 2026") to "848,00 €",
                D.cashflowNet("febrero de 2026") to "1.652,00 €",
                D.cashflowIncome("marzo de 2026") to "2.500,00 €",
                D.cashflowExpense("marzo de 2026") to "1.042,34 €",
                D.cashflowNet("marzo de 2026") to "1.457,66 €",
                // A `cashflow` row carries NO flag of its own: the samples' README documents `noDataYet` on a series
                // point only (README:268) and documents cashflow as «empty without history» with no flag (README:274),
                // so the flagged month's 0/0/0 row is drawn AS ANSWERED — three measured zeros — and the series'
                // own state row above is the one sentence that says the month has no data (README:319).
                D.cashflowIncome("abril de 2026") to "0,00 €",
                D.cashflowExpense("abril de 2026") to "0,00 €",
                D.cashflowNet("abril de 2026") to "0,00 €",
                D.categoriesTotal to "1.042,34 €",
                D.categoryAmount("Vivienda") to "700,00 €",
                D.categoryShare("Vivienda") to "67,16 %",
                D.categoryMedian("Vivienda") to D.categoryNoHistory,
                D.categoryAmount("Ocio") to "150,00 €",
                D.categoryShare("Ocio") to "14,39 %",
                D.categoryMedian("Ocio") to "60,00 €",
                D.categoryAmount("Suministros") to "95,00 €",
                D.categoryShare("Suministros") to "9,11 %",
                D.categoryMedian("Suministros") to D.categoryNoHistory,
                D.categoryAmount("Restauración") to "85,00 €",
                D.categoryShare("Restauración") to "8,16 %",
                D.categoryMedian("Restauración") to D.categoryNoHistory,
                D.categoryAmount("Sin categoría") to "12,34 €",
                D.categoryShare("Sin categoría") to "1,18 %",
                D.categoryMedian("Sin categoría") to "19,50 €",
                D.debtsTotalOutstanding to "2.450,00 €",
                D.debtsMonthlyInstallments to "135,00 €",
                D.debtsUnknownCount to "0",
                D.debtOutstanding("Acreedor de ejemplo A") to "900,00 €",
                D.debtInstallment("Acreedor de ejemplo A") to "90,00 €",
                D.debtOutstanding("Acreedor de ejemplo B") to "450,00 €",
                D.debtInstallment("Acreedor de ejemplo B") to "45,00 €",
                D.debtOutstanding("Tarjeta de ejemplo") to "600,00 €",
                // `installmentCents: null` is «sin cuota» — a debt with no installment, not an unknown amount.
                D.debtInstallment("Tarjeta de ejemplo") to D.debtNoInstallment,
                D.debtOutstanding("Acreedor de ejemplo C") to "300,00 €",
                D.debtInstallment("Acreedor de ejemplo C") to D.debtNoInstallment,
                D.debtOutstanding("Acreedor de ejemplo D") to "200,00 €",
                D.debtInstallment("Acreedor de ejemplo D") to D.debtNoInstallment,
                D.cardDeclaredDebt("Tarjeta de ejemplo") to "600,00 €",
                // `limitCents` is always null in this server: «límite desconocido», never `0,00 €` and never no line.
                D.cardLimit("Tarjeta de ejemplo") to D.cardLimitUnknown,
                D.cardStatementBalance("Tarjeta de ejemplo") to minus + "300,00 €",
                D.cardEvidenceDifference("Tarjeta de ejemplo") to "300,00 €",
                D.positionTengo to "4.231,00 €",
                D.positionDebo to "2.450,00 €",
                D.positionNeto to "1.781,00 €",
                D.positionPorPercibir to "0,00 €",
                D.dataPendingMovements to "3",
                D.dataUnverifiedDebts to "Acreedor de ejemplo B",
                D.dataIncompleteMonths to "febrero de 2026, abril de 2026",
                D.dataCardsWithoutDeclaredDebt to "0",
            ),
            pairs(view),
        )
        // L6: the answer carries the card's own Spanish note and the uncapped block's label, and the page says ONE sentence
        // of its own instead of drawing either.
        assertEquals(D.serverNotice, view.note)
        // Every figure the page draws is one the answer carried, drawn by the formatter: nothing is summed or re-derived.
        // 93 from C2b's page + F5's two breakdown rows + F6's one window row (the sample answers `afterEnd: true`),
        // + the two extra rows April's cashflow now draws beside its net: a cashflow row carries no flag of its own.
        assertEquals(98, pairs(view).size)
        assertEquals(answer.month, "2026-03")
        assertEquals(98, view.rows.size)
    }

    @Test fun thePageDrawsNoFigureTheAnswerDidNotCarry() {
        val answer = march()
        val view = loaded()
        val allowed = mutableSetOf<String>()
        fun both(one: Long?, other: Long? = null) {
            allowed += mag(one)
            allowed += signed(one)
            if (other != null) {
                allowed += mag(other)
                allowed += signed(other)
            }
        }
        both(answer.headline.availableToSpendCents)
        both(answer.headline.marginAfterVariableCents)
        both(answer.headline.variableEstimateCents)
        both(answer.headline.startingLiquidCents)
        both(answer.headline.committedCents)
        both(answer.plan.goalCents)
        both(answer.plan.reservedCents)
        both(answer.plan.roomCents)
        both(answer.plan.gapCents)
        both(answer.plan.freeBeforeSpendingCents)
        both(answer.plan.noCutOutcomeCents)
        both(answer.plan.withCutsOutcomeCents)
        both(answer.plan.distanceToGoalCents)
        both(answer.plan.progress.withoutCap.spentCents)
        both(answer.categories.totalCents)
        both(answer.debts.totalOutstandingCents)
        both(answer.debts.monthlyInstallmentsCents)
        both(answer.position.tengoCents)
        both(answer.position.deboCents)
        both(answer.position.netoCents)
        both(answer.position.porPercibirCents)
        for (point in answer.series) both(point.incomeCents, point.estimateCents)
        for (point in answer.series) allowed += mag(point.expenseCents)
        for (point in answer.series) allowed += mag(point.actualExpenseCents)
        for (row in answer.cashflow) both(row.incomeCents, row.expenseCents)
        for (row in answer.cashflow) both(row.netCents)
        for (line in answer.plan.progress.lines) both(line.capCents, line.spentCents)
        for (line in answer.plan.progress.lines) allowed += mag(line.overCents)
        for (line in answer.categories.lines) {
            both(line.amountCents)
            allowed += FinanzasFormat.percentage(line.shareBasisPoints, es, W).text
            allowed += line.medianCents?.let { mag(it) } ?: D.categoryNoHistory
        }
        for (debt in answer.debts.items) both(debt.outstandingCents, debt.installmentCents)
        for (card in answer.cards) both(card.declaredDebtCents, card.statementBalanceCents)
        for (card in answer.cards) both(card.evidenceDifferenceCents)
        // Counts, and the months the answer names: the only other digit-bearing strings the page may say.
        allowed += FinanzasPageRows.digits(answer.debts.unknownCount)
        allowed += FinanzasPageRows.digits(answer.dataQuality.pendingMovements)
        allowed += FinanzasPageRows.digits(answer.dataQuality.cardsWithoutDeclaredDebt)
        val months = listOf(answer.month, answer.plan.month, answer.plan.progress.month, answer.categories.month) +
            answer.series.map { it.month } + answer.cashflow.map { it.month } + answer.plan.months.map { it.month } +
            answer.baseMonths + answer.dataQuality.partialMonths + answer.dataQuality.incompleteMonths
        allowed += months.map { month(it) }
        allowed += "L-page-dashboard@" + month(answer.month)
        allowed += answer.dataQuality.incompleteMonths.joinToString(", ") { month(it) }
        allowed += answer.dataQuality.partialMonths.joinToString(", ") { month(it) }
        assertEquals(
            "a figure outside the answer's own fields: ${figures(view)}",
            emptyList<String>(),
            figures(view).filter { it !in allowed },
        )
        assertTrue("the page draws figures, so the check is not vacuous", figures(view).size >= 40)
    }

    // ── S11: the inner plan is always «el plan de ahora» ──────────────────────────────────────────

    @Test fun theInnerPlanIsAlwaysThePlanOfNowAndSaysWhenItsMonthIsNotTheOneAsked() {
        val answer = march()
        val view = loaded()
        // The sample asks 2026-03 and the plan answers 2026-06: two months, and the page names BOTH.
        assertTrue(answer.planMonthDiffersFromTheMonthAsked)
        assertEquals("junio de 2026", valueOf(view, D.planHeading))
        assertEquals("marzo de 2026", valueOf(view, D.planMonthDiffers("junio de 2026")))
        assertNotEquals(valueOf(view, D.planHeading), valueOf(view, D.planMonthDiffers("junio de 2026")))
        // The block is labelled as the plan of now even when the two months happen to be equal — it is always the plan of now.
        val same = answer.copy(plan = answer.plan.copy(month = answer.month))
        assertTrue(!same.planMonthDiffersFromTheMonthAsked)
        val equal = loaded(answer = same)
        assertEquals("marzo de 2026", valueOf(equal, D.planHeading))
        // ... and then there is NO months-differ row: the comparison decides it, and the row's absence is pinned by the page.
        assertTrue(
            "a months-differ row survived equal months: ${pairs(equal)}",
            pairs(equal).none { (label, _) -> label.startsWith("D-plan-differs") },
        )
        assertTrue(pairs(equal).any { (label, _) -> label == D.planState })
        // A month the build cannot name is never drawn raw: C1's own label answers the unknown word on both rows (S5).
        val odd = answer.copy(plan = answer.plan.copy(month = "ZZRAWZZ-06"))
        val oddView = loaded(answer = odd)
        assertEquals(W.unknown, valueOf(oddView, D.planHeading))
        // The sentence's own slot is the plan's month, which could not be named; its value is the month actually asked.
        assertEquals("marzo de 2026", valueOf(oddView, D.planMonthDiffers(W.unknown)))
        assertTrue("a raw month reached the page: ${values(oddView)}", values(oddView).none { it.contains("ZZRAWZZ") })
    }

    // ── F5: the headline's own breakdown, right under the figure it breaks down ────────────────────

    @Test fun theHeadlineDrawsItsOwnBreakdownRightUnderTheFigureItBreaksDown() {
        val answer = march()
        val view = loaded()
        // The answer's own figures, in the order the answer's KDoc ties them: available, what is really left after the
        // variable estimate, that estimate, and only then the rest of the block.
        val headline = pairs(view).filter { (label, _) ->
            label in setOf(
                D.headlineAvailable, D.headlineMarginAfterVariable, D.headlineVariableEstimate, D.headlineStartingLiquid,
            )
        }
        assertEquals(
            listOf(
                D.headlineAvailable to "5.776,00 €",
                D.headlineMarginAfterVariable to "5.181,50 €",
                D.headlineVariableEstimate to "594,50 €",
                D.headlineStartingLiquid to "4.231,00 €",
            ),
            headline,
        )
        // The margin is the SIGNED family: `verdict` is nothing but its sign, so a minus of its own is drawn once.
        val negativeMargin = answer.copy(headline = answer.headline.copy(marginAfterVariableCents = -10000))
        assertEquals(minus + "100,00 €", valueOf(loaded(answer = negativeMargin), D.headlineMarginAfterVariable))
        // The estimate is a spend, so it is a MAGNITUDE: a minus it does not carry is not invented but answered as the
        // unknown word, exactly like the series' estimate of the same simulator figure.
        val negativeEstimate = answer.copy(headline = answer.headline.copy(variableEstimateCents = -59450))
        assertEquals(W.unknown, valueOf(loaded(answer = negativeEstimate), D.headlineVariableEstimate))
        // Both languages, the same two rows: only the separators and the decimal mark follow the owner's locale.
        val english = loaded(en)
        assertEquals("5,181.50 €", valueOf(english, D.headlineMarginAfterVariable))
        assertEquals("594.50 €", valueOf(english, D.headlineVariableEstimate))
        assertEquals("5,776.00 €", valueOf(english, D.headlineAvailable))
    }

    // ── F6: where the goal's window stands, and only when the answer says it is outside it ─────────

    @Test fun thePlanBlockSaysWhenTheGoalsWindowHasEndedOrHasNotStarted() {
        val answer = march()
        // The sample answers `afterEnd: true` (the window 2026-03…2026-06 is over and the block shows its last month).
        assertTrue(answer.plan.afterEnd && !answer.plan.beforeStart)
        assertEquals(D.planWindowEnded, valueOf(loaded(), D.planWindow))
        // The other state is the other sentence: the window has not begun.
        val before = answer.copy(plan = answer.plan.copy(beforeStart = true, afterEnd = false))
        assertEquals(D.planWindowNotStarted, valueOf(loaded(answer = before), D.planWindow))
        // Inside the window — both flags false — there is NO row: the answer says `now` is inside it and the page says nothing.
        val inside = answer.copy(plan = answer.plan.copy(beforeStart = false, afterEnd = false))
        assertTrue(
            "a window row survived a window that contains now: ${pairs(loaded(answer = inside))}",
            pairs(loaded(answer = inside)).none { (label, _) -> label == D.planWindow },
        )
        // The same from the sample that answers both flags false: an empty database inside its own window.
        val empty = dashboard("empty-db-dashboard.json")
        assertTrue(!empty.plan.beforeStart && !empty.plan.afterEnd)
        val emptyView = loaded(answer = empty)
        assertTrue(
            "a window row survived an answer with no flag: ${pairs(emptyView)}",
            pairs(emptyView).none { (label, _) -> label == D.planWindow },
        )
        // The two states are two different words, and neither is a figure: the month is beside the heading, not here.
        assertNotEquals(D.planWindowEnded, D.planWindowNotStarted)
        for (view in listOf(loaded(), loaded(en), loaded(locale = en, answer = before))) {
            val row = pairs(view).single { (label, _) -> label == D.planWindow }
            assertTrue("a window sentence carries a digit: $row", row.second.none { it.isDigit() })
        }
    }

    // ── S10: which formatter entry each family got, and why ───────────────────────────────────────

    @Test fun aSignedFigureKeepsItsMinusAndAMagnitudeNeverGetsOne() {
        val view = loaded()
        // `cards[0].statementBalanceCents` is -30000 in the sample: a SIGNED figure, drawn through `money`, minus included.
        assertEquals(minus + "300,00 €", valueOf(view, D.cardStatementBalance("Tarjeta de ejemplo")))
        assertEquals(FinanzasFormat.MINUS, valueOf(view, D.cardStatementBalance("Tarjeta de ejemplo")).first())
        // The same in the plan block's two outcomes, which the sample answers negative.
        assertEquals(minus + "110,00 €", valueOf(view, D.planNoCutOutcome))
        assertEquals(minus + "10,00 €", valueOf(view, D.planWithCutsOutcome))
        // A cashflow net that is negative says so: it is the signed family, and a minus of its own is drawn once.
        val answer = march()
        val negativeNet = answer.copy(
            cashflow = answer.cashflow.map { if (it.month == "2026-01") it.copy(netCents = -210900) else it },
        )
        assertEquals(minus + "2.109,00 €", valueOf(loaded(answer = negativeNet), D.cashflowNet("enero de 2026")))
        // A MAGNITUDE is never given a minus the contract does not carry (S10): negative bytes in that family are refused as
        // an unknown, never drawn as the minus `money` would draw.
        val broken = answer.copy(
            categories = answer.categories.copy(
                totalCents = -104234,
                lines = answer.categories.lines.map { it.copy(amountCents = -70000) },
            ),
            series = answer.series.map { it.copy(incomeCents = -250000) },
        )
        val brokenView = loaded(answer = broken)
        assertEquals(W.unknown, valueOf(brokenView, D.categoriesTotal))
        assertEquals(W.unknown, valueOf(brokenView, D.categoryAmount("Vivienda")))
        assertEquals(W.unknown, valueOf(brokenView, D.seriesIncome("enero de 2026")))
        for (label in listOf(D.categoriesTotal, D.categoryAmount("Vivienda"), D.seriesIncome("enero de 2026"))) {
            assertTrue("$label carries a minus a magnitude must not have", valueOf(brokenView, label).none { it == FinanzasFormat.MINUS })
        }
        // A real zero is still a figure when NOTHING marks the block as without data: the answer said zero, and zero is a
        // figure (S2). F2/F3 only change the zeros that sit UNDER a `noDataYet` flag — `2026-01`'s estimate carries no flag.
        assertEquals("0,00 €", valueOf(view, D.seriesEstimate("enero de 2026")))
        assertNotEquals(W.unknown, valueOf(view, D.seriesEstimate("enero de 2026")))
    }

    @Test fun aShareIsAPercentageOfTheAnswersOwnBasisPoints() {
        val view = loaded()
        // `shareBasisPoints` is basis points: 6716 is 67,16 %, and a factor of 100 is the difference between a share and a
        // figure nobody sent.
        assertEquals("67,16 %", valueOf(view, D.categoryShare("Vivienda")))
        assertEquals("1,18 %", valueOf(view, D.categoryShare("Sin categoría")))
        assertEquals("67.16%", valueOf(loaded(en), D.categoryShare("Vivienda")))
        // A whole share never says its decimals, and a real zero is a percentage of zero, not an unknown.
        val whole = march().copy(
            categories = march().categories.copy(lines = listOf(march().categories.lines.first().copy(shareBasisPoints = 10000))),
        )
        assertEquals("100 %", valueOf(loaded(answer = whole), D.categoryShare("Vivienda")))
        val zero = march().copy(
            categories = march().categories.copy(lines = listOf(march().categories.lines.first().copy(shareBasisPoints = 0))),
        )
        assertEquals("0 %", valueOf(loaded(answer = zero), D.categoryShare("Vivienda")))
        // A negative share is a broken answer: the formatter refuses it, and no minus is drawn.
        val negative = march().copy(
            categories = march().categories.copy(lines = listOf(march().categories.lines.first().copy(shareBasisPoints = -6716))),
        )
        assertEquals(W.unknown, valueOf(loaded(answer = negative), D.categoryShare("Vivienda")))
    }

    @Test fun aCountIsDrawnAsDigitsAndNeverAsMoney() {
        val view = loaded()
        assertEquals("0", valueOf(view, D.debtsUnknownCount))
        assertEquals("3", valueOf(view, D.dataPendingMovements))
        assertEquals("0", valueOf(view, D.dataCardsWithoutDeclaredDebt))
        for (label in listOf(D.debtsUnknownCount, D.dataPendingMovements, D.dataCardsWithoutDeclaredDebt)) {
            val drawn = valueOf(view, label)
            assertTrue("$label is a count: $drawn", drawn.all { it.isDigit() })
        }
    }

    // ── S2: an absent figure is the app's own word, never a zero ──────────────────────────────────

    @Test fun anAbsentLimitSaysLimitUnknownAndNeverZero() {
        val view = loaded()
        val answer = march()
        assertNull(answer.cards.single().limitCents)
        assertEquals(D.cardLimitUnknown, valueOf(view, D.cardLimit("Tarjeta de ejemplo")))
        assertTrue("a null limit was drawn as a figure", valueOf(view, D.cardLimit("Tarjeta de ejemplo")).none { it.isDigit() })
        // R3-001: the line is always there, so a reader cannot take the missing line for a limit of nothing.
        assertTrue(pairs(view).any { (label, _) -> label == D.cardLimit("Tarjeta de ejemplo") })
        // A limit the answer DOES carry is a magnitude, drawn as money is drawn — and it is a different string from the word.
        val withLimit = answer.copy(cards = answer.cards.map { it.copy(limitCents = 50000) })
        val limitDrawn = valueOf(loaded(answer = withLimit), D.cardLimit("Tarjeta de ejemplo"))
        assertEquals("500,00 €", limitDrawn)
        assertNotEquals(D.cardLimitUnknown, limitDrawn)
        // A category's `medianCents: null` is «sin historial», never `0,00 €` either (S2).
        assertNull(answer.categories.lines.first().medianCents)
        assertEquals(D.categoryNoHistory, valueOf(view, D.categoryMedian("Vivienda")))
        // And a debt's outstanding amount that was never declared is the unknown word, never a zero (S2).
        val undeclared = answer.copy(debts = answer.debts.copy(items = answer.debts.items.map { it.copy(outstandingCents = null) }))
        assertEquals(W.unknown, valueOf(loaded(answer = undeclared), D.debtOutstanding("Acreedor de ejemplo A")))
    }

    @Test fun aPointWithoutDataDrawsItsZerosAsTheAppWordAndItsRealFigureAsAFigure() {
        // F2/F3, ONE rule: under a `noDataYet` flag a zero is NOT a measurement and a non-zero figure IS drawn.
        // `dashboard.json`'s last point (2026-04) answers 0/0/0 and `estimateCents: 45800`.
        val point = march().series.first { it.month == "2026-04" }
        assertTrue(point.noDataYet)
        assertEquals(0L, point.incomeCents)
        assertEquals(0L, point.expenseCents)
        assertEquals(0L, point.actualExpenseCents)
        assertEquals(45800L, point.estimateCents)
        val view = loaded()
        val april = "abril de 2026"
        for (label in listOf(D.seriesIncome(april), D.seriesExpense(april), D.seriesActualExpense(april))) {
            assertEquals("$label drew a zero as a measurement", D.noDataYet, valueOf(view, label))
        }
        // The estimate is 45800: not a zero, so it is the answer's own figure, drawn through the magnitude entry.
        assertEquals("458,00 €", valueOf(view, D.seriesEstimate(april)))
        // ... and the month's own state row still says what the flag says.
        assertEquals(D.noDataYet, valueOf(view, D.seriesState(april)))
        // The `2099-01` point of the other sample is the same rule with another figure: 13234 drawn, its zeros as words.
        val noData = loaded(answer = dashboard("dashboard-sin-datos.json"))
        assertEquals("132,34 €", valueOf(noData, D.seriesEstimate("enero de 2099")))
        assertEquals(D.noDataYet, valueOf(noData, D.seriesIncome("enero de 2099")))
        assertEquals(D.noDataYet, valueOf(noData, D.seriesExpense("enero de 2099")))
        // The English page follows the same rule: one behaviour, both languages, only the separators change.
        assertEquals("458.00 €", valueOf(loaded(en), D.seriesEstimate("April 2026")))
        // A `partial` point keeps its figures — they are measurements, the month is not over — and says the app's word too.
        val partial = march().copy(
            series = march().series.map { if (it.month == "2026-03") it.copy(partial = true) else it },
        )
        val partialView = loaded(answer = partial)
        assertEquals("1.042,34 €", valueOf(partialView, D.seriesActualExpense("marzo de 2026")))
        assertEquals(D.partial, valueOf(partialView, D.seriesState("marzo de 2026")))
        assertNotEquals(D.noDataYet, D.partial)
    }

    // ── A `cashflow` row is drawn as the answer carries it: cashflow has no `noDataYet` of its own ──

    @Test fun aCashflowRowIsAlwaysDrawnAsTheAnswerCarriesItEvenThroughAFlaggedMonth() {
        val answer = march()
        val view = loaded()
        // `dashboard.json`'s `2026-04` point is `noDataYet` in the SERIES and its cashflow row answers 0/0/0. The samples'
        // README puts the flag on a series point only (README:268) and documents NO flag on cashflow — «`data.cashflow` |
        // **empty** without history» (README:274) — so that all-zero row may be a computed zero and is drawn as answered:
        // the marker that says the month has no data stays on the series point's own row (README:319: «a real zero is not
        // the same as no data»). The cashflow block never borrows a series flag again.
        assertTrue(answer.series.first { it.month == "2026-04" }.noDataYet)
        assertEquals("0,00 €", valueOf(view, D.cashflowIncome("abril de 2026")))
        assertEquals("0,00 €", valueOf(view, D.cashflowExpense("abril de 2026")))
        assertEquals("0,00 €", valueOf(view, D.cashflowNet("abril de 2026")))
        // The month's own state lives where the README puts it: the series point's row, and nowhere else.
        assertEquals(D.noDataYet, valueOf(view, D.seriesState("abril de 2026")))
        // A month WITH data keeps its own three figures, exactly as it did before.
        assertEquals("2.500,00 €", valueOf(view, D.cashflowIncome("marzo de 2026")))
        assertEquals("1.042,34 €", valueOf(view, D.cashflowExpense("marzo de 2026")))
        assertEquals("1.457,66 €", valueOf(view, D.cashflowNet("marzo de 2026")))
        // A cashflow month with NO `series` point is marked by nothing and keeps the figures it carries.
        val unmarked = answer.copy(cashflow = answer.cashflow + FinanzasDashboardCashflow("2026-05", 100000, 40000, 60000))
        assertEquals("600,00 €", valueOf(loaded(answer = unmarked), D.cashflowNet("mayo de 2026")))
    }

    @Test fun aCashflowZeroIsARealZeroWhateverTheSeriesMarks() {
        val answer = march()
        assertTrue(answer.series.first { it.month == "2026-04" }.noDataYet)
        // A CONSTRUCTED answer: a month flagged no data whose cashflow carries a real income — every figure is drawn as it
        // arrives, and the zero expense among them is a measured zero, because cashflow never substitutes for a flag the
        // answer does not carry on it (README:274 of the samples folder: no flag is documented there).
        val mixed = answer.copy(
            cashflow = answer.cashflow.map {
                if (it.month == "2026-04") it.copy(incomeCents = 100000, expenseCents = 0, netCents = 100000) else it
            },
        )
        val view = loaded(answer = mixed)
        assertEquals("1.000,00 €", valueOf(view, D.cashflowIncome("abril de 2026")))
        assertEquals("0,00 €", valueOf(view, D.cashflowExpense("abril de 2026")))
        assertEquals("1.000,00 €", valueOf(view, D.cashflowNet("abril de 2026")))
        // A negative net keeps its minus: the signed family draws the answer's sign, never a second one.
        val negative = answer.copy(
            cashflow = answer.cashflow.map {
                if (it.month == "2026-04") it.copy(expenseCents = 50000, netCents = -50000) else it
            },
        )
        assertEquals(minus + "500,00 €", valueOf(loaded(answer = negative), D.cashflowNet("abril de 2026")))
        // The sample's own ALL-ZERO row (2026-04, 0/0/0 in `dashboard.json`) is three figure rows of `0,00 €`, never one
        // no-data word row: a real zero stays a figure, and the series' state row above says the month is empty (README:319).
        val zeroed = pairs(loaded()).filter { (label, _) -> label.startsWith("D-cashflow") && label.endsWith("abril de 2026)") }
        assertEquals("the all-zero row is not three rows: $zeroed", 3, zeroed.size)
        assertTrue("a no-data word was drawn on the cashflow block: $zeroed", zeroed.none { (_, drawn) -> drawn == D.noDataYet })
        for ((label, drawn) in zeroed) assertEquals("$label drew something other than the measured zero", "0,00 €", drawn)
    }

    // ── F1: no goal means no goal figure; F2/F3: the plan block and the progress under their own flags ─

    @Test fun aDashboardWithoutAGoalSaysThereIsNoGoalAndDrawsNoGoalFigure() {
        // README:292 of the samples folder: `goalCents: 0` without a goal. That zero is the ABSENCE of a goal, so no goal
        // figure is drawn and the page says its own word — neither the no-data word nor the unknown word: three sentences.
        val empty = dashboard("empty-db-dashboard.json")
        assertTrue("the sample is the one without a goal", !empty.plan.hasGoal)
        assertEquals(0L, empty.plan.goalCents)
        val view = loaded(answer = empty)
        assertEquals(D.planNoGoal, valueOf(view, D.planGoal))
        assertTrue("a goal figure was drawn without a goal", valueOf(view, D.planGoal).none { it.isDigit() })
        assertEquals(3, setOf(D.planNoGoal, D.noDataYet, W.unknown).size)
        // With a goal the goal is drawn as the answer carries it, and the no-goal word is not drawn at all.
        val withGoal = loaded()
        assertEquals("1.200,00 €", valueOf(withGoal, D.planGoal))
        assertTrue("the no-goal word was drawn with a goal", pairs(withGoal).none { (_, value) -> value == D.planNoGoal })
    }

    @Test fun thePlanBlockDrawsItsProjectionsEvenWhenItsMonthHasNoDataYet() {
        val answer = march()
        assertTrue(answer.plan.noDataYet)
        assertTrue(answer.plan.progress.noDataYet)
        val view = loaded()
        // The projections are the answer's own figures and are drawn whatever the plan month's flag says: the deployed
        // sample answers `plan.noDataYet: true` WITH `roomCents: 10000`, `gapCents: 1000`, `noCutOutcomeCents: -11000` and
        // `distanceToGoalCents: 2950` (`dashboard.json`; the samples' README reads the flag as «true when the month has no
        // movement at all», README:297 of the samples folder), so the block draws them AS ANSWERED, not as no-data words.
        assertEquals("1.200,00 €", valueOf(view, D.planGoal))
        assertEquals("100,00 €", valueOf(view, D.planRoom))
        assertEquals("10,00 €", valueOf(view, D.planGap))
        // A PROJECTION at a real zero is drawn as the zero it is — never the no-data word — and only a `null`
        // (the distance without a goal) is the unknown word (S2). The block's ONE state row still says the flag.
        val zeroed = answer.copy(plan = answer.plan.copy(roomCents = 0, gapCents = 0))
        val zeroedView = loaded(answer = zeroed)
        assertEquals("0,00 €", valueOf(zeroedView, D.planRoom))
        assertEquals("0,00 €", valueOf(zeroedView, D.planGap))
        assertEquals("1.200,00 €", valueOf(zeroedView, D.planGoal))
        assertEquals(D.noDataYet, valueOf(zeroedView, D.planState))
        // A progress zero is no measurement either, and its STATUS word — `dentro | ritmo | pasado`, derived from the spend —
        // no longer asserts «dentro del límite» about a month with no data at all.
        for (label in listOf(D.progressWithoutCapSpent, D.progressSpent("Compras"), D.progressOver("Compras"))) {
            assertEquals("$label drew a zero as a measurement", D.noDataYet, valueOf(view, label))
        }
        assertEquals(D.noDataYet, valueOf(view, D.progressStatus("Compras")))
        // The cap itself is 5000: a figure the answer measured, and it is drawn through the magnitude entry.
        assertEquals("50,00 €", valueOf(view, D.progressCap("Compras")))
        // A progress line whose spend is NOT zero has data: its own figures and the answer's own status word are drawn.
        val spent = answer.copy(
            plan = answer.plan.copy(
                progress = answer.plan.progress.copy(
                    lines = answer.plan.progress.lines.map { if (it.category == "Compras") it.copy(spentCents = 1000) else it },
                ),
            ),
        )
        assertEquals("10,00 €", valueOf(loaded(answer = spent), D.progressSpent("Compras")))
        assertEquals(W.progressWithin, valueOf(loaded(answer = spent), D.progressStatus("Compras")))
    }

    /**
     * The flag says the plan MONTH has no movement rows; it governs the PROGRESS zeros (the month's own spend) and never
     * makes the block's own figures unknown: a CONFIGURED figure (the goal at `dashboard.ts:700`, the reservation at
     * `dashboard.ts:710` → `plan.ts:2505`, a cap at `plan.ts:979`) AND a PROJECTED one (`plan.roomCents` at `plan.ts:2515`,
     * the four outcomes at `plan.ts:2903–2907`) keep their own values, a real `0,00 €` included — the deployed sample draws
     * `plan.noDataYet: true` beside `roomCents: 10000`, `gapCents: 1000`, `noCutOutcomeCents: -11000` and
     * `distanceToGoalCents: 2950` (`dashboard.json`; the flag is the plan month's, README:297 of the samples folder).
     */
    @Test fun aPlanProjectionUnderTheNoDataFlagIsDrawnExactlyAsTheAnswerCarriedIt() {
        val answer = march()
        assertTrue(answer.plan.noDataYet && answer.plan.progress.noDataYet)
        val zeroed = answer.copy(
            plan = answer.plan.copy(
                goalCents = 0, reservedCents = 0, roomCents = 0, gapCents = 0, freeBeforeSpendingCents = 0,
                noCutOutcomeCents = 0, withCutsOutcomeCents = 0, distanceToGoalCents = 0,
                progress = answer.plan.progress.copy(lines = answer.plan.progress.lines.map { it.copy(capCents = 0) }),
            ),
        )
        val view = loaded(answer = zeroed)
        // CONFIGURED: a plan that reserves nothing, a goal of nothing and a cap of nothing are real zeros the owner set.
        for (label in listOf(D.planGoal, D.planReserved, D.progressCap("Compras"), D.progressCap("Ocio"))) {
            assertEquals("$label turned a configured zero into missing data", "0,00 €", valueOf(view, label))
        }
        // PROJECTED: the room, the gap, the free-before-spending, the two outcomes and the distance to the goal are the
        // plan's own answer for this block even when its month has no rows — every one is a real `0,00 €` here, never the
        // no-data word (S4: «tal como los calcula finanzas»; a reached-goal zero must not hide behind it).
        for (label in listOf(
            D.planRoom, D.planGap, D.planFreeBeforeSpending, D.planNoCutOutcome, D.planWithCutsOutcome, D.planDistanceToGoal,
        )) {
            assertEquals("$label turned a projected zero into missing data", "0,00 €", valueOf(view, label))
        }
        // PROGRESS is where the flag still reaches in: the month's own spend of a flagged month was never measured.
        for (label in listOf(D.progressWithoutCapSpent, D.progressSpent("Compras"), D.progressOver("Compras"))) {
            assertEquals("$label drew a zero as a measurement", D.noDataYet, valueOf(view, label))
        }
        // The flag is still the block's ONE state row, and every non-zero figure arrives as the answer carries it.
        assertEquals(D.noDataYet, valueOf(view, D.planState))
        val measured = loaded()
        assertEquals("1.200,00 €", valueOf(measured, D.planGoal))
        assertEquals("50,00 €", valueOf(measured, D.progressCap("Compras")))
        assertEquals("100,00 €", valueOf(measured, D.planRoom))
        assertEquals(minus + "110,00 €", valueOf(measured, D.planNoCutOutcome))
        assertEquals("29,50 €", valueOf(measured, D.planDistanceToGoal))
    }

    @Test fun theEmptyAnswerNoLongerDrawsAZeroForEveryFigureItDoesNotHave() {
        // The empty database marks the blocks it owns as no data yet; their zeros are absences, and one row per absence used
        // to say `0,00 €`. What is left is what no flag covers (headline, categories, debts, position).
        val view = loaded(answer = dashboard("empty-db-dashboard.json"))
        val zeros = pairs(view).filter { (_, value) -> value == "0,00 €" }
        // 16 from C2b's page + the headline's two F5 rows: the plan block's five projections (room, gap, free-before-
        // spending, the two outcomes) answer their zeros as the block's own answer even with `plan.noDataYet: true`
        // (README:297 of the samples folder: the flag is the plan month's «no movement at all»), and only the PROGRESS
        // figures — and a `null` distance — stay on the flag's words.
        assertEquals(zeros.joinToString(", ") { it.first }, 18, zeros.size)
        // R3-001: the reservation is CONFIGURED (`plan.ts:2505`), so «nothing reserved» is a real `0,00 €` the baseline drew.
        assertEquals("0,00 €", valueOf(view, D.planReserved))
        for (label in listOf(D.planRoom, D.planGap, D.planFreeBeforeSpending, D.planNoCutOutcome, D.planWithCutsOutcome)) {
            assertEquals("$label hid a projected zero behind the flag", "0,00 €", valueOf(view, label))
        }
        assertEquals(D.planNoGoal, valueOf(view, D.planGoal))
        // PROGRESS stays on the flag: the empty month's uncapped spend was never measured, and the flag row is still drawn
        // once. An absent figure is still the unknown word, never a zero and never the flag word.
        assertEquals(D.noDataYet, valueOf(view, D.progressWithoutCapSpent))
        // The flag is still drawn once as the block's state, and an absent figure is still the unknown word, never a zero.
        assertEquals(D.noDataYet, valueOf(view, D.planState))
        assertEquals(W.unknown, valueOf(view, D.planDistanceToGoal))
    }

    // ── R3-001: a debt with no installment is neither an unknown amount nor a zero ─────────────────

    @Test fun aDebtWithoutInstallmentSaysSoAndIsNotTheUnknownWordNorAZero() {
        val answer = march()
        // The samples' README settles the meaning PER KEY: «`data.debts.items[].installmentCents` | **null** when the debt has
        // no installment» (`README.md:277` of the samples folder). So null is «sin cuota», never `desconocido` and never `0,00 €`.
        assertNull(answer.debts.items.first { it.creditor == "Tarjeta de ejemplo" }.installmentCents)
        // Three debts, three different answers: no installment, a real zero and a real figure are three different strings.
        val three = answer.copy(
            debts = answer.debts.copy(
                items = answer.debts.items.map {
                    when (it.creditor) {
                        "Tarjeta de ejemplo" -> it.copy(installmentCents = null)
                        "Acreedor de ejemplo C" -> it.copy(installmentCents = 0)
                        else -> it
                    }
                },
            ),
        )
        val view = loaded(answer = three)
        assertEquals(D.debtNoInstallment, valueOf(view, D.debtInstallment("Tarjeta de ejemplo")))
        assertEquals("0,00 €", valueOf(view, D.debtInstallment("Acreedor de ejemplo C")))
        assertEquals("90,00 €", valueOf(view, D.debtInstallment("Acreedor de ejemplo A")))
        // The three words are three strings, and the no-installment sentence is neither a figure nor the unknown word.
        assertEquals(3, setOf(D.debtNoInstallment, W.unknown, "0,00 €").size)
        assertTrue("the no-installment words carry a digit", D.debtNoInstallment.none { it.isDigit() })
    }

    // ── R2-001: distinct fields are drawn, never hidden behind the sample's equality ────────────────

    @Test fun theDistinctSeriesAndCashflowFieldsAreDrawnUnderTheirOwnLabels() {
        val answer = march()
        val view = loaded()
        // The sample happens to answer `expenseCents` == `actualExpenseCents`; no contract sentence makes that an invariant, so
        // BOTH are drawn, each under its own label — the equality is reported, never relied on (R2-001, the drawing branch).
        val january = answer.series.first { it.month == "2026-01" }
        assertEquals(january.expenseCents, january.actualExpenseCents)
        assertEquals(january.expenseCents, answer.cashflow.first { it.month == "2026-01" }.expenseCents)
        assertNotEquals(D.seriesExpense("enero de 2026"), D.seriesActualExpense("enero de 2026"))
        assertEquals("391,00 €", valueOf(view, D.seriesExpense("enero de 2026")))
        assertEquals("391,00 €", valueOf(view, D.seriesActualExpense("enero de 2026")))
        assertEquals("2.500,00 €", valueOf(view, D.cashflowIncome("enero de 2026")))
        assertEquals("391,00 €", valueOf(view, D.cashflowExpense("enero de 2026")))
        // A future answer that gives the distinct fields DIFFERENT values is drawn twice, and neither value is hidden.
        val different = answer.copy(
            series = answer.series.map { if (it.month == "2026-01") it.copy(expenseCents = 40000) else it },
            cashflow = answer.cashflow.map {
                if (it.month == "2026-01") it.copy(incomeCents = 260000, expenseCents = 40000, netCents = 220000) else it
            },
        )
        val split = loaded(answer = different)
        assertEquals("400,00 €", valueOf(split, D.seriesExpense("enero de 2026")))
        assertEquals("391,00 €", valueOf(split, D.seriesActualExpense("enero de 2026")))
        assertEquals("2.600,00 €", valueOf(split, D.cashflowIncome("enero de 2026")))
        assertEquals("400,00 €", valueOf(split, D.cashflowExpense("enero de 2026")))
        assertEquals("2.200,00 €", valueOf(split, D.cashflowNet("enero de 2026")))
    }

    // ── L6: finanzas' prose is data, and the page says only its own sentence ─────────────────────

    @Test fun noServerProseEverReachesThePage() {
        val sentinel = "ZZRAWZZ"
        val answer = march()
        val hostile = answer.copy(
            cards = answer.cards.map { it.copy(note = "$sentinel la tarjeta dice $sentinel") },
            plan = answer.plan.copy(
                progress = answer.plan.progress.copy(
                    withoutCap = answer.plan.progress.withoutCap.copy(label = "$sentinel sin clasificar"),
                ),
            ),
            debts = answer.debts.copy(items = answer.debts.items.map { it.copy(periodicity = "$sentinel periodicity") }),
        )
        val view = loaded(answer = hostile)
        // Not one character of the server's own prose is drawn: not a card's note, not the uncapped block's label, and not the
        // free `periodicity`, which this build knows no vocabulary for and therefore omits (L6, Q12).
        assertTrue("server prose reached the page: ${values(view)}", values(view).none { it.contains(sentinel) })
        assertTrue("server prose reached a label: ${pairs(view)}", pairs(view).none { (label, _) -> label.contains(sentinel) })
        // The page says ONE sentence of its own instead, and it carries no figure and no name of the server's.
        assertEquals(D.serverNotice, view.note)
        assertTrue("the notice carries a figure", view.note!!.none { it.isDigit() })
        // The figures of the answer are still the answer's own: hiding a note hides no figure (S4).
        assertEquals("600,00 €", valueOf(view, D.cardDeclaredDebt("Tarjeta de ejemplo")))
    }

    @Test fun aBlockLabelIsNotANoticeSoAnAnswerWithDataButNoNoteCarriesNone() {
        val answer = march()
        // `plan.progress.withoutCap.label` is a BLOCK label every dashboard carries (README:301: «always
        // { spentCents, label }»), not a sentence finanzas wrote to the owner: alone it must not raise the notice on every
        // answer with data.
        assertTrue(answer.plan.progress.withoutCap.label.isNotBlank())
        val noNote = answer.copy(cards = answer.cards.map { it.copy(note = null) })
        assertNull("a block label raised the server notice", direct(noNote).note)
        assertEquals("600,00 €", valueOf(direct(noNote), D.cardDeclaredDebt("Tarjeta de ejemplo")))
        // A card's own `note` IS notice-like prose: the page says its own sentence and draws not one character of it.
        val sentinel = "ZZRAWZZ una nota"
        val noted = noNote.copy(cards = noNote.cards.map { it.copy(note = sentinel) })
        assertEquals(D.serverNotice, direct(noted).note)
        assertTrue("server prose reached the page: ${values(direct(noted))}", values(direct(noted)).none { it.contains("ZZRAWZZ") })
        // A blank note is no note, and the label still raises nothing.
        val blank = noNote.copy(cards = noNote.cards.map { it.copy(note = "   ") })
        assertNull(direct(blank).note)
        // The sample's real note is one, so the fixture's page still says the app's notice.
        assertEquals(D.serverNotice, direct(answer).note)
    }

    // ── Rule 5: the two empty answers have their own sentence ────────────────────────────────────

    @Test fun theEmptyAnswersSayItInTheAppsOwnWords() {
        // `empty-db-dashboard.json`: no series, no cashflow, no category line, no debt and no card. Its own sentence.
        val empty = dashboard("empty-db-dashboard.json")
        val emptyView = loaded(answer = empty)
        assertEquals(D.noData, emptyView.note)
        assertEquals("diciembre de 2026", valueOf(emptyView, D.planHeading))
        // The asked month is the plan's month here, so no months-differ row: the comparison decides it, not the sample.
        assertTrue(pairs(emptyView).none { (label, _) -> label.startsWith("D-plan-differs") })
        assertTrue("the empty sentence carries a figure", emptyView.note!!.none { it.isDigit() })
        // `dashboard-sin-datos.json`: the asked month has no data, and the sentence is the month's own.
        val noData = dashboard("dashboard-sin-datos.json")
        assertEquals(D.monthNoData, loaded(answer = noData).note)
        assertNotEquals(D.noData, D.monthNoData)
        assertTrue("the two empty sentences are one", D.noData != D.monthNoData)
        // A real answer with data says neither: the sample with figures and a card note says its prose notice instead.
        assertEquals(D.serverNotice, loaded().note)
        // And the formatter's list-page empty sentence is still not the dashboard's: an empty dashboard is not an empty list.
        assertNull(FinanzasFormat.emptyPage(FinanzasPage.DASHBOARD, W))
        assertEquals(W.noMovements, FinanzasFormat.emptyPage(FinanzasPage.MOVIMIENTOS, W))
    }

    // ── Rule 4: an incomplete position says so in the app's words, and counts what is missing ─────

    @Test fun anIncompletePositionSaysSoInItsOwnLabelAndCountsWhatIsMissing() {
        val answer = march()
        val incomplete = answer.copy(
            position = answer.position.copy(netoIncomplete = true, tengoUnknownCount = 2, porPercibirUnknownCount = 1),
        )
        val view = loaded(answer = incomplete)
        // The net's own row changes its words: never a bare number, never the same label as a complete position.
        assertEquals("1.781,00 €", valueOf(view, D.positionNetoIncomplete))
        assertNotEquals(D.positionNeto, D.positionNetoIncomplete)
        assertTrue("a complete and an incomplete position read the same", pairs(view).none { (label, _) -> label == D.positionNeto })
        // The counts the answer carries are COUNTS, drawn as digits, and a count of zero is no row at all.
        assertEquals("2", valueOf(view, D.positionTengoUnknown))
        assertEquals("1", valueOf(view, D.positionPorPercibirUnknown))
        assertTrue(pairs(view).none { (label, _) -> label == D.positionDeboUnknown })
        for (label in listOf(D.positionTengoUnknown, D.positionPorPercibirUnknown)) {
            val drawn = valueOf(view, label)
            assertTrue("$label is a count: $drawn", drawn.all { it.isDigit() })
        }
        // The complete sample keeps the plain label and adds no count row.
        val complete = loaded()
        assertEquals("1.781,00 €", valueOf(complete, D.positionNeto))
        assertTrue(pairs(complete).none { (label, _) -> label.startsWith("D-position-") && label.endsWith("-unknown") })
    }

    // ── F14: the owner's names, in the answer's order, whatever arrives among them ─────────────────

    /**
     * F14: the two lists of names this page joins are the owner's data, and a bidi control between two of them cannot reverse
     * the sentence once `shownData` has dropped it — nor leave an empty entry behind that would draw «A, , B».
     */
    @Test fun aStrippedControlNeverReordersTheAnswersOwnListsOrLeavesAnEmptyNameBehind() {
        val answer = march()
        val hostile = answer.copy(
            dataQuality = answer.dataQuality.copy(
                accountsWithoutBalance = listOf("Cuenta A", "\u202E", "Cuenta B"),
                unverifiedDebts = listOf("\u200B", "Acreedor A", "\uFEFF", "Acreedor B"),
            ),
        )
        val view = loaded(answer = hostile)
        assertEquals("Cuenta A, Cuenta B", valueOf(view, D.dataAccountsWithoutBalance))
        assertEquals("Acreedor A, Acreedor B", valueOf(view, D.dataUnverifiedDebts))
        // The same two lists without the controls are the same sentences: the cleaning changes nothing the owner can see.
        val plain = answer.copy(
            dataQuality = answer.dataQuality.copy(
                accountsWithoutBalance = listOf("Cuenta A", "Cuenta B"),
                unverifiedDebts = listOf("Acreedor A", "Acreedor B"),
            ),
        )
        val plainView = loaded(answer = plain)
        assertEquals(valueOf(plainView, D.dataAccountsWithoutBalance), valueOf(view, D.dataAccountsWithoutBalance))
        assertEquals(valueOf(plainView, D.dataUnverifiedDebts), valueOf(view, D.dataUnverifiedDebts))
        // A list in which nothing readable is left is no row at all, never a label with a blank value.
        val nothing = answer.copy(dataQuality = answer.dataQuality.copy(unverifiedDebts = listOf("\u202E", "\u200B")))
        assertTrue(pairs(loaded(answer = nothing)).none { (label, _) -> label == D.dataUnverifiedDebts })
    }

    // ── Every state C1 owns still decides the page, and a loading page carries no row ──────────────

    @Test fun everyStateThatIsNotAnAnswerIsC1sSentenceAndNeverAFigure() {
        val empty = FinanzasAnswer.Dashboard(march())
        // Loading draws the one sentence and NO row: no stale figure of the last answer survives (S8).
        val loading = view(FinanzasReadState.Loading(FinanzasMonth.parse("2026-03")))
        assertTrue("a loading page is one sentence: $loading", loading is FinanzasPageView.Message)
        assertEquals("L-loading", (loading as FinanzasPageView.Message).text)
        assertTrue(loading.text.none { it.isDigit() })
        // The states that say why there are no rows are C1's, byte for byte, and are not the page's own note.
        assertEquals("L-no-key", (view(FinanzasReadState.NoKey) as FinanzasPageView.Message).text)
        assertEquals("L-key-unreadable", (view(FinanzasReadState.KeyUnreadable) as FinanzasPageView.Message).text)
        assertEquals("L-inconsistent", (view(FinanzasReadState.Inconsistent(empty)) as FinanzasPageView.Message).text)
        assertEquals("L-offline", (view(FinanzasReadState.Unavailable(FinanzasReadResult.Offline)) as FinanzasPageView.Message).text)
        // Nothing was asked yet: the page's title and no row at all, still under the page's own two columns.
        val notAsked = view(FinanzasReadState.NotAsked) as FinanzasPageView.Rows
        assertEquals("L-page-dashboard", notAsked.title)
        assertTrue(notAsked.rows.isEmpty())
        assertNull(notAsked.note)
        assertEquals(listOf(D.columnFigure, D.columnAmount), notAsked.header)
    }

    @Test fun anAnswerThatIsNotADashboardIsNotDrawnAsOne() {
        // C1 delegates the DASHBOARD page to this presenter, which draws no row for an answer of another route: a months answer
        // must never become the dashboard's figure.
        val other = FinanzasReadState.Loaded(FinanzasAnswer.Months(requireNotNull(FinanzasDecode.months(data("meses.json")))))
        val view = view(other)
        assertTrue("a page of rows was expected, got $view", view is FinanzasPageView.Rows)
        view as FinanzasPageView.Rows
        assertEquals("L-page-dashboard", view.title)
        assertTrue(view.rows.isEmpty())
        assertNull(view.note)
    }

    // ── S5: a word this build does not know is the unknown word, never its bytes ──────────────────

    @Test fun anUnknownWordOfTheAnswerNeverReachesThePage() {
        val sentinel = "ZZRAWZZ"
        val answer = march()
        val weird = answer.copy(
            monthSource = FinanzasDashboardMonthSource.Unknown(sentinel),
            headline = answer.headline.copy(verdict = FinanzasVerdict.Unknown(sentinel)),
            // A spend the answer DID measure, so the status row is the answer's own word and the flag does not answer for it.
            plan = answer.plan.copy(
                progress = answer.plan.progress.copy(
                    lines = answer.plan.progress.lines.map {
                        it.copy(status = FinanzasProgressStatus.Unknown(sentinel), spentCents = 1000)
                    },
                ),
            ),
        )
        val view = loaded(answer = weird)
        assertEquals(W.unknown, valueOf(view, D.monthSource))
        assertEquals(W.unknown, valueOf(view, D.headlineVerdict))
        assertEquals(W.unknown, valueOf(view, D.progressStatus("Compras")))
        assertTrue("an unknown enum reached the page: ${values(view)}", values(view).none { it.contains(sentinel) })
        // F2/F3: a zero spend under the flag cannot support a status word at all, so the no-data word wins even over an
        // unknown one — the line was not measured, which is MORE than a vocabulary this build does not know.
        val zeroSpend = answer.copy(
            plan = answer.plan.copy(
                progress = answer.plan.progress.copy(
                    lines = answer.plan.progress.lines.map { it.copy(status = FinanzasProgressStatus.Unknown(sentinel)) },
                ),
            ),
        )
        assertEquals(D.noDataYet, valueOf(loaded(answer = zeroSpend), D.progressStatus("Compras")))
        // A monthSource the answer states is its own word, and the two are never one string.
        assertEquals(W.monthExplicit, valueOf(loaded(), D.monthSource))
        assertEquals(W.monthDefault, valueOf(loaded(answer = dashboard("empty-db-dashboard.json")), D.monthSource))
        assertEquals(3, setOf(W.unknown, W.monthExplicit, W.monthDefault).size)
    }

    // ── Both languages, pinned ────────────────────────────────────────────────────────────────────

    @Test fun theSameFiguresAndTheSameSentencesInBothLanguages() {
        val spanish = loaded()
        val english = loaded(en)
        // One block of each family, per language: the sign, the thousands separator, the decimal mark, a percentage, a month
        // label and a count.
        assertEquals(minus + "300,00 €", valueOf(spanish, D.cardStatementBalance("Tarjeta de ejemplo")))
        assertEquals(minus + "300.00 €", valueOf(english, D.cardStatementBalance("Tarjeta de ejemplo")))
        assertEquals("2.109,00 €", valueOf(spanish, D.cashflowNet("enero de 2026")))
        assertEquals("2,109.00 €", valueOf(english, D.cashflowNet(FinanzasPageRows.monthLabel("2026-01", en, W.unknown))))
        assertEquals("67,16 %", valueOf(spanish, D.categoryShare("Vivienda")))
        assertEquals("67.16%", valueOf(english, D.categoryShare("Vivienda")))
        assertEquals("junio de 2026", valueOf(spanish, D.planHeading))
        assertEquals("June 2026", valueOf(english, D.planHeading))
        assertEquals("marzo de 2026", valueOf(spanish, D.planMonthDiffers("junio de 2026")))
        assertEquals("March 2026", valueOf(english, D.planMonthDiffers("June 2026")))
        assertEquals("3", valueOf(english, D.dataPendingMovements))
        // The page's own words are the app's in both languages: the fakes say the same thing, and only the layout changes.
        assertEquals(spanish.rows.size, english.rows.size)
        assertEquals(spanish.title, "L-page-dashboard@marzo de 2026")
        assertEquals(english.title, "L-page-dashboard@March 2026")
    }

    // ── The words themselves: the dashboard page's catalogue, in both languages ───────────────────

    private fun catalogue(path: String): Map<String, String> {
        val strings = JSONObject(File(path).readText()).getJSONObject("strings")
        return strings.keys().asSequence().associateWith { strings.getString(it) }
    }

    @Test fun theDashboardPagesOwnWordsAreInBothCatalogues() {
        val english = catalogue("../i18n/app-strings.json")
        val spanish = catalogue("../i18n/app-strings.es.json")
        val expected = mapOf(
            "finanzas_dashboard_plan_now" to ("The plan right now" to "El plan de ahora"),
            "finanzas_dashboard_plan_month_differs" to (
                "The plan is for %1\$s, not for the month you asked about" to "El plan es de %1\$s, no del mes que preguntaste"
                ),
            "finanzas_dashboard_partial" to ("partial" to "parcial"),
            "finanzas_dashboard_plan_no_goal" to ("No savings goal" to "Sin meta de ahorro"),
            "finanzas_dashboard_card_limit_unknown" to ("limit unknown" to "límite desconocido"),
            "finanzas_dashboard_category_no_history" to ("no history" to "sin historial"),
            // F-labels: the two members of this page that had no catalogue key at all.
            "finanzas_dashboard_cashflow_net" to ("Net · %1\$s" to "Neto · %1\$s"),
            "finanzas_dashboard_category_median" to ("Median · %1\$s" to "Mediana · %1\$s"),
            "finanzas_dashboard_debt_no_installment" to ("no installment" to "sin cuota"),
            // R2-001: the distinct fields' own labels, one placeholder each, in both catalogues.
            "finanzas_dashboard_series_expense" to ("Expense · %1\$s" to "Gasto · %1\$s"),
            "finanzas_dashboard_cashflow_income" to ("Money in · %1\$s" to "Entradas de dinero · %1\$s"),
            "finanzas_dashboard_cashflow_expense" to ("Money out · %1\$s" to "Salidas de dinero · %1\$s"),
            "finanzas_dashboard_headline_available" to ("Available to spend" to "Disponible para gastar"),
            // F5: the breakdown of the headline figure, in the app's own words on both sides of it.
            "finanzas_dashboard_headline_margin_after_variable" to (
                "Left after the variable spend" to "Queda tras el gasto variable"
                ),
            "finanzas_dashboard_headline_variable_estimate" to (
                "Estimated variable spend" to "Gasto variable estimado"
                ),
            // F6: the goal window's row and its two states.
            "finanzas_dashboard_plan_window" to ("Goal window" to "Plazo de la meta"),
            "finanzas_dashboard_plan_window_ended" to ("It has already ended" to "Ya ha terminado"),
            "finanzas_dashboard_plan_window_not_started" to ("It has not started yet" to "Todavía no ha empezado"),
            "finanzas_dashboard_position_neto" to ("Net position" to "Posición neta"),
            "finanzas_dashboard_position_neto_incomplete" to ("Net position (incomplete)" to "Posición neta (incompleta)"),
            "finanzas_dashboard_data_incomplete_months" to ("Months with incomplete data" to "Meses con datos incompletos"),
        )
        for ((key, pair) in expected) {
            assertEquals("$key (en)", pair.first, english[key])
            assertEquals("$key (es)", pair.second, spanish[key])
        }
        // The two empty sentences are two different sentences, in both catalogues, and neither carries a figure.
        for ((name, strings) in listOf("app-strings.json" to english, "app-strings.es.json" to spanish)) {
            val noData = strings.getValue("finanzas_dashboard_no_data")
            val monthNoData = strings.getValue("finanzas_dashboard_month_no_data")
            assertNotEquals("$name: the two empty sentences are one", noData, monthNoData)
            for (sentence in listOf(noData, monthNoData)) {
                assertTrue("$name: an empty sentence carries a figure: $sentence", sentence.none { it.isDigit() })
            }
            // L6: the notice names nothing of finanzas' prose and is not a command.
            val notice = strings.getValue("finanzas_plan_server_notice")
            assertTrue("$name: the notice is a command", !notice.contains("finanzas "))
            assertTrue("$name: the notice carries a figure", notice.none { it.isDigit() })
            // F6: the two states of the goal's window are sentences, not figures.
            for (key in listOf("finanzas_dashboard_plan_window_ended", "finanzas_dashboard_plan_window_not_started")) {
                assertTrue("$name/$key carries a figure: ${strings.getValue(key)}", strings.getValue(key).none { it.isDigit() })
            }
        }
        // The plan's own sentence is the dashboard's too: one shared app notice, so the two pages cannot drift.
        assertNotEquals(english.getValue("finanzas_plan_server_notice"), spanish.getValue("finanzas_plan_server_notice"))
        // The words this page shares with the plan page are the SAME keys, not a second copy (rule 4: reuse what fits).
        for (shared in listOf(
            "finanzas_plan_column_figure", "finanzas_plan_column_amount", "finanzas_plan_month_source",
            "finanzas_plan_no_data_yet", "finanzas_plan_server_notice", "finanzas_plan_goal_meta",
            "finanzas_plan_goal_reserved", "finanzas_plan_room", "finanzas_plan_shortfall",
            "finanzas_plan_free_before_spending", "finanzas_plan_no_cut_outcome", "finanzas_plan_with_cuts_outcome",
            "finanzas_plan_distance_to_goal", "finanzas_plan_category_habitual",
        )) {
            assertTrue("$shared is missing from the English catalogue", english.getValue(shared).isNotBlank())
            assertTrue("$shared is missing from the Spanish catalogue", spanish.getValue(shared).isNotBlank())
        }
        // Every key of the page exists in BOTH catalogues with the same placeholders, which is what gen-strings enforces.
        val keys = english.keys.filter { it.startsWith("finanzas_dashboard_") }
        assertTrue("the page's keys are there: $keys", keys.size >= 45)
        for (key in keys) {
            assertTrue("$key is missing from the Spanish catalogue", key in spanish)
            assertEquals(
                "the placeholders of $key differ",
                Regex("""%(\d+\$)?[a-zA-Z%]""").findAll(english.getValue(key)).map { it.value }.toList(),
                Regex("""%(\d+\$)?[a-zA-Z%]""").findAll(spanish.getValue(key)).map { it.value }.toList(),
            )
        }
    }

    /** A plan-label table the dashboard never reads: C1's entry point asks for both presenters' labels. */
    private fun noopPlan(): FinanzasPlanLabels = object : FinanzasPlanLabels {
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
}
