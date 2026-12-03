package com.kenai.android

import com.kenai.android.core.Screen
import com.kenai.android.ui.SystemBars
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards for where things live on screen (the Compose code cannot be rendered in a JVM test, so
 * these read the sources). Home is the agent card; Settings holds the rest, including the notice
 * that credits the MIT code taken from Coucou for Android, which must stay reachable and visible.
 */
class ScreenLayoutTest {
    private fun src(name: String) = File("src/main/kotlin/com/kenai/android/$name").readText()
    private val main get() = src("MainActivity.kt")
    private val settings get() = src("ui/SettingsScreens.kt")
    private val homePanel get() = src("ui/HomePanel.kt")

    /** KN-24 T3: the history screens took a file of their own; the guards below follow them there. */
    private val history get() = src("ui/HistoryScreen.kt")

    @Test fun settingsHoldsDisconnectGalleryOverlayAndTheRequiredNotice() {
        for (s in listOf(
            "R.string.action_unpair", "R.string.demo_leave", "R.string.gallery", "R.string.overlay_title",
            "R.string.about_unofficial", "R.string.about_repo", "R.string.about_assets", "R.string.settings_section_about",
        )) assertTrue("Settings must carry $s", settings.contains(s))
    }

    @Test fun theNoticeNamesTheOriginalAuthorAndHisRepository() {
        val xml = File("src/main/res/values/strings.xml").readText()
        assertTrue(xml.contains("comes from Coucou for Android by Rhytam Biswas"))
        assertTrue(xml.contains("github.com/Alvarogds04/kenai"))
        assertTrue(xml.contains("does not use Coucou"))
        assertTrue(xml.contains("MIT License"))
    }

    @Test fun theHeroNeverShowsTheRawStatusText() {
        assertTrue(homePanel.contains("HomeText.line("))
        assertFalse("the raw text must not be drawn directly", Regex("""Text\(\s*(focus\??\.|detail = focus)?statusText""").containsMatchIn(homePanel))
    }

    @Test fun activityShowsSentencesNeverTheCommand() {
        val activity = history.substringAfter("fun HistoryScreen")
        assertTrue(activity.contains("HomeText.decision("))
        assertFalse("no raw command or tool: command line", activity.contains("d.command") || activity.contains("Monospace"))
    }

    /** kenai-0.1 S9: the request hero, the strip and the sections say what agents do in sentences, never the raw status text. */
    @Test fun theNewHomePartsNeverShowTheRawStatusText() {
        for (f in listOf("ui/RequestHero.kt", "ui/StatusStrip.kt", "ui/HomePanel.kt")) {
            val text = src(f)
            assertFalse("$f draws statusText", Regex("""Text\(\s*[\w.?]*statusText""").containsMatchIn(text))
            assertFalse("$f reads statusText", text.contains(".statusText"))
        }
        assertTrue(homePanel.contains("HomeText.line("))
        assertTrue("the request names the action", src("ui/RequestHero.kt").contains("HomeText.wants("))
    }

    /** kenai-0.1 S9: Inicio's three states, each from the pure rule, and the strip on top of every one. */
    @Test fun homeIsBuiltFromItsScenes() {
        val home = main.substringAfter("private fun Home(")
        assertTrue(home.contains("HomePanel.scene("))
        for (scene in listOf("Scene.REQUEST", "Scene.WAITING", "Scene.CALM", "Scene.OFFLINE")) assertTrue(scene, home.contains(scene))
        assertTrue(home.contains("RequestHero(") && home.contains("CalmHero(") && home.contains("OfflineHero(") && home.contains("HeroCard("))
        assertTrue(home.contains("StatusStrip("))
        assertTrue(home.contains("HomePanel.groups("))
        assertTrue("the offline card replaces the link panel and the discovery hint", !home.contains("LinkHealthPanel(") && !home.contains("DiscoveryHint("))
        assertTrue("Volver a probar reconnects now", home.contains("model.retryNow()"))
        assertTrue(src("app/AppModel.kt").contains("fun retryNow()"))
    }

    /**
     * KN-22 S4: the Agents tab exists now and says what is missing, instead of hiding until the engine sends a list. It
     * invents nothing: the screen reads no session and no model field, because the phone has none to read.
     */
    @Test fun theAgentsTabSaysWhatIsMissingInsteadOfHiding() {
        val agents = src("ui/AgentsScreen.kt")
        assertTrue("its own title", agents.contains("R.string.tab_agents"))
        assertTrue("what is missing", agents.contains("R.string.agents_empty_title"))
        assertTrue("and why", agents.contains("R.string.agents_empty_body"))
        for (field in listOf("model.", "sessions", "HomePanel", "approvals", ".state")) {
            assertFalse("the blank tab invents no data: $field", agents.contains(field))
        }
        assertTrue("the activity draws it for its screen", main.contains("Screen.AGENTS -> AgentsScreen("))
    }

    @Test fun theAgentsCopyExistsInBothLanguagesAndNamesWhatIsMissing() {
        val en = File("src/main/res/values/strings.xml").readText()
        val es = File("src/main/res/values-es/strings.xml").readText()
        for (k in listOf("tab_agents", "agents_empty_title", "agents_empty_body")) {
            assertTrue("$k in English", en.contains("<string name=\"$k\">"))
            assertTrue("$k in Spanish", es.contains("<string name=\"$k\">"))
        }
        assertTrue("English says what the computer does not send", en.contains("does not send agent details"))
        assertTrue("Spanish says it in neutral Spanish", es.contains("no manda los detalles de los agentes"))
    }

    /** KN-22 S3/T5: Agents is a light page, so the system bars keep dark icons with the floating bar over it. */
    @Test fun theAgentsRootWearsTheLightThemeIcons() {
        assertTrue("dark icons on the light page", SystemBars.darkStatusIcons(darkTheme = false, Screen.AGENTS, paired = true, heroOnTop = true))
        assertTrue(SystemBars.darkNavigationIcons(darkTheme = false, Screen.AGENTS))
        assertFalse("light icons over the dark theme", SystemBars.darkStatusIcons(darkTheme = true, Screen.AGENTS, paired = true, heroOnTop = true))
        assertFalse(SystemBars.darkNavigationIcons(darkTheme = true, Screen.AGENTS))
    }
}
