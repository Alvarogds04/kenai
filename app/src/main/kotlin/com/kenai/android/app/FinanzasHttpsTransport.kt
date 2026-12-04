package com.kenai.android.app

import com.kenai.android.core.FinanzasBaseUrl
import com.kenai.android.core.FinanzasRequest
import com.kenai.android.core.FinanzasResponse
import com.kenai.android.core.FinanzasToken
import com.kenai.android.core.FinanzasTransport
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * The phone's HTTP for finanzas (KN-37 T1): one `GET` over HTTPS with [FinanzasRequest]'s header, no redirect (a
 * credential must not follow the request to another address), both timeouts bounded so a silent server cannot hold a
 * thread, and no retry. A failure to reach it is an [IOException] the client reads as «sin conexión».
 *
 * No new dependency: `HttpsURLConnection` is the JDK's, the project ships no HTTP library, and its TLS is the platform's
 * with the platform's own trust store (finanzas presents an ordinary certificate).
 */
class FinanzasHttpsTransport(
    private val connectTimeoutMs: Int = CONNECT_TIMEOUT_MS,
    private val readTimeoutMs: Int = READ_TIMEOUT_MS,
) : FinanzasTransport {
    override fun version(base: FinanzasBaseUrl, token: FinanzasToken): FinanzasResponse {
        val connection = (URL(FinanzasRequest.url(base)).openConnection() as HttpsURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            requestMethod = "GET"
            for ((name, value) in FinanzasRequest.headers(token)) setRequestProperty(name, value)
        }
        return try {
            val status = connection.responseCode
            val stream = if (status < 400) connection.inputStream else connection.errorStream
            val body = stream?.use { it.bufferedReader(Charsets.UTF_8).readText() }.orEmpty()
            FinanzasResponse(status, body, connection.getHeaderField(RETRY_AFTER)?.trim()?.toIntOrNull())
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 8_000
        const val READ_TIMEOUT_MS = 10_000
        const val RETRY_AFTER = "Retry-After"
    }
}
