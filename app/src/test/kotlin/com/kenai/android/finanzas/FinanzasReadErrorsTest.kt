package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.FinanzasRead
import com.kenai.android.core.FinanzasReadResult
import com.kenai.android.core.FinanzasResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 T2a, S7: every read route classifies its failures with KN-37's human-approved table and nothing looser. The
 * classification is PER STATUS, not per route, so the same table is run against every read route (T2b added `/plan` and T2c
 * `/dashboard` to the same table instead of copying it): a route that answered differently would break the owner's one
 * sentence for a cause.
 *
 * Nothing is decided from a body beyond the envelope: a `429` whose body says `unauthorized` is still a wait, a `403` whose
 * body says `unauthorized` is still Cloudflare Access, and the English text of a `400` is never carried anywhere — the app
 * shows its own Spanish sentence (T4's).
 */
class FinanzasReadErrorsTest {
    private val credentials = readCredentials()
    private val base = readBase()

    /** What an outcome says, as one comparable word: enough to compare two routes' answers without unpacking three generic types. */
    private fun label(result: FinanzasReadResult<*>): String = when (result) {
        is FinanzasReadResult.Loaded -> "loaded"
        is FinanzasReadResult.RateLimited -> "wait ${result.retryAfterSeconds}"
        else -> result.toString()
    }

    private fun answer(route: Route, response: FinanzasResponse): FinanzasReadResult<*> {
        val read = FinanzasRead(FakeRead { response })
        return when (route) {
            Route.MOVIMIENTOS -> read.movimientos(base, credentials, FinanzasMonth.parse("2026-03")!!)
            Route.MESES -> read.meses(base, credentials)
            Route.CATEGORIAS -> read.categorias(base, credentials)
            Route.PLAN -> read.plan(base, credentials)
            Route.DASHBOARD -> read.dashboard(base, credentials, FinanzasMonth.parse("2026-03")!!)
        }
    }

    private enum class Route { MOVIMIENTOS, MESES, CATEGORIAS, PLAN, DASHBOARD }

    /** One row of the table: the shape of the answer and what every route says about it. */
    private data class Case(val name: String, val response: FinanzasResponse, val expected: String)

    private val table = listOf(
        // Cloudflare Access, before finanzas sees the request: any redirect and any 403, whatever they carry.
        Case("302 without a Location", FinanzasResponse(302, ""), "AccessNotAuthorised"),
        Case("403 with a page", FinanzasResponse(403, Fixtures.text("error-403-access-sintetico.html")), "AccessNotAuthorised"),
        Case("403 whose body says unauthorized", FinanzasResponse(403, """{"ok":false,"error":"unauthorized"}"""), "AccessNotAuthorised"),
        // finanzas does not know this device token: the 401 whose scheme is Bearer, and only that one.
        Case("401 Bearer", FinanzasResponse(401, Fixtures.text("error-401-unauthorized-sintetico.json"), wwwAuthenticate = "Bearer"), "NotRecognised"),
        Case("401 bearer realm", FinanzasResponse(401, "", wwwAuthenticate = "bearer realm=\"finanzas\""), "NotRecognised"),
        Case("401 Bearer realm=x", FinanzasResponse(401, "", wwwAuthenticate = "Bearer realm=\"x\""), "NotRecognised"),
        // The SCHEME decides, never a word inside the realm: a Basic challenge that happens to spell Bearer in its realm is
        // still Cloudflare Access's refusal, and a Bearer one is finanzas' own whatever its realm says.
        Case("401 Basic whose realm says Bearer", FinanzasResponse(401, "", wwwAuthenticate = "Basic realm=\"Bearer\""), "AccessNotAuthorised"),
        Case("401 with no header", FinanzasResponse(401, Fixtures.text("error-401-unauthorized-sintetico.json")), "AccessNotAuthorised"),
        Case("401 Cloudflare-Access", FinanzasResponse(401, "", wwwAuthenticate = "Cloudflare-Access resource_metadata=x"), "AccessNotAuthorised"),
        // The one wait, in both of its shapes: finanzas' JSON with Retry-After, and the tunnel's plain text without one.
        Case("429 JSON with Retry-After", FinanzasResponse(429, Fixtures.text("error-429-rate-limited-sintetico.json"), 60), "wait 60"),
        Case("429 plain text, no header", FinanzasResponse(429, Fixtures.text("error-429-too-many-requests-sintetico.txt")), "wait 60"),
        Case("429 with a shorter wait", FinanzasResponse(429, "", 7), "wait 7"),
        Case("429 whose body says unauthorized", FinanzasResponse(429, """{"ok":false,"error":"unauthorized"}""", 60), "wait 60"),
        // finanzas failing on purpose: a 503 with either code is clearly «later». A 500 is not in KN-37's table by name,
        // so it is «el resto» and lands in NotUnderstood (KN-38 L4), not in Busy.
        Case("503 database_busy", FinanzasResponse(503, Fixtures.text("error-503-database-busy-sintetico.json")), "Busy"),
        Case("503 tokens_busy", FinanzasResponse(503, Fixtures.text("error-503-tokens-busy-sintetico.json")), "Busy"),
        Case("503 plain text", FinanzasResponse(503, "Service Unavailable"), "Busy"),
        Case("500 internal error", FinanzasResponse(500, Fixtures.text("error-500-internal-error-sintetico.json")), "NotUnderstood"),
        Case("500 with an empty body", FinanzasResponse(500, ""), "NotUnderstood"),
        // The app's own sentence for a parameter finanzas refused: never the server's English text, which is not kept.
        Case("400 malformed mes", FinanzasResponse(400, Fixtures.text("error-400-mes-sintetico.json")), "ParameterRefused"),
        // A read path that is not there, or does not take a GET: finanzas answered something this app does not understand.
        Case("404", FinanzasResponse(404, Fixtures.text("error-404-no-encontrado-sintetico.json")), "NotUnderstood"),
        Case("405", FinanzasResponse(405, """{"ok":false,"error":"Method Not Allowed"}"""), "NotUnderstood"),
        // A gateway that never reached finanzas is no answer at all: «sin conexión», and nothing else is.
        Case("502 with a page", FinanzasResponse(502, Fixtures.text("error-502-bad-gateway-sintetico.html")), "Offline"),
        Case("504", FinanzasResponse(504, ""), "Offline"),
        Case("520", FinanzasResponse(520, ""), "Offline"),
        Case("522", FinanzasResponse(522, ""), "Offline"),
        Case("530", FinanzasResponse(530, "origin down"), "Offline"),
        // A success whose body is not this app's envelope: no route reads past the status and the flag.
        Case("200 not JSON", FinanzasResponse(200, "<html>gateway</html>"), "NotUnderstood"),
        Case("200 with ok false", FinanzasResponse(200, """{"ok":false,"error":"unauthorized"}"""), "NotUnderstood"),
        Case("200 with an empty data object", FinanzasResponse(200, """{"ok":true,"data":{}}"""), "NotUnderstood"),
    )

    @Test fun theWholeTableClassifiesTheSameWayOnEachReadRoute() {
        val wrong = mutableListOf<String>()
        for (route in Route.entries) for (case in table) {
            val got = label(answer(route, case.response))
            if (got != case.expected) wrong += "$route ${case.name}: expected ${case.expected}, got $got"
        }
        // All at once: one failing shape cannot hide another, and a route that disagrees cannot hide behind its siblings.
        assertEquals("no case left ambiguous", emptyList<String>(), wrong)
    }

    @Test fun aRefusedParameterIsOurSentenceAndTheServersEnglishIsNeverCarried() {
        // S7: the 400's text is English prose of finanzas and it is NEVER drawn. The outcome carries no payload at all, so no
        // sentence of the server can reach the owner through it, whatever the body holds.
        val english = Fixtures.text("error-400-mes-sintetico.json")
        assertTrue("the fixture really holds the server's text", english.contains("mes must be a calendar month"))
        for (body in listOf(english, """{"ok":false,"error":"$ENGLISH WITH A TOKEN"}""", "", "<html>bad request</html>")) {
            for (route in Route.entries) {
                val result = answer(route, FinanzasResponse(400, body))
                assertEquals(FinanzasReadResult.ParameterRefused, result)
                assertFalse("nothing of the body survives in $result", label(result).contains("mes must be") || label(result).contains("bad request"))
            }
        }
    }

    @Test fun theTwoShapesOfAWaitAreTheSameSentenceForTheOwner() {
        val json = answer(Route.MESES, FinanzasResponse(429, Fixtures.text("error-429-rate-limited-sintetico.json"), 60))
        val plain = answer(Route.MESES, FinanzasResponse(429, Fixtures.text("error-429-too-many-requests-sintetico.txt")))
        assertEquals(FinanzasReadResult.RateLimited(60), json)
        assertEquals("the tunnel's bucket and finanzas' own limit are one wait", json, plain)
    }

    @Test fun onlyAGatewayThatNeverReachedFinanzasIsOffline() {
        // The inverse of the table's last group: every status this app does understand is never «sin conexión», so the owner
        // is never told the network failed when finanzas or its edge really answered.
        val statuses = listOf(200, 302, 400, 401, 403, 404, 405, 429, 500, 501, 503, 301, 307, 204)
        val wrong = statuses.filter { label(answer(Route.CATEGORIAS, FinanzasResponse(it, ""))) == "Offline" }
        assertEquals("only 502, 504 and 520..530 are «sin conexión»", emptyList<Int>(), wrong)
    }

    @Test fun aSuccessOnEachRouteIsStillLoadedSoTheTableNeverHidesTheGoodAnswer() {
        assertEquals("movimientos", "loaded", label(answer(Route.MOVIMIENTOS, FinanzasResponse(200, Fixtures.text("movimientos-mes.json")))))
        assertEquals("meses", "loaded", label(answer(Route.MESES, FinanzasResponse(200, Fixtures.text("meses.json")))))
        assertEquals("categorias", "loaded", label(answer(Route.CATEGORIAS, FinanzasResponse(200, Fixtures.text("categorias.json")))))
        assertEquals("plan", "loaded", label(answer(Route.PLAN, FinanzasResponse(200, Fixtures.text("plan.json")))))
        assertEquals("dashboard", "loaded", label(answer(Route.DASHBOARD, FinanzasResponse(200, Fixtures.text("dashboard.json")))))
    }

    private companion object {
        const val ENGLISH = "mes must be one of the months of the goal"
    }
}
