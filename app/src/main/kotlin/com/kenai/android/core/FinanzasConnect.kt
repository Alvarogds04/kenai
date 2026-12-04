package com.kenai.android.core

import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicBoolean

/** Which of the three pasted values this app refuses (KN-37 T2): enough to put one generic sentence under the right field. */
enum class FinanzasField { CLIENT_ID, CLIENT_SECRET, TOKEN }

/**
 * What the finanzas page can say after one action (KN-37 S1, S3, S4). NO outcome carries a pasted value, a length of one or a
 * character of one: the three secrets only ever reach [FinanzasConnect.connect]'s parameters and the client's call, and every
 * sentence here is chosen by the screen from the i18n catalogue.
 */
sealed interface FinanzasConnectOutcome {
    /** S2: finanzas answered with the contract. [base] is the address it answered on, which is not a secret. */
    data class Connected(val base: String) : FinanzasConnectOutcome

    /** S3: Cloudflare Access refused this client BEFORE finanzas saw the request: check the Client-Id and the Client-Secret. */
    data object AccessNotAuthorised : FinanzasConnectOutcome

    /** S3: finanzas does not know this device token. A different sentence from [AccessNotAuthorised], and it says what to check. */
    data object NotRecognised : FinanzasConnectOutcome

    /** S4: nothing answered. Nothing was saved, nothing was replaced and nothing is retried. */
    data object Offline : FinanzasConnectOutcome

    /** `429` or `503`: come back in [waitSeconds], the server's own figure (clamped by the client, from the contract for a 503). */
    data class Busy(val waitSeconds: Int) : FinanzasConnectOutcome

    /** A body this app cannot read, or a contract this app does not speak: nothing was saved. */
    data object Unreadable : FinanzasConnectOutcome

    /** A pasted value the unit's own parsers refuse: one generic sentence per field, and nothing left the phone. */
    data class Refused(val fields: List<FinanzasField>) : FinanzasConnectOutcome

    /** The check passed but the Keystore store would not keep it, so it is never reported as connected: the remedy is to disconnect (which removes the key) and connect again. */
    data object NotSaved : FinanzasConnectOutcome

    /** The owner asked to disconnect and the store said it went: the status is read from the store again, not assumed. */
    data object Disconnected : FinanzasConnectOutcome

    /** The owner asked to disconnect and the store said it could not: true is never reported, and a retry is offered. */
    data object DeleteFailed : FinanzasConnectOutcome

    /**
     * There is already a connection, so this one is refused before anything is sent or saved (D-B): the page offers no form
     * while a connection exists, and the model does not rely on that. The remedy is the one the sentence gives — disconnect
     * first — and [Disconnected] is what follows it.
     */
    data object NotAbsent : FinanzasConnectOutcome

    /**
     * The store would not say whether a connection exists: [FinanzasTokenStore.exists] THREW, so the status is UNKNOWN and
     * this page says so instead of guessing (R4-001). Nothing subtler reaches this: the real store's `exists()` is
     * `read() != null`, and `read()` never throws for bytes it cannot open — a Keystore that will not answer in time reads
     * ABSENT — so only a failure of the store itself, a preferences read for instance, lands here. Guessing «absent» would
     * offer a form whose save could replace the stored bytes, though only with credentials finanzas has just verified;
     * guessing «connected» would offer a Disconnect for nothing.
     */
    data object StatusUnavailable : FinanzasConnectOutcome
}

/**
 * Whether a connection exists, as the store answered it. UNKNOWN until it has been asked, which happens off the main thread,
 * and also when the store would not answer at all: that is never read as absent (R4-001).
 */
enum class FinanzasStatus { UNKNOWN, CONNECTED, ABSENT }

/**
 * Everything the page draws. [base] is the address a connection uses and it is always [FinanzasConnect.DEFAULT_BASE]: not a
 * secret, and not a setting either — nothing writes it, so nothing can disagree with the credentials (R1-001, L16). No field
 * of this class is ever one of the three pasted values.
 */
data class FinanzasConnectState(
    val status: FinanzasStatus = FinanzasStatus.UNKNOWN,
    val base: String = FinanzasConnect.DEFAULT_BASE,
    val busy: Boolean = false,
    val outcome: FinanzasConnectOutcome? = null,
)

