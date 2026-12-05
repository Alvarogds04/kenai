package com.kenai.android.core

import java.util.Locale

/**
 * The words the PLAN page needs (KN-38 T5/C2), handed in from outside so this file stays Android-free and pure. It is
 * deliberately SEPARATE from [FinanzasLabels] (the state and list-page sentences of C1) and from [FinanzasWords] (the
 * formatter's vocabulary): a page's own figure labels grow neither of them, and C3 backs this one with string resources.
 *
 * Every member is an app-owned word (L6: frases de la app, nunca un comando de finanzas). Two are not the formatter's own:
 * [tierNone], because a `tier` of `null` is a tier the contract does not have — not one nobody knows, which is what
 * `desconocido` says — and [serverNotice], the one sentence the page says when finanzas wrote prose it does not draw.
 */
interface FinanzasPlanLabels {
    /** The two columns of the plan's table: the figure's own name, and the figure. */
    val columnFigure: String
    val columnAmount: String

    /** «sin nivel»: the label of a `tier` the contract leaves `null` (`unclassified`), which is NOT the formatter's unknown. */
    val tierNone: String

    /** «sin datos todavía»: the app's word for the answer's own absence of data — `latestDataMonth: null`, `noDataYet`. */
    val noDataYet: String

    /** L6: the one sentence a page says when the answer carries finanzas' own prose, which is never drawn. */
    val serverNotice: String

    val goalMeta: String
    val goalSaving: String
    val goalReserved: String
    val goalTotal: String
    val incomeTotal: String
    val incomeSavings: String

    /**
     * F11: the label of the row that says there is NO fixed income recorded. Drawn only when `income.hasFixedIncome` is
     * `false`, because BOTH documents say that is what a `false` is for: the samples' README — «always boolean; `false` says the
     * output must tell it» (`/home/alvaro/Apps/finanzas/odd/api-samples/README.md:230`) — and the producer's own KDoc —
     * «`false` means no recurring income is flagged `fijo`: the output has to say it»
     * (`/home/alvaro/Apps/finanzas/src/core/plan.ts:1071-1072`). «Ingresos fijos 0,00 €» alone only implies it.
     */
    val incomeFixed: String

    /** F11: what that row says, in the app's own words and with no figure in it: the flag is a FACT the answer carries, not an
     * amount, and a zero here would be the app inventing one (S2, S4). */
    val noFixedIncome: String
    val fixedTotal: String
    val fixedDuplicates: String
    val essentialTotal: String
    val flexibleTotal: String
    val prescindibleTotal: String
    val nonEssentialTotal: String
    val unclassifiedTotal: String
    val excludedTotal: String
    val excludedCategories: String
    val oneOffTotal: String
    val debtDueTotal: String
    val priorityDebtsTotal: String
    val debtsEndDate: String
    val debtsMonthlyToClear: String
    val habitualNonEssential: String
    val room: String

    /**
     * `result.shortfallCents`, which the contract calls SIGNED and the sample answers `-23000`: the month's own outcome
     * once the habitual non-essential spending is counted, and it may carry a minus.
     *
     * **What the producer says it is** (`/home/alvaro/Apps/finanzas/src/core/plan.ts:1131-1147`, computed at `:2899-2904`):
     * `room - nonEssentialTotal`. That is the SAME formula `result.noCutOutcomeCents` is built from
     * (`noCutOutcomeCents = room - nonEssentialTotal`, `:2901`), so the two keys are ONE number: the page keeps two rows only
     * because the contract names two keys, and never claims they can differ. An earlier wording said no sentence tied them;
     * the producer's own formula does.
     *
     * Its word is therefore an OUTCOME word and never one that says something is missing: a «falta» over a minus would say
     * two opposite things at once (F7's finding, `aSignedShortfallIsAnOutcomeAndOnlyThePositiveFigureKeepsTheMissingWord`).
     */
    val shortfall: String

    /**
     * `result.shortfallWithNoFreeSpendingCents`: how much short the month is even with zero free spending — the producer's
     * own meaning for the row, in this app's words.
     *
     * **What its formula guarantees** (`/home/alvaro/Apps/finanzas/src/core/plan.ts:1131-1147`, computed at `:2899-2904`):
     * `max(0, -room)`, so it is NEVER negative, unlike `shortfallCents` above. A minus on this row would be an answer that
     * breaks its own contract, and the row is drawn through `money` all the same, because the samples' per-key table calls
     * the whole `result.*` block «may be negative» and the FAMILY — never the value in hand — picks the formatter entry (S10).
     */
    val shortfallNoFreeSpending: String
    val freeBeforeSpending: String
    val noCutOutcome: String
    val withCutsOutcome: String
    val distanceToGoal: String
    val cutsNeeded: String
    val cutsFreed: String
    val cutsGap: String
    val optimisticSaving: String
    val possibleSaving: String
    val paceDays: String
    val roomPerDay: String
    val habitualPerDay: String
    val latestDataMonth: String
    val monthsWithoutData: String
    val confirmedShare: String
    val monthSource: String

