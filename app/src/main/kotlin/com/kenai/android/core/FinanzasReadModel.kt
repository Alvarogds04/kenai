package com.kenai.android.core

import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Which of the five read pages a [FinanzasReadModel] drives: it decides the route, whether a month is sent and which empty
 * rule applies. Two of the five choose their month and always send it (S11, Q10); `/plan`, `/meses` and `/categorias` never
 * do (L5: the plan page asks without a month and shows the month finanzas answers).
 */
enum class FinanzasPage {
    MOVIMIENTOS,
    MESES,
    CATEGORIAS,
    PLAN,
    DASHBOARD,
    ;

    /** S11, Q10: the pages the owner chooses a month on, and therefore the only two that ever carry `mes`. */
    val choosesTheMonth: Boolean get() = this == MOVIMIENTOS || this == DASHBOARD
}

/**
 * One decoded answer, as [FinanzasRead] handed it over: the client's own types, so nothing is re-decoded, recomputed or
 * defaulted on the way to a page (S4, S9, S10). It is what a state that carries an answer carries.
 */
sealed interface FinanzasAnswer {
    data class Movements(val answer: FinanzasMovements) : FinanzasAnswer
    data class Months(val answer: FinanzasMonths) : FinanzasAnswer
    data class Categories(val answer: FinanzasCategories) : FinanzasAnswer
    data class Plan(val answer: FinanzasPlan) : FinanzasAnswer
    data class Dashboard(val answer: FinanzasDashboard) : FinanzasAnswer
}

/**
 * What a finanzas page is in (S2, S3, S7, S8), decided here and drawn in T5. A page shows one of these and nothing else:
 * [Loading], an answer ([Loaded], [Empty], [MoreThanShown], [Inconsistent]), or the one cause of a read that did not answer
 * ([Unavailable], with the client's own per-cause value — never a second vocabulary of failures).
 *
 * The two list routes have an empty sentence and the other three do not: `/movimientos` is [Empty] only when `movements` is
 * empty **and** `total` is 0, and `/meses` is [Empty] when `months` is empty — the server sends no `noData` on any of these
 * five routes (S2-der, Q1), so there is no flag to wait for. An empty `/categorias`, plan or dashboard answer is [Loaded]:
 * the document gives those three no empty sentence, and inventing one here would decide T5's wording.
 *
 * [`total` that contradicts the rows][Inconsistent]: `total` SMALLER than the rows shown, or negative. The document asks
 * this model to decide it, and this is the decision: the two figures cannot be shown as if they agreed, and neither is
 * dropped to 0 or used to overrule the other, so the page is told the answer does not add up and T5 writes one sentence for
 * it. It is a state of its own rather than `unavailable(NotUnderstood)` because the bytes WERE understood — the client
 * decoded them, and `total` came from the answer — so saying «no se entiende» would tell the owner something false about
 * what finanzas sent. A `total` GREATER than the rows is not a contradiction at all: that is [MoreThanShown] (S3).
 */
sealed interface FinanzasReadState {
    /** Nothing has been asked yet: not a read in flight and not an answer. The page offers its month from here. */
    data object NotAsked : FinanzasReadState

    /** One read of [month] is in flight. [month] is the month the call carries: `null` on the three pages without one. */
    data class Loading(val month: FinanzasMonth?) : FinanzasReadState

    /** An answer with nothing to add: every figure of it is the server's and the page draws them as they came (S4). */
    data class Loaded(val answer: FinanzasAnswer) : FinanzasReadState

    /** «sin movimientos» / «sin meses»: no rows and no count, which is not the same sentence as a figure of 0 (S2, S2-der). */
    data class Empty(val answer: FinanzasAnswer) : FinanzasReadState

    /** S3: `total` is GREATER than the rows shown, so the page says there is more instead of drawing a complete list. */
    data class MoreThanShown(val answer: FinanzasAnswer) : FinanzasReadState

    /** See the KDoc above: `total` smaller than the rows, or negative. Never drawn as if the figures agreed. */
    data class Inconsistent(val answer: FinanzasAnswer) : FinanzasReadState

    /** One cause, exactly as [FinanzasRead] answered it: `Busy`, `RateLimited`, `Offline`, `NotRecognised`, … (S7). Never retried. */
    data class Unavailable(val cause: FinanzasReadResult<Nothing>) : FinanzasReadState
}

