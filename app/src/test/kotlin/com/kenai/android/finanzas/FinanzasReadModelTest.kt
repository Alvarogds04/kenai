package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasAnswer
import com.kenai.android.core.FinanzasBaseUrl
import com.kenai.android.core.FinanzasCredentials
import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasRead
import com.kenai.android.core.FinanzasReadModel
import com.kenai.android.core.FinanzasReadResult
import com.kenai.android.core.FinanzasReadState
import com.kenai.android.core.FinanzasReadTransport
import com.kenai.android.core.FinanzasResponse
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * KN-38 T3 (S2, S3, S7, S8): the Android-free read model of one finanzas page, off a device. The transport, the two
 * executors, the credentials and the publisher are parameters, so every state, every cause, every thread and every race is
 * observable here — and the answers are the SYNTHETIC fixtures T2a and T2b already copied (`Fixtures`, `FinanzasReadTest`).
 *
 * Two facts this file pins beyond the states: the figures are the client's own decoded answer (nothing is recomputed, no
 * `total` is defaulted and no empty page is invented), and nothing of the answer is ever written anywhere — the model has no
 * store, no file and no clock, which is asserted by construction and by reading its own source (Q8).
 */
class FinanzasReadModelTest {
    private val march = FinanzasMonth.parse("2026-03")!!
    private val april = FinanzasMonth.parse("2026-04")!!

    /** Runs the model's work where it is asked from: the tests that are not about threads. */
    private val direct = Executor { it.run() }

    /** One thread per task, so the test's own thread can call the model while a read is in flight. */
    private val threaded = Executor { task -> Thread(task, "readmodel-test-io").start() }

    private val started = CountDownLatch(1)
    private val gate = CountDownLatch(1)

    private fun held(answer: (String) -> FinanzasResponse) =
        FakeTransport(answer).apply { gate = this@FinanzasReadModelTest.gate; started = this@FinanzasReadModelTest.started }

    private fun inFlight(transport: FakeTransport, publish: (FinanzasReadState) -> Unit = {}) =
        model(FinanzasPage.MOVIMIENTOS, transport, io = threaded, publish = publish)
            .also { it.enter(march); assertTrue("the read is running", started.await(2, TimeUnit.SECONDS)) }

    private fun release(model: FinanzasReadModel) { gate.countDown(); await(model) { it is FinanzasReadState.Loaded } }

    private fun path(month: String) = "/api/v1/movimientos?mes=$month&incluirInternos=1"

    private fun body(name: String) = FinanzasResponse(200, Fixtures.text(name))

    /**
     * An executor whose tasks the test runs, one at a time and in the order the test chooses: the only way to make a
     * slower answer overtake a newer one and see what the model does with it.
     */
    private class Queue : Executor {
        val tasks = ArrayDeque<Runnable>()
        override fun execute(command: Runnable) {
            tasks += command
        }

        fun takeAll(): List<Runnable> = tasks.toList().also { tasks.clear() }

        fun run(index: Int) = tasks.removeAt(index).run()

        fun runAll() {
            while (tasks.isNotEmpty()) tasks.removeFirst().run()
        }
    }

    /** The one door a test reaches finanzas by: it records the path it was asked for and answers what the case builds. */
    private class FakeTransport(private val answer: (String) -> FinanzasResponse) : FinanzasReadTransport {
        var calls = 0
        val paths = CopyOnWriteArrayList<String>()
        var seen: FinanzasCredentials? = null
        var started: CountDownLatch? = null
        var gate: CountDownLatch? = null

        override fun get(base: FinanzasBaseUrl, credentials: FinanzasCredentials, path: String): FinanzasResponse {
            calls += 1
            paths += path
            seen = credentials
            started?.countDown()
            gate?.let { it.await(2, TimeUnit.SECONDS) }
            return answer(path)
        }

        /** The last path the client asked for: the query it carries is the whole proof of which route was read. */
        val lastPath: String get() = paths.last()
    }

    private fun model(
        page: FinanzasPage,
        transport: FinanzasReadTransport = FakeTransport { body("movimientos-mes.json") },
        io: Executor = direct,
        ui: Executor = direct,
        credentials: () -> FinanzasCredentials? = { readCredentials() },
        publish: (FinanzasReadState) -> Unit = {},
    ) = FinanzasReadModel(page, FinanzasRead(transport), credentials, io, ui, publish)

