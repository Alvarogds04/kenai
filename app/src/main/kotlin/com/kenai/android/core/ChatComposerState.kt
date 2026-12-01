package com.kenai.android.core

/**
 * What the composer remembers while the user moves around (KN-15 T4): one unsent draft per conversation, and the text a
 * failed turn would resend. Pure; nothing is sent from here: a retry goes through the same `chatSend` as any message.
 */
class ChatDrafts(private val max: Int = DEFAULT_MAX) {
    companion object {
        /** How many conversations keep a draft; the oldest go first. */
        const val DEFAULT_MAX = 50

        /**
         * How far past the backend's limit the composer lets the text grow. Cutting at the limit would drop the user's words
         * silently; a little more lets them see the "too long" note and trim it themselves.
         */
        const val OVERFLOW = 200

        /** Rebuilds the drafts from [save]'s list; a list that does not make pairs keeps only the whole pairs. */
        fun restore(saved: List<String>, max: Int = DEFAULT_MAX): ChatDrafts = ChatDrafts(max).also { d ->
            for (i in 0 until saved.size / 2) d.set(saved[2 * i], saved[2 * i + 1])
        }
    }

    /** Every draft, oldest first, as a flat list of key, text, key, text... — what the saveable state of a rotation or a
     *  process death can hold. The key of the 0.1 single chat is the empty string. */
    fun save(): List<String> = drafts.flatMap { (k, v) -> listOf(k, v) }

    private val drafts = LinkedHashMap<String, String>()

    /** The draft of conversation [id] (null is the 0.1 single chat); empty when there is none. */
    fun get(id: String?): String = drafts[id.orEmpty()].orEmpty()

    /** Keeps [text] for [id]; an empty draft is forgotten. The oldest ones go when there are more than [max]. */
    fun set(id: String?, text: String) {
        val key = id.orEmpty()
        drafts.remove(key)
        if (text.isNotEmpty()) drafts[key] = text
        while (drafts.size > max) drafts.remove(drafts.keys.first())
    }
}

object ChatRetry {
    /**
     * The text to resend when the LAST turn failed or was stopped: the user message right before the failed answer.
     * Null when the last message is not a failed answer, or nothing came before it. A retry is a new turn with the
     * same text (the engine decides what it does with the old one), never a rewrite of the old one.
     */
    fun textFor(messages: List<ChatMessage>): String? {
        val last = messages.lastOrNull() ?: return null
        if (last.role != ChatRole.ASSISTANT || last.status != ChatStatus.FAILED) return null
        val before = messages.getOrNull(messages.size - 2) ?: return null
        return before.text.takeIf { before.role == ChatRole.USER && it.isNotBlank() }
    }
}

/** KN-15 T5: regenerate and edit are NOT in the protocol (no frame rewrites a turn), so the client only offers new turns. */
object ChatAgain {
    /** "Ask again": the text of the user message before the LAST finished answer, resent as a new turn. Null otherwise. */
    fun textFor(messages: List<ChatMessage>): String? {
        val last = messages.lastOrNull() ?: return null
        if (last.role != ChatRole.ASSISTANT || last.status != ChatStatus.DONE || last.text.isBlank()) return null
        val before = messages.getOrNull(messages.size - 2) ?: return null
        return before.text.takeIf { before.role == ChatRole.USER && it.isNotBlank() }
    }

    /** "Edit": any user message can be loaded into the composer; sending it is a new turn, the old one stays in the history. */
    fun editable(m: ChatMessage): Boolean = m.role == ChatRole.USER && m.text.isNotBlank()

    /** The composer after "Edit": a blank draft becomes the message; a draft being typed is kept and the message is added below it. */
    fun editDraft(current: String, m: ChatMessage): String = when {
        current.isBlank() -> m.text
        current.trim() == m.text.trim() -> current
        else -> current.trimEnd() + "\n" + m.text
    }
}

