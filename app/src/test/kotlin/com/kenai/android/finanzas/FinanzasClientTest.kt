package com.kenai.android.finanzas

import com.kenai.android.core.BaseUrlParse
import com.kenai.android.core.FinanzasAccess
import com.kenai.android.core.FinanzasBaseUrl
import com.kenai.android.core.FinanzasBody
import com.kenai.android.core.FinanzasClient
import com.kenai.android.core.FinanzasCredentials
import com.kenai.android.core.FinanzasHeaders
import com.kenai.android.core.FinanzasRequest
import com.kenai.android.core.FinanzasResponse
import com.kenai.android.core.FinanzasResult
import com.kenai.android.core.FinanzasRetryAfter
import com.kenai.android.core.FinanzasToken
import com.kenai.android.core.FinanzasTransport
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.MalformedURLException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-37 T1, S2–S5: what the phone says after one `GET /api/v1/version`. Every branch is the HTTP status and the `ok`
 * flag, never the message (the messages are Spanish prose, finanzas AS BUILT); a value that fails the token format is
 * never sent, and nothing is retried (the caller decides).
 */
class FinanzasClientTest {
    /** Obviously fake: `fnz_` and 43 `A`. No real token is anywhere in this repository. */
    private val pasted = "fnz_" + "A".repeat(43)
    private val base = accepted("https://finanzas.example")
    /** The two Access values, also fake: what a call to the tunnel carries besides the device token (WU1d). */
    private val access = FinanzasAccess.parse("a1b2c3d4e5f60718.access", "cfast_" + "b".repeat(48))!!
    private val credentials = FinanzasCredentials.of(access, FinanzasToken.parse(pasted)!!)

    private fun accepted(typed: String): FinanzasBaseUrl = (FinanzasBaseUrl.parse(typed) as BaseUrlParse.Accepted).url

    /** The transport the tests use: records the call and answers whatever the case builds. */
    private class Fake(private val answer: () -> FinanzasResponse) : FinanzasTransport {
        var calls = 0
        var base: FinanzasBaseUrl? = null
        var credentials: FinanzasCredentials? = null
        override fun version(base: FinanzasBaseUrl, credentials: FinanzasCredentials): FinanzasResponse {
            calls++
            this.base = base
            this.credentials = credentials
            return answer()
        }
    }

    private fun resultOf(response: FinanzasResponse) = FinanzasClient(Fake { response }).version(base, credentials)

    @Test fun aContractOfOneIsConnectedAndTheRequestIsTheContracts() {
        val transport = Fake { FinanzasResponse(200, SUCCESS) }
        assertEquals(FinanzasResult.Connected("1"), FinanzasClient(transport).version(base, credentials))
        assertEquals(1, transport.calls)
        assertEquals("https://finanzas.example", transport.base?.value)
        // WU1d: all three credentials reach the transport, and the Access pair is the one the owner pasted.
        assertEquals(pasted, transport.credentials?.token()?.value())
        assertEquals("a1b2c3d4e5f60718.access", transport.credentials?.access()?.clientId())
        assertEquals("cfast_" + "b".repeat(48), transport.credentials?.access()?.clientSecret())
        // What the transport would send, built from exactly what it received: the three headers and nothing else.
        assertEquals(
            setOf("Authorization", "CF-Access-Client-Id", "CF-Access-Client-Secret"),
            FinanzasRequest.headers(transport.credentials!!).keys,
        )
        // S5: the path is the contract's and no credential is anywhere in the URL.
        assertEquals("https://finanzas.example/api/v1/version", FinanzasRequest.url(base))
        for (value in listOf(pasted, "a1b2c3d4e5f60718.access", "cfast_")) assertFalse(FinanzasRequest.url(base).contains(value))
    }

