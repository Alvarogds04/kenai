package com.kenai.android.app

import android.content.res.Resources
import com.kenai.android.R
import com.kenai.android.core.FinanzasWords

/**
 * KN-38 T5/C3a: T4's vocabulary ([FinanzasWords]) backed by the generated catalogue, one `R.string` per word and nothing else.
 * The words are the app's own — never a server sentence, never a `finanzas …` command (L6) — and they already existed before this
 * adapter, so this file adds no sentence and invents no key. It is a lookup by id and keeps nothing between calls, so it is the
 * same object on every thread; the `Resources` it is built from is reached only by `from(...)`, so a JVM test can hand it a fake
 * lookup and see WHICH word each member answers. Every member maps to exactly one row of `FinanzasLabelsTableTest.kt`'s table,
 * which `FinanzasLabelsBindingTest` re-reads and checks against this source and against the fake.
 */
class ResourcesFinanzasWords(private val text: (Int) -> String) : FinanzasWords {
    override val unknown: String get() = text(R.string.finanzas_figure_unknown)
    override val expense: String get() = text(R.string.finanzas_sign_expense)
    override val income: String get() = text(R.string.finanzas_sign_income)
    override val transfer: String get() = text(R.string.finanzas_sign_transfer)
    override val investment: String get() = text(R.string.finanzas_kind_investment)
    override val statusConfirmed: String get() = text(R.string.finanzas_status_confirmed)
    override val statusSuggested: String get() = text(R.string.finanzas_status_suggested)
    override val statusUncategorised: String get() = text(R.string.finanzas_status_uncategorised)
    override val tierEssential: String get() = text(R.string.finanzas_tier_essential)
    override val tierFlexible: String get() = text(R.string.finanzas_tier_flexible)
    override val tierPrescindible: String get() = text(R.string.finanzas_tier_prescindible)
    override val capProposed: String get() = text(R.string.finanzas_cap_proposed)
    override val capChosen: String get() = text(R.string.finanzas_cap_chosen)
    override val verdictPositive: String get() = text(R.string.finanzas_verdict_positive)
    override val verdictNegative: String get() = text(R.string.finanzas_verdict_negative)
    override val progressWithin: String get() = text(R.string.finanzas_progress_within)
    override val progressPace: String get() = text(R.string.finanzas_progress_pace)
    override val progressOver: String get() = text(R.string.finanzas_progress_over)
    override val monthExplicit: String get() = text(R.string.finanzas_month_explicit)
    override val monthMeta: String get() = text(R.string.finanzas_month_meta)
    override val monthDefault: String get() = text(R.string.finanzas_month_default)
    override val accountCuenta: String get() = text(R.string.finanzas_account_cuenta)
    override val accountCredito: String get() = text(R.string.finanzas_account_credito)
    override val accountPrepago: String get() = text(R.string.finanzas_account_prepago)
    override val accountDebito: String get() = text(R.string.finanzas_account_debito)
    override val noMovements: String get() = text(R.string.finanzas_empty_movements)
    override val noMonths: String get() = text(R.string.finanzas_empty_months)

    companion object {
        /**
         * The one line of this file that touches a [Resources] — so the C3b call site is `ResourcesFinanzasWords.from(strings)` —
         * and the only part a JVM test never runs: the platform is what answers an id, and a phone is where it is asked.
         */
        fun from(strings: Resources): ResourcesFinanzasWords = ResourcesFinanzasWords { id -> strings.getString(id) }
    }
}
