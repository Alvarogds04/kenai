package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasCapSource
import com.kenai.android.core.FinanzasPlan
import com.kenai.android.core.FinanzasPlanMonthSource
import com.kenai.android.core.FinanzasRead
import com.kenai.android.core.FinanzasReadRequest
import com.kenai.android.core.FinanzasReadResult
import com.kenai.android.core.FinanzasResponse
import com.kenai.android.core.FinanzasTier
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 T2b (the plan half), S4, S5, S9, S10, S11: `/api/v1/plan` decoded from the samples themselves — every figure as the
 * bytes carry it, every `int|null` still `null` and never a `0`, an unknown field ignored, an unknown `monthSource`/`tier`/
 * `capSource` kept as `Unknown(raw)`, and the server's own Spanish prose kept as DATA (L6 decides in T5 how it is shown, and
 * it is never drawn as it arrives).
 *
 * The plan page asks WITHOUT `mes` (L5): there is no month to validate here and no `400` to handle, so the call is a fixed
 * path with no query at all. Nothing is recomputed, formatted, stored or retried.
 *
 * Every expectation is a value READ FROM A FIXTURE. `plan.json` and `empty-db-plan.json` are the samples of 4 Dec copied
 * byte for byte; the frozen clock of the samples is asserted, never «today».
 */
class FinanzasPlanReadTest {
    private val credentials = readCredentials()
    private val base = readBase()

    private fun answer(body: String): FinanzasReadResult<FinanzasPlan> =
        FinanzasRead(FakeRead { FinanzasResponse(200, body) }).plan(base, credentials)

    private fun plan(body: String = Fixtures.text("plan.json")): FinanzasPlan {
        val result = answer(body)
        assertTrue("expected a loaded plan, got $result", result is FinanzasReadResult.Loaded)
        return (result as FinanzasReadResult.Loaded<FinanzasPlan>).data
    }

    /**
     * The paths whose value may be JSON `null` (the tree of `## Contract facts`: «all present, `null` under a stated case»).
     * They are the ONE exception to the required-key table below and they are read with the tri-state rule: absence and JSON
     * `null` both mean «the answer says nothing», a value of another type is refused. Every figure among them is asserted
     * `null` where a sample says so, so a decoder that defaulted one to `0` fails here.
     */
    private val nullable = setOf(
        "latestDataMonth",
        "goal.metaCents",
        "unclassified.tier",
        "unclassified.categories[].tier",
        "result.distanceToGoalCents",
        "priorityDebts.endDate",
        "priorityDebts.monthlyToClearByEndDateCents",
        "priorityDebts.priorityDebtLine",
        "pace.roomPerDayCents",
        "projection.months[].distanceToGoalCents",
        "projection.totals.distanceToGoalCents",
        "openQuestions[].amountCents",
        "openQuestions[].detail",
        "answers.metaIncludesSavings",
        "answers.payrollCycle",
        "answers.extraIncome",
        // The five `detail` paths of a `PlanLine` — the one declared `string | null` finanzas added on 6 Dec (L10, README
        // «Types a client must decode (`/plan`)»: «`PlanLine.detail` is declared nullable»). They are laid out below with the
        // other nullables because this decoder reads them with the same tri-state, NOT because the document's `int|null`
        // list named them: a `null` detail is a line with no sentence, and the plan still loads.
        "income.lines[].detail",
        "fixed.lines[].detail",
        "oneOffs.lines[].detail",
        "priorityDebts.lines[].detail",
        "cuts.fixedBySize[].detail",
    )

    /** Every key path of one sample, so the required-key table is the CODE's list and not a transcription of the prose. */
    private fun paths(node: JSONObject, prefix: String, into: MutableList<String>) {
        for (key in node.keys()) {
            val path = if (prefix.isEmpty()) key else "$prefix.$key"
            into += path
            when (val value = node.get(key)) {
                // An object that may itself be null is not descended into: nothing inside it is required either.
                is JSONObject -> if (!(path in nullable && path.endsWith("priorityDebtLine"))) paths(value, path, into)
                is JSONArray -> if (value.length() > 0 && value.opt(0) is JSONObject) paths(value.getJSONObject(0), "$path[]", into)
            }
        }
    }

    /**
     * The object the key at [path] lives in, so removing it and replacing it walk the same [path] spelling: `.` descends and
     * `[]` takes the first element of an array of objects.
     */
    private fun holder(body: JSONObject, path: String): Pair<JSONObject, String> {
        var node = body.getJSONObject("data")
        for (part in path.split('.').dropLast(1)) {
            node = if (part.endsWith("[]")) node.getJSONArray(part.removeSuffix("[]")).getJSONObject(0) else node.getJSONObject(part)
        }
        return node to path.substringAfterLast('.')
    }

    /** The fixture with the key at [path] removed: the answer without it, everything else as the bytes carry it. */
    private fun without(fixture: String, path: String): String {
        val body = JSONObject(Fixtures.text(fixture))
        val (node, key) = holder(body, path)
        node.remove(key)
        return body.toString()
    }

