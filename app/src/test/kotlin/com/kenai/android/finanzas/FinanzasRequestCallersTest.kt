package com.kenai.android.finanzas

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 T1 (S6, DERIVED from KN-37's open item D7): nothing guarded who calls [com.kenai.android.core.FinanzasRequest]'s
 * credential-carrying surface. Today exactly one production file hands those headers to a connection, and KN-38 adds the
 * first read calls of the same builder, so the guard is written **before** the second caller exists: a file that names
 * `headers(...)`, `AUTHORIZATION`, the Bearer's `authorization(...)` or one of the two Access header names fails here, and
 * it can only pass by a reviewed edit of the exemption list below.
 *
 * Every file under `src/main` is read WHOLE, not line by line (KN-37 WU2c widened the log guard for exactly that reason):
 * a call laid out over several lines, a member `import`, an `import ... FinanzasRequest as Alias` and a fully qualified
 * name inside a string (reflection) all name the surface. A mention inside a comment or a KDoc counts too, on purpose: a
 * comment that names the credential path is either exempted with its reason or fails, so prose can never quietly become
 * the next caller's excuse.
 */
class FinanzasRequestCallersTest {
    private val main = File("src/main")

    /**
     * What a file must not name unless it is exempt: the members of the builder that put a credential on a request — the
     * two header names the tunnel validates, the header finanzas validates, the call that builds all three and the call
     * that returns the Bearer they carry. `url(...)` is not one of them: an address carries no credential (KN-37 S5).
     */
    private val surface = listOf("headers", "AUTHORIZATION", "authorization", "CF_ACCESS_CLIENT_ID", "CF_ACCESS_CLIENT_SECRET")

    /** The one file that defines the surface: the only place a header name and a Bearer literal are written. */
    private val definition = "kotlin/com/kenai/android/core/FinanzasRequest.kt"

    /** The one caller allowed to hand the built headers to a connection: the transport, and nothing else. */
    private val transport = "kotlin/com/kenai/android/app/FinanzasHttpsTransport.kt"

    /**
     * The exemption list: explicit, minimal, one entry per file, each with the reason it may name the surface. It is the
     * definition plus the ONE caller (S6: «the exemption list is one entry, not a growing list»), and a second caller is
     * a human decision that edits this map — which the assertions below cannot let happen silently.
     */
    private val exempt = linkedMapOf(
        definition to "it defines the surface: the two Access header names, AUTHORIZATION, headers(...) and the Bearer",
        transport to "the one caller: it applies headers(...) to the connection with setRequestProperty",
    )

    /**
     * What [text] names of the surface: the qualified form, a member import, an object reached through an alias, and the
     * bare call a star import of the object allows. The qualified substring also covers `import ...FinanzasRequest.headers`
     * and a fully qualified name written as a string, because it is the same characters in the same file.
     */
    private fun named(text: String): List<String> {
        val found = surface.filter { text.contains("FinanzasRequest.$it") }.toMutableList()
        val aliases = Regex("""import\s+[\w.]*\.FinanzasRequest\s+as\s+([A-Za-z_]\w*)""").findAll(text).map { it.groupValues[1] }
        for (alias in aliases) found += surface.filter { text.contains("$alias.$it") }.map { "$alias.$it" }
        if (Regex("""import\s+[\w.]*\.FinanzasRequest\.\*""").containsMatchIn(text)) {
            found += surface.filter { Regex("""(?<![A-Za-z0-9_.])${Regex.escape(it)}\b""").containsMatchIn(text) }.map { "*.$it" }
        }
        return found.distinct()
    }

    /** The whole text of every file under `src/main`, keyed by its path relative to it: a guard reads the tree, not a list. */
    private fun files(): Map<String, String> = main.walkTopDown().filter { it.isFile }
        .associate { it.path.removePrefix("src/main/") to it.readText() }

    @Test fun onlyTheDefinitionAndItsOneCallerNameTheRequestBuildersHeaderSurface() {
        val text = files()
        // 1. Nothing in the app names the surface unless it is exempt. This is the guard: a second caller fails HERE.
        val strangers = text.mapValues { (_, body) -> named(body) }.filterValues { it.isNotEmpty() }.filterKeys { it !in exempt.keys }
        assertEquals(
            "no file of src/main may name ${surface.joinToString(" / ")} of FinanzasRequest except the exempt ones; " +
                "a second caller is a reviewed edit of the exemption list, never an exception: ${strangers.keys.sorted()}",
            emptyList<String>(),
            strangers.keys.sorted(),
        )
        // 2. The list is exactly what it says: the definition and ONE caller, so it cannot grow without failing here.
        assertEquals("the definition and exactly one caller", 2, exempt.size)
        assertEquals(
            "one caller: a second one takes a human decision and a reviewed edit of this map",
            listOf(transport),
            exempt.keys.filter { it != definition },
        )
        // 3. No stale entry: each exempt file exists and really names what it is exempt for.
        for (path in exempt.keys) assertTrue("$path is exempt, so it has to exist", main.resolve(path).isFile)
        val definitionText = text.getValue(definition)
        for (name in surface) assertTrue("$definition defines $name", definitionText.contains(name))
        assertEquals("the one caller holds the call today, and nothing of the surface beside it", listOf("headers"), named(text.getValue(transport)))
    }
}
