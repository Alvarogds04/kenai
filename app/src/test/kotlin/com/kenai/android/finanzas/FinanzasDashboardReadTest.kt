package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasCapSource
import com.kenai.android.core.FinanzasDashboard
import com.kenai.android.core.FinanzasDashboardMonthSource
import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.FinanzasProgressStatus
import com.kenai.android.core.FinanzasRead
import com.kenai.android.core.FinanzasReadRequest
import com.kenai.android.core.FinanzasReadResult
import com.kenai.android.core.FinanzasResponse
import com.kenai.android.core.FinanzasTier
import com.kenai.android.core.FinanzasVerdict
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 T2c (the dashboard half), S4, S5, S9, S10, S11: `/api/v1/dashboard` decoded from the samples themselves — every
 * figure as the bytes carry it, every `int|null` still `null` and never a `0`, the `noDataYet` flags read WHERE THEY LIVE
 * (`series[]`, `plan`, `plan.months[]`, `plan.progress`), the two `monthSource` vocabularies kept two, the progress line's
 * `status` kept a different type from a movement's, and the server's prose (`cards[].note`) kept as DATA (L6).
 *
 * The app always sends `mes` where it chooses the month (Q10, S11) — validated `YYYY-MM` before it is appended, so a month
 * that is not one never reaches the wire and a dashboard is never asked without one. Nothing is recomputed, formatted,
 * stored, retried, timed or logged here: `planMonthDiffersFromTheMonthAsked` is a comparison of two strings the answer
 * carries, nothing else — the plan itself ALWAYS follows the server's clock (S11).
 *
 * Every expectation is a value READ FROM A FIXTURE. `dashboard.json`, `dashboard-sin-datos.json` and
 * `empty-db-dashboard.json` are the samples of 4 Dec copied byte for byte; the samples' frozen clock is asserted, never
 * «today».
 */
class FinanzasDashboardReadTest {
    private val credentials = readCredentials()
    private val base = readBase()

    private fun answer(body: String, month: String = "2026-03"): FinanzasReadResult<FinanzasDashboard> =
        FinanzasRead(FakeRead { FinanzasResponse(200, body) }).dashboard(base, credentials, month)

    private fun dashboard(fixture: String = "dashboard.json", month: String = "2026-03"): FinanzasDashboard =
        decoded(Fixtures.text(fixture), month)

    /** The same door for bytes a test built: a patched sample is decoded, never mistaken for a fixture name. */
    private fun decoded(body: String, month: String = "2026-03"): FinanzasDashboard {
        val result = answer(body, month)
        assertTrue("expected a loaded dashboard, got $result", result is FinanzasReadResult.Loaded)
        return (result as FinanzasReadResult.Loaded<FinanzasDashboard>).data
    }

    /**
     * The paths whose value may be JSON `null`: the document's `## Contract facts` dashboard null table, and nothing else.
     * They are the ONE exception to the required-key table below, and every one of them is read with the tri-state rule —
     * absent and JSON `null` mean «the answer says nothing», the tree's type is the value, a present value of ANY OTHER type
     * is refused rather than read as `null`.
     */
    private val nullable = setOf(
        "plan.distanceToGoalCents",
        "plan.months[].distanceToGoalCents",
        "categories.lines[].medianCents",
        "debts.items[].outstandingCents",
        "debts.items[].installmentCents",
        "debts.items[].periodicity",
        "cards[].declaredDebtCents",
        "cards[].statementBalanceCents",
        "cards[].evidenceDifferenceCents",
        "cards[].note",
        "cards[].limitCents",
    )

    /**
     * The two keys `dashboard.plan.progress.lines[]` carries beyond the contract's interface (`habitualCents`, `freedCents`,
     * a spread cut line): the document records them as runtime-extra and ignored by the additive rule (S5), so they are the
     * only paths of the tree whose absence still loads.
     */
    private val ignored = setOf(
        "plan.progress.lines[].habitualCents",
        "plan.progress.lines[].freedCents",
    )

    /** Every key path of one sample, so the required-key table is the CODE's list and not a transcription of the prose. */
    private fun paths(node: JSONObject, prefix: String, into: MutableList<String>) {
        for (key in node.keys()) {
            val path = if (prefix.isEmpty()) key else "$prefix.$key"
            into += path
            when (val value = node.get(key)) {
                is JSONObject -> paths(value, path, into)
                is JSONArray -> if (value.length() > 0 && value.opt(0) is JSONObject) paths(value.getJSONObject(0), "$path[]", into)
            }
        }
    }

    /** The object the key at [path] lives in, so removing and replacing walk the same [path] spelling. */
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

    /** The fixture with the key at [path] set to the JSON value spelled by [json] — the exact type the bytes would carry. */
    private fun raw(fixture: String, path: String, json: String): String {
        val body = JSONObject(Fixtures.text(fixture))
        val (node, key) = holder(body, path)
        node.put(key, JSONTokener(json).nextValue())
        return body.toString()
    }

    /** The fixture with the value at [path] replaced: one value changed, everything else as the bytes carry it. */
    private fun changed(fixture: String, path: String, value: Any): String {
        val body = JSONObject(Fixtures.text(fixture))
        val (node, key) = holder(body, path)
        node.put(key, value)
        return body.toString()
    }

    /** The sample with one edit applied to its `data`, so a variant is built from real bytes and the fixtures stay copies. */
    private fun patched(fixture: String = "dashboard.json", edit: (JSONObject) -> Unit): String {
        val body = JSONObject(Fixtures.text(fixture))
        edit(body.getJSONObject("data"))
        return body.toString()
    }

    private fun line(body: JSONObject, index: Int) = body.getJSONObject("plan").getJSONObject("progress").getJSONArray("lines").getJSONObject(index)

