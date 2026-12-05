package com.kenai.android.core

import java.util.Locale

/**
 * The words the DASHBOARD page needs (KN-38 T5/C2b), handed in from outside so this file stays Android-free and pure. It is
 * deliberately SEPARATE from [FinanzasLabels] (C1's state and list-page sentences), from [FinanzasPlanLabels] (C2's plan page)
 * and from [FinanzasWords] (the formatter's vocabulary): a page's own figure labels grow none of them, and C3 backs this one
 * with string resources.
 *
 * Every member is an app-owned word (L6: frases de la app, nunca un comando de finanzas). Two of them are the document's own
 * decisions and not a translation of a field: [planHeading], which labels the dashboard's inner plan block as «el plan de
 * ahora» whatever month the answer carries (S11), and [planMonthDiffers], the app's sentence that says the plan's month is not
 * the month the page asked about — the plan month arrives inside it, already in the owner's language.
 *
 * **The words the plan page already ships are the SAME catalogue keys, not a copy** (rule 4: reuse the key if it fits): C3 maps
 * [columnFigure]/[columnAmount] to `finanzas_plan_column_figure`/`finanzas_plan_column_amount`, [monthSource] to
 * `finanzas_plan_month_source`, [noDataYet] to `finanzas_plan_no_data_yet`, [serverNotice] to `finanzas_plan_server_notice`, and
 * [planGoal], [planReserved], [planRoom], [planGap], [planFreeBeforeSpending], [planNoCutOutcome], [planWithCutsOutcome] and
 * [planDistanceToGoal] to the plan's own `finanzas_plan_*` keys for the same figures — one field, one sentence, on both pages.
 */
interface FinanzasDashboardLabels {
    /** The two columns of the page: the figure's own name, and the figure. */
    val columnFigure: String
    val columnAmount: String

    /** Why the answer is about the month it is about — `monthSource`, through the formatter's own word. */
    val monthSource: String

    /** S11, the central rule: «el plan de ahora». The dashboard's inner plan block is NEVER the asked month's plan. */
    val planHeading: String

    /** S11: the app's sentence that the plan is about [planMonth] and not about the month the page asked for. */
    fun planMonthDiffers(planMonth: String): String

    /** «sin datos todavía»: the answer's own absence of data, where it lives (`series[]`, `plan`, `plan.progress`). */
    val noDataYet: String

    /** The app's word for a `series` point the server marked `partial`: the month is not over. */
    val partial: String

    /** L6: the one sentence the page says when the answer carries finanzas' own prose, which is never drawn. */
    val serverNotice: String

    /** The whole answer carries no data at all (`empty-db-dashboard.json`): the page's own sentence, and no figure. */
    val noData: String

    /** The month the page asked about has no data (`dashboard-sin-datos.json`): the page's own sentence. */
    val monthNoData: String

    val headlineAvailable: String
    val headlineStartingLiquid: String
    val headlineCommitted: String
    val headlineVerdict: String

    /** «cómo va el plan»: the plan block's one state row, drawn only when the answer marks the plan month as no-data. */
    val planState: String
    val planGoal: String
    val planReserved: String
    val planRoom: String
    val planGap: String
    val planFreeBeforeSpending: String
    val planNoCutOutcome: String
    val planWithCutsOutcome: String
    val planDistanceToGoal: String

    val progressWithoutCapSpent: String

    fun progressCap(name: String): String

    fun progressSpent(name: String): String

    fun progressOver(name: String): String

    fun progressStatus(name: String): String

    /** One `series` point's state, under the point's own month: `noDataYet` and `partial` are two different sentences. */
    fun seriesState(month: String): String

    fun seriesIncome(month: String): String

    /** `series[].expenseCents` under its OWN label: R2-001 draws it, because no contract sentence ties it to [seriesActualExpense]. */
    fun seriesExpense(month: String): String

    fun seriesActualExpense(month: String): String

    fun seriesEstimate(month: String): String

