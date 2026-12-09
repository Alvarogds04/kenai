package com.kenai.android

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards for how Koda's bubble over other apps is drawn (the window cannot be rendered in a JVM test, so these read the source). */
class IslandOverlayTest {
    private val src = File("src/main/kotlin/com/kenai/android/ui/IslandOverlay.kt").readText()

    // ── KN-28: Koda's circle.

    /** A piece of [CircleOverlay]'s drawing, between two of its own functions. */
    private fun circle(from: String, to: String) =
        src.substringAfter("class CircleOverlay").substringAfter(from).substringBefore(to)

    private val bubble = circle("private fun Bubble(", "private fun PendingList(")
    private val list = circle("private fun PendingList(", "private fun ApprovalCard(")
    private val approvalCard = circle("private fun ApprovalCard(", "private fun QuestionCard(")
    private val questionCard = circle("private fun QuestionCard(", "private fun Header(")
    private val header = circle("private fun Header(", "private class LifecycleHolder")

    @Test fun theCircleIsOneRoundBubbleCarryingTheWholeTotalOnAnAmberBadge() {
        assertTrue("one bubble, computed by the plan", bubble.contains("CirclePlan.bubble("))
        assertTrue("the whole total, never one bubble per request", bubble.contains("plan.badge"))
        assertTrue("round", bubble.contains("CircleShape"))
        assertTrue("the badge is amber: Koda's own waiting colour", src.contains("val amber = Color(KodaRole.SUN)"))
        assertTrue("and the badge's ink reads on amber", bubble.contains("color = onAmber") && bubble.contains("background(amber)"))
        assertTrue("the discreet pulse from the plan", bubble.contains("CirclePlan.pulseScale"))
        assertFalse("no stack of per-request panels any more", src.contains("MAX_ROWS"))
    }

    @Test fun tappingTheBubbleOpensTheSingleListAndChoosingARowOpensItsCard() {
        assertTrue(bubble.contains("tap(\"the bubble\")"))
        assertTrue("every pending is a row", list.contains("rows.forEach"))
        assertTrue("a row opens the card of its own pending", list.contains("tap(\"a pending\")"))
        assertTrue("a long list scrolls instead of hiding a pending", list.contains("verticalScroll("))
    }

    @Test fun theCardHeaderGoesBackToTheListWithThePositionAndTheArrows() {
        assertTrue(header.contains("R.string.circle_back"))
        assertTrue("«1 de 3»", header.contains("R.string.circle_position"))
        assertTrue(header.contains("R.string.circle_previous"))
        assertTrue(header.contains("R.string.circle_next"))
        assertTrue("up and down are the plan's steps, which wrap", header.contains("CirclePlan.previous(") && header.contains("CirclePlan.next("))
        assertTrue("the terminal icon is «Ver en Kenai»", header.contains("R.string.circle_view"))
    }

    @Test fun theApprovalCardSaysWhatItWantsAndOnlyHandsOff() {
        assertTrue("what it wants, in the app's safe words", approvalCard.contains("card.label"))
        assertFalse("the exact command never leaves the app's own reveal", src.contains(".command"))
        assertTrue("✕ denies through the app's existing path", approvalCard.contains("tap(\"Deny\")") && approvalCard.contains("onDeny(deny)"))
        assertTrue("✓ only opens Kenai", approvalCard.contains("tap(\"Allow\") { handoff("))
    }

    @Test fun theQuestionCardGrowsWithTheStatementAndOnlyTheOptionsScroll() {
        assertTrue(questionCard.contains("card.asked.forEach"))
        val statement = questionCard.substringAfter("Text(asked.statement").substringBefore(")")
        assertFalse("the statement is what the card grows with: it is never cut", statement.contains("maxLines"))
        assertTrue(
            "only the options scroll, inside a capped box",
            questionCard.contains("heightIn(max = OPTIONS_MAX_DP.dp)") && questionCard.contains("verticalScroll("),
        )
        assertTrue("answering opens Kenai, it is never sent from here", questionCard.contains("tap(\"an option\") { handoff(card.view) }"))
        assertFalse(questionCard.contains("onAnswer("))
    }

    @Test fun withoutTheOverlayPermissionTheCircleIsNeverDrawn() {
        val overlay = src.substringAfter("class CircleOverlay").substringBefore("private class LifecycleHolder")
        assertTrue("the bubble reads the system permission itself", overlay.contains("Settings.canDrawOverlays(context)"))
        assertTrue("and refuses to add its window without it", overlay.contains("!permitted()"))
        assertTrue("the window is only ever added from setPending", overlay.substringAfter("private fun add(").contains("wm.addView("))
    }

    @Test fun theCirclePlanAndTheOverlayNeverTouchTheDecisionPath() {
        for (path in listOf(
            "src/main/kotlin/com/kenai/android/core/CirclePlan.kt",
            "src/main/kotlin/com/kenai/android/ui/IslandOverlay.kt",
        )) {
            val text = File(path).readText()
            assertFalse("$path decides nothing", text.contains("decide("))
            assertFalse("$path answers nothing", text.contains("answerQuestion("))
            assertFalse("$path never builds a decision", text.contains("ApprovalDecision"))
        }
    }

    @Test fun theModelWiresTheCircleToTheExistingDoorsAndGivesItTheQuestions() {
        val model = File("src/main/kotlin/com/kenai/android/app/AppModel.kt").readText()
        val wiring = model.substringAfter("private val circle =").substringBefore("fun overlayPermitted")
        assertTrue(wiring.contains("onDeny = { decide(it, allow = false) }"))
        assertTrue(wiring.contains("onAllow = { notifier.openAllow(it) }"))
        assertTrue(wiring.contains("onAnswer = { notifier.openQuestion(it) }"))
        assertTrue(wiring.contains("onOpen = { notifier.openApp() }"))
        assertFalse("the circle never allows by itself", wiring.contains("allow = true"))
        val call = model.substringAfter("circle.setPending(").substringBefore("var wantAllow")
        assertTrue("the cards read the whole question, not only its id", call.contains("questions,"))
        assertTrue(
            "without the permission nothing is drawn, but the notices still go out",
            model.substringAfter("private fun refreshIsland(").substringBefore("circle.setPending(").let {
                it.indexOf("pushGlance()") in 0 until it.indexOf("islandAllowed()")
            },
        )
    }
}
