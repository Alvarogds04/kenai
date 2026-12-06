package com.kenai.android.app

import android.content.res.Resources
import com.kenai.android.R
import com.kenai.android.core.FinanzasDashboardLabels

/**
 * KN-38 T5/C3a: C2b's dashboard vocabulary ([FinanzasDashboardLabels]) backed by the generated catalogue, one `R.string` per
 * member. The nine labels it shares with the plan page read the plan's own keys, because the figure is the same figure on both
 * pages (rule 4) and one field keeps one sentence. Nothing is composed here: the `(name)`/`(month)` members are their key with the
 * owner's own data — a category, a creditor, a month — in its single slot, passed through untouched (L6). The two-function
 * constructor is what lets a JVM test EXERCISE it, while `from(...)` is the only line that touches a [Resources]. Every member
 * maps to exactly one row of `FinanzasLabelsTableTest.kt`'s table, re-read and checked by `FinanzasLabelsBindingTest`.
 */
class ResourcesFinanzasDashboardLabels(
    private val text: (Int) -> String,
    private val textWithArgument: (Int, Any) -> String,
) : FinanzasDashboardLabels {
    override val columnFigure: String get() = text(R.string.finanzas_plan_column_figure)
    override val columnAmount: String get() = text(R.string.finanzas_plan_column_amount)
    override val monthSource: String get() = text(R.string.finanzas_plan_month_source)
    override val planHeading: String get() = text(R.string.finanzas_dashboard_plan_now)
    override fun planMonthDiffers(planMonth: String): String = textWithArgument(R.string.finanzas_dashboard_plan_month_differs, planMonth)
    override val planWindow: String get() = text(R.string.finanzas_dashboard_plan_window)
    override val planWindowEnded: String get() = text(R.string.finanzas_dashboard_plan_window_ended)
    override val planWindowNotStarted: String get() = text(R.string.finanzas_dashboard_plan_window_not_started)
    override val noDataYet: String get() = text(R.string.finanzas_plan_no_data_yet)
    override val partial: String get() = text(R.string.finanzas_dashboard_partial)
    override val serverNotice: String get() = text(R.string.finanzas_plan_server_notice)
    override val noData: String get() = text(R.string.finanzas_dashboard_no_data)
    override val monthNoData: String get() = text(R.string.finanzas_dashboard_month_no_data)
    override val headlineAvailable: String get() = text(R.string.finanzas_dashboard_headline_available)
    override val headlineMarginAfterVariable: String get() = text(R.string.finanzas_dashboard_headline_margin_after_variable)
    override val headlineVariableEstimate: String get() = text(R.string.finanzas_dashboard_headline_variable_estimate)
    override val headlineStartingLiquid: String get() = text(R.string.finanzas_dashboard_headline_starting_liquid)
    override val headlineCommitted: String get() = text(R.string.finanzas_dashboard_headline_committed)
    override val headlineVerdict: String get() = text(R.string.finanzas_dashboard_headline_verdict)
    override val planState: String get() = text(R.string.finanzas_dashboard_plan_state)
    override val planNoGoal: String get() = text(R.string.finanzas_dashboard_plan_no_goal)
    override val planGoal: String get() = text(R.string.finanzas_plan_goal_meta)
    override val planReserved: String get() = text(R.string.finanzas_plan_goal_reserved)
    override val planRoom: String get() = text(R.string.finanzas_plan_room)
    override val planGap: String get() = text(R.string.finanzas_plan_cuts_gap)
    override val planFreeBeforeSpending: String get() = text(R.string.finanzas_plan_free_before_spending)
    override val planNoCutOutcome: String get() = text(R.string.finanzas_plan_no_cut_outcome)
    override val planWithCutsOutcome: String get() = text(R.string.finanzas_plan_with_cuts_outcome)
    override val planDistanceToGoal: String get() = text(R.string.finanzas_plan_distance_to_goal)
    override val progressWithoutCapSpent: String get() = text(R.string.finanzas_dashboard_progress_without_cap)
    override fun progressCap(name: String): String = textWithArgument(R.string.finanzas_dashboard_progress_cap, name)
    override fun progressSpent(name: String): String = textWithArgument(R.string.finanzas_dashboard_progress_spent, name)
    override fun progressOver(name: String): String = textWithArgument(R.string.finanzas_dashboard_progress_over, name)
    override fun progressStatus(name: String): String = textWithArgument(R.string.finanzas_dashboard_progress_status, name)
    override fun seriesState(month: String): String = textWithArgument(R.string.finanzas_dashboard_series_state, month)
    override fun seriesIncome(month: String): String = textWithArgument(R.string.finanzas_dashboard_series_income, month)
    override fun seriesExpense(month: String): String = textWithArgument(R.string.finanzas_dashboard_series_expense, month)
    override fun seriesActualExpense(month: String): String = textWithArgument(R.string.finanzas_dashboard_series_actual_expense, month)
    override fun seriesEstimate(month: String): String = textWithArgument(R.string.finanzas_dashboard_series_estimate, month)
    override fun cashflowIncome(month: String): String = textWithArgument(R.string.finanzas_dashboard_cashflow_income, month)
    override fun cashflowExpense(month: String): String = textWithArgument(R.string.finanzas_dashboard_cashflow_expense, month)
    override fun cashflowNet(month: String): String = textWithArgument(R.string.finanzas_dashboard_cashflow_net, month)
    override val categoriesTotal: String get() = text(R.string.finanzas_dashboard_categories_total)
    override fun categoryAmount(name: String): String = textWithArgument(R.string.finanzas_dashboard_category_amount, name)
    override fun categoryShare(name: String): String = textWithArgument(R.string.finanzas_dashboard_category_share, name)
    override fun categoryMedian(name: String): String = textWithArgument(R.string.finanzas_dashboard_category_median, name)
    override val categoryNoHistory: String get() = text(R.string.finanzas_dashboard_category_no_history)
    override val debtsTotalOutstanding: String get() = text(R.string.finanzas_dashboard_debts_total)
    override val debtsMonthlyInstallments: String get() = text(R.string.finanzas_dashboard_debts_installments)
    override val debtsUnknownCount: String get() = text(R.string.finanzas_dashboard_debts_unknown_count)
    override fun debtOutstanding(name: String): String = textWithArgument(R.string.finanzas_dashboard_debt_outstanding, name)
    override fun debtInstallment(name: String): String = textWithArgument(R.string.finanzas_dashboard_debt_installment, name)
    override val debtNoInstallment: String get() = text(R.string.finanzas_dashboard_debt_no_installment)
    override fun cardDeclaredDebt(name: String): String = textWithArgument(R.string.finanzas_dashboard_card_declared_debt, name)
    override fun cardLimit(name: String): String = textWithArgument(R.string.finanzas_dashboard_card_limit, name)
    override val cardLimitUnknown: String get() = text(R.string.finanzas_dashboard_card_limit_unknown)
    override fun cardStatementBalance(name: String): String = textWithArgument(R.string.finanzas_dashboard_card_statement_balance, name)
    override fun cardEvidenceDifference(name: String): String = textWithArgument(R.string.finanzas_dashboard_card_difference, name)
    override val positionTengo: String get() = text(R.string.finanzas_dashboard_position_tengo)
    override val positionDebo: String get() = text(R.string.finanzas_dashboard_position_debo)
    override val positionNeto: String get() = text(R.string.finanzas_dashboard_position_neto)
    override val positionNetoIncomplete: String get() = text(R.string.finanzas_dashboard_position_neto_incomplete)
    override val positionPorPercibir: String get() = text(R.string.finanzas_dashboard_position_por_percibir)
    override val positionTengoUnknown: String get() = text(R.string.finanzas_dashboard_position_tengo_unknown)
    override val positionDeboUnknown: String get() = text(R.string.finanzas_dashboard_position_debo_unknown)
    override val positionPorPercibirUnknown: String get() = text(R.string.finanzas_dashboard_position_por_percibir_unknown)
    override val dataPendingMovements: String get() = text(R.string.finanzas_dashboard_data_pending)
    override val dataAccountsWithoutBalance: String get() = text(R.string.finanzas_dashboard_data_accounts_without_balance)
    override val dataUnverifiedDebts: String get() = text(R.string.finanzas_dashboard_data_unverified_debts)
    override val dataPartialMonths: String get() = text(R.string.finanzas_dashboard_data_partial_months)
    override val dataIncompleteMonths: String get() = text(R.string.finanzas_dashboard_data_incomplete_months)
    override val dataCardsWithoutDeclaredDebt: String get() = text(R.string.finanzas_dashboard_data_cards_without_debt)

    companion object {
        /**
         * The one line of this file that touches a [Resources] — C3b calls `ResourcesFinanzasDashboardLabels.from(strings)` and
         * gets the adapter — and the only part a JVM test never runs: `%1$s` and `%1$d` are formatted by the
         * platform through the same vararg, and that happens on a phone.
         */
        fun from(strings: Resources): ResourcesFinanzasDashboardLabels =
            ResourcesFinanzasDashboardLabels({ id -> strings.getString(id) }, { id, argument -> strings.getString(id, argument) })
    }
}