    /** `cashflow[].incomeCents`, drawn under its own label (R2-001), and the month's own signed net below it. */
    fun cashflowIncome(month: String): String

    /** `cashflow[].expenseCents`, drawn under its own label (R2-001). */
    fun cashflowExpense(month: String): String

    fun cashflowNet(month: String): String

    val categoriesTotal: String

    fun categoryAmount(name: String): String

    fun categoryShare(name: String): String

    fun categoryMedian(name: String): String

    /** A category line's `medianCents: null`: the category has no history in the base months — never `0,00 €`. */
    val categoryNoHistory: String

    val debtsTotalOutstanding: String
    val debtsMonthlyInstallments: String
    val debtsUnknownCount: String

    fun debtOutstanding(name: String): String

    fun debtInstallment(name: String): String

    /**
     * A debt's `installmentCents: null`: the debt has NO installment — «sin cuota», not the unknown word and not `0,00 €`.
     *
     * The contract settles it PER KEY, and it is quoted here because it is the whole reason this is not
     * [FinanzasWords.unknown]: the samples' README says «`data.debts.items[].installmentCents` | **null** when the debt has no
     * installment» (`README.md:277` of `~/Apps/finanzas/odd/api-samples/`, the per-key table that also reads
     * `outstandingCents`' null as «never declared (unknown, never `0`)»), and the sample's own provenance adds the debts WITHOUT a
     * `--cuota` (`README.md:39–41`: «Tarjeta de ejemplo», C and D) as exactly the three that answer `null`. The general note that
     * «`null` always means *unknown / not applicable*» (`README.md:317`) does not override the per-key row: here the applicable
     * reading is «no installment». A real `0` is still a figure the answer measured and is drawn as `0,00 €`: never one string.
     */
    val debtNoInstallment: String

    fun cardDeclaredDebt(name: String): String

    fun cardLimit(name: String): String

    /** `cards[].limitCents: null` — always null today: «límite desconocido», never `0,00 €` and never no line. */
    val cardLimitUnknown: String

    fun cardStatementBalance(name: String): String

    fun cardEvidenceDifference(name: String): String

    val positionTengo: String
    val positionDebo: String
    val positionNeto: String

    /** `position.netoIncomplete`: the same row, saying in the app's words that the net is not the whole picture. */
    val positionNetoIncomplete: String
    val positionPorPercibir: String
    val positionTengoUnknown: String
    val positionDeboUnknown: String
    val positionPorPercibirUnknown: String

    val dataPendingMovements: String
    val dataAccountsWithoutBalance: String
    val dataUnverifiedDebts: String
    val dataPartialMonths: String
    val dataIncompleteMonths: String
    val dataCardsWithoutDeclaredDebt: String
}

