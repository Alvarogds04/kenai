package com.kenai.android.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * `monthSource` as `/dashboard` spells it — English, `explicit | default` (S11) — and NOT the plan's Spanish
 * `explicito | meta | defecto`: the two are TWO vocabularies of one key, so they are two types and the dashboard's
 * `explicit` can never be read as the plan's `explicito`. A value this build does not know is KEPT as [Unknown], never
 * defaulted to a known case (S5) and never mapped from a case or accent variant.
 */
sealed interface FinanzasDashboardMonthSource {
    data object Explicit : FinanzasDashboardMonthSource
    data object Default : FinanzasDashboardMonthSource
    data class Unknown(val raw: String) : FinanzasDashboardMonthSource

    companion object {
        fun of(raw: String): FinanzasDashboardMonthSource = when (raw) {
            "explicit" -> Explicit
            "default" -> Default
            else -> Unknown(raw)
        }
    }
}

/** `headline.verdict` as the bytes spell it: `positive | negative`. Any other word — capitalised included — is [Unknown]. */
sealed interface FinanzasVerdict {
    data object Positive : FinanzasVerdict
    data object Negative : FinanzasVerdict
    data class Unknown(val raw: String) : FinanzasVerdict

    companion object {
        fun of(raw: String): FinanzasVerdict = when (raw) {
            "positive" -> Positive
            "negative" -> Negative
            else -> Unknown(raw)
        }
    }
}

/**
 * `plan.progress.lines[].status`: `dentro | ritmo | pasado`. It reuses a movement's key name and means something else — how
 * a capped category is doing against its cap, not what happened to a row — so it is a DIFFERENT type and is never read as
 * [FinanzasRowStatus] (Contract facts). An unknown word stays [Unknown].
 */
sealed interface FinanzasProgressStatus {
    data object Dentro : FinanzasProgressStatus
    data object Ritmo : FinanzasProgressStatus
    data object Pasado : FinanzasProgressStatus
    data class Unknown(val raw: String) : FinanzasProgressStatus

    companion object {
        fun of(raw: String): FinanzasProgressStatus = when (raw) {
            "dentro" -> Dentro
            "ritmo" -> Ritmo
            "pasado" -> Pasado
            else -> Unknown(raw)
        }
    }
}

/**
 * One point of `series`: the income, the expense and the estimate of one month with its own two flags. [noDataYet] is the
 * «sin datos todavía» of THAT month and it lives here, inside the point, never at the top of the answer (S2-der).
 */
data class FinanzasDashboardPoint(
    val month: String,
    val incomeCents: Long,
    val expenseCents: Long,
    val actualExpenseCents: Long,
    val estimateCents: Long,
    val partial: Boolean,
    val noDataYet: Boolean,
)

/** One row of `cashflow`: [netCents] is the answer's own income − expense, negative allowed, never re-derived here. */
data class FinanzasDashboardCashflow(val month: String, val incomeCents: Long, val expenseCents: Long, val netCents: Long)

/**
 * `headline`: the asked month and why ([monthSource]), the six figures the answer reaches and its own [verdict]. A figure
 * is a magnitude or a signed quantity exactly as answered — nothing is re-signed, rounded or derived (S4, S10).
 */
data class FinanzasDashboardHeadline(
    val month: String,
    val monthSource: FinanzasDashboardMonthSource,
    val availableToSpendCents: Long,
    val marginAfterVariableCents: Long,
    val variableEstimateCents: Long,
    val startingLiquidCents: Long,
    val countedIncomeCents: Long,
    val committedCents: Long,
    val verdict: FinanzasVerdict,
)

/**
 * One row of `categories.lines`: [amountCents] is a **positive magnitude** and [medianCents] is `null` when the category has
 * no history in the base months — «sin historial», never `0` (S2, S10).
 */
data class FinanzasDashboardCategoryLine(
    val category: String,
    val amountCents: Long,
    val shareBasisPoints: Long,
    val medianCents: Long?,
    val monthsObserved: Long,
)

/** `categories`: the asked month, its own base months, the lines in the answer's order and the answer's own totals. */
data class FinanzasDashboardCategories(
    val month: String,
    val baseMonths: List<String>,
    val lines: List<FinanzasDashboardCategoryLine>,
    val otherCount: Long,
    val distinctCategories: Long,
    val totalCents: Long,
)

