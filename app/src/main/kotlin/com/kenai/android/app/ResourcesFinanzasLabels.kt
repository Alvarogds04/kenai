package com.kenai.android.app

import android.content.res.Resources
import com.kenai.android.R
import com.kenai.android.core.FinanzasLabels
import com.kenai.android.core.FinanzasPage

/**
 * KN-38 T5/C3a: C1's list-page vocabulary ([FinanzasLabels]) backed by the generated catalogue — the page names, the column
 * labels, the state sentences and KN-37's own result sentences, one `R.string` per member. Nothing is decided and nothing is
 * composed here: a sentence written in this file would be a second source of truth for the app's voice (L6). It is a lookup by id
 * and the one slot a sentence carries: the two-function constructor is what lets a JVM test EXERCISE it — which branch of the
 * `when` a page takes, and which argument it fills — while `from(...)` is the only line that touches a [Resources]. Every member
 * maps to exactly one row of `FinanzasLabelsTableTest.kt`'s table, re-read and checked by `FinanzasLabelsBindingTest`.
 */
class ResourcesFinanzasLabels(
    private val text: (Int) -> String,
    private val textWithArgument: (Int, Any) -> String,
) : FinanzasLabels {
    /** The name of the page, one sentence per page of [FinanzasPage]. */
    override fun pageTitle(page: FinanzasPage): String = when (page) {
        FinanzasPage.MOVIMIENTOS -> text(R.string.finanzas_page_movimientos)
        FinanzasPage.MESES -> text(R.string.finanzas_page_meses)
        FinanzasPage.CATEGORIAS -> text(R.string.finanzas_page_categorias)
        FinanzasPage.PLAN -> text(R.string.finanzas_page_plan)
        FinanzasPage.DASHBOARD -> text(R.string.finanzas_page_dashboard)
    }
    /**
     * The page and the month it is about, in one sentence (S11). The catalogue has a month sentence for the three pages that
     * ARE about a month only, so the other two answer their plain title instead of a key this file would have to invent.
     */
    override fun pageTitleWithMonth(page: FinanzasPage, month: String): String = when (page) {
        FinanzasPage.MOVIMIENTOS -> textWithArgument(R.string.finanzas_page_movimientos_month, month)
        FinanzasPage.PLAN -> textWithArgument(R.string.finanzas_page_plan_month, month)
        FinanzasPage.DASHBOARD -> textWithArgument(R.string.finanzas_page_dashboard_month, month)
        FinanzasPage.MESES, FinanzasPage.CATEGORIAS -> pageTitle(page)
    }
    override val columnDate: String get() = text(R.string.finanzas_column_date)
    override val columnConcept: String get() = text(R.string.finanzas_column_concept)
    override val columnAmount: String get() = text(R.string.finanzas_column_amount)
    override val columnSign: String get() = text(R.string.finanzas_column_sign)
    override val columnStatus: String get() = text(R.string.finanzas_column_status)
    override val columnCategory: String get() = text(R.string.finanzas_column_category)
    override val columnAccount: String get() = text(R.string.finanzas_column_account)
    override val columnAccountName: String get() = text(R.string.finanzas_column_account_name)
    override val columnBank: String get() = text(R.string.finanzas_column_bank)
    override val columnBalance: String get() = text(R.string.finanzas_column_balance)
    override val columnMonth: String get() = text(R.string.finanzas_column_month)
    override val columnCount: String get() = text(R.string.finanzas_column_count)
    override val columnIncome: String get() = text(R.string.finanzas_column_income)
    override val columnExpense: String get() = text(R.string.finanzas_column_expense)
    override val columnNet: String get() = text(R.string.finanzas_column_net)
    override val columnPending: String get() = text(R.string.finanzas_column_pending)
    override val monthsCountMeaning: String get() = text(R.string.finanzas_month_count_meaning)
    override val columnKind: String get() = text(R.string.finanzas_column_kind)
    override val loading: String get() = text(R.string.finanzas_state_loading)
    override val noKey: String get() = text(R.string.finanzas_state_no_key)
    override val keyUnreadable: String get() = text(R.string.finanzas_state_key_unreadable)
    override val badMonth: String get() = text(R.string.finanzas_state_bad_month)
    override val inconsistent: String get() = text(R.string.finanzas_state_inconsistent)
    override val refused: String get() = text(R.string.finanzas_result_refused)
    override val busyLater: String get() = text(R.string.finanzas_result_busy_later)
    override val accessDenied: String get() = text(R.string.finanzas_result_access)
    override val tokenRejected: String get() = text(R.string.finanzas_result_token)
    override val offline: String get() = text(R.string.finanzas_result_offline)
    override val notUnderstood: String get() = text(R.string.finanzas_result_unreadable)
    override fun moreThanShown(shown: Long): String = textWithArgument(R.string.finanzas_state_more_shown, shown)
    override fun busy(seconds: Long): String = textWithArgument(R.string.finanzas_result_busy, seconds)

    companion object {
        /**
         * The one line of this file that touches a [Resources] — C3b calls `ResourcesFinanzasLabels.from(strings)` and
         * gets the adapter — and the only part a JVM test never runs: `%1$s` and `%1$d` are formatted by the
         * platform through the same vararg, and that happens on a phone.
         */
        fun from(strings: Resources): ResourcesFinanzasLabels =
            ResourcesFinanzasLabels({ id -> strings.getString(id) }, { id, argument -> strings.getString(id, argument) })
    }
}