/**
 * KN-38 T5, commit C2b (S1, S2, S4, S9, S10, S11, L4, L6): what the DASHBOARD page says, decided in pure code, so the Compose
 * layer only draws what this returns and every decision is testable on the JVM. Android-free: the words arrive in a
 * [FinanzasWords] and a [FinanzasDashboardLabels], the language in a [Locale]; nothing reads `R`, a clock or a phone setting,
 * nothing is kept between calls, so every function is safe from any thread.
 *
 * **Nothing is computed and nothing is formatted here** (S4). Every figure is a field of the answer, drawn through the entry
 * of [FinanzasFormat] the document gives its FAMILY, chosen by the family and never by the value in hand:
 *
 * - `magnitude` for every figure the contract calls a positive magnitude or a target: `series[].incomeCents`, `expenseCents`,
 *   `actualExpenseCents` and `estimateCents`, `cashflow[].incomeCents` and `expenseCents`, a category line's `amountCents` and
 *   `medianCents`, `categories.totalCents`, the plan block's `goalCents`, `reservedCents`, the progress line's `capCents` and
 *   `spentCents` and its `withoutCap.spentCents`, the debts' `outstandingCents` and `installmentCents` and their two totals,
 *   `cards[].declaredDebtCents` and, when it ever
 *   arrives, `cards[].limitCents`. A magnitude never gets a minus: a negative in that family is a broken answer, and
 *   [FinanzasFormat.magnitude] answers the unknown word instead of a figure the contract does not carry (S10).
 * - `money` for every figure that carries its sign: `headline.availableToSpendCents`, `startingLiquidCents` and
 *   `committedCents`, every `cashflow[].netCents` (income − expense, negative allowed), the plan block's `roomCents`,
 *   `gapCents`, `freeBeforeSpendingCents`, `noCutOutcomeCents`, `withCutsOutcomeCents` and `distanceToGoalCents`,
 *   `cards[].statementBalanceCents` (a real statement may be negative, and the sample's is) and `evidenceDifferenceCents`,
 *   and the four `position` figures (`tengo`, `debo`, `neto`, `porPercibir`). Only `money` draws a minus, and it never draws
 *   a second one on a figure whose bytes already carry it.
 * - `digits` for a COUNT — the debts' `unknownCount`, `dataQuality.pendingMovements` and `cardsWithoutDeclaredDebt`, and each
 *   `position.*UnknownCount` — and [FinanzasFormat.percentage] for a category line's `shareBasisPoints`. Neither is money.
 * - [FinanzasWords.unknown] for a figure the answer did not carry, never a `0` (S2).
 *
 * **S11, the central rule: the inner plan block is «el plan de ahora»** (rule 3). `plan.month` follows the server's clock and
 * not the asked `mes` — `dashboard.json` asks `2026-03` and answers `plan.month: 2026-06` — so the block is ALWAYS labelled
 * [FinanzasDashboardLabels.planHeading] with the plan's own month beside it, and never as the page month's plan. When
 * [FinanzasDashboard.planMonthDiffersFromTheMonthAsked] is `true` the page adds ONE row of its own saying so and naming BOTH
 * months through C1's [FinanzasPageRows.monthLabel]: the plan's month inside the sentence, the asked month as its value. When
 * the two months are equal that row is absent — it is a comparison of two strings the answer carries, and nothing more. The
 * page's own month and its `monthSource` word come from the answer ([FinanzasDashboard.month],
 * [FinanzasFormat.word] on the dashboard's own closed vocabulary).
 *
 * **The app's own words, always** (L6, Q12). Not one character of finanzas' text is drawn: not `cards[].note`, not
 * `plan.progress.withoutCap.label`, and not `debts.items[].periodicity`, which is free text this build knows no vocabulary
 * for and is therefore OMITTED rather than printed (the document's own reading: a field with no app sentence is not drawn as
 * the server's text). A page whose answer carried prose says ONE sentence of its own
 * ([FinanzasDashboardLabels.serverNotice], the same app sentence the plan page uses, so the two pages cannot drift). The
 * owner's DATA is drawn as data — a category's, a creditor's and a card's name — through C1's `shownData` rule.
 *
 * **What the page does not draw, and why** (the ledger):
 * `headline.marginAfterVariableCents`, `variableEstimateCents` and `countedIncomeCents` are the headline's own breakdown into
 * an estimated variable spend and a counted income; the page draws the three figures the owner acts on (what is available,
 * what was liquid at the start, what is committed) and the answer's verdict, and the breakdown has no app sentence of its own.
 * `series[].expenseCents` and `cashflow[].expenseCents`/`incomeCents` are NOT omitted: they are drawn, each under its own
 * label, and the equality the sample happens to show is reported rather than relied on (R2-001). The samples answer `expenseCents` ==
 * `actualExpenseCents` (`39100/39100`, `84800/84800`, `104234/104234`, `0/0`), and **no contract sentence says it must**: the
 * samples' README's per-key table for `/dashboard` (README.md:261–302) lists `series[].*` as always present without tying any
 * two of its figures, `## Contract facts` of the KN-38 document records the same tree, and no line states that a `cashflow` row
 * repeats its `series` point. A sample is one answer, not an invariant, so hiding two fields behind one would lose a figure the
 * day the server gives them different values — hence three labels, not one. Both families are magnitudes, so neither can take a
 * minus its bytes do not carry (S10).
 * `plan.months[]` is not drawn month by month: its twelve figures per row have no app labels of their own, and a table of them
 * is the plan page's job (C2), which draws the same result block for one month; the plan block here draws the head figures and
 * the progress below says where the plan month stands. `plan.goalMonths`, `positionInGoal` and `openQuestionsCount` are
 * omitted: they count the goal's machinery and the questions finanzas' own prose asks (which this page never draws), and a
 * bare index would point at nothing. The booleans (`beforeStart`, `afterEnd`, `hasGoal`, `metaIncludesSavings`,
 * `progress.started`, the debts' `verified`) are not drawn: a boolean has no app word here and is not a figure. `plan.progress`'s
 * `day`/`daysInMonth`/`month` are the calendar position of the block, not the owner's money, and the plan month is already
 * named by the block's heading. `categories.month`/`baseMonths` and `categories.otherCount`/`distinctCategories` are the
 * answer's own bookkeeping about a list the page draws line by line.
 *
 * **The empty answers have their own sentence, and one flag decides it** (rule 5): the page's note is
 * [FinanzasDashboardLabels.monthNoData] when the `series` point of the asked month carries `noDataYet`,
 * [FinanzasDashboardLabels.noData] when the whole answer carries no series, no cashflow, no category line, no debt and no card
 * (`empty-db-dashboard.json`), and [FinanzasDashboardLabels.serverNotice] otherwise when the answer carried prose. The first
 * one that applies wins, and [FinanzasFormat.emptyPage] still answers `null` for the dashboard: an empty dashboard is not an
 * empty list of rows — the plan block is still there — so the sentence depends on flags only the answer carries, and the read
 * model reports that answer as [FinanzasReadState.Loaded], not as [FinanzasReadState.Empty].
 *
 * **Every state that is not an answer is C1's** (rule 6): [FinanzasPageRows.of] owns `Loading`, `NoKey`, `KeyUnreadable`,
 * `Unavailable` and `Inconsistent`, and its note wins over this page's own note when the state has one.
 */
