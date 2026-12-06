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
 *
 * The match itself is whitespace-aware (R1-001, R3-001): Kotlin may put a newline, a space or both between the receiver,
 * the separator and the member, and the safe call `?.` and the callable reference `::` are the same access. The last test
 * proves each of those forms is named and that a look-alike is not, so the guard cannot pass by formatting.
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
     * The separator between a receiver and its member, with whitespace allowed on BOTH sides of it (R1-001, R3-001): the
     * plain dot, the safe call and the callable reference. A formatted call is the same call, so it is the same match.
     */
    private val access = """\s*(?:\.|\?\.|::)\s*"""

    /**
     * [receiver] followed by [member] through [access], case-exact and word-bounded, and only where the receiver is not the
     * tail of a longer name: `FinanzasRequest.headers` and `core.FinanzasRequest . headers` yes, `MyFinanzasRequest.headers`,
     * `FinanzasRequestX.headers` and `FinanzasRequest.headersFoo` no.
     */
    private fun accesses(receiver: String, member: String) =
        Regex("""(?<![A-Za-z0-9_])${Regex.escape(receiver)}$access${Regex.escape(member)}\b""")

    /**
     * What [text] names of the surface: the qualified form with any of the three separators, a member import (spaces or a
     * trailing `as` around it make no difference), an object reached through an alias, and the bare call a star import of the
     * object allows. It returns the member names, so a diagnostic says what a file names and not only where it is.
     */
    private fun named(text: String): List<String> {
        val found = surface.filter { accesses("FinanzasRequest", it).containsMatchIn(text) }.toMutableList()
        val aliases = Regex("""import\s+[\w.\s]*?(?<![A-Za-z0-9_])FinanzasRequest\s+as\s+([A-Za-z_]\w*)""")
            .findAll(text).map { it.groupValues[1] }
        for (alias in aliases) found += surface.filter { accesses(alias, it).containsMatchIn(text) }
        if (Regex("""import\s+[\w.\s]*?(?<![A-Za-z0-9_])FinanzasRequest\s*\.\s*\*""").containsMatchIn(text)) {
            found += surface.filter { Regex("""(?<![A-Za-z0-9_.])${Regex.escape(it)}\b""").containsMatchIn(text) }
        }
        return found.distinct()
    }

    /**
     * The whole text of every file under `src/main`, keyed by its path relative to it, `/`-separated on every OS: the file API
     * builds the key and the separator is normalised (R3-002), because [File.path] answers `\` on Windows and the exemption
     * list is written with `/`.
     */
    private fun files(): Map<String, String> = main.walkTopDown().filter { it.isFile }
        .associate { main.toPath().relativize(it.toPath()).toString().replace('\\', '/') to it.readText() }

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

    /**
     * The matcher's own proofs (R1-001, R3-001): every Kotlin spelling of the access is named, and a look-alike is not, so
     * the guard of the test above rests on behaviour that is checked here and not on a spelling. These literals live in
     * `src/test`, and the guard reads `src/main` only, so they never trip it.
     */
    @Test fun theMatcherNamesEveryKotlinFormOfTheAccessAndNoLookAlike() {
        val forms = listOf(
            "FinanzasRequest.headers(c)",
            "FinanzasRequest\n    .headers(c)",
            "FinanzasRequest .\n headers(c)",
            "FinanzasRequest?.headers(c)",
            "FinanzasRequest::headers",
            "import com.kenai.android.core.FinanzasRequest.headers",
            "import com.kenai.android.core . FinanzasRequest . headers as h",
            "import com.kenai.android.core.FinanzasRequest as R\nR\n.headers(c)",
        )
        for (source in forms) assertEquals("$source names headers", listOf("headers"), named(source))
        assertEquals("a callable reference names the constant", listOf("AUTHORIZATION"), named("FinanzasRequest::AUTHORIZATION"))
        val lookAlikes = listOf("FinanzasRequestX.headers", "MyFinanzasRequest.headers", "FinanzasRequest.headersFoo", "val headers = 1")
        for (source in lookAlikes) assertEquals("$source names nothing of the surface", emptyList<String>(), named(source))
    }
}
