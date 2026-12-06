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
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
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

    /**
     * The io side of the stress test: the model's reads wait here until a thread of the test runs them, so the read already
     * in flight and the owner's month change can be started at the same instant by two real threads. The gate is then
     * switched to inline, so the read the settle hands over runs on the settling thread at once, inside that same window.
     */
    private class Lane : Executor {
        private val tasks = ArrayDeque<Runnable>()

        @Volatile
        var inline = false

        override fun execute(command: Runnable) {
            if (inline) {
                command.run()
                return
            }
            synchronized(tasks) { tasks += command }
        }

        fun runNext() {
            val next = synchronized(tasks) { tasks.removeFirstOrNull() } ?: return
            next.run()
        }

        fun drain() {
            while (true) {
                val next = synchronized(tasks) { tasks.removeFirstOrNull() } ?: return
                next.run()
            }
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
        val published = CopyOnWriteArrayList<FinanzasReadState>()
        val model = inFlight(transport) { published += it }
        model.choose("2026-04")
        model.choose("2026-4")
        assertEquals("the refusal is the page's state at once, never march's loading", FinanzasReadState.Unavailable(FinanzasReadResult.BadMonth), model.state())
        release(model)
        assertEquals("april was kept through the refusal and is read after march", listOf(path("2026-03"), path("2026-04")), transport.paths.toList())
        assertEquals("and april is what the page ends on: the kept month is read, not the refused one", FinanzasReadState.Loading(april), published[1])
        assertTrue("march's answer was superseded by the refusal and never reached the page", published.none { it is FinanzasReadState.Empty })
        assertTrue("the page shows april's answer, never the refusal of the month nobody asked for", model.state() is FinanzasReadState.Loaded)
    }

    @Test fun aBadMonthChosenInFlightWithNothingKeptIsTheStateAndTheAnswerOnItsWayCannotReplaceIt() {
        // An EXPLICIT choice that cannot be a read is never dropped, and it does end the answer on its way; nothing else of
        // the page changes, nothing is kept and nothing is asked twice.
        val transport = held { body("movimientos-mes-sin-filas.json") }
        val published = CopyOnWriteArrayList<FinanzasReadState>()
        val threads = CopyOnWriteArrayList<Thread>()
        val io = Executor { task -> Thread(task, "readmodel-test-io").also { threads += it; it.start() } }
        val page = model(FinanzasPage.MOVIMIENTOS, transport, io = io, publish = { published += it })
        page.enter(march)
        assertTrue("the read is at the transport, so its answer is on its way", started.await(2, TimeUnit.SECONDS))
        page.choose("2026-4")
        assertEquals("the refusal is the page's state at once", FinanzasReadState.Unavailable(FinanzasReadResult.BadMonth), page.state())
        gate.countDown()
        threads.forEach { it.join(5_000) }
        assertFalse("the read finished and released the flight", threads.any { it.isAlive })
        assertEquals("the answer of march was already on its way and cannot replace it", FinanzasReadState.Unavailable(FinanzasReadResult.BadMonth), page.state())
        assertEquals("one call: the refusal asks nothing and nothing is retried", 1, transport.calls)
        assertFalse("and nothing is kept, so no second read follows", published.any { it is FinanzasReadState.Empty || it is FinanzasReadState.Loaded })
    }

    @Test fun anEntryWithoutAMonthWhileAReadIsRunningChangesNothingAtAll() {
        // TV-003: a page re-entered with no month (its own month not chosen yet) is not a choice. It must not move the
        // token, must not replace the loading state and must not throw away the answer already in flight.
        val transport = held { body("movimientos-mes.json") }
        val published = CopyOnWriteArrayList<FinanzasReadState>()
        val page = inFlight(transport) { published += it }
        page.enter()
        assertEquals("the entry is ignored whole, state included", FinanzasReadState.Loading(march), page.state())
        page.enter()
        assertEquals("and again", FinanzasReadState.Loading(march), page.state())
        release(page)
        assertTrue("the answer in flight still lands", page.state() is FinanzasReadState.Loaded)
        assertEquals("one call: neither entry asked anything", listOf(path("2026-03")), transport.paths.toList())
        assertEquals("and neither of them was published to the page", listOf(FinanzasReadState.Loading(march), page.state()), published.toList())
    }

    @Test fun aStaleLoadingOfTheSameFlightNeverReplacesTheAnswerThatAlreadyLanded() {
        // TV-002, made deterministic: the loading marker and the answer of the SAME flight reach the ui queue, and the test
        // runs the answer FIRST and the marker LAST — what a ui that is not FIFO does. Only the answer may be published.
        val io = Queue()
        val ui = Queue()
        val transport = FakeTransport { body("movimientos-mes.json") }
        val published = CopyOnWriteArrayList<FinanzasReadState>()
        val page = model(FinanzasPage.MOVIMIENTOS, transport, io = io, ui = ui, publish = { published += it })
        page.enter(march)
        io.runAll()
        val tasks = ui.takeAll()
        assertEquals("the loading marker and the answer of one flight, nothing else", 2, tasks.size)
        tasks[1].run()
        tasks[0].run()
        assertTrue("the answer stands: nothing is left loading with no read behind it", page.state() is FinanzasReadState.Loaded)
        assertEquals("and the stale marker of the same flight was dropped, never published over the answer", 1, published.size)
        assertTrue("the one published state is the answer", published.single() is FinanzasReadState.Loaded)
    }

    @Test fun anInlineUiExecutorPublishesUnderTheLockWithoutDeadlocking() {
        // The publisher may be called from inside the model's own monitor, because a `direct` ui runs the task on the calling
        // thread — the model's monitor is the re-entrant JVM one on purpose, and this page reaches back for its state.
        val published = CopyOnWriteArrayList<FinanzasReadState>()
        var page: FinanzasReadModel? = null
        page = model(
            FinanzasPage.MOVIMIENTOS,
            FakeTransport { body("movimientos-mes.json") },
            io = threaded,
            ui = direct,
            publish = { published += it; page?.state() },
        )
        page.enter(march)
        val model = page
        await(model) { it is FinanzasReadState.Loaded }
        assertEquals("the marker and then the answer, published in that order and from inside the lock", listOf(FinanzasReadState.Loading(march), model.state()), published.toList())
    }

    @Test fun noRoundOfAChoiceCollidingWithASettleLeavesThePageLoadingWithNothingToRead() {
        // TV-001, forced with real threads and real lock contention: the owner's month change (thread A) and the flight it
        // collides with (thread B, running the read to completion) start at the same instant, while a third thread hammers
        // the model's own monitor — which is what a busy phone does and what makes the two orderings of A and B possible
        // inside a window of a few nanoseconds. Only two outcomes are allowed: the choice is kept and read when that flight
        // ends, or the flight was already over and the choice is a read of its own. A page parked on Loading(april) with
        // nothing in flight and nothing kept is the handoff race, and it fails.
        val rounds = 2_000
        repeat(rounds) { round ->
            val transport = FakeTransport { path ->
                if (path.contains("2026-04")) body("movimientos-mes-sin-filas.json") else body("movimientos-mes.json")
            }
            val io = Lane()
            val ui = Queue()
            val published = CopyOnWriteArrayList<FinanzasReadState>()
            val page = model(FinanzasPage.MOVIMIENTOS, transport, io = io, ui = ui, publish = { published += it })
            page.enter(march)
            io.inline = true
            val all = CyclicBarrier(3)
            val stop = AtomicBoolean(false)
            val thrown = CopyOnWriteArrayList<Throwable>()
            fun racer(work: () -> Unit) = Thread({
                try {
                    all.await(5, TimeUnit.SECONDS)
                    work()
                } catch (t: Throwable) {
                    thrown += t
                }
            })
            val choice = racer { page.choose("2026-04") }
            val flight = racer { io.runNext() }
            val contender = racer { while (!stop.get()) page.state() }
            listOf(choice, flight, contender).forEach { it.start() }
            choice.join(15_000)
            flight.join(15_000)
            stop.set(true)
            contender.join(15_000)
            assertTrue("round $round: the three threads finished — $thrown", thrown.isEmpty())
            assertFalse("round $round: the three threads are done", choice.isAlive || flight.isAlive || contender.isAlive)
            io.drain()
            ui.runAll()
            val paths = transport.paths.toList()
            assertTrue("round $round: the page is april's answer, never left loading with nothing to read — state ${page.state()}, calls $paths", page.state() is FinanzasReadState.Empty)
            // Two orders are correct and both must end the same way: the entry's read reaches the transport before the
            // choice (two calls) or the choice supersedes it first (one call, and the entry's read is the one dropped — a
            // call whose answer could only be discarded is never made). What may never happen is a month read twice.
            assertTrue("round $round: at most one call per request, never a retry — $paths", paths.size <= 2)
            assertEquals("round $round: the month chosen last is read exactly once — $paths", 1, paths.count { it == path("2026-04") })
            assertTrue("round $round: the entry's read is made at most once — $paths", paths.count { it == path("2026-03") } <= 1)
            assertEquals("round $round: and that answer is the last state published, no stale marker after it — $published", page.state(), published.last())
        }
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
        // changes the month and april's answer is delivered too: every state runs in the worst order the two can produce —
        // april's answer BEFORE april's own loading marker, then march's pair — and only april's answer may be published.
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
        // april's answer (index 3), april's own loading marker (2), then the two states of march (1, 0): the answer first.
        for (index in listOf(3, 2, 1, 0)) all[index].run()
        assertTrue("the page is april's answer", model.state() is FinanzasReadState.Empty)
        assertTrue("and the late answer of march never reached it", published.none { it is FinanzasReadState.Loaded })
        assertEquals("only the newest state of the newest month was published, one single state", 1, published.size)
        assertTrue("april's loading marker was dropped by the sequence: it is older than april's answer", published.single() is FinanzasReadState.Empty)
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
        assertEquals("no credentials: nothing is asked and nothing is shown as data", FinanzasReadState.NoKey, missing.state())
        val refused = model(FinanzasPage.MOVIMIENTOS, FakeTransport { body("movimientos-mes.json") }, credentials = { throw IllegalStateException("the Keystore would not open") })
        refused.enter(march)
        assertEquals("a store that will not answer is its own state, never «sin conexión»", FinanzasReadState.KeyUnreadable, refused.state())
    }

    @Test fun aMissingOrUnreadableKeyIsItsOwnStateAndNeverSinConexion() {
        // F-7, R3-001: the store's two failures are two states, because their advice differs. ABSENT (the store answered
        // `null`) is no key saved, so the fix is Ajustes › Finanzas. UNREADABLE (the store threw) is a key that may well be
        // saved and could not be opened just now, so replacing it would be the wrong next step. Neither is finanzas' answer
        // and neither is a network condition: finanzas was never asked.
        val cases = listOf<Pair<() -> FinanzasCredentials?, FinanzasReadState>>(
            { null } to FinanzasReadState.NoKey,
            { throw IllegalStateException("the Keystore would not open") } to FinanzasReadState.KeyUnreadable,
        )
        for ((key, state) in cases) {
            val transport = FakeTransport { body("movimientos-mes.json") }
            val page = model(FinanzasPage.MOVIMIENTOS, transport, credentials = key)
            page.enter(march)
            assertEquals("$state is its own state, never a cause finanzas answered", state, page.state())
            assertFalse(
                "and never «sin conexión»: the network may be fine",
                page.state() == FinanzasReadState.Unavailable(FinanzasReadResult.Offline),
            )
            assertEquals("nothing left the phone", 0, transport.calls)
            page.enter(march)
            assertEquals("an entry without a usable key asks nothing more", 0, transport.calls)
            assertEquals("and the page still says exactly that", state, page.state())
        }
    }

    @Test fun aKeptMonthAnswersTheStoresOwnOutcomeAndTheNextFlightAsksItAgain() {
        // R3-001: the kept month answers ITS state, not the one the flight before it saw, and nothing of that outcome is
        // remembered — the store is readable for march, throws for the kept april (KeyUnreadable, no call) and is readable
        // again on the next entry, which answers with data: a Keystore that opens late is never condemned to the first failure.
        val attempts = AtomicInteger()
        val transport = held { body("movimientos-mes.json") }
        val page = model(
            FinanzasPage.MOVIMIENTOS,
            transport,
            io = threaded,
            credentials = {
                if (attempts.incrementAndGet() == 2) throw IllegalStateException("the Keystore would not open")
                readCredentials()
            },
        )
        page.enter(march)
        assertTrue("march's read is at the transport", started.await(2, TimeUnit.SECONDS))
        page.choose("2026-04")
        gate.countDown()
        await(page) { it is FinanzasReadState.KeyUnreadable }
        assertEquals("the kept month was read off the phone and asked nothing", 1, transport.calls)
        assertEquals(listOf(path("2026-03")), transport.paths.toList())
        page.enter(april)
        await(page) { it is FinanzasReadState.Loaded }
        assertEquals("the next flight asked the store again: no outcome is cached", 2, transport.calls)
    }

    @Test fun aStoreFailureNeverPutsItsMessageOrTheKeyInTheState() {
        // R3-001, what the page must NOT do, pinned: a Keystore's exception text is not the owner's sentence and could quote
        // what it failed to decrypt, so nothing of it travels — the state is a data object that carries no message.
        val secret = "fnz_" + "S".repeat(43)
        val published = CopyOnWriteArrayList<FinanzasReadState>()
        val page = model(
            FinanzasPage.MOVIMIENTOS,
            FakeTransport { body("movimientos-mes.json") },
            credentials = { throw IllegalStateException("cannot decrypt the saved key $secret") },
            publish = { published += it },
        )
        page.enter(march)
        assertEquals("the failure is its own state and nothing else", FinanzasReadState.KeyUnreadable, page.state())
        assertEquals("which is what reached the page", FinanzasReadState.KeyUnreadable, published.last())
        val observed = published.map { it.toString() }
        assertFalse("no state carries the secret: $observed", observed.any { it.contains(secret) })
        assertFalse("nor the exception's own text", observed.any { it.contains("cannot decrypt") })
    }

    @Test fun aKeptMonthIsStillHandedOverWhenTheKeyIsGoneAndItAnswersNoKeyToo() {
        // The kept month is not lost with the key: it is still read (no call, nothing to ask with) and answers NoKey, so the
        // page never stays on Loading(april) with nothing behind it.
        var stored: FinanzasCredentials? = readCredentials()
        val transport = held { body("movimientos-mes.json") }
        val page = model(FinanzasPage.MOVIMIENTOS, transport, io = threaded, credentials = { stored })
        page.enter(march)
        assertTrue("the read is at the transport", started.await(2, TimeUnit.SECONDS))
        page.choose("2026-04")
        stored = null
        gate.countDown()
        await(page) { it is FinanzasReadState.NoKey }
        assertEquals("one call: the kept month was read off the phone and had no key", 1, transport.calls)
        assertEquals(listOf(path("2026-03")), transport.paths.toList())
    }

    @Test fun theCredentialsAreReadOnTheIoExecutorsThreadAndNeverOnTheCallers() {
        // F-2: with an inline io executor a credentials read on the CALLING thread is indistinguishable from one inside the
        // io task. This one records the thread it runs on, so the model must read the key inside the io task — before the
        // transport, on its own thread — and never before it, on the page's.
        val ioThread = AtomicReference<Thread?>(null)
        val keyThread = AtomicReference<Thread?>(null)
        val io = Executor { task -> Thread(task, "readmodel-test-io").also { ioThread.set(it); it.start() } }
        val transport = FakeTransport { body("movimientos-mes.json") }
        val page = model(
            FinanzasPage.MOVIMIENTOS,
            transport,
            io = io,
            credentials = { keyThread.set(Thread.currentThread()); readCredentials() },
        )
        val caller = Thread.currentThread()
        page.enter(march)
        await(page) { it is FinanzasReadState.Loaded }
        assertNotNull("the key was read at all", keyThread.get())
        assertNotSame("never on the thread that entered the page", caller, keyThread.get())
        assertSame("on the io executor's own thread, which is the transport's too", ioThread.get(), keyThread.get())
    }

    @Test fun anEntryWithAMonthWhileAReadIsRunningChangesNothingAndTheAnswerStillLands() {
        // F-1: an entry is not a choice, with a month or without one. If it bumped the token, the answer in flight would be
        // dropped and the page would stay on Loading(march) with nothing behind it, forever.
        val transport = held { body("movimientos-mes.json") }
        val published = CopyOnWriteArrayList<FinanzasReadState>()
        val page = inFlight(transport) { published += it }
        page.enter(april)
        assertEquals("the entry with a month is ignored whole: still march's loading", FinanzasReadState.Loading(march), page.state())
        assertEquals("and nothing of it was published", listOf(FinanzasReadState.Loading(march)), published.toList())
        release(page)
        assertTrue("march's answer still lands: the token did not move", page.state() is FinanzasReadState.Loaded)
        assertEquals("one call: an entry never asks a second time", listOf(path("2026-03")), transport.paths.toList())
        assertEquals("the page ends on the answer, not on a loading with nothing behind it", listOf(FinanzasReadState.Loading(march), page.state()), published.toList())
    }

    @Test fun theS3BoundaryIsExactlyTheRowsShownOneMoreIsMoreOneFewerDoesNotAddUp() {
        // S3, pinned AT the boundary instead of far from it: this server caps nothing (Q2), so every case is hand-written in
        // memory and none of them is a fixture edited on disk.
        fun stateOf(total: Int, rows: Int): FinanzasReadState {
            val page = model(FinanzasPage.MOVIMIENTOS, FakeTransport { handWritten(total = total, rows = rows) })
            page.enter(march)
            return page.state()
        }
        val rows = 3
        assertTrue("total == rows is the whole list: Loaded", stateOf(rows, rows) is FinanzasReadState.Loaded)
        assertTrue("total == rows + 1 is «hay más»: the boundary is one more, not two", stateOf(rows + 1, rows) is FinanzasReadState.MoreThanShown)
        assertTrue("total == rows - 1 is the contradiction: never drawn as if they agreed", stateOf(rows - 1, rows) is FinanzasReadState.Inconsistent)
        assertTrue("and one over no rows is «hay más» too", stateOf(1, 0) is FinanzasReadState.MoreThanShown)
    }

    @Test fun nothingIsRecordedOrAskedAfterCloseNotEvenAnEntryOrAKeptMonth() {
        // F-5: close() is final for the model. If `ask` lost its `left` check, an entry after close would record Loading and
        // leave the page on it — a read that can never happen, shown as if one were running.
        val transport = FakeTransport { body("movimientos-mes.json") }
        val ui = Queue()
        val published = CopyOnWriteArrayList<FinanzasReadState>()
        val page = model(FinanzasPage.MOVIMIENTOS, transport, io = Queue(), ui = ui, publish = { published += it })
        page.enter(march)
        page.close()
        page.enter(april)
        page.choose("2026-04")
        page.choose("2026-4")
        ui.runAll()
        assertEquals("nothing is recorded after close: the page is NotAsked", FinanzasReadState.NotAsked, page.state())
        assertEquals("and nothing reached the page", emptyList<FinanzasReadState>(), published.toList())
        assertEquals("no call left the phone", 0, transport.calls)
    }

    @Test fun anEntryIssuedWhileTheAnswerIsBeingPublishedNeverStartsASecondCall() {
        // F-6: the flight is released AFTER the answer is recorded and published. Proof, in the narrowest window this model
        // owns: the page is entered again from INSIDE the publish callback of the answer itself, and the flight must still be
        // held there, so that entry asks nothing. What this does NOT prove: a real thread interleaving with the settle — it
        // pins the order (record and publish, then release) that makes such a window impossible, not the race itself.
        val transport = FakeTransport { body("movimientos-mes.json") }
        var page: FinanzasReadModel? = null
        var reentered = false
        page = model(
            FinanzasPage.MOVIMIENTOS,
            transport,
            publish = { state ->
                if (state is FinanzasReadState.Loaded && !reentered) {
                    reentered = true
                    page?.enter(march)
                }
            },
        )
        page.enter(march)
        assertTrue("the entry was made from inside the publish", reentered)
        assertEquals("the flight was still held there: one call, never two", 1, transport.calls)
        assertTrue("and the answer it was published with is the state of the page", page.state() is FinanzasReadState.Loaded)
    }

    @Test fun noFinanzasClientOrModelFileTouchesAPreferenceAFileOrTheKeystore() {
        // F-4, the structural half of Q8 over the WHOLE finanzas client and not only this model's file: a store could be
        // named in any of them. Comments are stripped first, because a KDoc may SAY Keystore while the file never touches
        // one (FinanzasReadModel.kt says exactly that). The two credential files are exempt by name: they are the store's own
        // contract and the controller that owns it, which is where a Keystore belongs — the Android side of it is
        // `app/KeystoreFinanzasTokenStore`, outside core/ — and nothing else here may name one.
        val legitimate = mapOf(
            "FinanzasTokenStore.kt" to "the three credentials' own contract: save, read, exists, delete",
            "FinanzasConnect.kt" to "KN-37's controller, which reads and writes that store and says what its failure means",
        )
        val dir = File("src/main/kotlin/com/kenai/android/core")
        val files: List<File> = dir.listFiles { f: File -> f.name.startsWith("Finanzas") && f.name.endsWith(".kt") }
            ?.sortedBy { it.name } ?: emptyList()
        assertTrue("the finanzas files of core/ are found: ${files.map { it.name }}", files.size >= 5)
        for (name in legitimate.keys) assertTrue("the exempt file $name still exists", files.any { it.name == name })
        for (file in files) {
            if (file.name in legitimate) continue
            val code = withoutComments(file.readText())
            for (forbidden in listOf("SharedPreferences", "DataStore", "Keystore", "java.io.File")) {
                assertFalse("${file.name} never names «$forbidden» in code", code.contains(forbidden))
            }
        }
    }

    /** A Kotlin file without its comments: a KDoc may name a store, a line of code that uses one is what the guard refuses. */
    private fun withoutComments(source: String): String =
        source.replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), " ")
            .lines().joinToString("\n") { it.substringBefore("//") }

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
