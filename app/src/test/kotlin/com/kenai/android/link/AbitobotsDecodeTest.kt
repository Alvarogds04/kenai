package com.kenai.android.link

import java.io.File
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-43 T2 (S1, S6): the `abitobots`, `hoy` and `hoyDecided` frames of Jesscore's draft `PROTOCOL-abitobots` (§3, §7, §10, §13
 * @ `376c610`, draft v0.1b), read from `app/src/test/resources/abitobots/` — one file per example, copied byte for byte from
 * `engine/docs/abitobots-draft-fixtures.json`, the same name as the entry there. The hashes are of the draft's own bytes: a
 * reformat, a smaller variant or one file too many fails in this test before any of the others says anything.
 */
class AbitobotsDecodeTest {
    private val SHA = mapOf(
        "abitobotsMissingRequired.json" to "2d133a42c593e62806113a19f8c7cf3d88b01689df792e9496b83ba47a4067e6",
        "abitobotsUnknownVocabulary.json" to "0849fa0e7615b9a11d5642a1de4cb2f36c31693bd7aac537bed43bcd4e238a40",
        "hoyUnknownKind.json" to "640f58fcc8c6dfbeb8986351e46c594bfcd3263522a62f40fd7dcf1cf7e4bba9",
        "linkAbitobots.json" to "5b5738abf2244c497cdb3f97d4cffe36192f515f230b1a2260d86257e7673ce2",
        "linkAbitobotsTruncated.json" to "e248b2d7ac51f4baf62b19fe8724de80f014c2842476c1fe5f609c980da4a43b",
        "linkChatNewBot.json" to "04d8c525dddbfc3a293ced68e5ccd61d583c3a33f6a8f13ea0b6fc8c861aeb88",
        "linkDesktopOnly.json" to "ec94e29be721a93383ec7b111c75964c5bf2a5718c639a5708f5532e790f2260",
        "linkHoy.json" to "d6d9a6561e9ccb0d27bf40d4195fac63ab4883d5517ef3304e4b53c6d545a8dd",
        "linkHoyDecided.json" to "ad5a5def4cfa56f16cdb66e4fc02912c137c53c374354b6af2b64a77fa849015",
        "linkWelcome.json" to "c25a395f0d87cd08f3424b79b77bb1dee050825830df98f98e719c173aa5eae3",
        "unknownFrameType.json" to "f98b716efd9280b74f82a86dfaca18db947ef78cd2f49a0a4995e092a2ee70e4",
    )

    private fun fixture(name: String): String = requireNotNull(javaClass.classLoader?.getResourceAsStream("abitobots/$name")) {
        "no fixture at app/src/test/resources/abitobots/$name"
    }.use { it.readBytes().toString(Charsets.UTF_8) }

    private fun msg(name: String): ServerMsg = requireNotNull(Wire.decodeServer(fixture(name))) { "$name does not decode" }

    private fun hoy(vararg rows: String) =
        Wire.decodeServer("""{"type":"hoy","items":[${rows.joinToString(",")}],"truncated":false}""") as ServerMsg.Hoy