    @Test fun theAccessAnswersOfTheTunnelAreToldApartFromADeviceTokenFinanzasDoesNotKnow() {
        // WU1d, item 5: the coordinator's rule, with no case left ambiguous and no body needed. Access refuses this client
        // (a 302 of any shape, a 401 whose scheme is not Bearer, any 403); finanzas refuses the device token (a 401 whose
        // WWW-Authenticate scheme is Bearer). The owner is told one of two different things, so the two results differ (S3).
        val unauthorized = """{"ok":false,"error":"unauthorized"}"""
        val edge = "Cloudflare-Access resource_metadata=\"urn:cf:access\""
        val once = "<html><body>Redirecting to the access login page</body></html>"
        val table = listOf(
            // Any 302. A `Location` is a header the transport never hands on and the rule reads nothing but the status, so a
            // 302 with one and a 302 without one cannot answer differently: the status is the whole rule.
            "302 without a Location" to (FinanzasResponse(302, "") to FinanzasResult.AccessNotAuthorised),
            "302 with a redirect page" to (FinanzasResponse(302, once) to FinanzasResult.AccessNotAuthorised),
            "302 carrying an Access header" to (FinanzasResponse(302, once, 60, edge) to FinanzasResult.AccessNotAuthorised),
            // A 401 whose scheme (the first whitespace-delimited token, case-insensitively) is Bearer: finanzas does not
            // know this device token, JSON body or not.
            "401 Bearer" to (FinanzasResponse(401, unauthorized, 60, "Bearer") to FinanzasResult.NotRecognised),
            "401 bearer with a realm" to (FinanzasResponse(401, "", 60, "bearer realm=\"finanzas\"") to FinanzasResult.NotRecognised),
            "401 BEARER in another case" to (FinanzasResponse(401, unauthorized, 60, "BEARER realm=x") to FinanzasResult.NotRecognised),
            "401 Bearer, trimmed" to (FinanzasResponse(401, unauthorized, 60, "  Bearer  ") to FinanzasResult.NotRecognised),
            // Every other 401 is Access refusing the service token: its own scheme, none at all, an empty one, an HTML edge.
            "401 Cloudflare-Access" to (FinanzasResponse(401, "", 60, edge) to FinanzasResult.AccessNotAuthorised),
            "401 with no header" to (FinanzasResponse(401, unauthorized) to FinanzasResult.AccessNotAuthorised),
            "401 with an empty header" to (FinanzasResponse(401, "", 60, "   ") to FinanzasResult.AccessNotAuthorised),
            "401 HTML and no header" to (FinanzasResponse(401, "<html>Access denied</html>") to FinanzasResult.AccessNotAuthorised),
            "401 Basic" to (FinanzasResponse(401, "", 60, "Basic realm=\"x\"") to FinanzasResult.AccessNotAuthorised),
            // Any 403, whatever it carries: Access refused the service token itself.
            "403 with no header" to (FinanzasResponse(403, "Forbidden") to FinanzasResult.AccessNotAuthorised),
            "403 Bearer" to (FinanzasResponse(403, "", 60, "Bearer") to FinanzasResult.AccessNotAuthorised),
            "403 Cloudflare-Access" to (FinanzasResponse(403, "", 60, edge) to FinanzasResult.AccessNotAuthorised),
            // And every mapping this unit already had keeps it.
            "200" to (FinanzasResponse(200, SUCCESS) to FinanzasResult.Connected("1")),
            "429" to (FinanzasResponse(429, "", 60) to FinanzasResult.RateLimited(60)),
            "429 without a usable wait" to (FinanzasResponse(429, "") to FinanzasResult.RateLimited(60)),
            "503" to (FinanzasResponse(503, "") to FinanzasResult.Busy),
            "502" to (FinanzasResponse(502, "") to FinanzasResult.Offline),
            "500" to (FinanzasResponse(500, "") to FinanzasResult.Unreadable),
        )
        // Every row at once, so one failing shape cannot hide the others.
        val wrong = table.mapNotNull { (name, row) ->
            val (response, expected) = row
            resultOf(response).takeIf { it != expected }?.let { "$name: expected $expected, got $it" }
        }
        assertEquals("no case left ambiguous", emptyList<String>(), wrong)
        assertTrue("Access and the device token are two different results, never one sentence", FinanzasResult.AccessNotAuthorised != FinanzasResult.NotRecognised)
    }

    /** The answer's lines as the JDK gives them: index 0 is the status line (null key, the line as value), then the fields, then null/null. */
    private fun jdkShape(name: String, vararg fields: Pair<String?, String?>): String? = FinanzasHeaders.firstHeader(
        name, { i -> if (i == 0) null else fields.getOrNull(i - 1)?.first },
        { i -> if (i == 0) "HTTP/1.1 401 Unauthorized" else fields.getOrNull(i - 1)?.second },
    )

    /** The same answer as Android's OkHttp-backed connection gives it, where index 0 is already the first REAL header: UNVERIFIED on a device. */
    private fun androidShape(name: String, vararg fields: Pair<String?, String?>): String? =
        FinanzasHeaders.firstHeader(name, { fields.getOrNull(it)?.first }, { fields.getOrNull(it)?.second })

