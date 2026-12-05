package com.kenai.android.core

import java.io.IOException

/**
 * A calendar month as the contract spells it, `YYYY-MM` (S11): the type exists so an invalid month **cannot** be sent — a
 * caller can only hold one by [parse]ing a shape that is a real month of a real year, and no read call takes a raw string.
 * Nothing else of a month is decided here: which month a page asks about is the page's, and the server's answer is the
 * answer.
 */
@JvmInline
value class FinanzasMonth private constructor(val value: String) {
    override fun toString(): String = value

    companion object {
        /** `2026-03` and nothing looser: no `2026-3`, no year `0000`, no month 00 or 13, no trailing newline and no date. */
        private val SHAPE = Regex("""(?!0000)\d{4}-(0[1-9]|1[0-2])""")

        fun parse(typed: String): FinanzasMonth? = typed.takeIf { SHAPE.matches(it) }?.let(::FinanzasMonth)
    }
}

/**
 * The paths and queries of T2a's three reads, beside [FinanzasRequest.VERSION_PATH] and built the same way: the base URL is
 * never touched, no credential is ever in a path or a query (KN-37 S5), and only a [FinanzasMonth] is ever appended, so a
 * month cannot arrive unvalidated or half-encoded.
 *
 * `limit`, `offset`, `cursor` and `currency` are NOT sent: they are PLANNED by the contract and the deployed server ignores
 * them silently, so sending one would only pretend the answer was paged (S8).
 */
object FinanzasReadRequest {
    const val MOVIMIENTOS_PATH = "/api/v1/movimientos"
    const val MESES_PATH = "/api/v1/meses"
    const val CATEGORIAS_PATH = "/api/v1/categorias"

    /** Q9: `incluirInternos` defaults to true on the server, so the app sends it explicitly and the rows never depend on a default. */
    const val INCLUDING_INTERNAL = "incluirInternos=1"

    fun movimientos(month: FinanzasMonth): String = "$MOVIMIENTOS_PATH?mes=${month.value}&$INCLUDING_INTERNAL"

    fun meses(): String = MESES_PATH

    fun categorias(): String = CATEGORIAS_PATH
}

/**
 * The read half of the HTTP the client needs. The phone's [FinanzasTransport] implementation (`app/FinanzasHttpsTransport`)
 * implements this one too, and both go through its ONE private exchange: the three credential headers are built and applied
 * in a single place, so a read call cannot carry a different request from the version call (KN-38, item 3).
 */
fun interface FinanzasReadTransport {
    /** `GET` [path] — already validated, `YYYY-MM` included — with the headers [FinanzasRequest] builds. No retry. */
    fun get(base: FinanzasBaseUrl, credentials: FinanzasCredentials, path: String): FinanzasResponse
}

/**
 * The read client of the movimientos, months and categories routes (KN-38 T2a): one call per action, no retry, no timer, no
 * cache and nothing written anywhere. It decodes what arrived and hands the caller a [FinanzasReadResult]; it formats no
 * figure and reconciles none of them, because the bytes are the answer (S9, S10).
 *
 * A failure to reach finanzas — no network, DNS, a timeout, a TLS failure, an address that cannot be opened — is
 * [FinanzasReadResult.Offline] and never a crash of the app.
 */
class FinanzasRead(private val transport: FinanzasReadTransport) {
    /**
     * The movimientos of [typed], or [FinanzasReadResult.BadMonth] without asking anything when it is not `YYYY-MM`: the
     * month is validated BEFORE the transport is called, never appended raw.
     */
    fun movimientos(base: FinanzasBaseUrl, credentials: FinanzasCredentials, typed: String): FinanzasReadResult<FinanzasMovements> =
        FinanzasMonth.parse(typed)?.let { movimientos(base, credentials, it) } ?: FinanzasReadResult.BadMonth

    /** Every movimientos read carries `incluirInternos=1` (Q9): the row set never depends on the server's default. */
    fun movimientos(base: FinanzasBaseUrl, credentials: FinanzasCredentials, month: FinanzasMonth): FinanzasReadResult<FinanzasMovements> =
        read(base, credentials, FinanzasReadRequest.movimientos(month), FinanzasDecode::movements)

    fun meses(base: FinanzasBaseUrl, credentials: FinanzasCredentials): FinanzasReadResult<FinanzasMonths> =
        read(base, credentials, FinanzasReadRequest.meses(), FinanzasDecode::months)

    fun categorias(base: FinanzasBaseUrl, credentials: FinanzasCredentials): FinanzasReadResult<FinanzasCategories> =
        read(base, credentials, FinanzasReadRequest.categorias(), FinanzasDecode::categories)

    /**
     * One read, one answer: the transport is called exactly once and [FinanzasReadErrors] decides what came back. Only a
     * `200` is decoded, and then through [FinanzasBody.data], the envelope rule KN-37 already tested — the cap, the nesting
     * scan and `ok` being the JSON boolean `true` are read there, so this route cannot read a different envelope. A read
     * passes its own cap ([FinanzasBody.MAX_READ_BYTES]): a month is answered whole, and the version call's 64 KiB would
     * refuse an ordinary month as «no se entiende».
     */
    private fun <T : Any> read(
        base: FinanzasBaseUrl,
        credentials: FinanzasCredentials,
        path: String,
        decode: (org.json.JSONObject) -> T?,
    ): FinanzasReadResult<T> = try {
        FinanzasReadErrors.of(transport.get(base, credentials, path)) { FinanzasBody.data(it, FinanzasBody.MAX_READ_BYTES)?.let(decode) }
    } catch (_: IOException) {
        FinanzasReadResult.Offline
    } catch (_: IllegalArgumentException) {
        FinanzasReadResult.Offline
    }
}