    /** The fixture with the value at [path] replaced: one value changed, everything else as the bytes carry it. */
    private fun changed(fixture: String, path: String, value: Any): String {
        val body = JSONObject(Fixtures.text(fixture))
        val (node, key) = holder(body, path)
        node.put(key, value)
        return body.toString()
    }

    /** The sample with one edit applied to its `data`: the answer with one value changed, everything else as the bytes carry it. */
    private fun patched(edit: (JSONObject) -> Unit, fixture: String = "plan.json"): String {
        val body = JSONObject(Fixtures.text(fixture))
        edit(body.getJSONObject("data"))
        return body.toString()
    }

    @Test fun thePlanOfMarchDecodesTheFiguresOfTheBytesAndNothingIsRecomputed() {
        val plan = plan()
        assertEquals("2026-03", plan.month)
        assertEquals(FinanzasPlanMonthSource.Explicito, plan.monthSource)
        assertEquals(listOf("2026-01", "2026-02"), plan.baseMonths)
        assertEquals("2026-04", plan.latestDataMonth)
        // S4: every figure below is read from `plan.json`, never computed here.
        assertEquals(120000L, plan.goal.metaCents)
        assertEquals(4L, plan.goal.months)
        assertEquals("2026-03", plan.goal.startMonth)
        assertEquals(0L, plan.goal.savingCents)
        assertEquals(120000L, plan.goal.extraSavingCents)
        assertEquals(120000L, plan.goal.reservedCents)
        assertEquals(480000L, plan.goal.metaTotalCents)
        assertTrue(plan.goal.metaIncludesSavings)
        val incomeLine = plan.income.lines.single()
        assertEquals("ingreso-fijo", incomeLine.source)
        assertEquals("Nomina de ejemplo", incomeLine.label)
        assertEquals(250000L, incomeLine.amountCents)
        assertTrue(
            "the line's detail is data, kept as the server wrote it",
            requireNotNull(incomeLine.detail).startsWith("fecha prevista 2026-04-05"),
        )
        assertEquals(250000L, plan.income.totalCents)
        assertTrue(plan.income.savingLines.isEmpty())
        assertEquals(0L, plan.income.savingCents)
        assertTrue(plan.income.hasFixedIncome)
        assertEquals(listOf(70000L, 9000L, 4500L), plan.fixed.lines.map { it.amountCents })
        assertEquals("the total is the server's figure, never the sum of the lines", 83500L, plan.fixed.totalCents)
        assertEquals("no element of `duplicates` is in any sample, so only its size is kept", 0, plan.fixed.duplicateGroups)
        assertEquals(listOf("Suministros", "Suscripciones"), plan.excluded.categories)
        assertEquals(2500L, plan.excluded.totalCents)
        // L6: the server's Spanish prose is decoded as DATA and is never an instruction the app obeys or draws as is.
        assertTrue(plan.excluded.note.startsWith("No se cuentan otra vez: Suscripciones (25,00 €)"))
        assertFalse("the note is not our sentence: T5 owns how it is shown", plan.excluded.note.isEmpty())
        assertEquals(listOf("Compra puntual de ejemplo"), plan.oneOffs.lines.map { it.label })
        assertEquals(12000L, plan.oneOffs.totalCents)
        assertTrue(plan.oneOffs.debtDue.lines.isEmpty())
        assertEquals(0L, plan.oneOffs.debtDue.totalCents)
        assertEquals(2, plan.warnings.size)
        assertEquals(3, plan.assumptions.size)
    }