    @Test fun theAccessHeaderIsFoundPastTheStatusLineOfARealAnswer() {
        val present: Array<Pair<String?, String?>> = arrayOf("Content-Type" to "application/json", "WWW-Authenticate" to "Bearer", "Set-Cookie" to "x")
        assertEquals("the review case: index 0 is the status line, never the end", "Bearer", jdkShape("WWW-Authenticate", *present))
        assertEquals("compared case-insensitively", "Bearer", jdkShape("www-authenticate", *present))
        assertEquals("the first of two wins", "Bearer", jdkShape("WWW-Authenticate", "WWW-Authenticate" to "Bearer", "WWW-Authenticate" to "Basic"))
        assertEquals("a null key with a value is skipped, not the end", "Bearer", jdkShape("WWW-Authenticate", "Content-Type" to "x", null to "no name", "WWW-Authenticate" to "Bearer"))
        assertNull("absence is null", jdkShape("WWW-Authenticate", "Content-Type" to "x"))
        assertNull("only the status line answers null", jdkShape("WWW-Authenticate"))
        assertEquals("a value is trimmed", "Bearer realm=x", jdkShape("WWW-Authenticate", "WWW-Authenticate" to "  Bearer realm=x  "))
        assertEquals("and cut to what the client may read", 256, jdkShape("X-Long", "X-Long" to "y".repeat(1000))?.length)
        // Android's shape on the same answer: index 0 is a real header and there is no status line to skip.
        assertEquals("found at index 0 of the Android shape", "Bearer", androidShape("WWW-Authenticate", "WWW-Authenticate" to "Bearer", "Content-Type" to "x"))
        assertEquals("and among its later headers too", "Bearer", androidShape("WWW-Authenticate", "Content-Type" to "x", "WWW-Authenticate" to "Bearer"))
        assertNull("an accessor that throws is no header and no crash", FinanzasHeaders.firstHeader("WWW-Authenticate", { throw IllegalStateException("boom") }, { "Bearer" }))
        assertNull("and neither is a value that throws", FinanzasHeaders.firstHeader("WWW-Authenticate", { "WWW-Authenticate" }, { throw IllegalStateException("boom") }))
        var walked = 0
        assertNull("an endless answer stops at the bound", FinanzasHeaders.firstHeader("WWW-Authenticate", { walked++; "X-Other" }, { walked++; "y" }))
        assertTrue("bounded, not endless: $walked", walked <= 400)
    }

    @Test fun aFinanzas401ArrivesAsNotRecognisedThroughTheRealExtractionPath() {
        // The point of this unit (item 3): two sentences, kept apart through the extraction the transport really does.
        fun answer(vararg fields: Pair<String?, String?>): FinanzasResult =
            resultOf(FinanzasResponse(401, """{"ok":false,"error":"unauthorized"}""", 60, jdkShape("WWW-Authenticate", *fields)))
        assertEquals(FinanzasResult.NotRecognised, answer("Content-Type" to "application/json", "WWW-Authenticate" to "Bearer"))
        assertEquals(FinanzasResult.AccessNotAuthorised, answer("Content-Type" to "application/json"))
        assertEquals(FinanzasResult.AccessNotAuthorised, answer("WWW-Authenticate" to "Cloudflare-Access resource_metadata=x"))
    }

    @Test fun aResponseThatPrintsCarriesNoBodyAndNoAccessHeaderValue() {
        // The server, or the edge in front of it, could echo a credential into its answer: a formatted response carries the
        // status, the body's length and the wait, and not one character of either (WU1d, item 4).
        val response = FinanzasResponse(401, """{"ok":false,"echo":"$pasted"}""", 60, "Cloudflare-Access resource_metadata=\"$pasted\"")
        val printed = response.toString()
        assertFalse(printed, printed.contains(pasted))
        assertFalse(printed, printed.contains("Cloudflare-Access"))
        assertTrue("the status is shown: $printed", printed.contains("401"))
        assertTrue("the body's length is shown: $printed", printed.contains(response.body.length.toString()))
        assertTrue("the wait is shown: $printed", printed.contains("60"))
    }

    @Test fun aContractThatIsNotTheStringOneIsSaidAndNothingElse() {
        assertEquals(FinanzasResult.WrongContract("2"), resultOf(FinanzasResponse(200, """{"ok":true,"data":{"contract":"2"}}""")))
        assertEquals(FinanzasResult.WrongContract(null), resultOf(FinanzasResponse(200, """{"ok":true,"data":{"app":"9.9.9"}}""")))
        // A number 1 is not the string "1": the contract's fact, taken literally.
        assertEquals(FinanzasResult.WrongContract(null), resultOf(FinanzasResponse(200, """{"ok":true,"data":{"contract":1}}""")))
    }

