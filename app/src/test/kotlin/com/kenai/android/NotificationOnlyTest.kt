package com.kenai.android

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-46 T3 (S3): «Los avisos, preguntas y permisos siguen llegando por la notificación normal, y «Permitir» abre la tarjeta».
 *
 * The notice already is the only path, and the cases that pin each kind of notice live in `NotificationsTest`: this class pins what
 * S3 hangs off that T1/T2 could have taken away without a red test — the model announcing a request through one constant with no
 * say from the bubble, the notice going out anyway while the bubble has the request on screen, the shade's «Permitir» landing on
 * the app's own card, O1's decision that the quiet slot and its parameter stay although nothing asks for them, and the sources no
 * longer claiming that the island or the pill is what shows the request.
 *
 * Source guards, like `IslandRemovalTest`: the notification and the overlay windows only run on a phone, so a JVM test can only read
 * the files that build them.
 */
class NotificationOnlyTest {
    private val root = "src/main/kotlin/com/kenai/android/"

    private fun read(path: String) = File(path).readText()

    private val model get() = read(root + "app/AppModel.kt")
    private val notifier get() = read(root + "app/Notifications.kt")

    /** One `override fun` of the model, up to the next one: the Android class only runs on a phone, so the body is read as text. */
    private fun body(name: String): String {
        val text = model
        val start = text.indexOf("override fun $name(")
        assertTrue("$name not found in AppModel", start >= 0)
        val end = text.indexOf("\n    override fun ", start + 1).let { if (it < 0) text.length else it }
        return text.substring(start, end)
    }

    // ── The request reaches the user as a loud notice, whatever the bubble is doing (O1 option a). ──────

    @Test fun theRequestIsAnnouncedWithOneConstantAlertThatTheBuzzShares() {
        val approval = body("onApproval")
        // One alert, computed once from a constant: nothing on screen picks it any more (KN-46 O1's reading of S3).
        assertEquals("one alert, and it is a constant", 1, Regex("""OverlayPolicy\.approvalAlert\(""").findAll(approval).count())
        assertTrue(approval.contains("val alert = OverlayPolicy.approvalAlert(pillShown = false)"))
        assertFalse("no request is ever quieted by what is on screen", approval.contains("pillShown = true"))
        // The very same value decides the notice and the buzz, so the two can never disagree.
        assertTrue("«the heads-up notification» is the channel it goes out on", approval.contains("notifier.showApproval(request, agentName(request.pillId), alert)"))
        assertTrue(approval.contains("buzzOnArrival(Arrival.APPROVAL, request.pillId, request.fingerprint, alert)"))
        // And the bubble has no say in it: not its gate, not its window, not the reasons it stays away, not the switch.
        for (state in listOf("islandAllowed()", "circle.", "OverlayPolicy.blocker(", "overlayWished", "overlayPermission", "inForeground")) {
            assertFalse("$state never decides whether the notice goes out", approval.contains(state))
        }
    }

    @Test fun aRequestIsAnnouncedEvenWhileTheBubbleHasItOnScreen() {
        val approval = body("onApproval")
        // The bubble is fed on the same arrival, and the notice is posted after it, at the lambda's own level: one guard only, the
        // posting rule (no pairing, no frame, no notice), so a bubble that is up cannot swallow the notice.
        val fed = approval.indexOf("refreshIsland()")
        val posted = approval.indexOf("notifier.showApproval(")
        assertTrue("the bubble is fed first and the notice follows", fed in 0 until posted)
        assertEquals(
            "nothing but the posting rule stands between the arrival and the notice",
            "            if (mayPost()) notifier.showApproval(request, agentName(request.pillId), alert)",
            approval.lines().first { it.contains("notifier.showApproval(") },
        )
    }

    // ── «Permitir» in the shade opens the app's own card; it decides nothing. ──────────────────────────

    @Test fun theAllowButtonInTheShadeLandsOnTheCardAndDecidesNothing() {
        // NotificationsTest pins the button's intent (open(fp, allow = true, id + 1)) and that no allow is sent from the shade;
        // this pins where that intent lands: the request's own card, where the command and Allow are drawn.
        val activity = read(root + "MainActivity.kt")
        val handle = activity.substringAfter("private fun handle(i: Intent?)").substringBefore("private fun openRequestCard(")
        val allowDoor = handle.substringAfter("when {")
        assertTrue("the door lands on that request's card: $allowDoor", allowDoor.contains("request != null -> openRequestCard(fp)"))
        for (bad in listOf("decide(", "approve(", "allow = true")) {
            assertFalse("the shade's «Permitir» never $bad: it opens the card", allowDoor.contains(bad))
        }
    }

    // ── PRESERVE: O1 keeps the quiet slot and its parameter, reachable from the tests only. ────────────

    @Test fun theQuietSlotAndItsParameterStayAlthoughNothingAsksForThem() {
        // Deleting the channel would change something the user can see in Android's own channel settings, and no story asked for it;
        // with the pill gone there is no caller, so the slot is reachable from the tests alone (OverlayPolicyTest).
        assertTrue("the channel the user may have configured is still created", notifier.contains("NotificationChannel(CH_APPROVAL_QUIET,"))
        assertTrue(notifier.contains("""const val CH_APPROVAL_QUIET = "approvals_quiet""""))
        assertTrue(
            "and the parameter it is chosen by is still there, loud by default",
            notifier.contains("alert: OverlayPolicy.ApprovalAlert = OverlayPolicy.ApprovalAlert.HEADS_UP"),
        )
        assertEquals("one place reads the quiet value, and it is the channel pick", 1, Regex("""ApprovalAlert\.QUIET""").findAll(notifier).count())
        val askers = File(root).walkTopDown().filter { it.extension == "kt" }
            .filter { it.name != "Notifications.kt" && it.name != "OverlayPolicy.kt" }
            .filter { it.readText().contains("ApprovalAlert.QUIET") }.map { it.name }.toList()
        assertEquals("no production path asks for the quiet channel", emptyList<String>(), askers)
    }

    // ── No source tells the reader any more that the island or the pill shows the request (S1 + S3). ──

    @Test fun noSourceStillSaysTheIslandOrThePillAnnouncesTheRequest() {
        // The behaviour was already the notice's; what T3 had to correct is what the sources said about it, so the claim is the guard.
        // Every phrase below told the reader that the pill or the island was what showed, announced or persisted the request, and
        // after KN-46 nothing does: the notice is the only path and the bubble carries a count.
        val stale = listOf(
            "the same door as the pill's",
            "while the pill is on screen",
            "the pill and the notification",
            "the pill are the alerts",
            "A request shown by the island",
            "card on the island",
            "The pill over other apps",
            "the pill works as",
            "the island or the widget",
            "tool labels of the island",
        )
        val hits = File("src/main/kotlin").walkTopDown().filter { it.extension == "kt" }.flatMap { file ->
            val text = file.readText()
            stale.filter { text.contains(it) }.map { "${file.name}: $it" }
        }.toList()
        assertEquals("the sources describe the notice, not a window that is gone", emptyList<String>(), hits)
    }
}
