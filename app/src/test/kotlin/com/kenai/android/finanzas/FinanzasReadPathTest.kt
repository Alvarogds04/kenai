package com.kenai.android.finanzas

import com.kenai.android.app.FinanzasHttpsTransport
import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.FinanzasReadPath
import com.kenai.android.core.FinanzasReadRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 T2a, the raw path seam the independent verifier probed with `java.net.URL`: a read path is a `String`, and the address
 * is `base + path`, so a path that is not a path would move the host and send all three credentials somewhere else. The
 * transport is the one place every read passes through, and it refuses such a path with an `IllegalArgumentException` (the
 * client already reads that as «sin conexión») before any address, any `openConnection` and any credential exist.
 *
 * The table is the probe, kept: every row is refused by the pure builder AND by the real transport class, which throws the
 * same exception — an `IOException` here would be the proof that it tried to open a connection instead of refusing.
 */
class FinanzasReadPathTest {
    private val base = readBase()
    private val credentials = readCredentials()

    /**
     * Paths that are not the read path of this app. Each one is a shape `java.net.URL` reads as something other than a path:
     * a path with no leading `/` is appended to the HOST (`@evil.example` and `.evil.example` become the host), a `//` starts
     * a new authority, and a `\`, a tab, a space, a control character or a `#` ends the path or is read as something else.
     */
    private val hostile = listOf(
        "",
        "api/v1/movimientos",
        "@evil.example",
        ".evil.example",
        "evil.example/api/v1/movimientos",
        "https://evil.example/api/v1/movimientos",
        "//evil.example/api/v1/movimientos",
        "///evil.example",
        "/@evil.example",
        "/api/v1/movimientos@evil.example",
        "/api/v1/movimientos\\@evil.example",
        "\\@evil.example",
        "/api/v1/movimientos#@evil.example",
        "/api/v1/movimientos\t",
        "/api/v1/movimientos\n",
        "/api v1/movimientos",
        "/api/v1/movimientos\u0000",
        "/api/v1/movimientos\u007f",
        "/api/v1/../../version",
        "/api/v1/..",
        "/..",
    )

    @Test fun everyPathThatIsNotAReadPathIsRefusedAndNoAddressIsBuilt() {
        for (path in hostile) {
            val refused = runCatching { FinanzasReadPath.address(base, path) }
            assertTrue(
                "«${path.replace("\u0000", "\\0")}» must be refused, and got ${refused.getOrNull()}",
                refused.exceptionOrNull() is IllegalArgumentException,
            )
        }
    }

    @Test fun theRealTransportRefusesTheSamePathsBeforeAnyConnectionIsOpened() {
        // The transport is where every read passes (KN-38 T2a), so this is the seam: the refusal happens before the address
        // exists. An IOException would mean it built an address and tried to reach it, which is exactly the credential leak.
        val transport = FinanzasHttpsTransport()
        for (path in hostile) {
            val refused = runCatching { transport.get(base, credentials, path) }
            assertTrue(
                "«${path.replace("\u0000", "\\0")}» must be refused before any exchange, and got ${refused.getOrNull()}",
                refused.exceptionOrNull() is IllegalArgumentException,
            )
        }
    }

    @Test fun theReadPathsOfTheClientAreTheOnlyOnesItEverPassesAndTheyKeepTheBasesOrigin() {
        // `FinanzasReadRequest` builds every path out of the fixed routes plus, only where a month is the app's to choose, a
        // validated month and the one flag (Q9): no caller can widen that, and each built path is one the seam accepts. T2b's
        // `/api/v1/plan` is a FIXED path with no query at all, and T2c's `/api/v1/dashboard?mes=…` carries only its validated
        // month (Q10, S11): neither is a new rule, they are paths the existing rule already lets through, pinned here as legal
        // so a later narrowing of the rule cannot drop them silently.
        val legal = listOf(
            FinanzasReadRequest.movimientos(FinanzasMonth.parse("2026-03")!!),
            FinanzasReadRequest.meses(),
            FinanzasReadRequest.categorias(),
            FinanzasReadRequest.plan(),
            FinanzasReadRequest.dashboard(FinanzasMonth.parse("2026-03")!!),
        )
        assertEquals(
            listOf(
                "/api/v1/movimientos?mes=2026-03&incluirInternos=1",
                "/api/v1/meses",
                "/api/v1/categorias",
                "/api/v1/plan",
                "/api/v1/dashboard?mes=2026-03",
            ),
            legal,
        )
        // The dashboard route is a path the RULE already lets through: that is the check this unit makes — the gate is a path
        // rule, not an allowlist that would have to be widened.
        assertTrue("/api/v1/dashboard", FinanzasReadPath.permitted("/api/v1/dashboard"))
        for (path in legal) {
            assertTrue(path, FinanzasReadPath.permitted(path))
            assertEquals(base.value + path, FinanzasReadPath.address(base, path))
            assertTrue(path, FinanzasReadPath.sameOrigin(base, FinanzasReadPath.address(base, path)))
        }
        // A `..` inside a segment is not a `..` segment, so it is not a traversal; a query is a query; and a leading slash
        // already closed the authority, so a `.evil.example` after it is a path of this host and not a host (probed).
        for (path in listOf("/api/v1/a..b", "/api/v1/..secret", "/.evil.example", "/api/v1/meses?", "/api/v1/meses?mes=2026-03&incluirInternos=0")) {
            assertTrue(path, FinanzasReadPath.permitted(path))
        }
    }

    @Test fun anAddressThatLeftTheBasesHostOrPortIsNeverAccepted() {
        // The assertion after building: even if a future path builder let something through the text rules, the built address
        // is compared with the base's own host and port, and the probe the verifier ran is what that comparison sees.
        assertTrue(FinanzasReadPath.sameOrigin(base, "https://finanzas.example/api/v1/meses"))
        assertTrue("the base itself is the base's origin", FinanzasReadPath.sameOrigin(base, base.value))
        val moved = listOf(
            "https://evil.example/api/v1/meses",
            "https://finanzas.example.evil.example/api/v1/meses",
            "https://finanzas.example:8443/api/v1/meses",
            "http://finanzas.example/api/v1/meses",
            "https://finanzas.example@evil.example/api/v1/meses",
            "not an address at all",
        )
        for (address in moved) assertFalse(address, FinanzasReadPath.sameOrigin(base, address))
    }
}
