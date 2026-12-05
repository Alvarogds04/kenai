package com.kenai.android.app

import com.kenai.android.core.FinanzasBaseUrl
import com.kenai.android.core.FinanzasBody
import com.kenai.android.core.FinanzasCredentials
import com.kenai.android.core.FinanzasHeaders
import com.kenai.android.core.FinanzasReadTransport
import com.kenai.android.core.FinanzasRequest
import com.kenai.android.core.FinanzasResponse
import com.kenai.android.core.FinanzasRetryAfter
import com.kenai.android.core.FinanzasTransport
import java.io.IOException
import java.net.MalformedURLException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * The phone's HTTP for finanzas (KN-37 T1): one `GET` over HTTPS with [FinanzasRequest]'s header, no redirect (a
 * credential must not follow the request to another address), both timeouts bounded so a silent server cannot hold a
 * thread, and no retry. A failure to reach it is an [IOException] the client reads as «sin conexión».
 *
 * The body is read only for a `200`, and it is [FinanzasBody] that decides that and how much of it is kept: every other
 * status is answered from the status line and the headers, so a server that sends its status and then stalls or streams
 * forever still reaches the client as that status, with its `Retry-After`, instead of becoming «sin conexión» (advisory
 * A). The `WWW-Authenticate` of the answer is read as well (WU1d): it is the header whose scheme tells Access's refusal
 * from finanzas' own, and it is never logged. An address that cannot even be opened is the same [IOException] and never
 * an unchecked exception (advisory G).
 *
 * No new dependency: `HttpsURLConnection` is the JDK's, the project ships no HTTP library, and its TLS is the platform's
 * with the platform's own trust store (finanzas presents an ordinary certificate).
 *
 * KN-38 T2a added the read calls of `/api/v1/movimientos`, `/api/v1/meses` and `/api/v1/categorias`. They are NOT a second
 * request path: both halves — the version call and [get] — go through the one private [exchange], so the credential headers
 * are built and applied in exactly one statement and one connection is opened in exactly one place. The path of a read is
 * built by `core/FinanzasReadRequest` out of a validated month, so nothing unvalidated is appended here.
 */
class FinanzasHttpsTransport(
    private val connectTimeoutMs: Int = CONNECT_TIMEOUT_MS,
    private val readTimeoutMs: Int = READ_TIMEOUT_MS,
) : FinanzasTransport, FinanzasReadTransport {
    override fun version(base: FinanzasBaseUrl, credentials: FinanzasCredentials): FinanzasResponse =
        exchange(FinanzasRequest.url(base), credentials)

    override fun get(base: FinanzasBaseUrl, credentials: FinanzasCredentials, path: String): FinanzasResponse =
        exchange(base.value + path, credentials)

    private fun exchange(address: String, credentials: FinanzasCredentials): FinanzasResponse {
        val connection = connection(address, credentials)
        return try {
            val status = connection.responseCode
            // Not one byte of a non-200 answer is touched: no stream is opened, no boundary text is awaited.
            val body = if (FinanzasBody.carriesBody(status)) {
                connection.inputStream.use { FinanzasBody.read(it) }.orEmpty()
            } else {
                ""
            }
            FinanzasResponse(
                status = status,
                body = body,
                retryAfterSeconds = FinanzasRetryAfter.seconds(connection.getHeaderField(RETRY_AFTER)),
                wwwAuthenticate = FinanzasHeaders.firstHeader(
                    WWW_AUTHENTICATE,
                    connection::getHeaderFieldKey,
                    connection::getHeaderField,
                ),
            )
        } finally {
            connection.disconnect()
        }
    }

    /**
     * The connection, or an [IOException] when the address cannot even be opened: a port the platform refuses, or a URL
     * it cannot build, is «sin conexión» and never a crash of the app (advisory G). No message of it carries the token.
     */
    private fun connection(address: String, credentials: FinanzasCredentials): HttpsURLConnection = try {
        (URL(address).openConnection() as HttpsURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            requestMethod = "GET"
            for ((name, value) in FinanzasRequest.headers(credentials)) setRequestProperty(name, value)
        }
    } catch (e: MalformedURLException) {
        throw IOException(UNOPENABLE, e)
    } catch (e: IllegalArgumentException) {
        throw IOException(UNOPENABLE, e)
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 8_000
        const val READ_TIMEOUT_MS = 10_000
        const val RETRY_AFTER = "Retry-After"
        const val WWW_AUTHENTICATE = "WWW-Authenticate"

        /** What an address this app cannot open is called: no address and no token of it travels in the message. */
        const val UNOPENABLE = "finanzas: the address could not be opened"
    }
}
