package com.kenai.android.finanzas

import com.kenai.android.core.BaseUrlParse
import com.kenai.android.core.FinanzasBaseUrl
import com.kenai.android.core.FinanzasClient
import com.kenai.android.core.FinanzasRequest
import com.kenai.android.core.FinanzasResponse
import com.kenai.android.core.FinanzasResult
import com.kenai.android.core.FinanzasToken
import com.kenai.android.core.FinanzasTransport
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    private fun accepted(typed: String): FinanzasBaseUrl = (FinanzasBaseUrl.parse(typed) as BaseUrlParse.Accepted).url

    /** The transport the tests use: records the call and answers whatever the case builds. */
    private class Fake(private val answer: () -> FinanzasResponse) : FinanzasTransport {
        var calls = 0
        var base: FinanzasBaseUrl? = null
        var token: FinanzasToken? = null
        override fun version(base: FinanzasBaseUrl, token: FinanzasToken): FinanzasResponse {
            calls++
            this.base = base
            this.token = token
            return answer()
        }
    }

    private fun resultOf(response: FinanzasResponse) = FinanzasClient(Fake { response }).version(base, pasted)

    @Test fun aContractOfOneIsConnectedAndTheRequestIsTheContracts() {
        val transport = Fake { FinanzasResponse(200, SUCCESS) }
        assertEquals(FinanzasResult.Connected("1"), FinanzasClient(transport).version(base, pasted))
        assertEquals(1, transport.calls)
        assertEquals("https://finanzas.example", transport.base?.value)
        assertEquals(pasted, transport.token?.value())
        // S5: the path is the contract's and the token is nowhere in the URL.
        assertEquals("https://finanzas.example/api/v1/version", FinanzasRequest.url(base))
        assertFalse(FinanzasRequest.url(base).contains(pasted))
    }

    @Test fun aContractThatIsNotTheStringOneIsSaidAndNothingElse() {
        assertEquals(FinanzasResult.WrongContract("2"), resultOf(FinanzasResponse(200, """{"ok":true,"data":{"contract":"2"}}""")))
        assertEquals(FinanzasResult.WrongContract(null), resultOf(FinanzasResponse(200, """{"ok":true,"data":{"app":"9.9.9"}}""")))
        // A number 1 is not the string "1": the contract's fact, taken literally.
        assertEquals(FinanzasResult.WrongContract(null), resultOf(FinanzasResponse(200, """{"ok":true,"data":{"contract":1}}""")))
    }

    @Test fun a401IsNotRecognisedWhetherItIsJsonOrAPlainRefusal() {
        for (body in listOf("""{"ok":false,"error":"unauthorized"}""", "Unauthorized")) {
            assertEquals(body, FinanzasResult.NotRecognised, resultOf(FinanzasResponse(401, body)))
        }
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
        assertEquals(FinanzasResult.Offline, FinanzasClient(transport).version(base, pasted))
        assertEquals("one call, no retry loop (S4)", 1, transport.calls)
    }

    @Test fun aValueThatIsNotATokenIsNeverSentAnywhere() {
        val values = listOf(
            "", "fnz_", "fnz_" + "A".repeat(42), "fnz_" + "A".repeat(44), "FNZ_" + "A".repeat(43),
            "fnz_" + "A".repeat(42) + "!", " $pasted", "Bearer $pasted",
        )
        for (value in values) {
            val transport = Fake { FinanzasResponse(200, SUCCESS) }
            assertEquals(value, FinanzasResult.BadToken(), FinanzasClient(transport).version(base, value))
            assertEquals("never sent: $value", 0, transport.calls)
        }
    }

    @Test fun twoClientsWithTwoTokensShareNothing() {
        val other = "fnz_" + "B".repeat(43)
        val one = Fake { FinanzasResponse(200, SUCCESS) }
        val two = Fake { FinanzasResponse(200, SUCCESS) }
        FinanzasClient(one).version(base, pasted)
        FinanzasClient(two).version(base, other)
        assertEquals(pasted, one.token?.value())
        assertEquals(other, two.token?.value())
        assertTrue(one.token != two.token)
    }

    @Test fun aBodyThatEchoesSomethingSecretShapedIsNeverEchoedBack() {
        val result = resultOf(FinanzasResponse(200, """{"ok":true,"data":{"contract":"$pasted"}}"""))
        assertEquals(FinanzasResult.WrongContract(null), result)
        assertFalse(result.toString().contains(pasted))
    }

    private companion object {
        /** The contract's success, `app` and `schema` included: they are informative and are never hardcoded here. */
        const val SUCCESS = """{"ok":true,"data":{"contract":"1","app":"0.1.0","schema":17,"extra":true}}"""
    }
}
