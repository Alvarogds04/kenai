package com.kenai.android

import com.kenai.android.core.ChatConversationOption
import com.kenai.android.core.ChatDrawer
import com.kenai.android.core.ChatTitles
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-20 S3 (artboard 10): renaming is the phone's own. The link has `chatDelete` (`link/Protocol.kt`) and **no rename
 * frame**, so a new title never leaves the phone and the engine keeps the one it gave the conversation; this store is what
 * the drawer paints instead. Everything the drawer and its field need is decided here — **which computer a title belongs
 * to**, one line, trimmed, capped, an empty title handing the conversation back the engine's own, and the bound on how many
 * a computer may carry — so the screen has no rule of its own to drift from and none of it needs Android or the wire.
 */
class ChatTitlesTest {
    private val zone = ZoneId.of("Europe/Madrid")

    /** Two pairings' pinned certificates, as `AppModel` passes them: the identity a title belongs to. */
    private val computerA = "a".repeat(64)
    private val computerB = "b".repeat(64)

    private fun conv(id: String, title: String = id, updatedAtMs: Long = 1) = ChatConversationOption(id, title, updatedAtMs)

    /** A rename with no drafted title on screen to compare against: it always stores what it is given (see [ChatTitles.renamed]). */
    private fun ChatTitles.named(pairing: String?, id: String, raw: String) = renamed(pairing, id, raw, shown = "")

    // ── a title belongs to one computer (B1) ────────────────────────────────

    @Test fun aNameBelongsToOneComputerAndIsNeverShownOnAnother() {
        // The engine's ids restart with every computer (its own store begins again at c0), so a title keyed by id alone would
        // be drawn on the other computer's c0.
        val titles = ChatTitles.NONE.named(computerA, "c0", "Mi entrega")
        assertEquals("Mi entrega", titles.of(computerA, "c0", "La entrega del motor"))
        assertEquals("the engine's on the other computer", "otra", titles.of(computerB, "c0", "otra"))
        assertEquals(
            "and the drawer paints it that way",
            listOf("otra"),
            titles.applied(computerB, listOf(conv("c0", "otra"))).map { it.title },
        )
    }

    @Test fun switchingBackToAComputerShowsItsNamesAgain() {
        // A's name, then B's name for its own c0, then back to A: each computer keeps its own and neither loses anything.
        val titles = ChatTitles.NONE.named(computerA, "c0", "De A").named(computerB, "c0", "De B")
        assertEquals("De A", titles.of(computerA, "c0", "motor"))
        assertEquals("De B", titles.of(computerB, "c0", "motor"))
        // Deleting a conversation on B — the only event that ever forgets a title — does not touch A.
        assertEquals("De A", titles.without(computerB, "c0").of(computerA, "c0", "motor"))
        assertEquals("and B's is gone", "motor", titles.without(computerB, "c0").of(computerB, "c0", "motor"))
    }

    @Test fun theDemoKeepsItsOwnNamesAndTakesNoones() {
        // The demo engine is not a computer and has no certificate: it gets a bucket of its own, so turning the demo on and off
        // (which stops the link) neither loses a computer's names nor shows them on the demo.
        val titles = ChatTitles.NONE.named(ChatTitles.DEMO, "c0", "Del demo").named(computerA, "c0", "De A")
        assertEquals("Del demo", titles.of(ChatTitles.DEMO, "c0", "motor"))
        assertEquals("De A", titles.of(computerA, "c0", "motor"))
        assertEquals("the demo never borrows a computer's name", "motor", titles.of(ChatTitles.DEMO, "c1", "motor"))
    }

    @Test fun nothingIsKeptWithoutAComputerToBelongTo() {
        // No computer and no demo: the ids mean nothing (they belong to whatever engine ran last), so a title is refused
        // instead of being filed under an empty key, and nothing is overlaid.
        assertEquals(ChatTitles.NONE, ChatTitles.NONE.named(null, "c0", "Sin dueño"))
        val items = listOf(conv("c0", "motor"))
        assertEquals(items, ChatTitles.NONE.applied(null, items))
        assertTrue(ChatTitles.NONE.isEmpty())
    }

    // ── what is drawn, and what is searched ─────────────────────────────────

