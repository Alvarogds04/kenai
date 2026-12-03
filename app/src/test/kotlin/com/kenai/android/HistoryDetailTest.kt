package com.kenai.android

import com.kenai.android.core.Decision
import com.kenai.android.core.DecisionLog
import com.kenai.android.core.DetailOutcome
import com.kenai.android.core.HistoryDetail
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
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
}
