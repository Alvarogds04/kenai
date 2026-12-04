package com.kenai.android

import com.kenai.android.core.Decision
import com.kenai.android.core.DecisionLog
import com.kenai.android.core.DecisionSlot
import com.kenai.android.core.DetailOutcome
import com.kenai.android.core.HistoryDetail
import com.kenai.android.core.HistoryPlace
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Guards KN-24 S2 and S3 for the detail of one stored decision: it shows who asked, when, what became of it and the text the
 * request showed, and whatever the phone no longer holds is said as unknown — never filled in with something that looks like a
 * fact. Pure, so everything the detail can say is here.
 */
class HistoryDetailTest {
    private val utc = ZoneOffset.UTC

    private fun at(iso: String) = Instant.parse(iso).toEpochMilli()

    private fun decision(
        agent: String = "Claude Code",
        command: String = "Ejecutar un comando · npm",
        allowed: Boolean = true,
        atMs: Long = at("2026-10-09T14:41:00Z"),
        outcome: DetailOutcome = DetailOutcome.ALLOWED,
    ) = Decision(agent, "Bash", command, allowed, atMs, outcome)

    @Test fun eachOutcomeWordIsTheOneThePhoneStored() {
        assertEquals(DetailOutcome.ALLOWED, DetailOutcome.of("allowed"))
        assertEquals(DetailOutcome.DENIED, DetailOutcome.of("denied"))
        assertEquals(DetailOutcome.CHOSEN, DetailOutcome.of("chosen"))
        assertEquals(DetailOutcome.EXPIRED, DetailOutcome.of("expired"))
        for (word in DetailOutcome.entries) assertEquals(word, DetailOutcome.of(word.stored))
    }

    @Test fun aDecisionSentFromThisPhoneIsAllowedOrDenied() {
        assertEquals(DetailOutcome.ALLOWED, DetailOutcome.sent(true))
        assertEquals(DetailOutcome.DENIED, DetailOutcome.sent(false))
    }

    @Test fun nothingThePhoneCannotPlaceEverLooksLikeADecision() {
        // A row of the previous version has no word at all, and S3 says the phone does not guess what was decided.
        for (word in listOf(null, "", " ", "sending", "failed", "permitido", "ALLOWED", "allowed ", "unknown", "1", "0")) {
            assertEquals("«$word»", DetailOutcome.UNKNOWN, DetailOutcome.of(word))
        }
    }

    @Test fun theDetailSaysWhoAskedWhenWhatBecameOfItAndTheRequestText() {
        val plan = HistoryDetail.of(decision(), utc)
        assertEquals("Claude Code", plan.agent)
        assertEquals("14:41", plan.hour)
        assertEquals(DetailOutcome.ALLOWED, plan.outcome)
        assertEquals("Ejecutar un comando · npm", plan.request)
    }

    @Test fun aLongRequestShowsOnlyTheStartThePhoneKept() {
        val stored = "x".repeat(DecisionLog.COMMAND_MAX)
        assertEquals(stored, HistoryDetail.of(decision(command = stored), utc).request)
        // The log never stores more than that; a row that somehow carries more still never shows more.
        assertEquals(DecisionLog.COMMAND_MAX, HistoryDetail.of(decision(command = "y".repeat(500)), utc).request?.length)
    }

    @Test fun aDecisionWhoseRequestTextIsGoneSaysUnknownInsteadOfInventingIt() {
        for (command in listOf("", "   ", "\n")) assertNull(HistoryDetail.of(decision(command = command), utc).request)
    }

    @Test fun aDecisionWhoseAgentIsGoneSaysUnknownInsteadOfInventingIt() {
        for (agent in listOf("", "  ")) assertNull(HistoryDetail.of(decision(agent = agent), utc).agent)
    }

    @Test fun aRowWithNoTimeToPlaceHasNoHourRatherThanOneOClockInTheMorning() {
        assertNull(HistoryDetail.of(decision(atMs = 0), utc).hour)
        assertNull(HistoryDetail.of(decision(atMs = -1), utc).hour)
    }

    @Test fun aRowThatSaysNothingInventsNoFieldAtAll() {
        val plan = HistoryDetail.of(Decision("", "Bash", "", false, 0, DetailOutcome.UNKNOWN), utc)
        assertNull(plan.agent)
        assertNull(plan.hour)
        assertNull(plan.request)
        assertEquals(DetailOutcome.UNKNOWN, plan.outcome)
    }

