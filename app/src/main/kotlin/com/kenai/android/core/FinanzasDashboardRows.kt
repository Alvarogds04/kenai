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

    /**
     * F6: where the goal's window stands, and the two answers it can have. The flags' meaning is the producer's own and it is
     * written down twice: «`true` when `now` is before the goal window» (`dashboard.ts:283` of `~/Apps/finanzas/src/core/`) and
     * «`true` when `now` is after the window: the last month is reported» (`dashboard.ts:285`), the same two cases
     * `planMonthOf` documents as «still show the last month once the goal is over» (`dashboard.ts:345–350`); the samples'
     * README reads the block's month as «the goal month that contains *now* (first before the window, last after it,
     * `beforeStart`/`afterEnd` say which)» (`README.md:291` of `~/Apps/finanzas/odd/api-samples/`).
     *
     * Neither answer carries a figure (no digits, L6): the plan's month is already beside [planHeading], and this row says only
     * WHERE the window stands. The page hands them over as a label and its value because the page's one shape is a
     * label-and-value row: the label names the thing, the sentence answers it, exactly as [FinanzasPlanLabels.incomeFixed] and
     * [FinanzasPlanLabels.noFixedIncome] do on the plan page.
     */
    val planWindow: String

    val planWindowEnded: String

    val planWindowNotStarted: String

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

    /**
     * F5: the two figures the answer TIED to [headlineAvailable], drawn right under it because the first one can be read as
     * spendable after variable spending when the other two are missing. The producer names what they are: «`starting liquid +
     * counted income - committed outflows`» (`dashboard.ts:78–79`: what [headlineAvailable] adds up) and «`availableToSpend -
     * variable estimate`: what is really left» (`dashboard.ts:80–81`) — the whole `DashboardHeadline` block is `dashboard.ts:74–88`
     * — while the estimate subtracted is the simulator's own figure for the month, so the two never disagree
     * (`dashboard.ts:27–30`). Nothing is recomputed here (S4) and nothing is formatted but through an entry of [FinanzasFormat].
     */
    val headlineMarginAfterVariable: String

    val headlineVariableEstimate: String

    val headlineStartingLiquid: String
    val headlineCommitted: String
    val headlineVerdict: String

    /** «cómo va el plan»: the plan block's one state row, drawn only when the answer marks the plan month as no-data. */
    val planState: String

    /**
     * F1: the app's own word for an answer that says there IS no goal (`hasGoal: false`). It is the sentence that REPLACES the
     * goal figure: the samples' own per-key table reads `data.plan.hasGoal` / `goalCents` as «always (`goalCents: 0` without a
     * goal)» (`README.md:292` of `~/Apps/finanzas/odd/api-samples/`), so that zero is the absence of a goal and not a goal of
     * nothing, and no goal figure is drawn. It is not [noDataYet] (the month has no rows) and not [FinanzasWords.unknown] (the
     * figure is unknown): three states, three sentences.
     *
     * It deliberately has NO default value: a default would let an implementation forget the sentence silently, so the
     * compiler asks for it on every implementer. C3 did bind it: the production adapter (`app/ResourcesFinanzasDashboardLabels.kt`)
     * answers this member with the catalogue key `finanzas_dashboard_plan_no_goal`.
     * `FinanzasLabelsTableTest` lists every member of the label interfaces with its key by reflection, so a member without a
     * table row, a row whose member is gone, or a key missing from either catalogue fails that test.
     *
     * R3-001 of review-94fc6eaee82d0a1d read this member as breaking an existing production implementation of the interface;
     * it was answered, not changed: the missing default IS the guard, and the sentence now lives in C3's adapter, which
     * `FinanzasLabelsBindingTest` reads against the table.
     */
    val planNoGoal: String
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
 *   `medianCents`, `categories.totalCents`, the plan block's `goalCents`, `reservedCents`, the progress line's `capCents`,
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
 * ([FinanzasDashboardLabels.serverNotice], the same app sentence the plan page uses, so the two pages cannot drift). Only a
 * card's `note` is such prose (F8): `withoutCap.label` is a BLOCK label the answer always carries (README:301), so it raises
 * no notice by itself, which is why an answer with data and no card note says nothing at all.
 *
 * **The no-data flag's one rule** (F2/F3; review-cfe7cab00a7ce891 R3-001): the flag's substitution covers exactly the two
 * blocks whose zeros ARE the month's own measurements — a `series[]` point and `plan.progress` — through ONE helper
 * ([figure]): **under the flag a zero of the month's own figures says the app's own no-data word, a CONFIGURED figure keeps
 * its zero, and a figure that is not zero is drawn as it arrives**. A progress STATUS word is derived from the spend, so a
 * status derived from a zero spend under the flag says the no-data word instead of asserting «dentro del límite» about a
 * month with no data.
 *
 * **The flag never reaches the plan block's own figures or the `cashflow` rows.** The samples' README reads
 * `plan.noDataYet` per key — «always booleans; `true` when the month has no movement at all» (README:297 of the samples'
 * folder) — and the deployed sample answers `plan.noDataYet: true` WITH `roomCents: 10000`, `gapCents: 1000`,
 * `freeBeforeSpendingCents: 10000`, `noCutOutcomeCents: -11000`, `withCutsOutcomeCents: -1000` and
 * `distanceToGoalCents: 2950` (`dashboard.json`): the block's projections are the plan's own answer, not the month's rows,
 * so they are drawn AS ANSWERED — a real `0,00 €` is drawn as such (a goal reached, a gap of nothing) and only a `null` is
 * the unknown word (S2, S4). The block says the flag ONCE, on its own state row. And the `/dashboard` table names NO flag
 * on `cashflow`: «`data.cashflow` | **empty** without history» (README:274) — the flag lives on a `series[]` point
 * (README:268), and the README's own convention is that «a real zero is not the same as no data» (README:319), so the
 * marker alone — the series point's state row — separates the two, and a `cashflow` row (the sample's `2026-04` row
 * answers `0/0/0`) is drawn as answered, zeros included.
 *
 * **What the page does not draw, and why** (the ledger):
 * F5 changed this ledger: `headline.marginAfterVariableCents` and `variableEstimateCents` ARE drawn now, right under
 * [FinanzasDashboardLabels.headlineAvailable] and before the rest of the block, because the answer's own KDoc names the three
 * as one sum (`dashboard.ts:78–82`: available = liquid + income − committed, and the margin = available − the variable
 * estimate, «what is really left»). The margin goes through the SIGNED entry — `verdict` is `positive` exactly when the margin
 * «is not negative» (`dashboard.ts:86–87`, computed at `:854`), so it is a figure that can carry a minus — and the estimate
 * through the magnitude one, like the `series[]` estimate it is the same simulator figure as (`dashboard.ts:27–30`, and
 * [FinanzasDashboardLabels.seriesEstimate]). `headline.countedIncomeCents` still has no app sentence of its own and is not
 * drawn: it is one of the two terms of a sum whose total and whose remainder are already on the page.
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
 * bare index would point at nothing. `hasGoal` IS read, but as the first thing the goal's row asks (F1): `false` means there is
 * no goal, so no goal figure is drawn and the row says [FinanzasDashboardLabels.planNoGoal] instead — README:292 reads
 * `goalCents: 0` without a goal, and a zero there is the absence of a goal, not a goal of nothing. `beforeStart` and `afterEnd`
 * ARE read (F6): they are the one place the answer says the goal's window does not contain `now`, and the page says it in its
 * own words when either is `true` ([FinanzasDashboardLabels.planWindow]); with both `false` — the ordinary case, and the one
 * every other sample answers — there is no row at all. The other booleans (`metaIncludesSavings`, `progress.started`, the
 * debts' `verified`) are not drawn: a boolean has no app word here and is not a figure. `plan.progress`'s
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

    /**
     * L6: whether the answer carries prose finanzas wrote TO the owner, and which is never drawn. Only a card's `note` is one:
     * the samples' per-key table reads it as a sentence («`null` when there is nothing to say», `README.md:286`), and the
     * dashboard's other prose-shaped fields are NOT notices — `plan.progress.withoutCap.label` is a BLOCK label every answer
     * carries («always `{ spentCents, label }`», `README.md:301`), `debts.items[].periodicity` is a vocabulary word (a value of
     * every row, `null` in all five), and `headline.verdict`, `monthSource` and a progress `status` are closed enums the page
     * draws through its own words. So the block label alone raises nothing (F8): a page with data and no card note says no
     * notice at all.
     */
    private fun carriesProse(dashboard: FinanzasDashboard): Boolean =
        dashboard.cards.any { !it.note.isNullOrBlank() }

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
            // F5: the answer's own breakdown, right under the figure it is a breakdown of — what is really left once the
            // estimated variable spend is subtracted, and then that estimate. Signed first (the margin may be negative, and
            // `verdict` is nothing but its sign), magnitude second (an estimate of a spend).
            signed(labels.headlineMarginAfterVariable, headline.marginAfterVariableCents)
            magnitude(labels.headlineVariableEstimate, headline.variableEstimateCents)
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
            // F6: where the goal's window stands. The two flags are mutually exclusive in the producer (`planMonthOf`,
            // `dashboard.ts:345–370`: before the window, inside it, or after it) and both `false` is the ordinary case, which
            // draws no row at all.
            if (plan.beforeStart) {
                text(labels.planWindow, labels.planWindowNotStarted)
            } else if (plan.afterEnd) {
                text(labels.planWindow, labels.planWindowEnded)
            }
            // The answer carries the flag in two places of the same block; the block says it once.
            if (plan.noDataYet || plan.progress.noDataYet) text(labels.planState, labels.noDataYet)
            // F1: `hasGoal: false` has no goal figure to draw — `goalCents: 0` is the ABSENCE of a goal (README:292) — so the
            // goal's own row says the app's word instead of a `0,00 €` the owner could read as a goal of nothing.
            if (plan.hasGoal) magnitude(labels.planGoal, plan.goalCents) else text(labels.planGoal, labels.planNoGoal)
            magnitude(labels.planReserved, plan.reservedCents)
            // S4, NOT F2/F3: the projections are the block's own answer even when the plan month has no rows — the deployed
            // sample answers `plan.noDataYet: true` WITH `roomCents: 10000`, `gapCents: 1000`, `freeBeforeSpendingCents:
            // 10000`, `noCutOutcomeCents: -11000`, `withCutsOutcomeCents: -1000` and `distanceToGoalCents: 2950`
            // (`dashboard.json`; the flag is the plan month's «no movement at all», README:297 of the samples folder) — so
            // they are drawn AS ANSWERED: a real `0,00 €` is drawn as such and only a `null` is the unknown word (S2).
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
            magnitude(labels.progressWithoutCapSpent, progress.noDataYet, progress.withoutCap.spentCents)
            for (line in progress.lines) {
                val name = FinanzasPageRows.shownData(line.category)
                magnitude(labels.progressCap(name), line.capCents)
                magnitude(labels.progressSpent(name), progress.noDataYet, line.spentCents)
                magnitude(labels.progressOver(name), progress.noDataYet, line.overCents)
                status(labels.progressStatus(name), progress.noDataYet, line.spentCents, line.status)
            }
        }

        /**
         * One point per month. F2/F3: a point the answer marks `noDataYet` keeps the app's state word AND is drawn figure by
         * figure — its zeros are not measurements (the app's word, never `0,00 €`) and a figure that is NOT zero, like the
         * samples' `estimateCents`, is the answer's own and is drawn. The state row stays: it says what the flag says.
         */
        private fun series() {
            for (point in dashboard.series) {
                val month = month(point.month)
                if (point.noDataYet) text(labels.seriesState(month), labels.noDataYet)
                magnitude(labels.seriesIncome(month), point.noDataYet, point.incomeCents)
                magnitude(labels.seriesExpense(month), point.noDataYet, point.expenseCents)
                magnitude(labels.seriesActualExpense(month), point.noDataYet, point.actualExpenseCents)
                magnitude(labels.seriesEstimate(month), point.noDataYet, point.estimateCents)
                if (point.partial) text(labels.seriesState(month), labels.partial)
            }
        }

        /**
         * The `cashflow` block's three figures — the month's income, its expense and their signed net — one row each, under
         * their own labels (R2-001), in the answer's order, NEVER substituted. The `/dashboard` answer carries a
         * `noDataYet` flag on a `series[]` point (README:268 of the samples' folder) and NO flag on `cashflow`
         * («`data.cashflow` | **empty** without history», README:274); the README's own convention is that «a real zero is
         * not the same as no data» (README:319), so the marker stays on the series point's own state row and the block
         * draws EVERY row AS ANSWERED — the `0/0/0` row of `dashboard.json`'s `2026-04` (whose series point carries the
         * flag) is three measured zeros. The samples also list month `2026-04`, one with only internal rows, still counted:
         * its cashflow zero may be a computed zero (README:149/:202), and an UNDOCUMENTED flag-on-cashflow extension never
         * hides it behind the app's no-data word.
         */
        private fun cashflow() {
            for (row in dashboard.cashflow) {
                val month = month(row.month)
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

        /**
         * F2/F3 — the flag's substitution for the ONLY two blocks the samples' README marks with a `noDataYet` flag that
         * governs them, a `series[]` point (README:268) and `plan.progress` (README:303): **under the flag a ZERO of the
         * month's own figures is not a measurement and a NON-ZERO is drawn, while a CONFIGURED figure keeps its zero
         * (R3-001).** A zero says the app's own no-data word ([FinanzasDashboardLabels.noDataYet]) and never
         * `0,00 €`/`0 %`; a figure that is NOT zero goes through its own formatter entry exactly as it would without the
         * flag; a `null` keeps the formatter's unknown word, because the answer did not carry the figure at all (S2) —
         * three different absences, three different sentences.
         *
         * The rule answers the two OPPOSITE advisories this commit was asked to settle: review-45028da5dbdb7490 R3-002
         * (a flagged month's `0/0/0` was drawn as if it had been measured) and review-5b4799cf92045aea R3-001 (a flagged
         * figure that was NOT zero was hidden behind the same word), and this fix NARROWS it to the two blocks above: the
         * plan block's projections are the plan's own answer beside a flagged month (`dashboard.json` answers
         * `plan.noDataYet: true` WITH `roomCents: 10000`, README:297) and `cashflow` carries no flag at all (README:274),
         * so neither of the two is routed through this rule any more.
         *
         * **What the flag does NOT cover** (R3-001): a figure the owner or the plan CONFIGURED exists with no movement at all, so
         * its zero is a value; those call sites keep the plain entry. The ledger, read from the producer, never guessed:
         * `plan.goalCents`: configured — `dashboard.ts:700`. `plan.reservedCents`: configured — `dashboard.ts:710` → `plan.ts:2505`.
         * `progress.lines[].capCents`: configured — `plan.ts:956`/`:979`/`:1017`.
         * `plan.roomCents`: movements — `plan.ts:2515`. `plan.gapCents`: movements — `plan.ts:553`.
         * `plan.freeBeforeSpendingCents`/`noCutOutcomeCents`/`withCutsOutcomeCents`/`distanceToGoalCents`: movements — `plan.ts:2903–2907`.
         * `progress.withoutCap.spentCents`/`lines[].spentCents`/`overCents`: movements — `dashboard.ts:404`/`:406`/`:418`.
         * `series[]`'s `incomeCents`/`expenseCents`/`actualExpenseCents`/`estimateCents`: movements — `dashboard.ts:766–768`.
         * NOT routed here: the plan block's projections just listed (the plan's own answer for the block, drawn as answered),
         * `cashflow[]`/`categories.lines[]` which are movements too (`dashboard.ts:830`) with no flag the README names on
         * cashflow (README:274), and `debts`, `cards` and `position`, declared balances no month's row moves.
         */
        private fun figure(label: String, noData: Boolean, cents: Long?, draw: (Long?) -> FinanzasFormat.Figure) {
            text(label, if (noData && cents == 0L) labels.noDataYet else draw(cents).text)
        }

        private fun magnitude(label: String, noData: Boolean, cents: Long?) {
            figure(label, noData, cents) { FinanzasFormat.magnitude(it, locale, words) }
        }

        private fun signed(label: String, noData: Boolean, cents: Long?) {
            figure(label, noData, cents) { FinanzasFormat.money(it, locale, words) }
        }

        /**
         * A progress line's STATUS (`dentro | ritmo | pasado`) is derived from the spend, so a status derived from a ZERO spend
         * under the flag would assert «dentro del límite» about a month with no data at all: it says the no-data word instead
         * (F2/F3). A line whose spend is not zero has data and keeps the answer's own word.
         */
        private fun status(label: String, noData: Boolean, spentCents: Long, status: FinanzasProgressStatus) {
            text(label, if (noData && spentCents == 0L) labels.noDataYet else FinanzasFormat.word(status, words))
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