    @Test fun theTiersTheCutsAndTheDebtsAreTheAnswersOwnBlocks() {
        val plan = plan()
        assertEquals(FinanzasTier.Esencial, plan.essential.tier)
        assertEquals(36500L, plan.essential.totalCents)
        val groceries = plan.essential.categories.single()
        assertEquals("Supermercado", groceries.category)
        assertEquals(FinanzasTier.Esencial, groceries.tier)
        assertEquals(36500L, groceries.habitualCents)
        assertEquals(listOf("2026-01" to 32000L, "2026-02" to 41000L), groceries.months.map { it.month to it.cents })
        // `unclassified.tier` is null in the block AND in its category: never defaulted to a tier (S5, S2).
        assertNull(plan.unclassified.tier)
        assertEquals("Sin categoría", plan.unclassified.categories.single().category)
        assertNull(plan.unclassified.categories.single().tier)
        assertEquals(1950L, plan.unclassified.totalCents)
        assertEquals(FinanzasTier.Flexible, plan.nonEssential.flexible.tier)
        assertEquals(0L, plan.nonEssential.flexible.totalCents)
        assertEquals(listOf("Compras", "Ocio"), plan.nonEssential.prescindible.categories.map { it.category })
        assertEquals(21000L, plan.nonEssential.prescindible.totalCents)
        assertEquals(21000L, plan.nonEssential.totalCents)
        val cuts = plan.cuts
        assertEquals(21000L, cuts.neededCents)
        assertEquals(10000L, cuts.freedPrescindibleCents)
        assertEquals(0L, cuts.freedFlexibleCents)
        assertEquals(10000L, cuts.freedCents)
        assertEquals(11000L, cuts.remainingShortfallCents)
        assertEquals(11000L, cuts.remainingNonEssentialCents)
        assertEquals(13000L, cuts.gapCents)
        assertEquals(107000L, cuts.optimisticSavingCents)
        assertEquals(1950L, cuts.unclassifiedMedianCents)
        assertEquals(105050L, cuts.possibleSavingCents)
        val firstCut = cuts.lines.first()
        assertEquals("Compras", firstCut.category)
        assertEquals(FinanzasTier.Prescindible, firstCut.tier)
        assertEquals(15000L, firstCut.habitualCents)
        assertEquals(5000L, firstCut.capCents)
        assertEquals(FinanzasCapSource.Elegido, firstCut.capSource)
        assertEquals(10000L, firstCut.freedCents)
        assertEquals("the biggest fixed lines, as answered", 3, cuts.fixedBySize.size)
        val debts = plan.priorityDebts
        assertEquals(listOf(30000L, 20000L), debts.lines.map { it.amountCents })
        assertEquals(50000L, debts.totalCents)
        assertEquals(listOf(10000L to 95050L, 25000L to 80050L, 50000L to 55050L), debts.ladder.map { it.monthlyCents to it.savingAfterCents })
        assertEquals("a date, not a timestamp (S5-der)", "2027-06-30", debts.endDate)
        assertEquals(3125L, debts.monthlyToClearByEndDateCents)
        assertEquals(50000L, debts.priorityDebtLine!!.amountCents)
        assertEquals(31L, plan.pace.days)
        assertNull("null when the room is negative, never a 0 per day (S2)", plan.pace.roomPerDayCents)
        assertEquals(677L, plan.pace.habitualPerDayCents)
    }

    @Test fun theProjectionAndTheResultKeepEveryFigureAtItsOwnLevel() {
        // The two blocks where a figure is easiest to read from the wrong level: `projection.totals` and a projection month
        // share ONE shape (19 figures), so the same decoder is used twice and the samples tell them apart (totals 1000000
        // against the first month's 250000). The mutation proof of this unit swaps exactly that.
        val plan = plan()
        // T4: EVERY month's EVERY figure, read from the bytes. Months 2-4 carry the same numbers as each other and, unlike
        // month 1, not one negative figure, so a decoder that shifted or re-signed a month after the first would still pass a
        // test that looked only at `months.first()`.
        assertEquals(
            listOf(
                listOf("2026-03", 250000L, 83500L, 36500L, 12000L, 120000L, 120000L, -2000L, 21000L, -23000L, 11000L, 0L, 13000L, 107000L, 1950L, 105050L, -2000L, -23000L, -13000L, 14950L),
                listOf("2026-04", 250000L, 83500L, 36500L, 0L, 120000L, 120000L, 10000L, 21000L, -11000L, 11000L, 0L, 1000L, 119000L, 1950L, 117050L, 10000L, -11000L, -1000L, 2950L),
                listOf("2026-05", 250000L, 83500L, 36500L, 0L, 120000L, 120000L, 10000L, 21000L, -11000L, 11000L, 0L, 1000L, 119000L, 1950L, 117050L, 10000L, -11000L, -1000L, 2950L),
                listOf("2026-06", 250000L, 83500L, 36500L, 0L, 120000L, 120000L, 10000L, 21000L, -11000L, 11000L, 0L, 1000L, 119000L, 1950L, 117050L, 10000L, -11000L, -1000L, 2950L),
            ),
            plan.projection.months.map { m ->
                listOf(m.month, m.incomeCents, m.fixedCents, m.essentialVariableCents, m.oneOffCents, m.metaCents,
                    m.reservedCents, m.roomCents, m.habitualNonEssentialCents, m.shortfallCents, m.remainingNonEssentialCents,
                    m.debtDueCents, m.gapCents, m.optimisticSavingCents, m.unclassifiedMedianCents, m.possibleSavingCents,
                    m.freeBeforeSpendingCents, m.noCutOutcomeCents, m.withCutsOutcomeCents, m.distanceToGoalCents)
            },
        )
        val totals = plan.projection.totals
        assertEquals(1000000L, totals.incomeCents)
        assertEquals(334000L, totals.fixedCents)
        assertEquals(146000L, totals.essentialVariableCents)
        assertEquals(12000L, totals.oneOffCents)
        assertEquals(480000L, totals.metaCents)
        assertEquals(480000L, totals.reservedCents)
        assertEquals(28000L, totals.roomCents)
        assertEquals(84000L, totals.habitualNonEssentialCents)
        assertEquals(-56000L, totals.shortfallCents)
        assertEquals(44000L, totals.remainingNonEssentialCents)
        assertEquals(0L, totals.debtDueCents)
        assertEquals(16000L, totals.gapCents)
        assertEquals(464000L, totals.optimisticSavingCents)
        assertEquals(7800L, totals.unclassifiedMedianCents)
        assertEquals(456200L, totals.possibleSavingCents)
        assertEquals(28000L, totals.freeBeforeSpendingCents)
        assertEquals(-56000L, totals.noCutOutcomeCents)
        assertEquals(-16000L, totals.withCutsOutcomeCents)
        assertEquals(23800L, totals.distanceToGoalCents)
        val result = plan.result
        assertEquals(-2000L, result.roomCents)
        assertEquals(21000L, result.habitualNonEssentialCents)
        assertEquals(-23000L, result.shortfallCents)
        assertEquals(2000L, result.shortfallWithNoFreeSpendingCents)
        assertEquals(-2000L, result.freeBeforeSpendingCents)
        assertEquals(-23000L, result.noCutOutcomeCents)
        assertEquals(-13000L, result.withCutsOutcomeCents)
        assertEquals(14950L, result.distanceToGoalCents)
        // The unknowns are the only place an in-window month without rows is visible (Q1, S2-der).
        assertEquals(listOf("2026-05", "2026-06"), plan.unknowns.monthsWithoutData)
        assertEquals(3L, plan.unknowns.baseMonthsRequested)
        assertEquals(2L, plan.unknowns.baseMonthsUsed)
        assertTrue(plan.unknowns.metaSet)
        assertTrue(plan.unknowns.fixedIncomeFlagged)
        assertEquals(115000L, plan.unknowns.categoryConfidence.totalCents)
        assertEquals(115000L, plan.unknowns.categoryConfidence.confirmedCents)
        assertEquals(0L, plan.unknowns.categoryConfidence.suggestedCents)
        assertEquals(10000L, plan.unknowns.categoryConfidence.confirmedShareBps)
        assertEquals(3900L, plan.unknowns.categoryConfidence.unclassifiedCents)
    }