object FinanzasDashboardRows {
    /**
     * The dashboard page, drawn from [dashboard] — or the page's title and no row when there is no dashboard answer to draw (the
     * page is not asked yet, or the answer is another route's). Pure and thread-safe: nothing is read but the arguments, nothing
     * is kept between calls, and the same arguments always answer the same page.
     */
    fun of(
        dashboard: FinanzasDashboard?,
        locale: Locale,
        words: FinanzasWords,
        labels: FinanzasLabels,
        dashboardLabels: FinanzasDashboardLabels,
    ): FinanzasPageView.Rows {
        // S11: the title says the month the ANSWER is about, in the owner's language — never a month the app asked for.
        val title = dashboard?.let {
            labels.pageTitleWithMonth(FinanzasPage.DASHBOARD, FinanzasPageRows.monthLabel(it.month, locale, words.unknown))
        } ?: labels.pageTitle(FinanzasPage.DASHBOARD)
        return FinanzasPageView.Rows(
            title = title,
            header = listOf(dashboardLabels.columnFigure, dashboardLabels.columnAmount),
            rows = dashboard?.let { DashboardPage(it, locale, words, dashboardLabels).rows() }.orEmpty(),
            note = dashboard?.let { note(it, dashboardLabels) },
        )
    }

    /** Rule 5: the page's one sentence, in the order that matters — this month's data, then the whole answer, then the prose. */
    private fun note(dashboard: FinanzasDashboard, labels: FinanzasDashboardLabels): String? = when {
        monthHasNoData(dashboard) -> labels.monthNoData
        carriesNoData(dashboard) -> labels.noData
        // L6: the answer's prose is never drawn, so a page that carried prose says one sentence of the app's own.
        carriesProse(dashboard) -> labels.serverNotice
        else -> null
    }

