package com.kenai.android.finanzas

import com.kenai.android.core.BaseUrlParse
import com.kenai.android.core.BaseUrlProblem
import com.kenai.android.core.FinanzasAccess
import com.kenai.android.core.FinanzasBaseUrl
import com.kenai.android.core.FinanzasClient
import com.kenai.android.core.FinanzasConnect
import com.kenai.android.core.FinanzasConnectOutcome
import com.kenai.android.core.FinanzasConnectOutcome as Outcome
import com.kenai.android.core.FinanzasConnectState
import com.kenai.android.core.FinanzasCredentials
import com.kenai.android.core.FinanzasField
import com.kenai.android.core.FinanzasResponse
import com.kenai.android.core.FinanzasStatus
import com.kenai.android.core.FinanzasToken
import com.kenai.android.core.FinanzasTokenStore
import com.kenai.android.core.FinanzasTransport
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * KN-37 T2 (S1, S3, S4): the page's state machine, off a device. The store and the transport are fakes, so every answer of the
 * client, every refusal of the parsers, the store's own Boolean and the thread each call runs on are observable here.
 */
class FinanzasConnectTest {
    /** Obviously fake and distinctive: the three values are the ones that must never be printed by anything. */
    private val clientId = "IDVALUE.access"
    private val clientSecret = "cfast_SECRETVALUE1234"
    private val token = "fnz_" + "TOKENVALUE".repeat(4) + "XYZ"
    private val credentials = FinanzasCredentials.of(FinanzasAccess.parse(clientId, clientSecret)!!, FinanzasToken.parse(token)!!)

    private val ok = FinanzasResponse(200, """{"ok":true,"data":{"contract":"1","app":"0.1.0","schema":17}}""")

    /** Runs the model's work where it is asked from: the tests that are not about threads. */
    private val direct = Executor { it.run() }

    private fun page(store: FakeStore = FakeStore(), transport: FakeTransport = FakeTransport({ ok }), io: Executor = direct) =
        FinanzasConnect(store, FinanzasClient(transport), io, direct, publish = {})