    @Test fun thePlanBlockTheHeadlineThePositionAndTheQualityDecodeTheFiguresOfTheBytesVerbatim() {
        val dashboard = dashboard()
        // The verified month and why: the app asked `mes=2026-03` and the answer says so (S11).
        assertEquals("2026-03", dashboard.month)
        assertEquals(FinanzasDashboardMonthSource.Explicit, dashboard.monthSource)
        assertEquals(listOf("2026-01", "2026-02"), dashboard.baseMonths)
        // S4: every figure below is read from `dashboard.json`, never computed here. The inner plan is the plan of the CLOCK.
        val plan = dashboard.plan
        assertEquals("2026-06", plan.month)
        assertFalse(plan.beforeStart)
        assertTrue("now is past the goal window, and the answer says it", plan.afterEnd)
        assertTrue(plan.hasGoal)
        assertEquals(120000L, plan.goalCents)
        assertEquals(4L, plan.goalMonths)
        assertTrue(plan.metaIncludesSavings)
        assertEquals(0L, plan.savingCents)
        assertEquals(4L, plan.positionInGoal)
        assertEquals(10000L, plan.roomCents)
        assertEquals(1000L, plan.gapCents)
        assertEquals(119000L, plan.optimisticSavingCents)
        assertEquals(1950L, plan.unclassifiedMedianCents)
        assertEquals(117050L, plan.possibleSavingCents)
        assertEquals(120000L, plan.reservedCents)
        assertEquals(10000L, plan.freeBeforeSpendingCents)
        assertEquals(-11000L, plan.noCutOutcomeCents)
        assertEquals(-1000L, plan.withCutsOutcomeCents)
        assertEquals(2950L, plan.distanceToGoalCents)
        assertTrue("noDataYet of the PLAN month, not of the asked one (S2-der)", plan.noDataYet)
        assertEquals(2L, plan.openQuestionsCount)
        val headline = dashboard.headline
        assertEquals("2026-03", headline.month)
        assertEquals(FinanzasDashboardMonthSource.Explicit, headline.monthSource)
        assertEquals(577600L, headline.availableToSpendCents)
        assertEquals(518150L, headline.marginAfterVariableCents)
        assertEquals(59450L, headline.variableEstimateCents)
        assertEquals(423100L, headline.startingLiquidCents)
        assertEquals(250000L, headline.countedIncomeCents)
        assertEquals(95500L, headline.committedCents)
        assertEquals(FinanzasVerdict.Positive, headline.verdict)
        val position = dashboard.position
        assertEquals(423100L, position.tengoCents)
        assertEquals(0L, position.tengoUnknownCount)
        assertEquals(245000L, position.deboCents)
        assertEquals(0L, position.deboUnknownCount)
        assertEquals("neto is the answer's own figure (the sample happens to carry tengo - debo)", 178100L, position.netoCents)
        assertEquals(0L, position.porPercibirCents)
        assertEquals(0L, position.porPercibirUnknownCount)
        assertFalse(position.netoIncomplete)
        val quality = dashboard.dataQuality
        assertEquals(3L, quality.pendingMovements)
        assertTrue(quality.accountsWithoutBalance.isEmpty())
        assertEquals(listOf("Acreedor de ejemplo B"), quality.unverifiedDebts)
        assertTrue(quality.partialMonths.isEmpty())
        assertEquals(listOf("2026-02", "2026-04"), quality.incompleteMonths)
        assertEquals(0L, quality.cardsWithoutDeclaredDebt)
    }

    @Test fun everyMonthOfTheSeriesAndTheCashflowKeepsItsOwnFiguresAndTheAnswersOrder() {
        // One point per month, the asked one included; `partial` and `noDataYet` live HERE (S2-der) and `estimateCents` is the
        // server's estimate, never `actualExpenseCents` and never `expenseCents`.
        val dashboard = dashboard()
        assertEquals(
            listOf(
                listOf("2026-01", 250000L, 39100L, 39100L, 0L, false, false),
                listOf("2026-02", 250000L, 84800L, 84800L, 39100L, false, false),
                listOf("2026-03", 250000L, 104234L, 104234L, 59450L, false, false),
                listOf("2026-04", 0L, 0L, 0L, 45800L, false, true),
            ),
            dashboard.series.map { p ->
                listOf(p.month, p.incomeCents, p.expenseCents, p.actualExpenseCents, p.estimateCents, p.partial, p.noDataYet)
            },
        )
        assertEquals(
            listOf(
                listOf("2026-01", 250000L, 39100L, 210900L),
                listOf("2026-02", 250000L, 84800L, 165200L),
                listOf("2026-03", 250000L, 104234L, 145766L),
                listOf("2026-04", 0L, 0L, 0L),
            ),
            dashboard.cashflow.map { listOf(it.month, it.incomeCents, it.expenseCents, it.netCents) },
        )
        // The window month by month, each with its own figures (only 2026-03 differs from its siblings, and it is last-but-two).
        assertEquals(
            listOf(
                listOf("2026-03", 120000L, 120000L, -2000L, 13000L, 107000L, 1950L, 105050L, -2000L, -23000L, -13000L, 14950L, false),
                listOf("2026-04", 120000L, 120000L, 10000L, 1000L, 119000L, 1950L, 117050L, 10000L, -11000L, -1000L, 2950L, true),
                listOf("2026-05", 120000L, 120000L, 10000L, 1000L, 119000L, 1950L, 117050L, 10000L, -11000L, -1000L, 2950L, true),
                listOf("2026-06", 120000L, 120000L, 10000L, 1000L, 119000L, 1950L, 117050L, 10000L, -11000L, -1000L, 2950L, true),
            ),
            dashboard.plan.months.map { m ->
                listOf(m.month, m.metaCents, m.reservedCents, m.roomCents, m.gapCents, m.optimisticSavingCents,
                    m.unclassifiedMedianCents, m.possibleSavingCents, m.freeBeforeSpendingCents, m.noCutOutcomeCents,
                    m.withCutsOutcomeCents, m.distanceToGoalCents, m.noDataYet)
            },
        )
    }

    @Test fun everyCategoryLineEveryDebtEveryCardAndTheProgressKeepTheFiguresAndTheOrderOfTheBytes() {
        val dashboard = dashboard()
        val categories = dashboard.categories
        assertEquals("2026-03", categories.month)
        assertEquals(listOf("2026-01", "2026-02"), categories.baseMonths)
        assertEquals(
            "an expense line's amountCents is a positive magnitude (S10); a null median is «sin historial», never 0",
            listOf(
                listOf("Vivienda", 70000L, 6716L, null, 0L),
                listOf("Ocio", 15000L, 1439L, 6000L, 1L),
                listOf("Suministros", 9500L, 911L, null, 0L),
                listOf("Restauración", 8500L, 816L, null, 0L),
                listOf("Sin categoría", 1234L, 118L, 1950L, 2L),
            ),
            categories.lines.map { listOf(it.category, it.amountCents, it.shareBasisPoints, it.medianCents, it.monthsObserved) },
        )
        assertEquals(0L, categories.otherCount)
        assertEquals(5L, categories.distinctCategories)
        assertEquals("the total is the answer's own figure, read from its own key", 104234L, categories.totalCents)
        val debts = dashboard.debts
        assertEquals(
            listOf(
                listOf("Acreedor de ejemplo A", 90000L, 9000L, null, true),
                listOf("Acreedor de ejemplo B", 45000L, 4500L, null, false),
                listOf("Tarjeta de ejemplo", 60000L, null, null, true),
                listOf("Acreedor de ejemplo C", 30000L, null, null, true),
                listOf("Acreedor de ejemplo D", 20000L, null, null, true),
            ),
            debts.items.map { listOf(it.creditor, it.outstandingCents, it.installmentCents, it.periodicity, it.verified) },
        )
        assertEquals(245000L, debts.totalOutstandingCents)
        assertEquals("the installments total is the answer's own key, read as it arrives", 13500L, debts.monthlyInstallmentsCents)
        assertEquals(0L, debts.unknownCount)
        val card = dashboard.cards.single()
        assertEquals("Tarjeta de ejemplo", card.accountName)
        assertEquals("Banco Ejemplo", card.bank)
        assertEquals(60000L, card.declaredDebtCents)
        assertNull("the schema stores no credit limit, so it is null and never 0 €", card.limitCents)
        assertEquals("the statement balance is signed as answered", -30000L, card.statementBalanceCents)
        assertEquals(30000L, card.evidenceDifferenceCents)
        // L6: the server's Spanish prose is decoded as DATA and is never drawn as it arrives; T5 owns what the app says.
        assertEquals(
            "el extracto de la tarjeta dice 300,00 € y la deuda declarada es 600,00 €: manda la deuda declarada",
            card.note,
        )
        val progress = dashboard.plan.progress
        assertEquals("2026-06", progress.month)
        assertEquals(30L, progress.day)
        assertEquals(30L, progress.daysInMonth)
        assertTrue(progress.started)
        assertEquals(
            "the cap lines: tier and capSource are the plan's own vocabularies, status is the cap line's",
            listOf(
                listOf("Compras", FinanzasTier.Prescindible, 5000L, FinanzasCapSource.Elegido, 0L, 5000L, FinanzasProgressStatus.Dentro, 0L),
                listOf("Ocio", FinanzasTier.Prescindible, 10000L, FinanzasCapSource.Elegido, 0L, 10000L, FinanzasProgressStatus.Dentro, 0L),
            ),
            progress.lines.map { listOf(it.category, it.tier, it.capCents, it.capSource, it.spentCents, it.paceCents, it.status, it.overCents) },
        )
        assertEquals(0L, progress.withoutCap.spentCents)
        assertEquals("Sin categoría · sin clasificar", progress.withoutCap.label)
        assertTrue(progress.noDataYet)
    }