    @Test fun theDrawnAndSearchedListIsTheEnginesWithThePhonesTitlesLaidOverIt() {
        val items = listOf(conv("c0", "La entrega del motor"), conv("c1", "otra"))
        val titles = ChatTitles.NONE.named(computerA, "c0", "Mi entrega")
        assertEquals(listOf("Mi entrega", "otra"), titles.applied(computerA, items).map { it.title })
        assertEquals("the ids and the order are the engine's", listOf("c0", "c1"), titles.applied(computerA, items).map { it.id })
        assertEquals("and the engine's list is read, not rewritten", "La entrega del motor", items.first().title)
        // Nothing renamed: the very list that arrived, so the drawer indexes it once more and draws what the engine sent.
        assertEquals(items, ChatTitles.NONE.applied(computerA, items))
    }

    @Test fun theSearchFindsTheTitleThePhoneShows() {
        // What is drawn is what is searched: the overlay is applied before ChatSearch indexes the list, so a conversation is
        // found by the name the user gave it — and no longer by the one the phone replaced.
        val items = listOf(conv("c0", "Pasta"), conv("c1", "Kotlin"))
        val titles = ChatTitles.NONE.named(computerA, "c1", "Corrutinas")
        val drawn = titles.applied(computerA, items)
        assertEquals(listOf("c1"), ChatDrawer.groups(drawn, emptyMap(), "corrutinas", 1, zone).flatMap { it.rows }.map { it.id })
        assertEquals(
            "the replaced title is not another way to find it",
            emptyList<ChatConversationOption>(),
            ChatDrawer.groups(drawn, emptyMap(), "kotlin", 1, zone).flatMap { it.rows },
        )
        assertEquals("and without a query the overlay is the whole list", 2, ChatDrawer.groups(drawn, emptyMap(), "", 1, zone).flatMap { it.rows }.size)
    }

    // ── what a title is ─────────────────────────────────────────────────────

    @Test fun aTitleIsOneLineTrimmedAndCapped() {
        val renamed = { raw: String -> ChatTitles.NONE.named(computerA, "c0", raw).of(computerA, "c0", "motor") }
        assertEquals("Dos líneas", renamed("  Dos\nlíneas\r  "))
        // A tab and the Unicode line and paragraph separators are lines too, not characters a row can draw.
        assertEquals("Dos líneas", renamed("Dos\tlíneas"))
        assertEquals("Dos líneas", renamed("Dos\u2028líneas"))
        assertEquals("Dos líneas", renamed("Dos\u2029líneas"))
        assertEquals(ChatTitles.MAX_TITLE, renamed("x".repeat(500)).length)
        // The cap may leave a space at the edge: it is trimmed from what is stored, not drawn with a trailing blank.
        val edge = renamed("z ".repeat(40))
        assertEquals(edge, edge.trim())
        assertFalse(edge.endsWith(" "))
    }

    @Test fun anEmptyTitleGivesTheConversationBackTheEnginesTitle() {
        val renamed = ChatTitles.NONE.named(computerA, "c0", "Mía")
        for (blank in listOf("", "   ", "\n", "\t", "  \t \n \u2028 ")) {
            assertEquals("«$blank» is no title", "motor", renamed.named(computerA, "c0", blank).of(computerA, "c0", "motor"))
        }
        assertTrue("and nothing is left to store", renamed.named(computerA, "c0", "   ").isEmpty())
        assertEquals("an id that was never renamed is no change", ChatTitles.NONE, ChatTitles.NONE.named(computerA, "c1", ""))
    }

    // ── forgetting, and the bound on how much is kept (M1/M2) ───────────────

    @Test fun onlyADeletionForgetsATitleAndOnlyThatOne() {
        val titles = ChatTitles.NONE.named(computerA, "c0", "Una").named(computerA, "c1", "Otra")
        val after = titles.without(computerA, "c0")
        assertEquals("motor", after.of(computerA, "c0", "motor"))
        assertEquals("the other one stays", "Otra", after.of(computerA, "c1", "motor"))
        val both = titles.named(computerB, "c0", "De B")
        assertEquals("another computer's copy of that id is untouched", "De B", both.without(computerA, "c0").of(computerB, "c0", "motor"))
        assertEquals("an id that was never renamed is no change", titles, titles.without(computerA, "c9"))
    }

