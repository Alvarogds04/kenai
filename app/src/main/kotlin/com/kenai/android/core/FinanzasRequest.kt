package com.kenai.android.core

/**
 * The one call this unit makes (KN-37 S2/S5): `GET /api/v1/version` of the finanzas contract. The token rides in
 * `Authorization` and nowhere else — not in the path, not in a query, not in a cookie — and it is the only header this
 * app adds of its own.
 */
object FinanzasRequest {
    /** The contract's path (finanzas AS BUILT). */
    const val VERSION_PATH = "/api/v1/version"

    /** The contract's header, the only one that carries the credential. */
    const val AUTHORIZATION = "Authorization"

    /** The value of the header: `Bearer` and the secret, which nothing else ever reads. */
    fun authorization(token: FinanzasToken): String = "Bearer " + token.value()

    /** Every header of a call: exactly one, [AUTHORIZATION]. */
    fun headers(token: FinanzasToken): Map<String, String> = mapOf(AUTHORIZATION to authorization(token))

    /** The absolute address of a call: the https base and the path. The token is never in a URL (S5). */
    fun url(base: FinanzasBaseUrl): String = base.value + VERSION_PATH
}
