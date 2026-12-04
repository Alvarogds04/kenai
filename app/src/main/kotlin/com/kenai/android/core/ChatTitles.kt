package com.kenai.android.core

/**
 * The titles this phone gives its conversations (KN-20 S3, artboard 10).
 *
 * Renaming is local only, and that is a decision, not a shortcut: the link has `chatDelete` (`link/Protocol.kt`) and **no
 * rename frame**, so a new title is never sent, nothing is invented on the wire to carry one, and the engine keeps the
 * title it gave the conversation. What is drawn instead is [of]: this phone's title where the user gave one, the engine's
 * own everywhere else.
 *
 * **A title belongs to one computer.** The engine's conversation ids restart with every computer it runs on (its own store
 * begins again at `c0`), so a title keyed by id alone would be drawn on another computer's `c0` and lost by the first
 * clean-up that saw a shorter list. Every override is therefore kept under the pairing's identity ([ChatTitles.DEMO] for the
 * demo, which is not a computer and has no certificate to name it): unpairing and pairing the same computer again finds its
 * names, another computer never sees them, and switching back shows them again.
 *
 * Pure data. What a title is — one line, trimmed, capped, and empty meaning «no title of mine, show the engine's» — is
 * decided here, as is the bound on how many a computer may carry; the whole store is one string in [UserSettings] next to
 * the other choices, and the ui only paints it.
 */
data class ChatTitles(private val byPairing: Map<String, Map<String, String>> = emptyMap()) {
    /** The title to draw: this phone's own for that computer when it has one, else the one the engine sent. */
    fun of(pairing: String?, id: String, engineTitle: String): String =
        pairing?.let { byPairing[it]?.get(id) } ?: engineTitle

    /**
     * The list as the drawer draws and searches it: this phone's titles for [pairing] laid over the engine's. The overlay is
     * applied before [ChatSearch] indexes the rows, so a conversation is found by the title the user reads and not by a title
     * the phone has replaced (KN-20 S3).
     */
    fun applied(pairing: String?, items: List<ChatConversationOption>): List<ChatConversationOption> {
        val mine = pairing?.let { byPairing[it] } ?: return items
        if (mine.isEmpty()) return items
        return items.map { c -> mine[c.id]?.let { c.copy(title = it) } ?: c }
    }

    /**
     * [id] renamed to [raw] on [pairing]: one line, trimmed and capped. A **blank** title removes the override instead of
     * storing an empty one. Committing a title equal to [shown] — the one on screen when the field was opened — changes
     * nothing at all: the store comes back as it is, so it neither freezes the engine's current title as a name of this
     * phone's (m6) nor removes a name that was already there. Nothing is kept without a computer to belong to ([pairing]
     * null), because the id would then mean nothing.
     *
     * A rename counts as the newest use of that title, so a computer that has reached [MAX_PER_PAIRING] forgets the one it
     * has not renamed for longest — not the one it just renamed.
     *
     * [shown] is the title the user was reading: the phone's own where it had one, the engine's otherwise.
     */
    fun renamed(pairing: String?, id: String, raw: String, shown: String): ChatTitles {
        if (pairing == null) return this
        val clean = clean(raw) ?: return without(pairing, id)
        // [shown] goes through the same rule as the draft (KN-36 S4): the field opens with the capped title, so an engine title
        // longer than [MAX_TITLE] is confirmed as the draft it was opened with — no change at all, and never a truncated override.
        if (clean == clean(shown)) return this
        val mine = LinkedHashMap(byPairing[pairing].orEmpty())
        mine.remove(id)
        mine[id] = clean
        val all = LinkedHashMap(byPairing)
        all[pairing] = capped(mine)
        return ChatTitles(all)
    }

    /** This phone has no title of its own for [id] on [pairing] any more: the engine's shows again. */
    fun without(pairing: String?, id: String): ChatTitles {
        if (pairing == null) return this
        val mine = byPairing[pairing] ?: return this
        if (!mine.containsKey(id)) return this
        val kept = LinkedHashMap(mine).apply { remove(id) }
        val all = LinkedHashMap(byPairing)
        if (kept.isEmpty()) all.remove(pairing) else all[pairing] = kept
        return ChatTitles(all)
    }

