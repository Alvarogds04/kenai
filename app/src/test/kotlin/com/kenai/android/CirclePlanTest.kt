package com.kenai.android

import com.kenai.android.core.CirclePlan
import com.kenai.android.core.PendingPlan
import com.kenai.android.core.SafeText
import com.kenai.android.link.ApprovalRequest
import com.kenai.android.link.AskedOption
import com.kenai.android.link.AskedQuestion
import com.kenai.android.link.QuestionRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Koda's circle after KN-28: one round bubble with the whole total, one single list with every pending and one card per
 * pending. The plan is pure and decides nothing: Deny is the fingerprint the overlay hands to the app's existing path, and
 * Allow, answers and «Ver en Kenai» are only a [CirclePlan.Handoff] into Kenai, behind its own lock (KN-04 S10).
 */
class CirclePlanTest {
    private fun item(kind: PendingPlan.Kind, fp: String, pill: String = "p1", at: Long = 0L, left: Long = 60_000) =
        PendingPlan.Item(kind, fp, pill, "agent-$pill", at, left)

    private fun approval(
        fp: String, truncated: Boolean = false, command: String = "rm -rf build/intermediates", pill: String = "p1",
    ) = ApprovalRequest(pill, fp, "Bash", command, 0L, truncated)

    private fun question(
        text: String = "¿Qué rama uso?", options: List<String> = listOf("main", "release/0.2"), multi: Boolean = false, pill: String = "p2",
    ) = QuestionRequest(pill, "q", listOf(AskedQuestion(text, options.map { AskedOption(it, "") }, multi)), 0L)

    // ── S1: one round bubble, the whole total on its badge, never a stack of one bubble per request. ──────────────

    @Test fun oneBubbleCarriesTheWholeTotalAndPulses() {
        val b = CirclePlan.bubble(listOf(item(PendingPlan.Kind.APPROVAL, "a"), item(PendingPlan.Kind.QUESTION, "q")), reducedMotion = false)
        assertEquals(2, b.count)
        assertEquals("2", b.badge)
        assertTrue(b.pulses)
    }

    @Test fun nothingPendingIsQuiet() {
        val b = CirclePlan.bubble(emptyList(), reducedMotion = false)
        assertEquals(0, b.count)
        assertFalse(b.pulses)
    }

    @Test fun reducedMotionKeepsTheTotalButNeverPulses() {
        val b = CirclePlan.bubble(listOf(item(PendingPlan.Kind.APPROVAL, "a")), reducedMotion = true)
        assertEquals(1, b.count)
        assertFalse(b.pulses)
    }

    @Test fun thePulseIsDiscreet() {
        val samples = (0..24).map { CirclePlan.pulseScale(it * 100L) }
        assertTrue(samples.all { it in 1.0..1.08 })
        assertEquals(1.0, CirclePlan.pulseScale(0), 1e-9)
        assertTrue(samples.max() > 1.02)
        assertEquals(CirclePlan.pulseScale(300), CirclePlan.pulseScale(300 + CirclePlan.PULSE_PERIOD_MS), 1e-9)
    }

    @Test fun theBadgeNeverGrowsPastNinetyNinePlus() {
        assertEquals("3", CirclePlan.badge(3))
        assertEquals("99+", CirclePlan.badge(120))
    }

    // ── S2: one single list with every pending, in the order the requests arrive. ────────────────────────────────

    @Test fun theSingleListHoldsEveryPendingOldestFirst() {
        val rows = CirclePlan.list(
            listOf(
                item(PendingPlan.Kind.QUESTION, "q", "p2", at = 300L),
                item(PendingPlan.Kind.APPROVAL, "b", "p1", at = 100L),
                item(PendingPlan.Kind.APPROVAL, "a", "p1", at = 200L),
            ),
        )
        assertEquals(listOf("b", "a", "q"), rows.map { it.fingerprint })
        assertEquals(listOf("p1", "p1", "p2"), rows.map { it.pillId })
    }

    @Test fun thereIsNoListWhenNothingWaits() {
        assertTrue(CirclePlan.list(emptyList()).isEmpty())
        assertNull(CirclePlan.card(emptyList(), emptyList(), emptyList(), 0))
    }

    @Test fun choosingARowOpensThatPendingsCard() {
        val items = listOf(item(PendingPlan.Kind.APPROVAL, "a", "p1", at = 1L), item(PendingPlan.Kind.QUESTION, "q", "p2", at = 2L))
        val first = CirclePlan.card(items, listOf(approval("a")), listOf(question()), index = 0)!!
        val second = CirclePlan.card(items, listOf(approval("a")), listOf(question()), index = 1)!!
        assertEquals(PendingPlan.Kind.APPROVAL, first.kind)
        assertEquals(0, first.index)
        assertEquals("agent-p1", first.agent)
        assertEquals(PendingPlan.Kind.QUESTION, second.kind)
        assertEquals(1, second.index)
        assertEquals("agent-p2", second.agent)
        assertEquals(2, first.total)
    }

