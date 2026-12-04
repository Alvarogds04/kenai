package com.kenai.android.core

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * Which answer of finanzas carries a body this app reads, how much of it, how long it may take and how deep it may nest
 * (KN-37 S4/S5). The rule lives here, in the tested half, so a JVM test can exercise it: the phone's transport
 * (`app/FinanzasHttpsTransport`) is only the wiring.
 *
 * Only the success answer is read. Every other status is decided by the status itself — and by `Retry-After` on a `429` —
 * so the body of a `401`, a `429` or a `503` is never touched: a server that sends its status and then stalls, or streams
 * forever, still reaches the client as that status instead of becoming «sin conexión» (advisory A).
 */
object FinanzasBody {
    /** The most of a body this app will hold in memory: a read timeout bounds the time of a read, never its size. */
    const val MAX_BYTES = 64 * 1024

    /** How deep a `[` or a `{` of a body may nest: org.json has no limit of its own, so a hostile body could end in a `StackOverflowError` nothing catches. */
    const val MAX_NESTING = 32

    /** The most time one body may take, all of its reads together: a read timeout bounds one read, never a body that trickles in. */
    const val MAX_TOTAL_MS = 20_000L

    /** Only `200` is read: the status alone is the answer of every other one. */
    fun carriesBody(status: Int): Boolean = status == 200

    /**
     * The body of a success, decoded as UTF-8, or null when the answer is longer than [MAX_BYTES]. A bigger answer is a
     * failure the client reads as [FinanzasResult.Unreadable] — never a body cut in the middle that might still parse.
     *
     * [clock] and [deadlineNanos] bound the whole body, not each read: a server that sends a byte every few seconds would
     * never trip a read timeout, so past the deadline this throws an [IOException] and the client says «sin conexión»
     * (S4). The clock is injected so a JVM test can spend the deadline without waiting for it.
     */
    fun read(
        input: InputStream,
        clock: () -> Long = System::nanoTime,
        deadlineNanos: Long = MAX_TOTAL_MS * NANOS_PER_MS,
    ): String? {
        val started = clock()
        val body = ByteArrayOutputStream()
        val chunk = ByteArray(CHUNK_BYTES)
        while (true) {
            val read = input.read(chunk)
            if (clock() - started > deadlineNanos) throw IOException(TOO_SLOW)
            if (read < 0) return String(body.toByteArray(), Charsets.UTF_8)
            // A bigger answer is refused before it is kept: what is held never passes the cap above.
            if (body.size() + read > MAX_BYTES) return null
            body.write(chunk, 0, read)
        }
    }

    /** Whether [body] is already bigger than [MAX_BYTES] as UTF-8: a body no transport should have handed on. */
    fun isOverCap(body: String): Boolean = body.toByteArray(Charsets.UTF_8).size > MAX_BYTES

    /**
     * Whether a `[` or a `{` in [body] nests deeper than [MAX_NESTING], scanned once and in order, outside strings: the
     * oldest Android `org.json` and the JVM's own have no nesting limit, and a body of thousands of brackets would end in a
     * `StackOverflowError` that no catch in this app covers (WU1c, D6). Brackets inside a string are text, not nesting, and
     * an escape inside a string does not end it.
     */
    fun tooDeep(body: String): Boolean {
        var depth = 0
        var inString = false
        var escaped = false
        for (ch in body) {
            if (inString) {
                when {
                    escaped -> escaped = false
                    ch == '\\' -> escaped = true
                    ch == '"' -> inString = false
                }
                continue
            }
            when (ch) {
                '"' -> inString = true
                '[', '{' -> {
                    depth += 1
                    if (depth > MAX_NESTING) return true
                }
                ']', '}' -> if (depth > 0) depth -= 1
            }
        }
        return false
    }

    private const val CHUNK_BYTES = 8 * 1024
    private const val NANOS_PER_MS = 1_000_000L

    /** What a body past the deadline is called: no address and no token of it travels in the message. */
    private const val TOO_SLOW = "finanzas: the body did not arrive in time"
}