    @Test fun theEmptyDatabasePlanIsTheClockMonthWithItsOwnZerosAndNulls() {
        // `empty-db-plan.json`: no `mes`, no data, no goal. The month is the clock's and `monthSource` says so; the zeros are
        // the server's real zeros and the nulls are its unknowns — the two are never mixed (S2, S11).
        val plan = plan(Fixtures.text("empty-db-plan.json"))
        assertEquals("2026-12", plan.month)
        assertEquals(FinanzasPlanMonthSource.Defecto, plan.monthSource)
        assertTrue(plan.baseMonths.isEmpty())
        assertNull(plan.latestDataMonth)
        assertEquals(6L, plan.goal.months)
        assertEquals("2026-12", plan.goal.startMonth)
        assertEquals(0L, plan.goal.savingCents)
        assertEquals(0L, plan.goal.extraSavingCents)
        assertEquals(0L, plan.goal.metaTotalCents)
        assertEquals(0L, plan.income.totalCents)
        assertFalse(plan.income.hasFixedIncome)
        assertEquals(0L, plan.fixed.totalCents)
        assertEquals(0L, plan.unclassified.totalCents)
        assertTrue(plan.unclassified.categories.isEmpty())
        assertEquals(0L, plan.excluded.totalCents)
        assertEquals(2, plan.excluded.categories.size)
        assertTrue(plan.oneOffs.lines.isEmpty())
        assertEquals(0L, plan.result.roomCents)
        assertEquals(0L, plan.result.shortfallCents)
        assertTrue(plan.priorityDebts.lines.isEmpty())
        assertTrue(plan.priorityDebts.ladder.isEmpty())
        assertEquals(0L, plan.pace.habitualPerDayCents)
        assertEquals(6, plan.projection.months.size)
        assertEquals(0L, plan.projection.months.first().incomeCents)
        assertEquals(0L, plan.projection.totals.possibleSavingCents)
        assertEquals(4, plan.warnings.size)
        assertTrue(plan.openQuestions.isEmpty())
        assertEquals(6, plan.unknowns.monthsWithoutData.size)
        assertFalse("a zero is not «sin datos»: the flag is in the answer, not invented", plan.unknowns.metaSet)
        assertEquals(0L, plan.unknowns.baseMonthsUsed)
        assertEquals(0L, plan.unknowns.categoryConfidence.totalCents)
    }

