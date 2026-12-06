package com.kenai.android.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * `monthSource` as `/plan` spells it — Spanish, `explicito | meta | defecto` (S11) — and as `/dashboard` spells it in
 * English, `explicit | default`. The two are TWO vocabularies of one name, so they are two types: this one can never be given
 * the dashboard's word by mistake. A value this build does not know is KEPT as [Unknown], never defaulted to a known case
 * (S5): a page can say «desconocido» about the very word the server sent.
 */
sealed interface FinanzasPlanMonthSource {
    data object Explicito : FinanzasPlanMonthSource
    data object Meta : FinanzasPlanMonthSource
    data object Defecto : FinanzasPlanMonthSource
    data class Unknown(val raw: String) : FinanzasPlanMonthSource

    companion object {
        fun of(raw: String): FinanzasPlanMonthSource = when (raw) {
            "explicito" -> Explicito
            "meta" -> Meta
            "defecto" -> Defecto
            else -> Unknown(raw)
        }
    }
}

/**
 * A spending tier, as `tier` spells it: `esencial | flexible | prescindible`. `null` is a value of its own —
 * `unclassified.tier` is always `null` — and means «no tier», never the first case. An unknown word stays [Unknown].
 */
sealed interface FinanzasTier {
    data object Esencial : FinanzasTier
    data object Flexible : FinanzasTier
    data object Prescindible : FinanzasTier
    data class Unknown(val raw: String) : FinanzasTier

    companion object {
        fun of(raw: String): FinanzasTier = when (raw) {
            "esencial" -> Esencial
            "flexible" -> Flexible
            "prescindible" -> Prescindible
            else -> Unknown(raw)
        }
    }
}

/**
 * Where a cut's cap came from: `propuesto` (the plan's own proposal) and `elegido` (a cap the owner chose) are the whole
 * closed set the answer documents. Any other word — a capitalised or accented spelling included — is kept as [Unknown],
 * never defaulted to a known case.
 */
sealed interface FinanzasCapSource {
    data object Propuesto : FinanzasCapSource
    data object Elegido : FinanzasCapSource
    data class Unknown(val raw: String) : FinanzasCapSource

    companion object {
        fun of(raw: String): FinanzasCapSource = when (raw) {
            "propuesto" -> Propuesto
            "elegido" -> Elegido
            else -> Unknown(raw)
        }
    }
}

/**
 * One line of the plan's money blocks — `income.lines`, `income.savingLines`, `fixed.lines`, `oneOffs.*.lines`,
 * `priorityDebts.lines`, `priorityDebts.priorityDebtLine` and `cuts.fixedBySize` all answer this one shape. [amountCents] is
 * the answer's integer, sign included and never recomputed; [label] and [detail] are the server's own Spanish prose, kept as
 * DATA and never drawn as an instruction (L6): `detail` may spell a `finanzas …` command, and T5 owns every word a page says.
 *
 * [detail] is `string | null` as finanzas DECLARED it (`PlanLine.detail`, README «Types a client must decode (`/plan`)»): a
 * `null` (or an absent key) is a line that exists and simply carries no sentence — never a reason to refuse the whole plan,
 * and never the text `null`. A value of another type is still no answer at all, and [FinanzasPlan] refuses it whole.
 */
data class FinanzasPlanLine(val source: String, val label: String, val amountCents: Long, val detail: String?)

/** A block of lines with its own total, kept apart from them as the answer sends it (`oneOffs.debtDue`). */
data class FinanzasPlanAmounts(val lines: List<FinanzasPlanLine>, val totalCents: Long)

/**
 * `goal`, exactly as answered. [metaCents] is `null` when the owner has set no savings goal yet — «no goal», never `0 €` —
 * and every other figure is the server's.
 */
data class FinanzasPlanGoal(
    val metaCents: Long?,
    val months: Long,
    val startMonth: String,
    val savingCents: Long,
    val extraSavingCents: Long,
    val reservedCents: Long,
    val metaTotalCents: Long,
    val metaIncludesSavings: Boolean,
)

/** `income`: the fixed-income lines, the savings lines, and the server's own totals. */
data class FinanzasPlanIncome(
    val lines: List<FinanzasPlanLine>,
    val totalCents: Long,
    val savingLines: List<FinanzasPlanLine>,
    val savingCents: Long,
    val hasFixedIncome: Boolean,
)