    /** Nothing was renamed on any computer: the drawer then shows the engine's titles and writes nothing. */
    fun isEmpty(): Boolean = byPairing.isEmpty()

    /**
     * The store as the one string [UserSettings] keeps: one row per title, `pairing`, `id` and `title` separated by characters
     * no title can hold ([clean] replaces them), so a title may carry any word, quote or comma.
     */
    fun encode(): String = byPairing.entries.flatMap { (pairing, titles) ->
        titles.map { (id, title) -> pairing + COL + id + COL + title }
    }.joinToString(ROW.toString())

    companion object {
        /** A title is one line, not a paragraph: the drawer's field and the stored title respect the same cap. */
        const val MAX_TITLE = 60

        /**
         * How many titles one computer may carry. The store must be bounded and a list that no longer names an id proves
         * nothing (so nothing is dropped by a list), which would otherwise let it grow for ever.
         */
        const val MAX_PER_PAIRING = 200

        /** The demo engine's bucket: it is not a computer and has no certificate to name it. */
        const val DEMO = "demo"

        val NONE = ChatTitles()

        private const val ROW = '\u001E'
        private const val COL = '\u001F'

        /**
         * What a typed title becomes: one line — tabs, carriage returns and the Unicode line and paragraph separators are
         * spaces like a plain newline — trimmed and capped. Null when there is nothing left to store.
         */
        fun clean(raw: String): String? {
            val oneLine = StringBuilder(raw.length)
            for (ch in raw) {
                oneLine.append(
                    when (ch) {
                        '\n', '\r', '\t', '\u2028', '\u2029', ROW, COL -> ' '
                        else -> ch
                    },
                )
            }
            return capped(oneLine.toString().trim()).trim().takeIf { it.isNotEmpty() }
        }

        /**
         * The first [MAX_TITLE] **characters** of [text], counted by code point: cutting UTF-16 units can keep half of an
         * emoji (its surrogate pair) and draw a box instead (m2). A character that does not fit is left out whole.
         */
        fun capped(text: String): String {
            if (text.length <= MAX_TITLE) return text
            var end = 0
            var count = 0
            while (end < text.length && count < MAX_TITLE) {
                end += Character.charCount(text.codePointAt(end))
                count++
            }
            return text.substring(0, end)
        }

        /** The newest [MAX_PER_PAIRING] titles of one computer, oldest use first, so the oldest one goes. */
        private fun capped(titles: LinkedHashMap<String, String>): LinkedHashMap<String, String> =
            if (titles.size <= MAX_PER_PAIRING) titles
            else LinkedHashMap<String, String>().apply {
                titles.entries.toList().takeLast(MAX_PER_PAIRING).forEach { put(it.key, it.value) }
            }

        /**
         * The computer's own key, read back from the store: the separators cannot be part of it, but it is **not** capped —
         * it is a certificate fingerprint, not a title — or two computers could be read as one.
         */
        private fun key(raw: String): String? = raw
            .replace(ROW, ' ').replace(COL, ' ').filter { !it.isWhitespace() }
            .takeIf { it.isNotEmpty() }

        /**
         * The store [encode] wrote. Anything unreadable — including the shape an earlier build of this unit wrote, `id` and
         * `title` with no computer — is no title at all: never a crash in the drawer, and never a stranger's name on it.
         */
        fun decode(raw: String): ChatTitles {
            if (raw.isEmpty()) return NONE
            val all = LinkedHashMap<String, LinkedHashMap<String, String>>()
            for (row in raw.split(ROW)) {
                val fields = row.split(COL)
                if (fields.size != 3) continue
                val pairing = key(fields[0]) ?: continue
                val id = fields[1].trim()
                val title = clean(fields[2]) ?: continue
                if (id.isEmpty()) continue
                all.getOrPut(pairing) { LinkedHashMap() }[id] = title
            }
            return ChatTitles(all.mapValues { (_, titles) -> capped(titles) })
        }
    }
}