    @Test fun aMonthWithoutDataIsA200WithItsOwnFiguresAndTheFlagsWhereTheServerSendsThem() {
        // `dashboard-sin-datos.json`: `mes=2099-01`. There is NO top-level `noData` (the document's S2-der), the series' last
        // point is the one that says «sin datos todavía», and `plan.noDataYet` is about the PLAN month. A month without data is
        // not answered with zeros: the headline still carries the owner's figures.
        val body = JSONObject(Fixtures.text("dashboard-sin-datos.json")).getJSONObject("data")
        assertFalse("no top-level flag: only `series`/`plan` carry one", body.has("noData"))
        val dashboard = dashboard("dashboard-sin-datos.json", "2099-01")
        assertEquals("2099-01", dashboard.month)
        assertEquals(FinanzasDashboardMonthSource.Explicit, dashboard.monthSource)
        assertEquals(listOf("2026-02", "2026-03", "2026-04"), dashboard.baseMonths)
        assertEquals(659600L, dashboard.headline.availableToSpendCents)
        assertEquals(646366L, dashboard.headline.marginAfterVariableCents)
        assertEquals(13234L, dashboard.headline.variableEstimateCents)
        assertEquals(13500L, dashboard.headline.committedCents)
        assertEquals(5, dashboard.series.size)
        val asked = dashboard.series.last()
        assertEquals("2099-01", asked.month)
        assertEquals(0L, asked.incomeCents)
        assertEquals(13234L, asked.estimateCents)
        assertTrue("the asked month is the point that says it has no data", asked.noDataYet)
        assertEquals(
            "the months before it keep their own flags: only 2026-04 and 2099-01 are without data",
            listOf(false, false, false, true, true),
            dashboard.series.map { it.noDataYet },
        )
        assertTrue("the asked month has no expense line at all", dashboard.categories.lines.isEmpty())
        assertEquals(0L, dashboard.categories.totalCents)
        assertEquals(0L, dashboard.categories.otherCount)
        assertEquals(0L, dashboard.categories.distinctCategories)
        assertEquals(5, dashboard.cashflow.size)
        assertEquals(listOf(0L, 0L, 0L), dashboard.cashflow.last().let { listOf(it.incomeCents, it.expenseCents, it.netCents) })
        assertTrue("the plan's month is not the asked month (the plan still follows the clock; this flag says only that they differ)", dashboard.planMonthDiffersFromTheMonthAsked)
        assertEquals("2026-06", dashboard.plan.month)
        assertTrue(dashboard.plan.noDataYet)
    }

    @Test fun theEmptyDatabaseDashboardIsTheDefaultMonthWithItsOwnZerosAndItsOwnNulls() {
        // `empty-db-dashboard.json`: no `mes` was asked by the capture, and the answer says the month is the last one with data
        // (`default`). Its zeros are real zeros and its nulls are unknowns: the two are never mixed (S2, S11).
        val dashboard = dashboard("empty-db-dashboard.json", "2026-12")
        assertEquals("2026-12", dashboard.month)
        assertEquals(FinanzasDashboardMonthSource.Default, dashboard.monthSource)
        assertTrue(dashboard.baseMonths.isEmpty())
        assertFalse("the plan's month IS the asked month here — the plan still follows the clock, only the two months match", dashboard.planMonthDiffersFromTheMonthAsked)
        val plan = dashboard.plan
        assertEquals("2026-12", plan.month)
        assertFalse(plan.hasGoal)
        assertEquals(0L, plan.goalCents)
        assertEquals(6L, plan.goalMonths)
        assertNull("no goal, so the distance is unknown and never 0", plan.distanceToGoalCents)
        assertTrue(plan.noDataYet)
        assertEquals(0L, plan.openQuestionsCount)
        assertEquals(6, plan.months.size)
        assertEquals("2026-12", plan.months.first().month)
        assertEquals("2027-05", plan.months.last().month)
        for (month in plan.months) {
            assertNull("${month.month} has no goal to measure against", month.distanceToGoalCents)
            assertTrue("${month.month} has no rows", month.noDataYet)
        }
        assertEquals(4L, plan.progress.day)
        assertEquals(31L, plan.progress.daysInMonth)
        assertTrue(plan.progress.lines.isEmpty())
        assertEquals("Sin categoría · sin clasificar", plan.progress.withoutCap.label)
        assertEquals(0L, dashboard.headline.availableToSpendCents)
        assertEquals(FinanzasVerdict.Positive, dashboard.headline.verdict)
        assertTrue(dashboard.series.isEmpty())
        assertTrue(dashboard.cashflow.isEmpty())
        assertTrue(dashboard.debts.items.isEmpty())
        assertEquals(0L, dashboard.debts.totalOutstandingCents)
        assertTrue(dashboard.cards.isEmpty())
        assertEquals(0L, dashboard.categories.totalCents)
        assertTrue(dashboard.categories.lines.isEmpty())
        assertEquals(0L, dashboard.position.tengoCents)
        assertEquals(0L, dashboard.position.netoCents)
        assertFalse(dashboard.position.netoIncomplete)
        assertEquals(0L, dashboard.dataQuality.pendingMovements)
        assertTrue(dashboard.dataQuality.unverifiedDebts.isEmpty())
        assertEquals(0L, dashboard.dataQuality.cardsWithoutDeclaredDebt)
    }