    @Test fun a429SaysHowLongToWaitAndSaysSixtyWithoutAUsableHeader() {
        assertEquals(FinanzasResult.RateLimited(60), resultOf(FinanzasResponse(429, """{"ok":false,"error":"rate_limited"}""", 60)))
        assertEquals(FinanzasResult.RateLimited(60), resultOf(FinanzasResponse(429, """{"ok":false,"error":"rate_limited"}""")))
        assertEquals(FinanzasResult.RateLimited(7), resultOf(FinanzasResponse(429, "", 7)))
    }

    @Test fun a503IsBusyInJsonAndInPlainText() {
        for (body in listOf("""{"ok":false,"error":{"code":"tokens_busy","message":"en cola"}}""", "Service Unavailable")) {
            assertEquals(body, FinanzasResult.Busy, resultOf(FinanzasResponse(503, body)))
        }
    }

    @Test fun aBodyThisUnitCannotReadIsUnreadableAndNeverACrash() {
        val responses = listOf(
            FinanzasResponse(200, "no es json"), // a boundary's plain text on the success path
            FinanzasResponse(200, ""), // an empty body
            FinanzasResponse(200, "<html>gateway</html>"),
            FinanzasResponse(200, """{"ok":false,"error":"unauthorized"}"""), // a 200 whose envelope says it failed
            FinanzasResponse(200, """{"ok":true}"""), // ok, no data
            FinanzasResponse(405, """{"ok":false,"error":"POST is not allowed here"}"""),
        )
        for (response in responses) assertEquals(response.body, FinanzasResult.Unreadable, resultOf(response))
    }

    @Test fun noAnswerIsOfflineAndTheCallIsNotRepeated() {
        val transport = Fake { throw IOException("timeout") }
        assertEquals(FinanzasResult.Offline, FinanzasClient(transport).version(base, credentials))
        assertEquals("one call, no retry loop (S4)", 1, transport.calls)
    }

    @Test fun aValueThatIsNotATokenIsNeverSentAnywhere() {
        val values = listOf(
            "", "fnz_", "fnz_" + "A".repeat(42), "fnz_" + "A".repeat(44), "FNZ_" + "A".repeat(43),
            "fnz_" + "A".repeat(42) + "!", " $pasted", "Bearer $pasted",
        )
        for (value in values) {
            val transport = Fake { FinanzasResponse(200, SUCCESS) }
            assertEquals(value, FinanzasResult.BadToken(), FinanzasClient(transport).version(base, access, value))
            assertEquals("never sent: $value", 0, transport.calls)
        }
    }

    @Test fun twoClientsWithTwoTokensShareNothing() {
        val other = "fnz_" + "B".repeat(43)
        val one = Fake { FinanzasResponse(200, SUCCESS) }
        val two = Fake { FinanzasResponse(200, SUCCESS) }
        FinanzasClient(one).version(base, credentials)
        FinanzasClient(two).version(base, FinanzasCredentials.of(access, FinanzasToken.parse(other)!!))
        assertEquals(pasted, one.credentials?.token()?.value())
        assertEquals(other, two.credentials?.token()?.value())
        assertTrue(one.credentials?.token() != two.credentials?.token())
    }

    @Test fun aBodyThatEchoesSomethingSecretShapedIsNeverEchoedBack() {
        val result = resultOf(FinanzasResponse(200, """{"ok":true,"data":{"contract":"$pasted"}}"""))
        assertEquals(FinanzasResult.WrongContract(null), result)
        assertFalse(result.toString().contains(pasted))
    }

    @Test fun aResponsePrintsNoBodyAtAll() {
        // The server could echo the bearer token into its own body; a formatted string must not carry it (advisory E).
        val response = FinanzasResponse(200, """{"ok":true,"data":{"echo":"$pasted"}}""", 60)
        val printed = response.toString()
        assertFalse(printed, printed.contains(pasted))
        assertFalse(printed, printed.contains("fnz_"))
        assertTrue("the status is shown: $printed", printed.contains("200"))
        assertTrue("the body's length is shown: $printed", printed.contains(response.body.length.toString()))
        assertTrue("the wait is shown: $printed", printed.contains("60"))
    }

    @Test fun onlyTheJsonBooleanTrueIsAnOkFlag() {
        for (flag in listOf("\"true\"", "1", "\"yes\"", "0", "null")) {
            assertEquals(flag, FinanzasResult.Unreadable, resultOf(FinanzasResponse(200, """{"ok":$flag,"data":{"contract":"1"}}""")))
        }
        assertEquals(FinanzasResult.Connected("1"), resultOf(FinanzasResponse(200, """{"ok":true,"data":{"contract":"1"}}""")))
    }

