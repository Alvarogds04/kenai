package com.kenai.android

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-level guards for the Settings screens (Compose cannot be rendered in a JVM test): what the chat's text size pins
 * about the words, the order, the wiring and the touch targets. That the segment reads as chosen on a 360 dp phone, and
 * that the chat then draws Pequeño, is a device matter, not something this test can show.
 */
class SettingsScreensTest {
    private val ui get() = File("src/main/kotlin/com/kenai/android/ui/SettingsScreens.kt").readText()

    /** The chat text-size row: from its own declaration to the next composable, so a guard cannot match a neighbour's code. */
    private fun sizeRow() = ui.substringAfter("private fun ChatTextSizeRow(").substringBefore("@Composable")

    @Test fun settingsOfferTheThreeChatTextSizesAndKeepTheChoice() {
        // KN-20 S5 (artboard 26): «Tamaño del texto del chat» with Pequeño · Normal · Grande, in the rule's own order, and the
        // choice is written through AppModel.updateSettings like every other setting, which is where the chat reads it from.
        val screen = ui.substringAfter("fun SettingsScreen(").substringBefore("fun HistoryScreen(")
        assertTrue("the row is there", screen.contains("ChatTextSizeRow("))
        assertTrue("with the artboard's title", screen.contains("R.string.chat_text_size"))
        assertTrue("the three choices are the rule's, in its order", sizeRow().contains("ChatTextSize.ALL"))
        assertTrue("the move is the user's setting", screen.contains("model.updateSettings(s.copy(chatTextSize = it))"))
        for (label in listOf("chat_text_size_small", "chat_text_size_normal", "chat_text_size_large")) {
            assertTrue(label, ui.contains("R.string.$label"))
        }
        // The factory value is the rule's (ChatTextSize.DEFAULT is SMALL): the screen never picks a size of its own.
        assertFalse("the screen writes no size of its own", Regex("""ChatTextSize\.DEFAULT|chatTextSize\s*=\s*ChatTextSize""").containsMatchIn(ui))
        assertTrue("the choice on screen is the one the settings hold", screen.contains("ChatTextSizeRow(s.chatTextSize)"))
        assertEquals("one mapping from the rule to the catalogue", 1, Regex("""fun chatTextSizeLabel\(""").findAll(ui).count())
    }

    @Test fun eachChatTextSizeIsAFullTouchTargetAndSaysWhichOneIsChosen() {
        val row = sizeRow()
        assertTrue("a finger gets 48 dp, not the artboard's 34", row.contains("Spacing.MIN_TOUCH"))
        assertTrue("one choice of three", row.contains("role = Role.RadioButton"))
        assertTrue("the three are one group to TalkBack", row.contains("selectableGroup()"))
        assertTrue("and the chosen one is announced as chosen", row.contains("selectable(selected ="))
        assertTrue("its words are the catalogue's", row.contains("stringResource(chatTextSizeLabel("))
    }
}
