package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasDashboardLabels
import com.kenai.android.core.FinanzasLabels
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasPlanLabels
import com.kenai.android.core.FinanzasWords
import java.io.File
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 T5/C3's source of truth: the MEMBER → KEY table of the four label interfaces — every member that returns user-visible
 * text, and the catalogue key that backs it. C3's Android adapter copies this table, one `R.string` per row, so the table is
 * checked here before a screen can draw anything:
 *
 * - every member the interface really declares has a row (reflection, not a hand-written list: a member added without a key
 *   FAILS this test instead of shipping an empty label);
 * - every row names a member the interface really has, so a renamed member cannot leave a stale key behind;
 * - every key exists in BOTH catalogues, is not blank, and has at most one placeholder (the one `%1$s` or `%1$d` the member
 *   fills in) — the rule `scripts/gen-strings.mjs` enforces for the resources, read here for the table itself.
 *
 * Two members carry one sentence per page and therefore one key per page ([FinanzasLabels.pageTitle],
 * [FinanzasLabels.pageTitleWithMonth]); every other member has exactly one. A page added to [FinanzasPage] without its two
 * sentences fails the count check below as well.
 */
class FinanzasLabelsTableTest {
    /** One member and the keys that back it; [member] is the Kotlin name, as the interface reads. */
    private data class Row(val member: String, val keys: List<String>)

    private fun row(member: String, key: String): Row = Row(member, listOf(key))

    private fun catalogue(path: String): Map<String, String> {
        val strings = JSONObject(File(path).readText()).getJSONObject("strings")
        return strings.keys().asSequence().associateWith { strings.getString(it) }
    }

    private val catalogues: Map<String, Map<String, String>> = mapOf(
        "app-strings.json" to catalogue("../i18n/app-strings.json"),
        "app-strings.es.json" to catalogue("../i18n/app-strings.es.json"),
    )

    /** C1's interface: the state sentences, the columns and the two page titles (one sentence per page). */
    private val labels: List<Row> = listOf(
        Row("pageTitle", listOf("finanzas_page_movimientos", "finanzas_page_meses", "finanzas_page_categorias", "finanzas_page_plan", "finanzas_page_dashboard")),
        Row("pageTitleWithMonth", listOf("finanzas_page_movimientos_month", "finanzas_page_plan_month", "finanzas_page_dashboard_month")),
        row("columnDate", "finanzas_column_date"),
        row("columnConcept", "finanzas_column_concept"),
        row("columnAmount", "finanzas_column_amount"),
        row("columnSign", "finanzas_column_sign"),
        row("columnStatus", "finanzas_column_status"),
        row("columnCategory", "finanzas_column_category"),
        row("columnAccount", "finanzas_column_account"),
        // F10: the account its movement belongs to, and its bank, each under its own label.
        row("columnAccountName", "finanzas_column_account_name"),
        row("columnBank", "finanzas_column_bank"),
        row("columnBalance", "finanzas_column_balance"),
        row("columnMonth", "finanzas_column_month"),
        row("columnCount", "finanzas_column_count"),
        row("columnIncome", "finanzas_column_income"),
        row("columnExpense", "finanzas_column_expense"),
        row("columnNet", "finanzas_column_net"),
        row("columnPending", "finanzas_column_pending"),
        // F9: the one sentence under the months list that says what `count` counts.
        row("monthsCountMeaning", "finanzas_month_count_meaning"),
        row("columnKind", "finanzas_column_kind"),
        row("loading", "finanzas_state_loading"),
        row("noKey", "finanzas_state_no_key"),
        row("keyUnreadable", "finanzas_state_key_unreadable"),
        row("badMonth", "finanzas_state_bad_month"),
        row("inconsistent", "finanzas_state_inconsistent"),
        row("refused", "finanzas_result_refused"),
        row("busyLater", "finanzas_result_busy_later"),
        row("accessDenied", "finanzas_result_access"),
        row("tokenRejected", "finanzas_result_token"),
        row("offline", "finanzas_result_offline"),
        row("notUnderstood", "finanzas_result_unreadable"),
        row("moreThanShown", "finanzas_state_more_shown"),
        row("busy", "finanzas_result_busy"),
    )

