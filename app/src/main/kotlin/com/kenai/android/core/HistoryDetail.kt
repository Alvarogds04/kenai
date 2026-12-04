package com.kenai.android.core

import com.kenai.android.core.DecisionLog.Companion.COMMAND_MAX
import java.time.ZoneId

/**
 * What the detail of one decision says about its result (KN-24 S2, artboard 27b): «permitido», «denegado», «elegido» or «vencido»,
 * and [UNKNOWN], the one it says when the phone no longer knows (S3). [stored] is the word the phone writes in its own row, on
 * purpose a word and not the enum's name or [ordinal], so a row outlives this list and can never be read as a different decision.
 */
enum class DetailOutcome(val stored: String) {
    ALLOWED("allowed"),
    DENIED("denied"),
    /** A question answered on the phone. Reserved here; nothing writes it yet (KN-24 decision 1). */
    CHOSEN("chosen"),
    EXPIRED("expired"),
    /** Also the word of a row the previous version wrote, which has no outcome at all: an empty [stored]. */
    UNKNOWN("");

    companion object {
        /** What a decision sent from this phone became: «permitido» when it allowed, «denegado» when it denied. */
        fun sent(allow: Boolean): DetailOutcome = if (allow) ALLOWED else DENIED

        /**
         * The outcome [stored] names, or [UNKNOWN] for anything that is not exactly one of those words: an absent field, a word this
         * version does not know, a half-written row. S3: the phone never guesses what was decided.
         */
        fun of(stored: String?): DetailOutcome = entries.firstOrNull { it.stored.isNotEmpty() && it.stored == stored } ?: UNKNOWN
    }
}

/**
 * Where one decision of the history sits (KN-24 T4): the millisecond it was written on, and which of the rows written in that very
 * millisecond it is, newest first. [atMs] alone is not an identity — two decisions can be made in the same millisecond — and the time
 * alone would open the first of them, showing the other one's request and outcome. Pure, so the same place is drawn as it is saved.
 */
data class DecisionSlot(val atMs: Long, val sameMs: Int) {
    /** The place, as the saved state carries it: no other version wrote this shape, so nothing is read back as a place by mistake. */
    fun stored(): String = "$atMs:$sameMs"

    companion object {
        /** The place of [d] in [decisions], or null when that log does not hold it (a caller passed a row from elsewhere). */
        fun of(decisions: List<Decision>, d: Decision): DecisionSlot? {
            val row = decisions.indexOfFirst { it == d }
            if (row < 0) return null
            // Rows written in the same millisecond stay in their own order: taking one out of the log never renumbers the others.
            val sameMs = decisions.take(row).count { it.atMs == d.atMs }
            return DecisionSlot(d.atMs, sameMs)
        }

        /**
         * The place [stored] wrote, or null for anything else: null, an empty string, the time alone as an older build saved it, a
         * negative or missing ordinal. A state this version cannot place shows the list, never a guess at a decision.
         */
        fun read(stored: String?): DecisionSlot? {
            val parts = stored?.split(":") ?: return null
            if (parts.size != 2) return null
            val atMs = parts[0].toLongOrNull() ?: return null
            val sameMs = parts[1].toIntOrNull() ?: return null
            if (atMs < 0 || sameMs < 0) return null
            return DecisionSlot(atMs, sameMs)
        }
    }
}

/**
 * The place the history list goes back to (KN-24 S4): the row it was showing, clamped to the rows that exist now, so a decision made
 * or the whole log cleared while the detail was open never asks the list for a row that is no longer there.
 */
object HistoryPlace {
    /**
     * The place to go back to, or **null when there is nothing to go back to yet**: [rows] is what the list has measured, and until
     * it has measured itself that count is 0. Answering «row 0» then asked the list to scroll to the top on its first frame, which
     * threw away the place it had been handed — the list came back at the top on every return, from a decision or from Settings
     * (KN-36 S3). Null says «leave the list alone», and the next measurement answers properly.
     */
    fun of(row: Int, rows: Int): Int? = if (rows <= 0) null else row.coerceIn(0, rows - 1)
}

/**
 * What the detail of one stored decision shows (KN-24 S2). Every field the phone may no longer hold is null, and the screen writes
 * «desconocido» there; no field is ever filled in with something that looks like a fact (S3).
 */
data class HistoryDetailPlan(
    /** Who asked, as the row kept it; null when the row has nothing to name, as after the agent's name was lost. */
    val agent: String?,
    /** «14:41» on the phone's own clock; null when the row has no time to place. */
    val hour: String?,
    /** The result: [DetailOutcome.UNKNOWN] for a row that has no word or one this version cannot place. */
    val outcome: DetailOutcome,
    /** The same text the request showed, cut if the phone stored only its start; null when there is none. */
    val request: String?,
)

/**
 * Turns one stored decision into what its detail draws (KN-24 S2, S3): who asked, at what time, what became of it, and the request
 * text the phone kept. Pure and total: it never reads the network, never asks the engine and never invents a value — whatever is
 * missing comes out as null (or [DetailOutcome.UNKNOWN]) for the screen to say as «desconocido».
 */
object HistoryDetail {
    fun of(d: Decision, zone: ZoneId = ZoneId.systemDefault()): HistoryDetailPlan = HistoryDetailPlan(
        agent = d.agent.trim().ifEmpty { null },
        // No time at all (0, or a row cut before its time was written) is said as unknown, never as an hour it did not have.
        hour = if (d.atMs > 0) DecisionOutcomes.clock(d.atMs, zone) else null,
        outcome = d.outcome,
        request = start(d.command).ifEmpty { null },
    )

    /** The start of the request the phone kept, and never more than it stored. */
    private fun start(text: String) = text.trim().take(COMMAND_MAX)

    /**
     * The decision [slot] names, read from the log again (KN-24 S1, T4), or null when it is no longer there: the history was cleared,
     * newer decisions pushed it out, or the saved state is not a place at all. The detail is never drawn from a selection the phone
     * does not hold, and never from its neighbour at the same millisecond.
     */
    fun select(decisions: List<Decision>, slot: DecisionSlot?): Decision? {
        val place = slot ?: return null
        return decisions.filter { it.atMs == place.atMs }.getOrNull(place.sameMs)
    }
}
