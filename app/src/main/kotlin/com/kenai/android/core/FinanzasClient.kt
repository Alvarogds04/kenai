package com.kenai.android.core

import java.io.IOException
import org.json.JSONException
import org.json.JSONObject

/**
 * What one call came back with: the status, the body as it arrived, and `Retry-After` in seconds when it was one.
 *
 * The body is never part of a printed string: a server could echo the bearer token into its own answer, so [toString]
 * gives the status, the body's length and the wait, and not one character of the body (advisory E).
 */
data class FinanzasResponse(val status: Int, val body: String = "", val retryAfterSeconds: Int? = null) {
    override fun toString(): String =
        "FinanzasResponse(status=$status, bodyLength=${body.length}, retryAfterSeconds=$retryAfterSeconds)"
}

/**
 * The HTTP the client needs. The phone's is `app/FinanzasHttpsTransport`; the tests use a fake, so the client's every
 * branch runs off a device. An implementation throws [IOException] when nothing answered (no network, DNS, a timeout,
 * a TLS failure): it never returns a made-up status.
 */
fun interface FinanzasTransport {
    /** `GET` the contract's path with [token] in the header [FinanzasRequest] builds. No retry: one call, one answer. */
    fun version(base: FinanzasBaseUrl, token: FinanzasToken): FinanzasResponse
}

/**
 * What the phone can say after asking finanzas who it is (KN-37 S2–S5). The branch is always the HTTP status and the
 * envelope's `ok` flag, never the message: the messages are Spanish prose (finanzas AS BUILT).
 */
sealed interface FinanzasResult {
    /** S2: the contract is the literal string `"1"`, which is what [contract] holds. `app` and `schema` are informative and are not kept. */
    data class Connected(val contract: String = FinanzasClient.CONTRACT) : FinanzasResult

    /** S3: `401`, JSON or a boundary's plain text — unknown, revoked, expired or forged: one sentence, the cause is never told apart. */
    data object NotRecognised : FinanzasResult

    /** `429`: wait [retryAfterSeconds] (finanzas always says 60). Nothing is retried here in a loop (S4). */
    data class RateLimited(val retryAfterSeconds: Int = FinanzasClient.DEFAULT_RETRY_AFTER_SECONDS) : FinanzasResult

    /** `503`, JSON or plain text: finanzas is busy. The caller may come back later, on its own terms and with a bound (S4). */
    data object Busy : FinanzasResult

    /** No network, no answer, a timeout or a broken handshake: nothing changed, and nothing is retried (S4). */
    data object Offline : FinanzasResult

    /** S2: `data.contract` is not `"1"` ([contract] is what arrived, null when absent or not a short id): say it and stop. */
    data class WrongContract(val contract: String?) : FinanzasResult

    /** The pasted value is not a token ([format] is the pattern it had to match): it was never sent anywhere (S1, S5). */
    data class BadToken(val format: String = FinanzasToken.PATTERN) : FinanzasResult

    /** A body that is not the expected JSON: a boundary's plain text, an empty body, or an envelope whose `ok` is not true. */
    data object Unreadable : FinanzasResult
}

/**
 * Asks the finanzas server who this phone is (KN-37 T1). One call, no retry and no state: the caller decides what to do
 * with [FinanzasResult.RateLimited] and [FinanzasResult.Busy], which is where a bound belongs (S4). Nothing here logs.
 */
class FinanzasClient(private val transport: FinanzasTransport) {
    /**
     * S5: a value that fails the token format never leaves the phone — the transport is not called at all. A failure the
     * client can make nothing of but a missing answer — no network, a timeout, a TLS failure, an address that cannot even
     * be opened — is [FinanzasResult.Offline]: never a crash of the app (advisory G).
     */
    fun version(base: FinanzasBaseUrl, pasted: String): FinanzasResult {
        val token = FinanzasToken.parse(pasted) ?: return FinanzasResult.BadToken()
        return try {
            answer(transport.version(base, token))
        } catch (_: IOException) {
            FinanzasResult.Offline
        } catch (_: IllegalArgumentException) {
            FinanzasResult.Offline
        }
    }

    private fun answer(response: FinanzasResponse): FinanzasResult = when {
        response.status == 200 -> connected(response.body)
        response.status == 401 -> FinanzasResult.NotRecognised
        response.status == 429 -> FinanzasResult.RateLimited(FinanzasRetryAfter.clamped(response.retryAfterSeconds))
        response.status == 503 -> FinanzasResult.Busy
        // A gateway that never reached finanzas is no answer at all: for the owner that is «sin conexión» (S4).
        unanswered(response.status) -> FinanzasResult.Offline
        // 405 and anything else is not an answer this unit can make sense of: it says so instead of guessing.
        else -> FinanzasResult.Unreadable
    }

    /**
     * Whether [status] means the request never reached finanzas: `502` and `504`, and Cloudflare's `520`..`530` when finanzas
     * is down behind its tunnel. `503` is finanzas' own retryable answer and is not one of these, and neither is a `403`,
     * which says nothing about whether finanzas answered (WU1c, D3).
     */
    private fun unanswered(status: Int): Boolean = status == 502 || status == 504 || status in 520..530

    private fun connected(body: String): FinanzasResult {
        // Defence in depth: the transport never hands on more than the cap, and a body that got past it is not read here
        // either — a truncated answer must never be able to parse as a good one (advisory A).
        if (FinanzasBody.isOverCap(body)) return FinanzasResult.Unreadable
        // Parsing a body of unbounded nesting can end in a StackOverflowError nothing catches, so it is scanned first
        // (WU1c, D6): what nests deeper than FinanzasBody.MAX_NESTING is not an answer this unit reads.
        if (FinanzasBody.tooDeep(body)) return FinanzasResult.Unreadable
        val envelope = try {
            JSONObject(body)
        } catch (_: JSONException) {
            return FinanzasResult.Unreadable
        }
        // The envelope's `ok` must be the JSON boolean true: a string «true», a 1 or a «yes» is not this contract's flag
        // (advisory F), so it is read raw and never coerced.
        if (envelope.opt("ok") != true) return FinanzasResult.Unreadable
        val data = envelope.optJSONObject("data") ?: return FinanzasResult.Unreadable
        val contract = if (data.has("contract")) data.opt("contract") as? String else null
        return if (contract == CONTRACT) FinanzasResult.Connected(CONTRACT) else FinanzasResult.WrongContract(shortId(contract))
    }

    /**
     * What a wrong contract may be shown as: a short id, and nothing secret-shaped. The value comes from the server, so a
     * server that echoed a token into `contract` must not be able to put it back in front of the owner.
     */
    private fun shortId(contract: String?): String? =
        contract?.takeIf { it.length <= MAX_CONTRACT_CHARS && !FinanzasToken.isWellFormed(it) }

    companion object {
        /** The literal the envelope must carry for this app to go on: the string, not a number (finanzas AS BUILT). */
        const val CONTRACT = "1"

        /** What to wait for a `429` without a usable `Retry-After`; the server always says 60. */
        const val DEFAULT_RETRY_AFTER_SECONDS = 60

        /** A contract id is a word, not prose: what is longer is not shown at all. */
        private const val MAX_CONTRACT_CHARS = 16
    }
}