/**
 * The page's state machine (KN-37 T2), with no Android in it: the store, the client, the two executors and the base-URL
 * validator are parameters, so a JVM test runs every outcome, every refusal and every thread here.
 *
 * Two things it exists for. First, the Keystore and the HTTPS call of the client both block, so every one of them runs on
 * [io] and never on the thread that called it, and a second tap while a call is in flight is ignored instead of queuing
 * another. Second, nothing is saved until finanzas itself answered: the app checks the pasted values with the client's own
 * `version` call and ONLY on [FinanzasResult.Connected] does it write them, so a wrong paste can never replace a working
 * connection.
 *
 * The address is not part of the connection any more: it is the constant [DEFAULT_BASE] and nothing stores a second address
 * beside the credentials, so the two can never disagree (R1-001, L16). The constant still goes through the https-only parser
 * before the client is called, as the safety net for whoever edits it later.
 *
 * Nothing here keeps a pasted value: they are parameters of [connect], they reach the parsers and the client, and they are
 * gone when the call returns. What survives is [FinanzasConnectState], which holds none of them (S1).
 */
class FinanzasConnect(
    private val store: FinanzasTokenStore,
    private val client: FinanzasClient,
    private val io: Executor,
    private val ui: Executor,
    private val parse: (String) -> BaseUrlParse = FinanzasBaseUrl::parse,
    private val publish: (FinanzasConnectState) -> Unit,
) {
    @Volatile
    private var current = FinanzasConnectState()
    private val working = AtomicBoolean(false)

    /** The state the page draws: [publish] was given it too, on [ui]. */
    fun state(): FinanzasConnectState = current

    /** Asks the store whether a connection exists, off the calling thread: CONNECTED, ABSENT, or UNKNOWN when it would not say. */
    fun start() = begin { now -> status(now, outcome = null) }

    /**
     * The three pasted values, and no address: there is only one, [DEFAULT_BASE]. Each value loses the whitespace at its
     * EDGES first — a paste carries a trailing space, a tab or a newline, and none of them may become a refusal — and nothing
     * inside a value is ever touched, so a blank where none belongs is still refused by the parser that owns the field. Then
     * the values are CHECKED against finanzas with the client's own call, and saved only on `Connected` (S1, S5): the store
     * is never touched before that, so a wrong paste changes nothing.
     */
    fun connect(clientId: String, clientSecret: String, token: String) = begin { now ->
        val known = status(now, FinanzasConnectOutcome.NotAbsent)
        if (known.status != FinanzasStatus.ABSENT) known else when (val parsed = parse(DEFAULT_BASE)) {
            // Only reachable by editing the constant: a build this app cannot reach anything from, so nothing was sent and
            // nothing was saved, which is what «sin conexión» means (S4). There is no address for the owner to fix.
            is BaseUrlParse.Rejected -> now.copy(outcome = FinanzasConnectOutcome.Offline)
            is BaseUrlParse.Accepted -> check(now, parsed.url, clientId.trim(), clientSecret.trim(), token.trim())
        }
    }

    /** «Desconectar», and the remedy a save that could not be kept offers: all three go, and the status is read again (S1). */
    fun disconnect() = begin { now ->
        val gone = delete()
        val after = status(now, if (gone) FinanzasConnectOutcome.Disconnected else FinanzasConnectOutcome.DeleteFailed)
        // R2-001: a delete that reported true while the store still answers that a connection exists is not a disconnection.
        // «Desconectado» is never shown beside CONNECTED: the owner gets the failure, whose retry is what finishes the job.
        if (gone && after.status == FinanzasStatus.CONNECTED) after.copy(outcome = FinanzasConnectOutcome.DeleteFailed) else after
    }

    /** The check itself: the three values with the unit's own parsers, finanzas' answer, and the save only on `Connected`. */
    private fun check(now: FinanzasConnectState, url: FinanzasBaseUrl, clientId: String, clientSecret: String, token: String): FinanzasConnectState {
        val refused = refused(clientId, clientSecret, token)
        if (refused.isNotEmpty()) return now.copy(outcome = FinanzasConnectOutcome.Refused(refused))
        val access = FinanzasAccess.parse(clientId, clientSecret)
            ?: return now.copy(outcome = FinanzasConnectOutcome.Refused(listOf(FinanzasField.CLIENT_ID, FinanzasField.CLIENT_SECRET)))
        val device = FinanzasToken.parse(token) ?: return now.copy(outcome = FinanzasConnectOutcome.Refused(listOf(FinanzasField.TOKEN)))
        val credentials = FinanzasCredentials.of(access, device)
        return when (val answer = client.version(url, credentials)) {
            is FinanzasResult.Connected -> if (save(credentials)) {
                now.copy(status = FinanzasStatus.CONNECTED, base = url.value, outcome = FinanzasConnectOutcome.Connected(url.value))
            } else {
                // The check passed and the store would not keep it: never «conectado» over credentials a restart could lose, and
                // the status is whatever the store answers now — a Keystore key this app keeps but refuses makes save false (D1).
                status(now, FinanzasConnectOutcome.NotSaved)
            }
            // S3: the two refusals keep their own sentences and the owner is told a different thing to check for each.
            FinanzasResult.AccessNotAuthorised -> now.copy(outcome = FinanzasConnectOutcome.AccessNotAuthorised)
            FinanzasResult.NotRecognised -> now.copy(outcome = FinanzasConnectOutcome.NotRecognised)
            // S4: no answer at all is «sin conexión»; nothing was saved and nothing is retried.
            FinanzasResult.Offline -> now.copy(outcome = FinanzasConnectOutcome.Offline)
            is FinanzasResult.RateLimited -> now.copy(outcome = FinanzasConnectOutcome.Busy(answer.retryAfterSeconds))
            FinanzasResult.Busy -> now.copy(outcome = FinanzasConnectOutcome.Busy(SERVER_BUSY_SECONDS))
            // A body that cannot be read, and a contract this app does not speak: the same answer to the owner, and no save.
            is FinanzasResult.BadToken, FinanzasResult.Unreadable, is FinanzasResult.WrongContract ->
                now.copy(outcome = FinanzasConnectOutcome.Unreadable)
        }
    }

    /**
     * Which of the three values the parsers refuse, each judged on its own: [FinanzasAccess.parse] answers for the PAIR, so
     * each half is paired with [ACCEPTABLE], a value the format takes. One generic sentence per field (S1): nothing here says
     * which character failed or how long the value was.
     */
    private fun refused(clientId: String, clientSecret: String, token: String): List<FinanzasField> = buildList {
        if (FinanzasAccess.parse(clientId, ACCEPTABLE) == null) add(FinanzasField.CLIENT_ID)
        if (FinanzasAccess.parse(ACCEPTABLE, clientSecret) == null) add(FinanzasField.CLIENT_SECRET)
        if (FinanzasToken.parse(token) == null) add(FinanzasField.TOKEN)
    }

    /**
     * Runs [action] on [io] and publishes what it answers on [ui]; a call already in flight makes this one a no-op, which is
     * what makes a second tap harmless. A busy state is published first, so the page can never offer the same call twice.
     */
    private fun begin(action: (FinanzasConnectState) -> FinanzasConnectState) {
        if (!working.compareAndSet(false, true)) return
        deliver(current.copy(busy = true, outcome = null))
        io.execute {
            val next = try {
                action(current)
            } catch (_: Exception) {
                // Nothing is guessed at when the platform fails unexpectedly: nothing was saved, and it reads as no answer.
                current.copy(outcome = FinanzasConnectOutcome.Offline)
            }
            // The completed state becomes [current] BEFORE [working] is released (R2-001): released first, a tap landing in
            // that gap was accepted, started from the state before this answer, and this answer then went back over its busy
            // state. Delivering first also keeps the publications in the order of the assignments, so no stale state can be
            // published after a newer one.
            deliver(next.copy(busy = false))
            working.set(false)
        }
    }

    private fun deliver(next: FinanzasConnectState) {
        current = next
        ui.execute { publish(next) }
    }

    /**
     * Reads whether a connection exists and keeps [outcome] beside it. A store that throws — [FinanzasTokenStore.exists]
     * itself, not a Keystore that cannot open a value, which [FinanzasTokenStore.read] answers as absent — leaves the status
     * UNKNOWN and says so (R4-001), and the sentence about [outcome] gives way to that one: guessed absent, the page would
     * offer a form whose save could replace credentials that are still stored.
     */
    private fun status(now: FinanzasConnectState, outcome: FinanzasConnectOutcome?): FinanzasConnectState {
        val status = readStatus()
            ?: return now.copy(status = FinanzasStatus.UNKNOWN, outcome = FinanzasConnectOutcome.StatusUnavailable)
        return now.copy(status = status, outcome = outcome)
    }

    /** What [store] answers, or null when the call itself failed: null is «it could not be asked», never «nothing stored». */
    private fun readStatus(): FinanzasStatus? = try {
        if (store.exists()) FinanzasStatus.CONNECTED else FinanzasStatus.ABSENT
    } catch (_: Exception) {
        null
    }

    private fun save(credentials: FinanzasCredentials): Boolean = try {
        store.save(credentials)
    } catch (_: Exception) {
        false
    }

    private fun delete(): Boolean = try {
        store.delete()
    } catch (_: Exception) {
        false
    }

    companion object {
        /**
         * Where finanzas lives, and the only address the app has (KN-37 L13 decision A, fixed by L16): the tunnel with
         * Cloudflare Access in front, https on 443. This is the one place in the app that writes this literal, and it is an
         * address and never a credential. Nothing stores it beside the credentials: changing it would be a new unit.
         */
        const val DEFAULT_BASE = "https://finanzas.abitog.com"

        /** The contract's server-side wait for a `503`, and the only wait the client cannot carry itself. */
        const val SERVER_BUSY_SECONDS = 2

        /** A value [FinanzasAccess.parse] takes, so each half of the pair is judged on its own and never by its length. */
        private const val ACCEPTABLE = "x"
    }
}