    @Test fun everyNullablePathASampleAnswersNullDecodesToNullAndTheRealZeroBesideItStaysAZero() {
        // Only the paths a SAMPLE really answers null are proven here. The five the samples never answer null are proven
        // one by one, with explicit null, absence and a real value, in the test below.
        val dashboard = dashboard()
        // `dashboard.json`: three of five category medians, three of five installments and all five periodicities are null.
        assertEquals(listOf(null, 6000L, null, null, 1950L), dashboard.categories.lines.map { it.medianCents })
        assertEquals(listOf(9000L, 4500L, null, null, null), dashboard.debts.items.map { it.installmentCents })
        assertEquals("nobody declared a periodicity: five nulls, never a word this build invented", List<String?>(5) { null }, dashboard.debts.items.map { it.periodicity })
        assertNull(dashboard.cards.single().limitCents)
        // The contrast, so a null is never a zero: `empty-db-dashboard.json` answers real zeros beside its nulls.
        val empty = dashboard("empty-db-dashboard.json", "2026-12")
        assertNull(empty.plan.distanceToGoalCents)
        assertEquals(0L, empty.plan.roomCents)
        assertEquals(0L, empty.categories.totalCents)
        assertEquals(0L, empty.debts.monthlyInstallmentsCents)
    }

    @Test fun everyRequiredKeyOfTheDashboardTreeIsRequiredAndItsAbsenceIsNeverAZero() {
        // The list is the code's, taken from the samples' own key paths: for each key of each tree — root, every nested object
        // and the first element of every array of objects — the key is removed and the whole answer must be `NotUnderstood`,
        // except the document's nullable paths (they load) and the two runtime-extra keys inside the progress lines (S5).
        for (fixture in listOf("dashboard.json", "empty-db-dashboard.json")) {
            val all = mutableListOf<String>()
            paths(JSONObject(Fixtures.text(fixture)).getJSONObject("data"), "", all)
            assertTrue("$fixture really carries a nested tree", all.size > 80)
            val wrong = all.filter { path ->
                val expected = if (path in nullable || path in ignored) FinanzasReadResult.Loaded::class else FinanzasReadResult.NotUnderstood::class
                answer(without(fixture, path), if (fixture == "dashboard.json") "2026-03" else "2026-12").let { it::class } != expected
            }
            assertEquals("$fixture: every key is required unless it is documented nullable or runtime-extra", emptyList<String>(), wrong)
        }
    }

    @Test fun theExcuseListOfTheRequiredKeyTableIsTheDocumentsNullTableAndTheTwoRuntimeExtraKeys() {
        // The document's `## Contract facts` dashboard null table names exactly eleven paths, and the samples add exactly two
        // runtime-extra keys inside `plan.progress.lines[]` that the additive rule ignores (S5). No other path is excused.
        assertEquals("the document's null table, and nothing else", 11, nullable.size)
        assertEquals(
            "the eleven paths the document lists, spelled as the tree spells them",
            mutableSetOf(
                "plan.distanceToGoalCents",
                "plan.months[].distanceToGoalCents",
                "categories.lines[].medianCents",
                "debts.items[].outstandingCents",
                "debts.items[].installmentCents",
                "debts.items[].periodicity",
                "cards[].declaredDebtCents",
                "cards[].statementBalanceCents",
                "cards[].evidenceDifferenceCents",
                "cards[].note",
                "cards[].limitCents",
            ),
            nullable,
        )
        assertEquals(2, ignored.size)
        // The two of them are really in the bytes and really ignored: removing one still loads, and nothing of them is modelled.
        val bytes = JSONObject(Fixtures.text("dashboard.json")).getJSONObject("data").getJSONObject("plan")
            .getJSONObject("progress").getJSONArray("lines").getJSONObject(0)
        assertTrue(bytes.has("habitualCents") && bytes.has("freedCents"))
        for (path in ignored) assertTrue("$path is ignored", answer(without("dashboard.json", path)) is FinanzasReadResult.Loaded)
    }

    @Test fun aHalfReadableProgressLineStillRefusesTheWholeAnswerEvenThoughTwoOfItsKeysAreIgnored() {
        // Rule 3 of this unit: a present array element (or nested object) that fails its OWN decoding refuses the whole answer.
        // The two ignored keys are unknown, not optional: the ten keys the model reads are all still required here.
        val required = listOf("category", "tier", "capCents", "capSource", "spentCents", "paceCents", "status", "overCents")
        for (key in required) {
            val body = JSONObject(Fixtures.text("dashboard.json"))
            line(body.getJSONObject("data"), 1).remove(key)
            assertEquals("a progress line without `$key`", FinanzasReadResult.NotUnderstood, answer(body.toString()))
        }
        val wrong = mapOf(
            "category" to 5,
            "tier" to 5,
            "capCents" to "5000",
            "capSource" to true,
            "spentCents" to 0.5,
            "paceCents" to "0",
            "status" to 5,
            "overCents" to JSONObject(),
        )
        for ((key, value) in wrong) {
            val body = JSONObject(Fixtures.text("dashboard.json"))
            line(body.getJSONObject("data"), 0).put(key, value)
            assertEquals("a progress line's `$key` of the wrong type", FinanzasReadResult.NotUnderstood, answer(body.toString()))
        }
    }

