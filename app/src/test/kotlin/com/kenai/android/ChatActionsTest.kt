package com.kenai.android

import com.kenai.android.core.ChatActions
import com.kenai.android.core.ChatMessage
import com.kenai.android.core.ChatRole
import com.kenai.android.core.ChatStatus
import com.kenai.android.core.MessageAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatActionsTest {
    private fun msg(text: String, status: ChatStatus = ChatStatus.DONE, role: ChatRole = ChatRole.ASSISTANT) =
        ChatMessage("1", role, text, status)

    @Test fun copyTextIsTheMessageAsItWasReceived() {
        assertEquals("**a** `b`", ChatActions.copyText(msg("**a** `b`")))
    }

    @Test fun codeBlocksAreCopiedWithoutTheFencesOrTheLanguage() {
        assertEquals(listOf("val a = 1\n  b", "x"), ChatActions.codeBlocks("t\n```kotlin\nval a = 1\n  b\n```\nmid\n```\nx\n```"))
        assertEquals(emptyList<String>(), ChatActions.codeBlocks("no code `inline`"))
    }

    @Test fun anEmptyOrStillStreamingMessageOffersNoActions() {
        assertFalse(ChatActions.available(msg("")))
        assertFalse(ChatActions.available(msg("   ")))
        assertFalse(ChatActions.available(msg("partial", ChatStatus.STREAMING)))
        assertTrue(ChatActions.available(msg("done")))
        assertTrue(ChatActions.available(msg("cut", ChatStatus.FAILED)))
        assertTrue(ChatActions.available(msg("mine", role = ChatRole.USER)))
    }


    @Test fun copyAllCodeJoinsEveryBlockAndIsEmptyWithoutCode() {
        assertEquals("a\n\nb", ChatActions.allCode("x\n```\na\n```\ny\n```sh\nb\n```"))
        assertEquals("only", ChatActions.allCode("```\nonly\n```"))
        assertEquals("", ChatActions.allCode("no code"))
    }

    @Test fun aFinishedMessageOffersCopyAndShareAndTheCodeOnlyWhereThereIsCode() {
        // KN-20 S4 (artboard 12): copy, copy code and share, in that order. The code action exists only when there is a
        // block to copy, so a plain answer draws two icons and a code answer draws three.
        assertEquals(listOf(MessageAction.COPY, MessageAction.SHARE), ChatActions.actions(msg("hola")))
        assertEquals(
            listOf(MessageAction.COPY, MessageAction.COPY_CODE, MessageAction.SHARE),
            ChatActions.actions(msg("mira:\n```kotlin\nval a = 1\n```")),
        )
        assertEquals("the artboards' order", MessageAction.COPY, ChatActions.actions(msg("x")).first())
        assertEquals("share is last", MessageAction.SHARE, ChatActions.actions(msg("x")).last())
    }

    @Test fun aMessageThatIsStillArrivingOrEmptyOffersNothingAtAll() {
        // The same gate as the clipboard: no icon is drawn where there is nothing to act on.
        assertEquals(emptyList<MessageAction>(), ChatActions.actions(msg("partial", ChatStatus.STREAMING)))
        assertEquals(emptyList<MessageAction>(), ChatActions.actions(msg("")))
        assertEquals(emptyList<MessageAction>(), ChatActions.actions(msg("   ")))
        assertEquals("a cut answer is finished text", listOf(MessageAction.COPY, MessageAction.SHARE), ChatActions.actions(msg("cut", ChatStatus.FAILED)))
    }

    @Test fun theUsersOwnMessageOffersTheSameActionsAsAnAnswer() {
        // The rule is about the text and not about who wrote it: a question with a fence has its code copied like any answer.
        assertEquals(listOf(MessageAction.COPY, MessageAction.SHARE), ChatActions.actions(msg("hola", role = ChatRole.USER)))
        assertEquals(
            listOf(MessageAction.COPY, MessageAction.COPY_CODE, MessageAction.SHARE),
            ChatActions.actions(msg("```\nx\n```", role = ChatRole.USER)),
        )
    }
}