    /** C2's interface: the plan page. `finanzas_plan_shortfall` is an OUTCOME word, and «falta» stays on the positive figure. */
    private val planLabels: List<Row> = listOf(
        row("columnFigure", "finanzas_plan_column_figure"),
        row("columnAmount", "finanzas_plan_column_amount"),
        row("tierNone", "finanzas_plan_tier_none"),
        row("noDataYet", "finanzas_plan_no_data_yet"),
        row("serverNotice", "finanzas_plan_server_notice"),
        row("goalMeta", "finanzas_plan_goal_meta"),
        row("goalSaving", "finanzas_plan_goal_saving"),
        row("goalReserved", "finanzas_plan_goal_reserved"),
        row("goalTotal", "finanzas_plan_goal_total"),
        row("incomeTotal", "finanzas_plan_income_total"),
        row("incomeSavings", "finanzas_plan_income_savings"),
        // F11: `hasFixedIncome: false` is a fact the answer carries, so the page says it in its own two words.
        row("incomeFixed", "finanzas_plan_income_fixed"),
        row("noFixedIncome", "finanzas_plan_no_fixed_income"),
        row("fixedTotal", "finanzas_plan_fixed_total"),
        row("fixedDuplicates", "finanzas_plan_fixed_duplicates"),
        row("essentialTotal", "finanzas_plan_essential_total"),
        row("flexibleTotal", "finanzas_plan_flexible_total"),
        row("prescindibleTotal", "finanzas_plan_prescindible_total"),
        row("nonEssentialTotal", "finanzas_plan_non_essential_total"),
        row("unclassifiedTotal", "finanzas_plan_unclassified_total"),
        row("excludedTotal", "finanzas_plan_excluded_total"),
        row("excludedCategories", "finanzas_plan_excluded_categories"),
        row("oneOffTotal", "finanzas_plan_one_off_total"),
        row("debtDueTotal", "finanzas_plan_debt_due_total"),
        row("priorityDebtsTotal", "finanzas_plan_priority_debts_total"),
        row("debtsEndDate", "finanzas_plan_debts_end_date"),
        row("debtsMonthlyToClear", "finanzas_plan_debts_monthly_to_clear"),
        row("habitualNonEssential", "finanzas_plan_habitual_non_essential"),
        row("room", "finanzas_plan_room"),
        row("shortfall", "finanzas_plan_shortfall"),
        row("shortfallNoFreeSpending", "finanzas_plan_shortfall_no_free"),
        row("freeBeforeSpending", "finanzas_plan_free_before_spending"),
        row("noCutOutcome", "finanzas_plan_no_cut_outcome"),
        row("withCutsOutcome", "finanzas_plan_with_cuts_outcome"),
        row("distanceToGoal", "finanzas_plan_distance_to_goal"),
        row("cutsNeeded", "finanzas_plan_cuts_needed"),
        row("cutsFreed", "finanzas_plan_cuts_freed"),
        row("cutsGap", "finanzas_plan_cuts_gap"),
        row("optimisticSaving", "finanzas_plan_optimistic_saving"),
        row("possibleSaving", "finanzas_plan_possible_saving"),
        row("paceDays", "finanzas_plan_pace_days"),
        row("roomPerDay", "finanzas_plan_room_per_day"),
        row("habitualPerDay", "finanzas_plan_habitual_per_day"),
        row("latestDataMonth", "finanzas_plan_latest_data_month"),
        row("monthsWithoutData", "finanzas_plan_months_without_data"),
        row("confirmedShare", "finanzas_plan_confirmed_share"),
        row("monthSource", "finanzas_plan_month_source"),
        row("categoryHabitual", "finanzas_plan_category_habitual"),
        row("categoryTier", "finanzas_plan_category_tier"),
        row("cutHabitual", "finanzas_plan_cut_habitual"),
        row("cutCap", "finanzas_plan_cut_cap"),
        row("cutFreed", "finanzas_plan_cut_freed"),
        row("cutTier", "finanzas_plan_cut_tier"),
        row("cutSource", "finanzas_plan_cut_source"),
    )