    @Test fun onlyASuccessCarriesABodyAndOnlyUpToTheCap() {
        // Advisory A: the rule that decides it is the tested one in `core`, not a literal inside the phone's transport.
        assertTrue(FinanzasBody.carriesBody(200))
        for (status in listOf(204, 401, 405, 429, 500, 503)) {
            assertFalse("$status carries no body this app reads", FinanzasBody.carriesBody(status))
        }
        assertEquals("the cap the transport and the client share", CAP_BYTES, FinanzasBody.MAX_BYTES)
        val atCap = ByteArray(CAP_BYTES) { 'a'.code.toByte() }
        assertEquals(String(atCap, Charsets.UTF_8), FinanzasBody.read(ByteArrayInputStream(atCap)))
        assertNull(
            "one byte over the cap is no body at all, never a truncated one",
            FinanzasBody.read(ByteArrayInputStream(ByteArray(CAP_BYTES + 1) { 'a'.code.toByte() })),
        )
        assertTrue(FinanzasBody.isOverCap(String(atCap, Charsets.UTF_8) + "a"))
        assertFalse(FinanzasBody.isOverCap(String(atCap, Charsets.UTF_8)))
    }

    @Test fun aBodyLongerThanTheCapIsUnreadableAndNeverTruncatedJson() {
        val atCap = SUCCESS + " ".repeat(CAP_BYTES - SUCCESS.length)
        assertEquals("exactly the cap is read", FinanzasResult.Connected("1"), resultOf(FinanzasResponse(200, atCap)))
        val overCap = SUCCESS + " ".repeat(CAP_BYTES - SUCCESS.length + 1)
        assertEquals(
            "one byte over the cap is a failure, never a body a parser may read",
            FinanzasResult.Unreadable,
            resultOf(FinanzasResponse(200, overCap)),
        )
    }

    @Test fun aGatewayThatNeverReachedFinanzasIsOfflineAndEveryOtherStatusIsUnreadable() {
        // S4: 502 and 504, and Cloudflare's 520..530 when finanzas is down behind the tunnel, are the gateway saying
        // finanzas did not answer — «sin conexión» — and not an answer this unit can make sense of.
        for (status in listOf(502, 504, 520, 522, 530)) {
            assertEquals("$status is «sin conexión»", FinanzasResult.Offline, resultOf(FinanzasResponse(status, "")))
            assertEquals("$status with a boundary's plain text too", FinanzasResult.Offline, resultOf(FinanzasResponse(status, "Bad gateway")))
        }
        // 503 is finanzas' own retryable answer and stays Busy; everything else is Unreadable. 302 and 403 left this list in
        // WU1d, where they became the tunnel's own refusal, and 301 stays: only a 302 is Access's redirect.
        assertEquals(FinanzasResult.Busy, resultOf(FinanzasResponse(503, "")))
        for (status in listOf(500, 501, 301, 307, 404, 405, 204)) {
            assertEquals("$status is not an answer this unit can use", FinanzasResult.Unreadable, resultOf(FinanzasResponse(status, "")))
        }
    }

    @Test fun aRetryAfterThatIsNotOneToAnHourBecomesTheDefault() {
        assertEquals(1, FinanzasRetryAfter.seconds("1"))
        assertEquals(60, FinanzasRetryAfter.seconds("60"))
        assertEquals("the last usable second", 3_600, FinanzasRetryAfter.seconds("3600"))
        for (raw in listOf(null, "", "   ", "0", "-5", "3601", "2147483647", "soon", "60.5", "60s")) {
            assertEquals("«$raw» is not a usable wait", FinanzasRetryAfter.DEFAULT_SECONDS, FinanzasRetryAfter.seconds(raw))
        }
        assertEquals("the header is trimmed, not rejected", 60, FinanzasRetryAfter.seconds(" 60 "))
        // And a transport that handed the client an unusable wait cannot make it wait for one either.
        assertEquals(FinanzasResult.RateLimited(60), resultOf(FinanzasResponse(429, "", -5)))
        assertEquals(FinanzasResult.RateLimited(60), resultOf(FinanzasResponse(429, "", 2_147_483_647)))
        assertEquals(FinanzasResult.RateLimited(3_600), resultOf(FinanzasResponse(429, "", 3_600)))
    }

