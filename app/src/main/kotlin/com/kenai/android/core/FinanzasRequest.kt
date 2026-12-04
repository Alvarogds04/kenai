package com.kenai.android.core

/**
 * The one call this unit makes (KN-37 S2/S5): `GET /api/v1/version` of the finanzas contract. All three credentials ride in
 * headers and nowhere else — not in the path, not in a query, not in a cookie — and these three header names are written
 * here and in no other file of the tree (WU1d, item 3).
 */
object FinanzasRequest {
    /** The contract's path (finanzas AS BUILT). */
    const val VERSION_PATH = "/api/v1/version"

    /** The header finanzas validates: the device token. */
    const val AUTHORIZATION = "Authorization"

    /** The header Cloudflare validates before the request reaches finanzas: the service token's client id. */
    const val CF_ACCESS_CLIENT_ID = "CF-Access-Client-Id"

    /** The header Cloudflare validates before the request reaches finanzas: the service token's client secret. */
    const val CF_ACCESS_CLIENT_SECRET = "CF-Access-Client-Secret"

    /** The value of [AUTHORIZATION]: `Bearer` and the secret, which nothing else ever reads. */
    fun authorization(token: FinanzasToken): String = "Bearer " + token.value()

    /** Every header of a call: the two the tunnel validates and the one finanzas does, and nothing else. */
    fun headers(credentials: FinanzasCredentials): Map<String, String> =
        mapOf(
            CF_ACCESS_CLIENT_ID to credentials.access().clientId(),
            CF_ACCESS_CLIENT_SECRET to credentials.access().clientSecret(),
            AUTHORIZATION to authorization(credentials.token()),
        )

    /** The absolute address of a call: the https base and the path. No credential is ever in a URL (S5). */
    fun url(base: FinanzasBaseUrl): String = base.value + VERSION_PATH
}
