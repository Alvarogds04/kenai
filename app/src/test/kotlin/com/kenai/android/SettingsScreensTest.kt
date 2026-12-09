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
    private val english get() = File("src/main/res/values/strings.xml").readText()
    private val spanish get() = File("src/main/res/values-es/strings.xml").readText()

    /** The chat text-size row: from its own declaration to the next composable, so a guard cannot match a neighbour's code. */
    private fun sizeRow() = ui.substringAfter("private fun ChatTextSizeRow(").substringBefore("@Composable")

    /** The quiet-hours time row, up to the clearance constant that follows it. */
    private fun timeRow() = ui.substringAfter("private fun TimeRow(").substringBefore("/** Room under a list")

    private fun resource(file: String, key: String): String =
        Regex("<string name=\"$key\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL).find(file)?.groupValues?.get(1).orEmpty()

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

    @Test fun theQuietHoursSteppersSpeakTheCatalogueAndNotEnglish() {
        // KN-19 (S1, S2): TalkBack read «Desde, 30 minutes earlier» on a Spanish phone, because both stepper descriptions
        // were built here, in English. One screen, one language: the row's label is already the catalogue's, so are the steps.
        val row = timeRow()
        assertTrue("the time row is there", row.contains("StepButton("))
        for (sentence in listOf("minutes earlier", "minutes later", "minutos antes", "minutos después")) {
            assertFalse("hard-coded sentence '$sentence' in the quiet-hours row", row.contains(sentence, ignoreCase = true))
        }
        // And the description handed to each stepper is the resource's text, never a string built in this row.
        val descriptions = Regex("""StepButton\("[^"]*",\s*([^,]+),""").findAll(row).map { it.groupValues[1].trim() }.toList()
        assertEquals("two steppers, two descriptions", 2, descriptions.size)
        for (argument in descriptions) assertFalse("a description is a literal: $argument", argument.startsWith("\""))
        // The description is a resource with two arguments: the row's own label and the step, never a sentence built here.
        assertTrue(
            "the earlier stepper describes itself from the catalogue, with the label and the step",
            Regex("""stringResource\(R\.string\.quiet_step_earlier,\s*label,\s*QuietHours\.STEP\)""").containsMatchIn(row),
        )
        assertTrue(
            "the later stepper describes itself from the catalogue, with the label and the step",
            Regex("""stringResource\(R\.string\.quiet_step_later,\s*label,\s*QuietHours\.STEP\)""").containsMatchIn(row),
        )
        // Both locales define them. English as it reads today on an English phone; Spanish neutral, with no voseo (S1).
        assertEquals("quiet_step_earlier (en)", "%1\$s, %2\$d minutes earlier", resource(english, "quiet_step_earlier"))
        assertEquals("quiet_step_later (en)", "%1\$s, %2\$d minutes later", resource(english, "quiet_step_later"))
        assertEquals("quiet_step_earlier (es)", "%1\$s, %2\$d minutos antes", resource(spanish, "quiet_step_earlier"))
        assertEquals("quiet_step_later (es)", "%1\$s, %2\$d minutos después", resource(spanish, "quiet_step_later"))
    }
}
