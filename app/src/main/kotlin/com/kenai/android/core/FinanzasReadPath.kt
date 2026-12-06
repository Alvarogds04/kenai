package com.kenai.android.core

import java.net.MalformedURLException
import java.net.URL

/**
 * The address of a read, and the only way a read path becomes one (KN-38 T2a, the seam the independent verifier probed): a
 * path is a `String`, the address is `base + path`, and `java.net.URL` reads a path that is not a path as part of the HOST —
 * `@evil.example` and `.evil.example` move it, a `//` starts a new authority, and a `#` or a `\` ends the path early. All
 * three credentials ride in headers of that request, so such a path would send them to another host.
 *
 * Two checks, and they are one rule: [permitted] refuses a path that is not this app's own read path, and [sameOrigin]
 * compares the address that was actually built with the base's own host, port and scheme — the second is what catches a
 * future builder, or a base that grew a path, without a second table of shapes to keep.
 *
 * A refusal is an [IllegalArgumentException], which [FinanzasRead] already answers as [FinanzasReadResult.Offline]: nothing
 * was sent, so for the owner it is «sin conexión», never a crash.
 */
object FinanzasReadPath {
    /** The address of a read, or an [IllegalArgumentException] with no address and no credential in its message. */
    fun address(base: FinanzasBaseUrl, path: String): String {
        require(permitted(path)) { REFUSED }
        val address = base.value + path
        // After building and before any connection exists: the bytes the transport would open must still be the base's.
        require(sameOrigin(base, address)) { REFUSED }
        return address
    }

    /**
     * Whether [path] is a path this app may append to the base: one leading `/` (so the authority is already closed), never
     * `//` (a new authority), no `@` (userinfo), no `\` (a second separator on some platforms), no `#` (a fragment), no
     * whitespace and no control character (which a parser may drop or split on), and no `..` segment (a traversal).
     */
    fun permitted(path: String): Boolean =
        path.startsWith("/") &&
            !path.startsWith("//") &&
            path.none { it == '@' || it == '\\' || it == '#' || it.isWhitespace() || it.isISOControl() } &&
            path.split('/').none { it == ".." }

    /**
     * Whether [address] still points at [base]'s host, port and scheme — compared case-insensitively, and answered `false` for
     * anything the platform cannot even read as an address. Nothing of either address is printed.
     */
    fun sameOrigin(base: FinanzasBaseUrl, address: String): Boolean = try {
        val from = URL(base.value)
        val to = URL(address)
        from.host.equals(to.host, ignoreCase = true) && from.port == to.port && from.protocol.equals(to.protocol, ignoreCase = true)
    } catch (_: MalformedURLException) {
        false
    }

    /** What a refused path is called: no path, no address and no credential travels in the message. */
    private const val REFUSED = "finanzas: the read path is not this app's own"
}