/**
 * `fixed`: its lines, its total and `duplicates`. No SAMPLE carries an element of `duplicates` (`[]` in both); the real body
 * fills it with `{ kept, dropped, reason }` objects, so only [duplicateGroups] — how many the server found — is kept: an
 * invented row would be worse than a count.
 */
data class FinanzasPlanFixed(val lines: List<FinanzasPlanLine>, val totalCents: Long, val duplicateGroups: Int)

/** One observed month of a category line: `{ month, cents }`. */
data class FinanzasPlanMonthAmount(val month: String, val cents: Long)

/** One category of a tier block. [tier] is `null` for `unclassified`, exactly as the answer says it. */
data class FinanzasPlanCategoryLine(
    val category: String,
    val tier: FinanzasTier?,
    val habitualCents: Long,
    val months: List<FinanzasPlanMonthAmount>,
)

/** One block of `{ tier, categories, totalCents }`: `essential`, `nonEssential.flexible`, `.prescindible` and `unclassified`. */
data class FinanzasPlanTierBlock(val tier: FinanzasTier?, val categories: List<FinanzasPlanCategoryLine>, val totalCents: Long)

/** `nonEssential`: its two blocks and the total that summarises them — the total is never re-derived from the blocks. */
data class FinanzasPlanNonEssential(
    val flexible: FinanzasPlanTierBlock,
    val prescindible: FinanzasPlanTierBlock,
    val totalCents: Long,
)

/**
 * `excluded`: the categories the plan leaves out of the habitual spending, their total and the server's [note]. The note is a
 * full Spanish sentence of finanzas that tells the owner to run `finanzas plan incluir <categoría>`: it is decoded as DATA
 * and must never be drawn as is (L6 — «frases de la app, nunca un comando de finanzas»).
 */
data class FinanzasPlanExcluded(val categories: List<String>, val totalCents: Long, val note: String)

/** `oneOffs`: one-off lines and the debts due this month, each with its own total. */
data class FinanzasPlanOneOffs(val lines: List<FinanzasPlanLine>, val totalCents: Long, val debtDue: FinanzasPlanAmounts)

/** `result`: the eight figures the plan reaches. They may be negative and are never re-derived from the blocks above. */
data class FinanzasPlanResult(
    val roomCents: Long,
    val habitualNonEssentialCents: Long,
    val shortfallCents: Long,
    val shortfallWithNoFreeSpendingCents: Long,
    val freeBeforeSpendingCents: Long,
    val noCutOutcomeCents: Long,
    val withCutsOutcomeCents: Long,
    val distanceToGoalCents: Long?,
)

/** One step of the debt ladder. */
data class FinanzasPlanLadderStep(val monthlyCents: Long, val savingAfterCents: Long)

/**
 * `priorityDebts`: the lines, the ladder, and the three keys that are `null` when there is no firm end date
 * (`endDate`, `monthlyToClearByEndDateCents`, `priorityDebtLine`) — `null` there means «never declared», never `0`.
 */
data class FinanzasPlanPriorityDebts(
    val lines: List<FinanzasPlanLine>,
    val totalCents: Long,
    val ladder: List<FinanzasPlanLadderStep>,
    val endDate: String?,
    val monthlyToClearByEndDateCents: Long?,
    val priorityDebtLine: FinanzasPlanLine?,
)

/** One category's proposed cap. */
data class FinanzasPlanCutLine(
    val category: String,
    val tier: FinanzasTier?,
    val habitualCents: Long,
    val capCents: Long,
    val capSource: FinanzasCapSource,
    val freedCents: Long,
)

/** `cuts`: the caps the plan would apply, the saving they would free, and the fixed lines by size. */
data class FinanzasPlanCuts(
    val neededCents: Long,
    val freedPrescindibleCents: Long,
    val freedFlexibleCents: Long,
    val freedCents: Long,
    val remainingShortfallCents: Long,
    val remainingNonEssentialCents: Long,
    val lines: List<FinanzasPlanCutLine>,
    val gapCents: Long,
    val optimisticSavingCents: Long,
    val unclassifiedMedianCents: Long,
    val possibleSavingCents: Long,
    val fixedBySize: List<FinanzasPlanLine>,
)