    @Test fun aBodyThatTricklesInIsRefusedBetweenReadsSoOneReadCanCrossTheDeadline() {
        // A read timeout bounds one read, never the whole body, and the total deadline is checked only when a read RETURNS:
        // it is a bound between reads, not a hard one. A server sending a byte every 9 s trips it on the third read, two
        // reads after it was already past 20 s.
        val clock = Clock()
        val trickle = Trickle(clock, NINE_SECONDS)
        val thrown = runCatching { FinanzasBody.read(trickle, clock = { clock.now }) }
        assertTrue("a body past the deadline is an IOException: ${thrown.exceptionOrNull()}", thrown.exceptionOrNull() is IOException)
        assertEquals("the check happens after a read returns, so the read that crossed the deadline still completed", 3, trickle.reads)
        assertEquals("the deadline the phone uses is 20 s", 20_000L, FinanzasBody.MAX_TOTAL_MS)
        // A body that arrives inside the deadline is simply the body.
        val fast = Clock()
        assertEquals(SUCCESS, FinanzasBody.read(ByteArrayInputStream(SUCCESS.toByteArray()), clock = { fast.now }))
    }

    @Test fun theDocumentedFigureOfOneBodyIsTheDeadlinePlusOneReadTimeoutAndNoUpperBound() {
        // The total is checked between completed reads and never interrupts one, and one `InputStream.read` can itself take
        // several socket reads (chunk framing): not even 20 s + 10 s bounds a body, it is only the figure this app documents.
        assertEquals("the read timeout the phone's transport configures", 10_000L, FinanzasBody.TRANSPORT_READ_TIMEOUT_MS)
        assertEquals("the documented figure of one body: the deadline plus one read timeout", 30_000L, FinanzasBody.MAX_BODY_MS)
        assertEquals(FinanzasBody.MAX_TOTAL_MS + FinanzasBody.TRANSPORT_READ_TIMEOUT_MS, FinanzasBody.MAX_BODY_MS)
        // The number is named twice by necessity (the transport is the other half and is not the tested one), so a drift
        // between them would turn the stated worst case into a lie: it is pinned here.
        val transport = File("src/main/kotlin/com/kenai/android/app/FinanzasHttpsTransport.kt").readText()
        assertTrue("the transport's read timeout is the one named above", transport.contains("READ_TIMEOUT_MS = 10_000"))
    }

    @Test fun theScanIsAWhitelistThatRefusesNonStandardJsonOnPurposeSoItCannotDisagreeWithTheLenientParser() {
        // Android's org.json is lenient — a quote inside an unquoted literal, single-quoted strings, `//`, `/* */` and `#`
        // comments — and a scan that guessed at that can always be walked around: the reported bypass ends an unquoted
        // literal in a `"`, so the scan opened a string there, closed it at a field name's opening quote and reopened it at
        // its closing quote, hiding 33 nested arrays the parser then recursed through. So what the scan cannot track is
        // refused instead of guessed at, and no second string delimiter is left to disagree about.
        val deep = "[".repeat(FinanzasBody.MAX_NESTING + 1) + "]".repeat(FinanzasBody.MAX_NESTING + 1)
        assertTrue(
            "a single-quoted string is refused, so its quote cannot open one",
            FinanzasBody.tooDeep("{\"ok\":true,\"note\":'a \" b',\"pad\":$deep}"),
        )
        // The bypass in the shapes the review named: whatever ends an unquoted run, the quote after it is refused.
        for (literal in listOf("x", "1", "e", "true ")) {
            assertTrue(literal, FinanzasBody.tooDeep("{\"ok\":true,\"v\":$literal\",\"k\":$deep}"))
        }
        assertTrue(
            "a comment is refused, so a quote inside it cannot open a string that hides the nesting",
            FinanzasBody.tooDeep("{\"ok\":true// \"\n,\"pad\":$deep}"),
        )
        assertTrue("`#` outside a string is refused too", FinanzasBody.tooDeep("{\"ok\":true # \" }"))
        assertTrue("a block comment is refused with the quote it holds", FinanzasBody.tooDeep("{\"ok\":true/* \" */,\"pad\":$deep}"))
        assertTrue("`;` outside a string is refused", FinanzasBody.tooDeep("{\"ok\":true;\"pad\":$deep}"))
        assertTrue("`=` outside a string is refused", FinanzasBody.tooDeep("{\"ok\":true=\"pad\":$deep}"))
        // REG-001, deliberately and not a leniency lost by accident: a single quote is not standard JSON, and org.json's
        // tolerance of it is exactly what lets a quote inside unquoted text desynchronise any scan from the parser. Finanzas
        // writes its bodies with a standard JSON encoder, so refusing this body loses no legitimate answer — the client used
        // to read it as Connected("1") and now refuses it on purpose.
        val singleQuoted = "{\"ok\":true,\"data\":{\"contract\":\"1\",\"note\":'[[[ \"'}}"
        assertTrue("a single-quoted string is refused on purpose: it is not standard JSON", FinanzasBody.tooDeep(singleQuoted))
        assertEquals(
            "and it is no answer either, on purpose",
            FinanzasResult.Unreadable,
            resultOf(FinanzasResponse(200, singleQuoted)),
        )
        val mixed = "{\"ok\":true,\"data\":{\"contract\":\"1\",\"note\":\"it's a / #\"}}"
        assertFalse("a double-quoted string holding `'`, `/` and `#` is not a refusal", FinanzasBody.tooDeep(mixed))
        assertEquals("and it is a body this app reads", FinanzasResult.Connected("1"), resultOf(FinanzasResponse(200, mixed)))
        assertFalse("the body the contract sends is not refused", FinanzasBody.tooDeep(SUCCESS))
        // An unterminated string, a body that stops short and a trailing lone backslash are refused before anything parses
        // them, so a hostile body cannot leave the scan somewhere the parser reads differently.
        assertTrue("an unterminated string is refused", FinanzasBody.tooDeep("{\"ok\":true,\"note\":\"never closed"))
        assertTrue("an escaped quote at the end leaves the object open", FinanzasBody.tooDeep("{\"ok\":true,\"note\":\"x\\\""))
        assertTrue("a trailing lone backslash is refused", FinanzasBody.tooDeep("{\"ok\":true,\"note\":\"x\\"))
        assertEquals(
            "every JSON type in one body is a body this app reads",
            FinanzasResult.Connected("1"),
            resultOf(FinanzasResponse(200, """{"ok":true,"data":{"contract":"1","s":"a\"b","n":-0.5e+3,"z":0,"t":true,"f":false,"x":null}}""")),
        )
        assertEquals("an empty body is no answer at all", FinanzasResult.Unreadable, resultOf(FinanzasResponse(200, "")))
    }