    /**
     * C2b's interface: the dashboard page. Nine members the plan page already ships reuse the plan's own keys, because the
     * figure is the same figure on both pages and one field gets one sentence (rule 4).
     */
    private val dashboardLabels: List<Row> = listOf(
        row("columnFigure", "finanzas_plan_column_figure"),
        row("columnAmount", "finanzas_plan_column_amount"),
        row("monthSource", "finanzas_plan_month_source"),
        row("planHeading", "finanzas_dashboard_plan_now"),
        row("planMonthDiffers", "finanzas_dashboard_plan_month_differs"),
        // F6: the goal window's two states, the only place the answer says `now` is outside it.
        row("planWindow", "finanzas_dashboard_plan_window"),
        row("planWindowEnded", "finanzas_dashboard_plan_window_ended"),
        row("planWindowNotStarted", "finanzas_dashboard_plan_window_not_started"),
        row("noDataYet", "finanzas_plan_no_data_yet"),
        row("partial", "finanzas_dashboard_partial"),
        row("serverNotice", "finanzas_plan_server_notice"),
        row("noData", "finanzas_dashboard_no_data"),
        row("monthNoData", "finanzas_dashboard_month_no_data"),
        row("headlineAvailable", "finanzas_dashboard_headline_available"),
        // F5: the headline's own breakdown, the two figures its KDoc ties to the one above.
        row("headlineMarginAfterVariable", "finanzas_dashboard_headline_margin_after_variable"),
        row("headlineVariableEstimate", "finanzas_dashboard_headline_variable_estimate"),
        row("headlineStartingLiquid", "finanzas_dashboard_headline_starting_liquid"),
        row("headlineCommitted", "finanzas_dashboard_headline_committed"),
        row("headlineVerdict", "finanzas_dashboard_headline_verdict"),
        row("planState", "finanzas_dashboard_plan_state"),
        row("planNoGoal", "finanzas_dashboard_plan_no_goal"),
        row("planGoal", "finanzas_plan_goal_meta"),
        row("planReserved", "finanzas_plan_goal_reserved"),
        row("planRoom", "finanzas_plan_room"),
        row("planGap", "finanzas_plan_cuts_gap"),
        row("planFreeBeforeSpending", "finanzas_plan_free_before_spending"),
        row("planNoCutOutcome", "finanzas_plan_no_cut_outcome"),
        row("planWithCutsOutcome", "finanzas_plan_with_cuts_outcome"),
        row("planDistanceToGoal", "finanzas_plan_distance_to_goal"),
        row("progressWithoutCapSpent", "finanzas_dashboard_progress_without_cap"),
        row("progressCap", "finanzas_dashboard_progress_cap"),
        row("progressSpent", "finanzas_dashboard_progress_spent"),
        row("progressOver", "finanzas_dashboard_progress_over"),
        row("progressStatus", "finanzas_dashboard_progress_status"),
        row("seriesState", "finanzas_dashboard_series_state"),
        row("seriesIncome", "finanzas_dashboard_series_income"),
        row("seriesExpense", "finanzas_dashboard_series_expense"),
        row("seriesActualExpense", "finanzas_dashboard_series_actual_expense"),
        row("seriesEstimate", "finanzas_dashboard_series_estimate"),
        row("cashflowIncome", "finanzas_dashboard_cashflow_income"),
        row("cashflowExpense", "finanzas_dashboard_cashflow_expense"),
        row("cashflowNet", "finanzas_dashboard_cashflow_net"),
        row("categoriesTotal", "finanzas_dashboard_categories_total"),
        row("categoryAmount", "finanzas_dashboard_category_amount"),
        row("categoryShare", "finanzas_dashboard_category_share"),
        row("categoryMedian", "finanzas_dashboard_category_median"),
        row("categoryNoHistory", "finanzas_dashboard_category_no_history"),
        row("debtsTotalOutstanding", "finanzas_dashboard_debts_total"),
        row("debtsMonthlyInstallments", "finanzas_dashboard_debts_installments"),
        row("debtsUnknownCount", "finanzas_dashboard_debts_unknown_count"),
        row("debtOutstanding", "finanzas_dashboard_debt_outstanding"),
        row("debtInstallment", "finanzas_dashboard_debt_installment"),
        row("debtNoInstallment", "finanzas_dashboard_debt_no_installment"),
        row("cardDeclaredDebt", "finanzas_dashboard_card_declared_debt"),
        row("cardLimit", "finanzas_dashboard_card_limit"),
        row("cardLimitUnknown", "finanzas_dashboard_card_limit_unknown"),
        row("cardStatementBalance", "finanzas_dashboard_card_statement_balance"),
        row("cardEvidenceDifference", "finanzas_dashboard_card_difference"),
        row("positionTengo", "finanzas_dashboard_position_tengo"),
        row("positionDebo", "finanzas_dashboard_position_debo"),
        row("positionNeto", "finanzas_dashboard_position_neto"),
        row("positionNetoIncomplete", "finanzas_dashboard_position_neto_incomplete"),
        row("positionPorPercibir", "finanzas_dashboard_position_por_percibir"),
        row("positionTengoUnknown", "finanzas_dashboard_position_tengo_unknown"),
        row("positionDeboUnknown", "finanzas_dashboard_position_debo_unknown"),
        row("positionPorPercibirUnknown", "finanzas_dashboard_position_por_percibir_unknown"),
        row("dataPendingMovements", "finanzas_dashboard_data_pending"),
        row("dataAccountsWithoutBalance", "finanzas_dashboard_data_accounts_without_balance"),
        row("dataUnverifiedDebts", "finanzas_dashboard_data_unverified_debts"),
        row("dataPartialMonths", "finanzas_dashboard_data_partial_months"),
        row("dataIncompleteMonths", "finanzas_dashboard_data_incomplete_months"),
        row("dataCardsWithoutDeclaredDebt", "finanzas_dashboard_data_cards_without_debt"),
    )