    @Test fun everyUnknownOfThePlanStaysNullAndNeverBecomesAZero() {
        val march = plan()
        assertNull(march.answers.metaIncludesSavings)
        assertNull(march.answers.payrollCycle)
        assertNull(march.answers.extraIncome)
        assertNull("the first open question has no amount", march.openQuestions.first().amountCents)
        assertEquals("and the second one's amount is kept", 83500L, march.openQuestions[1].amountCents)
        assertNull(march.unclassified.tier)
        val empty = plan(Fixtures.text("empty-db-plan.json"))
        assertNull(empty.latestDataMonth)
        assertNull(empty.goal.metaCents)
        assertNull(empty.result.distanceToGoalCents)
        assertNull(empty.priorityDebts.endDate)
        assertNull(empty.priorityDebts.monthlyToClearByEndDateCents)
        assertNull(empty.priorityDebts.priorityDebtLine)
        assertNull(empty.pace.roomPerDayCents)
        assertTrue("every projected month is unknown, not 0", empty.projection.months.isNotEmpty())
        for (month in empty.projection.months) assertNull("${month.month} has no distance to the goal", month.distanceToGoalCents)
        assertNull(empty.projection.totals.distanceToGoalCents)
        // The contrast: a null is not a zero. `empty-db-plan.json` answers real zeros too, and they stay zeros.
        assertEquals(0L, empty.goal.extraSavingCents)
        assertEquals(0L, empty.projection.totals.incomeCents)
        assertNull("the goal's meta was never set, and that is not 0 €", empty.goal.metaCents)
    }

    @Test fun everyRequiredKeyOfThePlanTreeIsRequiredAndItsAbsenceIsNeverAZero() {
        // The list is the code's, taken from the samples' own key paths: for each key of each tree — root, every nested object
        // and the first element of every array of objects — the key is removed and the whole answer must be `NotUnderstood`,
        // except the paths of the document's null table (`nullable` above), which must still load. The tests below pin that
        // list to the table and pin its nulls, so no key is excused that the document does not excuse.
        for (fixture in listOf("plan.json", "empty-db-plan.json")) {
            val all = mutableListOf<String>()
            paths(JSONObject(Fixtures.text(fixture)).getJSONObject("data"), "", all)
            assertTrue("$fixture really carries a nested tree", all.size > 100)
            val wrong = all.filter { path ->
                val expected = if (path in nullable) FinanzasReadResult.Loaded::class else FinanzasReadResult.NotUnderstood::class
                answer(without(fixture, path)).let { it::class } != expected
            }
            assertEquals("$fixture: every key is required unless it is documented nullable", emptyList<String>(), wrong)
        }
    }

    @Test fun aMissingRequiredFigureAndAWrongTypeAreNotUnderstoodWhileAnExplicitNullStillLoads() {
        // R3-001, the same tri-state helper T2a uses, applied to the tree: absent and JSON `null` both mean «the answer says
        // nothing»; the type the tree spells is that value; and a present value of ANY OTHER type is refused rather than read
        // as `null` — malformed money must never look like «desconocido», and a missing figure must never become a `0`.
        val required = mapOf(
            "no goal.months" to without("plan.json", "goal.months"),
            "no result.roomCents" to without("plan.json", "result.roomCents"),
            "no fixed.totalCents" to without("plan.json", "fixed.totalCents"),
            "no essential.totalCents" to without("plan.json", "essential.totalCents"),
            "no pace.days" to without("plan.json", "pace.days"),
            "no month" to without("plan.json", "month"),
            "no monthSource" to without("plan.json", "monthSource"),
            "no projection.totals" to without("plan.json", "projection.totals"),
            "no projection.totals.incomeCents" to without("plan.json", "projection.totals.incomeCents"),
            "no warnings" to without("plan.json", "warnings"),
        )
        for ((name, body) in required) assertEquals(name, FinanzasReadResult.NotUnderstood, answer(body))
        val wrongTypes = listOf<Pair<String, (JSONObject) -> Unit>>(
            "goal.metaCents as a string" to { data -> data.getJSONObject("goal").put("metaCents", "120000") },
            "goal.metaCents as a float" to { data -> data.getJSONObject("goal").put("metaCents", 120000.5) },
            "latestDataMonth as a number" to { data -> data.put("latestDataMonth", 202604) },
            "pace.roomPerDayCents as text" to { data -> data.getJSONObject("pace").put("roomPerDayCents", "null") },
            "answers.extraIncome as an object" to { data -> data.getJSONObject("answers").put("extraIncome", JSONObject()) },
            "priorityDebts.priorityDebtLine as text" to { data -> data.getJSONObject("priorityDebts").put("priorityDebtLine", "none") },
            "openQuestions[0].detail as a number" to { data -> data.getJSONArray("openQuestions").getJSONObject(0).put("detail", 5) },
            "a line's amountCents as a float" to { data -> data.getJSONObject("income").getJSONArray("lines").getJSONObject(0).put("amountCents", 250000.5) },
            "a projection month's roomCents as text" to { data -> data.getJSONObject("projection").getJSONArray("months").getJSONObject(0).put("roomCents", "-2000") },
        )
        for ((name, edit) in wrongTypes) assertEquals(name, FinanzasReadResult.NotUnderstood, answer(patched(edit)))
        // The same nullable key, explicitly null and absent: both are an answer, and both stay unknown.
        assertNull(plan(patched({ data -> data.getJSONObject("goal").put("metaCents", JSONObject.NULL) })).goal.metaCents)
        assertNull(plan(without("plan.json", "goal.metaCents")).goal.metaCents)
    }

