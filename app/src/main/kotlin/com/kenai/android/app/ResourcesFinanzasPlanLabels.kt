package com.kenai.android.app

import android.content.res.Resources
import com.kenai.android.R
import com.kenai.android.core.FinanzasPlanLabels

/**
 * KN-38 T5/C3a: C2's plan-page vocabulary ([FinanzasPlanLabels]) backed by the generated catalogue, one `R.string` per member.
 * Nine dashboard labels reuse these same keys, because the figure is the same figure on both pages (rule 4). Nothing is composed
 * here: the seven `(name)` members are their key with the category's or the cut's own name in its single slot — the name is the
 * owner's data and passes through untouched (L6). Every member maps to exactly one row of `FinanzasLabelsTableTest.kt`'s table,
 * re-read and checked by `FinanzasLabelsBindingTest`.
 */
class ResourcesFinanzasPlanLabels(private val strings: Resources) : FinanzasPlanLabels {
    override val columnFigure: String get() = strings.getString(R.string.finanzas_plan_column_figure)
    override val columnAmount: String get() = strings.getString(R.string.finanzas_plan_column_amount)
    override val tierNone: String get() = strings.getString(R.string.finanzas_plan_tier_none)
    override val noDataYet: String get() = strings.getString(R.string.finanzas_plan_no_data_yet)
    override val serverNotice: String get() = strings.getString(R.string.finanzas_plan_server_notice)
    override val goalMeta: String get() = strings.getString(R.string.finanzas_plan_goal_meta)
    override val goalSaving: String get() = strings.getString(R.string.finanzas_plan_goal_saving)
    override val goalReserved: String get() = strings.getString(R.string.finanzas_plan_goal_reserved)
    override val goalTotal: String get() = strings.getString(R.string.finanzas_plan_goal_total)
    override val incomeTotal: String get() = strings.getString(R.string.finanzas_plan_income_total)
    override val incomeSavings: String get() = strings.getString(R.string.finanzas_plan_income_savings)
    override val incomeFixed: String get() = strings.getString(R.string.finanzas_plan_income_fixed)
    override val noFixedIncome: String get() = strings.getString(R.string.finanzas_plan_no_fixed_income)
    override val fixedTotal: String get() = strings.getString(R.string.finanzas_plan_fixed_total)
    override val fixedDuplicates: String get() = strings.getString(R.string.finanzas_plan_fixed_duplicates)
    override val essentialTotal: String get() = strings.getString(R.string.finanzas_plan_essential_total)
    override val flexibleTotal: String get() = strings.getString(R.string.finanzas_plan_flexible_total)
    override val prescindibleTotal: String get() = strings.getString(R.string.finanzas_plan_prescindible_total)
    override val nonEssentialTotal: String get() = strings.getString(R.string.finanzas_plan_non_essential_total)
    override val unclassifiedTotal: String get() = strings.getString(R.string.finanzas_plan_unclassified_total)
    override val excludedTotal: String get() = strings.getString(R.string.finanzas_plan_excluded_total)
    override val excludedCategories: String get() = strings.getString(R.string.finanzas_plan_excluded_categories)
    override val oneOffTotal: String get() = strings.getString(R.string.finanzas_plan_one_off_total)
    override val debtDueTotal: String get() = strings.getString(R.string.finanzas_plan_debt_due_total)
    override val priorityDebtsTotal: String get() = strings.getString(R.string.finanzas_plan_priority_debts_total)
    override val debtsEndDate: String get() = strings.getString(R.string.finanzas_plan_debts_end_date)
    override val debtsMonthlyToClear: String get() = strings.getString(R.string.finanzas_plan_debts_monthly_to_clear)
    override val habitualNonEssential: String get() = strings.getString(R.string.finanzas_plan_habitual_non_essential)
    override val room: String get() = strings.getString(R.string.finanzas_plan_room)
    override val shortfall: String get() = strings.getString(R.string.finanzas_plan_shortfall)
    override val shortfallNoFreeSpending: String get() = strings.getString(R.string.finanzas_plan_shortfall_no_free)
    override val freeBeforeSpending: String get() = strings.getString(R.string.finanzas_plan_free_before_spending)
    override val noCutOutcome: String get() = strings.getString(R.string.finanzas_plan_no_cut_outcome)
    override val withCutsOutcome: String get() = strings.getString(R.string.finanzas_plan_with_cuts_outcome)
    override val distanceToGoal: String get() = strings.getString(R.string.finanzas_plan_distance_to_goal)
    override val cutsNeeded: String get() = strings.getString(R.string.finanzas_plan_cuts_needed)
    override val cutsFreed: String get() = strings.getString(R.string.finanzas_plan_cuts_freed)
    override val cutsGap: String get() = strings.getString(R.string.finanzas_plan_cuts_gap)
    override val optimisticSaving: String get() = strings.getString(R.string.finanzas_plan_optimistic_saving)
    override val possibleSaving: String get() = strings.getString(R.string.finanzas_plan_possible_saving)
    override val paceDays: String get() = strings.getString(R.string.finanzas_plan_pace_days)
    override val roomPerDay: String get() = strings.getString(R.string.finanzas_plan_room_per_day)
    override val habitualPerDay: String get() = strings.getString(R.string.finanzas_plan_habitual_per_day)
    override val latestDataMonth: String get() = strings.getString(R.string.finanzas_plan_latest_data_month)
    override val monthsWithoutData: String get() = strings.getString(R.string.finanzas_plan_months_without_data)
    override val confirmedShare: String get() = strings.getString(R.string.finanzas_plan_confirmed_share)
    override val monthSource: String get() = strings.getString(R.string.finanzas_plan_month_source)
    override fun categoryHabitual(name: String): String = strings.getString(R.string.finanzas_plan_category_habitual, name)
    override fun categoryTier(name: String): String = strings.getString(R.string.finanzas_plan_category_tier, name)
    override fun cutHabitual(name: String): String = strings.getString(R.string.finanzas_plan_cut_habitual, name)
    override fun cutCap(name: String): String = strings.getString(R.string.finanzas_plan_cut_cap, name)
    override fun cutFreed(name: String): String = strings.getString(R.string.finanzas_plan_cut_freed, name)
    override fun cutTier(name: String): String = strings.getString(R.string.finanzas_plan_cut_tier, name)
    override fun cutSource(name: String): String = strings.getString(R.string.finanzas_plan_cut_source, name)
}
