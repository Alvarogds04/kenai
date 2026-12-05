package com.kenai.android.app

import android.content.res.Resources
import com.kenai.android.R
import com.kenai.android.core.FinanzasPlanLabels

/**
 * KN-38 T5/C3a: C2's plan-page vocabulary ([FinanzasPlanLabels]) backed by the generated catalogue, one `R.string` per member.
 * Nine dashboard labels reuse these same keys, because the figure is the same figure on both pages (rule 4). Nothing is composed
 * here: the seven `(name)` members are their key with the category's or the cut's own name in its single slot — the name is the
 * owner's data and passes through untouched (L6). The two-function constructor is what lets a JVM test EXERCISE it, while
 * `from(...)` is the only line that touches a [Resources]. Every member maps to exactly one row of
 * `FinanzasLabelsTableTest.kt`'s table, re-read and checked by `FinanzasLabelsBindingTest`.
 */
class ResourcesFinanzasPlanLabels(
    private val text: (Int) -> String,
    private val textWithArgument: (Int, Any) -> String,
) : FinanzasPlanLabels {
    override val columnFigure: String get() = text(R.string.finanzas_plan_column_figure)
    override val columnAmount: String get() = text(R.string.finanzas_plan_column_amount)
    override val tierNone: String get() = text(R.string.finanzas_plan_tier_none)
    override val noDataYet: String get() = text(R.string.finanzas_plan_no_data_yet)
    override val serverNotice: String get() = text(R.string.finanzas_plan_server_notice)
    override val goalMeta: String get() = text(R.string.finanzas_plan_goal_meta)
    override val goalSaving: String get() = text(R.string.finanzas_plan_goal_saving)
    override val goalReserved: String get() = text(R.string.finanzas_plan_goal_reserved)
    override val goalTotal: String get() = text(R.string.finanzas_plan_goal_total)
    override val incomeTotal: String get() = text(R.string.finanzas_plan_income_total)
    override val incomeSavings: String get() = text(R.string.finanzas_plan_income_savings)
    override val incomeFixed: String get() = text(R.string.finanzas_plan_income_fixed)
    override val noFixedIncome: String get() = text(R.string.finanzas_plan_no_fixed_income)
    override val fixedTotal: String get() = text(R.string.finanzas_plan_fixed_total)
    override val fixedDuplicates: String get() = text(R.string.finanzas_plan_fixed_duplicates)
    override val essentialTotal: String get() = text(R.string.finanzas_plan_essential_total)
    override val flexibleTotal: String get() = text(R.string.finanzas_plan_flexible_total)
    override val prescindibleTotal: String get() = text(R.string.finanzas_plan_prescindible_total)
    override val nonEssentialTotal: String get() = text(R.string.finanzas_plan_non_essential_total)
    override val unclassifiedTotal: String get() = text(R.string.finanzas_plan_unclassified_total)
    override val excludedTotal: String get() = text(R.string.finanzas_plan_excluded_total)
    override val excludedCategories: String get() = text(R.string.finanzas_plan_excluded_categories)
    override val oneOffTotal: String get() = text(R.string.finanzas_plan_one_off_total)
    override val debtDueTotal: String get() = text(R.string.finanzas_plan_debt_due_total)
    override val priorityDebtsTotal: String get() = text(R.string.finanzas_plan_priority_debts_total)
    override val debtsEndDate: String get() = text(R.string.finanzas_plan_debts_end_date)
    override val debtsMonthlyToClear: String get() = text(R.string.finanzas_plan_debts_monthly_to_clear)
    override val habitualNonEssential: String get() = text(R.string.finanzas_plan_habitual_non_essential)
    override val room: String get() = text(R.string.finanzas_plan_room)
    override val shortfall: String get() = text(R.string.finanzas_plan_shortfall)
    override val shortfallNoFreeSpending: String get() = text(R.string.finanzas_plan_shortfall_no_free)
    override val freeBeforeSpending: String get() = text(R.string.finanzas_plan_free_before_spending)
    override val noCutOutcome: String get() = text(R.string.finanzas_plan_no_cut_outcome)
    override val withCutsOutcome: String get() = text(R.string.finanzas_plan_with_cuts_outcome)
    override val distanceToGoal: String get() = text(R.string.finanzas_plan_distance_to_goal)
    override val cutsNeeded: String get() = text(R.string.finanzas_plan_cuts_needed)
    override val cutsFreed: String get() = text(R.string.finanzas_plan_cuts_freed)
    override val cutsGap: String get() = text(R.string.finanzas_plan_cuts_gap)
    override val optimisticSaving: String get() = text(R.string.finanzas_plan_optimistic_saving)
    override val possibleSaving: String get() = text(R.string.finanzas_plan_possible_saving)
    override val paceDays: String get() = text(R.string.finanzas_plan_pace_days)
    override val roomPerDay: String get() = text(R.string.finanzas_plan_room_per_day)
    override val habitualPerDay: String get() = text(R.string.finanzas_plan_habitual_per_day)
    override val latestDataMonth: String get() = text(R.string.finanzas_plan_latest_data_month)
    override val monthsWithoutData: String get() = text(R.string.finanzas_plan_months_without_data)
    override val confirmedShare: String get() = text(R.string.finanzas_plan_confirmed_share)
    override val monthSource: String get() = text(R.string.finanzas_plan_month_source)
    override fun categoryHabitual(name: String): String = textWithArgument(R.string.finanzas_plan_category_habitual, name)
    override fun categoryTier(name: String): String = textWithArgument(R.string.finanzas_plan_category_tier, name)
    override fun cutHabitual(name: String): String = textWithArgument(R.string.finanzas_plan_cut_habitual, name)
    override fun cutCap(name: String): String = textWithArgument(R.string.finanzas_plan_cut_cap, name)
    override fun cutFreed(name: String): String = textWithArgument(R.string.finanzas_plan_cut_freed, name)
    override fun cutTier(name: String): String = textWithArgument(R.string.finanzas_plan_cut_tier, name)
    override fun cutSource(name: String): String = textWithArgument(R.string.finanzas_plan_cut_source, name)

    companion object {
        /**
         * The one line of this file that touches a [Resources] — C3b calls `ResourcesFinanzasPlanLabels.from(strings)` and
         * gets the adapter — and the only part a JVM test never runs: `%1$s` and `%1$d` are formatted by the
         * platform through the same vararg, and that happens on a phone.
         */
        fun from(strings: Resources): ResourcesFinanzasPlanLabels =
            ResourcesFinanzasPlanLabels({ id -> strings.getString(id) }, { id, argument -> strings.getString(id, argument) })
    }
}