    @Test fun anUnknownEnumValueAndAnUnknownExtraKeyAreKeptOrIgnoredAndNeverCrash() {
        // S5: the rule is additive. A `monthSource`, a `tier` or a `capSource` this build does not know is KEPT as
        // `Unknown(raw)` — so a page can say «desconocido» about the very word the server sent — and a key nowhere in the
        // tree is not read at all. Nothing is defaulted to a known case and nothing is reordered.
        val plan = plan(
            patched({ data ->
                data.put("monthSource", "automatico")
                data.put("futureTree", JSONObject("""{"nested":[1,"x"]}"""))
                data.getJSONObject("essential").put("tier", "opcional")
                data.getJSONObject("cuts").getJSONArray("lines").getJSONObject(0).put("capSource", "mediana")
            }),
        )
        assertEquals(FinanzasPlanMonthSource.Unknown("automatico"), plan.monthSource)
        assertEquals(FinanzasTier.Unknown("opcional"), plan.essential.tier)
        assertEquals(FinanzasCapSource.Unknown("mediana"), plan.cuts.lines.first().capSource)
        assertEquals("the figures of the same answer are untouched", 36500L, plan.essential.totalCents)
        assertEquals(listOf("2026-01", "2026-02"), plan.baseMonths)
        assertEquals(FinanzasPlanMonthSource.Defecto, plan(Fixtures.text("empty-db-plan.json")).monthSource)
        assertEquals("and the known words still decode to their own case", FinanzasTier.Flexible, plan.nonEssential.flexible.tier)
    }

    @Test fun aPresentPriorityDebtLineThatCannotBeReadRefusesTheWholePlanAndIsNeverDropped() {
        // R1-001 / R3-001: `priorityDebts.priorityDebtLine` is an OPTIONAL NESTED OBJECT, so it has three cases and the
        // decoder keeps them apart. Reading it as `optJSONObject(key)?.let(::line)` collapses the third case into the
        // first: a line that is there but unreadable becomes `null`, which the page draws as «no priority debt line» —
        // the opposite of what the answer says. Here the sample's own line (50 000 cents, the same figure as the block's
        // `totalCents`) is broken one required key at a time, and the whole plan is refused every time.
        val line = { data: JSONObject -> data.getJSONObject("priorityDebts").getJSONObject("priorityDebtLine") }
        val unreadable = mutableListOf<Pair<String, (JSONObject) -> Unit>>()
        // `detail` is NOT in this list since 6 Dec: finanzas declares `PlanLine.detail` `string | null` (L10), so the key is
        // nullable and its absence is read at the end of this test, the other way round. The three fields below stay required.
        for (key in listOf("source", "label", "amountCents")) {
            unreadable += "the line without `$key`" to { data -> line(data).remove(key) }
        }
        unreadable += "the line as an empty object" to { data -> data.getJSONObject("priorityDebts").put("priorityDebtLine", JSONObject()) }
        unreadable += "the line's amountCents as text" to { data -> line(data).put("amountCents", "50000") }
        unreadable += "the line's label as a number" to { data -> line(data).put("label", 50000) }
        for ((name, edit) in unreadable) assertEquals(name, FinanzasReadResult.NotUnderstood, answer(patched(edit)))
        // A line that is THERE with no `detail` is still a line: it keeps its label and its figure, and only the sentence is
        // absent — never dropped into `null` (the very case this test exists for).
        val withoutDetail = plan(patched({ data -> line(data).remove("detail") }))
        assertNull(withoutDetail.priorityDebts.priorityDebtLine?.detail)
        assertEquals(50000L, withoutDetail.priorityDebts.priorityDebtLine?.amountCents)
        assertEquals("the block's own figure is untouched", 50000L, withoutDetail.priorityDebts.totalCents)
    }

    @Test fun theSamePriorityDebtLineExplicitlyNullOrAbsentStillLoadsWithNoLine() {
        // The contrast that keeps the test above from being satisfied by refusing everything: absent and explicit JSON
        // `null` are the document's two «no line supplied» cases and both load, with the line unknown and the block's own
        // figures untouched.
        val explicitNull = plan(patched({ data -> data.getJSONObject("priorityDebts").put("priorityDebtLine", JSONObject.NULL) }))
        assertNull(explicitNull.priorityDebts.priorityDebtLine)
        assertEquals("the block's other figures are untouched", 50000L, explicitNull.priorityDebts.totalCents)
        val absent = plan(without("plan.json", "priorityDebts.priorityDebtLine"))
        assertNull(absent.priorityDebts.priorityDebtLine)
        assertEquals(50000L, absent.priorityDebts.totalCents)
    }

