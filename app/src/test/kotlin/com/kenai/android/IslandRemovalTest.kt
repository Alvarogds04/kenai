package com.kenai.android

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-46 T1 (S2, and the first half of S1): the island pill leaves the model, and every door that turns
 * Koda's bubble on — the manifest declaration, the permission door, the switch in Ajustes, and the read the
 * gate hangs off — has to survive it. T2 (S1) completes it: the pill's drawing and its logic leave the app,
 * and what the bubble reads out of the same files stays. T4 (S4, and the words of S1–S2) completes the words:
 * nothing the user reads and no file name in the app still names the island or its pill, the file the pill
 * shared is the bubble's own, and what the switch and the bubble keep is still there. Source guards, like
 * `IslandOverlayTest`: the overlay windows only run on a phone, so a JVM test can only read the files that
 * build them.
 */
class IslandRemovalTest {
    private val root = "src/main/kotlin/com/kenai/android/"

    private fun read(path: String) = File(path).readText()

    private val model get() = read(root + "app/AppModel.kt")
    private val bubble get() = read(root + "ui/CircleOverlay.kt").substringAfter("class CircleOverlay")

    // ── S2: the bubble's permission, and every door that grants it. ─────────────────────────────────────

    @Test fun theManifestKeepsDeclaringTheOverlayPermissionTheBubbleNeeds() {
        // One declaration serves both windows, and only the paint is gone with the pill (D3): no migration, no revocation.
        assertTrue(
            "SYSTEM_ALERT_WINDOW is what lets Koda's bubble be drawn over other apps (S2)",
            read("src/main/AndroidManifest.xml").contains("android.permission.SYSTEM_ALERT_WINDOW"),
        )
    }

    @Test fun theBubbleStillReadsTheSystemPermissionItself() {
        // The bubble has no switch and no permission of its own: this single read is its only gate.
        assertTrue(bubble.contains("fun permitted(): Boolean = Settings.canDrawOverlays(context)"))
        assertTrue("and it refuses to add its window without it", bubble.contains("if (rows.isEmpty() || !permitted())"))
    }

    @Test fun thePermissionDoorAndTheSwitchInAjustesAreStillThere() {
        val activity = read(root + "MainActivity.kt")
        assertTrue("the door to Android's own screen for the permission", activity.contains("Settings.ACTION_MANAGE_OVERLAY_PERMISSION"))
        assertTrue("asked before it opens, so it only opens when it must", activity.contains("model.overlayPermitted()"))
        assertTrue("and re-read when the app comes back to the front", activity.contains("model.refreshOverlayPermission()"))
        val settings = read(root + "ui/SettingsScreens.kt")
        assertTrue("the Ajustes switch is still drawn", settings.contains("onOverlay"))
        assertTrue("and it shows what the app itself believes", settings.contains("model.overlayOn"))
    }

    // ── S1, first half: no pill in the model. ───────────────────────────────────────────────────────────

    @Test fun theModelNoLongerBuildsOrDrivesTheIslandPill() {
        assertFalse("the pill object is gone from the model", model.contains("IslandOverlay("))
        for (call in listOf("overlay.setActive(", "overlay.flash(", "overlay.isShowingRequest(", "overlay.hide(", "overlay.permitted()")) {
            assertFalse("$call went with the pill", model.contains(call))
        }
        assertFalse("the pill's import went with it", model.contains("import com.kenai.android.ui.IslandOverlay"))
        assertFalse("and its plan, whose only caller was the pill's setActive", model.contains("IslandPlan."))
    }

    @Test fun theOverlayPermissionTheAppAsksForIsTheBubblesOwn() {
        // Exactly one identifier changes hands (D8): the switch and the bubble's gate must ask the window that stays.
        val permitted = model.substringAfter("fun overlayPermitted()").substringBefore("val overlayOn")
        assertTrue("the door asks the bubble: $permitted", permitted.contains("circle.permitted()"))
        assertFalse("never the pill", permitted.contains("overlay.permitted()"))
        val refreshed = model.substringAfter("fun refreshOverlayPermission()").substringBefore("fun useOverlay")
        assertTrue("and so does what the switch shows", refreshed.contains("circle.permitted()"))
        val gate = model.substringAfter("private fun islandAllowed()").substringBefore("private fun glance(")
        assertTrue("the bubble's feed is gated by the bubble's own permission", gate.contains("circle.permitted()"))
    }

    // ── S2/S4: what the bubble needs is still wired, and nothing it shared was taken with the pill. ─────