/** What one row of the message list offers besides its text (KN-15): decided here, drawn by the screen. */
data class ChatRowPlan(val askAgain: String?, val retry: String?, val edit: Boolean) {
    companion object {
        /** Retry and ask again exist only on the last message of the list, and nothing is offered when sending is not possible. */
        fun of(m: ChatMessage, messages: List<ChatMessage>, canSend: Boolean): ChatRowPlan {
            if (!canSend) return ChatRowPlan(null, null, false)
            val last = m.id == messages.lastOrNull()?.id
            // A failed answer retries and a finished one asks again: the two never hold at once.
            return ChatRowPlan(
                askAgain = if (last) ChatAgain.textFor(messages) else null,
                retry = if (last) ChatRetry.textFor(messages) else null,
                edit = ChatAgain.editable(m),
            )
        }
    }
}

/**
 * The one composer (KN-20 S1): the field, the circle that sends and the Stop that replaces it, drawn once for every state of
 * the Chat. Which of them answers, what the field hints and what it says underneath is decided here and nowhere else, so the
 * ready chat, the offline copy, the engine-down copy and a cached conversation cannot drift apart again.
 *
 * Pure: the screen only maps [ComposerHint] and [ComposerNote] to words. The rule reads the tab's own state instead of a
 * second hand-written "can this phone write" condition, so there is one answer to that question in the app.
 */
object ChatComposer {
    /** What the one composer shows in [state]. [limit] is the backend's; [refusal] is why the last send did not go out. */
    fun plan(
        state: ChatTabState, busy: Boolean, draft: String, limit: Int, refusal: ChatSession.Refusal? = null,
    ): ComposerPlan {
        // Exhaustive on purpose: a new state has to say what the composer does there instead of growing a copy of its own.
        val ready = when (state) {
            ChatTabState.READY -> true
            ChatTabState.NOT_PAIRED, ChatTabState.NOT_CONNECTED, ChatTabState.CHAT_OFF, ChatTabState.NO_MODELS -> false
        }
        val length = draft.trim().length
        return ComposerPlan(
            fieldEnabled = ready,
            // Stop is offered whenever an answer is running, even if the link just went down: cancelling is still the useful thing.
            stop = busy,
            send = ready && !busy && length in 1..limit,
            // The hint never varies by state: what a state cannot do is said above the conversation, in its own words.
            hint = when (state) {
                ChatTabState.NOT_PAIRED, ChatTabState.NOT_CONNECTED, ChatTabState.CHAT_OFF,
                ChatTabState.NO_MODELS, ChatTabState.READY,
                -> ComposerHint.ASK
            },
            note = when {
                // Too long wins over a pending refusal: the text in front of the user is the thing to fix.
                refusal == ChatSession.Refusal.TOO_LONG || length > limit -> ComposerNote.TOO_LONG
                refusal == ChatSession.Refusal.NO_MODEL -> ComposerNote.NO_MODEL
                refusal == ChatSession.Refusal.BUSY -> ComposerNote.BUSY
                refusal == ChatSession.Refusal.OFFLINE -> ComposerNote.OFFLINE
                // Getting close to the limit is said with the numbers, not as an error. An empty send is never a note.
                length > limit * 9 / 10 -> ComposerNote.COUNT
                else -> null
            },
        )
    }

    /**
     * The draft the field keeps: it grows [ChatDrafts.OVERFLOW] past the backend's [limit] instead of being cut at it, so the
     * user reads the "too long" note and trims their own words rather than losing them silently.
     */
    fun accepted(draft: String, limit: Int): String = draft.take(limit + ChatDrafts.OVERFLOW)

    /**
     * The draft after asking to send: only a turn that really started empties it. A refusal — the link went down, no model,
     * too long, busy — keeps every word that was typed, waiting for the link to come back.
     */
    fun draftAfterSend(draft: String, sent: Boolean): String = if (sent) "" else draft
}

/** What the one composer shows in a state: whether the field and the circle answer, whether Stop stands in for the circle, what
 *  the field hints while empty, and what is said underneath it (null: nothing). */
data class ComposerPlan(
    val fieldEnabled: Boolean,
    val stop: Boolean,
    val send: Boolean,
    val hint: ComposerHint,
    val note: ComposerNote?,
)

/** What the empty field hints. One value by rule: no state rewrites it, which is how the copies drifted apart before. */
enum class ComposerHint { ASK }

/** The one sentence under the composer, in the order the user can act on it. */
enum class ComposerNote { TOO_LONG, NO_MODEL, BUSY, OFFLINE, COUNT }