    private fun await(model: FinanzasReadModel, what: (FinanzasReadState) -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < deadline) {
            if (what(model.state())) return
            Thread.sleep(5)
        }
        fail("the page never answered: ${model.state()}")
    }

    /** A hand-written `/movimientos` answer, built in memory: obviously synthetic, and never a fixture edited on disk. */
    private fun handWritten(total: Int, rows: Int): FinanzasResponse {
        val movements = (1..rows).joinToString(",") { i ->
            """{"id":$i,"date":"2026-03-0$i","concept":"Movimiento sintetico $i","amountCents":${-100 * i},""" +
                """"status":"confirmada","isInternal":false,"categoryId":null,"categoryName":null,"categoryKind":null,""" +
                """"bank":null,"accountName":null,"accountKind":null,"balanceCents":null,"groupKey":null}"""
        }
        return FinanzasResponse(200, """{"ok":true,"data":{"month":"2026-03","total":$total,"movements":[$movements]}}""")
    }

    private fun movements(state: FinanzasReadState) = (state as? FinanzasReadState.Loaded)?.answer as? FinanzasAnswer.Movements

    @Test fun thePageIsLoadingUntilTheAnswerArrivesAndThenShowsItAsTheClientDecodedIt() {
        val transport = FakeTransport { body("movimientos-mes.json") }
        val io = Queue()
        val published = CopyOnWriteArrayList<FinanzasReadState>()
        val model = model(FinanzasPage.MOVIMIENTOS, transport, io = io, publish = { published += it })
        assertEquals("nothing has been asked yet", FinanzasReadState.NotAsked, model.state())
        model.enter(march)
        assertEquals("loading, with the month it asked for", FinanzasReadState.Loading(march), model.state())
        assertEquals("the loading state reaches the page before the answer", listOf(FinanzasReadState.Loading(march)), published.toList())
        assertEquals("and the read runs off the calling thread", 0, transport.calls)
        io.runAll()
        val rows = movements(model.state())!!.answer
        assertEquals("the sample's own total, kept apart from the rows", 7L, rows.total)
        assertEquals("seven rows, decoded and not recomputed", 7, rows.movements.size)
        assertEquals("the signed amount as the bytes carry it", -1234L, rows.movements.single { it.concept == "Compra de ejemplo 1" }.amountCents)
        assertEquals("the page saw the loading marker and then the answer", listOf(FinanzasReadState.Loading(march), model.state()), published.toList())
    }

    @Test fun aMonthWithNoRowsIsTheEmptySentenceAndNotAnEmptyList() {
        val model = model(FinanzasPage.MOVIMIENTOS, FakeTransport { body("movimientos-mes-sin-filas.json") })
        model.enter(FinanzasMonth.parse("2099-01")!!)
        val answer = ((model.state() as? FinanzasReadState.Empty)?.answer as? FinanzasAnswer.Movements)?.answer
            ?: throw AssertionError("an empty valid month is not loaded: ${model.state()}")
        assertEquals("the month the answer echoes", "2099-01", answer.month)
        assertEquals("no rows and total 0: there is no noData flag to wait for (S2-der)", 0L, answer.total)
        assertTrue(answer.movements.isEmpty())
    }

    @Test fun theEmptyDatabaseSaysSinMesesAndAMonthOfInternalRowsIsStillAMonth() {
        val none = model(FinanzasPage.MESES, FakeTransport { body("empty-db-meses.json") })
        none.enter()
        assertTrue("an empty database is «sin meses»", none.state() is FinanzasReadState.Empty)
        val some = model(FinanzasPage.MESES, FakeTransport { body("meses.json") })
        some.enter()
        val answer = ((some.state() as? FinanzasReadState.Loaded)?.answer as? FinanzasAnswer.Months)?.answer
            ?: throw AssertionError("four months are not empty: ${some.state()}")
        assertEquals("every month the server listed, in its order", 4, answer.months.size)
        assertEquals("a month with only internal rows is listed, so it is not an empty page", 0L, answer.months.single { it.month == "2026-04" }.count)
    }

    @Test fun aTotalGreaterThanTheRowsShownSaysThereIsMore() {
        // Hand-written in memory: this server does not cap and does not paginate (S3-der), so no sample can produce this.
        val model = model(FinanzasPage.MOVIMIENTOS, FakeTransport { handWritten(total = 42, rows = 2) })
        model.enter(march)
        assertTrue("«hay más», and never the whole list as if it were complete", model.state() is FinanzasReadState.MoreThanShown)
    }

    @Test fun aTotalSmallerThanTheRowsOrNegativeIsNeverShownAsIfTheTwoAgreed() {
        for (total in listOf(1, -1)) {
            val model = model(FinanzasPage.MOVIMIENTOS, FakeTransport { handWritten(total = total, rows = 2) })
            model.enter(march)
            assertTrue("a total of $total over 2 rows is not loaded", model.state() is FinanzasReadState.Inconsistent)
            assertTrue("and it is not an empty month either", model.state() !is FinanzasReadState.Empty)
        }
    }

    @Test fun oneReadPerEntryAndOnePerExplicitMonthChange() {
        val transport = FakeTransport { body("movimientos-mes.json") }
        val model = model(FinanzasPage.MOVIMIENTOS, transport)
        assertEquals("no read before the page is entered", 0, transport.calls)
        model.enter(march)
        assertEquals("one read on entry", 1, transport.calls)
        assertEquals("/api/v1/movimientos?mes=2026-03&incluirInternos=1", transport.lastPath)
        model.choose("2026-04")
        assertEquals("one read per explicit month change", 2, transport.calls)
        assertEquals("/api/v1/movimientos?mes=2026-04&incluirInternos=1", transport.lastPath)
        model.enter(march)
        assertEquals("and one per entry again: nothing of the last answer is reused", 3, transport.calls)
    }

    @Test fun anEntryIsIgnoredAndAMonthChangeIsKeptWhileOneIsInFlight() {
        val transport = held { if (it.contains("2026-04")) body("movimientos-mes.json") else body("movimientos-mes-sin-filas.json") }
        val published = CopyOnWriteArrayList<FinanzasReadState>()
        val model = inFlight(transport) { published += it }
        model.enter(april)
        assertEquals("one call, not two, and the page is still the month in flight: an entry asks nothing", FinanzasReadState.Loading(march), model.state())
        model.choose("2026-04")
        assertEquals("the month chosen meanwhile is shown at once, never march's answer under april's name", FinanzasReadState.Loading(april), model.state())
        release(model)
        assertEquals("march, then april: two calls, one at a time", listOf(path("2026-03"), path("2026-04")), transport.paths.toList())
        assertEquals("march's superseded answer never reached the page", listOf(FinanzasReadState.Loading(march), FinanzasReadState.Loading(april), model.state()), published.toList())
    }

    @Test fun onlyTheLastOfSeveralMonthChangesMadeInFlightIsReadAndTheOnesInBetweenNever() {
        val transport = held { body("movimientos-mes.json") }
        val model = inFlight(transport)
        model.choose("2026-04")
        model.choose("2026-05")
        model.choose("2026-06")
        release(model)
        assertEquals("march, then june: april and may are never asked", listOf(path("2026-03"), path("2026-06")), transport.paths.toList())
    }

    @Test fun aMonthThatIsNotYyyyMmIsAnsweredAtOnceAndTheKeptMonthIsStillRead() {
        val transport = held { if (it.contains("2026-04")) body("movimientos-mes.json") else body("movimientos-mes-sin-filas.json") }
        val model = inFlight(transport)
        model.choose("2026-04")
        model.choose("2026-4")
        assertEquals("the refusal is the page's state at once, never march's loading", FinanzasReadState.Unavailable(FinanzasReadResult.BadMonth), model.state())
        release(model)
        assertEquals("april was kept through the refusal and is read after march", listOf(path("2026-03"), path("2026-04")), transport.paths.toList())
    }

    @Test fun closeDropsTheLoadedAnswerAndAMonthKeptWaitingAndNothingFollows() {
        val transport = FakeTransport { body("movimientos-mes.json") }
        val model = model(FinanzasPage.MOVIMIENTOS, transport)
        model.enter(march)
        assertTrue("a LOADED answer is on the page", model.state() is FinanzasReadState.Loaded)
        model.close()
        assertEquals("close() drops it: no figure of a page that is gone stays readable", FinanzasReadState.NotAsked, model.state())
        model.choose("2026-04")
        assertEquals("nothing is asked after close, not even the month just chosen", 1, transport.calls)
        val queued = Queue()
        val kept = model(FinanzasPage.MOVIMIENTOS, transport, io = queued)
        kept.enter(march)
        kept.choose("2026-04")
        queued.run(0)
        kept.close()
        queued.runAll()
        assertEquals("a month kept waiting is dropped too: no read of it is ever started", 1, transport.calls)
        assertEquals(FinanzasReadState.NotAsked, kept.state())
    }

    @Test fun aKeptMonthIsStillReadWhenTheReadInFlightThrows() {
        val transport = held { if (it.contains("2026-04")) body("movimientos-mes.json") else throw IllegalStateException("the client blew up") }
        val model = inFlight(transport)
        model.choose("2026-04")
        release(model)
        assertEquals("the throw freed the flight and the kept month was read instead, one call each", listOf(path("2026-03"), path("2026-04")), transport.paths.toList())
    }

    @Test fun aLateAnswerOfAnOlderMonthNeverOverwritesTheNewerMonthsState() {
        // Both executors are the test's. march's answer is delivered to the page and, before that publish runs, the owner
        // changes the month and april's answer is delivered too: the older answer lands LAST and must change nothing.
        val io = Queue()
        val ui = Queue()
        val transport = FakeTransport { path -> if (path.contains("2026-04")) body("movimientos-mes-sin-filas.json") else body("movimientos-mes.json") }
        val published = CopyOnWriteArrayList<FinanzasReadState>()
        val model = model(FinanzasPage.MOVIMIENTOS, transport, io = io, ui = ui, publish = { published += it })
        model.enter(march)
        io.runAll()
        model.choose("2026-04")
        io.runAll()
        assertEquals("two reads, one per month", 2, transport.calls)
        val all = ui.takeAll()
        assertEquals("a loading marker and an answer for each read", 4, all.size)
        // april's loading, april's answer, then the two states of march — the late answer last of all.
        for (index in listOf(2, 3, 0, 1)) all[index].run()
        assertTrue("the page is april's answer", model.state() is FinanzasReadState.Empty)
        assertTrue("and the late answer of march never reached it", published.none { it is FinanzasReadState.Loaded })
        assertEquals("only the newer month's states were published", 2, published.size)
    }

    @Test fun nothingIsPublishedAfterThePageIsLeftAndNothingMoreIsAsked() {
        val io = Queue()
        val ui = Queue()
        val transport = FakeTransport { body("movimientos-mes.json") }
        val published = CopyOnWriteArrayList<FinanzasReadState>()
        val model = model(FinanzasPage.MOVIMIENTOS, transport, io = io, ui = ui, publish = { published += it })
        model.enter(march)
        model.close()
        io.runAll()
        ui.runAll()
        assertEquals("no state reaches the page after close()", emptyList<FinanzasReadState>(), published.toList())
        assertEquals("the state is dropped with the answer: nothing of the page stays readable", FinanzasReadState.NotAsked, model.state())
        model.enter(april)
        model.choose("2026-04")
        assertEquals("a page that left asks nothing more, not even the read it accepted before leaving", 0, transport.calls)
    }

    @Test fun theInFlightFlagIsReleasedWhenTheReadFailsOrThrows() {
        var answer: (String) -> FinanzasResponse = { FinanzasResponse(503) }
        val transport = FakeTransport { answer(it) }
        val model = model(FinanzasPage.MOVIMIENTOS, transport)
        model.enter(march)
        assertEquals(FinanzasReadState.Unavailable(FinanzasReadResult.Busy), model.state())
        assertEquals("the give-up state reached the page and the flight was released", 1, transport.calls)
        answer = { throw IllegalStateException("the client blew up") }
        model.enter(march)
        assertEquals("a thrown read is no answer, never a crash", FinanzasReadState.Unavailable(FinanzasReadResult.Offline), model.state())
        assertEquals("the throw did reach the transport, so the flag was free before it", 2, transport.calls)
        answer = { body("movimientos-mes.json") }
        model.enter(march)
        assertTrue("and the model still reads after both", model.state() is FinanzasReadState.Loaded)
        assertEquals(3, transport.calls)
    }

    @Test fun aBusyRateLimitedOrOfflineAnswerIsAShownStateAndNeverRetried() {
        val rows = listOf(
            FinanzasResponse(503) to FinanzasReadResult.Busy,
            FinanzasResponse(429, retryAfterSeconds = 60) to FinanzasReadResult.RateLimited(60),
            FinanzasResponse(502) to FinanzasReadResult.Offline,
        )
        for ((answered, cause) in rows) {
            val transport = FakeTransport { answered }
            val model = model(FinanzasPage.MOVIMIENTOS, transport)
            model.enter(march)
            assertEquals("$cause is one call, not a retry", 1, transport.calls)
            assertEquals(FinanzasReadState.Unavailable(cause), model.state())
            // No timer, no clock and nothing to advance: the model never asks again on its own.
            assertEquals(1, transport.calls)
            assertEquals(FinanzasReadState.Unavailable(cause), model.state())
        }
    }

    @Test fun thePlanIsAskedWithoutAMonthAndTheDashboardWithOne() {
        val plan = FakeTransport { body("plan.json") }
        val planPage = model(FinanzasPage.PLAN, plan)
        planPage.enter(march)
        assertEquals("L5: /plan carries no query at all, whatever month the page holds", "/api/v1/plan", plan.lastPath)
        val planAnswer = ((planPage.state() as? FinanzasReadState.Loaded)?.answer as? FinanzasAnswer.Plan)?.answer
            ?: throw AssertionError("the plan is loaded as answered: ${planPage.state()}")
        assertEquals("the month finanzas chose, not the one the page holds", "2026-03", planAnswer.month)

        val dashboard = FakeTransport { body("dashboard.json") }
        val dashboardPage = model(FinanzasPage.DASHBOARD, dashboard)
        dashboardPage.enter(march)
        assertEquals("S11: the dashboard is asked WITH its month", "/api/v1/dashboard?mes=2026-03", dashboard.lastPath)
        val answer = ((dashboardPage.state() as? FinanzasReadState.Loaded)?.answer as? FinanzasAnswer.Dashboard)?.answer
            ?: throw AssertionError("the dashboard is loaded as answered: ${dashboardPage.state()}")
        assertEquals("the plan block is the plan of now, and the model does not hide it", "2026-06", answer.plan.month)
        assertTrue(answer.planMonthDiffersFromTheMonthAsked)
    }

    @Test fun aMonthThatIsNotYyyyMmNeverReachesTheTransport() {
        val transport = FakeTransport { body("movimientos-mes.json") }
        val model = model(FinanzasPage.MOVIMIENTOS, transport)
        for (typed in listOf("2026-3", "2026-13", "2026-03-01", "", "２０２６-０３")) {
            model.choose(typed)
            assertEquals("nothing left the phone for «$typed»", 0, transport.calls)
            assertEquals(FinanzasReadState.Unavailable(FinanzasReadResult.BadMonth), model.state())
        }
        model.enter(null)
        assertEquals("a page that chooses the month never asks without one", 0, transport.calls)
        assertEquals(FinanzasReadState.Unavailable(FinanzasReadResult.BadMonth), model.state())
    }

    @Test fun theCredentialsAreTheStoresOwnAskedForOnEveryReadAndKeptNowhere() {
        val stored = readCredentials()
        var reads = 0
        val transport = FakeTransport { body("movimientos-mes.json") }
        val model = model(FinanzasPage.MOVIMIENTOS, transport, credentials = { reads += 1; stored })
        model.enter(march)
        assertEquals("the store is asked on the read, not before it", 1, reads)
        assertSame("and its own value is what the client received", stored, transport.seen)
        val missing = model(FinanzasPage.MOVIMIENTOS, FakeTransport { body("movimientos-mes.json") }, credentials = { null })
        missing.enter(march)
        assertEquals("no credentials: nothing is asked and nothing is shown as data", FinanzasReadState.Unavailable(FinanzasReadResult.Offline), missing.state())
        val refused = model(FinanzasPage.MOVIMIENTOS, FakeTransport { body("movimientos-mes.json") }, credentials = { throw IllegalStateException("the Keystore would not open") })
        refused.enter(march)
        assertEquals("a store that will not answer is no answer either", FinanzasReadState.Unavailable(FinanzasReadResult.Offline), refused.state())
    }

    @Test fun theModelHoldsNoStoreNoFileAndNoClockAnAnswerCouldStayIn() {
        // Q8: the answer lives in memory only. By construction: no parameter of the model is a store, a file, a preference
        // or a clock. And by reading the file, since a store could also be named without being a parameter.
        val parameters = FinanzasReadModel::class.java.constructors.flatMap { it.parameterTypes.toList() }.map { it.name }
        for (forbidden in listOf("Store", "Context", "SharedPreferences", "DataStore", "File", "Clock", "Timer", "Scheduled")) {
            assertTrue("no parameter of the model is a $forbidden: $parameters", parameters.none { it.contains(forbidden) })
        }
        val source = File("src/main/kotlin/com/kenai/android/core/FinanzasReadModel.kt").readText()
        for (forbidden in listOf(
            "SharedPreferences", "DataStore", "FileOutputStream", "FileWriter", "putString",
            "Log.", "println", "printStackTrace", "transport.get",
        )) {
            assertFalse("the read model never names «$forbidden»", source.contains(forbidden))
        }
    }
}
