package com.kenai.android.link

import com.kenai.android.character.BotState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * KN-43 T2, S6 and the discharged risk item 3: the capability the family hangs off is present and is NOT asked for in the Hello
 * (layer 1 adds it to `Protocol.CAPABILITIES` when an engine serves the family), and every frame this build already decoded
 * decodes exactly as before — same golden values, same drop above `Protocol.MAX_LINE_BYTES`.
 */
class ProtocolAbitobotsTest {
    private val fp = "0b2944f472c9dda6c1d369e7c161730641be8e67174c8eb67c887a2fe0ccd30d"

    @Test fun theCapabilityExistsAndTheHelloDoesNotAskForIt() {
        assertEquals("abitobots", Protocol.CAP_ABITOBOTS)
        assertFalse("layer 1 does not ask: no engine serves the family yet (C6, §13)", Protocol.CAP_ABITOBOTS in Protocol.CAPABILITIES)
        assertFalse(Wire.encode(ClientMsg.Hello(Protocol.VERSION, "tok", "Pixel", Protocol.CAPABILITIES)).contains("abitobots"))
    }

    // ── Differential: real-shaped lines of the frames this build already knew, pinned to what they decoded to before T2 ──

    @Test fun welcomeDecodesAsBefore() {
        assertEquals(
            ServerMsg.Welcome(1, "Alvaro PC", "linux", setOf("chat", "details")),
            Wire.decodeServer("""{"type":"welcome","v":1,"desktop":"Alvaro PC","os":"linux","caps":["chat","details"]}"""),
        )
        assertEquals(ServerMsg.Welcome(1, "", "", emptySet()), Wire.decodeServer("""{"type":"welcome","v":1}"""))
    }

    @Test fun sessionsAndApprovalDecodeAsBefore() {
        val sessions = Wire.decodeServer(
            """{"type":"sessions","sessions":[{"pillId":"agent_codex","agent":"Codex","state":"working","statusText":"Editing",""" +
                """"stepIndex":2,"stepCount":5,"updatedAt":1700,"steps":["a"],"finalLine":"","project":"/home/x/folder","color":"#22AA55"}]}""",
        ) as ServerMsg.Sessions
        assertEquals(
            SessionInfo("agent_codex", "Codex", BotState.WORKING, "Editing", 2, 5, 1700, listOf("a"), null, "folder", "#22AA55"),
            sessions.sessions.single(),
        )
        val approval = Wire.decodeServer("""{"type":"approval","pillId":"p","fingerprint":"$fp","tool":"Bash","command":"ls","createdAt":5}""")
        assertEquals(ServerMsg.Approval(ApprovalRequest("p", fp, "Bash", "ls", 5)), approval)
        assertEquals(ServerMsg.ApprovalResolved(fp), Wire.decodeServer("""{"type":"approvalResolved","fingerprint":"$fp"}"""))
    }

    @Test fun chatConversationsDecodeAsBefore() {
        assertEquals(
            ServerMsg.ChatConversations(listOf(ChatConversation("c3", "Finanzas", 1765000000000, true), ChatConversation("c0", "Chat"))),
            Wire.decodeServer("""{"type":"chatConversations","open":"c3","items":[{"id":"c3","title":"Finanzas","updatedAt":1765000000000},{"id":"c0","title":"Chat"}]}"""),
        )
        assertEquals(ServerMsg.ChatDelta("m1", "hola"), Wire.decodeServer("""{"type":"chatDelta","id":"m1","text":"hola"}"""))
    }

    @Test fun errorDecodesAsBefore() {
        assertEquals(ServerMsg.Error("auth", "bad token", null), Wire.decodeServer("""{"type":"error","code":"auth","message":"bad token"}"""))
        assertEquals(ServerMsg.Error("failed", "", fp), Wire.decodeServer("""{"type":"error","code":"failed","fingerprint":"$fp"}"""))
        assertEquals(ServerMsg.Error("failed", "", null), Wire.decodeServer("""{"type":"error","code":"failed","fingerprint":"nothex"}"""))
    }

    @Test fun aLineAboveTheLimitIsStillDroppedWhole() {
        assertEquals(64 * 1024, Protocol.MAX_LINE_BYTES)
        val head = """{"type":"chatDelta","id":"m1","text":""""
        val tail = """"}"""
        val line = head + "x".repeat(Protocol.MAX_LINE_BYTES - head.length - tail.length) + tail
        assertEquals(Protocol.MAX_LINE_BYTES, line.length)
        assertEquals(Protocol.MAX_LINE_BYTES - head.length - tail.length, (Wire.decodeServer(line) as ServerMsg.ChatDelta).text.length)
        assertNull(Wire.decodeServer(line + "x"))
    }
}