/** `pace`: the days of the month and the two per-day figures. [roomPerDayCents] is `null` when the room is negative. */
data class FinanzasPlanPace(val days: Long, val roomPerDayCents: Long?, val habitualPerDayCents: Long)

/**
 * One projected row: `projection.months[]` and `projection.totals` answer the same figures, so they share one type and one
 * decoder — and that is exactly why the level matters: the totals are the SUM of the months and reading one for the other
 * would show a real figure of the wrong scope. [month] is the row's own month: REQUIRED on every row of `months[]` and
 * `null` only on `totals`, which carries no month at all.
 */
data class FinanzasPlanProjectionRow(
    val month: String?,
    val incomeCents: Long,
    val fixedCents: Long,
    val essentialVariableCents: Long,
    val oneOffCents: Long,
    val metaCents: Long,
    val reservedCents: Long,
    val roomCents: Long,
    val habitualNonEssentialCents: Long,
    val shortfallCents: Long,
    val remainingNonEssentialCents: Long,
    val debtDueCents: Long,
    val gapCents: Long,
    val optimisticSavingCents: Long,
    val unclassifiedMedianCents: Long,
    val possibleSavingCents: Long,
    val freeBeforeSpendingCents: Long,
    val noCutOutcomeCents: Long,
    val withCutsOutcomeCents: Long,
    val distanceToGoalCents: Long?,
)

/** `projection`: the rows and their own totals, apart as the answer sends them. */
data class FinanzasPlanProjection(val months: List<FinanzasPlanProjectionRow>, val totals: FinanzasPlanProjectionRow)

/**
 * One open question of the plan. [label] and [detail] are the server's Spanish prose, kept as DATA and never drawn as an
 * instruction (L6); `amountCents` is `null` when the question carries no figure.
 */
data class FinanzasPlanOpenQuestion(
    val kind: String,
    val label: String,
    val amountCents: Long?,
    val detail: String?,
    val counted: Boolean,
)

/**
 * `answers`: the owner's three answers to the plan's own questions, kept as the SCALAR the server sent and as its own text.
 * They are not figures: the real body of 6 Dec answers `metaIncludesSavings` with the JSON boolean `true`, `payrollCycle`
 * with `"quincenal"` and `extraIncome` with `"no"` (README.md:354 only says each one is `null` until the owner answers it).
 * `null` is the ONLY absence — an answered `false` stays `"false"` and an answered empty text stays `""` — so a question the
 * owner has not answered is still never a `0` (S2).
 */
data class FinanzasPlanAnswers(val metaIncludesSavings: String?, val payrollCycle: String?, val extraIncome: String?)

/** How much of the habitual spending the server had to guess. */
data class FinanzasPlanCategoryConfidence(
    val totalCents: Long,
    val confirmedCents: Long,
    val suggestedCents: Long,
    val confirmedShareBps: Long,
    val unclassifiedCents: Long,
)

/**
 * `unknowns`: what the server could not know, including [monthsWithoutData] — the ONLY place a month inside the goal window
 * that has no rows is visible (a month without data is answered with zeros, Q1). The four arrays keep only how many entries
 * they have, like `fixed.duplicates`: no sample shows one of their elements and the real body's `fixedGroupsNotCounted` holds
 * strings, so counting is the honest reading while their per-element shape is not part of this model.
 */
data class FinanzasPlanUnknowns(
    val metaSet: Boolean,
    val fixedIncomeFlagged: Boolean,
    val baseMonthsRequested: Long,
    val baseMonthsUsed: Long,
    val monthsWithoutData: List<String>,
    val fixedGroupsNotCounted: Int,
    val partialBaseMonths: Int,
    val coverageGaps: Int,
    val categoryConfidence: FinanzasPlanCategoryConfidence,
)

/**
 * `/plan`'s answer, the whole nested tree (S4). Nothing is recomputed, formatted, stored or retried here: every figure is the
 * server's own, every `null` is «unknown», and the prose ([FinanzasPlanExcluded.note], [FinanzasPlanOpenQuestion.label] and
 * `.detail`, `warnings`, `assumptions`) is data for T5 to put into the app's own words, never a text drawn as it arrives.
 *
 * [month] is the month finanzas chose and [monthSource] says why (L5: the call carries no `mes`, so the month is the
 * server's and the page writes it visibly).
 */