/**
 * One row of `debts.items`. [outstandingCents] is `null` when the owner never declared it («desconocido», never `0`) and
 * [installmentCents] when the debt has no installment. [periodicity] is nullable too and **no sample declares one** (all five
 * are `null`): this build knows no word of that vocabulary, so the answer's own word is kept as it arrived, never mapped and
 * never defaulted — the same reading [FinanzasDashboardMonthSource.Unknown] gives to an unknown word.
 */
data class FinanzasDashboardDebt(
    val creditor: String,
    val outstandingCents: Long?,
    val installmentCents: Long?,
    val periodicity: String?,
    val verified: Boolean,
)

/** `debts`: the items and the answer's own three totals, which are never re-summed from the columns. */
data class FinanzasDashboardDebts(
    val items: List<FinanzasDashboardDebt>,
    val totalOutstandingCents: Long,
    val monthlyInstallmentsCents: Long,
    val unknownCount: Long,
)

/**
 * One row of `cards`. Every figure but the account's name may be `null` — an unknown debt, no statement balance, nothing to
 * compare — and [limitCents] is **always `null`**: the schema stores no credit limit, so the page must say «límite
 * desconocido» and never `0 €`. [note] is the server's own Spanish prose, kept as DATA and never drawn as it arrives (L6).
 */
data class FinanzasDashboardCard(
    val accountName: String,
    val bank: String,
    val declaredDebtCents: Long?,
    val limitCents: Long?,
    val statementBalanceCents: Long?,
    val evidenceDifferenceCents: Long?,
    val note: String?,
)

/** `position`: what the owner has, what he owes, the answer's own net and what is still to come. */
data class FinanzasDashboardPosition(
    val tengoCents: Long,
    val tengoUnknownCount: Long,
    val deboCents: Long,
    val deboUnknownCount: Long,
    val netoCents: Long,
    val porPercibirCents: Long,
    val porPercibirUnknownCount: Long,
    val netoIncomplete: Boolean,
)

/** `dataQuality`: the counts and the lists the answer uses to say what is missing, in the answer's order. */
data class FinanzasDashboardDataQuality(
    val pendingMovements: Long,
    val accountsWithoutBalance: List<String>,
    val unverifiedDebts: List<String>,
    val partialMonths: List<String>,
    val incompleteMonths: List<String>,
    val cardsWithoutDeclaredDebt: Long,
)

/**
 * One row of `plan.progress.lines[]`: a capped category against its cap. [tier] and [capSource] are the PLAN's own
 * vocabularies and [status] is the cap line's own; every figure is the answer's. The runtime-extra `habitualCents` and
 * `freedCents` the answer also spreads into this row are NOT read: the document records them as beyond the contract's
 * interface, ignored by the additive rule (S5).
 */
data class FinanzasDashboardProgressLine(
    val category: String,
    val tier: FinanzasTier,
    val capCents: Long,
    val capSource: FinanzasCapSource,
    val spentCents: Long,
    val paceCents: Long,
    val status: FinanzasProgressStatus,
    val overCents: Long,
)

/** `plan.progress.withoutCap`: what went to the categories without a cap, and the server's own [label] for them (L6: data). */
data class FinanzasDashboardWithoutCap(val spentCents: Long, val label: String)

/** `plan.progress`: the plan month's own day, its cap lines and its own «sin datos todavía» flag. */
data class FinanzasDashboardProgress(
    val month: String,
    val day: Long,
    val daysInMonth: Long,
    val started: Boolean,
    val lines: List<FinanzasDashboardProgressLine>,
    val withoutCap: FinanzasDashboardWithoutCap,
    val noDataYet: Boolean,
)

/**
 * One month of the plan's window. [distanceToGoalCents] is `null` without a goal — an unknown distance, never `0 €` — and
 * [noDataYet] says that month has no movements at all.
 */
data class FinanzasDashboardPlanMonth(
    val month: String,
    val metaCents: Long,
    val reservedCents: Long,
    val roomCents: Long,
    val gapCents: Long,
    val optimisticSavingCents: Long,
    val unclassifiedMedianCents: Long,
    val possibleSavingCents: Long,
    val freeBeforeSpendingCents: Long,
    val noCutOutcomeCents: Long,
    val withCutsOutcomeCents: Long,
    val distanceToGoalCents: Long?,
    val noDataYet: Boolean,
)