    /** One category of a tier block: the sentence around the category's own name, which the page passes through its data rule. */
    fun categoryHabitual(name: String): String

    fun categoryTier(name: String): String

    fun cutHabitual(name: String): String

    fun cutCap(name: String): String

    fun cutFreed(name: String): String

    fun cutTier(name: String): String

    fun cutSource(name: String): String
}

/**
 * KN-38 T5, commit C2 (S2, S4, S9, S10, S11, L5, L6): what the PLAN page says, decided in pure code, so the Compose layer only
 * draws what this returns and every decision is testable on the JVM. Android-free: the words arrive in a [FinanzasWords] and a
 * [FinanzasPlanLabels], the language in a [Locale]; nothing reads `R`, a clock or a phone setting, nothing is kept between
 * calls, so every function is safe from any thread.
 *
 * **Nothing is computed and nothing is formatted here** (S4). Every figure is a field of the answer, drawn through the entry
 * of [FinanzasFormat] the document gives its family, chosen by the FAMILY and never by the value in hand:
 *
 * - `magnitude` for every figure the contract calls a positive magnitude — the block totals — and for the goal's `metaCents`,
 *   which is a target and not a balance. A negative in that family is a broken answer, and `magnitude` answers the unknown
 *   word there instead of a minus the contract does not carry (S10).
 * - `money` for every figure that may carry a minus: `roomCents`, `shortfallCents`, `freeBeforeSpendingCents`, the two
 *   outcomes, `cuts.gapCents`, `distanceToGoalCents` and `pace.roomPerDayCents` (a room per day, `null` when the room is
 *   negative).
 * - `digits` for a COUNT — `fixed.duplicates` how many groups, `pace.days` — and `FinanzasFormat.percentage` for the answer's
 *   own basis points.
 * - [FinanzasWords.unknown] for a figure the answer did not carry, never a `0` (S2).
 *
 * **The month is the server's** (L5, S11): the plan page asks `/plan` without `mes`, so the title says the month the ANSWER is
 * about — in the owner's language, through C1's [FinanzasPageRows.monthLabel] — and the row of [FinanzasPlanLabels.monthSource]
 * says why it is that month, through the formatter's own word for the three-value vocabulary. A month or a source this build
 * does not know is never printed raw (S5).
 *
 * **The app's own words, always** (L6, Q12). No text of the answer is drawn: not `excluded.note` (which spells a `finanzas …`
 * command), not `warnings`, not `assumptions`, not an `openQuestion`'s label or detail, not a line's or a field's own label. A
 * page that carried prose says ONE sentence of its own instead ([FinanzasPlanLabels.serverNotice]) and draws none of the text.
 * The owner's DATA is drawn as data — a category's name, a cut's category, the debt end date — through C1's `shownData` rule.
 *
 * **What the page does not draw, and why** (the document decides what a page says; this is the ledger of its omissions):
 * `income.lines`, `income.savingLines`, `fixed.lines`, `oneOffs.lines`, `oneOffs.debtDue.lines`, `priorityDebts.lines`,
 * `priorityDebts.priorityDebtLine` and `cuts.fixedBySize` are not drawn one by one, because the only label a line carries is
 * finanzas' own prose (L6) and a figure with no app label is a bare number (rule 4); their block totals are drawn instead.
 * `projection.months`/`totals`, `priorityDebts.ladder` and `goal.startMonth`/`months` are not drawn in this commit either:
 * their per-row figures have no app label, and the dashboard's plan window (C2b) shows the months one by one. The three
 * `answers.*` are OMITTED: they are the owner's answers to the plan's own questions, `null` in both samples, and the app has no
 * sentence for what one of their numbers means — three «desconocido» rows that say nothing would be worse than no row. The
 * booleans (`goal.metaIncludesSavings`, `unknowns.metaSet`, `unknowns.fixedIncomeFlagged`) are not drawn: a boolean has no app
 * word here and is not a figure. `income.hasFixedIncome` is the ONE boolean the page DOES draw (F11): it is not a figure either,
 * so it is drawn as a sentence of the app's own and only when it is `false` — README `:230` and `plan.ts:1071-1072` both say a
 * `false` «has to say it». `unknowns.baseMonthsRequested`/`baseMonthsUsed`,
 * `fixedGroupsNotCounted`, `partialBaseMonths` and `coverageGaps` are counts about the plan's own machinery, and the two
 * sentences that matter to the owner — the last month with data and the months without data — are drawn instead.
 */