data class FinanzasPlan(
    val month: String,
    val monthSource: FinanzasPlanMonthSource,
    val baseMonths: List<String>,
    val latestDataMonth: String?,
    val goal: FinanzasPlanGoal,
    val income: FinanzasPlanIncome,
    val fixed: FinanzasPlanFixed,
    val essential: FinanzasPlanTierBlock,
    val nonEssential: FinanzasPlanNonEssential,
    val unclassified: FinanzasPlanTierBlock,
    val excluded: FinanzasPlanExcluded,
    val oneOffs: FinanzasPlanOneOffs,
    val result: FinanzasPlanResult,
    val priorityDebts: FinanzasPlanPriorityDebts,
    val cuts: FinanzasPlanCuts,
    val pace: FinanzasPlanPace,
    val projection: FinanzasPlanProjection,
    val warnings: List<String>,
    val openQuestions: List<FinanzasPlanOpenQuestion>,
    val answers: FinanzasPlanAnswers,
    val assumptions: List<String>,
    val unknowns: FinanzasPlanUnknowns,
)

/**
 * The decoder of `/plan` (KN-38 T2b). Every figure is the answer's own: an integer arrives as a `Long` and a `null` stays
 * `null`; a key this build does not know is ignored (the additive rule, S5); an array keeps the order of the bytes.
 *
 * A required value that is absent, JSON `null` or not the type the tree spells makes the whole answer `null`, which the
 * client reports as [FinanzasReadResult.NotUnderstood] — never a figure this app invented and never a zero. A field whose
 * value may be `null` is read with the same tri-state rule as T2a's rows ([optionalFits]): absent and JSON `null` both mean
 * «the answer says nothing», the tree's type is the value, and a present value of any other type is refused rather than read
 * as `null` (R3-001).
 *
 * The three `answers` are the one place the widening is to ANY scalar: the owner's answers are a boolean, a word or a number,
 * never a documented type, so each one is kept as its own text (`null` alone is the absence) while an object or an array is
 * still refused as the whole-plan `NotUnderstood` it always was.
 */
object FinanzasPlanDecode {
    fun plan(data: JSONObject): FinanzasPlan? {
        if (!data.optionalFits("latestDataMonth", ::isText)) return null
        val goal = data.optJSONObject("goal")?.let(::goal) ?: return null
        val income = data.optJSONObject("income")?.let(::income) ?: return null
        val fixed = data.optJSONObject("fixed")?.let(::fixed) ?: return null
        val essential = data.optJSONObject("essential")?.let { tierBlock(it, nullableTier = false) } ?: return null
        val nonEssential = data.optJSONObject("nonEssential")?.let(::nonEssential) ?: return null
        val unclassified = data.optJSONObject("unclassified")?.let { tierBlock(it, nullableTier = true) } ?: return null
        val excluded = data.optJSONObject("excluded")?.let(::excluded) ?: return null
        val oneOffs = data.optJSONObject("oneOffs")?.let(::oneOffs) ?: return null
        val result = data.optJSONObject("result")?.let(::result) ?: return null
        val priorityDebts = data.optJSONObject("priorityDebts")?.let(::priorityDebts) ?: return null
        val cuts = data.optJSONObject("cuts")?.let(::cuts) ?: return null
        val pace = data.optJSONObject("pace")?.let(::pace) ?: return null
        val projection = data.optJSONObject("projection")?.let(::projection) ?: return null
        val answers = data.optJSONObject("answers")?.let(::answers) ?: return null
        val unknowns = data.optJSONObject("unknowns")?.let(::unknowns) ?: return null
        return FinanzasPlan(
                month = data.text("month") ?: return null,
                monthSource = FinanzasPlanMonthSource.of(data.text("monthSource") ?: return null),
                baseMonths = data.texts("baseMonths") ?: return null,
                latestDataMonth = data.text("latestDataMonth"),
                goal = goal,
                income = income,
                fixed = fixed,
                essential = essential,
                nonEssential = nonEssential,
                unclassified = unclassified,
                excluded = excluded,
                oneOffs = oneOffs,
                result = result,
                priorityDebts = priorityDebts,
                cuts = cuts,
                pace = pace,
                projection = projection,
                warnings = data.texts("warnings") ?: return null,
                openQuestions = data.rows("openQuestions", ::openQuestion) ?: return null,
                answers = answers,
                assumptions = data.texts("assumptions") ?: return null,
                unknowns = unknowns,
        )
    }