/**
 * The dashboard's inner `plan` block: the plan of the clock's month, which the answer carries in [month] and which is not
 * necessarily the month the page asked about (S11). [noDataYet] here is about
 * [month] — the plan month — and not about the page's month, which is [FinanzasDashboard.month]; the fact that the two differ
 * is [FinanzasDashboard.planMonthDiffersFromTheMonthAsked], a comparison of the two strings and nothing more.
 */
data class FinanzasDashboardPlan(
    val month: String,
    val beforeStart: Boolean,
    val afterEnd: Boolean,
    val hasGoal: Boolean,
    val goalCents: Long,
    val goalMonths: Long,
    val metaIncludesSavings: Boolean,
    val savingCents: Long,
    val positionInGoal: Long,
    val roomCents: Long,
    val gapCents: Long,
    val optimisticSavingCents: Long,
    val unclassifiedMedianCents: Long,
    val possibleSavingCents: Long,
    val reservedCents: Long,
    val freeBeforeSpendingCents: Long,
    val noCutOutcomeCents: Long,
    val withCutsOutcomeCents: Long,
    val distanceToGoalCents: Long?,
    val noDataYet: Boolean,
    val openQuestionsCount: Long,
    val months: List<FinanzasDashboardPlanMonth>,
    val progress: FinanzasDashboardProgress,
)

/**
 * `/dashboard`'s answer, the whole nested tree (S4). Nothing is recomputed, formatted, stored or retried here: every figure is
 * the server's own, every `null` is «unknown», and the prose ([FinanzasDashboardCard.note], [FinanzasDashboardWithoutCap.label])
 * is data for T5 to put into the app's own words (L6).
 *
 * [month] is the month the ANSWER carries, not necessarily the one the app asked for: it is the asked month when [monthSource]
 * is [FinanzasDashboardMonthSource.Explicit], and the month finanzas fell back to when it is [FinanzasDashboardMonthSource.Default]
 * (Q10, S11). [plan] ALWAYS follows the server's clock (`now`), whether or not its month equals [month]: a page labels it as the
 * plan of now in every case, and may add that its month differs when [planMonthDiffersFromTheMonthAsked] is true (S11).
 */
data class FinanzasDashboard(
    val plan: FinanzasDashboardPlan,
    val month: String,
    val monthSource: FinanzasDashboardMonthSource,
    val baseMonths: List<String>,
    val headline: FinanzasDashboardHeadline,
    val series: List<FinanzasDashboardPoint>,
    val categories: FinanzasDashboardCategories,
    val cashflow: List<FinanzasDashboardCashflow>,
    val debts: FinanzasDashboardDebts,
    val cards: List<FinanzasDashboardCard>,
    val position: FinanzasDashboardPosition,
    val dataQuality: FinanzasDashboardDataQuality,
) {
    /**
     * S11: `true` when the inner [plan]'s month is not [month], the month the ANSWER carries — and nothing else. It says
     * nothing about which clock the plan follows: [plan] ALWAYS follows the server's clock (`now`), whether or not its month
     * equals the asked one — `dashboard.json` asks `2026-03` and answers `plan.month: 2026-06` — so a page labels the block as
     * the plan of now in every case, and may add that its month differs when this is `true` (R3-001). The whole fact is this
     * comparison of two strings the answer carries: no figure is recomputed, no month is defaulted, nothing is stored.
     */
    val planMonthDiffersFromTheMonthAsked: Boolean get() = plan.month != month
}

/**
 * The decoder of `/dashboard` (KN-38 T2c). Every figure is the answer's own: an integer arrives as a `Long` and a `null` stays
 * `null`; a key this build does not know is ignored (the additive rule, S5); an array keeps the order of the bytes.
 *
 * A required value that is absent, JSON `null` or not the type the tree spells makes the whole answer `null`, which the client
 * reports as [FinanzasReadResult.NotUnderstood] — never a figure this app invented and never a zero. A field whose value may
 * be `null` is read with the same tri-state rule as T2a's rows ([optionalFits]): absent and JSON `null` both mean «the answer
 * says nothing», the tree's type is the value, and a present value of any other type is refused rather than read as `null`
 * (R3-001). Every nested object and every array element is decoded, so a present one that cannot be read refuses the whole
 * answer instead of becoming a missing block or a dropped row.
 */