    /** The asked month's own `series` point, when the answer has one, is the one that says whether that month has data. */
    private fun monthHasNoData(dashboard: FinanzasDashboard): Boolean =
        dashboard.series.firstOrNull { it.month == dashboard.month }?.noDataYet == true

    /** `empty-db-dashboard.json`: nothing of the tree carries a row, so the page says it in its own words. */
    private fun carriesNoData(dashboard: FinanzasDashboard): Boolean =
        dashboard.series.isEmpty() &&
            dashboard.cashflow.isEmpty() &&
            dashboard.categories.lines.isEmpty() &&
            dashboard.debts.items.isEmpty() &&
            dashboard.cards.isEmpty()

    /** L6: whether the answer carries any of finanzas' own prose — a card's note, the words of the uncapped block. */
    private fun carriesProse(dashboard: FinanzasDashboard): Boolean =
        dashboard.cards.any { !it.note.isNullOrBlank() } || dashboard.plan.progress.withoutCap.label.isNotBlank()

    /**
     * One page's worth of rows, built from one answer. It is a class instead of a dozen functions so the answer, the language
     * and the labels are handed over once, and every figure goes through the same two money entries ([magnitude], [signed]).
     */
    private class DashboardPage(
        private val dashboard: FinanzasDashboard,
        private val locale: Locale,
        private val words: FinanzasWords,
        private val labels: FinanzasDashboardLabels,
    ) {
        private val rows = mutableListOf<FinanzasPageRow>()

        fun rows(): List<FinanzasPageRow> {
            month()
            headline()
            plan()
            progress()
            series()
            cashflow()
            categories()
            debts()
            cards()
            position()
            dataQuality()
            return rows
        }

        /** The page's own month is the title's; this row says WHY it is that month, in the app's words (S11). */
        private fun month() {
            text(labels.monthSource, FinanzasFormat.word(dashboard.monthSource, words))
        }

        private fun headline() {
            val headline = dashboard.headline
            signed(labels.headlineAvailable, headline.availableToSpendCents)
            signed(labels.headlineStartingLiquid, headline.startingLiquidCents)
            signed(labels.headlineCommitted, headline.committedCents)
            text(labels.headlineVerdict, FinanzasFormat.word(headline.verdict, words))
        }

        /** S11: «el plan de ahora», always, with the plan's own month; the months-differ row only when the strings differ. */
        private fun plan() {
            val plan = dashboard.plan
            val planMonth = month(plan.month)
            text(labels.planHeading, planMonth)
            if (dashboard.planMonthDiffersFromTheMonthAsked) {
                text(labels.planMonthDiffers(planMonth), month(dashboard.month))
            }
            // The answer carries the flag in two places of the same block; the block says it once.
            if (plan.noDataYet || plan.progress.noDataYet) text(labels.planState, labels.noDataYet)
            magnitude(labels.planGoal, plan.goalCents)
            magnitude(labels.planReserved, plan.reservedCents)
            signed(labels.planRoom, plan.roomCents)
            signed(labels.planGap, plan.gapCents)
            signed(labels.planFreeBeforeSpending, plan.freeBeforeSpendingCents)
            signed(labels.planNoCutOutcome, plan.noCutOutcomeCents)
            signed(labels.planWithCutsOutcome, plan.withCutsOutcomeCents)
            signed(labels.planDistanceToGoal, plan.distanceToGoalCents)
        }

        /** One row per proposed cap: the cap, what went to it, what went over it, and the answer's own status word. */
        private fun progress() {
            val progress = dashboard.plan.progress
            // `withoutCap.label` is finanzas' own prose and is never drawn (L6); its figure has an app label of its own.
            magnitude(labels.progressWithoutCapSpent, progress.withoutCap.spentCents)
            for (line in progress.lines) {
                val name = FinanzasPageRows.shownData(line.category)
                magnitude(labels.progressCap(name), line.capCents)
                magnitude(labels.progressSpent(name), line.spentCents)
                magnitude(labels.progressOver(name), line.overCents)
                text(labels.progressStatus(name), FinanzasFormat.word(line.status, words))
            }
        }

        /**
         * One point per month. A point the answer marks `noDataYet` has no figures to draw — its zeros are not measurements
         * (S2, and the samples' own `2099-01` proves it) — so it says the app's own word instead, under its month.
         */
        private fun series() {
            for (point in dashboard.series) {
                val month = month(point.month)
                if (point.noDataYet) {
                    text(labels.seriesState(month), labels.noDataYet)
                    continue
                }
                magnitude(labels.seriesIncome(month), point.incomeCents)
                magnitude(labels.seriesExpense(month), point.expenseCents)
                magnitude(labels.seriesActualExpense(month), point.actualExpenseCents)
                magnitude(labels.seriesEstimate(month), point.estimateCents)
                if (point.partial) text(labels.seriesState(month), labels.partial)
            }
        }

        /**
         * The `cashflow` block's three figures — the month's income, its expense and their signed net — one row each, under
         * their own labels (R2-001), in the answer's order.
         *
         * R3-002: a month the `series` marks `noDataYet` keeps that state here, because its `0/0/0` is not a measurement (S2,
         * S2-der) — `dashboard.json` asks `2026-03`, marks `2026-04` `noDataYet` and still answers a `2026-04` cashflow row. The
         * block says the app's own word ([FinanzasDashboardLabels.noDataYet], the very word the point uses) and no figure at
         * all, instead of a `0,00 €` net the owner would read as a fact. A cashflow month without a `series` point is marked
         * absent by nothing and keeps its three figures.
         */
        private fun cashflow() {
            val noData = dashboard.series.filter { it.noDataYet }.map { it.month }.toSet()
            for (row in dashboard.cashflow) {
                val month = month(row.month)
                if (row.month in noData) {
                    text(labels.cashflowNet(month), labels.noDataYet)
                    continue
                }
                magnitude(labels.cashflowIncome(month), row.incomeCents)
                magnitude(labels.cashflowExpense(month), row.expenseCents)
                signed(labels.cashflowNet(month), row.netCents)
            }
        }

        private fun categories() {
            val categories = dashboard.categories
            magnitude(labels.categoriesTotal, categories.totalCents)
            for (line in categories.lines) {
                val name = FinanzasPageRows.shownData(line.category)
                magnitude(labels.categoryAmount(name), line.amountCents)
                add(labels.categoryShare(name), FinanzasFormat.percentage(line.shareBasisPoints, locale, words))
                // `medianCents: null` is «sin historial», never `0,00 €` (S2).
                text(labels.categoryMedian(name), line.medianCents?.let { FinanzasFormat.magnitude(it, locale, words).text } ?: labels.categoryNoHistory)
            }
        }

        /** The three totals, and one row per debt: what is owed and its installment, each as the answer carries it. */
        private fun debts() {
            val debts = dashboard.debts
            magnitude(labels.debtsTotalOutstanding, debts.totalOutstandingCents)
            magnitude(labels.debtsMonthlyInstallments, debts.monthlyInstallmentsCents)
            count(labels.debtsUnknownCount, debts.unknownCount)
            for (debt in debts.items) {
                val name = FinanzasPageRows.shownData(debt.creditor)
                magnitude(labels.debtOutstanding(name), debt.outstandingCents)
                // «sin cuota»: the contract's own per-key reading of this null — a debt with no installment, not an unknown amount
                // (the KDoc of [FinanzasDashboardLabels.debtNoInstallment] quotes the sentence; R3-001 answered, not changed).
                text(labels.debtInstallment(name), debt.installmentCents?.let { FinanzasFormat.magnitude(it, locale, words).text } ?: labels.debtNoInstallment)
                // `periodicity` is free text this build knows no vocabulary for: omitted, never drawn raw (L6).
            }
        }

        private fun cards() {
            for (card in dashboard.cards) {
                val name = FinanzasPageRows.shownData(card.accountName)
                magnitude(labels.cardDeclaredDebt(name), card.declaredDebtCents)
                // R3-001: the header promises a limit, so the line is ALWAYS there — «límite desconocido», never `0,00 €`.
                text(labels.cardLimit(name), card.limitCents?.let { FinanzasFormat.magnitude(it, locale, words).text } ?: labels.cardLimitUnknown)
                signed(labels.cardStatementBalance(name), card.statementBalanceCents)
                signed(labels.cardEvidenceDifference(name), card.evidenceDifferenceCents)
                // `cards[].note` is finanzas' own prose: never drawn (L6). The page's note says it in the app's words.
            }
        }

        /**
         * The four position figures, and the app's own words when they are not the whole picture: `netoIncomplete` changes the
         * net's own label instead of adding a bare number, and each unknown count is a COUNT of what is missing.
         */
        private fun position() {
            val position = dashboard.position
            signed(labels.positionTengo, position.tengoCents)
            unknown(labels.positionTengoUnknown, position.tengoUnknownCount)
            signed(labels.positionDebo, position.deboCents)
            unknown(labels.positionDeboUnknown, position.deboUnknownCount)
            val neto = if (position.netoIncomplete) labels.positionNetoIncomplete else labels.positionNeto
            signed(neto, position.netoCents)
            signed(labels.positionPorPercibir, position.porPercibirCents)
            unknown(labels.positionPorPercibirUnknown, position.porPercibirUnknownCount)
        }

        /** What the answer says is missing: the counts it carries, and the names and months of its own lists, in its order. */
        private fun dataQuality() {
            val quality = dashboard.dataQuality
            count(labels.dataPendingMovements, quality.pendingMovements)
            names(labels.dataAccountsWithoutBalance, quality.accountsWithoutBalance)
            names(labels.dataUnverifiedDebts, quality.unverifiedDebts)
            months(labels.dataPartialMonths, quality.partialMonths)
            months(labels.dataIncompleteMonths, quality.incompleteMonths)
            count(labels.dataCardsWithoutDeclaredDebt, quality.cardsWithoutDeclaredDebt)
        }

        /** A count of what is missing is drawn only when there is something to count; a zero adds nothing to the sentence. */
        private fun unknown(label: String, value: Long) {
            if (value > 0) count(label, value)
        }

        /** A list of names in the answer's own words: an EMPTY list is no row at all, never a label with a blank value. */
        private fun names(label: String, values: List<String>) {
            val shown = values.map(FinanzasPageRows::shownData).filter { it.isNotEmpty() }
            if (shown.isNotEmpty()) text(label, shown.joinToString(", "))
        }

        /** A list of months, each in the owner's language through C1's own month label; an empty list is no row. */
        private fun months(label: String, values: List<String>) {
            if (values.isNotEmpty()) text(label, values.joinToString(", ") { month(it) })
        }

        private fun month(raw: String): String = FinanzasPageRows.monthLabel(raw, locale, words.unknown)

        private fun magnitude(label: String, cents: Long?) {
            add(label, FinanzasFormat.magnitude(cents, locale, words))
        }

        private fun signed(label: String, cents: Long?) {
            add(label, FinanzasFormat.money(cents, locale, words))
        }

        private fun count(label: String, value: Long) {
            text(label, FinanzasPageRows.digits(value))
        }

        private fun add(label: String, figure: FinanzasFormat.Figure) {
            text(label, figure.text)
        }

        /**
         * One row of the page: a single line, the figure's own app label and its value. The tone hint stays [FinanzasTone.PLAIN]
         * on this page: a direction here is carried by the figure's own minus (a signed family) or by the absence of one (a
         * magnitude), and no word of this page says «gasto» or «ingreso».
         */
        private fun text(label: String, value: String) {
            rows += FinanzasPageRow(listOf(FinanzasPageLine(label, value)))
        }
    }
}