    @Test fun everyBodyTheWhitelistRefusesIsUnreadableThroughThePublicClientAndNothingIsThrown() {
        // R3-001: the bypass is closed only when the answer the phone gets is Unreadable, not merely when the scan says so.
        // Each body also carries the contract's own `data`, so a body that reached org.json would answer Connected("1"):
        // this asserts the gate is what refuses it, and that nothing a deep body can do — a StackOverflowError included,
        // which no catch here covers — escapes to the caller.
        val deep = "[".repeat(FinanzasBody.MAX_NESTING + 1) + "]".repeat(FinanzasBody.MAX_NESTING + 1)
        val data = ",\"data\":{\"contract\":\"1\"}"
        val bypasses = listOf(
            "an unquoted x ending in a quote" to "{\"ok\":true$data,\"v\":x\",\"k\":$deep}",
            "an unquoted 1 ending in a quote" to "{\"ok\":true$data,\"v\":1\",\"k\":$deep}",
            "an unquoted e ending in a quote" to "{\"ok\":true$data,\"v\":e\",\"k\":$deep}",
            "an unquoted true ending in a quote" to "{\"ok\":true$data,\"v\":true \",\"k\":$deep}",
            "a bare word" to "{\"ok\":true$data,\"v\":palabra,\"k\":$deep}",
            "a single-quoted string" to "{\"ok\":true$data,\"note\":'a \" b',\"pad\":$deep}",
            "a // comment holding a quote" to "{\"ok\":true// \"\n$data,\"pad\":$deep}",
            "a /* */ comment holding a quote" to "{\"ok\":true/* \" */$data,\"pad\":$deep}",
            "a # outside a string" to "{\"ok\":true$data # \" }",
            "a ; outside a string" to "{\"ok\":true$data;\"pad\":$deep}",
            "a = outside a string" to "{\"ok\":true$data=\"pad\":$deep}",
        )
        // Client first, and every body at once: a body the scan refuses but the client reads is a bypass still open.
        val answered = bypasses.map { (name, body) -> name to runCatching { resultOf(FinanzasResponse(200, body)) } }
        assertEquals(
            "every bypass body is Unreadable through the public client, and nothing is thrown on the way",
            emptyList<String>(),
            answered.filter { (_, r) -> r.getOrNull() != FinanzasResult.Unreadable || r.exceptionOrNull() != null }
                .map { (name, r) -> "$name: ${r.exceptionOrNull() ?: r.getOrNull()}" },
        )
        for ((name, body) in bypasses) assertTrue("$name is refused by the scan", FinanzasBody.tooDeep(body))
        // And the answers a real finanzas writes are still read: the whitelist refuses nothing legitimate.
        assertEquals("the contract's own success body", FinanzasResult.Connected("1"), resultOf(FinanzasResponse(200, SUCCESS)))
        assertEquals(
            "every JSON type in one body is still read",
            FinanzasResult.Connected("1"),
            resultOf(FinanzasResponse(200, """{"ok":true,"data":{"contract":"1","s":"a\"b","n":-0.5e+3,"z":0,"t":true,"f":false,"x":null}}""")),
        )
    }