/**
 * The read model of ONE finanzas page (KN-38 T3), in the shape of [FinanzasConnect]: no Android in it, the client, the
 * executors, the credentials and the publisher are parameters, and a JVM test runs every state, every cause and every thread.
 *
 * It decides WHEN to read and WHAT the page is in. It formats nothing (T4) and draws nothing (T5): the answer travels as the
 * client's own decoded type, no figure is recomputed, no `null` becomes a 0 and no month is derived from another (S4, S9).
 *
 * **When**, exactly (S8): one read per page entry ([enter]) and one per explicit month change ([choose]); no timer, no
 * polling, no refresh on resume and no retry — a `429`, a `503` or no answer at all is a state to show, and a second call is
 * the owner's next action, never this model's own. The month is a [FinanzasMonth], so a month that is not `YYYY-MM` reaches
 * nothing (it answers [FinanzasReadResult.BadMonth] and no call is made), and the three pages without a month never receive
 * one.
 *
 * **What stays**: nothing. The answer lives in [FinanzasReadState], in memory, and [close] drops it when the page leaves
 * (Q8); this file writes nothing anywhere — no preference file, no database, no Keystore — and the credentials are the
 * caller's own store read (`{ store.read() }`, the same `FinanzasTokenStore.read()` KN-37's wiring uses) asked on [io] at
 * each call — never kept here, never printed, never part of a state.
 *
 * **Threads and the one flight**: the blocks — the store read and the HTTPS call — run on [io], and a state reaches the page
 * on [ui]. [working] is the same atomic in-flight flag as KN-37's: a request while one is in flight starts no second call.
 * A late answer never lands on a newer month: every accepted request has its own token, and the token is checked under
 * [lock] both where the state becomes current and where it is published.
 */
