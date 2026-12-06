package com.kenai.android.core

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import org.json.JSONException
import org.json.JSONObject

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

    /**
     * The cap of the three READ routes (`/api/v1/movimientos`, `/api/v1/meses`, `/api/v1/categorias`, KN-38 T2a), and only
     * theirs: a month is answered whole and without pagination (S3-der), and a mounted row is ~490 bytes, so [MAX_BYTES] —
     * right for the version call — would refuse a month of ~130 rows as «no se entiende». 1 MiB holds ~2,000 such rows; over
     * it the answer is not one this app reads, exactly as before.
     */
    const val MAX_READ_BYTES = 1_048_576

    /** How deep a `[` or a `{` of a body may nest: org.json has no limit of its own, so a hostile body could end in a `StackOverflowError` nothing catches. */
    const val MAX_NESTING = 32

    /** The most time one body may take, checked between reads: a read timeout bounds one read, never a body that trickles in. */
    const val MAX_TOTAL_MS = 20_000L

    /**
     * The read timeout the phone's transport configures (`app/FinanzasHttpsTransport.READ_TIMEOUT_MS`): the per-read bound
     * named here in the tested half only so the worst case of a body can be stated and tested.
     */
    const val TRANSPORT_READ_TIMEOUT_MS = 10_000L

    /**
     * The figure this app documents for one body: [MAX_TOTAL_MS] plus one read timeout. It is no upper bound — the total is
     * checked between completed reads, and one `InputStream.read` can itself consume several socket reads (chunk framing) —
     * so the only guarantee is that the deadline is checked between reads: a figure to state, never a promise.
     */
    const val MAX_BODY_MS = MAX_TOTAL_MS + TRANSPORT_READ_TIMEOUT_MS

    /** Only `200` is read: the status alone is the answer of every other one. */
    fun carriesBody(status: Int): Boolean = status == 200

    /**
     * The envelope of a success answer — the object under `data` — or `null` when the body is not one this app reads: over
     * [MAX_BYTES], nested deeper than [MAX_NESTING], not JSON, an `ok` that is not the JSON boolean `true` (a string «true», a
     * `1` or a `null` is not this contract's flag), or no object under `data` at all.
     *
     * It is one function because it is one rule: the version call of KN-37 and the three reads of KN-38 go through it, so no
     * route can read a different envelope (KN-38 T2a). Nothing of a non-200 is ever passed here. The cap is [MAX_BYTES] unless
     * a read route passes its own ([MAX_READ_BYTES]), so the version call's behaviour is byte-identical to what it was.
     */
    fun data(body: String, maxBytes: Int = MAX_BYTES): JSONObject? {
        if (isOverCap(body, maxBytes)) return null
        if (tooDeep(body)) return null
        val envelope = try {
            JSONObject(body)
        } catch (_: JSONException) {
            return null
        }
        if (envelope.opt("ok") != true) return null
        return envelope.optJSONObject("data")
    }

    /**
     * The body of a success, decoded as UTF-8, or null when the answer is longer than [maxBytes] ([MAX_BYTES] unless the call
     * is a read, which passes [MAX_READ_BYTES]). A bigger answer is a failure the client reads as
     * [FinanzasResult.Unreadable] — never a body cut in the middle that might still parse.
     *
     * [clock] and [deadlineNanos] bound the whole body only BETWEEN completed reads: the total is checked when a read
     * returns, it interrupts none, and one `InputStream.read` can itself take several socket reads (chunk framing). So
     * neither the deadline nor the deadline plus one read timeout ([MAX_BODY_MS]) is a hard bound of a body: the one thing
     * promised here is that the deadline is checked between completed reads, and nothing in this function bounds a single
     * read. Past the deadline this throws an [IOException] and the client says «sin conexión» (S4).
     * The clock is injected so a JVM test can spend the deadline without waiting for it.
     */
    fun read(
        input: InputStream,
        clock: () -> Long = System::nanoTime,
        deadlineNanos: Long = MAX_TOTAL_MS * NANOS_PER_MS,
        maxBytes: Int = MAX_BYTES,
    ): String? {
        val started = clock()
        val body = ByteArrayOutputStream()
        val chunk = ByteArray(CHUNK_BYTES)
        while (true) {
            val read = input.read(chunk)
            if (clock() - started > deadlineNanos) throw IOException(TOO_SLOW)
            if (read < 0) return String(body.toByteArray(), Charsets.UTF_8)
            // A bigger answer is refused before it is kept: what is held never passes the cap above.
            if (body.size() + read > maxBytes) return null
            body.write(chunk, 0, read)
        }
    }

    /** Whether [body] is already bigger than [maxBytes] as UTF-8: a body no transport should have handed on. */
    fun isOverCap(body: String, maxBytes: Int = MAX_BYTES): Boolean = body.toByteArray(Charsets.UTF_8).size > maxBytes

    /**
     * Whether [body] is a body this scan refuses: a `[` or a `{` deeper than [MAX_NESTING] (WU1c, D6 — a body of thousands
     * of brackets would otherwise end in the `StackOverflowError` that no catch in this app covers), a closer with nothing
     * open, a body that ends inside a string or before its brackets close, and anything the scan cannot track.
     *
     * The rule is a whitelist, and that is what makes it sound. Only `"` delimits a string and a backslash escapes the next
     * character, so an unterminated string and a trailing lone backslash are refused; outside a string only `{ } [ ] , :`,
     * JSON whitespace, digits, `-`, `+`, `.` and the letters of `true`, `false` and `null` are allowed, and a `"` only
     * right after `{`, `[`, `,` or `:`. Everything else is refused: `'`, `/`, `#`, `;`, `=`, `\`, any other letter, and an
     * unquoted word ending in a quote — the reported bypass.
     *
     * A `'` is refused on purpose (REG-001): a single quote is not standard JSON, and `org.json`'s tolerance of it is
     * exactly what lets a quote inside unquoted text desynchronise any scan from the parser; finanzas writes its bodies
     * with a standard JSON encoder, so refusing it loses no legitimate answer. A lenient parser (`org.json` on Android) can
     * only disagree with the scan about where strings and nesting are through unquoted text, a quote inside it, a comment
     * or another string delimiter, and each of those is refused, so what is left outside strings is structure, number and
     * literal text that no parser reads as a string or a nest. The grammar itself is not checked: `org.json` still parses,
     * and a body it refuses becomes [FinanzasResult.Unreadable] there. One O(n) pass, no recursion, a handful of
     * characters of state.
     */
    fun tooDeep(body: String): Boolean {
        var depth = 0
        var inString = false
        var escaped = false
        // The last non-whitespace character outside a string, or null at the start of the body: where a `"` may open one.
        var previous: Char? = null
        for (ch in body) {
            if (inString) {
                when {
                    escaped -> escaped = false
                    ch == '\\' -> escaped = true
                    ch == '"' -> {
                        inString = false
                        previous = ch
                    }
                }
                continue
            }
            when (ch) {
                ' ', '\t', '\n', '\r' -> {}
                ',', ':' -> previous = ch
                '"' -> if (previous != null && previous !in OPENERS) return true else inString = true
                '[', '{' -> { if (++depth > MAX_NESTING) return true; previous = ch }
                ']', '}' -> { if (depth == 0) return true; depth -= 1; previous = ch }
                else -> if (ch in TOKEN_CHARS) previous = ch else return true
            }
        }
        return inString || depth != 0
    }

    /** Where JSON puts a string, and the start of a body: nowhere else may a `"` open one. */
    private const val OPENERS = "{[,:"

    /** What may sit outside a string: a number, or the letters `true`, `false` and `null` are spelled with. */
    private const val TOKEN_CHARS = "-+.0123456789truefalsnE"

    private const val CHUNK_BYTES = 8 * 1024
    private const val NANOS_PER_MS = 1_000_000L

    /** What a body past the deadline is called: no address and no token of it travels in the message. */
    private const val TOO_SLOW = "finanzas: the body did not arrive in time"
}