object FinanzasDashboardDecode {
    fun dashboard(data: JSONObject): FinanzasDashboard? {
        val plan = data.optJSONObject("plan")?.let(::plan) ?: return null
        val headline = data.optJSONObject("headline")?.let(::headline) ?: return null
        val categories = data.optJSONObject("categories")?.let(::categories) ?: return null
        val debts = data.optJSONObject("debts")?.let(::debts) ?: return null
        val position = data.optJSONObject("position")?.let(::position) ?: return null
        val dataQuality = data.optJSONObject("dataQuality")?.let(::dataQuality) ?: return null
        return FinanzasDashboard(
            plan = plan,
            month = data.text("month") ?: return null,
            monthSource = FinanzasDashboardMonthSource.of(data.text("monthSource") ?: return null),
            baseMonths = data.texts("baseMonths") ?: return null,
            headline = headline,
            series = data.rows("series", ::point) ?: return null,
            categories = categories,
            cashflow = data.rows("cashflow", ::cashflow) ?: return null,
            debts = debts,
            cards = data.rows("cards", ::card) ?: return null,
            position = position,
            dataQuality = dataQuality,
        )
    }

    private fun plan(node: JSONObject): FinanzasDashboardPlan? {
        if (!node.optionalFits("distanceToGoalCents", ::isInteger)) return null
        return FinanzasDashboardPlan(
            month = node.text("month") ?: return null,
            beforeStart = node.flag("beforeStart") ?: return null,
            afterEnd = node.flag("afterEnd") ?: return null,
            hasGoal = node.flag("hasGoal") ?: return null,
            goalCents = node.integer("goalCents") ?: return null,
            goalMonths = node.integer("goalMonths") ?: return null,
            metaIncludesSavings = node.flag("metaIncludesSavings") ?: return null,
            savingCents = node.integer("savingCents") ?: return null,
            positionInGoal = node.integer("positionInGoal") ?: return null,
            roomCents = node.integer("roomCents") ?: return null,
            gapCents = node.integer("gapCents") ?: return null,
            optimisticSavingCents = node.integer("optimisticSavingCents") ?: return null,
            unclassifiedMedianCents = node.integer("unclassifiedMedianCents") ?: return null,
            possibleSavingCents = node.integer("possibleSavingCents") ?: return null,
            reservedCents = node.integer("reservedCents") ?: return null,
            freeBeforeSpendingCents = node.integer("freeBeforeSpendingCents") ?: return null,
            noCutOutcomeCents = node.integer("noCutOutcomeCents") ?: return null,
            withCutsOutcomeCents = node.integer("withCutsOutcomeCents") ?: return null,
            distanceToGoalCents = node.integer("distanceToGoalCents"),
            noDataYet = node.flag("noDataYet") ?: return null,
            openQuestionsCount = node.integer("openQuestionsCount") ?: return null,
            months = node.rows("months", ::planMonth) ?: return null,
            progress = node.optJSONObject("progress")?.let(::progress) ?: return null,
        )
    }

    private fun planMonth(node: JSONObject): FinanzasDashboardPlanMonth? {
        if (!node.optionalFits("distanceToGoalCents", ::isInteger)) return null
        return FinanzasDashboardPlanMonth(
            month = node.text("month") ?: return null,
            metaCents = node.integer("metaCents") ?: return null,
            reservedCents = node.integer("reservedCents") ?: return null,
            roomCents = node.integer("roomCents") ?: return null,
            gapCents = node.integer("gapCents") ?: return null,
            optimisticSavingCents = node.integer("optimisticSavingCents") ?: return null,
            unclassifiedMedianCents = node.integer("unclassifiedMedianCents") ?: return null,
            possibleSavingCents = node.integer("possibleSavingCents") ?: return null,
            freeBeforeSpendingCents = node.integer("freeBeforeSpendingCents") ?: return null,
            noCutOutcomeCents = node.integer("noCutOutcomeCents") ?: return null,
            withCutsOutcomeCents = node.integer("withCutsOutcomeCents") ?: return null,
            distanceToGoalCents = node.integer("distanceToGoalCents"),
            noDataYet = node.flag("noDataYet") ?: return null,
        )
    }

