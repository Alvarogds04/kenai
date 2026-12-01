package com.kenai.android

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards for how the island over other apps is drawn (the window cannot be rendered in a JVM test, so these read the source). */
class IslandOverlayTest {
    private val src = File("src/main/kotlin/com/kenai/android/ui/IslandOverlay.kt").readText()

    @Test fun theRequestCardNamesTheActionAndNeverShowsTheCommand() {
        val card = src.substringAfter("private fun RequestCard").substringBefore("A window outside any activity")
        assertTrue(card.contains("R.string.approval_wants"))
        assertFalse(card.contains("Monospace") || card.contains(".command") || card.contains("s.text,"))
        assertTrue("Allow keeps its lock note", card.contains("R.string.approval_hint"))
    }

    @Test fun everyTapStillGoesThroughTheEarlyTapGuard() {
        for (what in listOf("tap(\"Deny\")", "tap(\"Allow\")", "tap(\"the request header\")", "tap(\"the result card\")", "tap(\"the working strip\")", "tap(\"the question card\")")) {
            assertTrue(what, src.contains(what))
        }
    }

    @Test fun aQuestionThePhoneHoldsOpensThatQuestionAndTheIslandNeverAnswersIt() {
        // Live finding: the question card's whole row opened a bare MainActivity, so the question never showed. A question whose frame
        // is on the phone now opens THAT question — the same door as «Responder» on its notification — and nothing else changes.
        assertTrue("its own callback, next to Allow, Deny and open", src.contains("private val onAnswer: (pillId: String) -> Unit"))
        val card = src.substringAfter("private fun ResultCard").substringBefore("private fun RequestCard")
        assertTrue(card.contains("s.kind == IslandSpec.Kind.QUESTION && s.canAnswerHere"))
        assertTrue(card.contains("tap(\"the question card\") { onAnswer(s.pillId) }"))
        assertTrue("a question with no frame here keeps opening the app", card.contains("tap(\"the result card\") { onOpen() }"))
        // S10/S9: the island only opens the question. The answer stays behind the app's screen lock, and it launches nothing.
        assertFalse("nothing is decided from the island", src.contains("decide("))
        assertFalse("no answer is sent from here", src.contains("answerQuestion(") || src.contains("?.answer("))
    }

    @Test fun theQuestionCardSaysWhereTheAnswerGoes() {
        val card = src.substringAfter("private fun ResultCard").substringBefore("private fun RequestCard")
        assertTrue("answerable here: it says so", card.contains("R.string.island_answer_here"))
        assertTrue("no frame for it: the old line stays", card.contains("R.string.island_answer_on_pc"))
        assertTrue("a notice of another kind still shows the agent's own text", card.contains("s.text"))
    }

    @Test fun theRequestCardStillRoutesAllowAndDenyAndNeverDecides() {
        val card = src.substringAfter("private fun RequestCard").substringBefore("A window outside any activity")
        assertTrue(card.contains("tap(\"Allow\") { onAllow(fingerprint) }"))
        assertTrue(card.contains("tap(\"Deny\") { onDeny(fingerprint) }"))
        assertFalse("the island never decides by itself", card.contains("decide("))
    }

    @Test fun theQuestionCardCopySaysWhereTheAnswerGoes() {
        fun strings(path: String) =
            Regex("""<string name="(\w+)">(.*?)</string>""").findAll(File(path).readText()).associate { it.groupValues[1] to it.groupValues[2] }
        val en = strings("src/main/res/values/strings.xml")
        val es = strings("src/main/res/values-es/strings.xml")
        // A question the phone holds: tapped here, answered behind the app's lock (never from the island).
        assertEquals("Tap to answer", en["island_answer_here"])
        assertEquals("Tocá para responder", es["island_answer_here"])
        // No frame for it on this phone: the old line stays, so nobody is sent to a question that is not here.
        assertEquals("Tap to open Kenai, or answer on your computer", en["island_answer_on_pc"])
        assertEquals("Tocá para abrir Kenai, o respondé en tu computadora", es["island_answer_on_pc"])
    }

    // ── KN-28: Koda's circle. One round bubble with the whole total, one single list, one card per pending. ──────────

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
        val call = model.substringAfter("circle.setPending(").substringBefore("overlay.setActive")
        assertTrue("the cards read the whole question, not only its id", call.contains("questions,"))
        assertTrue(
            "without the permission nothing is drawn, but the notices still go out",
            model.substringAfter("private fun refreshIsland(").substringBefore("overlay.setActive").let {
                it.indexOf("pushGlance()") in 0 until it.indexOf("islandAllowed()")
            },
        )
    }

    @Test fun theModelWiresTheQuestionTapToTheNotificationsOwnQuestionRoute() {
        val model = File("src/main/kotlin/com/kenai/android/app/AppModel.kt").readText()
        val wiring = model.substringAfter("private val overlay = IslandOverlay(").substringBefore("fun overlayPermitted")
        assertTrue(wiring.contains("onAllow = { notifier.openAllow(it) }"))
        assertTrue(wiring.contains("onDeny = { decide(it, allow = false) }"))
        assertTrue(wiring.contains("onOpen = { notifier.openApp() }"))
        assertTrue("the question opens that question, through the notification's own door", wiring.contains("onAnswer = { notifier.openQuestion(it) }"))
        assertFalse("no allow is ever wired from the island", wiring.contains("allow = true"))
        assertTrue(
            "what the island draws knows which questions the phone holds",
            model.substringAfter("private fun refreshIsland(").substringBefore("var wantAllow")
                .contains("questions = questions.map { it.pillId }.toSet()"),
        )
    }
}
