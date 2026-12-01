package com.kenai.android.core

import com.kenai.android.link.ApprovalRequest
import com.kenai.android.link.QuestionRequest
import kotlin.math.PI

/**
 * Koda's circle (KN-28): one round bubble with the whole total, one single list with every pending and one card per
 * pending. Pure: it decides what the bubble, the list and a card show and where each of their actions goes.
 *
 * Nothing here decides anything. Deny is the fingerprint the overlay hands to the app's own path (the one that already
 * denies), and Allow, answering a question and «Ver en Kenai» only open the app, behind its own screen lock (KN-04 S10).
 */
object CirclePlan {
    /** The one bubble: how many wait, the badge text, and whether the discreet pulse runs (never with nothing, never reduced). */
    data class Bubble(val count: Int, val badge: String, val pulses: Boolean)

    fun bubble(items: List<PendingPlan.Item>, reducedMotion: Boolean): Bubble {
        val rows = list(items)
        return Bubble(rows.size, badge(rows.size), pulses = rows.isNotEmpty() && !reducedMotion)
    }

    const val PULSE_PERIOD_MS = 2400L
    private const val PULSE_DEPTH = 0.06

    /** Scale of the bubble at [elapsedMs]: starts at 1.0, swells at most 6 % and returns. */
    fun pulseScale(elapsedMs: Long): Double {
        val phase = (elapsedMs % PULSE_PERIOD_MS).toDouble() / PULSE_PERIOD_MS
        return 1.0 + PULSE_DEPTH * (1 - kotlin.math.cos(2 * PI * phase)) / 2
    }

    fun badge(count: Int): String = if (count > 99) "99+" else count.toString()

    /** One row of the single list: which pending it is, and how much of the phone's 120 s it has left. */
    data class Row(val kind: PendingPlan.Kind, val fingerprint: String, val pillId: String, val agent: String, val leftMs: Long)

    /**
     * The single list: every pending, oldest first, in the order the requests arrive. There is no group and no second
     * bubble, and nothing is trimmed: a long list scrolls instead of hiding a pending.
     */
    fun list(items: List<PendingPlan.Item>): List<Row> =
        items.sortedBy { it.createdAtMs }.map { Row(it.kind, it.fingerprint, it.pillId, it.agent, it.leftMs) }

    /** The position line of a card («1 de 3»): one-based, out of the whole list. */
    data class Position(val shown: Int, val total: Int)

    fun position(index: Int, total: Int): Position = if (total <= 0) Position(0, 0) else Position(index + 1, total)

    /** The step to the pending above [index]; at the first it wraps to the last, so the arrows never dead-end. */
    fun previous(index: Int, total: Int): Int = step(index, total, -1)

    /** The step to the pending below [index]; at the last it wraps to the first. */
    fun next(index: Int, total: Int): Int = step(index, total, +1)

    private fun step(index: Int, total: Int, by: Int): Int = if (total <= 0) 0 else ((index + by) % total + total) % total

    /** What a card's non-deny action does: always through Kenai, never completed here. */
    sealed interface Handoff {
        data class Allow(val fingerprint: String) : Handoff
        data class Question(val pillId: String) : Handoff
        data object App : Handoff
    }

    /** One pending, opened from the list. [index] is where it sits in that list; [total] is the whole list. */
    sealed interface Card {
        val kind: PendingPlan.Kind
        val index: Int
        val total: Int
        val agent: String
        val leftMs: Long

        /** What «Ver en Kenai» does: the app, or that question. Never a decision. */
        val view: Handoff

        /** A permission: what it wants, in the app's own safe words, and ✕/✓. ✕ is [deny]; ✓ is [allow] and only opens Kenai. */
        data class Approval(
            override val index: Int,
            override val total: Int,
            override val agent: String,
            override val leftMs: Long,
            val fingerprint: String,
            /**
             * What the request is, as every surface seen without a deliberate tap says it ([SafeText.requestLabel]): the action and,
             * for a shell, the program alone. Null when the phone no longer holds the request. The exact command never leaves the
             * app's own «Show exact command» tap.
             */
            val label: String?,
            /** The fingerprint ✕ hands to the app's existing deny; null when there is nothing to deny here. */
            val deny: String?,
            /** [Handoff.Allow] when the whole request is on the phone, [Handoff.App] when it has to be answered elsewhere. */
            val allow: Handoff,
        ) : Card {
            override val kind: PendingPlan.Kind get() = PendingPlan.Kind.APPROVAL
            override val view: Handoff get() = Handoff.App
        }

        /** A question: the statement is shown whole (the card grows) and only its options scroll. Answering opens Kenai. */
        data class Question(
            override val index: Int,
            override val total: Int,
            override val agent: String,
            override val leftMs: Long,
            val pillId: String,
            val asked: List<Asked>,
        ) : Card {
            override val kind: PendingPlan.Kind get() = PendingPlan.Kind.QUESTION
            override val view: Handoff get() = Handoff.Question(pillId)
        }

        /** One asked question: [statement] grows with the card, [options] are what scrolls, [multiple] allows several. */
        data class Asked(val statement: String, val options: List<String>, val multiple: Boolean)
    }

    /** The card at [index] of the single list, or null when there is no such pending. */
    fun card(
        items: List<PendingPlan.Item>, approvals: List<ApprovalRequest>, questions: List<QuestionRequest>, index: Int,
    ): Card? {
        val rows = list(items)
        val row = rows.getOrNull(index) ?: return null
        return when (row.kind) {
            PendingPlan.Kind.APPROVAL -> {
                val held = approvals.firstOrNull { it.fingerprint == row.fingerprint }
                val whole = held != null && ApprovalSheetPlan.canAllowHere(held)
                Card.Approval(
                    index, rows.size, row.agent, row.leftMs, row.fingerprint,
                    label = held?.let { SafeText.requestLabel(it.tool, it.command) },
                    deny = held?.fingerprint,
                    allow = if (whole) Handoff.Allow(row.fingerprint) else Handoff.App,
                )
            }
            PendingPlan.Kind.QUESTION -> {
                val request = questions.firstOrNull { it.pillId == row.pillId }
                val asked = request?.questions.orEmpty().map { q ->
                    Card.Asked(q.question, q.options.map { it.label }, q.multiSelect)
                }
                Card.Question(index, rows.size, row.agent, row.leftMs, row.pillId, asked)
            }
        }
    }
}
