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
}