    @Test fun aBodyNestedDeeperThanTheLimitIsUnreadableAndBracketsInAStringAreNotNesting() {
        // Android's and the JVM's org.json have no nesting limit: a hostile 200 body of deeply nested brackets could end in
        // a StackOverflowError nothing catches, so the body is scanned before it is parsed (WU1c, D6).
        assertEquals(32, FinanzasBody.MAX_NESTING)
        val arrays = "[".repeat(FinanzasBody.MAX_NESTING) + "]".repeat(FinanzasBody.MAX_NESTING)
        val braces = "{".repeat(FinanzasBody.MAX_NESTING) + "}".repeat(FinanzasBody.MAX_NESTING)
        val mixed = "[" + "{".repeat(FinanzasBody.MAX_NESTING - 2) + "}".repeat(FinanzasBody.MAX_NESTING - 2) + "]"
        assertFalse("32 levels is a body", FinanzasBody.tooDeep(arrays))
        assertTrue("33 is not", FinanzasBody.tooDeep("[".repeat(FinanzasBody.MAX_NESTING + 1) + "]".repeat(FinanzasBody.MAX_NESTING + 1)))
        assertFalse("32 braces too", FinanzasBody.tooDeep(braces))
        assertTrue("33 braces are not", FinanzasBody.tooDeep("{".repeat(FinanzasBody.MAX_NESTING + 1) + "}".repeat(FinanzasBody.MAX_NESTING + 1)))
        assertFalse("a mix of the two nests just as deep", FinanzasBody.tooDeep(mixed))
        assertTrue("and one level more of it is refused", FinanzasBody.tooDeep("[" + braces + "]"))
        assertTrue("a closer with nothing open is refused", FinanzasBody.tooDeep("]"))
        assertTrue("100000 brackets are refused, not an overflow of this app's own stack", FinanzasBody.tooDeep("[".repeat(100_000)))
        assertFalse("nothing at all is not deep", FinanzasBody.tooDeep(""))
        val atLimit = """{"ok":true,"data":{"contract":"1","pad":${"[".repeat(30)}${"]".repeat(30)}}}"""
        assertEquals("a deep but printable body is still read", FinanzasResult.Connected("1"), resultOf(FinanzasResponse(200, atLimit)))
        val overLimit = """{"ok":true,"data":{"contract":"1","pad":${"[".repeat(31)}${"]".repeat(31)}}}"""
        assertEquals("one level more is refused", FinanzasResult.Unreadable, resultOf(FinanzasResponse(200, overLimit)))
        val inString = """{"ok":true,"data":{"contract":"1","note":"${"[".repeat(100)}"}}"""
        assertEquals("brackets inside a string are text, not nesting", FinanzasResult.Connected("1"), resultOf(FinanzasResponse(200, inString)))
    }

    @Test fun anAddressThatCannotBeOpenedIsOfflineNotACrash() {
        // Advisory G: building the connection must never end the app on an unchecked exception.
        assertEquals(FinanzasResult.Offline, FinanzasClient(Fake { throw IllegalArgumentException("port out of range") }).version(base, credentials))
        assertEquals(FinanzasResult.Offline, FinanzasClient(Fake { throw MalformedURLException("no host") }).version(base, credentials))
    }

    private companion object {
        /** The cap the body rule of T1 sets: 64 KiB, read from the answer only when it is a success. */
        const val CAP_BYTES = 64 * 1024

        /** The contract's success, `app` and `schema` included: they are informative and are never hardcoded here. */
        const val SUCCESS = """{"ok":true,"data":{"contract":"1","app":"0.1.0","schema":17,"extra":true}}"""

        /** What a byte costs a server that wants to hold the thread: more than a read timeout, less than the deadline. */
        const val NINE_SECONDS = 9_000_000_000L
    }

    /** A clock a test moves by hand: [FinanzasBody.read] must ask for the time instead of reading the wall's. */
    private class Clock {
        var now = 0L
    }

    /** A body that arrives one byte per read, and each read takes [step]: only a total deadline can bound this. */
    private class Trickle(private val clock: Clock, private val step: Long) : InputStream() {
        var reads = 0
        override fun read(): Int = advance()
        override fun read(b: ByteArray, off: Int, len: Int): Int = advance().also { b[off] = 'a'.code.toByte() }
        private fun advance(): Int {
            reads += 1
            clock.now += step
            return 'a'.code
        }
    }
}