    private fun progress(node: JSONObject): FinanzasDashboardProgress? {
        return FinanzasDashboardProgress(
            month = node.text("month") ?: return null,
            day = node.integer("day") ?: return null,
            daysInMonth = node.integer("daysInMonth") ?: return null,
            started = node.flag("started") ?: return null,
            lines = node.rows("lines", ::progressLine) ?: return null,
            withoutCap = node.optJSONObject("withoutCap")?.let(::withoutCap) ?: return null,
            noDataYet = node.flag("noDataYet") ?: return null,
        )
    }

    private fun progressLine(node: JSONObject): FinanzasDashboardProgressLine? {
        return FinanzasDashboardProgressLine(
            category = node.text("category") ?: return null,
            tier = node.text("tier")?.let(FinanzasTier::of) ?: return null,
            capCents = node.integer("capCents") ?: return null,
            capSource = FinanzasCapSource.of(node.text("capSource") ?: return null),
            spentCents = node.integer("spentCents") ?: return null,
            paceCents = node.integer("paceCents") ?: return null,
            status = FinanzasProgressStatus.of(node.text("status") ?: return null),
            overCents = node.integer("overCents") ?: return null,
        )
    }

    private fun withoutCap(node: JSONObject): FinanzasDashboardWithoutCap? {
        return FinanzasDashboardWithoutCap(
            spentCents = node.integer("spentCents") ?: return null,
            label = node.text("label") ?: return null,
        )
    }

    private fun headline(node: JSONObject): FinanzasDashboardHeadline? {
        return FinanzasDashboardHeadline(
            month = node.text("month") ?: return null,
            monthSource = FinanzasDashboardMonthSource.of(node.text("monthSource") ?: return null),
            availableToSpendCents = node.integer("availableToSpendCents") ?: return null,
            marginAfterVariableCents = node.integer("marginAfterVariableCents") ?: return null,
            variableEstimateCents = node.integer("variableEstimateCents") ?: return null,
            startingLiquidCents = node.integer("startingLiquidCents") ?: return null,
            countedIncomeCents = node.integer("countedIncomeCents") ?: return null,
            committedCents = node.integer("committedCents") ?: return null,
            verdict = FinanzasVerdict.of(node.text("verdict") ?: return null),
        )
    }

    private fun point(node: JSONObject): FinanzasDashboardPoint? {
        return FinanzasDashboardPoint(
            month = node.text("month") ?: return null,
            incomeCents = node.integer("incomeCents") ?: return null,
            expenseCents = node.integer("expenseCents") ?: return null,
            actualExpenseCents = node.integer("actualExpenseCents") ?: return null,
            estimateCents = node.integer("estimateCents") ?: return null,
            partial = node.flag("partial") ?: return null,
            noDataYet = node.flag("noDataYet") ?: return null,
        )
    }

    private fun cashflow(node: JSONObject): FinanzasDashboardCashflow? {
        return FinanzasDashboardCashflow(
            month = node.text("month") ?: return null,
            incomeCents = node.integer("incomeCents") ?: return null,
            expenseCents = node.integer("expenseCents") ?: return null,
            netCents = node.integer("netCents") ?: return null,
        )
    }

    private fun categories(node: JSONObject): FinanzasDashboardCategories? {
        return FinanzasDashboardCategories(
            month = node.text("month") ?: return null,
            baseMonths = node.texts("baseMonths") ?: return null,
            lines = node.rows("lines", ::categoryLine) ?: return null,
            otherCount = node.integer("otherCount") ?: return null,
            distinctCategories = node.integer("distinctCategories") ?: return null,
            totalCents = node.integer("totalCents") ?: return null,
        )
    }

    private fun categoryLine(node: JSONObject): FinanzasDashboardCategoryLine? {
        if (!node.optionalFits("medianCents", ::isInteger)) return null
        return FinanzasDashboardCategoryLine(
            category = node.text("category") ?: return null,
            amountCents = node.integer("amountCents") ?: return null,
            shareBasisPoints = node.integer("shareBasisPoints") ?: return null,
            medianCents = node.integer("medianCents"),
            monthsObserved = node.integer("monthsObserved") ?: return null,
        )
    }