    // ── S3: a permission card shows the whole request and offers ✕ and ✓; ✕ denies here, ✓ opens Kenai. ──────────

    @Test fun anApprovalCardSaysWhatItWantsAndDeniesHere() {
        val card = CirclePlan.card(
            listOf(item(PendingPlan.Kind.APPROVAL, "a")), listOf(approval("a")), emptyList(), index = 0,
        ) as CirclePlan.Card.Approval
        val label = SafeText.requestLabel("Bash", "rm -rf build/intermediates")
        assertEquals(label, card.label)
        assertFalse("the arguments stay behind the app's own reveal", label.contains("build/intermediates"))
        assertEquals("a", card.deny)
        assertEquals(CirclePlan.Handoff.Allow("a"), card.allow)
        assertEquals("the card's terminal opens Kenai, it never decides", CirclePlan.Handoff.App, card.view)
    }

    @Test fun anApprovalCutByTheComputerKeepsDenyButOnlyOpensKenai() {
        val card = CirclePlan.card(
            listOf(item(PendingPlan.Kind.APPROVAL, "a")), listOf(approval("a", truncated = true)), emptyList(), index = 0,
        ) as CirclePlan.Card.Approval
        assertEquals("a", card.deny)
        assertEquals(CirclePlan.Handoff.App, card.allow)
    }

    @Test fun anApprovalThePhoneNoLongerHoldsHasNothingToDeny() {
        val card = CirclePlan.card(
            listOf(item(PendingPlan.Kind.APPROVAL, "gone")), emptyList(), emptyList(), index = 0,
        ) as CirclePlan.Card.Approval
        assertNull(card.label)
        assertNull(card.deny)
        assertEquals(CirclePlan.Handoff.App, card.allow)
    }

    // ── S4: the card's header carries «1 de 3» and the up/down steps, which wrap at the ends. ────────────────────

    @Test fun thePositionReadsOneOfThreeAtBothEnds() {
        assertEquals(CirclePlan.Position(1, 3), CirclePlan.position(0, 3))
        assertEquals(CirclePlan.Position(3, 3), CirclePlan.position(2, 3))
        assertEquals(CirclePlan.Position(0, 0), CirclePlan.position(0, 0))
    }

    @Test fun theArrowsMoveAroundTheListWithoutWrappingOutOfIt() {
        assertEquals("up from the first goes to the last", 2, CirclePlan.previous(0, 3))
        assertEquals(0, CirclePlan.previous(1, 3))
        assertEquals("down from the last goes to the first", 0, CirclePlan.next(2, 3))
        assertEquals(2, CirclePlan.next(1, 3))
    }

    @Test fun aQuestionCardCarriesTheWholeStatementAndItsOptions() {
        val card = CirclePlan.card(
            listOf(item(PendingPlan.Kind.QUESTION, "q", "p2")), emptyList(), listOf(question(options = listOf("main", "release/0.2", "feat/x"), multi = true)),
            index = 0,
        ) as CirclePlan.Card.Question
        assertEquals(1, card.asked.size)
        assertEquals("¿Qué rama uso?", card.asked.single().statement)
        assertEquals(listOf("main", "release/0.2", "feat/x"), card.asked.single().options)
        assertTrue(card.asked.single().multiple)
        assertEquals(1, CirclePlan.position(card.index, card.total).shown)
        assertEquals(1, card.total)
    }

    @Test fun aQuestionThePhoneNoLongerHoldsStillHasItsCard() {
        val card = CirclePlan.card(
            listOf(item(PendingPlan.Kind.QUESTION, "q", "p2")), emptyList(), emptyList(), index = 0,
        ) as CirclePlan.Card.Question
        assertTrue(card.asked.isEmpty())
        assertEquals(CirclePlan.Handoff.Question("p2"), card.view)
    }

    // ── S4/S5: answering is never done here: the whole card only opens that question in Kenai. ──────────────────

    @Test fun aQuestionCardOnlyHandsOffToItsOwnQuestion() {
        val card = CirclePlan.card(
            listOf(item(PendingPlan.Kind.QUESTION, "q", "p2")), emptyList(), listOf(question()), index = 0,
        )!!
        assertEquals(CirclePlan.Handoff.Question("p2"), card.view)
        assertFalse("the card offers no decision of its own", card is CirclePlan.Card.Approval)
    }

    // ── S6: the plan never draws itself; the overlay only asks for a bubble when something waits. ───────────────

    @Test fun thePlanSaysNothingWhenNothingWaits() {
        assertEquals(0, CirclePlan.bubble(emptyList(), reducedMotion = false).count)
        assertNull(CirclePlan.card(emptyList(), emptyList(), emptyList(), 0))
    }
}