object FinanzasPlanRows {
    /**
     * The plan page, drawn from [plan] — or the page's title and no row when there is no plan answer to draw (the page is not
     * asked yet, or the answer is another route's). Pure and thread-safe: nothing is read but the arguments, nothing is kept
     * between calls, and the same arguments always answer the same page.
     */
    fun of(
        plan: FinanzasPlan?,
        locale: Locale,
        words: FinanzasWords,
        labels: FinanzasLabels,
        planLabels: FinanzasPlanLabels,
    ): FinanzasPageView.Rows {
        // L5, S11: the title says the month the PLAN answered for, in the owner's language, and never a month the app asked for.
        val title = plan?.let {
            labels.pageTitleWithMonth(FinanzasPage.PLAN, FinanzasPageRows.monthLabel(it.month, locale, words.unknown))
        } ?: labels.pageTitle(FinanzasPage.PLAN)
        val page = plan?.let { FigurePage(it, locale, words, planLabels).rows() }.orEmpty()
        return FinanzasPageView.Rows(
            title = title,
            header = listOf(planLabels.columnFigure, planLabels.columnAmount),
            rows = page,
            // L6: the answer's prose is never drawn, so a page that carried prose says one sentence of the app's own.
            note = plan?.let { if (carriesProse(it)) planLabels.serverNotice else null },
        )
    }

    /**
     * L6: whether the answer carries any of finanzas' own prose. Each of these is text written by the server — the excluded
     * categories' note spells a `finanzas plan incluir` command, and the warnings and the open questions are sentences — so one
     * of them is enough for the page's own notice, and not one character of any of them is drawn.
     */
    private fun carriesProse(plan: FinanzasPlan): Boolean =
        plan.excluded.note.isNotBlank() ||
            plan.warnings.isNotEmpty() ||
            plan.assumptions.isNotEmpty() ||
            plan.openQuestions.isNotEmpty()

