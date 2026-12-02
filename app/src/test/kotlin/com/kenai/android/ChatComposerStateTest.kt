package com.kenai.android

import com.kenai.android.core.ChatComposer
import com.kenai.android.core.ChatDrafts
import com.kenai.android.core.ChatMessage
import com.kenai.android.core.ChatRetry
import com.kenai.android.core.ChatRole
import com.kenai.android.core.ChatSession
import com.kenai.android.core.ChatStatus
import com.kenai.android.core.ChatTabState
import com.kenai.android.core.ComposerNote
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatComposerStateTest {
    private fun u(t: String) = ChatMessage("u", ChatRole.USER, t)
    private fun a(t: String, s: ChatStatus) = ChatMessage("a", ChatRole.ASSISTANT, t, s, if (s == ChatStatus.FAILED) "rate" else null)

    @Test fun eachConversationKeepsItsOwnDraft() {
        val d = ChatDrafts()
        d.set("c1", "one"); d.set("c2", "two"); d.set(null, "single")
        assertEquals("one", d.get("c1")); assertEquals("two", d.get("c2")); assertEquals("single", d.get(null))
        assertEquals("", d.get("c3"))
    }

    @Test fun anEmptyDraftIsForgottenAndTheOldestGoPastTheBound() {
        val d = ChatDrafts(max = 2)
        d.set("a", "1"); d.set("b", "2"); d.set("a", "")
        assertEquals("", d.get("a")); assertEquals("2", d.get("b"))
        d.set("c", "3"); d.set("d", "4")
        assertEquals("", d.get("b")); assertEquals("3", d.get("c")); assertEquals("4", d.get("d"))
    }

    @Test fun retryResendsTheTextOfTheTurnThatFailedOrWasStopped() {
        assertEquals("hello", ChatRetry.textFor(listOf(u("hello"), a("par", ChatStatus.FAILED))))
        assertEquals("second", ChatRetry.textFor(listOf(u("first"), a("ok", ChatStatus.DONE), u("second"), a("", ChatStatus.FAILED))))
    }

    @Test fun noRetryUnlessTheLastMessageIsAFailedAnswer() {
        assertNull(ChatRetry.textFor(emptyList()))
        assertNull(ChatRetry.textFor(listOf(u("x"), a("ok", ChatStatus.DONE))))
        assertNull(ChatRetry.textFor(listOf(u("x"), a("", ChatStatus.STREAMING))))
        assertNull(ChatRetry.textFor(listOf(a("alone", ChatStatus.FAILED))))
        assertNull(ChatRetry.textFor(listOf(u("x"), a("bad", ChatStatus.FAILED), a("later", ChatStatus.DONE))))
        assertNull(ChatRetry.textFor(listOf(u("  "), a("bad", ChatStatus.FAILED))))
    }


    @Test fun askAgainOnlyForTheLastFinishedAnswerAndEditForUserMessages() {
        val done = a("ok", ChatStatus.DONE)
        assertEquals("q", com.kenai.android.core.ChatAgain.textFor(listOf(u("q"), done)))
        assertNull(com.kenai.android.core.ChatAgain.textFor(listOf(u("q"), a("bad", ChatStatus.FAILED))))
        assertNull(com.kenai.android.core.ChatAgain.textFor(listOf(u("q"), a("", ChatStatus.STREAMING))))
        assertNull(com.kenai.android.core.ChatAgain.textFor(listOf(done)))
        assertTrue(com.kenai.android.core.ChatAgain.editable(u("q")))
        assertTrue(!com.kenai.android.core.ChatAgain.editable(done) && !com.kenai.android.core.ChatAgain.editable(u(" ")))
    }


    @Test fun allDraftsSurviveASaveAndRestoreRoundTrip() {
        val d = ChatDrafts()
        d.set(null, "single"); d.set("c1", "one"); d.set("c2", "two\nlines | with = odd, chars \"q\" ✓"); d.set("c3", "")
        val back = ChatDrafts.restore(d.save())
        assertEquals("single", back.get(null)); assertEquals("one", back.get("c1"))
        assertEquals("two\nlines | with = odd, chars \"q\" ✓", back.get("c2")); assertEquals("", back.get("c3"))
        // The saved form is what Compose's saveable state can hold: plain strings in a list.
        assertTrue(d.save().all { it is String })
    }

    @Test fun restoringNothingOrGarbageGivesNoDrafts() {
        assertEquals("", ChatDrafts.restore(emptyList()).get("c1"))
        assertEquals("", ChatDrafts.restore(listOf("odd-length-list")).get(null))
        assertEquals("", ChatDrafts.restore(listOf("a", "b", "dangling")).get("dangling"))
        assertEquals("b", ChatDrafts.restore(listOf("a", "b", "dangling")).get("a"))
    }

    @Test fun theBoundSurvivesARestoreToo() {
        val d = ChatDrafts(max = 2)
        d.set("a", "1"); d.set("b", "2")
        val back = ChatDrafts.restore(d.save(), max = 2)
        back.set("c", "3")
        assertEquals("", back.get("a")); assertEquals("2", back.get("b")); assertEquals("3", back.get("c"))
    }

    @Test fun editingNeverOverwritesAnUnsentDraft() {
        val m = u("old question")
        assertEquals("old question", com.kenai.android.core.ChatAgain.editDraft("", m))
        assertEquals("old question", com.kenai.android.core.ChatAgain.editDraft("   ", m))
        assertEquals("typing now\nold question", com.kenai.android.core.ChatAgain.editDraft("typing now", m))
        // Already holding that very text: nothing to add twice.
        assertEquals("old question", com.kenai.android.core.ChatAgain.editDraft("old question", m))
    }

    @Test fun theProtocolStillHasNoFrameToRewriteATurn() {
        val names = com.kenai.android.link.ClientMsg::class.java.declaredClasses.map { it.simpleName.lowercase() }
        assertTrue(names.isNotEmpty())
        assertTrue(names.none { "regenerate" in it || "edit" in it || "rewrite" in it || "retry" in it })
    }

    private val d = ChatMessage("a", ChatRole.ASSISTANT, "ok", ChatStatus.DONE)

    @Test fun rowActionsAreDecidedOnlyForTheLastTurnAndOnlyWhenSendingIsPossible() {
        val done = listOf(u("q"), d)
        val failed = listOf(u("q"), a("bad", ChatStatus.FAILED))
        com.kenai.android.core.ChatRowPlan.of(d, done, canSend = true).let { assertEquals("q", it.askAgain); assertNull(it.retry); assertTrue(!it.edit) }
        com.kenai.android.core.ChatRowPlan.of(failed[1], failed, canSend = true).let { assertEquals("q", it.retry); assertNull(it.askAgain) }
        com.kenai.android.core.ChatRowPlan.of(done[0], done, canSend = true).let { assertTrue(it.edit); assertNull(it.askAgain) }
        // An older answer offers nothing; nothing at all while sending is not possible.
        val longer = listOf(u("q1"), d, u("q2"), ChatMessage("b", ChatRole.ASSISTANT, "ok2"))
        com.kenai.android.core.ChatRowPlan.of(longer[1], longer, canSend = true).let { assertNull(it.askAgain); assertNull(it.retry) }
        for (m in done) com.kenai.android.core.ChatRowPlan.of(m, done, canSend = false).let { assertTrue(!it.edit && it.askAgain == null && it.retry == null) }
    }

    @Test fun theNamedLimitsAreTheOnesTheScreenUses() {
        assertEquals(50, ChatDrafts.DEFAULT_MAX)
        assertEquals(200, ChatDrafts.OVERFLOW)
        assertEquals("", ChatDrafts().get("x"))
    }

    // ── KN-20 S1: the one composer. One rule for every state, so the five screens cannot drift apart again. ──

    private fun composer(
        state: ChatTabState, busy: Boolean = false, draft: String = "hola", refusal: ChatSession.Refusal? = null,
    ) = ChatComposer.plan(state, busy, draft, limit = 10, refusal = refusal)

    @Test fun theComposerAnswersOnlyWhenTheChatIsReady() {
        val ready = composer(ChatTabState.READY)
        assertTrue("a ready chat takes text", ready.fieldEnabled)
        assertTrue("and can send it", ready.send)
        assertTrue("with nothing to stop", !ready.stop)
        // The four states that cannot chat show the same composer, shut: the reason is said above the conversation.
        for (state in listOf(
            ChatTabState.NOT_PAIRED, ChatTabState.NOT_CONNECTED, ChatTabState.CHAT_OFF, ChatTabState.NO_MODELS,
        )) {
            val shut = composer(state)
            assertFalse("$state must not take text", shut.fieldEnabled)
            assertFalse("$state must not send", shut.send)
            assertFalse("$state shows no stop", shut.stop)
        }
    }

    @Test fun theCircleSendsOnlyWithTextThatIsNotEmptyAndWithinTheLimit() {
        assertTrue(composer(ChatTabState.READY, draft = "hola").send)
        assertFalse("nothing typed", composer(ChatTabState.READY, draft = "").send)
        assertFalse("only spaces", composer(ChatTabState.READY, draft = "   ").send)
        assertTrue("exactly at the limit", composer(ChatTabState.READY, draft = "x".repeat(10)).send)
        assertFalse("one past the limit", composer(ChatTabState.READY, draft = "x".repeat(11)).send)
        assertTrue("the trimmed length is what counts", composer(ChatTabState.READY, draft = "  hola  ").send)
        // The field still takes the text past the limit (so the note can be read and trimmed); only the circle shuts.
        assertTrue("the field stays open", composer(ChatTabState.READY, draft = "x".repeat(11)).fieldEnabled)
    }

    @Test fun aBusyChatOffersStopInsteadOfSendAndKeepsTheDraftEditable() {
        val busy = composer(ChatTabState.READY, busy = true)
        assertTrue("stop replaces the circle", busy.stop)
        assertFalse("and nothing else goes out", busy.send)
        assertTrue("what is typed stays editable", busy.fieldEnabled)
        // The link dropped while the answer was still arriving: Stop is still the one useful thing there.
        val dropped = composer(ChatTabState.NOT_CONNECTED, busy = true)
        assertTrue(dropped.stop)
        assertFalse(dropped.send)
        assertFalse(dropped.fieldEnabled)
    }

    @Test fun theNoteUnderTheComposerGivesTheOneReasonThatMatters() {
        assertEquals("too long, from the text itself", ComposerNote.TOO_LONG, composer(ChatTabState.READY, draft = "x".repeat(11)).note)
        assertEquals("a length refusal", ComposerNote.TOO_LONG, composer(ChatTabState.READY, refusal = ChatSession.Refusal.TOO_LONG).note)
        assertEquals(
            "length wins over anything else pending",
            ComposerNote.TOO_LONG, composer(ChatTabState.READY, draft = "x".repeat(11), refusal = ChatSession.Refusal.BUSY).note,
        )
        assertEquals(ComposerNote.NO_MODEL, composer(ChatTabState.READY, refusal = ChatSession.Refusal.NO_MODEL).note)
        assertEquals(ComposerNote.BUSY, composer(ChatTabState.READY, refusal = ChatSession.Refusal.BUSY).note)
        assertEquals(ComposerNote.OFFLINE, composer(ChatTabState.READY, refusal = ChatSession.Refusal.OFFLINE).note)
        assertNull("an empty send is not a note: the circle simply does not answer", composer(ChatTabState.READY, refusal = ChatSession.Refusal.EMPTY).note)
        assertEquals("nine tenths of the limit and up is counted", ComposerNote.COUNT, composer(ChatTabState.READY, draft = "x".repeat(10)).note)
        assertNull(composer(ChatTabState.READY, draft = "x".repeat(9)).note)
    }

    @Test fun aDraftSurvivesTheLinkGoingDownAndOnlyAStartedTurnEmptiesIt() {
        // A refusal (the link went down, no model, too long, busy) never throws away what was typed.
        assertEquals("hola", ChatComposer.draftAfterSend("hola", sent = false))
        assertEquals("", ChatComposer.draftAfterSend("hola", sent = true))
        assertEquals("", ChatComposer.draftAfterSend("", sent = true))
        // And the offline state cannot send, so it must not clear the draft it holds: coming back finds the words there.
        val drafts = ChatDrafts()
        drafts.set("c1", "hola")
        assertFalse("nothing goes out with the link down", composer(ChatTabState.NOT_CONNECTED, draft = drafts.get("c1")).send)
        assertEquals("hola", drafts.get("c1"))
    }

    @Test fun theFieldNeverCutsTheWordsAtTheLimit() {
        assertEquals("x".repeat(100), ChatComposer.accepted("x".repeat(100), limit = 100))
        assertEquals("short text is untouched", "hola", ChatComposer.accepted("hola", limit = 100))
        assertEquals(
            "it stops one overflow past the limit, so the note can be read",
            100 + ChatDrafts.OVERFLOW, ChatComposer.accepted("x".repeat(500), limit = 100).length,
        )
    }
}
