package com.kenai.android.core

import java.util.concurrent.Executor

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
 * [Loading], an answer ([Loaded], [Empty], [MoreThanShown], [Inconsistent]), the one cause of a read that did not answer
 * ([Unavailable], with the client's own per-cause value — never a second vocabulary of failures), or [NoKey] / [KeyUnreadable],
 * which are neither a cause nor an answer: there was no usable device key to ask with, so finanzas was never reached.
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

    /**
     * There is no device key to ask with: the caller's store answered `null` (nothing saved, which is not the same as a key
     * that would not open — see [KeyUnreadable]). ZERO calls left the phone, so this is neither an answer nor a cause the
     * client reported — and it is deliberately NOT [Unavailable] with [FinanzasReadResult.Offline]: a missing key is not «sin
     * conexión», where the network may be perfectly fine, and telling the owner that would hide the only thing that fixes it.
     *
     * **What T5 must show, and only this:** «no hay clave guardada: ve a Ajustes › Finanzas» — a sentence that points at the
     * fix, the key saved in Ajustes › Finanzas (KN-37). Never the «sin conexión» sentence of `Offline`, never a wait, and no
     * retry button: nothing is retried here, and the owner's next action is to save a key, not to tap again.
     */
    data object NoKey : FinanzasReadState

    /**
     * The caller's store THREW while reading the key (R3-001): a saved key may well exist and could not be opened just now. It
     * is [NoKey]'s opposite in advice, and a state of its own for that reason — the key is not known to be missing, so telling
     * the owner to save one could make them replace a key that is still there. ZERO calls left the phone, and this is NOT
     * [Unavailable] with [FinanzasReadResult.Offline]: finanzas was never asked and the network may be fine.
     *
     * Nothing of the failure travels: the state carries no message, no exception and no secret, because a Keystore's text is
     * not the owner's sentence and may quote what it failed to read. Nothing is retried and no outcome is remembered: a later
     * read asks the store again, so a store that recovers answers with data.
     *
     * **What T5 must show, and only this:** «no se pudo leer la clave guardada (puede ser temporal); no la reemplaces: vuelve
     * a intentarlo» — never the «sin conexión» sentence of `Offline`, never the exception's own text, and no retry button.
     */
    data object KeyUnreadable : FinanzasReadState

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
 * **Threads, the one flight and the order of states**: the blocks — the store read and the HTTPS call — run on [io], never
 * under [lock], and a state reaches the page on [ui]. Every transition of this model — claiming the flight, keeping a month
 * for after it, bumping the token, recording [current], enqueuing the [ui] publication that belongs to it, releasing the
 * flight, handing the kept month to the next read and [close] — happens inside ONE `synchronized (lock)` section, so «is a
 * read in flight?» and its consequence can never be separated by a settle: either the flight is still held and the month is
 * kept (and the settle that releases the flight, taking the same lock afterwards, necessarily sees it), or the settle ran
 * first and the month is claimed as an ordinary read. There is no third outcome, and no part of a transition can be
 * observed half-done by another thread.
 *
 * **A sequence, not only a token**: every recorded state carries a monotonic sequence number, and a state reaches the page
 * only while BOTH its token and its sequence are still the newest, checked under [lock] inside the [ui] task. A token alone
 * would let the [Loading] and the answer of the SAME flight arrive in the wrong order — a [ui] that is not FIFO — and a late
 * [Loading] would replace an answer with nothing running behind it (R3-003). So a state that has been SUPERSEDED before its
 * [ui] task runs is never drawn, whatever order [ui] delivers its tasks in.
 *
 * **What the check does not promise**: the check and the publish are not one section — [show] takes [lock] to check and then
 * publishes OUTSIDE it — so with a SERIAL [ui] publication order is also the order the checks passed in, which is what T5
 * must have: the main looper, reached with `main.post`, and never a `context.mainExecutor` (which throws
 * `RejectedExecutionException` once the looper quits). With a CONCURRENT [ui] executor two publications that both passed their
 * own check can still be drawn in reverse order — each was the newest when its task checked, and the one that checked first
 * may reach the page last — so this model promises no ordering an executor it does not own could take away.
 *
 * **Three things T5 must know** (none of them is a behaviour T5 may rely on): (a) a bad explicit [choose] made while a month
 * is kept shows [Unavailable] with `FinanzasReadResult.BadMonth` at once, while that kept month is read — with no [Loading]
 * in between — so T5 draws `BadMonth` as «the month typed is not valid» and expects the kept month's answer to replace it;
 * (b) [enter] without a month on a page that chooses one replaces loaded figures with `BadMonth`, so T5 never calls it that
 * way and always gives a month-selecting page a valid month on entry; (c) an [io] or [ui] executor that throws (a shut-down
 * executor) leaves the page on [Loading] with nothing behind it — pre-existing in KN-37, unreachable through `main.post`
 * and a single-thread [io] executor, which is the wiring this model is built for.
 *
 * **The two executors are enqueued under [lock] and never owned here**: `Executor.execute` may run a task inline on the
 * calling thread, as the tests' `direct` executor does, so the monitor is deliberately the re-entrant JVM monitor and this
 * model never blocks on another thread while holding it; a publisher that waits for another thread needing this model would
 * deadlock, and none does.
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

    private val lock = Any()

    /**
     * Everything a transition touches: the state the page draws and the sequence of the newest state recorded in it, the
     * token of the newest accepted request and whether one is in flight, the month kept for after it, and whether the page
     * has left. One [lock] guards all of them, and no transition changes two of them in two steps (class KDoc).
     */
    private var current: FinanzasReadState = FinanzasReadState.NotAsked
    private var newest = 0L
    private var flight = 0L
    private var flying = false
    private var pending: FinanzasReadState.Loading? = null
    private var left = false

    /** The state the page draws, as it was last accepted: [FinanzasReadState.NotAsked] until the page is entered. */
    fun state(): FinanzasReadState = synchronized(lock) { current }

    /**
     * One read of this page, on entry and again on every entry: nothing of the last answer is reused (S8, Q8). An entry that
     * cannot be accepted because a read is in flight — with a month or without one — changes NOTHING: no token, no state, no
     * publication, no call, and the answer in flight still lands (TV-003). An entry is not a choice.
     */
    fun enter(month: FinanzasMonth? = null) = ask(month, explicit = false)

    /**
     * The owner's explicit month change, from the value the page shows: it is validated by [FinanzasMonth.parse] first, so
     * `2026-3` asks nothing and says why, and never reaches the transport. Unlike an entry, an explicit choice is never
     * dropped: made while a read is in flight it is kept and read when that flight ends (the latest winning), and a month
     * that is not `YYYY-MM` is answered [FinanzasReadResult.BadMonth] at once, ending the answer on its way without losing a
     * month already kept.
     */
    fun choose(typed: String) {
        val month = FinanzasMonth.parse(typed)
        if (month == null) refuse(FinanzasReadResult.BadMonth) else ask(month, explicit = true)
    }

    /**
     * The page left: the answer and the month kept waiting are dropped with it, the flight is released and [state] is
     * [FinanzasReadState.NotAsked] again, so no figure of a page that is gone stays readable (Q8, R1-001). Nothing is
     * published or read afterwards, and the sequence moves on so a publication still waiting on [ui] is stale. No executor
     * is shut down and none is owned here: the two are the caller's, and a page that comes back builds a new model.
     */
    fun close() {
        synchronized(lock) {
            left = true
            flying = false
            pending = null
            current = FinanzasReadState.NotAsked
            newest += 1
        }
    }

    /**
     * One read of [month] — the month the page chose, `null` on the three pages that have none. A page that chooses the month
     * is never read without one (Q10, S11): there is no default month here, so it answers [FinanzasReadResult.BadMonth]
     * instead of asking finanzas a question the owner did not ask.
     *
     * One flight, and one thing a request made meanwhile may keep: an explicit month change ([explicit]) is held as [pending]
     * — the latest winning, the months in between never read — and read when that flight ends (S8, R3-001). The claim, the
     * kept month, its [Loading] state and its token are decided in ONE section, so no settle can slip between them (TV-001).
     */
    private fun ask(month: FinanzasMonth?, explicit: Boolean) {
        val asked = if (page.choosesTheMonth) month else null
        if (page.choosesTheMonth && asked == null) {
            if (explicit) refuse(FinanzasReadResult.BadMonth) else refuseEntry(FinanzasReadResult.BadMonth)
            return
        }
        val next = FinanzasReadState.Loading(asked)
        var token = 0L
        var start = false
        synchronized(lock) {
            if (left) return
            if (!flying) {
                flying = true
                flight += 1
                token = flight
                record(flight, next)
                start = true
            } else if (explicit) {
                flight += 1
                pending = next
                record(flight, next)
            }
        }
        if (start) io.execute { read(token, asked) }
    }

    /**
     * A choice that cannot be a read: its one cause, never the network. It is the page's state at once, and the token moves
     * on so an answer already travelling can no longer replace it; the flight, if any, is left to [settle], which still
     * reads the month kept for after it. Nothing is claimed and nothing is released here (TV-003).
     */
    private fun refuse(cause: FinanzasReadResult<Nothing>) {
        synchronized(lock) {
            if (left) return
            flight += 1
            record(flight, unavailable(cause))
        }
    }

    /**
     * An ENTRY that cannot be a read (no month on a page that chooses one) while a read is in flight: ignored whole — no
     * token, no state, no publication — because a page re-entered without a month is not a choice and must not throw away
     * the answer on its way (TV-003). With nothing in flight the same answer is shown, as it always was.
     */
    private fun refuseEntry(cause: FinanzasReadResult<Nothing>) {
        synchronized(lock) {
            if (left || flying) return
            flight += 1
            record(flight, unavailable(cause))
        }
    }

    /**
     * The state the page is in, recorded and published: [current] becomes [next], the sequence moves on and the [ui] task that
     * publishes it is enqueued — all in ONE section, so the publication is always ahead of anything the settle that follows
     * can start, and its sequence can never be older than a state recorded before it. Must be called holding [lock].
     */
    private fun record(token: Long, next: FinanzasReadState) {
        current = next
        newest += 1
        val mine = newest
        ui.execute { show(token, mine, next) }
    }

    /** The [ui] half of [record]: the state reaches the page only while it is still the newest one of the newest flight. */
    private fun show(token: Long, mine: Long, next: FinanzasReadState) {
        if (synchronized(lock) { !left && token == flight && mine == newest }) publish(next)
    }

    /**
     * The flight ends: released and, in the SAME section, the month kept meanwhile — if there is one — is taken and handed to
     * the next read, so the read that releases the flight can never miss a month kept before it and no month is ever left
     * waiting for a flight that is over. The [io] task that runs it is enqueued outside the section: the call is not a
     * transition and the transport never runs inside the lock.
     */
    private fun settle() {
        var month: FinanzasMonth? = null
        var hand = false
        var token = 0L
        synchronized(lock) {
            flying = false
            val kept = pending
            if (!left && kept != null) {
                pending = null
                flying = true
                token = flight
                month = kept.month
                hand = true
            }
        }
        if (hand) io.execute { read(token, month) }
    }

    /**
     * One read of [month] for [token], off [lock]: the store read and the HTTPS call are the only work that runs outside it. A
     * [close] or a newer choice before the call is a read that asks nothing; one after it is an answer dropped whole, and
     * [settle] runs on every path — the `finally` is the only place the flight is released (R2-001).
     */
    private fun read(token: Long, month: FinanzasMonth?) {
        try {
            if (!synchronized(lock) { !left && token == flight }) return
            val answer = try {
                readState(month)
            } catch (_: Exception) {
                unavailable(FinanzasReadResult.Offline)
            }
            synchronized(lock) {
                if (!left && token == flight) record(token, answer)
            }
        } finally {
            settle()
        }
    }

    /**
     * One read of this page's route, and only through [FinanzasRead]'s five calls: this file builds no URL, appends no
     * `mes` and never speaks to the transport. A build that cannot reach finanzas reads as no answer at all; a store that
     * answered `null` is [FinanzasReadState.NoKey], one that threw while reading the key is [FinanzasReadState.KeyUnreadable],
     * and neither asks anything, because nothing is guessed and nothing is shown as data.
     */
    private fun readState(month: FinanzasMonth?): FinanzasReadState {
        val url = base ?: return unavailable(FinanzasReadResult.Offline)
        val stored = try {
            credentials()
        } catch (_: Exception) {
            return FinanzasReadState.KeyUnreadable
        }
        val who = stored ?: return FinanzasReadState.NoKey
        return when (page) {
            FinanzasPage.MOVIMIENTOS -> shown(read.movimientos(url, who, requireNotNull(month)), ::movementsState)
            FinanzasPage.MESES -> shown(read.meses(url, who), ::monthsState)
            FinanzasPage.CATEGORIAS -> shown(read.categorias(url, who), asLoaded(FinanzasAnswer::Categories))
            FinanzasPage.PLAN -> shown(read.plan(url, who), asLoaded(FinanzasAnswer::Plan))
            FinanzasPage.DASHBOARD -> shown(read.dashboard(url, who, requireNotNull(month)), asLoaded(FinanzasAnswer::Dashboard))
        }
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