    @Test fun everyOtherNestedObjectOfThePlanIsRequiredAndRefusesTheAnswerWhenItCannotBeRead() {
        // The audit of the decoders' object reads: every OTHER nested object of `/plan` is REQUIRED, so an object that is
        // present and unreadable already refuses the whole answer (`?: return null` propagates, never `?.let` alone). Pinned
        // so a later refactor cannot quietly turn one of them into the optional shape this unit fixed above.
        val required = listOf<Pair<String, (JSONObject) -> Unit>>(
            "oneOffs.debtDue" to { data -> data.getJSONObject("oneOffs").put("debtDue", JSONObject()) },
            "nonEssential.flexible" to { data -> data.getJSONObject("nonEssential").put("flexible", JSONObject()) },
            "nonEssential.prescindible" to { data -> data.getJSONObject("nonEssential").put("prescindible", JSONObject()) },
            "projection.totals" to { data -> data.getJSONObject("projection").put("totals", JSONObject()) },
            "unknowns.categoryConfidence" to { data -> data.getJSONObject("unknowns").put("categoryConfidence", JSONObject()) },
        )
        for ((name, edit) in required) assertEquals(name, FinanzasReadResult.NotUnderstood, answer(patched(edit)))
    }

    @Test fun thePlanIsAskedWithoutAMonthAndWithoutAnyQueryAtAll() {
        // L5, S11: `/plan` NEVER carries `mes` — the month is the server's (the goal's start, `monthSource`) and the page
        // writes it visibly. There is therefore no month to validate and no 400 to invent here.
        val transport = FakeRead { FinanzasResponse(200, Fixtures.text("plan.json")) }
        FinanzasRead(transport).plan(base, credentials)
        assertEquals("/api/v1/plan", transport.path)
        assertEquals("/api/v1/plan", FinanzasReadRequest.plan())
        assertEquals("/api/v1/plan", FinanzasReadRequest.PLAN_PATH)
        assertFalse("no query, not even an empty one", transport.path!!.contains("?"))
        assertFalse("no month and no flag", transport.path!!.contains("mes"))
        assertEquals("one read per action, no retry, no timer (S8)", 1, transport.calls)
        assertEquals(credentials, transport.credentials)
    }

    @Test fun everyNullablePathRefusesAWrongTypedValueInsteadOfReadingItAsNull() {
        // T1: the tri-state rule over EVERY nullable path of the tree, not over a handful. A present value of the wrong type is
        // refused — malformed money must never be drawn as «desconocido» — while an explicit JSON `null` is still an answer.
        val wrong = listOf(
            "latestDataMonth" to 202604,
            "goal.metaCents" to "120000",
            "unclassified.tier" to 3,
            "unclassified.categories[].tier" to true,
            "result.distanceToGoalCents" to "-2000",
            "priorityDebts.endDate" to 20270630,
            "priorityDebts.monthlyToClearByEndDateCents" to 3125.5,
            "priorityDebts.priorityDebtLine" to "sin deuda",
            "pace.roomPerDayCents" to "null",
            "projection.months[].distanceToGoalCents" to 14950.5,
            "projection.totals.distanceToGoalCents" to false,
            "openQuestions[].amountCents" to "83500",
            "openQuestions[].detail" to 5,
            // The three answers are SCALARS by contract (`null` while unanswered) and a real body sends `true`, a word and a
            // number there (6 Dec), so their wrong type is a container: an object or an array is still no answer at all.
            "answers.metaIncludesSavings" to JSONObject(),
            "answers.payrollCycle" to JSONArray(),
            "answers.extraIncome" to JSONArray(),
            // A `PlanLine.detail` is `string | null` by declaration: a number, an object or an array where a sentence belongs
            // is a value the contract has no word for, so the whole plan is refused rather than the value read as `null`.
            "income.lines[].detail" to 5,
            "fixed.lines[].detail" to JSONObject(),
            "oneOffs.lines[].detail" to JSONArray(),
            "priorityDebts.lines[].detail" to 12000.5,
            "cuts.fixedBySize[].detail" to true,
        )
        assertEquals("one row per documented nullable path", nullable.size, wrong.size)
        for ((path, value) in wrong) assertEquals(path, FinanzasReadResult.NotUnderstood, answer(changed("plan.json", path, value)))
        for (path in nullable) {
            val result = answer(changed("plan.json", path, JSONObject.NULL))
            assertTrue("$path: an explicit null is an answer, not a refusal", result is FinanzasReadResult.Loaded)
        }
    }

