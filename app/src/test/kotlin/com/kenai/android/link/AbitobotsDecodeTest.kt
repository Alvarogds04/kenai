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
        assertEquals("the frame hid nothing", 0, m.skippedRows)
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
        assertEquals("and the row it could not draw is counted, not lost", 1, m.skippedRows)
    }

    // ── T3e F2: the rows this build could not draw are counted, so an empty list is not «nothing pending» ──

    @Test fun theHoyFrameCountsEveryRowItCouldNotDraw() {
        val m = Wire.decodeServer(
            """{"type":"hoy","items":[""" +
                """{"id":"e1","kind":"tool_call","status":"pending","grant":{"permission":"read"}},""" +
                """{"id":"","kind":"tool_call","status":"pending","grant":{"permission":"read"}},""" +
                """{"id":"e3","kind":"tool_call","status":"pending"},""" +
                """{"id":"e4","kind":"tool_call","status":"pending","grant":{"permission":true}},""" +
                """{"id":"e5","kind":"weather","status":"pending"},""" +
                """5,""" +
                """{"id":"e7","kind":"tool_call","status":"pending","grant":{"permission":"network","host":"api.coingecko.com"}}""" +
                """],"truncated":false}""",
        ) as ServerMsg.Hoy
        assertEquals(listOf("e1", "e7"), m.items.map { it.id })
        assertEquals("every row of the frame is drawn or counted, none is lost", 7, m.items.size + m.skippedRows)
        assertEquals("a bad id, no grant, a non-string permission, an unknown kind and a non-object element", 5, m.skippedRows)
    }

    @Test fun aTruncatedHoyFrameKeepsItsFlagAndItsCount() {
        val m = Wire.decodeServer("""{"type":"hoy","id":"k-1","items":[{"id":"e1","kind":"weather"}],"truncated":true}""") as ServerMsg.Hoy
        assertEquals(true, m.truncated)
        assertEquals(1, m.skippedRows)
        assertEquals(emptyList<String>(), m.items.map { it.id })
    }

    // ── T3f (R1-001/R3-001): a frame this build cannot interpret is NO frame, never an empty list ──

    @Test fun aHoyFrameWithoutItsItemsArrayIsNoFrameAtAll() {
        for (frame in listOf(
            """{"type":"hoy"}""",
            """{"type":"hoy","items":null}""",
            """{"type":"hoy","items":"x"}""",
            """{"type":"hoy","items":{}}""",
            """{"type":"hoy","items":5}""",
        )) {
            assertNull("$frame is a frame this build cannot read, not an empty inbox", Wire.decodeServer(frame))
        }
    }

    @Test fun aHoyFrameWithAGenuinelyEmptyListStillRedrawsItEmpty() {
        val m = Wire.decodeServer("""{"type":"hoy","id":"k-1","items":[],"truncated":false}""") as ServerMsg.Hoy
        assertEquals("k-1", m.id)
        assertEquals(emptyList<String>(), m.items.map { it.id })
        assertEquals("nothing was hidden: the engine said there is nothing", 0, m.skippedRows)
        assertEquals(false, m.truncated)
    }

    @Test fun anAbitobotsFrameWithoutItsListIsNoFrameAtAll() {
        for (frame in listOf(
            """{"type":"abitobots"}""",
            """{"type":"abitobots","abitobots":null}""",
            """{"type":"abitobots","abitobots":{}}""",
            """{"type":"abitobots","abitobots":"x"}""",
        )) {
            assertNull("$frame is a frame this build cannot read, not a bot list with no bots", Wire.decodeServer(frame))
        }
        val empty = Wire.decodeServer("""{"type":"abitobots","abitobots":[],"truncated":true}""") as ServerMsg.Abitobots
        assertEquals(emptyList<String>(), empty.bots.map { it.id })
        assertEquals("the engine's own flag still says rows were left out", true, empty.truncated)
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

    // ── T2b (R1-001 / R3-001): an id is read as it arrived, then kept verbatim or rejected — never normalised ──

    @Test fun anIdThatNoEngineMaySendIsRejectedAndNeverCut() {
        val id65 = "x".repeat(65)
        val id64 = "y".repeat(64)
        assertEquals("65 characters is no id: the row goes rather than being cut", emptyList<String>(), hoy("""{"id":"$id65","kind":"tool_call","grant":{"permission":"read"}}""").items.map { it.id })
        assertEquals("and 64 is kept whole", id64, hoy("""{"id":"$id64","kind":"tool_call","grant":{"permission":"read"}}""").items.single().id)
        assertNull("a 65-character echo is no echo", (Wire.decodeServer("""{"type":"hoy","id":"$id65","items":[]}""") as ServerMsg.Hoy).id)
        assertNull("a numeric echo is no echo", (Wire.decodeServer("""{"type":"hoy","id":7,"items":[]}""") as ServerMsg.Hoy).id)
    }

    @Test fun anIdIsKeptVerbatimAndNeverTrimmed() {
        val padded = hoy("""{"id":"e1 ","kind":"tool_call","grant":{"permission":"read"}}""").items.single().id
        assertEquals("a trailing space is part of the id: kept verbatim", "e1 ", padded)
        assertTrue("two ids that differ are never silently equal", padded != "e1")
        assertEquals("e1", hoy("""{"id":"e1","kind":"tool_call","grant":{"permission":"read"}}""").items.single().id)
        assertEquals("and the frame's echo is not trimmed either", "k-9f2 ", (Wire.decodeServer("""{"type":"hoy","id":"k-9f2 ","items":[]}""") as ServerMsg.Hoy).id)
    }

    @Test fun anEmptyANumericOrAControlCharacterIdIsRejected() {
        val rejected = hoy(
            """{"id":7,"kind":"tool_call","grant":{"permission":"read"}}""",
            """{"id":"","kind":"tool_call","grant":{"permission":"read"}}""",
            """{"id":"e\u0001","kind":"tool_call","grant":{"permission":"read"}}""",
        )
        assertEquals("the three rows go, the frame stays", emptyList<String>(), rejected.items.map { it.id })
    }

    @Test fun theLinksOwnBoundsAreKeptWhenAnEngineSendsMore() {
        val long = "x".repeat(1000)
        val row = hoy("""{"id":"e1","kind":"tool_call","grant":{"permission":"read"},"detail":"$long","text":"$long","via":"$long"}""").items.single()
        assertEquals(400, row.detail!!.length)
        assertEquals(400, row.text!!.length)
        assertEquals(120, row.via!!.length)
    }

    // ── T2b (R1-002): a string field is a JSON string; on the phone `optString` would turn a JSON null into "null" ──

    @Test fun aJsonNullLeavesAnOptionalFieldNullAndNeverTheWordNull() {
        val row = (Wire.decodeServer(
            """{"type":"abitobots","abitobots":[{"id":"finanzas","kind":"abitobot","name":"Finanzas","role":null,"ring":null,"colour":null,"avatar":null,"permissions":["read",null,5,"network"],"model":{"provider":null,"id":"qwen4:8b","local":true}}]}""",
        ) as ServerMsg.Abitobots).bots.single()
        assertNull(row.role)
        assertNull(row.ring)
        assertNull(row.colour)
        assertNull(row.avatar)
        assertEquals("a JSON null and a number in the list are absent, not the text of them", listOf("read", "network"), row.permissions)
        assertEquals("", row.model!!.provider)
        val item = hoy("""{"id":"e1","kind":"tool_call","grant":{"permission":"read"},"detail":null,"via":null,"code":null}""").items.single()
        assertNull(item.detail)
        assertNull(item.via)
        assertNull(item.code)
    }

    @Test fun aNonStringWhereAStringIsRequiredDropsTheRow() {
        val bots = (Wire.decodeServer(
            """{"type":"abitobots","abitobots":[{"id":"a","kind":"abitobot","name":5},{"id":"b","kind":true,"name":"B"},{"id":"c","kind":"abitobot","name":"C"}]}""",
        ) as ServerMsg.Abitobots).bots
        assertEquals("a name or a kind that is not a string is no name and no kind", listOf("c"), bots.map { it.id })
        assertEquals("a grant permission that is not a string is no grant (R1-002)", emptyList<String>(), hoy("""{"id":"e1","kind":"tool_call","grant":{"permission":true}}""").items.map { it.id })
        assertNull("and a host that is not a string is no host", hoy("""{"id":"e1","kind":"tool_call","grant":{"permission":"network","host":5}}""").items.single().host)
    }

    @Test fun aDecidedAnswerNeedsTwoJsonStrings() {
        assertNull("an item that is not a string is no item", Wire.decodeServer("""{"type":"hoyDecided","item":5,"status":"approved"}"""))
        assertNull("and a status that is not one is no status", Wire.decodeServer("""{"type":"hoyDecided","item":"e1","status":null}"""))
        assertEquals("a good one still reads, echo included", "approved", (Wire.decodeServer("""{"type":"hoyDecided","id":"k-9f5 ","item":"e1","status":"approved"}""") as ServerMsg.HoyDecided).status)
    }
}
