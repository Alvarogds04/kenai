package com.kenai.android.finanzas

import com.kenai.android.core.BaseUrlParse
import com.kenai.android.core.FinanzasAccess
import com.kenai.android.core.FinanzasBaseUrl
import com.kenai.android.core.FinanzasBody
import com.kenai.android.core.FinanzasCategories
import com.kenai.android.core.FinanzasCategory
import com.kenai.android.core.FinanzasClient
import com.kenai.android.core.FinanzasCredentials
import com.kenai.android.core.FinanzasKind
import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.FinanzasMonths
import com.kenai.android.core.FinanzasMovement
import com.kenai.android.core.FinanzasMovements
import com.kenai.android.core.FinanzasRead
import com.kenai.android.core.FinanzasReadResult
import com.kenai.android.core.FinanzasReadTransport
import com.kenai.android.core.FinanzasResponse
import com.kenai.android.core.FinanzasResult
import com.kenai.android.core.FinanzasRowStatus
import com.kenai.android.core.FinanzasToken
import com.kenai.android.core.FinanzasTransport
import com.kenai.android.core.FinanzasUtc
import java.io.File
import java.io.IOException
import java.time.Instant
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The tests' read transport: records the path it was asked for and answers whatever the case builds. It is the only way a
 * test reaches the client, so every assertion below goes through the same door the phone uses.
 */
internal class FakeRead(private val answer: () -> FinanzasResponse) : FinanzasReadTransport {
    var calls = 0
    var path: String? = null
    var credentials: FinanzasCredentials? = null

    override fun get(base: FinanzasBaseUrl, credentials: FinanzasCredentials, path: String): FinanzasResponse {
        calls += 1
        this.path = path
        this.credentials = credentials
        return answer()
    }
}

/**
 * The fixtures of `app/src/test/resources/finanzas/`, read from the classpath (the test source set's resources directory,
 * which no other test of this project used before). All of them are SYNTHETIC end to end: the twelve named `SAMPLES` are the
 * samples of 4 Dec copied byte for byte, and every file the server cannot produce is hand-written and says `sintetico` in
 * its name. Nothing of the owner is in any of them (the guard at the end of `FinanzasReadTest` proves it).
 */
internal object Fixtures {
    val SAMPLES = listOf(
        "movimientos-mes.json",
        "movimientos-mes-sin-filas.json",
        "movimientos-sin-internos.json",
        "meses.json",
        "categorias.json",
        "empty-db-meses.json",
        "empty-db-movimientos.json",
        "plan.json",
        "empty-db-plan.json",
        "dashboard.json",
        "dashboard-sin-datos.json",
        "empty-db-dashboard.json",
    )

    fun text(name: String): String = requireNotNull(javaClass.classLoader?.getResourceAsStream("finanzas/$name")) {
        "no fixture at app/src/test/resources/finanzas/$name"
    }.use { it.readBytes().toString(Charsets.UTF_8) }
}

/** Obviously fake: `fnz_` and 43 `A`. No real token is anywhere in this repository. */
internal fun readCredentials(): FinanzasCredentials = FinanzasCredentials.of(
    FinanzasAccess.parse("a1b2c3d4e5f60718.access", "cfast_" + "b".repeat(48))!!,
    FinanzasToken.parse("fnz_" + "A".repeat(43))!!,
)

internal fun readBase(): FinanzasBaseUrl = (FinanzasBaseUrl.parse("https://finanzas.example") as BaseUrlParse.Accepted).url

/**
 * KN-38 T2a, S1, S2, S3, S5, S9, S10: the three read answers of finanzas decoded from the samples themselves — cents as
 * `Long`, every `null` kept `null`, `total` apart from the rows, the order the bytes carry, an unknown field ignored and an
 * unknown enum value kept as `Unknown(raw)` — plus the month that can never reach the transport unless it is `YYYY-MM`, the
 * `incluirInternos=1` of every movimientos request, and the UTC parser of S5, which no route uses today.
 *
 * Every expectation below is a value READ FROM A FIXTURE, never a figure computed here: this is the place a number is born,
 * so the tests pin the bytes and never recompute them.
 */
class FinanzasReadTest {
    private val credentials = readCredentials()
    private val base = readBase()

    private fun fake(answer: () -> FinanzasResponse) = FakeRead(answer)

    /** The decoded answer of one fixture through the public client, or a failed assertion that says what came back. */
    private fun <T : Any> loaded(body: String, call: (FinanzasRead) -> FinanzasReadResult<T>): T {
        val result = call(FinanzasRead(fake { FinanzasResponse(200, body) }))
        assertTrue("expected a loaded answer, got $result", result is FinanzasReadResult.Loaded)
        return (result as FinanzasReadResult.Loaded<T>).data
    }