    @Test fun theBubbleKeepsItsOnlyFeedAndTheSmallSurfacesKeepUpdating() {
        // refreshIsland() is the bubble's only feed AND the only pushGlance() caller for six events (risk of this unit).
        val refresh = model.substringAfter("private fun refreshIsland()").substringBefore("var wantAllow")
        assertTrue("the notification, the widgets and the tile follow every change", refresh.contains("pushGlance()"))
        assertTrue("the bubble is fed here and nowhere else", refresh.contains("circle.setPending("))
        assertTrue("and taken away when it may not show", refresh.contains("circle.hide()"))
        assertTrue("behind the shared gate", refresh.contains("!islandAllowed()"))
        assertTrue("so all pendings, questions included, can be drawn", refresh.contains("questions,"))
    }

    // ── S1, second half (T2): nothing draws the pill any more. ──────────────────────────────────────────

    @Test fun nothingDrawsTheIslandPillAnyMore() {
        // The one thing a JVM test can see is that the class that built the pill's window is not there to build it.
        val drawing = File("src/main/kotlin").walkTopDown().filter { it.extension == "kt" }
            .filter { Regex("""\bclass IslandOverlay\b""").containsMatchIn(it.readText()) }.map { it.name }.toList()
        assertEquals("no source draws the island over other apps", emptyList<String>(), drawing)
        assertFalse("not even the file that keeps Koda's bubble", read(root + "ui/CircleOverlay.kt").contains("class IslandOverlay("))
    }

    @Test fun theFourFilesThatOnlyThePillReadAreGone() {
        for (file in listOf("core/IslandPlan.kt", "core/IslandTimeline.kt", "core/IslandGeometry.kt", "core/IslandMotion.kt")) {
            assertFalse("$file had no reader left outside the pill", File(root + file).exists())
        }
    }

    @Test fun thePolicyLosesOnlyTheOneLineThePillAsked() {
        val policy = read(root + "core/OverlayPolicy.kt")
        assertFalse("shouldShow's only caller was IslandPlan.allowed", policy.contains("fun shouldShow"))
    }

    @Test fun theNoticeIsNeverQuietedByWhatNoLongerShowsTheRequest() {
        // The pill was the card on screen that let the request be quiet (O1); the bubble carries a count, never the request.
        assertTrue("the notice goes out loud", model.contains("approvalAlert(pillShown = false)"))
        assertFalse("and nothing else on screen silences it", model.contains("pillShown = true"))
    }

    // ── PRESERVE: what the bubble and the notices read out of the files the pill took with it (D2). ──────

    @Test fun theBubbleAndTheNoticesKeepEverythingThePillOnlyLookedLike() {
        val policy = read(root + "core/OverlayPolicy.kt")
        for (kept in listOf(
            "enum class ApprovalAlert", "fun approvalAlert(", "fun blocker(",
            "const val TAP_GUARD_MS", "fun tapAccepted(", "class OverlayChoice(", "interface WishStore",
        )) assertTrue("$kept stays: the switch, the notices or the bubble still read it", policy.contains(kept))
        val overlay = read(root + "ui/CircleOverlay.kt")
        assertTrue("Koda's bubble is the one window left", overlay.contains("class CircleOverlay("))
        assertTrue("its plan", read(root + "core/CirclePlan.kt").contains("object CirclePlan"))
        assertTrue("and the pendings it draws", read(root + "core/PendingPlan.kt").contains("object PendingPlan"))
        assertTrue("the bubble still reads the system permission itself", overlay.contains("fun permitted(): Boolean = Settings.canDrawOverlays(context)"))
    }

    // ── S4 and the words of S1–S2 (T4): nothing the user reads or reads by name is still the pill's. ─────

    /**
     * A word as a word, never as part of an identifier: `pillId`, `Pills`, `PillButton` and `PillKind` are the PC's
     * pill catalogue and stay (D6), and Spanish's «aislamiento» (isolation) is not an island.
     */
    private fun says(text: String, word: String) =
        Regex("""(?<![A-Za-z0-9_])${Regex.escape(word)}s?(?![A-Za-z0-9_])""", RegexOption.IGNORE_CASE).containsMatchIn(text)

    /** What the user reads: the two catalogues, and the words the app builds for the notices and the channel list. */
    private val copySources = listOf("../i18n/app-strings.json", "../i18n/app-strings.es.json", root + "core/Words.kt")

    @Test fun noCopyTheUserReadsNamesTheIslandOrThePillItDrew() {
        // The pill's copy and the sentences that promised it are gone (D8): the switch and the bubble are described as they are.
        for (path in copySources) {
            for (gone in listOf("island", "isla", "pill", "píldora")) {
                assertFalse("$path still says «$gone» to the user", says(read(path), gone))
            }
        }
    }