    private fun goal(node: JSONObject): FinanzasPlanGoal? {
        if (!node.optionalFits("metaCents", ::isInteger)) return null
        return FinanzasPlanGoal(
                metaCents = node.integer("metaCents"),
                months = node.integer("months") ?: return null,
                startMonth = node.text("startMonth") ?: return null,
                savingCents = node.integer("savingCents") ?: return null,
                extraSavingCents = node.integer("extraSavingCents") ?: return null,
                reservedCents = node.integer("reservedCents") ?: return null,
                metaTotalCents = node.integer("metaTotalCents") ?: return null,
                metaIncludesSavings = node.flag("metaIncludesSavings") ?: return null,
        )
    }

    /**
     * One line of any money block. [FinanzasPlanLine.detail] is `string | null` by declaration, so this reads it with the
     * same tri-state rule as every other nullable key (`optionalFits`, R3-001): absent and JSON `null` both mean «this line
     * carries no sentence», and a present value of any other type refuses the whole plan instead of being read as `null`.
     */
    private fun line(node: JSONObject): FinanzasPlanLine? {
        if (!node.optionalFits("detail", ::isText)) return null
        return FinanzasPlanLine(
            source = node.text("source") ?: return null,
            label = node.text("label") ?: return null,
            amountCents = node.integer("amountCents") ?: return null,
            detail = node.text("detail"),
        )
    }

    private fun amounts(node: JSONObject): FinanzasPlanAmounts? {
        return FinanzasPlanAmounts(
            lines = node.rows("lines", ::line) ?: return null,
            totalCents = node.integer("totalCents") ?: return null,
        )
    }

    private fun income(node: JSONObject): FinanzasPlanIncome? {
        return FinanzasPlanIncome(
            lines = node.rows("lines", ::line) ?: return null,
            totalCents = node.integer("totalCents") ?: return null,
            savingLines = node.rows("savingLines", ::line) ?: return null,
            savingCents = node.integer("savingCents") ?: return null,
            hasFixedIncome = node.flag("hasFixedIncome") ?: return null,
        )
    }

    private fun fixed(node: JSONObject): FinanzasPlanFixed? {
        return FinanzasPlanFixed(
            lines = node.rows("lines", ::line) ?: return null,
            totalCents = node.integer("totalCents") ?: return null,
            duplicateGroups = node.entries("duplicates") ?: return null,
        )
    }

    private fun monthAmount(node: JSONObject): FinanzasPlanMonthAmount? {
        return FinanzasPlanMonthAmount(
            month = node.text("month") ?: return null,
            cents = node.integer("cents") ?: return null,
        )
    }

    /**
     * One category of a block. D2: the answer's `tier` is a string on the NAMED blocks and on their categories, and the
     * document's null table makes `unclassified` alone nullable — so the same shape is read two ways, and on a named block an
     * absent, `null` or non-string tier refuses the whole plan instead of leaving the category without the tier it has.
     */
    private fun categoryLine(node: JSONObject, nullableTier: Boolean): FinanzasPlanCategoryLine? {
        val tier = if (nullableTier) {
            if (!node.optionalFits("tier", ::isText)) return null
            node.text("tier")?.let(FinanzasTier::of)
        } else node.text("tier")?.let(FinanzasTier::of) ?: return null
        return FinanzasPlanCategoryLine(
                category = node.text("category") ?: return null,
                tier = tier,
                habitualCents = node.integer("habitualCents") ?: return null,
                months = node.rows("months", ::monthAmount) ?: return null,
        )
    }