    /** T4's vocabulary: the words a figure, an enum value and an empty page are drawn with. */
    private val words: List<Row> = listOf(
        row("unknown", "finanzas_figure_unknown"),
        row("expense", "finanzas_sign_expense"),
        row("income", "finanzas_sign_income"),
        row("transfer", "finanzas_sign_transfer"),
        row("investment", "finanzas_kind_investment"),
        row("statusConfirmed", "finanzas_status_confirmed"),
        row("statusSuggested", "finanzas_status_suggested"),
        row("statusUncategorised", "finanzas_status_uncategorised"),
        row("tierEssential", "finanzas_tier_essential"),
        row("tierFlexible", "finanzas_tier_flexible"),
        row("tierPrescindible", "finanzas_tier_prescindible"),
        row("capProposed", "finanzas_cap_proposed"),
        row("capChosen", "finanzas_cap_chosen"),
        row("verdictPositive", "finanzas_verdict_positive"),
        row("verdictNegative", "finanzas_verdict_negative"),
        row("progressWithin", "finanzas_progress_within"),
        row("progressPace", "finanzas_progress_pace"),
        row("progressOver", "finanzas_progress_over"),
        row("monthExplicit", "finanzas_month_explicit"),
        row("monthMeta", "finanzas_month_meta"),
        row("monthDefault", "finanzas_month_default"),
        row("accountCuenta", "finanzas_account_cuenta"),
        // The vocabulary the samples' field table names for `movements[].accountKind` (README:184 of the samples folder):
        // four kinds, one word each, everything else still the unknown word.
        row("accountCredito", "finanzas_account_credito"),
        row("accountPrepago", "finanzas_account_prepago"),
        row("accountDebito", "finanzas_account_debito"),
        row("noMovements", "finanzas_empty_movements"),
        row("noMonths", "finanzas_empty_months"),
    )