    @Test fun theHourCrossesThePhoneZoneAndNeverTheStoredOne() {
        // The same decision reads 14:41 in UTC and 16:41 two hours east: the row keeps the instant, the detail the phone's clock.
        val d = decision()
        assertEquals("14:41", HistoryDetail.of(d, utc).hour)
        assertEquals("16:41", HistoryDetail.of(d, ZoneOffset.ofHours(2)).hour)
    }

    // KN-24 T4, native review R1-001 / R2-001 / R3-001: a wall-clock millisecond is not unique. The detail is identified by the
    // time plus which of the rows that share it, never by the time alone, which would open the first one's request and outcome.

    @Test fun twoDecisionsInTheSameMillisecondOpenTheirOwnDetail() {
        val allowed = decision(command = "Ejecutar un comando · npm", allowed = true, outcome = DetailOutcome.ALLOWED)
        val denied = decision(command = "Leer un archivo · .env", allowed = false, outcome = DetailOutcome.DENIED)
        val log = listOf(denied, allowed) // newest first, as the phone keeps them
        assertEquals("the two rows do share the millisecond", 2, log.count { it.atMs == allowed.atMs })
        assertEquals(DecisionSlot(allowed.atMs, 0), DecisionSlot.of(log, denied))
        assertEquals(DecisionSlot(allowed.atMs, 1), DecisionSlot.of(log, allowed))
        assertNotEquals("two decisions are two places", DecisionSlot.of(log, denied), DecisionSlot.of(log, allowed))
        // The time alone would show the denied one's request as if it were the allowed one's: the misattribution this fixes.
        assertEquals("the denied decision opens its own", DetailOutcome.DENIED, HistoryDetail.of(HistoryDetail.select(log, DecisionSlot.of(log, denied))!!, utc).outcome)
        val plan = HistoryDetail.of(HistoryDetail.select(log, DecisionSlot.of(log, allowed))!!, utc)
        assertEquals("Ejecutar un comando · npm", plan.request)
        assertEquals(DetailOutcome.ALLOWED, plan.outcome)
    }

    @Test fun aSelectionWhoseRowLeftShowsNothingRatherThanItsNeighbour() {
        val allowed = decision(command = "uno")
        val denied = decision(command = "dos", allowed = false, outcome = DetailOutcome.DENIED)
        val slot = DecisionSlot.of(listOf(denied, allowed), allowed)
        // The row was pushed out of the log, or the history was cleared meanwhile: never the row that took its place.
        assertNull(HistoryDetail.select(listOf(denied), slot))
        assertNull(HistoryDetail.select(emptyList(), slot))
        assertNull("no selection at all is the list", HistoryDetail.select(listOf(denied, allowed), null))
    }

    @Test fun aDecisionThatIsNotInTheLogHasNoPlaceInIt() {
        assertNull(DecisionSlot.of(listOf(decision()), decision(command = "otra")))
        assertNull(DecisionSlot.of(emptyList(), decision()))
    }

    @Test fun thePlaceOfADecisionCrossesTheSavedStateLikeTheTimeAloneUsedTo() {
        val slot = DecisionSlot(at("2026-10-09T14:41:00Z"), 1)
        assertEquals(slot, DecisionSlot.read(slot.stored()))
        assertEquals(DecisionSlot(0, 0), DecisionSlot.read(DecisionSlot(0, 0).stored()))
        // What an older build saved (the time alone), and anything broken, is not a place: the list shows, never a guess.
        for (saved in listOf(null, "", " ", "1750", "1750:", ":0", "-1:0", "1750:-1", "1750:x", "x:0", "1750:0:1")) {
            assertNull("«$saved»", DecisionSlot.read(saved))
        }
    }

    @Test fun theListGoesBackToARowThatStillExists() {
        assertEquals("a row that is still there keeps its place", 3, HistoryPlace.of(3, 5))
        assertEquals("the log shrank: the last row that exists", 4, HistoryPlace.of(12, 5))
        assertEquals("and never before the first row", 0, HistoryPlace.of(-4, 5))
        // KN-36 S3: a list that has not measured itself yet (0 rows counted) has no place to go back to, so nothing moves it.
        // Clamping that to row 0 threw the row away and the list came back at the top on every return, from the detail or from
        // Settings — which is also why the place it had been handed was never really kept.
        assertNull("nothing measured yet is not the first row", HistoryPlace.of(12, 0))
        assertNull(HistoryPlace.of(0, 0))
    }
}