    private fun movements(body: String): FinanzasMovements = loaded(body) { it.movimientos(base, credentials, FinanzasMonth.parse("2026-03")!!) }
    private fun months(body: String): FinanzasMonths = loaded(body) { it.meses(base, credentials) }
    private fun categories(body: String): FinanzasCategories = loaded(body) { it.categorias(base, credentials) }

    private enum class Route { MOVIMIENTOS, MESES, CATEGORIAS }

    /** One body through the public client of [route], so what the phone answers is what these tables observe. */
    private fun answer(route: Route, body: String): FinanzasReadResult<*> = when (route) {
        Route.MOVIMIENTOS -> FinanzasRead(fake { FinanzasResponse(200, body) }).movimientos(base, credentials, FinanzasMonth.parse("2026-03")!!)
        Route.MESES -> FinanzasRead(fake { FinanzasResponse(200, body) }).meses(base, credentials)
        Route.CATEGORIAS -> FinanzasRead(fake { FinanzasResponse(200, body) }).categorias(base, credentials)
    }

    /** The fixture with one key removed from its first row: the answer without it, and everything else as the bytes carry it. */
    private fun withoutRowKey(fixture: String, array: String, key: String): String {
        val body = JSONObject(Fixtures.text(fixture))
        body.getJSONObject("data").getJSONArray(array).getJSONObject(0).remove(key)
        return body.toString()
    }

    /** The fixture with one key removed from its `data`: the answer without its array, or without its `total`. */
    private fun withoutDataKey(fixture: String, key: String): String {
        val body = JSONObject(Fixtures.text(fixture))
        body.getJSONObject("data").remove(key)
        return body.toString()
    }

    @Test fun theSevenRowsOfAMonthDecodeExactlyAsTheBytesCarryThem() {
        val answer = movements(Fixtures.text("movimientos-mes.json"))
        assertEquals("the month the server answered", "2026-03", answer.month)
        assertEquals(7L, answer.total)
        // Newest first, and the order is the answer's: nothing is sorted here (S1, S10).
        assertEquals(listOf(16L, 15L, 14L, 13L, 12L, 11L, 10L), answer.movements.map(FinanzasMovement::id))
        assertEquals(
            "the amounts of the bytes, sign included: out is negative, in positive, a traspaso still signed (S10)",
            listOf(-9500L, -15000L, -8500L, -1234L, -50000L, -70000L, 250000L),
            answer.movements.map(FinanzasMovement::amountCents),
        )
        val first = answer.movements.first()
        assertEquals("2026-03-18", first.date)
        assertEquals("Suministro de ejemplo", first.concept)
        assertEquals(423100L, first.balanceCents)
        assertEquals(5L, first.categoryId)
        assertEquals("Suministros", first.categoryName)
        assertEquals(FinanzasKind.Expense, first.categoryKind)
        assertEquals(FinanzasRowStatus.Sugerida, first.status)
        assertFalse(first.isInternal)
        // An uncategorised row keeps its four nulls (README null table) and its own status, without the accent.
        val uncategorised = answer.movements.first { it.id == 13L }
        assertNull(uncategorised.balanceCents)
        assertNull(uncategorised.categoryId)
        assertNull(uncategorised.categoryName)
        assertNull(uncategorised.categoryKind)
        assertEquals(FinanzasRowStatus.SinCategoria, uncategorised.status)
        assertEquals(-1234L, uncategorised.amountCents)
        // The internal row is a traspaso by its two flags, never by its sign: it keeps -50000 as the bytes send it.
        val internal = answer.movements.first { it.id == 12L }
        assertTrue(internal.isInternal)
        assertEquals(FinanzasRowStatus.Interno, internal.status)
        assertEquals(-50000L, internal.amountCents)
        assertNull(internal.balanceCents)
        // A balance is a number on some rows and null on others; nothing is defaulted to 0 (S2).
        assertEquals(listOf(423100L, 432600L, 447600L, null, null, 456100L, 526100L), answer.movements.map(FinanzasMovement::balanceCents))
        val income = answer.movements.first { it.id == 10L }
        assertEquals(FinanzasKind.Income, income.categoryKind)
        assertEquals("Nómina", income.categoryName)
        assertEquals(250000L, income.amountCents)
    }