    @Test fun everyNestedObjectAndArrayElementThatCannotBeReadRefusesTheWholeAnswerAndIsNeverDropped() {
        // The audit of the decoders' reads: no nested object of this tree is optional (the document's null table names none),
        // so an object that cannot be read refuses the whole answer; and every array element is decoded, so a broken one is
        // refused rather than dropped — the defect T2b had to fix (c9fd978) cannot reappear here.
        val objects: List<Pair<String, (JSONObject) -> Unit>> = listOf(
            "plan" to { data: JSONObject -> data.put("plan", JSONObject()) },
            "plan.progress" to { data: JSONObject -> data.getJSONObject("plan").put("progress", JSONObject()) },
            "plan.progress.withoutCap" to { data: JSONObject -> data.getJSONObject("plan").getJSONObject("progress").put("withoutCap", JSONObject()) },
            "headline" to { data: JSONObject -> data.put("headline", JSONObject()) },
            "categories" to { data: JSONObject -> data.put("categories", JSONObject()) },
            "debts" to { data: JSONObject -> data.put("debts", JSONObject()) },
            "position" to { data: JSONObject -> data.put("position", JSONObject()) },
            "dataQuality" to { data: JSONObject -> data.put("dataQuality", JSONObject()) },
        )
        for ((name, edit) in objects) assertEquals("$name as an empty object", FinanzasReadResult.NotUnderstood, answer(patched(edit = edit)))
        val elements = listOf<Pair<String, (JSONObject) -> Unit>>(
            "series[0]" to { data -> data.getJSONArray("series").put(0, JSONObject()) },
            "cashflow[0]" to { data -> data.getJSONArray("cashflow").put(0, JSONObject()) },
            "plan.months[0]" to { data -> data.getJSONObject("plan").getJSONArray("months").put(0, JSONObject()) },
            "plan.progress.lines[0]" to { data -> data.getJSONObject("plan").getJSONObject("progress").getJSONArray("lines").put(0, JSONObject()) },
            "categories.lines[0]" to { data -> data.getJSONObject("categories").getJSONArray("lines").put(0, JSONObject()) },
            "debts.items[0]" to { data -> data.getJSONObject("debts").getJSONArray("items").put(0, JSONObject()) },
            "cards[0]" to { data -> data.put("cards", JSONArray().put(JSONObject())) },
        )
        for ((name, edit) in elements) assertEquals("$name as an empty object", FinanzasReadResult.NotUnderstood, answer(patched(edit = edit)))
        // And one broken required figure inside a row of each list, so emptiness is not the only thing refused.
        val figures: List<Pair<String, (JSONObject) -> Unit>> = listOf(
            "a series point's incomeCents as text" to { data -> data.getJSONArray("series").getJSONObject(0).put("incomeCents", "250000") },
            "a cashflow row's netCents as a float" to { data -> data.getJSONArray("cashflow").getJSONObject(0).put("netCents", 210900.5) },
            "a plan month's noDataYet as text" to { data -> data.getJSONObject("plan").getJSONArray("months").getJSONObject(0).put("noDataYet", "false") },
            "a progress line without its overCents" to { data -> line(data, 0).remove("overCents") },
            "a category line without its shareBasisPoints" to { data -> data.getJSONObject("categories").getJSONArray("lines").getJSONObject(0).remove("shareBasisPoints") },
            "a debt item's verified as a number" to { data -> data.getJSONObject("debts").getJSONArray("items").getJSONObject(0).put("verified", 1) },
            "a card without its bank" to { data -> data.getJSONArray("cards").getJSONObject(0).remove("bank") },
        )
        for ((name, edit) in figures) assertEquals(name, FinanzasReadResult.NotUnderstood, answer(patched(edit = edit)))
    }

    @Test fun everyNullablePathRefusesAWrongTypedValueWhileAnExplicitNullAndAnAbsenceStillLoad() {
        // R3-001: a present value of the wrong type is NOT absence. Malformed money must never look like «desconocido» and a
        // missing figure must never become a `0`, so the three cases stay three on EVERY nullable path of this tree.
        val wrong = mapOf(
            "plan.distanceToGoalCents" to "\"2950\"",
            "plan.months[].distanceToGoalCents" to "false",
            "categories.lines[].medianCents" to "\"6000\"",
            "debts.items[].outstandingCents" to "90000.5",
            "debts.items[].installmentCents" to "true",
            "debts.items[].periodicity" to "30",
            "cards[].declaredDebtCents" to "60000.5",
            "cards[].statementBalanceCents" to "\"-30000\"",
            "cards[].evidenceDifferenceCents" to "{}",
            "cards[].note" to "5",
            "cards[].limitCents" to "[]",
        )
        assertEquals("one row per documented nullable path", nullable.size, wrong.size)
        for ((path, json) in wrong) assertEquals(path, FinanzasReadResult.NotUnderstood, answer(raw("dashboard.json", path, json)))
        for (path in nullable) {
            val explicitNull = answer(changed("dashboard.json", path, JSONObject.NULL))
            assertTrue("$path: an explicit null is an answer", explicitNull is FinanzasReadResult.Loaded)
            val absent = answer(without("dashboard.json", path))
            assertTrue("$path: an absent nullable key is an answer too", absent is FinanzasReadResult.Loaded)
        }
    }

    @Test fun theClosedVocabulariesHaveTheirExactWordsAndEveryOtherWordStaysUnknown() {
        // S11: `/dashboard`'s `monthSource` is ENGLISH — `explicit | default` — and it is a different type from `/plan`'s
        // Spanish set, so the two can never be confused. `verdict` is `positive | negative`; the cap line's `status` is
        // `dentro | ritmo | pasado`, a different enum from a movement's status. Exact match only: a capitalised or accented
        // spelling is a word this build does not know and is KEPT as `Unknown(raw)`, never mapped to a known case.
        val march = dashboard()
        assertEquals(FinanzasDashboardMonthSource.Default, dashboard("empty-db-dashboard.json", "2026-12").monthSource)
        assertEquals(FinanzasDashboardMonthSource.Explicit, march.headline.monthSource)
        for (word in listOf("Default", "EXPLICIT", "explícito", "defecto", "meta")) {
            val source = decoded(patched { data -> data.put("monthSource", word) }).monthSource
            assertEquals("«$word» is not a word of the dashboard's set", FinanzasDashboardMonthSource.Unknown(word), source)
        }
        for (word in listOf("Positive", "negativo", "desconocido")) {
            val verdict = decoded(patched { data -> data.getJSONObject("headline").put("verdict", word) }).headline.verdict
            assertEquals("«$word» is not `positive`", FinanzasVerdict.Unknown(word), verdict)
        }
        assertEquals(FinanzasVerdict.Negative, decoded(patched { data -> data.getJSONObject("headline").put("verdict", "negative") }).headline.verdict)
        fun status(word: String): FinanzasProgressStatus =
            decoded(patched { data -> line(data, 0).put("status", word) }).plan.progress.lines.first().status
        assertEquals(FinanzasProgressStatus.Dentro, status("dentro"))
        assertEquals(FinanzasProgressStatus.Ritmo, status("ritmo"))
        assertEquals(FinanzasProgressStatus.Pasado, status("pasado"))
        assertEquals("a capitalised word is a different word", FinanzasProgressStatus.Unknown("Pasado"), status("Pasado"))
        assertEquals(FinanzasProgressStatus.Unknown("interna"), status("interna"))
        // The two vocabularies the plan shares keep their exact words here too, and `tier` is required on a cap line.
        fun tier(word: String): FinanzasTier =
            decoded(patched { data -> line(data, 0).put("tier", word) }).plan.progress.lines.first().tier
        assertEquals(FinanzasTier.Esencial, tier("esencial"))
        assertEquals(FinanzasTier.Flexible, tier("flexible"))
        assertEquals(FinanzasTier.Prescindible, tier("prescindible"))
        assertEquals(FinanzasTier.Unknown("Prescindible"), tier("Prescindible"))
        fun capSource(word: String): FinanzasCapSource =
            decoded(patched { data -> line(data, 0).put("capSource", word) }).plan.progress.lines.first().capSource
        assertEquals(FinanzasCapSource.Propuesto, capSource("propuesto"))
        assertEquals(FinanzasCapSource.Elegido, capSource("elegido"))
        assertEquals(FinanzasCapSource.Unknown("Elegido"), capSource("Elegido"))
        // The debts' `periodicity` is the one closed vocabulary with NO observed word at all (all five are null): this build
        // knows none, so the answer's own word is kept exactly as it arrived — never mapped to a known case, never dropped —
        // and a number is not that word (the nullable table above refuses it).
        fun periodicity(json: String): String? = decoded(
            patched { data -> data.getJSONObject("debts").getJSONArray("items").getJSONObject(0).put("periodicity", JSONTokener(json).nextValue()) },
        ).debts.items.first().periodicity
        assertEquals("mensual", periodicity("\"mensual\""))
        assertEquals("Mensual", periodicity("\"Mensual\""))
        assertNull(periodicity("null"))
        assertEquals(FinanzasReadResult.NotUnderstood, answer(raw("dashboard.json", "debts.items[].periodicity", "30")))
    }

