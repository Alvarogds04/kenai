package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasPlan
import com.kenai.android.core.FinanzasPlanLine
import com.kenai.android.core.FinanzasPlanMonthSource
import com.kenai.android.core.FinanzasRead
import com.kenai.android.core.FinanzasReadResult
import com.kenai.android.core.FinanzasResponse
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 (the fix unit after T6), S2, S4, S5, S11: what `/api/v1/plan` may answer for a REAL database that holds data but has
 * no savings goal, and what the decoder must therefore accept.
 *
 * **Why this file exists.** On the phone, against the real server (`finanzas.abitog.com`, deployed `4525ccb`), the PLAN page
 * says «Finanzas respondió algo que no se entiende» while the other four routes decode fine on the same connection. A `200`
 * this decoder refuses becomes [FinanzasReadResult.NotUnderstood], so the cause is either a non-`200` status or a value the
 * decoder rejects. The real body was NOT read (it holds the owner's figures) and is UNKNOWN: this file reproduces the
 * producer's own hypothesis with SYNTHETIC bodies only, derived in memory from the sample `plan.json` and never a committed
 * copy of anything — `latestDataMonth` null, `goal.metaCents` null (the «with data but no goal» shape), every array empty,
 * and every `monthSource` word the samples' README lists.
 *
 * **The rule this file pins** (the samples' `README.md` `/plan` field table: «Every key below is **always present**; the ones
 * with a null case are listed. Not listed = always non-null in the report»): a field the README lists as nullable is accepted
 * `null`/absent; a field it does not list stays required; a present value of the wrong type is still refused (never read as
 * `null`, never turned into a `0`); and nothing is invented when the goal is absent (S2, S4).
 */
class FinanzasPlanModelsTest {
    private val credentials = readCredentials()
    private val base = readBase()

    private fun answer(body: String): FinanzasReadResult<FinanzasPlan> =
        FinanzasRead(FakeRead { FinanzasResponse(200, body) }).plan(base, credentials)

    private fun loaded(body: String): FinanzasPlan {
        val result = answer(body)
        assertTrue("expected a plan this app reads, got $result", result is FinanzasReadResult.Loaded)
        return (result as FinanzasReadResult.Loaded<FinanzasPlan>).data
    }

    /** The sample's `data` object: the face every synthetic body below is built from. */
    private fun sampleData(fixture: String = "plan.json"): JSONObject =
        JSONObject(Fixtures.text(fixture)).getJSONObject("data")

    /** The sample's whole answer with one edit applied to its `data`: one value changed, every other byte the sample's. */
    private fun patched(fixture: String = "plan.json", edit: (JSONObject) -> Unit): String {
        val data = sampleData(fixture)
        edit(data)
        return JSONObject(Fixtures.text(fixture)).put("data", data).toString()
    }

    /**
     * The «with data but no goal» body no sample can show: the real database HAS movements (so `latestDataMonth`,
     * `baseMonths` and the projected months are real) and no meta was ever set. Every figure is the sample's except the ones
     * the README ties to the missing goal — `goal.metaCents`, `result.distanceToGoalCents`, both `projection.*` distances and
     * `unknowns.metaSet` — and the four goal figures `empty-db-plan.json` answers as `0` when there is no goal.
     * `monthSource` is `defecto`: no `mes` was sent (L5) and there is no meta window to read a month from.
     */
    private fun dataButNoGoal(): String = patched { data ->
        data.put("monthSource", "defecto")
        val goal = data.getJSONObject("goal")
        goal.put("metaCents", JSONObject.NULL)
        goal.put("savingCents", 0)
        goal.put("extraSavingCents", 0)
        goal.put("reservedCents", 0)
        goal.put("metaTotalCents", 0)
        data.getJSONObject("result").put("distanceToGoalCents", JSONObject.NULL)
        val projection = data.getJSONObject("projection")
        val months = projection.getJSONArray("months")
        for (i in 0 until months.length()) months.getJSONObject(i).put("distanceToGoalCents", JSONObject.NULL)
        projection.getJSONObject("totals").put("distanceToGoalCents", JSONObject.NULL)
        data.getJSONObject("unknowns").put("metaSet", false)
        // README: «`data.openQuestions[].detail` | **null** when there is no evidence sentence». The other null of that block,
        // `amountCents`, is already null in the sample's first question.
        data.getJSONArray("openQuestions").getJSONObject(0).put("detail", JSONObject.NULL)
    }

    // ---- (a) latestDataMonth = null ------------------------------------------------------------------------------------

    @Test fun aPlanWithNoLatestDataMonthLoadsAndThatMonthStaysUnknown() {
        // README: «`data.latestDataMonth` | **null** when the database has no movement at all». A null here is the answer's own
        // unknown (S2) — never a zero, and never a reason to refuse the whole plan.
        val plan = loaded(patched { it.put("latestDataMonth", JSONObject.NULL) })
        assertNull(plan.latestDataMonth)
        assertEquals("the rest of the answer is still the bytes'", "2026-03", plan.month)
        assertEquals(250000L, plan.income.totalCents)
    }

    // ---- (b) the «with data but no goal» body --------------------------------------------------------------------------

    @Test fun aDatabaseWithDataAndNoGoalLoadsAndTheMissingGoalIsNeverAZero() {
        // README: «`data.goal.metaCents` | **null** when nobody set the goal», «`data.result.distanceToGoalCents` | **null**
        // without a goal», both `projection` distances «null without a goal», and the four goal figures the samples answer as
        // `0` when there is no meta. This is the shape of the REAL case and no sample shows it: data, no goal.
        val plan = loaded(dataButNoGoal())
        assertNull("a goal nobody set is unknown, never 0 €", plan.goal.metaCents)
        assertEquals("2026-03", plan.goal.startMonth)
        assertEquals(4L, plan.goal.months)
        assertEquals(0L, plan.goal.savingCents)
        assertEquals(0L, plan.goal.extraSavingCents)
        assertEquals(0L, plan.goal.reservedCents)
        assertEquals(0L, plan.goal.metaTotalCents)
        assertNull(plan.result.distanceToGoalCents)
        assertTrue(plan.projection.months.isNotEmpty())
        for (month in plan.projection.months) assertNull("${month.month} has no distance to a goal", month.distanceToGoalCents)
        assertNull(plan.projection.totals.distanceToGoalCents)
        assertFalse(plan.unknowns.metaSet)
        assertEquals("ciclo-de-pago", plan.openQuestions.first().kind)
        assertNull("a question with no evidence sentence sends no detail, and that is an answer", plan.openQuestions.first().detail)
        assertNull(plan.openQuestions.first().amountCents)
        // The month the answer decided, and why: no `mes` was sent (L5) and there is no meta window to read a month from.
        assertEquals(FinanzasPlanMonthSource.Defecto, plan.monthSource)
        // The movements are still real: the absence of a goal zeroes no figure of the plan itself (S4).
        assertEquals("2026-04", plan.latestDataMonth)
        assertEquals(83500L, plan.fixed.totalCents)
        assertEquals(-2000L, plan.result.roomCents)
    }

    // ---- (c) every array empty ------------------------------------------------------------------------------------------

    /** Empties every non-empty array of the tree, in place, and answers how many it emptied (arrays of objects excluded). */
    private fun emptyEveryArray(node: JSONObject): Int {
        var emptied = 0
        for (key in node.keys().asSequence().toList()) {
            when (val value = node.get(key)) {
                is JSONArray -> if (value.length() > 0) {
                    node.put(key, JSONArray())
                    emptied += 1
                }
                is JSONObject -> emptied += emptyEveryArray(value)
            }
        }
        return emptied
    }

    @Test fun everyArrayOfThePlanMayArriveEmptyAndTheAnswerStillLoads() {
        // README: `baseMonths`, `income.lines`/`savingLines`, `fixed.lines`/`duplicates`, every `categories`, `cuts.lines`,
        // `cuts.fixedBySize`, `oneOffs.lines`, `oneOffs.debtDue.lines`, `priorityDebts.lines`/`ladder`, `warnings`,
        // `openQuestions`, `assumptions` and the four `unknowns` arrays are all **empty** under their stated case. An empty
        // array is an answer: never a refusal, and never a missing key.
        val emptied = patched { assertEquals("the sample really carries arrays", 17, emptyEveryArray(it)) }
        val plan = loaded(emptied)
        assertTrue(plan.baseMonths.isEmpty())
        assertTrue(plan.income.lines.isEmpty())
        assertTrue(plan.income.savingLines.isEmpty())
        assertTrue(plan.fixed.lines.isEmpty())
        assertEquals(0, plan.fixed.duplicateGroups)
        assertTrue(plan.essential.categories.isEmpty())
        assertTrue(plan.nonEssential.flexible.categories.isEmpty())
        assertTrue(plan.nonEssential.prescindible.categories.isEmpty())
        assertTrue(plan.unclassified.categories.isEmpty())
        assertTrue(plan.excluded.categories.isEmpty())
        assertTrue(plan.oneOffs.lines.isEmpty())
        assertTrue(plan.oneOffs.debtDue.lines.isEmpty())
        assertTrue(plan.priorityDebts.lines.isEmpty())
        assertTrue(plan.priorityDebts.ladder.isEmpty())
        assertTrue(plan.cuts.lines.isEmpty())
        assertTrue(plan.cuts.fixedBySize.isEmpty())
        assertTrue("an empty projection is an empty answer, not a bad one", plan.projection.months.isEmpty())
        assertTrue(plan.warnings.isEmpty())
        assertTrue(plan.openQuestions.isEmpty())
        assertTrue(plan.assumptions.isEmpty())
        assertTrue(plan.unknowns.monthsWithoutData.isEmpty())
        assertEquals(0, plan.unknowns.fixedGroupsNotCounted)
        assertEquals(0, plan.unknowns.partialBaseMonths)
        assertEquals(0, plan.unknowns.coverageGaps)
        // An emptied array moves no total: the figures beside it are the answer's own and are never re-derived (S4).
        assertEquals(250000L, plan.income.totalCents)
        assertEquals(83500L, plan.fixed.totalCents)
        assertEquals(21000L, plan.cuts.neededCents)
    }

    // ---- (d) every monthSource word -------------------------------------------------------------------------------------

    @Test fun everyMonthSourceWordTheReadmeListsIsAccepted() {
        // README: «`data.monthSource` | never null: `explicito` | `meta` | `defecto`». All three are answers; a word this build
        // does not know is KEPT as `Unknown(raw)` (S5) instead of refusing the plan, and the dashboard's English vocabulary is
        // not a plan word — it stays unknown here too (the two are two closed sets, S11).
        val words = mapOf(
            "explicito" to FinanzasPlanMonthSource.Explicito,
            "meta" to FinanzasPlanMonthSource.Meta,
            "defecto" to FinanzasPlanMonthSource.Defecto,
        )
        for ((word, expected) in words) {
            assertEquals(word, expected, loaded(patched { it.put("monthSource", word) }).monthSource)
        }
        assertEquals(FinanzasPlanMonthSource.Unknown("explicit"), loaded(patched { it.put("monthSource", "explicit") }).monthSource)
    }

    // ---- (e) the empty-database sample, as the server answered it --------------------------------------------------------

    @Test fun theEmptyDatabaseSampleTheServerAnsweredStillLoadsAsItIs() {
        // `empty-db-plan.json` byte for byte: no data and no goal. It is the only capture of the no-goal half the README
        // documents, and it must keep loading exactly as captured.
        val plan = loaded(Fixtures.text("empty-db-plan.json"))
        assertEquals("2026-12", plan.month)
        assertEquals(FinanzasPlanMonthSource.Defecto, plan.monthSource)
        assertNull(plan.latestDataMonth)
        assertNull(plan.goal.metaCents)
    }

    // ---- TRIANGULATE: what still has to be refused ---------------------------------------------------------------------

    @Test fun aNullablePlanFieldOfTheWrongTypeIsStillRefusedInsteadOfReadAsNull() {
        // R3-001: the tri-state rule is not «be lenient» — a present value of the wrong type is no answer at all, so a
        // malformed figure can never look like «desconocido» (S2).
        val wrongTypes = mapOf(
            "latestDataMonth as a number" to patched { it.put("latestDataMonth", 42) },
            "goal.metaCents as a string" to patched { it.getJSONObject("goal").put("metaCents", "120000") },
            "unknowns.metaSet as a string" to patched { it.getJSONObject("unknowns").put("metaSet", "false") },
            "an emptied array as a string" to patched { it.put("baseMonths", "nada") },
        )
        for ((what, body) in wrongTypes) {
            assertEquals(what, FinanzasReadResult.NotUnderstood::class, answer(body)::class)
        }
    }

    @Test fun theCausesOfNotUnderstoodThatAreNotAValueAreTheStatusAndTheEnvelope() {
        // The reproduction of the hypothesis found no value this decoder rejects, so what remains is recorded here as the
        // exact set of non-value causes a `NotUnderstood` on `/plan` can have, each with the rule that decides it. Every one
        // of them is read from the STATUS or from the ENVELOPE, never from a figure, and none of them retries (S8).
        //
        // A real database with no goal is a server-side code path the samples never exercised, and a `500` on it is
        // `NotUnderstood` by the human-approved table (L4), not `Busy` — `FinanzasReadErrors.kt:53`.
        for (status in listOf(404, 405, 500, 501)) {
            val result = FinanzasRead(FakeRead { FinanzasResponse(status, "{}") }).plan(base, credentials)
            assertEquals("$status is not understood", FinanzasReadResult.NotUnderstood::class, result::class)
        }
        // `ok` must be the JSON boolean `true` (`FinanzasBody.kt:69`): a `1`, a `"true"` or a missing `ok` is not this contract's
        // envelope, so the plan of a well-formed `data` is still refused.
        val data = sampleData().toString()
        for (envelope in listOf(
            "{\"ok\":1,\"data\":$data}",
            "{\"ok\":\"true\",\"data\":$data}",
            "{\"data\":$data}",
            data,
        )) {
            assertEquals(envelope.take(24), FinanzasReadResult.NotUnderstood::class, answer(envelope)::class)
        }
        // Over the read cap (`FinanzasBody.MAX_READ_BYTES`, `FinanzasBody.kt:28`) the body is refused as a whole
        // (`FinanzasBody.kt:62`) — and the phone's transport hands that on as an EMPTY `200` body
        // (`FinanzasHttpsTransport.kt:61`), which is `NotUnderstood` like any other unreadable envelope.
        val overCap = "{\"ok\":true,\"data\":{\"month\":\"" + "x".repeat(1_048_576) + "\"}}"
        assertEquals("over the cap", FinanzasReadResult.NotUnderstood::class, answer(overCap)::class)
        // Deeper than `MAX_NESTING` 32 (`FinanzasBody.kt:31`): a body of brackets is refused before it is parsed.
        val deep = "{\"ok\":true,\"data\":{\"month\":" + "[".repeat(64) + "]".repeat(64) + "}}"
        assertEquals("too deep", FinanzasReadResult.NotUnderstood::class, answer(deep)::class)
    }

    // ---- (f) the three answers as the REAL server answered them (6 Dec) -------------------------------------------------

    @Test fun theThreeAnswersTheRealServerSentAsABooleanAndTwoStringsLoadAndStayDistinctFromNull() {
        // The real body of 6 Dec (`/plan`, no `mes`, a database with a goal and ANSWERED answers) sends
        // `metaIncludesSavings` as the JSON boolean `true`, `payrollCycle` as the string `quincenal` and `extraIncome` as the
        // string `no`. README:354 says only that «each of the three is `null` until the owner answers that question» and both
        // samples answer all three `null`, which is why the integer rule was never exercised: these are SCALARS, not cents, and
        // the answer is never a figure this app may invent (S4) nor a zero (S2).
        val plan = loaded(Fixtures.text("plan-respuestas-sintetico.json"))
        assertEquals("the boolean arrives as its own text, never dropped", "true", plan.answers.metaIncludesSavings)
        assertEquals("quincenal", plan.answers.payrollCycle)
        assertEquals("no", plan.answers.extraIncome)
        // The arrays the real body fills decode too, and only their counts are kept (`savingLines` is a block of lines).
        assertEquals(1, plan.income.savingLines.size)
        val saving = plan.income.savingLines.single()
        assertEquals("ahorro", saving.source)
        assertEquals("Ahorro de ejemplo", saving.label)
        assertEquals(30000L, saving.amountCents)
        assertEquals("traspaso a ahorro de ejemplo", saving.detail)
        assertEquals(1, plan.fixed.duplicateGroups)
        assertEquals(1, plan.unknowns.fixedGroupsNotCounted)
    }

    @Test fun anAnswerThatIsAnObjectOrAnArrayIsStillRefused() {
        // The widening is to JSON SCALARS only: an object or an array is not an answer the contract has a word for, so the
        // whole plan stays `NotUnderstood` — never read as `null` (R3-001, S2).
        for (key in listOf("metaIncludesSavings", "payrollCycle", "extraIncome")) {
            val asObject = patched { it.getJSONObject("answers").put(key, JSONObject().put("valor", "si")) }
            val asArray = patched { it.getJSONObject("answers").put(key, JSONArray().put("si")) }
            assertEquals("$key as an object", FinanzasReadResult.NotUnderstood::class, answer(asObject)::class)
            assertEquals("$key as an array", FinanzasReadResult.NotUnderstood::class, answer(asArray)::class)
        }
    }

    @Test fun anAnsweredFalseAnEmptyTextAndAFractionAreAnswersAndNotAnAbsence() {
        // S2: `null` is the only absence. `false` and an empty text are answers the owner gave, and they must not collapse
        // into `null` — a false meta and an unanswered meta are two different facts. A number that is not an integer is a
        // scalar too (the contract never says these three are cents), so it is kept as its own text rather than truncated.
        val plan = loaded(patched { data ->
            val answers = data.getJSONObject("answers")
            answers.put("metaIncludesSavings", false)
            answers.put("payrollCycle", "")
            answers.put("extraIncome", 12.5)
        })
        assertEquals("false", plan.answers.metaIncludesSavings)
        assertEquals("an empty text is still an answer", "", plan.answers.payrollCycle)
        assertEquals("12.5", plan.answers.extraIncome)
        // And an absent key is still `null`: the widening never turns «the answer says nothing» into a word.
        val absent = loaded(patched { it.getJSONObject("answers").remove("extraIncome") })
        assertNull(absent.answers.extraIncome)
    }

    @Test fun theExistingPlanSamplesStillAnswerTheirThreeAnswersAsNull() {
        // (5) `plan.json` and `empty-db-plan.json` byte for byte: unanswered stays unanswered, exactly as captured today.
        for (fixture in listOf("plan.json", "empty-db-plan.json")) {
            val plan = loaded(Fixtures.text(fixture))
            assertNull(fixture, plan.answers.metaIncludesSavings)
            assertNull(fixture, plan.answers.payrollCycle)
            assertNull(fixture, plan.answers.extraIncome)
        }
    }

    @Test fun aFieldTheReadmeSaysIsAlwaysPresentIsStillRequiredAndItsAbsenceRefusesThePlan() {
        // «Not listed = always non-null in the report»: the fields the README never lists as nullable keep refusing the whole
        // plan when they are missing, so accepting the documented nulls never becomes accepting anything (the contract of this
        // file is the README's table, not a blanket tolerance).
        val alwaysPresent = mapOf(
            "goal.startMonth" to patched { it.getJSONObject("goal").remove("startMonth") },
            "goal.months" to patched { it.getJSONObject("goal").remove("months") },
            "excluded.note" to patched { it.getJSONObject("excluded").remove("note") },
            "income.hasFixedIncome" to patched { it.getJSONObject("income").remove("hasFixedIncome") },
            "unknowns.categoryConfidence" to patched { it.getJSONObject("unknowns").remove("categoryConfidence") },
            "month" to patched { it.remove("month") },
        )
        for ((what, body) in alwaysPresent) {
            assertEquals(what, FinanzasReadResult.NotUnderstood::class, answer(body)::class)
        }
    }

    // ---- (g) `PlanLine.detail` is `string | null`, the type finanzas DECLARED on 6 Dec (L10) ----------------------------

    /**
     * The first line of one block as the bytes carry it, so an edit touches one line and no other value of the answer. The
     * fixture is `plan-respuestas-sintetico.json` (this repo's hand-written copy of the sample `plan.json` with one shape
     * changed, see `app/src/test/resources/finanzas/README.md`): it is the ONLY fixture whose `income.savingLines` is not
     * `[]`, and `savingLines` is where item 11's table names the declared nullable `detail`.
     */
    private fun line(block: String, array: String): (JSONObject) -> JSONObject =
        { data -> data.getJSONObject(block).getJSONArray(array).getJSONObject(0) }

    @Test fun aSavingLineWhoseDetailIsNullLoadsAndTheLineArrivesWithNoDetail() {
        // README, «Types a client must decode (`/plan`)», element shapes of `data.income.savingLines[]`: `detail` | `string`
        // | `null` — «`PlanLine.detail` is declared nullable, but the saving line is always built with a sentence, so it is a
        // string HERE». Declared nullable means the decoder must READ the null: the line is AVAILABLE, it simply carries no
        // sentence, and refusing the whole plan over it would drop every figure of the plan (S4: nothing recomputed, and
        // nothing lost either).
        val plan = loaded(
            patched("plan-respuestas-sintetico.json") { data ->
                line("income", "savingLines")(data).put("detail", JSONObject.NULL)
            },
        )
        val saving = plan.income.savingLines.single()
        assertNull("a detail the answer does not carry is absence, not a text", saving.detail)
        assertEquals("ahorro", saving.source)
        assertEquals("Ahorro de ejemplo", saving.label)
        assertEquals(30000L, saving.amountCents)
    }

    @Test fun aSavingLineWithNoDetailKeyAtAllLoadsTheSameWay() {
        // The samples' rule is «Every key below is always present», yet absence is the same answer as JSON `null` under the
        // tri-state every nullable key of this tree follows (R3-001): both mean «the answer says nothing».
        val plan = loaded(
            patched("plan-respuestas-sintetico.json") { data ->
                line("income", "savingLines")(data).remove("detail")
            },
        )
        val saving = plan.income.savingLines.single()
        assertNull(saving.detail)
        assertEquals(30000L, saving.amountCents)
    }

    @Test fun aDetailLessSavingLineMovesNoOtherLineAndNoFigure() {
        // The null belongs to that one LINE's detail. The same answer with the detail gone must decode to the same rows and the
        // same amounts: a saving line that lost its sentence is not a plan that lost a line, and no figure is re-derived from
        // the sentence either (S4).
        val withDetail = loaded(Fixtures.text("plan-respuestas-sintetico.json"))
        val withoutDetail = loaded(
            patched("plan-respuestas-sintetico.json") { data ->
                line("income", "savingLines")(data).remove("detail")
            },
        )
        assertEquals("the plan has one saving line either way", 1, withoutDetail.income.savingLines.size)
        assertEquals(
            "the line's own fields are the bytes' own",
            withDetail.income.savingLines.map { Triple(it.source, it.label, it.amountCents) },
            withoutDetail.income.savingLines.map { Triple(it.source, it.label, it.amountCents) },
        )
        assertEquals("the other income lines are untouched", withDetail.income.lines, withoutDetail.income.lines)
        assertEquals(withDetail.income.totalCents, withoutDetail.income.totalCents)
        assertEquals(withDetail.income.savingCents, withoutDetail.income.savingCents)
        assertEquals(withDetail.fixed.lines, withoutDetail.fixed.lines)
        assertEquals(withDetail.fixed.totalCents, withoutDetail.fixed.totalCents)
        assertEquals(withDetail.oneOffs.lines, withoutDetail.oneOffs.lines)
        assertEquals(withDetail.priorityDebts.lines, withoutDetail.priorityDebts.lines)
        assertEquals(withDetail.cuts.fixedBySize, withoutDetail.cuts.fixedBySize)
        assertEquals(withDetail.cuts.possibleSavingCents, withoutDetail.cuts.possibleSavingCents)
        assertEquals(
            "every other block of the plan is the same answer, field by field",
            withDetail.copy(income = withDetail.income.copy(savingLines = withoutDetail.income.savingLines)),
            withoutDetail,
        )
    }

    @Test fun theOtherBlocksThatShareTheLineShapeAcceptADetailLessLineToo() {
        // `line()` reads `income.lines`, `fixed.lines`, `oneOffs.*.lines`, `priorityDebts.lines`, `priorityDebts.priorityDebtLine`
        // and `cuts.fixedBySize` — one shape, one reading. The declared null is not a property of `savingLines` alone, so a
        // line of every one of those blocks is tried with the detail removed and every one of them stays an available line.
        val blocks = listOf<Triple<String, (JSONObject) -> JSONObject, (FinanzasPlan) -> List<FinanzasPlanLine>>>(
            Triple("income.lines", line("income", "lines")) { plan -> plan.income.lines },
            Triple("fixed.lines", line("fixed", "lines")) { plan -> plan.fixed.lines },
            Triple("oneOffs.lines", line("oneOffs", "lines")) { plan -> plan.oneOffs.lines },
            Triple("priorityDebts.lines", line("priorityDebts", "lines")) { plan -> plan.priorityDebts.lines },
            Triple("cuts.fixedBySize", line("cuts", "fixedBySize")) { plan -> plan.cuts.fixedBySize },
        )
        for ((name, edit, linesOf) in blocks) {
            val plan = loaded(patched("plan-respuestas-sintetico.json") { data -> edit(data).remove("detail") })
            val lines = linesOf(plan)
            assertTrue("$name: and the block kept its rows", lines.isNotEmpty())
            assertNull("$name: a line with no detail is still a line", lines.first().detail)
        }
    }

    @Test fun aDetailOfTheWrongTypeStillRefusesTheWholePlan() {
        // The declared type is `string | null`, not «anything». A number, an object or an array where a sentence belongs is a
        // value this contract has no word for, so the whole plan stays `NotUnderstood` — never read as `null` (R3-001, S2: a
        // malformed sentence must never look like «desconocido»). The same tri-state the tree's other nullable keys follow.
        val wrongTypes = listOf<Pair<String, (JSONObject) -> Unit>>(
            "a saving line's detail as a number" to { data -> line("income", "savingLines")(data).put("detail", 5) },
            "a saving line's detail as an object" to { data -> line("income", "savingLines")(data).put("detail", JSONObject().put("texto", "x")) },
            "an income line's detail as an array" to { data -> line("income", "lines")(data).put("detail", JSONArray().put("x")) },
            "a fixed line's detail as a number" to { data -> line("fixed", "lines")(data).put("detail", 12.5) },
            "a one-off line's detail as an object" to { data -> line("oneOffs", "lines")(data).put("detail", JSONObject()) },
            "a priority debt line's detail as a number" to { data -> line("priorityDebts", "lines")(data).put("detail", 0) },
            "a by-size line's detail as an array" to { data -> line("cuts", "fixedBySize")(data).put("detail", JSONArray()) },
        )
        for ((what, edit) in wrongTypes) {
            assertEquals(what, FinanzasReadResult.NotUnderstood::class, answer(patched("plan-respuestas-sintetico.json", edit))::class)
        }
    }
}
