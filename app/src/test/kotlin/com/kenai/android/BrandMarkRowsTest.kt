package com.kenai.android

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * KN-21 T2 and T5 (S1, S2, S4, S5): the rows of an agent carry the reviewed mark of its product, drawn by the one
 * [com.kenai.android.ui.AgentSeal] from core/BrandMarks.kt — never Koda, never something fetched from the network, and
 * nothing at all for an agent whose mark no one has reviewed. Koda stays where it represents Kenai itself: Inicio's hero,
 * its state strips and the request hero. Compose cannot be rendered in a JVM test, so these read the sources.
 */
class BrandMarkRowsTest {
    private val main = "src/main/kotlin/com/kenai/android/"
    private fun src(name: String) = File(main + name).readText()

    /** Everything that draws Koda: his views, his engine and his sprite sheet. An agent's row may read none of them (S4). */
    private val koda = listOf("KodaView(", "CharacterView(", "CharacterEngine(", "CharacterPainter", "koda_chibi")

    private val home get() = src("ui/HomePanel.kt")
    private val session get() = src("ui/SessionScreen.kt")
    private val sheets get() = src("ui/Sheets.kt")
    private val hero get() = src("ui/RequestHero.kt")
    private val brandMark get() = src("ui/BrandMark.kt")
    private val designIcons get() = src("ui/DesignIcons.kt")

    /** The body of the function whose signature starts [signature], from its opening brace to the one that closes it. */
    private fun body(source: String, signature: String): String {
        val at = source.indexOf(signature)
        assertTrue("$signature is gone", at >= 0)
        var i = source.indexOf('{', at + signature.length)
        assertTrue("$signature has no body", i >= 0)
        val open = i
        var depth = 0
        var inString = false
        while (i < source.length) {
            val ch = source[i]
            when {
                inString -> if (ch == '"' && source[i - 1] != '\\') inString = false
                ch == '"' -> inString = true
                ch == '/' && i + 1 < source.length && source[i + 1] == '/' -> while (i < source.length && source[i] != '\n') i++
                ch == '{' -> depth++
                ch == '}' -> {
                    depth--
                    if (depth == 0) return source.substring(open, i + 1)
                }
            }
            i++
        }
        fail("$signature has no matching brace")
        return ""
    }

    /** S1 and S4: each agent row seats the mark of its product, and no row draws Koda as the agent's avatar any more. */
    @Test fun theAgentRowsSeatTheMarkInsteadOfKoda() {
        for (signature in listOf("private fun SectionRow(", "fun AgentRows(", "fun PendingList(")) {
            val row = body(home, signature)
            assertTrue("$signature seats the mark of its own row", Regex("""AgentSeal\([\w.]+\.pillId""").containsMatchIn(row))
            for (name in koda) assertFalse("$signature still reads $name", row.contains(name))
        }
        val detail = body(session, "fun SessionScreen(")
        assertTrue("the session header seats the mark", detail.contains("AgentSeal(pillId"))
        for (name in koda) assertFalse("the session screen still reads $name", detail.contains(name))

        val sheet = body(sheets, "fun ApprovalSheet(")
        assertTrue("the approval sheet seats the mark of who asks", sheet.contains("AgentSeal(r.pillId"))
        for (name in koda) assertFalse("the approval sheet still reads $name", sheet.contains(name))
    }

    /** S5: an agent with no reviewed mark draws nothing in the seat — no tile, no initials, no Koda standing in for it. */
    @Test fun anAgentWithoutAReviewedMarkDrawsNothingAtAll() {
        val seat = body(brandMark, "fun AgentSeal(")
        assertTrue("the seat asks the rule of core/BrandMarks.kt", seat.contains("BrandMarks.markOf(pillId)"))
        assertTrue("and draws nothing when there is no mark", seat.contains("?: return"))
        assertFalse("no initials", seat.contains("initials"))
        assertFalse("no placeholder", seat.contains("placeholder"))
        assertFalse("no letter is drawn in the seat", seat.contains("Text("))
        assertFalse("still no Koda standing in for the agent", koda.any { seat.contains(it) })
    }

    /** S1: the mark rides the app's own drawing machinery, from the path data inside the app, in the brand's colour. */
    @Test fun theSeatDrawsTheBundledPathThroughTheDesignIcons() {
        val seat = body(brandMark, "fun AgentSeal(")
        assertTrue("one filled path per brand", seat.contains("PathParser()"))
        assertTrue("painted by the shared drawing machinery", seat.contains("drawBrandMark("))
        assertFalse("no icon library", seat.contains("painterResource(") || seat.contains("ImageVector"))
        assertTrue("the tile and the mark are sizes of core/Tokens.kt", seat.contains("SealSize."))
        assertFalse("no loose size literal", Regex("""\.size\(\d+\.dp\)""").containsMatchIn(seat))
        val draw = body(designIcons, "internal fun DrawScope.drawBrandMark(")
        assertTrue("scaled from the shared grid", draw.contains("BrandMarks.GRID"))
        assertTrue("filled, never stroked: the glyphs are solid", draw.contains("drawPath(") && !draw.contains("Stroke("))
    }

    /** The mark is decorative beside the agent's own name, so it is never announced a second time. */
    @Test fun theMarkIsNotAnnouncedTwice() {
        val seat = body(brandMark, "fun AgentSeal(")
        assertFalse("no content description", seat.contains("contentDescription"))
        assertFalse("no string of its own", seat.contains("stringResource("))
    }

    /** S2: no screen downloads an icon. The glyphs live in core/BrandMarks.kt and nothing here names a network or a CDN. */
    @Test fun noRowFetchesAMarkFromTheNetwork() {
        for (file in listOf(brandMark, designIcons, home, session, sheets, hero)) {
            for (bad in listOf("http://", "https://", "jsdelivr", "simpleicons", "coil", "okhttp")) {
                assertFalse("a row would reach $bad", file.contains(bad, ignoreCase = true))
            }
        }
    }

    /** T5 (S4): Koda keeps his own places — Inicio's hero, its state strip — and the request hero the story pins. */
    @Test fun kodaStaysInTheInicioHeroTheStripsAndTheRequestHero() {
        assertTrue("Inicio's hero", body(home, "fun HeroCard(").contains("CharacterView("))
        assertTrue("Inicio's calm hero", body(home, "fun CalmHero(").contains("CharacterView("))
        assertTrue("the state strip", src("ui/StatusStrip.kt").contains("KodaView("))
        val request = body(hero, "fun RequestHero(")
        assertTrue("the request hero keeps Koda", request.contains("KodaView(BotState.APPROVAL"))
        assertTrue("and adds the mark beside the name", request.contains("AgentSeal("))
        assertTrue("in the colour the hero already reads", request.contains("AgentSeal(r.pillId, tint = agentLight"))
    }
}