    @Test fun theSameMonthWithoutInternalsIsTheSameRowsMinusTheInternalOne() {
        val all = movements(Fixtures.text("movimientos-mes.json"))
        val without = movements(Fixtures.text("movimientos-sin-internos.json"))
        assertEquals(6L, without.total)
        assertEquals(6, without.movements.size)
        assertTrue("no internal row survives the filter", without.movements.none(FinanzasMovement::isInternal))
        assertEquals(
            "the internal row is the only difference, and nothing was reconciled: /meses says 6 and the list says 7 (S9)",
            all.movements.filterNot(FinanzasMovement::isInternal),
            without.movements,
        )
    }

    @Test fun aMonthWithNoRowsAndADatabaseWithNoRowsBothSayNothingAndNeitherCarriesAFlag() {
        // S2-der: an empty valid month and a month that never existed are the same bytes, and there is no `noData` to wait
        // for. What the page has to say it with is exactly these two: `movements` empty and `total` 0.
        val emptyMonth = movements(Fixtures.text("movimientos-mes-sin-filas.json"))
        assertEquals("the month is echoed even with no rows", "2099-01", emptyMonth.month)
        assertEquals(0L, emptyMonth.total)
        assertTrue(emptyMonth.movements.isEmpty())
        val emptyDatabase = movements(Fixtures.text("empty-db-movimientos.json"))
        assertNull("no `mes` was asked, so the answer's month is null", emptyDatabase.month)
        assertEquals(0L, emptyDatabase.total)
        assertTrue(emptyDatabase.movements.isEmpty())
        assertTrue("an empty database says it has no months", months(Fixtures.text("empty-db-meses.json")).months.isEmpty())
    }

    @Test fun theTotalIsTheServersFigureAndNeverTheRowsCount() {
        // The hand-written fixture: the server cannot produce `total` > rows (no cap, no pagination, S3-der), and the
        // guard «hay más» lives off exactly this difference, so a decoder that derives `total` from `movements.size` fails.
        val answer = movements(Fixtures.text("movimientos-total-mayor-que-filas-sintetico.json"))
        assertEquals(42L, answer.total)
        assertEquals(2, answer.movements.size)
    }

    @Test fun theFourMonthsKeepTheMagnitudesTheNetAndTheOrderOfTheBytes() {
        val answer = months(Fixtures.text("meses.json"))
        assertEquals(listOf("2026-04", "2026-03", "2026-02", "2026-01"), answer.months.map { it.month })
        val march = answer.months.first { it.month == "2026-03" }
        assertEquals(6L, march.count)
        assertEquals("an income is a positive magnitude as answered", 250000L, march.incomeCents)
        assertEquals("an expense is a positive magnitude, never the -104234 the five rows sum to (S10)", 104234L, march.expenseCents)
        assertEquals("net = income - expense, and it may be negative", 145766L, march.netCents)
        assertEquals(1L, march.pending)
        // A month that holds only internal rows is LISTED with count 0, not dropped: the app never hides it (S9).
        val internalsOnly = answer.months.first { it.month == "2026-04" }
        assertEquals(0L, internalsOnly.count)
        assertEquals(0L, internalsOnly.expenseCents)
        assertEquals(0L, internalsOnly.netCents)
    }

    @Test fun theCategoriesDecodeWithTheirAccentedNamesAndTheFourKinds() {
        val answer = categories(Fixtures.text("categorias.json"))
        assertEquals(19, answer.categories.size)
        assertEquals(FinanzasCategory(14L, "Bizum/Transferencias a terceros", FinanzasKind.Transfer), answer.categories.first())
        assertEquals(listOf(14L, 12L, 9L, 18L, 10L, 13L, 17L, 15L, 7L, 16L, 2L, 8L, 19L, 5L, 1L, 6L, 3L, 11L, 4L), answer.categories.map(FinanzasCategory::id))
        assertEquals(
            "the four kinds of the bytes and nothing invented",
            setOf(FinanzasKind.Expense, FinanzasKind.Income, FinanzasKind.Transfer, FinanzasKind.Investment),
            answer.categories.map(FinanzasCategory::kind).toSet(),
        )
        // «Sin categoría» is a NAME with an accent; the movement `status` is `sin categoria` without one. Two things.
        assertEquals(FinanzasCategory(19L, "Sin categoría", FinanzasKind.Expense), answer.categories.first { it.id == 19L })
        assertEquals(FinanzasCategory(15L, "Nómina", FinanzasKind.Income), answer.categories.first { it.id == 15L })
    }