    @Test fun anUnknownExtraKeyAnywhereInTheTreeIsIgnoredAndTheAnswerStillLoads() {
        // S5: the rule is additive. A key nowhere in the tree is not read at all — at the root, inside the plan, inside a row
        // of every list and beside an ignored runtime-extra key.
        val dashboard = decoded(
            patched { data ->
                data.put("futureTree", JSONObject("""{"nested":[1,"x"]}"""))
                data.put("currency", "EUR")
                data.getJSONObject("plan").put("newPlanKey", true)
                data.getJSONObject("plan").getJSONObject("progress").put("newProgressKey", 1)
                data.getJSONArray("series").getJSONObject(0).put("newPointKey", "x")
                data.getJSONObject("categories").getJSONArray("lines").getJSONObject(0).put("newLineKey", JSONArray())
                data.getJSONObject("debts").getJSONArray("items").getJSONObject(0).put("newDebtKey", 2)
                data.getJSONArray("cards").getJSONObject(0).put("newCardKey", false)
                data.getJSONObject("position").put("newPositionKey", JSONObject.NULL)
                data.getJSONObject("dataQuality").put("newQualityKey", "x")
            },
        )
        assertEquals("the figures of the same answer are untouched", 104234L, dashboard.categories.totalCents)
        assertEquals("2026-03", dashboard.month)
        assertEquals(4, dashboard.series.size)
        assertEquals(2, dashboard.plan.progress.lines.size)
    }

    @Test fun theDashboardIsAlwaysAskedWithItsMonthAndBadMonthIsNeverSent() {
        // Q10, S11: the app sends `mes` where it chooses the month, and `/dashboard` is one of the two. The month is validated
        // BEFORE it is appended, with the same rule `/movimientos` uses, so nothing raw ever reaches the wire: a month that is
        // not `YYYY-MM` is [BadMonth] and NO call is made. No other query parameter is sent (no `incluirInternos`, no `limit`).
        val transport = FakeRead { FinanzasResponse(200, Fixtures.text("dashboard.json")) }
        FinanzasRead(transport).dashboard(base, credentials, "2026-03")
        assertEquals("/api/v1/dashboard?mes=2026-03", transport.path)
        assertEquals("/api/v1/dashboard", FinanzasReadRequest.DASHBOARD_PATH)
        assertEquals("/api/v1/dashboard?mes=2026-03", FinanzasReadRequest.dashboard(FinanzasMonth.parse("2026-03")!!))
        assertFalse("no flag and nothing else", transport.path!!.contains("incluirInternos") || transport.path!!.contains("limit"))
        assertEquals("one read per action, no retry, no timer (S8)", 1, transport.calls)
        assertEquals(credentials, transport.credentials)
        for (typed in listOf("", "2026-3", "2026-13", "2026-00", "26-03", "2026-03-01", " 2026-03", "2026-03\n", "0000-01", "２０２６-０３", "２０２６-03", "2026-０３", "٢٠٢٦-٠٣", "2026‑03")) {
            val unsent = FakeRead { FinanzasResponse(200, Fixtures.text("dashboard.json")) }
            assertEquals("«$typed» is not a calendar month", FinanzasReadResult.BadMonth, FinanzasRead(unsent).dashboard(base, credentials, typed))
            assertEquals("and nothing was asked for «$typed»", 0, unsent.calls)
        }
        // The last five shapes are the on-device doubt the contract's gate had: `\d` is ASCII on the JVM but matches
        // non-ASCII digits on Android's ICU regex, so a full-width `２０２６-０３`, a half-full-width `２０２６-03` / `2026-０３`, an
        // Arabic-Indic `٢٠٢٦-٠٣` and a non-breaking hyphen `2026‑03` must be refused by the shape itself, not by luck. A RED
        // is impossible on the JVM (Java's `\d` never matched them), so these shapes are proof under the stricter engine
        // only, and the JVM proves they are refused with no call in either build.
        // The typed month is the only other door, and it cannot hold an invalid month: both spellings build the same path.
        val typed = FakeRead { FinanzasResponse(200, Fixtures.text("dashboard.json")) }
        FinanzasRead(typed).dashboard(base, credentials, FinanzasMonth.parse("2099-01")!!)
        assertEquals("/api/v1/dashboard?mes=2099-01", typed.path)
    }

    @Test fun theMonthComparisonIsAFactOfTheTwoStringsTheAnswerCarriesAndNothingElse() {
        // S11: the dashboard's inner plan follows the clock, not the asked month, so `dashboard.json` asks `2026-03` and
        // answers `plan.month: 2026-06`. The fact is that comparison and no figure is recomputed — the flag reads the two
        // strings, it does not compare the plan's figures with the month's.
        val asked = dashboard()
        assertEquals("2026-03", asked.month)
        assertEquals("2026-06", asked.plan.month)
        assertTrue("the plan's month is not the month the app asked about", asked.planMonthDiffersFromTheMonthAsked)
        assertTrue(dashboard("dashboard-sin-datos.json", "2099-01").planMonthDiffersFromTheMonthAsked)
        val same = decoded(patched { data -> data.getJSONObject("plan").put("month", "2026-03") })
        assertFalse("the two months are one here, which is all this flag reports", same.planMonthDiffersFromTheMonthAsked)
        assertFalse(dashboard("empty-db-dashboard.json", "2026-12").planMonthDiffersFromTheMonthAsked)
        assertEquals("no figure is touched by the fact", 104234L, asked.categories.totalCents)
        assertEquals(2950L, asked.plan.distanceToGoalCents)
    }

