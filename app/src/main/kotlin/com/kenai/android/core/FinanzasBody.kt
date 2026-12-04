package com.kenai.android.core

import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Which answer of finanzas carries a body this app reads, and how much of it (KN-37 S4/S5). The rule lives here, in the
 * tested half, so a JVM test can exercise it: the phone's transport (`app/FinanzasHttpsTransport`) is only the wiring.
 *
 * Only the success answer is read. Every other status is decided by the status itself — and by `Retry-After` on a `429` —
 * so the body of a `401`, a `429` or a `503` is never touched: a server that sends its status and then stalls, or streams
 * forever, still reaches the client as that status instead of becoming «sin conexión» (advisory A).
 */
object FinanzasBody {
    /** The most of a body this app will hold in memory: a read timeout bounds the time of a read, never its size. */
    const val MAX_BYTES = 64 * 1024

    /** Only `200` is read: the status alone is the answer of every other one. */
    fun carriesBody(status: Int): Boolean = status == 200

    /**
     * The body of a success, decoded as UTF-8, or null when the answer is longer than [MAX_BYTES]. A bigger answer is a
     * failure the client reads as [FinanzasResult.Unreadable] — never a body cut in the middle that might still parse.
     */
    fun read(input: InputStream): String? {
        val body = ByteArrayOutputStream()
        val chunk = ByteArray(CHUNK_BYTES)
        while (true) {
            val read = input.read(chunk)
            if (read < 0) return String(body.toByteArray(), Charsets.UTF_8)
            // A bigger answer is refused before it is kept: what is held never passes the cap above.
            if (body.size() + read > MAX_BYTES) return null
            body.write(chunk, 0, read)
        }
    }

    /** Whether [body] is already bigger than [MAX_BYTES] as UTF-8: a body no transport should have handed on. */
    fun isOverCap(body: String): Boolean = body.toByteArray(Charsets.UTF_8).size > MAX_BYTES

    private const val CHUNK_BYTES = 8 * 1024
}