    @Test fun anUnknownFieldIsIgnoredAndAnUnknownEnumValueIsKeptInsteadOfDefaultedOrCrashed() {
        // S5: the rule is additive — a key this build does not know is not read, and a value it does not know is KEPT as it
        // arrived (so a page can say «desconocido» about it) instead of being defaulted to the first case or thrown away.
        val body = """
            {"ok":true,"data":{"month":"2026-03","total":1,"currency":"EUR","future":{"nested":[1,2]},"movements":[
              {"id":1,"date":"2026-03-01","bank":"Banco Ejemplo","accountName":"Cuenta corriente de ejemplo","accountKind":"cuenta",
               "concept":"Compra de ejemplo 1","amountCents":-1234,"balanceCents":null,"categoryId":null,"categoryName":null,
               "categoryKind":"savings","status":"revisada","isInternal":false,"groupKey":"compra de ejemplo","recurring":true}]}}
        """.trimIndent()
        val answer = movements(body)
        assertEquals("2026-03", answer.month)
        assertEquals(1L, answer.total)
        val row = answer.movements.single()
        assertEquals(FinanzasRowStatus.Unknown("revisada"), row.status)
        assertEquals(FinanzasKind.Unknown("savings"), row.categoryKind)
        assertNull(row.balanceCents)
        // The same rule on the other two routes: an unknown kind is kept, an extra key is ignored.
        val unknownKind = categories("""{"ok":true,"data":{"categories":[{"id":1,"name":"Ocio","kind":"savings","colour":"red"}]}}""")
        assertEquals(FinanzasCategory(1L, "Ocio", FinanzasKind.Unknown("savings")), unknownKind.categories.single())
        assertTrue(months("""{"ok":true,"data":{"months":[],"next":"2025-12"}}""").months.isEmpty())
    }

    @Test fun aMissingFigureIsNotUnderstoodAndNeverAZero() {
        // A row without its figure, an answer without its `total`, a month without its expense and an envelope whose `ok` is
        // not the JSON boolean true are not answers this app reads: nothing is defaulted to 0 anywhere (S2, advisory F).
        val withoutAmount = """{"ok":true,"data":{"month":"2026-03","total":1,"movements":[{"id":1,"date":"2026-03-01","concept":"Compra de ejemplo 1","status":"confirmada","isInternal":false}]}}"""
        val withoutTotal = """{"ok":true,"data":{"month":"2026-03","movements":[]}}"""
        val cases = listOf(
            "no amountCents" to (withoutAmount to FinanzasReadResult.NotUnderstood),
            "no total" to (withoutTotal to FinanzasReadResult.NotUnderstood),
            "ok as a string" to ("""{"ok":"true","data":{"month":"2026-03","total":0,"movements":[]}}""" to FinanzasReadResult.NotUnderstood),
            "not JSON at all" to ("<html>gateway</html>" to FinanzasReadResult.NotUnderstood),
            "ok true and no data" to ("""{"ok":true}""" to FinanzasReadResult.NotUnderstood),
        )
        for ((name, row) in cases) {
            val (body, expected) = row
            assertEquals(name, expected, FinanzasRead(fake { FinanzasResponse(200, body) }).movimientos(base, credentials, FinanzasMonth.parse("2026-03")!!))
        }
        assertEquals(
            "a month without its expense is not a zero expense",
            FinanzasReadResult.NotUnderstood,
            FinanzasRead(fake { FinanzasResponse(200, """{"ok":true,"data":{"months":[{"month":"2026-03","count":1,"incomeCents":1,"netCents":0,"pending":0}]}}""") })
                .meses(base, credentials),
        )
        assertEquals(
            "a category without its kind is not defaulted to the first one",
            FinanzasReadResult.NotUnderstood,
            FinanzasRead(fake { FinanzasResponse(200, """{"ok":true,"data":{"categories":[{"id":1,"name":"Ocio"}]}}""") })
                .categorias(base, credentials),
        )
    }