    @Test fun thePlanOfNowLabelDoesNotDependOnTheMonthsBeingEqual() {
        // S11, R3-001: the inner plan ALWAYS follows the server's clock, so a page labels it «the plan of now» whether or not
        // its month happens to equal the asked one. Only one fact varies — whether the two months differ — and that is the whole
        // of what this flag reports. The variant below is a SYNTHETIC decoder case, not something the server answers: the
        // response's `month` field is patched in memory to the plan's own month, and that demonstrates nothing about what
        // finanzas would send for another month — only that the flag reads the two strings it carries and nothing else.
        val differing = dashboard()
        val equal = decoded(patched { data -> data.put("month", data.getJSONObject("plan").getString("month")) }, "2026-06")
        assertEquals("2026-03", differing.month)
        assertEquals("the sample's answer now carries the plan's own month", "2026-06", equal.month)
        assertTrue("months differ, so this flag says so", differing.planMonthDiffersFromTheMonthAsked)
        assertFalse("months match, so the flag is false — the plan is STILL the plan of now, which is why the label cannot come from it", equal.planMonthDiffersFromTheMonthAsked)
        assertEquals("equal months never make it another plan: it is the same block of the same clock", differing.plan, equal.plan)
        assertEquals(
            "and the answer's other figures are untouched by the month it was asked with",
            listOf(differing.headline, differing.series, differing.categories.lines, differing.debts, differing.position),
            listOf(equal.headline, equal.series, equal.categories.lines, equal.debts, equal.position),
        )
    }

    @Test fun siblingsAtTheSameLevelAreNeverReadFromEachOther() {
        // The pairs the samples make distinguishable: each of these two figures differs from its sibling, so a decoder that
        // read one for the other fails here even when a whole list or block is right.
        val dashboard = dashboard()
        assertEquals(577600L, dashboard.headline.availableToSpendCents)
        assertEquals("available and margin are two figures, not one", 518150L, dashboard.headline.marginAfterVariableCents)
        val march = dashboard.series.first { it.month == "2026-03" }
        assertEquals(104234L, march.expenseCents)
        assertEquals("actual and estimate differ on 2026-02 and 2026-03", 59450L, march.estimateCents)
        assertEquals(10000L, dashboard.plan.roomCents)
        assertEquals("room and gap are not swapped", 1000L, dashboard.plan.gapCents)
        assertEquals(119000L, dashboard.plan.optimisticSavingCents)
        assertEquals(117050L, dashboard.plan.possibleSavingCents)
        assertEquals(90000L, dashboard.debts.items.first().outstandingCents)
        assertEquals(9000L, dashboard.debts.items.first().installmentCents)
        assertEquals(245000L, dashboard.debts.totalOutstandingCents)
        assertEquals(13500L, dashboard.debts.monthlyInstallmentsCents)
        assertEquals(423100L, dashboard.position.tengoCents)
        assertEquals(245000L, dashboard.position.deboCents)
        assertEquals(178100L, dashboard.position.netoCents)
        val compras = dashboard.plan.progress.lines.first()
        assertEquals(5000L, compras.capCents)
        assertEquals(10000L, dashboard.plan.progress.lines[1].capCents)
        assertEquals(5000L, compras.paceCents)
        assertEquals(10000L, dashboard.plan.progress.lines[1].paceCents)
    }

    /** The value at a nullable path together with its row's OTHER figure, so one variant can assert both. */
    private fun pairOf(body: FinanzasDashboard, path: String): Pair<Any?, Any?> = when (path) {
        "debts.items[].outstandingCents" -> body.debts.items.first().outstandingCents to body.debts.items.first().installmentCents
        "cards[].declaredDebtCents" -> body.cards.single().declaredDebtCents to body.cards.single().statementBalanceCents
        "cards[].statementBalanceCents" -> body.cards.single().statementBalanceCents to body.cards.single().declaredDebtCents
        "cards[].evidenceDifferenceCents" -> body.cards.single().evidenceDifferenceCents to body.cards.single().statementBalanceCents
        "cards[].note" -> body.cards.single().note to body.cards.single().declaredDebtCents
        else -> throw IllegalArgumentException("not a path of this table: $path")
    }

    @Test fun theFiveNullablePathsNoSampleAnswersNullAreNullWhenTheBytesSayNothingAndTheirOwnValueWhenTheyDoNot() {
        // M1 of the independent verifier: five of the eleven nullable paths are null in no sample, so a decoder that defaulted
        // them to `0` (or `""`) passed every test that only asked «did this load». Each one is now answered explicit JSON
        // `null`, then absent, then with a real value — and the row's OTHER figure is asserted beside it, so a decoder reading
        // a sibling into the field dies here too. Built in memory from the sample; the fixture itself is never edited.
        val sibling = mapOf( // dashboard.json's own values, which no variant touches
            "debts.items[].outstandingCents" to 9000L,
            "cards[].declaredDebtCents" to -30000L,
            "cards[].statementBalanceCents" to 60000L,
            "cards[].evidenceDifferenceCents" to -30000L,
            "cards[].note" to 60000L,
        )
        val real = mapOf(
            "debts.items[].outstandingCents" to 91234L,
            "cards[].declaredDebtCents" to 61234L,
            "cards[].statementBalanceCents" to -31234L,
            "cards[].evidenceDifferenceCents" to 31234L,
            "cards[].note" to "una nota de ejemplo",
        )
        assertEquals("one row per path this test proves", sibling.size, real.size)
        val sample = dashboard()
        for (path in sibling.keys) {
            val asAnswered = pairOf(sample, path)
            assertNotNull("$path is a real value in dashboard.json, which is why the samples never prove its null", asAnswered.first)
            assertEquals("$path: the figure asserted beside it is the sample's own", sibling[path], asAnswered.second)
            val explicitNull = pairOf(decoded(changed("dashboard.json", path, JSONObject.NULL)), path)
            assertNull("$path as an explicit JSON null is `null`, never 0 and never \"\"", explicitNull.first)
            assertEquals("$path: its row's other figure is untouched by the null", sibling[path], explicitNull.second)
            val absent = pairOf(decoded(without("dashboard.json", path)), path)
            assertNull("$path absent is the same nothing the bytes said", absent.first)
            assertEquals("$path: its row's other figure is untouched by the absence", sibling[path], absent.second)
            val present = pairOf(decoded(changed("dashboard.json", path, real.getValue(path))), path)
            assertEquals("$path with a real value decodes to that value, so «always null» dies too", real[path], present.first)
            assertEquals("$path: its row's other figure is still its own", sibling[path], present.second)
        }
    }

    /** One total of the tree, the variant that makes it disagree with its rows, and the rows it must not be summed from. */
    private class Total(
        val path: String,
        val edit: (JSONObject) -> Unit,
        val read: (FinanzasDashboard) -> Long,
        val expected: Long,
        val rows: (FinanzasDashboard) -> List<Long>,
    )

