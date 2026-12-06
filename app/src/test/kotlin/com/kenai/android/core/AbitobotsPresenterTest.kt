package com.kenai.android.core

import com.kenai.android.link.Abitobot
import com.kenai.android.link.HoyItem
import com.kenai.android.link.ServerMsg
import com.kenai.android.link.Wire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * KN-43 T3 (S1): the bot list as display data and the «Hoy» shelf's one rule, both pure. The rows come from the fixtures in
 * `app/src/test/resources/abitobots/` (`PROTOCOL-abitobots` §2, §3, §13 @ `376c610`), read and never copied here.
 */
class AbitobotsPresenterTest {
    private fun fixture(name: String): String = requireNotNull(javaClass.classLoader?.getResourceAsStream("abitobots/$name")) {
        "no fixture at app/src/test/resources/abitobots/$name"
    }.use { it.readBytes().toString(Charsets.UTF_8) }

    private fun decoded(name: String): ServerMsg = requireNotNull(Wire.decodeServer(fixture(name))) { "$name does not decode" }

    private fun bots(name: String): List<BotRow> = AbitobotsPresenter.bots(decoded(name) as ServerMsg.Abitobots)

    @Test fun theBotListDrawsEveryRowTheDecoderKept() {
        val rows = bots("linkAbitobots.json")
        assertEquals(listOf("finanzas", "agent:koda"), rows.map { it.id })
        with(rows[0]) {
            assertEquals("Finanzas", name)
            assertEquals("Sigue tus posiciones y te cuenta qué cambió", role)
            assertEquals(RingMark.Known(KnownRing.WAITING), ring)
            assertEquals(BotModelLine("local-abito", "qwen4:8b", true), model)
            assertEquals(listOf("read", "network"), permissions)
            assertEquals(1, skillsCount)
            assertEquals("F", avatar)
        }
        with(rows[1]) {
            assertEquals("Koda", name)
            assertNull(role)
            assertEquals(RingMark.Known(KnownRing.IDLE), ring)
            assertEquals(BotModelLine("anthropic", "claude-sonnet-4-5", false), model)
            assertEquals(emptyList<String>(), permissions)
            assertNull("no skills field, so no count is drawn", skillsCount)
            assertEquals("K", avatar)
        }
    }

    @Test fun anUnknownVocabularyValueIsDrawnAsTheWordThatArrived() {
        val row = bots("abitobotsUnknownVocabulary.json").single()
        assertEquals("sleeping", (row.ring as RingMark.Unknown).word)
        assertEquals("an unknown permission is one more line, never dropped", listOf("read", "telepathy"), row.permissions)
        assertNull("an unknown status is display data this model does not draw", row.skillsCount)
    }

    @Test fun aRowWithoutAnAvatarGetsDeterministicInitialsFromItsName() {
        assertEquals("Finanzas", "F", AbitobotsPresenter.initials("Finanzas"))
        assertEquals("a one-letter name is that letter", "K", AbitobotsPresenter.initials("K"))
        assertEquals("two words give two initials", "KB", AbitobotsPresenter.initials("Kenai Bot"))
        assertEquals("an emoji name is ONE emoji, whole", "🚀", AbitobotsPresenter.initials("🚀"))
        assertEquals("and an emoji is never cut in half", "🚀", AbitobotsPresenter.initials("🚀 Nave"))
        assertEquals("lower case is raised for a letter, as an avatar reads", "F", AbitobotsPresenter.initials("finanzas"))
        assertEquals("the same name always gives the same avatar", AbitobotsPresenter.initials("  Kenai   Bot "), AbitobotsPresenter.initials("Kenai Bot"))
    }

    @Test fun aRowsOwnAvatarWinsAndOneTheDecoderDroppedIsNeverDrawn() {
        val f = Abitobot(id = "finanzas", kind = "abitobot", name = "Finanzas", avatar = "🚀")
        assertEquals("the engine's own avatar is drawn as it arrived", "🚀", AbitobotsPresenter.row(f).avatar)
        val dropped = Abitobot(id = "koda", kind = "agent", name = "Koda", avatar = null)
        assertEquals("a URL, a path or image data never reaches the screen", "K", AbitobotsPresenter.row(dropped).avatar)
    }

    @Test fun aListCutForTheBudgetStillDrawsTheRowsItHas() {
        val rows = bots("linkAbitobotsTruncated.json")
        assertEquals(listOf("noticias"), rows.map { it.id })
        assertEquals(RingMark.None, rows.single().ring)
        assertEquals("N", rows.single().avatar)
    }

    @Test fun anEmptyHoyFrameEmptiesTheShelf() {
        val frame = decoded("linkHoy.json") as ServerMsg.Hoy
        val shown = AbitobotsPresenter.shelf(frame)
        assertEquals(frame.items, shown.rows)
        assertEquals("a frame this build could draw whole hides nothing", false, shown.hasUndrawable)
        assertEquals(
            "§13: the hoy frame that follows a decision REDRAWS the list, so a decided row never stays approvable",
            AbitobotsPresenter.Shelf.EMPTY,
            AbitobotsPresenter.shelf(ServerMsg.Hoy(null, emptyList())),
        )
    }

    @Test fun aFrameWhoseRowsWereAllSkippedSaysSoInsteadOfNothingPending() {
        val skipped = decoded("hoyUnknownKind.json") as ServerMsg.Hoy
        assertEquals("empty rows, but the screen must not say «no tenés nada pendiente»", AbitobotsPresenter.Shelf(emptyList(), true), AbitobotsPresenter.shelf(skipped))
        assertEquals(
            "and an engine-sent empty frame says exactly that: nothing pending",
            AbitobotsPresenter.Shelf(emptyList(), false),
            AbitobotsPresenter.shelf(ServerMsg.Hoy(null, emptyList())),
        )
    }
}