class FinanzasReadModel(
    private val page: FinanzasPage,
    private val read: FinanzasRead,
    private val credentials: () -> FinanzasCredentials?,
    private val io: Executor,
    private val ui: Executor,
    private val publish: (FinanzasReadState) -> Unit,
) {
    /**
     * The one address of the app (KN-37 L16), read through the same https-only parser so this file names no address of its
     * own and no month can ride in an address. Only a constant this build cannot reach with answers `null`: nothing is sent.
     */
    private val base: FinanzasBaseUrl? = (FinanzasBaseUrl.parse(FinanzasConnect.DEFAULT_BASE) as? BaseUrlParse.Accepted)?.url

    private val working = AtomicBoolean(false)
    private val lock = Any()

    /**
     * The state the page draws, the token of the request it belongs to, and whether the page has left: guarded by [lock], so
     * the three can never disagree with each other.
     */
    private var current: FinanzasReadState = FinanzasReadState.NotAsked
    private var flight = 0L
    private var left = false

    /** The state the page draws, as it was last accepted: [FinanzasReadState.NotAsked] until the page is entered. */
    fun state(): FinanzasReadState = synchronized(lock) { current }

    /** One read of this page, on entry and again on every entry: nothing of the last answer is reused (S8, Q8). */
    fun enter(month: FinanzasMonth? = null) = ask(month)

    /**
     * The owner's explicit month change, from the value the page shows: it is validated by [FinanzasMonth.parse] first, so
     * `2026-3` asks nothing and says why, and never reaches the transport.
     */
    fun choose(typed: String) {
        val month = FinanzasMonth.parse(typed)
        if (month == null) refuse(FinanzasReadResult.BadMonth) else ask(month)
    }

    /**
     * The page left: the answer is dropped and nothing of it is published afterwards — not the state that was in flight and
     * not one already waiting in [ui]. No executor is shut down and none is owned here: the two are the caller's, and a page
     * that comes back builds a new model and reads again.
     */
    fun close() {
        synchronized(lock) { left = true }
    }

    /**
     * One read of [month] — the month the page chose, and `null` on the three pages that have none. A page that chooses the
     * month is never read without one (Q10, S11): there is no default month here, so it answers [FinanzasReadResult.BadMonth]
     * instead of asking finanzas a question the owner did not ask.
     */
    private fun ask(month: FinanzasMonth?) {
        val asked = if (page.choosesTheMonth) month else null
        if (page.choosesTheMonth && asked == null) {
            refuse(FinanzasReadResult.BadMonth)
            return
        }
        val token = take() ?: return
        deliver(token, FinanzasReadState.Loading(asked))
        io.execute {
            try {
                deliver(token, readState(asked))
            } catch (_: Exception) {
                // Nothing is guessed at when a call fails unexpectedly: it reads as no answer, and never as an answer.
                deliver(token, unavailable(FinanzasReadResult.Offline))
            } finally {
                // Released whatever happened, and AFTER the state was delivered: a read that failed or threw can neither
                // stop the page from reading again nor let a new request start from a state this one overwrote (R2-001).
                working.set(false)
            }
        }
    }

    /** A request that cannot be made: it publishes its one cause and never touches the network or the store. */
    private fun refuse(cause: FinanzasReadResult<Nothing>) {
        val token = take() ?: return
        deliver(token, unavailable(cause))
        working.set(false)
    }

    /**
     * The one flight of the page: the new request's token, or `null` when the page was left or a read is already running.
     * A request that is not accepted changes nothing at all — the answer in flight still lands, and the ignored month is what
     * the owner can ask for once it has.
     */
    private fun take(): Long? {
        if (!working.compareAndSet(false, true)) return null
        synchronized(lock) {
            if (left) {
                working.set(false)
                return null
            }
            flight += 1
            return flight
        }
    }

    /**
     * One state for the page, when it is still this request's to publish. A state of an older token — the answer of a month
     * the owner has already left — and any state after [close] are dropped whole, and the check is under [lock] in BOTH
     * places: where the state becomes [current] and where it reaches [ui], because a publish can still be waiting there when
     * the page has moved on.
     */
    private fun deliver(token: Long, next: FinanzasReadState) {
        val accepted = synchronized(lock) {
            if (left || token != flight) false else {
                current = next
                true
            }
        }
        if (accepted) ui.execute { if (stillCurrent(token)) publish(next) }
    }

    private fun stillCurrent(token: Long): Boolean = synchronized(lock) { !left && token == flight }

    /**
     * One read of this page's route, and only through [FinanzasRead]'s five calls: this file builds no URL, appends no
     * `mes` and never speaks to the transport. A build that cannot reach finanzas and a store that will not answer both read
     * as no answer at all — nothing is guessed and nothing is shown as data.
     */
    private fun readState(month: FinanzasMonth?): FinanzasReadState {
        val url = base ?: return unavailable(FinanzasReadResult.Offline)
        val who = credentialsOrNull() ?: return unavailable(FinanzasReadResult.Offline)
        return when (page) {
            FinanzasPage.MOVIMIENTOS -> shown(read.movimientos(url, who, requireNotNull(month)), ::movementsState)
            FinanzasPage.MESES -> shown(read.meses(url, who), ::monthsState)
            FinanzasPage.CATEGORIAS -> shown(read.categorias(url, who), asLoaded(FinanzasAnswer::Categories))
            FinanzasPage.PLAN -> shown(read.plan(url, who), asLoaded(FinanzasAnswer::Plan))
            FinanzasPage.DASHBOARD -> shown(read.dashboard(url, who, requireNotNull(month)), asLoaded(FinanzasAnswer::Dashboard))
        }
    }

    /** The credentials of the caller's store, read now and kept nowhere: a store that will not answer is no answer either. */
    private fun credentialsOrNull(): FinanzasCredentials? = try {
        credentials()
    } catch (_: Exception) {
        null
    }

    /** A decoded answer, then what this page says about it; a failure keeps the client's own cause (S7). */
    private fun <T : Any> shown(result: FinanzasReadResult<T>, rule: (T) -> FinanzasReadState): FinanzasReadState =
        when (result) {
            is FinanzasReadResult.Loaded -> rule(result.data)
            else -> unavailable(result)
        }

    /** A route with no empty and no «hay más» rule: the answer is shown exactly as it came. */
    private fun <T : Any> asLoaded(wrap: (T) -> FinanzasAnswer): (T) -> FinanzasReadState = { FinanzasReadState.Loaded(wrap(it)) }

    /**
     * S2-der, S3, and the document's own decision about a contradiction: `total` greater than the rows is «hay más»; smaller
     * than the rows, or negative, is [FinanzasReadState.Inconsistent]; no rows and `total` 0 is the empty sentence, because
     * this route sends no `noData` and an empty valid month and a month that does not exist are the same bytes.
     */
    private fun movementsState(rows: FinanzasMovements): FinanzasReadState {
        val answer = FinanzasAnswer.Movements(rows)
        val shown = rows.movements.size.toLong()
        return when {
            rows.total > shown -> FinanzasReadState.MoreThanShown(answer)
            rows.total < 0 || rows.total < shown -> FinanzasReadState.Inconsistent(answer)
            shown == 0L -> FinanzasReadState.Empty(answer)
            else -> FinanzasReadState.Loaded(answer)
        }
    }

    /** «sin meses» only when the server listed none: a month with a `count` of 0 is a month and stays in the list (S2, Q9). */
    private fun monthsState(months: FinanzasMonths): FinanzasReadState = when {
        months.months.isEmpty() -> FinanzasReadState.Empty(FinanzasAnswer.Months(months))
        else -> FinanzasReadState.Loaded(FinanzasAnswer.Months(months))
    }

    /**
     * The cause of one read, as the client answered it — the same type, so a page keeps KN-37's table and no second
     * vocabulary. Every case of [FinanzasReadResult] except [FinanzasReadResult.Loaded] IS a `FinanzasReadResult<Nothing>`
     * (a failure carries no answer), and [shown] calls this only where nothing was loaded.
     */
    @Suppress("UNCHECKED_CAST")
    private fun unavailable(result: FinanzasReadResult<*>): FinanzasReadState =
        FinanzasReadState.Unavailable(result as FinanzasReadResult<Nothing>)
}