    /** One `{ tier, categories, totalCents }` block, with [categoryLine]'s two readings of `tier`. */
    private fun tierBlock(node: JSONObject, nullableTier: Boolean): FinanzasPlanTierBlock? {
        val tier = if (nullableTier) {
            if (!node.optionalFits("tier", ::isText)) return null
            node.text("tier")?.let(FinanzasTier::of)
        } else node.text("tier")?.let(FinanzasTier::of) ?: return null
        return FinanzasPlanTierBlock(
                tier = tier,
                categories = node.rows("categories") { categoryLine(it, nullableTier) } ?: return null,
                totalCents = node.integer("totalCents") ?: return null,
        )
    }

    private fun nonEssential(node: JSONObject): FinanzasPlanNonEssential? {
        return FinanzasPlanNonEssential(
            flexible = node.optJSONObject("flexible")?.let { tierBlock(it, nullableTier = false) } ?: return null,
            prescindible = node.optJSONObject("prescindible")?.let { tierBlock(it, nullableTier = false) } ?: return null,
            totalCents = node.integer("totalCents") ?: return null,
        )
    }

    private fun excluded(node: JSONObject): FinanzasPlanExcluded? {
        return FinanzasPlanExcluded(
            categories = node.texts("categories") ?: return null,
            totalCents = node.integer("totalCents") ?: return null,
            note = node.text("note") ?: return null,
        )
    }

    private fun oneOffs(node: JSONObject): FinanzasPlanOneOffs? {
        return FinanzasPlanOneOffs(
            lines = node.rows("lines", ::line) ?: return null,
            totalCents = node.integer("totalCents") ?: return null,
            debtDue = node.optJSONObject("debtDue")?.let(::amounts) ?: return null,
        )
    }

    private fun result(node: JSONObject): FinanzasPlanResult? {
        if (!node.optionalFits("distanceToGoalCents", ::isInteger)) return null
        return FinanzasPlanResult(
                roomCents = node.integer("roomCents") ?: return null,
                habitualNonEssentialCents = node.integer("habitualNonEssentialCents") ?: return null,
                shortfallCents = node.integer("shortfallCents") ?: return null,
                shortfallWithNoFreeSpendingCents = node.integer("shortfallWithNoFreeSpendingCents") ?: return null,
                freeBeforeSpendingCents = node.integer("freeBeforeSpendingCents") ?: return null,
                noCutOutcomeCents = node.integer("noCutOutcomeCents") ?: return null,
                withCutsOutcomeCents = node.integer("withCutsOutcomeCents") ?: return null,
                distanceToGoalCents = node.integer("distanceToGoalCents"),
        )
    }

    private fun ladderStep(node: JSONObject): FinanzasPlanLadderStep? {
        return FinanzasPlanLadderStep(
            monthlyCents = node.integer("monthlyCents") ?: return null,
            savingAfterCents = node.integer("savingAfterCents") ?: return null,
        )
    }

    private fun priorityDebts(node: JSONObject): FinanzasPlanPriorityDebts? {
        if (!node.optionalFits("endDate", ::isText)) return null
        if (!node.optionalFits("monthlyToClearByEndDateCents", ::isInteger)) return null
        if (!node.optionalFits("priorityDebtLine", ::isObject)) return null
        // R1-001/R3-001: `priorityDebtLine` is the tree's only OPTIONAL NESTED OBJECT, so its three cases stay apart — absent
        // or JSON `null` is `null`, a present object is its decoded line, and a present object the line decoder cannot read
        // refuses the WHOLE plan. `optJSONObject(key)?.let(::line)` alone collapses the third case into the first and drops a
        // real debt line silently, leaving the block's own `totalCents` beside a «no line» that the answer never said.
        val priorityDebtLine = node.optJSONObject("priorityDebtLine")?.let { line(it) ?: return null }
        return FinanzasPlanPriorityDebts(
                lines = node.rows("lines", ::line) ?: return null,
                totalCents = node.integer("totalCents") ?: return null,
                ladder = node.rows("ladder", ::ladderStep) ?: return null,
                endDate = node.text("endDate"),
                monthlyToClearByEndDateCents = node.integer("monthlyToClearByEndDateCents"),
                priorityDebtLine = priorityDebtLine,
        )
    }