    @Test fun everyRequiredValueOfEveryAnswerAndRowIsRequiredAndItsAbsenceIsNeverAZeroOrALoadedAnswer() {
        // The list is taken from `core/FinanzasReadModels.kt` — the decoder's `?: return null` lines — and not from the prose:
        // a movement row requires `id, date, concept, amountCents, status, isInternal`; a `/meses` row requires `month, count,
        // incomeCents, expenseCents, netCents, pending`; a `/categorias` row requires `id, name, kind`; and an answer requires
        // its array (`movements`, `months`, `categories`) plus `total` on `/movimientos`. For each one the key is removed from a
        // REAL fixture row (or from the answer's `data`) and the whole answer must be `NotUnderstood` — never `Loaded`, never a
        // figure the app invented, never a zero. The surviving mutations the verifier counted all live here.
        val required = mapOf(
            Route.MOVIMIENTOS to Triple("movimientos-mes.json", "movements", listOf("id", "date", "concept", "amountCents", "status", "isInternal")),
            Route.MESES to Triple("meses.json", "months", listOf("month", "count", "incomeCents", "expenseCents", "netCents", "pending")),
            Route.CATEGORIAS to Triple("categorias.json", "categories", listOf("id", "name", "kind")),
        )
        for ((route, spec) in required) {
            val (fixture, array, keys) = spec
            assertTrue("$fixture with everything present is a loaded answer", answer(route, Fixtures.text(fixture)) is FinanzasReadResult.Loaded)
            for (key in keys) {
                assertEquals("$route row without its required `$key`", FinanzasReadResult.NotUnderstood, answer(route, withoutRowKey(fixture, array, key)))
            }
        }
        assertEquals("movimientos without its `movements`, the rows are not an empty list", FinanzasReadResult.NotUnderstood, answer(Route.MOVIMIENTOS, withoutDataKey("movimientos-mes.json", "movements")))
        assertEquals("movimientos without its `total`, the figure is not invented from the rows", FinanzasReadResult.NotUnderstood, answer(Route.MOVIMIENTOS, withoutDataKey("movimientos-mes.json", "total")))
        assertEquals("meses without its `months`", FinanzasReadResult.NotUnderstood, answer(Route.MESES, withoutDataKey("meses.json", "months")))
        assertEquals("categorias without its `categories`", FinanzasReadResult.NotUnderstood, answer(Route.CATEGORIAS, withoutDataKey("categorias.json", "categories")))
        // The contrast, so the list is the code's and not a guess: the values the decoder reads as optional stay optional, and
        // removing one still loads. This is what keeps the table above from being satisfied by refusing every answer.
        for (key in listOf("bank", "accountName", "accountKind", "balanceCents", "categoryId", "categoryName", "categoryKind", "groupKey")) {
            assertTrue("a row without the optional `$key` still loads", answer(Route.MOVIMIENTOS, withoutRowKey("movimientos-mes.json", "movements", key)) is FinanzasReadResult.Loaded)
        }
        assertTrue("the answer's own `month` is optional: `empty-db-movimientos.json` answers null", answer(Route.MOVIMIENTOS, withoutDataKey("movimientos-mes.json", "month")) is FinanzasReadResult.Loaded)
    }

    @Test fun anOptionalValueOfTheWrongTypeIsNotUnderstoodWhileAnExplicitNullStillLoads() {
        // R3-001: an optional field has THREE cases and they stay three. Absent (where the README's null table allows it) and
        // JSON `null` both mean «the answer says nothing» (S2); the contract's type is that value; and a present, non-null
        // value of any OTHER type is not absence — it is an answer this app does not understand, and reading it as `null`
        // would make malformed financial data indistinguishable from «sin saldo» or «sin categoría».
        fun body(optionals: String) = """{"ok":true,"data":{"month":"2026-03","total":1,"movements":[{"id":1,"date":"2026-03-01","concept":"Compra de ejemplo 1","amountCents":-1234,"status":"confirmada","isInternal":false$optionals}]}}"""
        fun result(optionals: String) = FinanzasRead(fake { FinanzasResponse(200, body(optionals)) }).movimientos(base, credentials, FinanzasMonth.parse("2026-03")!!)
        val explicitNulls = result(""","bank":null,"accountName":null,"accountKind":null,"balanceCents":null,"categoryId":null,"categoryName":null,"categoryKind":null,"groupKey":null""")
        assertTrue("a JSON null is a null value, not a wrong type: $explicitNulls", explicitNulls is FinanzasReadResult.Loaded)
        val nullRow = (explicitNulls as FinanzasReadResult.Loaded<FinanzasMovements>).data.movements.single()
        assertNull(nullRow.balanceCents)
        assertNull(nullRow.categoryId)
        assertNull(nullRow.categoryName)
        assertNull(nullRow.categoryKind)
        // An absent key stays allowed exactly as it is today: this fix refuses a wrong value, it does not make absence strict.
        val absent = result("")
        assertTrue("an absent optional key still loads: $absent", absent is FinanzasReadResult.Loaded)
        assertNull((absent as FinanzasReadResult.Loaded<FinanzasMovements>).data.movements.single().balanceCents)
        // Every optional field of a row, with the wrong types these bytes could carry: a string for a number, a float for an
        // integer, a number or a boolean for a string, an object and an array.
        val wrongTypes = mapOf(
            "bank" to listOf("1234", "true", "{\"extra\":1}", "[]"),
            "accountName" to listOf("1234", "{}"),
            "accountKind" to listOf("1234", "[]"),
            "balanceCents" to listOf("\"423100\"", "423100.5", "true", "{}", "[]"),
            "categoryId" to listOf("\"5\"", "5.5", "true", "{}"),
            "categoryName" to listOf("15", "false"),
            "categoryKind" to listOf("1", "[]"),
            "groupKey" to listOf("12", "{}"),
        )
        for ((field, values) in wrongTypes) {
            for (value in values) assertEquals("«$field»: $value is not the type the contract spells", FinanzasReadResult.NotUnderstood, result(""","$field":$value"""))
        }
        // The answer's own `month` is optional too (`empty-db-movimientos.json` answers `null`): a number is no month.
        assertEquals(
            "the answer's month is a string or null, never a number",
            FinanzasReadResult.NotUnderstood,
            FinanzasRead(fake { FinanzasResponse(200, """{"ok":true,"data":{"month":202603,"total":0,"movements":[]}}""") }).movimientos(base, credentials, FinanzasMonth.parse("2026-03")!!),
        )
    }