    private fun debts(node: JSONObject): FinanzasDashboardDebts? {
        return FinanzasDashboardDebts(
            items = node.rows("items", ::debt) ?: return null,
            totalOutstandingCents = node.integer("totalOutstandingCents") ?: return null,
            monthlyInstallmentsCents = node.integer("monthlyInstallmentsCents") ?: return null,
            unknownCount = node.integer("unknownCount") ?: return null,
        )
    }

    private fun debt(node: JSONObject): FinanzasDashboardDebt? {
        if (!node.optionalFits("outstandingCents", ::isInteger)) return null
        if (!node.optionalFits("installmentCents", ::isInteger)) return null
        if (!node.optionalFits("periodicity", ::isText)) return null
        return FinanzasDashboardDebt(
            creditor = node.text("creditor") ?: return null,
            outstandingCents = node.integer("outstandingCents"),
            installmentCents = node.integer("installmentCents"),
            periodicity = node.text("periodicity"),
            verified = node.flag("verified") ?: return null,
        )
    }

    private fun card(node: JSONObject): FinanzasDashboardCard? {
        if (!node.optionalFits("declaredDebtCents", ::isInteger)) return null
        if (!node.optionalFits("limitCents", ::isInteger)) return null
        if (!node.optionalFits("statementBalanceCents", ::isInteger)) return null
        if (!node.optionalFits("evidenceDifferenceCents", ::isInteger)) return null
        if (!node.optionalFits("note", ::isText)) return null
        return FinanzasDashboardCard(
            accountName = node.text("accountName") ?: return null,
            bank = node.text("bank") ?: return null,
            declaredDebtCents = node.integer("declaredDebtCents"),
            limitCents = node.integer("limitCents"),
            statementBalanceCents = node.integer("statementBalanceCents"),
            evidenceDifferenceCents = node.integer("evidenceDifferenceCents"),
            note = node.text("note"),
        )
    }

    private fun position(node: JSONObject): FinanzasDashboardPosition? {
        return FinanzasDashboardPosition(
            tengoCents = node.integer("tengoCents") ?: return null,
            tengoUnknownCount = node.integer("tengoUnknownCount") ?: return null,
            deboCents = node.integer("deboCents") ?: return null,
            deboUnknownCount = node.integer("deboUnknownCount") ?: return null,
            netoCents = node.integer("netoCents") ?: return null,
            porPercibirCents = node.integer("porPercibirCents") ?: return null,
            porPercibirUnknownCount = node.integer("porPercibirUnknownCount") ?: return null,
            netoIncomplete = node.flag("netoIncomplete") ?: return null,
        )
    }

    private fun dataQuality(node: JSONObject): FinanzasDashboardDataQuality? {
        return FinanzasDashboardDataQuality(
            pendingMovements = node.integer("pendingMovements") ?: return null,
            accountsWithoutBalance = node.texts("accountsWithoutBalance") ?: return null,
            unverifiedDebts = node.texts("unverifiedDebts") ?: return null,
            partialMonths = node.texts("partialMonths") ?: return null,
            incompleteMonths = node.texts("incompleteMonths") ?: return null,
            cardsWithoutDeclaredDebt = node.integer("cardsWithoutDeclaredDebt") ?: return null,
        )
    }

    /** The rows of [key], in the order the bytes carry them, or `null` when the key is missing or a row is not decodable. */
    private fun <T> JSONObject.rows(key: String, decode: (JSONObject) -> T?): List<T>? {
        val array = optJSONArray(key) ?: return null
        val list = ArrayList<T>(array.length())
        for (i in 0 until array.length()) list += decode(array.optJSONObject(i) ?: return null) ?: return null
        return list
    }

    /** A required array of strings: one non-string element is no answer at all, never an empty list. */
    private fun JSONObject.texts(key: String): List<String>? = optJSONArray(key)?.let(::strings)

    private fun strings(array: JSONArray): List<String>? {
        val list = ArrayList<String>(array.length())
        for (i in 0 until array.length()) list += array.opt(i) as? String ?: return null
        return list
    }
}
