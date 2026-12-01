package com.kenai.android

import com.kenai.android.core.ChatTextSize
import com.kenai.android.core.ChatType
import com.kenai.android.core.TypeScale
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * KN-20 S5 (artboard 26): «Tamaño del texto del chat» with Pequeño · Normal · Grande. The factory value is the size the
 * artboards draw — 14 sp of body and 13 sp of code — and it comes out of one token with one step over it, so no chat
 * screen writes a size of its own and the app's own scale never moves.
 */
class ChatTextSizeTest {
    @Test fun theFactoryValueIsTheSizeTheArtboardsDraw() {
        assertEquals(ChatTextSize.SMALL, ChatTextSize.DEFAULT)
        assertEquals("the chat's body token", 14, ChatType.BODY.sizeSp)
        assertEquals("the chat's code token", 13, ChatType.CODE.sizeSp)
        val small = ChatTextSize.SMALL
        assertEquals(14, small.body.sizeSp)
        assertEquals(21, small.body.lineSp)
        assertEquals(13, small.code.sizeSp)
        assertEquals(18, small.code.lineSp)
        // One token, not a copy of its numbers: Pequeño is the token itself.
        assertEquals(ChatType.BODY, small.body)
        assertEquals(ChatType.CODE, small.code)
    }

    @Test fun theThreeChoicesGrowByOneStepEachAndInTheArtboardsOrder() {
        assertEquals(listOf(ChatTextSize.SMALL, ChatTextSize.NORMAL, ChatTextSize.LARGE), ChatTextSize.ALL)
        assertEquals(listOf(14, 16, 18), ChatTextSize.ALL.map { it.body.sizeSp })
        assertEquals(listOf(13, 15, 17), ChatTextSize.ALL.map { it.code.sizeSp })
        // The code stays one sp below the body at every choice: one step, two sizes.
        ChatTextSize.ALL.forEach { assertEquals(it.body.sizeSp - 1, it.code.sizeSp) }
    }

    @Test fun theLineFollowsTheSizeAtTheScalesProportion() {
        assertEquals(listOf(21, 24, 27), ChatTextSize.ALL.map { it.body.lineSp })
        assertEquals(listOf(18, 21, 24), ChatTextSize.ALL.map { it.code.lineSp })
        ChatTextSize.ALL.forEach { assertEquals(it.body.sizeSp * 3 / 2, it.body.lineSp) }
        // A size is only a size: the weights the scale set stay.
        ChatTextSize.ALL.forEach {
            assertEquals(TypeScale.BODY.weight, it.body.weight)
            assertEquals(TypeScale.MONO.weight, it.code.weight)
        }
    }

    @Test fun theAppsOwnScaleIsNotTouched() {
        // The chat is smaller than the app's body and its code is not the app's mono size: the step lives above TypeScale.
        assertEquals(15, TypeScale.BODY.sizeSp)
        assertEquals(12, TypeScale.MONO.sizeSp)
        assertEquals("the chat's type is a token of its own", 2, ChatType.ALL.size)
    }

    @Test fun aStoredChoiceIsReadBackAndAnythingElseIsTheFactoryValue() {
        ChatTextSize.ALL.forEach { assertEquals(it, ChatTextSize.of(it.id)) }
        assertEquals(ChatTextSize.SMALL, ChatTextSize.of(null))
        assertEquals("the id is what the phone stores, not the Spanish label", ChatTextSize.SMALL, ChatTextSize.of("mediano"))
        assertEquals(ChatTextSize.SMALL, ChatTextSize.of(""))
    }
}