    @Test fun nothingStillNamesTheLogicThePillTookWithIt() {
        // Four files had no reader left outside the pill, and one word had none at all (KN-46 T4, correcting the document).
        val gone = listOf("IslandPlan", "IslandTimeline", "IslandGeometry", "IslandMotion", "island_answer_here")
        val everywhere = File("src/main").walkTopDown().filter { it.isFile }.toList() + File("../i18n").listFiles().orEmpty().toList()
        val stale = everywhere.flatMap { f -> gone.filter { f.readText().contains(it) }.map { "${f.name}: $it" } }.toList()
        assertEquals("the pill's logic and its dead word are gone from the app and its catalogues", emptyList<String>(), stale)
    }

    @Test fun theFileThatHeldTheIslandIsTheBubblesOwnNow() {
        // D9: a file named for the island would hold only Koda's bubble, so the file is renamed and every test follows it.
        assertFalse("the island's file name went with the island", File(root + "ui/" + "Island" + "Overlay.kt").exists())
        assertTrue("the bubble keeps a file of its own, named for it", File(root + "ui/CircleOverlay.kt").isFile)
        val stale = File("src/test/kotlin").walkTopDown()
            .filter { it.extension == "kt" && it.name != "IslandRemovalTest.kt" }
            .filter { it.readText().contains("ui/" + "Island" + "Overlay.kt") }.map { it.name }.toList()
        assertEquals("every test reads the bubble's file", emptyList<String>(), stale)
    }

    @Test fun theLogNamesTheBubbleAndNoLongerTheIsland() {
        assertTrue("the window logs under the name of what it draws", File(root + "ui/CircleOverlay.kt").readText().contains("const val TAG = \"KenaiBubble\""))
        val stale = File("src").walkTopDown().filter { it.isFile && it.extension == "kt" && it.name != "IslandRemovalTest.kt" }
            .filter { it.readText().contains("KenaiIsland") }.map { it.name }.toList()
        assertEquals("nothing logs under the island's name", emptyList<String>(), stale)
    }

    // ── PRESERVE (S2, S4): the words and the door the switch and the bubble keep. ──────────────────────

    @Test fun theWordsAndTheDoorTheBubbleKeepsAreStillThere() {
        // T4 deletes one word and rewords four: everything else the switch and the bubble read is untouched.
        val en = read("../i18n/app-strings.json")
        for (kept in listOf(
            "overlay_title", "overlay_allow", "msg_overlay_permission", "overlay_hint", "overlay_missing",
            "circle_cd", "circle_pending", "circle_position", "circle_back", "circle_previous",
            "circle_next", "circle_view", "circle_answer", "circle_foot", "circle_close",
        )) assertTrue("$kept stays: the switch or the bubble reads it", en.contains("\"$kept\""))
        // KN-46 T4, correcting the document: this key still has a reader — the bubble's question card. Its words never
        // named the island, so the key keeps its name and only `island_answer_here` (no reader left) dies.
        assertTrue("the question card still says where to answer", en.contains("\"island_answer_on_pc\""))
        assertTrue("and the bubble is what reads it", File(root + "ui/CircleOverlay.kt").readText().contains("R.string.island_answer_on_pc"))
        // S2's own greps still hit, in the files that matter.
        assertTrue("the declaration stays for the bubble", read("src/main/AndroidManifest.xml").contains("SYSTEM_ALERT_WINDOW"))
        assertTrue("the bubble still asks the system itself", File(root + "ui/CircleOverlay.kt").readText().contains("canDrawOverlays"))
        assertTrue("and the door in the app is still there", read(root + "MainActivity.kt").contains("ACTION_MANAGE_OVERLAY_PERMISSION"))
    }

    @Test fun theSwitchItsPreferenceAndItsGateSurviveTheRemoval() {
        // D3: the key and its meaning stay, so there is nothing to migrate and no cleanup code to write.
        assertTrue("the wish is still read from the same preference", model.contains("prefs.getBoolean(\"overlay\", false)"))
        assertTrue("saved when the user taps", model.contains("fun useOverlay(on: Boolean)"))
        assertTrue("the switch's model", model.contains("OverlayChoice("))
        assertTrue("and the one gate, unchanged, asks blocker", model.contains("OverlayPolicy.blocker(choice.wished"))
        assertTrue("with the link as its second reason", model.contains("\"not connected to a computer\""))
    }
}