    @Test fun onlyACalendarMonthInTheContractsShapeCanEverReachTheTransport() {
        // S11: `mes` is validated as YYYY-MM BEFORE it is appended, so a month that is not one is never sent. The typed
        // value class means no caller can hold an invalid one, and the String door refuses to answer with a call. Year 0000 is
        // not a real year of the contract, so it is refused too (R3-002); every other four-digit year is not this type's to
        // judge (1999 and 2100 are accepted below).
        //
        // The last five shapes are the on-device doubt: `\d` is ASCII on the JVM but matches non-ASCII digits on Android's ICU
        // regex, so a full-width `２０２６-０３` (both fields), `２０２６-03` (year only) and `2026-０３` (month only), an Arabic-Indic
        // `٢٠٢٦-٠٣` and a non-breaking hyphen must be refused by the shape itself. A RED is impossible on the JVM (Java's `\d`
        // never matched them), so on this machine they only prove that nothing is sent; the stricter engine is where the
        // `[0-9]` shape is what refuses them.
        for (typed in listOf("", "2026-3", "2026-13", "2026-00", "26-03", "2026-03-01", " 2026-03", "2026-03\n", "2026/03", "mes", "0000-01", "0000-12", "２０２６-０３", "２０２６-03", "2026-０３", "٢٠٢٦-٠٣", "2026‑03")) {
            assertNull("«$typed» is not a calendar month", FinanzasMonth.parse(typed))
            val transport = fake { FinanzasResponse(200, Fixtures.text("movimientos-mes.json")) }
            assertEquals("«$typed» never reaches the wire", FinanzasReadResult.BadMonth, FinanzasRead(transport).movimientos(base, credentials, typed))
            assertEquals("and nothing was called for «$typed»", 0, transport.calls)
        }
        for (typed in listOf("2026-03", "2026-01", "2026-12", "2099-01", "1999-05", "2100-01")) assertEquals(typed, FinanzasMonth.parse(typed)?.value)
    }

    @Test fun everyMovementsReadCarriesTheInternalFlagAndNothingElseIsAsked() {
        // Q9: `incluirInternos` defaults to true on the server, so the app sends it explicitly and the row set never depends
        // on a default. One read per call: no retry, no loop, no limit, no cursor, no currency (S8).
        val transport = fake { FinanzasResponse(200, Fixtures.text("movimientos-mes.json")) }
        val read = FinanzasRead(transport)
        read.movimientos(base, credentials, FinanzasMonth.parse("2026-03")!!)
        assertEquals("/api/v1/movimientos?mes=2026-03&incluirInternos=1", transport.path)
        assertEquals("one call, no retry (S8)", 1, transport.calls)
        assertEquals(credentials, transport.credentials)
        read.meses(base, credentials)
        assertEquals("/api/v1/meses", transport.path)
        read.categorias(base, credentials)
        assertEquals("/api/v1/categorias", transport.path)
        assertEquals(3, transport.calls)
    }

    @Test fun aTimestampIsReadAsUtcAndNoRouteReadsOne() {
        // S5: the contract's clock is UTC `YYYY-MM-DD HH:MM:SS`. No sample carries one (S5-der), so the parser exists for the
        // day one arrives and nothing else reads it.
        assertEquals(Instant.parse("2026-03-18T10:00:00Z"), FinanzasUtc.instant("2026-03-18 10:00:00"))
        assertEquals(Instant.parse("2026-12-31T23:59:59Z"), FinanzasUtc.instant("2026-12-31 23:59:59"))
        for (raw in listOf("", "2026-03-18", "2026-03-18T10:00:00", "2026-03-18 10:00", "2026-03-18 10:00:00Z", "2026-03-18 10:00:00+02:00", "2026-02-30 10:00:00", "2026-03-18 25:00:00", "ayer")) {
            assertNull("«$raw» is not the contract's timestamp", FinanzasUtc.instant(raw))
        }
        // And nothing of the three answers is a time: no data class of this unit holds one.
        val types = listOf(FinanzasMovements::class.java, FinanzasMovement::class.java, FinanzasMonths::class.java, FinanzasCategory::class.java)
        assertEquals(emptyList<String>(), types.filter { type -> type.declaredFields.any { it.type == Instant::class.java } }.map { it.simpleName })
    }