    /**
     * One page's worth of rows, built from one answer. It is a class instead of a dozen functions so the answer, the language
     * and the labels are handed over once, and every row goes through the same two entry points ([magnitude], [signed]).
     */
    private class FigurePage(
        private val plan: FinanzasPlan,
        private val locale: Locale,
        private val words: FinanzasWords,
        private val labels: FinanzasPlanLabels,
    ) {
        private val rows = mutableListOf<FinanzasPageRow>()

        fun rows(): List<FinanzasPageRow> {
            goal()
            income()
            fixed()
            tiers()
            excluded()
            oneOffs()
            priorityDebts()
            result()
            cuts()
            pace()
            dataQuality()
            return rows
        }

        private fun goal() {
            magnitude(labels.goalMeta, plan.goal.metaCents)
            magnitude(labels.goalSaving, plan.goal.savingCents)
            magnitude(labels.goalReserved, plan.goal.reservedCents)
            magnitude(labels.goalTotal, plan.goal.metaTotalCents)
        }

        private fun income() {
            magnitude(labels.incomeTotal, plan.income.totalCents)
            magnitude(labels.incomeSavings, plan.income.savingCents)
            // F11: no fixed income is a FACT the answer carries, not a zero. Both documents say a `false` has to be told — the
            // samples' README (`odd/api-samples/README.md:230`) and the producer (`src/core/plan.ts:1071-1072`) — so the page
            // says it in its own words instead of leaving «Ingresos fijos 0,00 €» to imply it. A `true` adds no row at all.
            if (!plan.income.hasFixedIncome) text(labels.incomeFixed, labels.noFixedIncome)
        }

        private fun fixed() {
            magnitude(labels.fixedTotal, plan.fixed.totalCents)
            count(labels.fixedDuplicates, plan.fixed.duplicateGroups.toLong())
        }

        private fun tiers() {
            magnitude(labels.essentialTotal, plan.essential.totalCents)
            categories(plan.essential.categories)
            magnitude(labels.flexibleTotal, plan.nonEssential.flexible.totalCents)
            categories(plan.nonEssential.flexible.categories)
            magnitude(labels.prescindibleTotal, plan.nonEssential.prescindible.totalCents)
            categories(plan.nonEssential.prescindible.categories)
            magnitude(labels.nonEssentialTotal, plan.nonEssential.totalCents)
            magnitude(labels.unclassifiedTotal, plan.unclassified.totalCents)
            categories(plan.unclassified.categories)
        }

        /** One block's category lines: the name as DATA and its habitual spend, then the tier as a word (or «sin nivel», rule 4). */
        private fun categories(categories: List<FinanzasPlanCategoryLine>) {
            for (category in categories) {
                val name = FinanzasPageRows.shownData(category.category)
                magnitude(labels.categoryHabitual(name), category.habitualCents)
                text(labels.categoryTier(name), tier(category.tier))
            }
        }

        private fun excluded() {
            magnitude(labels.excludedTotal, plan.excluded.totalCents)
            // The categories' own names are DATA; the answer's note beside them is prose and is never drawn (L6). An empty
            // list is no row at all, never a label with a blank value.
            val names = plan.excluded.categories.map(FinanzasPageRows::shownData).filter { it.isNotEmpty() }
            if (names.isNotEmpty()) text(labels.excludedCategories, names.joinToString(", "))
        }

        private fun oneOffs() {
            magnitude(labels.oneOffTotal, plan.oneOffs.totalCents)
            magnitude(labels.debtDueTotal, plan.oneOffs.debtDue.totalCents)
        }

        private fun priorityDebts() {
            magnitude(labels.priorityDebtsTotal, plan.priorityDebts.totalCents)
            // A date is data, not prose: it is shown as the answer carries it, and a `null` date is the unknown word.
            text(labels.debtsEndDate, plan.priorityDebts.endDate?.let(FinanzasPageRows::shownData) ?: words.unknown)
            magnitude(labels.debtsMonthlyToClear, plan.priorityDebts.monthlyToClearByEndDateCents)
        }

        /** The plan's own result block: one magnitude and seven SIGNED figures, which may be negative and say so. */
        private fun result() {
            magnitude(labels.habitualNonEssential, plan.result.habitualNonEssentialCents)
            signed(labels.room, plan.result.roomCents)
            signed(labels.shortfall, plan.result.shortfallCents)
            signed(labels.shortfallNoFreeSpending, plan.result.shortfallWithNoFreeSpendingCents)
            signed(labels.freeBeforeSpending, plan.result.freeBeforeSpendingCents)
            signed(labels.noCutOutcome, plan.result.noCutOutcomeCents)
            signed(labels.withCutsOutcome, plan.result.withCutsOutcomeCents)
            signed(labels.distanceToGoal, plan.result.distanceToGoalCents)
        }

        private fun cuts() {
            magnitude(labels.cutsNeeded, plan.cuts.neededCents)
            magnitude(labels.cutsFreed, plan.cuts.freedCents)
            signed(labels.cutsGap, plan.cuts.gapCents)
            magnitude(labels.optimisticSaving, plan.cuts.optimisticSavingCents)
            magnitude(labels.possibleSaving, plan.cuts.possibleSavingCents)
            // One row per proposed cap: habitual spend, the cap, what it frees, the tier and where the cap came from — each
            // under the app's own sentence with the category's name as data.
            for (cut in plan.cuts.lines) {
                val name = FinanzasPageRows.shownData(cut.category)
                magnitude(labels.cutHabitual(name), cut.habitualCents)
                magnitude(labels.cutCap(name), cut.capCents)
                magnitude(labels.cutFreed(name), cut.freedCents)
                text(labels.cutTier(name), tier(cut.tier))
                text(labels.cutSource(name), FinanzasFormat.word(cut.capSource, words))
            }
        }

        private fun pace() {
            count(labels.paceDays, plan.pace.days)
            signed(labels.roomPerDay, plan.pace.roomPerDayCents)
            magnitude(labels.habitualPerDay, plan.pace.habitualPerDayCents)
        }

        private fun dataQuality() {
            // S2-der, rule 5: an absent last month is «sin datos todavía», never a figure, and the months without data are
            // NAMED in the owner's language instead of drawn as their bytes.
            text(
                labels.latestDataMonth,
                plan.latestDataMonth?.let { FinanzasPageRows.monthLabel(it, locale, words.unknown) } ?: labels.noDataYet,
            )
            if (plan.unknowns.monthsWithoutData.isNotEmpty()) {
                text(
                    labels.monthsWithoutData,
                    plan.unknowns.monthsWithoutData.joinToString(", ") { FinanzasPageRows.monthLabel(it, locale, words.unknown) },
                )
            }
            add(labels.confirmedShare, FinanzasFormat.percentage(plan.unknowns.categoryConfidence.confirmedShareBps, locale, words))
            text(labels.monthSource, FinanzasFormat.word(plan.monthSource, words))
        }

        /**
         * Rule 4: a `tier` of `null` is a tier the contract does not carry — «sin nivel» — and never the formatter's unknown,
         * which is reserved for a word this build does not know. The two sentences are therefore two different strings.
         */
        private fun tier(tier: FinanzasTier?): String = tier?.let { FinanzasFormat.word(it, words) } ?: labels.tierNone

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