    private fun cutLine(node: JSONObject): FinanzasPlanCutLine? {
        return FinanzasPlanCutLine(
                category = node.text("category") ?: return null,
                // D2: a cut line's tier is a string like the named blocks'; `unclassified` is not a cut.
                tier = node.text("tier")?.let(FinanzasTier::of) ?: return null,
                habitualCents = node.integer("habitualCents") ?: return null,
                capCents = node.integer("capCents") ?: return null,
                capSource = FinanzasCapSource.of(node.text("capSource") ?: return null),
                freedCents = node.integer("freedCents") ?: return null,
        )
    }

    private fun cuts(node: JSONObject): FinanzasPlanCuts? {
        return FinanzasPlanCuts(
            neededCents = node.integer("neededCents") ?: return null,
            freedPrescindibleCents = node.integer("freedPrescindibleCents") ?: return null,
            freedFlexibleCents = node.integer("freedFlexibleCents") ?: return null,
            freedCents = node.integer("freedCents") ?: return null,
            remainingShortfallCents = node.integer("remainingShortfallCents") ?: return null,
            remainingNonEssentialCents = node.integer("remainingNonEssentialCents") ?: return null,
            lines = node.rows("lines", ::cutLine) ?: return null,
            gapCents = node.integer("gapCents") ?: return null,
            optimisticSavingCents = node.integer("optimisticSavingCents") ?: return null,
            unclassifiedMedianCents = node.integer("unclassifiedMedianCents") ?: return null,
            possibleSavingCents = node.integer("possibleSavingCents") ?: return null,
            fixedBySize = node.rows("fixedBySize", ::line) ?: return null,
        )
    }

    private fun pace(node: JSONObject): FinanzasPlanPace? {
        if (!node.optionalFits("roomPerDayCents", ::isInteger)) return null
        return FinanzasPlanPace(
                days = node.integer("days") ?: return null,
                roomPerDayCents = node.integer("roomPerDayCents"),
                habitualPerDayCents = node.integer("habitualPerDayCents") ?: return null,
        )
    }

    private fun projection(node: JSONObject): FinanzasPlanProjection? {
        return FinanzasPlanProjection(
            months = node.rows("months", ::monthRow) ?: return null,
            totals = node.optJSONObject("totals")?.let { projectionRow(it, month = null) } ?: return null,
        )
    }

    /**
     * D1: a row of `projection.months[]` REQUIRES its month — the answer never sends a month row without one, so an absent,
     * `null` or non-string month is no answer at all rather than a row dated «desconocido» under a row that has a date. The
     * shared row decoder still serves `totals`, which carries no month: there the level has no month and never checks one.
     */
    private fun monthRow(node: JSONObject): FinanzasPlanProjectionRow? {
        val month = node.text("month") ?: return null
        return projectionRow(node, month)
    }

    private fun projectionRow(node: JSONObject, month: String?): FinanzasPlanProjectionRow? {
        if (!node.optionalFits("distanceToGoalCents", ::isInteger)) return null
        return FinanzasPlanProjectionRow(
                month = month,
                incomeCents = node.integer("incomeCents") ?: return null,
                fixedCents = node.integer("fixedCents") ?: return null,
                essentialVariableCents = node.integer("essentialVariableCents") ?: return null,
                oneOffCents = node.integer("oneOffCents") ?: return null,
                metaCents = node.integer("metaCents") ?: return null,
                reservedCents = node.integer("reservedCents") ?: return null,
                roomCents = node.integer("roomCents") ?: return null,
                habitualNonEssentialCents = node.integer("habitualNonEssentialCents") ?: return null,
                shortfallCents = node.integer("shortfallCents") ?: return null,
                remainingNonEssentialCents = node.integer("remainingNonEssentialCents") ?: return null,
                debtDueCents = node.integer("debtDueCents") ?: return null,
                gapCents = node.integer("gapCents") ?: return null,
                optimisticSavingCents = node.integer("optimisticSavingCents") ?: return null,
                unclassifiedMedianCents = node.integer("unclassifiedMedianCents") ?: return null,
                possibleSavingCents = node.integer("possibleSavingCents") ?: return null,
                freeBeforeSpendingCents = node.integer("freeBeforeSpendingCents") ?: return null,
                noCutOutcomeCents = node.integer("noCutOutcomeCents") ?: return null,
                withCutsOutcomeCents = node.integer("withCutsOutcomeCents") ?: return null,
                distanceToGoalCents = node.integer("distanceToGoalCents"),
        )
    }