    @Test fun aComputerKeepsAtMostTwoHundredTitlesAndTheOneItHasHeldLongestGoes() {
        // The store is bounded because nothing else drops a title any more: a list that no longer names an id proves nothing
        // (the engine's protocol says so), so titles for ids that never come back would otherwise grow for ever.
        var titles = ChatTitles.NONE
        for (i in 0 until ChatTitles.MAX_PER_PAIRING + 50) titles = titles.named(computerA, "c$i", "Título $i")
        assertEquals("the oldest is gone", "motor", titles.of(computerA, "c0", "motor"))
        assertEquals("the newest is there", "Título 249", titles.of(computerA, "c249", "motor"))
        assertEquals("exactly the cap survives", "motor", titles.of(computerA, "c49", "motor"))
        assertEquals("Título 50", titles.of(computerA, "c50", "motor"))
        // Renaming one that is in the store counts as using it: it is not the one that goes next.
        assertTrue("an old name can be kept by renaming it again", ChatTitles.NONE.named(computerA, "c0", "Una") != ChatTitles.NONE)
        var cycling = titles
        cycling = cycling.named(computerA, "c50", "Renombrada")
        assertEquals("Renombrada", cycling.of(computerA, "c50", "motor"))
    }

    // ── the store itself ────────────────────────────────────────────────────

    @Test fun theStoreIsOneStringInTheSettingsAndSurvivesARestart() {
        val titles = ChatTitles.NONE.named(computerA, "c0", "Mía").named(computerB, "c0", "Otra").named(ChatTitles.DEMO, "c1", "Del demo")
        val back = ChatTitles.decode(titles.encode())
        assertEquals(titles, back)
        assertEquals("Mía", back.of(computerA, "c0", "motor"))
        assertEquals("Otra", back.of(computerB, "c0", "motor"))
        assertEquals("Del demo", back.of(ChatTitles.DEMO, "c1", "motor"))
        assertEquals(ChatTitles.NONE, ChatTitles.decode(""))
    }

    @Test fun aBlobItCannotReadKeepsNoTitleAndNeverAStrangersName() {
        // Text the phone cannot read is no title at all, never a crash in the drawer; a half-written row is skipped and the
        // whole ones stay.
        assertEquals(ChatTitles.NONE, ChatTitles.decode("basura"))
        assertEquals(ChatTitles.NONE, ChatTitles.decode("sin\u001Fseparadores"))
        assertEquals("Mía", ChatTitles.decode(computerA + "\u001Fc0\u001FMía\u001Eroto").of(computerA, "c0", "motor"))
        // The shape the first draft of this unit wrote — id and title, with no computer — is unreadable on purpose: guessing a
        // computer for it would put one computer's names on another's (B1). It must load as no titles, not as A's.
        val oldShape = "c0\u001FMía"
        assertEquals(ChatTitles.NONE, ChatTitles.decode(oldShape))
    }

    @Test fun aTitleCannotCarryTheSeparatorsTheStoreUses() {
        // The store is one string with two separator characters: a title keeps its words and loses only those two.
        val titles = ChatTitles.NONE.named(computerA, "c0", "con\u001Fseparador\u001Enuevo")
        assertEquals("con separador nuevo", titles.of(computerA, "c0", "motor"))
        assertEquals(titles, ChatTitles.decode(titles.encode()))
    }

    // ── what a commit means, and how a title is cut (m6, m2) ────────────────

    @Test fun committingTheTitleThatIsAlreadyOnScreenKeepsNoOverride() {
        // m6: pressing ✓ without editing must not freeze the engine's current title as a title of this phone's.
        assertEquals(
            "no edit is no override",
            ChatTitles.NONE,
            ChatTitles.NONE.renamed(computerA, "c0", "La entrega del motor", shown = "La entrega del motor"),
        )
        assertEquals(
            "an edit is kept",
            "Mía",
            ChatTitles.NONE.renamed(computerA, "c0", "  Mía  ", shown = "La entrega del motor").of(computerA, "c0", "motor"),
        )
        val named = ChatTitles.NONE.renamed(computerA, "c0", "Mía", shown = "motor")
        val again = named.renamed(computerA, "c0", "Mía", shown = "Mía")
        assertEquals("committing the same name again is no change", named, again)
        assertEquals("the name it already had stays, it is not removed", "Mía", again.of(computerA, "c0", "motor"))
        assertEquals("and a blank draft still removes it", "motor", named.renamed(computerA, "c0", "  ", shown = "Mía").of(computerA, "c0", "motor"))
    }