    @Test fun noAnswerIsOfflineAndTheReadIsNotRepeated() {
        val transport = fake { throw IOException("timeout") }
        assertEquals(FinanzasReadResult.Offline, FinanzasRead(transport).movimientos(base, credentials, FinanzasMonth.parse("2026-03")!!))
        assertEquals("one call, no retry", 1, transport.calls)
        assertEquals(FinanzasReadResult.Offline, FinanzasRead(fake { throw IllegalArgumentException("port") }).meses(base, credentials))
    }

    @Test fun theTransportAppliesTheHeadersInOnePlaceSoTheReadCallsCannotSkipThem() {
        // Item 3: the read calls are the SAME request the version call already made. The transport builds the credential
        // headers and applies them in exactly one statement and opens exactly one connection, which both halves go through
        // by calling the same private exchange: a second place would fail here before it could exist.
        val source = File("src/main/kotlin/com/kenai/android/app/FinanzasHttpsTransport.kt").readText()
        assertEquals("one place applies the headers", 1, Regex("setRequestProperty\\(").findAll(source).count())
        assertEquals("one place opens the connection", 1, Regex("openConnection\\(").findAll(source).count())
        assertEquals("the one reader, its declaration and the two halves that call it", 3, Regex("exchange\\(").findAll(source).count())
    }

    @Test fun aWholeMonthOfThreeHundredKilobytesStillLoads() {
        // The verifier's measurement: a mounted row is ~490 bytes, so ~130-190 movements of one month already pass the 64 KiB
        // cap the version call has and the month would read «no se entiende». A read has its own cap of 1 MiB.
        val body = bigMovements(300_000)
        assertTrue("the body really is over the version call's cap", body.toByteArray(Charsets.UTF_8).size > FinanzasBody.MAX_BYTES)
        val result = FinanzasRead(fake { FinanzasResponse(200, body) }).movimientos(base, credentials, FinanzasMonth.parse("2026-03")!!)
        assertTrue("a month that really answers must load: $result", result is FinanzasReadResult.Loaded)
        assertTrue("and every row of it arrives", (result as FinanzasReadResult.Loaded<FinanzasMovements>).data.movements.size > 500)
        // The version call is untouched: its own 64 KiB cap still refuses the same body, so the read cap was not a global rise.
        assertEquals(
            "the version call keeps its own cap",
            FinanzasResult.Unreadable,
            FinanzasClient(FinanzasTransport { _, _ -> FinanzasResponse(200, body) }).version(base, credentials),
        )
    }

    @Test fun aReadBodyOverOneMebibyteIsRefusedAndTheReaderStopsAtTheCapInsteadOfReadingItAll() {
        assertEquals("the read calls get their own named cap", 1_048_576, FinanzasBody.MAX_READ_BYTES)
        val over = bigMovements(1_100_000)
        assertTrue("the body really is over the read cap", over.toByteArray(Charsets.UTF_8).size > FinanzasBody.MAX_READ_BYTES)
        assertEquals(
            "an answer over the read cap is not an answer this app reads, and never a truncated one",
            FinanzasReadResult.NotUnderstood,
            FinanzasRead(fake { FinanzasResponse(200, over) }).movimientos(base, credentials, FinanzasMonth.parse("2026-03")!!),
        )
        // The reader refuses it as it arrives: at the cap, not at the end.
        val whole = ByteArray(FinanzasBody.MAX_READ_BYTES * 3) { ' '.code.toByte() }
        val counted = CountingInput(whole)
        assertNull("over the read cap is no body at all, never a truncated one", FinanzasBody.read(counted, maxBytes = FinanzasBody.MAX_READ_BYTES))
        assertTrue("it stopped at the cap, not at the end: read ${counted.read} of ${whole.size}", counted.read < whole.size && counted.read <= FinanzasBody.MAX_READ_BYTES + 64 * 1024)
        // And the version call's own cap is byte-identical to what it was.
        assertEquals(64 * 1024, FinanzasBody.MAX_BYTES)
        assertNull("the version call still refuses over its own cap", FinanzasBody.read(CountingInput(whole)))
        // The phone's transport is the one place a socket is read, and it is wired to the two caps above: the read exchange
        // carries the 1 MiB one, the version exchange the 64 KiB one, and the reader is given the one of its own call.
        val source = File("src/main/kotlin/com/kenai/android/app/FinanzasHttpsTransport.kt").readText()
        assertTrue("the read exchange carries the 1 MiB cap", source.contains("exchange(FinanzasReadPath.address(base, path), credentials, READ_MAX_BYTES)"))
        assertTrue("the version exchange carries the 64 KiB cap", source.contains("exchange(FinanzasRequest.url(base), credentials, FinanzasBody.MAX_BYTES)"))
        assertTrue("and the reader is given the cap of its own call", source.contains("FinanzasBody.read(it, maxBytes = maxBytes)"))
    }