    @Test fun theFixturesAreTheOnesTheDocumentNamesCopiedByteForByte() {
        assertEquals("the folder is the named fixtures and nothing else", SHA.keys.sorted(), File("src/test/resources/abitobots").list()!!.sorted())
        for ((name, hash) in SHA) {
            val bytes = File("src/test/resources/abitobots/$name").readBytes()
            assertEquals(name, hash, MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) })
        }
    }

    @Test fun linkWelcomeIsReadAsTodayAndTheFamilyIsAmongItsCaps() {
        assertEquals(ServerMsg.Welcome(1, "Alvaro PC", "linux", setOf("chat", "abitobots")), msg("linkWelcome.json"))
    }

    @Test fun linkAbitobotsDrawsBothRows() {
        val m = msg("linkAbitobots.json") as ServerMsg.Abitobots
        assertEquals("k-9f1", m.id)
        assertEquals(false, m.truncated)
        assertEquals(listOf("finanzas", "agent:koda"), m.bots.map { it.id })
        with(m.bots[0]) {
            assertEquals("abitobot", kind)
            assertEquals("Finanzas", name)
            assertEquals("Sigue tus posiciones y te cuenta qué cambió", role)
            assertEquals("active", status)
            assertEquals("waiting", ring)
            assertTrue(official)
            assertEquals("F", avatar)
            assertEquals("amber", colour)
            assertEquals(AbitobotModel("local-abito", "qwen4:8b", true), model)
            assertEquals(listOf("read", "network"), permissions)
            assertEquals(listOf("api.nan.builders"), networkHosts)
            assertEquals(false, networkPost)
            assertEquals(1, skillsCount)
            assertEquals(2, routinesCount)
            assertEquals(1796641200000L, nextRunAtMs)
            assertEquals(1796465524000L, createdAtMs)
            assertEquals(1796554807000L, lastRunAtMs)
            assertEquals("done", lastRunOutcome)
        }
        with(m.bots[1]) {
            assertEquals("agent", kind)
            assertEquals("Koda", name)
            assertEquals("idle", ring)
            assertEquals(AbitobotModel("anthropic", "claude-sonnet-4-5", false), model)
            assertNull("an agent row carries no status", status)
            assertEquals(emptyList<String>(), permissions)
            assertNull(createdAtMs)
        }
    }

    @Test fun linkAbitobotsTruncatedKeepsTheFlagTheEngineSet() {
        val m = msg("linkAbitobotsTruncated.json") as ServerMsg.Abitobots
        assertEquals("k-9f6", m.id)
        assertEquals(true, m.truncated)
        assertEquals(listOf("noticias"), m.bots.map { it.id })
    }

    @Test fun linkHoyIsTheOneRowThePhoneMayApprove() {
        val m = msg("linkHoy.json") as ServerMsg.Hoy
        assertEquals("k-9f2", m.id)
        assertEquals(false, m.truncated)
        with(m.items.single()) {
            assertEquals("e4b7a2c9-1d3f-4a6b-8c2d-5f9e1a7b3c60", id)
            assertEquals("finanzas", botId)
            assertEquals("tool_call", kind)
            assertEquals("pending", status)
            assertEquals("net_fetch", tool)
            assertEquals("network", permission)
            assertEquals("api.coingecko.com", host)
            assertEquals("tool_blocked", code)
            assertEquals("skill:cotizaciones", via)
            assertEquals("https://api.coingecko.com/v3/quotes", detail)
            assertEquals(1796555102000L, createdAtMs)
            assertTrue("the daemon's Spanish arrives as the engine redacted it", text!!.startsWith("«Finanzas» pidió «net_fetch»"))
        }
    }

    @Test fun theHostIsTheGrantsOwnFieldAndNeverTheDetailOrTheText() {
        val noHost = """{"id":"e1","minikoda":"finanzas","kind":"tool_call","status":"pending","tool":"net_fetch","grant":{"permission":"network"},"detail":"https://api.coingecko.com/v3/quotes","text":"api.coingecko.com"}"""
        assertNull("a grant host is never parsed out of detail or text (P3 §7)", hoy(noHost).items.single().host)
        val withHost = """{"id":"e1","minikoda":"finanzas","kind":"tool_call","grant":{"permission":"network","host":"api.coingecko.com"},"detail":"otra cosa"}"""
        assertEquals("api.coingecko.com", hoy(withHost).items.single().host)
    }

    @Test fun aToolCallWithoutItsGrantIsDroppedAndTheFrameKept() {
        val rows = hoy(
            """{"id":"e1","kind":"tool_call","status":"pending","tool":"bash"}""",
            """{"id":"e2","kind":"tool_call","status":"pending","tool":"bash","grant":{}}""",
            """{"id":"e3","kind":"tool_call","status":"pending","tool":"bash","grant":{"permission":"execute"}}""",
            """{"id":"e4","kind":"tool_call","status":"pending","tool":"bash","grant":"execute"}""",
        )
        assertEquals("only the row whose grant names a permission is drawable (P3, §2 rule 6)", listOf("e3"), rows.items.map { it.id })
        assertEquals("execute is decoded like any other: refusing it is T3's policy, not this decoder's", "execute", rows.items.single().permission)
    }

    @Test fun abitobotsUnknownVocabularyKeepsTheRowAndIgnoresWhatItDoesNotKnow() {
        val row = (msg("abitobotsUnknownVocabulary.json") as ServerMsg.Abitobots).bots.single()
        assertEquals("paused", row.status)
        assertEquals("sleeping", row.ring)
        assertEquals("one more line in the list", listOf("read", "telepathy"), row.permissions)
        assertEquals(AbitobotModel("local-abito", "qwen4:8b", true), row.model)
        assertNull(row.createdAtMs)
        assertNull(row.skillsCount)
    }

    @Test fun abitobotsMissingRequiredDropsTheRowNotTheFrame() {
        val m = msg("abitobotsMissingRequired.json") as ServerMsg.Abitobots
        assertEquals("the row with no id goes, its neighbour stays", listOf("finanzas"), m.bots.map { it.id })
        assertEquals("F", m.bots.single().avatar)
        assertEquals(false, m.truncated)
    }

    @Test fun aBotRowWhoseKindThisBuildDoesNotDrawIsSkippedAndTheFrameKept() {
        val m = Wire.decodeServer(
            """{"type":"abitobots","abitobots":[{"id":"g1","kind":"group","name":"Mañana"},{"id":"finanzas","kind":"abitobot","name":"Finanzas"}]}""",
        ) as ServerMsg.Abitobots
        assertEquals(listOf("finanzas"), m.bots.map { it.id })
    }

    @Test fun theAvatarIsInitialsOrOneEmojiAndNeverAUrlAPathOrImageData() {
        val rows = listOf("https://x/y.png", "/sdcard/F.png", "data:image/png;base64,AA", "F", "🚀")
            .mapIndexed { i, avatar -> """{"id":"b$i","kind":"abitobot","name":"B$i","avatar":"$avatar"}""" }
        val m = Wire.decodeServer("""{"type":"abitobots","abitobots":[${rows.joinToString(",")}]}""") as ServerMsg.Abitobots
        assertEquals("an avatar that is not initials or an emoji is dropped, never the row", listOf(null, null, null, "F", "🚀"), m.bots.map { it.avatar })
    }

    @Test fun hoyUnknownKindSkipsTheRowAndKeepsTheFrame() {
        val m = msg("hoyUnknownKind.json") as ServerMsg.Hoy
        assertEquals(emptyList<String>(), m.items.map { it.id })
        assertNull("no id was given, so none is echoed", m.id)
        assertEquals(false, m.truncated)
    }

    @Test fun linkHoyDecidedIsTheOneAnswerToADecision() {
        val m = msg("linkHoyDecided.json") as ServerMsg.HoyDecided
        assertEquals("k-9f5", m.id)
        assertEquals("e4b7a2c9-1d3f-4a6b-8c2d-5f9e1a7b3c60", m.item)
        assertEquals("approved", m.status)
    }

    @Test fun aDecidedStatusIsAnOpenVocabularyAndWithoutItsItemThereIsNoFrame() {
        assertEquals("snoozed", (Wire.decodeServer("""{"type":"hoyDecided","item":"e1","status":"snoozed"}""") as ServerMsg.HoyDecided).status)
        assertNull(Wire.decodeServer("""{"type":"hoyDecided","status":"approved"}"""))
        assertNull(Wire.decodeServer("""{"type":"hoyDecided","item":"e1"}"""))
    }

    @Test fun linkDesktopOnlyIsAnOrdinaryErrorCode() {
        assertEquals(ServerMsg.Error("desktop_only", "Approve this one on the computer.", null), msg("linkDesktopOnly.json"))
    }

    @Test fun notPendingIsAnOrdinaryErrorCodeTooWithNoSpecialPath() {
        assertEquals(ServerMsg.Error("not_pending", "Already decided.", null), Wire.decodeServer("""{"type":"error","id":"k-7","code":"not_pending","message":"Already decided."}"""))
    }

    @Test fun unknownFrameTypeIsIgnoredWhole() {
        assertNull("one line the client drops: no dialog and no reconnect (§2 rule 3)", Wire.decodeServer(fixture("unknownFrameType.json")))
    }

    /** `chatNew` travels phone → engine: its `id` is a request echo and `bot` additive (P2), so no server frame answers it. */
    @Test fun linkChatNewBotIsThePhonesOwnRequestAndNotAServerFrame() {
        val frame = org.json.JSONObject(fixture("linkChatNewBot.json"))
        assertEquals("r9", frame.getString("id"))
        assertEquals("finanzas", frame.getString("bot"))
        assertNull(Wire.decodeServer(fixture("linkChatNewBot.json")))
        assertEquals("layer 1 encodes no `bot` and no `id` on chatNew", """{"type":"chatNew","title":"Finanzas"}""", Wire.encode(ClientMsg.ChatNew("Finanzas")))
    }

    @Test fun theLinksOwnBoundsAreKeptWhenAnEngineSendsMore() {
        val long = "x".repeat(1000)
        val row = hoy("""{"id":"e1","kind":"tool_call","grant":{"permission":"read"},"detail":"$long","text":"$long","via":"$long"}""").items.single()
        assertEquals(400, row.detail!!.length)
        assertEquals(400, row.text!!.length)
        assertEquals(120, row.via!!.length)
    }
}