    /**
     * KN-36 S4 (the advisory of the WU3b-1 review): the field opens with the **capped** draft
     * ([ChatDrawer.State.renamingFrom]), while `shown` is the engine's title as it is. Confirming an engine title longer than
     * the cap therefore compared a 60-character draft with a longer title, the two never matched, and a truncated name of this
     * phone's was stored in place of nothing.
     */
    @Test fun confirmingAnEngineTitleLongerThanTheCapStoresNothing() {
        val engine = "La entrega del motor " + "y".repeat(ChatTitles.MAX_TITLE)
        assertTrue(engine.codePointCount(0, engine.length) > ChatTitles.MAX_TITLE)
        val draft = ChatDrawer.State(open = true).renamingFrom("c0", engine).draft
        assertEquals("the field opens capped, as the store caps", ChatTitles.MAX_TITLE, draft.codePointCount(0, draft.length))
        assertEquals("no edit is no override", ChatTitles.NONE, ChatTitles.NONE.renamed(computerA, "c0", draft, shown = engine))
        // An edit still is one, and it is kept as typed (one line, trimmed).
        val edited = ChatTitles.NONE.renamed(computerA, "c0", "  Mi entrega  ", shown = engine)
        assertEquals("Mi entrega", edited.of(computerA, "c0", engine))
        assertFalse("and it is the phone's own name", edited.isEmpty())
    }

    /**
     * KN-36 S4 (R3-001 of the WU3b-2 review), the part a JVM test can observe: the rename flow behaves as the drawer and the
     * screen order it — the row becomes the field with the title on screen, typing fills the draft, ✓ hands **that** draft to the
     * store and the row is a row again. The touch itself and the field's rendering need a Compose test rule, which this project
     * does not carry; the flow's effect on the store is here.
     */
    @Test fun theRenameFlowKeepsWhatWasTypedAndNothingWhenTheFieldWasNotEdited() {
        val engine = "La entrega del motor"
        val field = ChatDrawer.State(open = true).menuOn("c0").renamingFrom("c0", engine)
        assertEquals("the row became its own field", "c0", field.renaming)
        assertEquals("with the title the user was reading", engine, field.draft)
        assertNull("and no menu is left open behind it", field.menuFor)
        // ✓ without typing: the store is untouched, and the row is a row again.
        assertEquals(ChatTitles.NONE, ChatTitles.NONE.renamed(computerA, "c0", field.draft, shown = engine))
        val typed = field.drafted("Mi entrega")
        val titles = ChatTitles.NONE.renamed(computerA, "c0", typed.draft, shown = engine)
        val done = typed.doneRenaming()
        assertNull("the field is over", done.renaming)
        assertEquals("and forgotten", "", done.draft)
        assertEquals("the name typed is the one drawn", "Mi entrega", titles.of(computerA, "c0", engine))
        // A blank field hands the conversation back the engine's own title.
        assertEquals(engine, titles.renamed(computerA, "c0", "   ", shown = "Mi entrega").of(computerA, "c0", engine))
    }

    @Test fun aTitleIsCappedByCharactersAndNeverCutsAnEmojiInHalf() {
        // m2: take(60) cuts UTF-16 units, so an emoji on the boundary loses a surrogate half and draws as a box.
        val emoji = "\uD83D\uDE00" // a two-unit character
        val exact = "a".repeat(59) + emoji
        assertEquals(60, exact.codePointCount(0, exact.length))
        assertEquals(exact, ChatTitles.NONE.renamed(computerA, "c0", exact, shown = "").of(computerA, "c0", "motor"))
        // One character too many: the emoji the cap would have cut is not half-kept, it is left out whole.
        val over = "a".repeat(59) + emoji + "b"
        assertEquals(exact, ChatTitles.NONE.renamed(computerA, "c0", over, shown = "motor").of(computerA, "c0", "motor"))
        assertEquals("a".repeat(60), ChatTitles.NONE.renamed(computerA, "c0", "a".repeat(60) + emoji, shown = "").of(computerA, "c0", "motor"))
        val kept = ChatTitles.NONE.renamed(computerA, "c0", over, shown = "motor").of(computerA, "c0", "motor")
        // The kept string is 60 characters and ends with the whole emoji: its last unit is that pair's low half, never an
        // orphan high one waiting for a half that was cut.
        assertEquals(60, kept.codePointCount(0, kept.length))
        assertFalse("never an orphan half", kept.last().isHighSurrogate())
    }
}
