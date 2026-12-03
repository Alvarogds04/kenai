package com.kenai.android

import com.kenai.android.core.RetiredWidgets
import com.kenai.android.core.Words
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * S3 in the app itself (KN-13 L6): whoever had one of the retired Widgets reads in Settings where it went, without any prior state, in the
 * phone's language. The Compose code cannot be rendered in a JVM test, so this reads the source the way [ScreenLayoutTest] does.
 */
class WidgetsSettingsTest {
    private val settings = File("src/main/kotlin/com/kenai/android/ui/SettingsScreens.kt").readText()
    private val strings = File("src/main/res/values/strings.xml").readText()
    private val spanish = File("src/main/res/values-es/strings.xml").readText()

    @Test fun settingsHasAWidgetsSectionThatNeedsNoPriorState() {
        assertTrue("Settings has no Widgets section", settings.contains("R.string.settings_section_widgets"))
        // A section of the list, always there: no flag, no "seen" state, nothing that has to happen first.
        val section = settings.substringAfter("R.string.settings_section_widgets").substringBefore("R.string.settings_section_more")
        assertTrue("the section is empty", section.contains("RetiredWidgets.of("))
        for (state in listOf("model.batteryHintVisible", "rememberSaveable", "remember {", "seen", "dismiss")) {
            assertFalse("the section waits for $state", section.contains(state))
        }
    }

    @Test fun everyRetiredWidgetAndWhereItWentIsListedFromCore() {
        // One place for the words (core/RetiredWidgets), so the list cannot drift from the tests that pin it.
        assertTrue(settings.contains("RetiredWidgets.of("))
        assertTrue(settings.contains("Words.current()"))
        assertTrue(settings.contains("retired.name") && settings.contains("retired.where"))
        val en = RetiredWidgets.of(Words.EN).entries
        assertEquals("Solo 2x2, StatusPill 4x1, List, Alert, Today and Mood", 6, en.size)
        assertEquals(en.size, RetiredWidgets.of(Words.ES).entries.size)
    }

    /** KN-26 (S3): one line, in the section, saying which Widgets exist now, with the names the picker shows them by. */
    @Test fun theSectionSaysWhichWidgetsExistNowAndNamesThemAsThePickerDoes() {
        val section = settings.substringAfter("R.string.settings_section_widgets").substringBefore("R.string.settings_section_more")
        assertTrue("no line saying which Widgets exist", section.contains("R.string.settings_widgets_exist"))
        // Its words are the picker's own labels, read from the catalogue, never written again by hand in Settings.
        for (key in listOf("R.string.widget_activity_label", "R.string.widget_big_label", "R.string.widget_ring_label")) {
            assertTrue("the line never names $key", section.contains(key))
        }
        for ((tag, file) in listOf("en" to strings, "es" to spanish)) {
            val line = Regex("""<string name="settings_widgets_exist">([^<]*)<""").find(file)?.groupValues?.get(1)
            assertTrue("$tag: no settings_widgets_exist", line != null)
            val text = line.orEmpty()
            for (slot in listOf("%1\$s", "%2\$s", "%3\$s")) assertTrue("$tag: the line drops $slot: $text", text.contains(slot))
        }
    }

    @Test fun theSectionHasItsHeadingAndOneLineOfExplanationInBothLanguages() {
        for ((tag, file) in listOf("en" to strings, "es" to spanish)) {
            assertTrue("$tag: no heading", file.contains("""name="settings_section_widgets""""))
            assertTrue("$tag: no heading text", file.contains(">Widgets<"))
            assertTrue("$tag: no explanation", file.contains("""name="settings_widgets_intro""""))
        }
        // The explanation says what happened, counts what this story retired, rather than leaving a bare list of names.
        assertTrue(strings.contains("retired"))
        assertTrue(spanish.contains("retiraron") || spanish.contains("retirado"))
        assertTrue("""the English still says four""", strings.contains("Six widgets retired"))
        assertTrue("the Spanish still says cuatro", spanish.contains("seis widgets"))
        assertFalse(strings.contains("Four widgets"))
        assertFalse(spanish.contains("cuatro widgets"))
    }
}