    private fun await(page: FinanzasConnect, what: (FinanzasConnectState) -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < deadline) {
            if (what(page.state())) return
            Thread.sleep(5)
        }
        fail("the page never answered: ${page.state()}")
    }

    private class FakeStore : FinanzasTokenStore {
        var kept: FinanzasCredentials? = null
        var saveAnswer = true
        var deleteAnswer = true
        /** A delete that reports true and leaves the value in this process's memory: the status must not be assumed. */
        var keepsAfterDelete = false
        var saves = 0
        var deletes = 0
        val threads = CopyOnWriteArrayList<Thread>()

        override fun save(credentials: FinanzasCredentials): Boolean {
            threads += Thread.currentThread()
            saves += 1
            if (saveAnswer) kept = credentials
            return saveAnswer
        }

        override fun read(): FinanzasCredentials? = kept

        override fun delete(): Boolean {
            threads += Thread.currentThread()
            deletes += 1
            if (deleteAnswer && !keepsAfterDelete) kept = null
            return deleteAnswer
        }

        override fun exists(): Boolean {
            threads += Thread.currentThread()
            return kept != null
        }
    }

    private class FakeTransport(private val answer: () -> FinanzasResponse) : FinanzasTransport {
        var calls = 0
        var seen: FinanzasCredentials? = null
        var onCall: (() -> Unit)? = null
        val threads = CopyOnWriteArrayList<Thread>()

        /** Every address the client asked the transport for: the one the app may use is the only value this may ever hold. */
        val bases = CopyOnWriteArrayList<String>()

        override fun version(base: FinanzasBaseUrl, credentials: FinanzasCredentials): FinanzasResponse {
            calls += 1
            seen = credentials
            bases += base.value
            threads += Thread.currentThread()
            onCall?.invoke()
            return answer()
        }
    }

    @Test fun connectingSavesTheThreeValuesAsOneAndSaysSo() {
        val store = FakeStore()
        val transport = FakeTransport({ ok })
        val page = page(store, transport)
        page.connect(clientId, clientSecret, token)
        assertEquals(Outcome.Connected(FinanzasConnect.DEFAULT_BASE), page.state().outcome)
        assertEquals(FinanzasStatus.CONNECTED, page.state().status)
        assertEquals(FinanzasConnect.DEFAULT_BASE, page.state().base)
        assertEquals("one call to finanzas", 1, transport.calls)
        assertEquals("and one sealed save", 1, store.saves)
        assertEquals("all three values, sealed together", credentials, store.read())
        assertFalse("the state prints no pasted value", page.state().toString().contains(token))
    }

    @Test fun everyAnswerOfTheClientHasItsOwnSentenceAndNoneOfThemSaves() {
        // S3's two sentences are different ones, and the rest of the table keeps its own meaning (L9/D3, L13).
        val rows: List<Pair<() -> FinanzasResponse, Outcome>> = listOf(
            { FinanzasResponse(302) } to Outcome.AccessNotAuthorised,
            { FinanzasResponse(401, wwwAuthenticate = "Bearer") } to Outcome.NotRecognised,
            { FinanzasResponse(401, wwwAuthenticate = "Cloudflare-Access resource_metadata=x") } to Outcome.AccessNotAuthorised,
            { FinanzasResponse(403) } to Outcome.AccessNotAuthorised,
            { throw IOException("no network") } to Outcome.Offline,
            { FinanzasResponse(429, retryAfterSeconds = 90) } to Outcome.Busy(90),
            { FinanzasResponse(429) } to Outcome.Busy(60),
            { FinanzasResponse(503) } to Outcome.Busy(FinanzasConnect.SERVER_BUSY_SECONDS),
            { FinanzasResponse(200, body = "not json") } to Outcome.Unreadable,
            { FinanzasResponse(200, body = """{"ok":true,"data":{"contract":"2"}}""") } to Outcome.Unreadable,
        )
        for ((answer, expected) in rows) {
            val store = FakeStore()
            val page = page(store, FakeTransport(answer))
            page.connect(clientId, clientSecret, token)
            assertEquals("$expected", expected, page.state().outcome)
            assertEquals("$expected saves nothing", 0, store.saves)
            assertFalse("$expected is not a connection", page.state().status == FinanzasStatus.CONNECTED)
        }
    }

    @Test fun aValueTheParsersRefuseNeverLeavesThePhoneAndIsNeverEchoed() {
        val store = FakeStore()
        val transport = FakeTransport({ ok })
        val page = page(store, transport)
        page.connect("", clientSecret, "nope")
        // One generic sentence per bad field, and never a character, a length or which character it was.
        assertEquals(Outcome.Refused(listOf(FinanzasField.CLIENT_ID, FinanzasField.TOKEN)), page.state().outcome)
        assertEquals("nothing was sent", 0, transport.calls)
        assertEquals("and nothing was saved", 0, store.saves)
        assertFalse("no fragment of a refused value is echoed", page.state().toString().contains("nope"))
        val all = page(FakeStore(), FakeTransport({ ok }))
        all.connect(" ", " ", " ")
        assertEquals("all three at once when all three are wrong", 3, (all.state().outcome as Outcome.Refused).fields.size)
    }

    @Test fun aSaveThatReportsFalseSaysSoAndOffersTheRemedyButNeverSaysConnected() {
        val store = FakeStore().apply { saveAnswer = false }
        val page = page(store, FakeTransport({ ok }))
        page.connect(clientId, clientSecret, token)
        assertEquals(Outcome.NotSaved, page.state().outcome)
        assertNull("the store kept nothing, so the status says so rather than assuming", store.read())
        assertEquals(FinanzasStatus.ABSENT, page.state().status)
        // The documented remedy for a Keystore key this app keeps but the platform refuses (R1-002, D1): disconnect, and the
        // next save makes a fresh key. The owner then pastes the three values again.
        page.disconnect()
        assertEquals(Outcome.Disconnected, page.state().outcome)
        assertEquals(FinanzasStatus.ABSENT, page.state().status)
    }

    @Test fun disconnectingReportsTheStoresOwnAnswerAndReadsTheStatusAgain() {
        val store = FakeStore().apply { kept = credentials }
        val page = page(store)
        page.start()
        assertEquals("the status comes from the store", FinanzasStatus.CONNECTED, page.state().status)
        page.disconnect()
        assertEquals(Outcome.Disconnected, page.state().outcome)
        assertEquals(FinanzasStatus.ABSENT, page.state().status)

        // A store that says it could not remove them: true is never reported, and the retry finishes the job.
        val stuck = FakeStore().apply { kept = credentials; deleteAnswer = false }
        val retry = page(stuck)
        retry.start()
        retry.disconnect()
        assertEquals(Outcome.DeleteFailed, retry.state().outcome)
        assertEquals("it was not deleted, so the status still says connected", FinanzasStatus.CONNECTED, retry.state().status)
        stuck.deleteAnswer = true
        retry.disconnect()
        assertEquals(Outcome.Disconnected, retry.state().outcome)
        assertEquals(FinanzasStatus.ABSENT, retry.state().status)
        assertEquals(2, stuck.deletes)

        // A delete that reported true while the value is still readable: the status is read from the store, not assumed.
        val liar = FakeStore().apply { kept = credentials; keepsAfterDelete = true }
        val other = page(liar)
        other.start()
        other.disconnect()
        assertEquals(Outcome.Disconnected, other.state().outcome)
        assertEquals(FinanzasStatus.CONNECTED, other.state().status)
    }

    @Test fun aSecondTapWhileOneCallRunsIsIgnored() {
        val gate = CountDownLatch(1)
        val started = CountDownLatch(1)
        val store = FakeStore()
        val transport = FakeTransport({ ok }).apply { onCall = { started.countDown(); gate.await(2, TimeUnit.SECONDS) } }
        val threads = Executor { task -> Thread(task, "finanzas-test-io").start() }
        val page = page(store, transport, threads)
        page.connect(clientId, clientSecret, token)
        assertTrue("the call is running", started.await(2, TimeUnit.SECONDS))
        assertTrue("the page shows it is busy", page.state().busy)
        page.connect(clientId, clientSecret, token)
        page.disconnect()
        gate.countDown()
        await(page) { !it.busy && it.outcome != null }
        assertEquals("one call, not three", 1, transport.calls)
        assertEquals("and one save", 1, store.saves)
        assertEquals("two taps in a row disconnect nothing", 0, store.deletes)
    }

    @Test fun theStoreAndTheTransportRunOffTheCallersThread() {
        val io = Executor { task -> Thread(task, "finanzas-test-io").start() }
        val store = FakeStore()
        val transport = FakeTransport({ ok })
        val page = page(store, transport, io)
        val caller = Thread.currentThread()
        page.start()
        await(page) { it.status != FinanzasStatus.UNKNOWN }
        page.connect(clientId, clientSecret, token)
        await(page) { it.outcome != null }
        assertEquals(FinanzasStatus.CONNECTED, page.state().status)
        assertNotSame("the HTTPS call does not block the caller", caller, transport.threads.single())
        assertFalse("neither does the Keystore", store.threads.isEmpty())
        for (thread in store.threads) assertNotSame("the store is never called from the caller's thread", caller, thread)
    }

    @Test fun noOutcomeAndNoStateEverCarriesOneOfThePastedValues() {
        val seen = CopyOnWriteArrayList<FinanzasConnectState>()
        val store = FakeStore()
        val page = FinanzasConnect(store, FinanzasClient(FakeTransport({ ok })), direct, direct, publish = { seen += it })
        page.start()
        page.connect(clientId, clientSecret, token)
        page.disconnect()
        val refused = page(FakeStore(), FakeTransport({ ok }))
        refused.connect("id", clientSecret, "nope")
        seen += refused.state()
        val printed = seen.joinToString("\n") { state -> "${state.outcome} | $state" }
        for (value in listOf(clientId, clientSecret, token)) {
            assertFalse(value, printed.contains(value))
            assertFalse("not even a slice of $value", printed.contains(value.take(8)))
        }
    }

    @Test fun theTransportIsOnlyEverAskedForTheFixedAddressWhateverTheOwnerPastes() {
        // Replaces `theDefaultAddressIsHttpsAndCleartextIsRefusedWithoutACall`, whose subject — an address the owner types —
        // no longer exists (R1-001, L16). What is left to prove is the other side of it: the one address of the app is the
        // only address that ever reaches the network, whatever the owner pastes where.
        val transport = FakeTransport({ ok })
        val page = page(transport = transport)
        page.connect(clientId, clientSecret, token)
        assertEquals("the one address of the app", listOf(FinanzasConnect.DEFAULT_BASE), transport.bases.toList())
        assertEquals("and the state draws that same one", FinanzasConnect.DEFAULT_BASE, page.state().base)

        // An address pasted into one of the three fields is a credential value and not an address: whatever the parsers make
        // of it (the Access pair takes any printable ASCII on purpose, L13), the transport is asked for the one address of
        // the app and the page never draws another.
        val other = FakeTransport({ ok })
        val pasted = page(FakeStore(), other)
        pasted.connect("https://evil.example", clientSecret, token)
        pasted.connect(clientId, "https://evil.example", token)
        pasted.connect(clientId, clientSecret, "https://evil.example")
        assertTrue("what the owner pasted did reach the client, so what follows is real", other.calls > 0)
        assertEquals("every call went to the one address", List(other.calls) { FinanzasConnect.DEFAULT_BASE }, other.bases.toList())
        assertEquals("and it never changed the address the page draws", FinanzasConnect.DEFAULT_BASE, pasted.state().base)
    }

    @Test fun theFixedAddressIsStillCheckedByTheParserBeforeTheClientIsCalled() {
        // R1-001 (L16): no field to fix, so the parser is only a safety net for whoever edits the constant later — and it
        // is one: a model whose parse refuses the constant never reaches the network and never says «conectado».
        assertTrue(FinanzasBaseUrl.parse(FinanzasConnect.DEFAULT_BASE) is BaseUrlParse.Accepted)
        val transport = FakeTransport({ ok })
        val store = FakeStore()
        val page = FinanzasConnect(
            store, FinanzasClient(transport), direct, direct,
            parse = { BaseUrlParse.Rejected(BaseUrlProblem.CLEARTEXT) }, publish = {},
        )
        page.connect(clientId, clientSecret, token)
        assertEquals("nothing was sent", 0, transport.calls)
        assertEquals("nothing was saved", 0, store.saves)
        assertEquals("and no answer at all reads as no connection", Outcome.Offline, page.state().outcome)
        assertFalse("never «conectado»", page.state().status == FinanzasStatus.CONNECTED)
    }
}