    @Test fun everyTotalIsTheAnswersOwnFigureAndNeverOneThisDecoderSumsFromItsOwnRows() {
        // M2 of the independent verifier: in every sample each total happens to equal the sum of its parts, so a decoder that
        // computed it from the rows (with the key still required) passed the suite. Each variant answers a total that
        // DISAGREES with its own rows — by one cent, one of them negative — and the rows must stay what the answer carries.
        val totals = listOf(
            Total(
                "categories.totalCents",
                { data -> data.getJSONObject("categories").put("totalCents", 104235L) },
                { it.categories.totalCents },
                104235L,
                { it.categories.lines.map { line -> line.amountCents } },
            ),
            Total(
                "debts.totalOutstandingCents",
                { data -> data.getJSONObject("debts").put("totalOutstandingCents", 245001L) },
                { it.debts.totalOutstandingCents },
                245001L,
                { it.debts.items.mapNotNull { debt -> debt.outstandingCents } },
            ),
            Total(
                "debts.monthlyInstallmentsCents",
                { data -> data.getJSONObject("debts").put("monthlyInstallmentsCents", 13501L) },
                { it.debts.monthlyInstallmentsCents },
                13501L,
                { it.debts.items.mapNotNull { debt -> debt.installmentCents } },
            ),
            Total(
                "cashflow.netCents",
                { data -> data.getJSONArray("cashflow").getJSONObject(0).put("netCents", -210900L) },
                { it.cashflow.first().netCents },
                -210900L,
                { it.cashflow.first().let { row -> listOf(row.incomeCents, row.expenseCents) } },
            ),
            Total(
                "position.netoCents",
                { data -> data.getJSONObject("position").put("netoCents", 178101L) },
                { it.position.netoCents },
                178101L,
                { it.position.let { row -> listOf(row.tengoCents, row.deboCents) } },
            ),
        )
        val sample = dashboard()
        for (total in totals) {
            val variant = decoded(patched(edit = total.edit))
            assertEquals("${total.path}: the total is the answer's own figure", total.expected, total.read(variant))
            assertEquals("${total.path}: the rows of the same answer are untouched", total.rows(sample), total.rows(variant))
        }
        // And why the sample alone could never prove it: every one of these totals is exactly its parts, cent for cent.
        assertEquals("the sample's category total is the sum of its own lines", 104234L, sample.categories.lines.sumOf { it.amountCents })
        assertEquals("the sample's debt total is the sum of its own outstanding figures", 245000L, sample.debts.items.sumOf { it.outstandingCents ?: 0L })
        assertEquals("the sample's cashflow net is income - expense", 210900L, sample.cashflow.first().let { it.incomeCents - it.expenseCents })
        assertEquals("the sample's neto is tengo - debo", 178100L, sample.position.tengoCents - sample.position.deboCents)
    }

    @Test fun everyPairOfSiblingsTheSamplesAnswerWithTheSameFigureIsReadFromItsOwnKey() {
        // M3 of the independent verifier: the samples answer many sibling figures with the SAME number (two 120000s, two
        // 10000s, two zeros, two empty lists), so a decoder that read one sibling for the other passed on the bytes alone.
        // ONE variant gives every one of those pairs a DISTINCT, non-zero value — a negative where the field is signed — and
        // each value must land in its own field. Built in memory; the fixtures stay byte-equal copies.
        val variant = decoded(
            patched { data ->
                val plan = data.getJSONObject("plan")
                plan.put("goalCents", 121001L)
                plan.put("reservedCents", 120002L)
                val months = plan.getJSONArray("months")
                for (i in 0 until months.length()) {
                    val month = months.getJSONObject(i)
                    month.put("metaCents", 1001L + i)
                    month.put("reservedCents", 2002L + i)
                    month.put("roomCents", -3003L - i) // signed: the sample carries -2000 here
                    month.put("freeBeforeSpendingCents", 4004L + i)
                }
                val progress = plan.getJSONObject("progress")
                val lines = progress.getJSONArray("lines")
                for (i in 0 until lines.length()) {
                    val line = lines.getJSONObject(i)
                    line.put("capCents", 5101L + 1000L * i)
                    line.put("paceCents", 5202L + 1000L * i)
                    line.put("spentCents", 5303L + 1000L * i) // always 0 in the sample, so a flipped sign needs a figure
                    line.put("overCents", 5404L + 1000L * i)
                }
                progress.getJSONObject("withoutCap").put("spentCents", 7007L)
                val series = data.getJSONArray("series")
                for (i in 0 until series.length()) {
                    val point = series.getJSONObject(i)
                    point.put("expenseCents", 8008L + i)
                    point.put("actualExpenseCents", 9009L + i)
                }
                data.getJSONObject("debts").put("unknownCount", 11L)
                data.getJSONObject("position").put("tengoUnknownCount", 12L)
                data.getJSONObject("position").put("deboUnknownCount", 13L)
                data.getJSONObject("position").put("porPercibirCents", 1401L)
                data.getJSONObject("position").put("porPercibirUnknownCount", 15L)
                data.getJSONObject("dataQuality").put("accountsWithoutBalance", JSONArray().put("Cuenta de ejemplo A"))
                data.getJSONObject("dataQuality").put("partialMonths", JSONArray().put("2026-01").put("2026-02"))
                data.getJSONObject("dataQuality").put("cardsWithoutDeclaredDebt", 16L)
            },
        )
        val plan = variant.plan
        assertEquals("goal and reserved are two figures", 121001L, plan.goalCents)
        assertEquals(120002L, plan.reservedCents)
        for ((i, month) in plan.months.withIndex()) {
            assertEquals("${month.month}: meta is its own key", 1001L + i, month.metaCents)
            assertEquals("${month.month}: reserved is its own key", 2002L + i, month.reservedCents)
            assertEquals("${month.month}: room and freeBeforeSpending are two figures", -3003L - i, month.roomCents)
            assertEquals("${month.month}: freeBeforeSpending keeps its sign", 4004L + i, month.freeBeforeSpendingCents)
        }
        val lines = plan.progress.lines
        assertEquals(listOf(5101L, 6101L), lines.map { it.capCents })
        assertEquals("cap and pace are not swapped", listOf(5202L, 6202L), lines.map { it.paceCents })
        assertEquals(listOf(5303L, 6303L), lines.map { it.spentCents })
        assertEquals("spent and over are not swapped", listOf(5404L, 6404L), lines.map { it.overCents })
        assertEquals("the cap block's own spent figure is its own key", 7007L, plan.progress.withoutCap.spentCents)
        assertEquals(listOf(8008L, 8009L, 8010L, 8011L), variant.series.map { it.expenseCents })
        assertEquals(listOf(9009L, 9010L, 9011L, 9012L), variant.series.map { it.actualExpenseCents })
        assertEquals(11L, variant.debts.unknownCount)
        assertEquals(12L, variant.position.tengoUnknownCount)
        assertEquals(13L, variant.position.deboUnknownCount)
        assertEquals(1401L, variant.position.porPercibirCents)
        assertEquals(15L, variant.position.porPercibirUnknownCount)
        assertEquals(listOf("Cuenta de ejemplo A"), variant.dataQuality.accountsWithoutBalance)
        assertEquals(listOf("2026-01", "2026-02"), variant.dataQuality.partialMonths)
        assertEquals(16L, variant.dataQuality.cardsWithoutDeclaredDebt)
    }
}