    private val table: Map<Class<*>, List<Row>> = mapOf(
        FinanzasLabels::class.java to labels,
        FinanzasPlanLabels::class.java to planLabels,
        FinanzasDashboardLabels::class.java to dashboardLabels,
        FinanzasWords::class.java to words,
    )

    /**
     * The Kotlin member a Java method of the interface is: `getColumnDate()` is the property `columnDate`, and a function
     * keeps its own name. Kotlin reflection is not on this classpath, so the compiled interface is read through Java's.
     */
    private fun member(method: Method): String {
        val name = method.name
        return if (method.parameterCount == 0 && name.startsWith("get") && name.length > 3) {
            name.substring(3).replaceFirstChar { it.lowercase() }
        } else {
            name
        }
    }

    /** Every member the interface declares, as Java sees it, with nothing the compiler added on its own. */
    private fun declared(type: Class<*>): Set<String> = type.declaredMethods
        .filter { !it.isSynthetic && !it.isBridge && !Modifier.isStatic(it.modifiers) }
        .map(::member)
        .toSet()

    /** The placeholders of one string, as `gen-strings.mjs` counts them: `%1$s`, `%1$d` and a literal `%%`. */
    private fun placeholders(text: String): Int = Regex("""%(\d+\$)?[a-zA-Z%]""").findAll(text).count()

    @Test fun everyMemberOfEveryInterfaceHasATableRowAndNoRowOutlivesItsMember() {
        for ((type, rows) in table) {
            val declared = declared(type)
            val listed = rows.map { it.member }.toSet()
            // A NEW member with no row fails here, which is the point of reading the interface instead of trusting the table.
            assertEquals("$type: a member without a row (${declared - listed}) or a row without a member (${listed - declared})", declared, listed)
            assertEquals("$type: a member is listed twice", rows.size, listed.size)
        }
        // The two page titles are the only members with one sentence per page: every page of the enum for the title, and the
        // three pages that ARE about a month for the month's variant (meses and categorias have none).
        val pages = FinanzasPage.entries.map { it.name.lowercase() }.toSet()
        fun keysOf(member: String): Set<String> = labels.single { it.member == member }.keys.toSet()
        assertEquals(pages, keysOf("pageTitle").map { it.removePrefix("finanzas_page_") }.toSet())
        assertEquals(
            setOf("movimientos", "plan", "dashboard"),
            keysOf("pageTitleWithMonth").map { it.removePrefix("finanzas_page_").removeSuffix("_month") }.toSet(),
        )
    }

    @Test fun everyKeyOfTheTableIsInBothCataloguesWithAtMostOnePlaceholder() {
        for ((type, rows) in table) {
            for (entry in rows) {
                assertTrue("$type.${entry.member}: no key at all", entry.keys.isNotEmpty())
                for (key in entry.keys) {
                    assertTrue("$type.${entry.member}: «$key» is not a finanzas key", key.startsWith("finanzas_"))
                    for ((name, strings) in catalogues) {
                        val text = strings[key]
                        assertTrue("$type.${entry.member} -> $key is missing from $name", text != null)
                        assertTrue("$type.${entry.member} -> $key is blank in $name", text!!.isNotBlank())
                        // One slot at most: the member fills one value in, and a sentence with two would need a second.
                        assertTrue("$type.${entry.member} -> $key has more than one placeholder: $text", placeholders(text) <= 1)
                    }
                }
            }
        }
        // The table covers the two catalogues' own vocabulary for these pages: every `finanzas_` key the table names is real.
        assertTrue("the table is not empty", table.values.sumOf { it.size } >= 170)
    }
}