    /** A valid `/movimientos` answer of at least [bytes] bytes: ordinary synthetic rows, the shape the server really answers. */
    private fun bigMovements(bytes: Int): String {
        val rows = StringBuilder()
        var id = 0L
        while (rows.length < bytes) {
            if (id > 0) rows.append(',')
            rows.append("""{"id":$id,"date":"2026-03-01","bank":"Banco Ejemplo","accountName":"Cuenta corriente de ejemplo","accountKind":"cuenta","concept":"Compra de ejemplo $id","amountCents":-1234,"balanceCents":423100,"categoryId":5,"categoryName":"Suministros","categoryKind":"expense","status":"confirmada","isInternal":false,"groupKey":"compra de ejemplo"}""")
            id += 1
        }
        return """{"ok":true,"data":{"month":"2026-03","total":$id,"movements":[$rows]}}"""
    }

    @Test fun everyFixtureIsSyntheticAndTheHandWrittenOnesSaySo() {
        // The folder's own rule, applied to Kenai (see `resources/finanzas/README.md`): the samples' seven files, byte for
        // byte, plus the hand-written ones the server cannot produce, labelled `sintetico`. Nothing of the owner is in any of
        // them, so a future fixture that pastes a real amount, a real merchant or a token fails here.
        val dir = File("src/test/resources/finanzas")
        val names = dir.list()!!.sorted()
        val handWritten = listOf(
            "movimientos-total-mayor-que-filas-sintetico.json",
            "error-400-mes-sintetico.json",
            "error-401-unauthorized-sintetico.json",
            "error-403-access-sintetico.html",
            "error-404-no-encontrado-sintetico.json",
            "error-429-rate-limited-sintetico.json",
            "error-429-too-many-requests-sintetico.txt",
            "error-500-internal-error-sintetico.json",
            "error-502-bad-gateway-sintetico.html",
            "error-503-database-busy-sintetico.json",
            "error-503-tokens-busy-sintetico.json",
            "plan-respuestas-sintetico.json",
        )
        assertEquals("the folder is the samples plus what was hand-written, and nothing else", (Fixtures.SAMPLES + handWritten + "README.md").sorted(), names)
        for (name in handWritten) assertTrue("$name says it is hand-written", name.contains("sintetico"))
        for (name in names) {
            val text = File(dir, name).readText()
            assertFalse("$name holds a token", Regex("""fnz_[A-Za-z0-9_-]{20,}|cfast_[A-Za-z0-9_-]{20,}""").containsMatchIn(text))
            assertFalse("$name holds an address or a contact", text.contains("http") || text.contains("@"))
            assertFalse("$name holds a card or an account number", Regex("""\d{16,}""").containsMatchIn(text))
        }
        // And every row of a movements fixture is the samples' own synthetic vocabulary.
        for (name in listOf("movimientos-mes.json", "movimientos-sin-internos.json", "movimientos-total-mayor-que-filas-sintetico.json")) {
            val rows = JSONObject(Fixtures.text(name)).getJSONObject("data").getJSONArray("movements")
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                assertEquals("$name row $i is synthetic", "Banco Ejemplo", row.getString("bank"))
                assertTrue("$name row $i is synthetic", row.getString("concept").contains("ejemplo"))
            }
        }
    }

    /** An [InputStream] that counts how much it was asked for: the proof that a cap stops before the end of a body. */
    private class CountingInput(private val bytes: ByteArray) : java.io.InputStream() {
        var read = 0
            private set

        override fun read(): Int = if (read < bytes.size) bytes[read++].toInt() else -1

        override fun read(into: ByteArray, offset: Int, length: Int): Int {
            if (read >= bytes.size) return -1
            val count = minOf(length, bytes.size - read)
            bytes.copyInto(into, offset, read, read + count)
            read += count
            return count
        }
    }
}