    private fun openQuestion(node: JSONObject): FinanzasPlanOpenQuestion? {
        if (!node.optionalFits("amountCents", ::isInteger)) return null
        if (!node.optionalFits("detail", ::isText)) return null
        return FinanzasPlanOpenQuestion(
                kind = node.text("kind") ?: return null,
                label = node.text("label") ?: return null,
                amountCents = node.integer("amountCents"),
                detail = node.text("detail"),
                counted = node.flag("counted") ?: return null,
        )
    }

    /**
     * D3: the three answers may be any JSON SCALAR — a boolean, a string or a number — or `null`/absent. «Nullable» in the
     * contract means the owner has not answered; it never meant «a number», which is what the samples' all-`null` triple
     * made invisible until the real server answered `true`, `"quincenal"` and `"no"`. An object or an array is no answer at
     * all, so the whole plan stays `NotUnderstood` instead of the value being dropped into `null` (S2: absence is `null`,
     * and only absence is).
     */
    private fun answers(node: JSONObject): FinanzasPlanAnswers? {
        if (!node.optionalFits("metaIncludesSavings", ::isScalar)) return null
        if (!node.optionalFits("payrollCycle", ::isScalar)) return null
        if (!node.optionalFits("extraIncome", ::isScalar)) return null
        return FinanzasPlanAnswers(
                metaIncludesSavings = node.scalarText("metaIncludesSavings"),
                payrollCycle = node.scalarText("payrollCycle"),
                extraIncome = node.scalarText("extraIncome"),
        )
    }

    /** A JSON scalar and nothing else: `optionalFits`'s accept rule for the three answers. */
    private fun isScalar(value: Any): Boolean = value is Boolean || value is String || value is Number

    /**
     * The scalar at [key] as its own text, or `null` when the key says nothing. [answers] has already refused a present
     * object or array, so only two cases arrive here: absent/JSON `null` → `null`, and a boolean, a string or a number →
     * the word the bytes carry (`false` → `"false"`, `""` → `""`, `12.5` → `"12.5"`). Nothing is re-typed, truncated or
     * turned into a figure.
     */
    private fun JSONObject.scalarText(key: String): String? = when (val value = if (isNull(key)) null else opt(key)) {
        is String -> value
        is Boolean, is Number -> value.toString()
        else -> null
    }

    private fun categoryConfidence(node: JSONObject): FinanzasPlanCategoryConfidence? {
        return FinanzasPlanCategoryConfidence(
            totalCents = node.integer("totalCents") ?: return null,
            confirmedCents = node.integer("confirmedCents") ?: return null,
            suggestedCents = node.integer("suggestedCents") ?: return null,
            confirmedShareBps = node.integer("confirmedShareBps") ?: return null,
            unclassifiedCents = node.integer("unclassifiedCents") ?: return null,
        )
    }

    private fun unknowns(node: JSONObject): FinanzasPlanUnknowns? {
        return FinanzasPlanUnknowns(
            metaSet = node.flag("metaSet") ?: return null,
            fixedIncomeFlagged = node.flag("fixedIncomeFlagged") ?: return null,
            baseMonthsRequested = node.integer("baseMonthsRequested") ?: return null,
            baseMonthsUsed = node.integer("baseMonthsUsed") ?: return null,
            monthsWithoutData = node.texts("monthsWithoutData") ?: return null,
            fixedGroupsNotCounted = node.entries("fixedGroupsNotCounted") ?: return null,
            partialBaseMonths = node.entries("partialBaseMonths") ?: return null,
            coverageGaps = node.entries("coverageGaps") ?: return null,
            categoryConfidence = node.optJSONObject("categoryConfidence")?.let(::categoryConfidence) ?: return null,
        )
    }

    /** The rows of [key], in the order the bytes carry them, or `null` when the key is missing or a row is not an object this decoder reads. */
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

    /** How many entries an array has, for the arrays no sample ever shows an element of. */
    private fun JSONObject.entries(key: String): Int? = optJSONArray(key)?.length()
}
