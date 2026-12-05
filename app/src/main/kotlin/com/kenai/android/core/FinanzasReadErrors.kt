package com.kenai.android.core

/**
 * What one read of finanzas came back with (KN-38 T2a, S7): a decoded answer, or exactly one cause. The causes are the ones
 * KN-37's human-approved table names, split into one case each so a page can say one sentence per cause and never guess:
 *
 * - [AccessNotAuthorised] — `302` and any `403`: Cloudflare Access refused this client before finanzas saw the request.
 * - [NotRecognised] — a `401` whose scheme is `Bearer`: finanzas does not know this device token.
 * - [RateLimited] — `429` in both of its shapes (the JSON one with `Retry-After`, and the tunnel's plain-text
 *   `Too many requests`): one wait for the owner.
 * - [Busy] — `503` (`database_busy` / `tokens_busy`): finanzas answered and says it can do it later.
 * - [Offline] — `502`, `504`, `520..530` and no answer at all: «sin conexión», and nothing else is this.
 * - [ParameterRefused] — `400`: finanzas refused a parameter. It carries no payload on purpose, so the server's English
 *   prose can never reach the owner; the app's own Spanish sentence is T4's.
 * - [NotUnderstood] — `404`, `405`, `500`, any other status, and a `200` whose body is not this app's envelope: finanzas
 *   answered something this app does not understand, which is never drawn as an empty list. A `500` is here and not in
 *   [Busy] because KN-37's human-approved table (S5) puts it under «el resto» and its version call maps exactly that to
 *   `Unreadable`: the same sentence, spoken with this half's own word (S7: that table and nothing looser).
 *
 * Nothing here retries, waits or writes: the caller decides, and [RateLimited.retryAfterSeconds] is the only number kept.
 */
sealed interface FinanzasReadResult<out T : Any> {
    data class Loaded<T : Any>(val data: T) : FinanzasReadResult<T>
    data object AccessNotAuthorised : FinanzasReadResult<Nothing>
    data object NotRecognised : FinanzasReadResult<Nothing>
    data class RateLimited(val retryAfterSeconds: Int = FinanzasRetryAfter.DEFAULT_SECONDS) : FinanzasReadResult<Nothing>
    data object Busy : FinanzasReadResult<Nothing>
    data object Offline : FinanzasReadResult<Nothing>
    data object ParameterRefused : FinanzasReadResult<Nothing>
    data object NotUnderstood : FinanzasReadResult<Nothing>

    /** The requested month is not `YYYY-MM`, so nothing was asked: an invalid month never reaches the wire (S11). */
    data object BadMonth : FinanzasReadResult<Nothing>
}

/**
 * The classification of one read answer (S7). It is per STATUS and per the `WWW-Authenticate` scheme of a `401`, never per
 * route and never per body: a route that answered differently from its siblings would be a second table to keep in step.
 *
 * Only a `200` is decoded, and [read] decides whether its body is an answer at all: the envelope rule, the cap and the
 * nesting scan are KN-37's [FinanzasBody], so a second route cannot read a different envelope.
 */
object FinanzasReadErrors {
    fun <T : Any> of(response: FinanzasResponse, read: (String) -> T?): FinanzasReadResult<T> = when (response.status) {
        200 -> read(response.body)?.let { FinanzasReadResult.Loaded(it) } ?: FinanzasReadResult.NotUnderstood
        // Any redirect means Cloudflare Access did not accept this client, and a 403 refuses the service token itself.
        302 -> FinanzasReadResult.AccessNotAuthorised
        403 -> FinanzasReadResult.AccessNotAuthorised
        // The two refusals are told apart by the scheme only, never by a body.
        401 -> if (bearer(response.wwwAuthenticate)) FinanzasReadResult.NotRecognised else FinanzasReadResult.AccessNotAuthorised
        // A parameter finanzas refused (a `mes` it does not accept): our sentence, and not one character of its own.
        400 -> FinanzasReadResult.ParameterRefused
        429 -> FinanzasReadResult.RateLimited(FinanzasRetryAfter.clamped(response.retryAfterSeconds))
        // finanzas' own retryable answer, and the only status that says «later».
        503 -> FinanzasReadResult.Busy
        // KN-37 S5's «el resto»: a 500 is finanzas answering something this app does not understand, never a wait finanzas
        // did not ask for.
        500 -> FinanzasReadResult.NotUnderstood
        // A gateway that never reached finanzas, or Cloudflare's origin error, is no answer at all: «sin conexión».
        else -> if (unanswered(response.status)) FinanzasReadResult.Offline else FinanzasReadResult.NotUnderstood
    }

    /**
     * Whether [header]'s scheme — its first whitespace-delimited token, compared case-insensitively — is `Bearer`. KN-37's
     * reading of the same header, in the file that owns it: [FinanzasClient] keeps its own copy of these two families, and
     * its guard requires the word in that file, so this unit repeats the rule instead of moving it. Each reading is pinned by
     * its own table: KN-37's in `FinanzasClientTest`, this one in `FinanzasReadErrorsTest`.
     */
    private fun bearer(header: String?): Boolean {
        val scheme = header?.trim()?.takeWhile { !it.isWhitespace() }.orEmpty()
        return scheme.equals(BEARER, ignoreCase = true)
    }

    /** Whether [status] is a gateway that never reached finanzas: `502`, `504` and Cloudflare's `520`..`530`. */
    private fun unanswered(status: Int): Boolean = status == 502 || status == 504 || status in 520..530

    private const val BEARER = "Bearer"
}