    @Test fun theExcuseListOfTheRequiredKeyTableIsTheDocumentsNullTableAndNothingElse() {
        // T2: the required-key table above excuses a path only when the document's null table names it — or when finanzas has
        // DECLARED the type nullable (L10, the five `PlanLine.detail` paths, whose field the document's `int|null` list never
        // spoke about because it lists figures, not sentences). The table is twenty-one paths and nothing else. The seven
        // paths that used to be excused here have their own reading now, so they are asserted REQUIRED in both of their
        // unreadable forms: absent, and JSON `null`.
        assertEquals("the document's null table plus the one declared `string | null`, and nothing else", 21, nullable.size)
        val nowRequired = listOf(
            "essential.tier",
            "essential.categories[].tier",
            "nonEssential.flexible.tier",
            "nonEssential.prescindible.tier",
            "nonEssential.prescindible.categories[].tier",
            "cuts.lines[].tier",
            "projection.months[].month",
        )
        for (path in nowRequired) {
            assertEquals("$path: absent is no answer", FinanzasReadResult.NotUnderstood, answer(without("plan.json", path)))
            assertEquals("$path: `null` is no answer either", FinanzasReadResult.NotUnderstood, answer(changed("plan.json", path, JSONObject.NULL)))
        }
    }

    @Test fun thePlanMonthSourceHasThreeExactWordsAndEveryVariantOfThemStaysUnknown() {
        // T3: `meta` is the plan's third word and NO sample carries it — `/plan` is asked without `mes` and finanzas then
        // answers the goal's start month (L5) — so the variant is built here from the sample's bytes and the fixtures stay
        // byte-equal copies. The vocabularies are exact: a capitalised or accented spelling is a word this build does not
        // know, kept as `Unknown(raw)`, never defaulted to a known case.
        assertEquals(FinanzasPlanMonthSource.Meta, plan(patched({ data -> data.put("monthSource", "meta") })).monthSource)
        assertEquals(FinanzasPlanMonthSource.Defecto, plan(Fixtures.text("empty-db-plan.json")).monthSource)
        assertEquals("Meta", plan(patched({ data -> data.put("monthSource", "Meta") })).monthSource, FinanzasPlanMonthSource.Unknown("Meta"))
        assertEquals(FinanzasPlanMonthSource.Unknown("EXPLÍCITO"), plan(patched({ data -> data.put("monthSource", "EXPLÍCITO") })).monthSource)
        fun capped(word: String): FinanzasCapSource = plan(
            patched({ data -> data.getJSONObject("cuts").getJSONArray("lines").getJSONObject(0).put("capSource", word) }),
        ).cuts.lines.first().capSource
        // D3: `propuesto` and `elegido` are the whole closed set the README documents, and only those two exact words are known.
        assertEquals(FinanzasCapSource.Propuesto, capped("propuesto"))
        assertEquals(FinanzasCapSource.Elegido, capped("elegido"))
        assertEquals(FinanzasCapSource.Unknown("PROPUESTO"), capped("PROPUESTO"))
        val tiered = plan(
            patched({ data ->
                data.getJSONObject("essential").put("tier", "Esencial")
                data.getJSONObject("essential").getJSONArray("categories").getJSONObject(0).put("tier", "flexible")
            }),
        )
        assertEquals(FinanzasTier.Unknown("Esencial"), tiered.essential.tier)
        assertEquals(FinanzasTier.Flexible, tiered.essential.categories.single().tier)
    }

    @Test fun theWarningsTheAssumptionsAndTheFixedLinesKeepTheOrderOfTheBytes() {
        // T4: an array keeps the answer's order (the additive rule protects the object keys; a list IS the order). The first
        // warning is the base-months one and the second the months without data; the assumptions keep their three subjects;
        // `cuts.fixedBySize` arrives sorted by size and is never re-sorted here.
        val plan = plan()
        assertTrue(plan.warnings[0].startsWith("solo hay 2 mes(es) completo(s) antes de 2026-03"))
        assertTrue(plan.warnings[1].startsWith("meses sin datos en el historial: 2026-05, 2026-06"))
        assertTrue(plan.assumptions[0].startsWith("El plan no aplica subida estacional"))
        assertTrue(plan.assumptions[1].startsWith("En las tarjetas manda la deuda declarada"))
        assertTrue(plan.assumptions[2].startsWith("Los traspasos a terceros"))
        assertEquals(
            listOf("Vivienda de ejemplo" to 70000L, "Acreedor de ejemplo A" to 9000L, "Acreedor de ejemplo B" to 4500L),
            plan.cuts.fixedBySize.map { it.label to it.amountCents },
        )
    }

    @Test fun theThreeAnswersDecodeIntoTheirOwnFieldsAndNeverIntoEachOthers() {
        // T5: both samples answer the three with `null`, so two of them swapped would pass every test above. The variant is
        // built here with three distinct SCALARS — one of each kind the real server uses (6 Dec) — and each lands in its own
        // field as its own text. The contract only says the three are nullable, never that they are numbers.
        val answered = plan(changed("plan.json", "answers", JSONObject("""{"metaIncludesSavings":true,"payrollCycle":"quincenal","extraIncome":33}""")))
        assertEquals("true", answered.answers.metaIncludesSavings)
        assertEquals("quincenal", answered.answers.payrollCycle)
        assertEquals("33", answered.answers.extraIncome)
    }
}
