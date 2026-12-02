package com.kenai.android.core

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** The drawer's four groups, in the order artboard 10 draws them. */
enum class ChatGroup { TODAY, YESTERDAY, LAST_7_DAYS, OLDER }

/** One group and the rows it holds, in the engine's order. A group with no row does not come back. */
data class DrawerGroup(val group: ChatGroup, val rows: List<ChatConversationOption>)

/** The two rows artboard 10 pins under the list, in the order it draws them. */
enum class DrawerFooter { SETTINGS, PROFILE }

/** What a long press on one row may offer (artboard 10). */
data class DrawerActions(val rename: Boolean, val delete: Boolean)

/**
 * The conversations drawer of artboard 10 (KN-20 S2 and S3). Every rule it needs is here, pure and unit-tested, so the
 * Compose drawer only paints what this says: when it opens, the four groups, the search over what the phone holds, the
 * row that is highlighted and what a long press offers. Nothing here reads the link, a clock of its own or Android.
 *
 * Two of those rules are the story's own, written once here instead of in the screen:
 * - The groups are the phone's calendar days, not durations: a message of 23:50 is «Ayer» when it is read at 00:10.
 * - Rename exists only on this phone. The link has `chatDelete` and **no rename frame** (`link/Protocol.kt`), so a new
 *   title is never sent and the engine's own title stays what it is; nothing is invented on the wire to hold a name.
 */
object ChatDrawer {
    /** As long as the sheet's search field: the drawer is not the place for a paragraph. */
    const val MAX_QUERY = 100

    /**
     * The drawer is only there where the header's one action is the list (KN-01 Q3): an engine that holds
     * conversations. A desktop of 0.1, whose header offers Clear, has nothing to open.
     */
    fun opensOn(action: ChatHeaderAction): Boolean = action == ChatHeaderAction.CONVERSATIONS

    /**
     * Which group a conversation falls in. The boundaries are the local calendar, so «Ayer» means yesterday's date and
     * «7 días» the previous seven days; a conversation updated two days ago is the oldest «7 días» and one of eight days
     * ago is «Anteriores».
     *
     * A conversation the engine gives no date for is not pushed to the bottom — the phone does not know when it was said
     * — and neither is one dated ahead of the phone's clock: both read as today's.
     */
    fun groupOf(updatedAtMs: Long, nowMs: Long, zone: ZoneId): ChatGroup {
        if (updatedAtMs <= 0) return ChatGroup.TODAY
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val day = Instant.ofEpochMilli(updatedAtMs).atZone(zone).toLocalDate()
        val days = ChronoUnit.DAYS.between(day, today)
        return when {
            days <= 0L -> ChatGroup.TODAY
            days == 1L -> ChatGroup.YESTERDAY
            days <= 7L -> ChatGroup.LAST_7_DAYS
            else -> ChatGroup.OLDER
        }
    }

    /**
     * The list the drawer paints: searched first, then grouped, so a group disappears when its last row is filtered out.
     * The search is the phone's own ([ChatSearch]): it reads the titles and what the phone already holds of each
     * conversation, works with the engine off, and never leaves the phone.
     *
     * [items] is the list **as the drawer draws it**: the phone's titles already laid over the engine's ([ChatTitles.applied]),
     * so a conversation is searched by the name the user reads and not by a title the phone has replaced (KN-20 S3).
     */
    fun groups(
        items: List<ChatConversationOption>,
        held: Map<String, List<ChatMessage>>,
        query: String,
        nowMs: Long,
        zone: ZoneId,
    ): List<DrawerGroup> {
        val rows = ChatSearch.index(items, held).filter(query)
        val byGroup = LinkedHashMap<ChatGroup, MutableList<ChatConversationOption>>()
        for (c in rows) byGroup.getOrPut(groupOf(c.updatedAtMs, nowMs, zone)) { mutableListOf() }.add(c)
        return ChatGroup.entries.mapNotNull { g -> byGroup[g]?.let { DrawerGroup(g, it) } }
    }

    /** The row artboard 10 highlights: the conversation the engine has open. Null when none is. */
    fun selected(items: List<ChatConversationOption>): String? = items.firstOrNull { it.open }?.id

    /**
     * What one row offers. Rename never leaves the phone, so it needs neither the engine nor the end of a turn — but it does
     * need a computer for the title to belong to ([keepsTitles]: the pairing in force), because the store is keyed by that and
     * a field whose ✓ could only do nothing must not open at all (m5). Delete is the engine's own (`chatDelete`), so it is
     * offered only when a frame can arrive, and never on the conversation that is still answering — the engine refuses that
     * one, and the phone would orphan its answer.
     *
     * [open] is the conversation the **engine** has open, never the row the drawer highlights ([selected]): while a turn runs
     * [ChatConversations.onList] holds the list's own open flag back, so the two can differ, and only the engine's id is the
     * one `AppModel.chatDeleteConversation` refuses on.
     */
    fun actions(id: String, open: String?, running: Boolean, engineAvailable: Boolean, keepsTitles: Boolean): DrawerActions =
        DrawerActions(
            rename = keepsTitles,
            delete = engineAvailable && ChatConversations.canDelete(id, open, running),
        )

    /**
     * The drawer's own state: open or closed, while open the search field's text, and the row whose menu is open (the long
     * press of S3) or which is being renamed in place. Closing forgets all of it, so opening it again starts on the whole
     * list and nothing is half-edited; nothing else is remembered between two openings.
     */
    data class State(
        val open: Boolean = false,
        val query: String = "",
        /** The row whose menu opens on a long press (artboard 10), one at a time. */
        val menuFor: String? = null,
        /** The row that became the field that renames it, and the title being typed in it. */
        val renaming: String? = null,
        val draft: String = "",
    ) {
        fun opened(): State = copy(open = true)

        fun closed(): State = copy(open = false, query = "", menuFor = null, renaming = null, draft = "")

        fun searched(text: String): State = copy(query = text.take(MAX_QUERY))

        /** A long press on [id], or (null) a tap anywhere else: one row's menu is open, and no rename is being typed. */
        fun menuOn(id: String?): State = copy(menuFor = id, renaming = null, draft = "")

        /**
         * «Renombrar» on that row: it becomes the field that renames it, from the title **on screen** — this phone's own
         * when it gave one, the engine's otherwise — with the menu closed behind it. The cap is [ChatTitles.MAX_TITLE]'s.
         */
        fun renamingFrom(id: String, title: String): State =
            copy(menuFor = null, renaming = id, draft = ChatTitles.capped(title))

        /**
         * A keystroke in the field. Capped where the store caps it — by characters, not UTF-16 units, so an emoji on the
         * boundary is not half-kept — so the row cannot grow a paragraph (m2).
         */
        fun drafted(text: String): State = copy(draft = ChatTitles.capped(text))

        /** The rename is over, kept or given up: the row is a row again. */
        fun doneRenaming(): State = copy(renaming = null, draft = "")

        /** The rows to draw. A closed drawer draws and searches nothing: no work while the chat is the whole screen. */
        fun rows(
            items: List<ChatConversationOption>,
            held: Map<String, List<ChatMessage>>,
            nowMs: Long,
            zone: ZoneId,
        ): List<DrawerGroup> = if (open) groups(items, held, query, nowMs, zone) else emptyList()
    }

    /** The footer artboard 10 draws under the list: Ajustes first, then the profile. */
    fun footer(): List<DrawerFooter> = DrawerFooter.entries

    /**
     * Where a footer row leads. The app has no profile screen yet, and the only identity this phone holds is the paired
     * computer — which is managed in Settings — so both rows open it instead of one of them being dead furniture.
     */
    fun target(row: DrawerFooter): Screen = when (row) {
        DrawerFooter.SETTINGS, DrawerFooter.PROFILE -> Screen.SETTINGS
    }

    /**
     * The only name the profile row can put there: the paired computer's. The phone holds no name of the user's own, so
     * nothing is invented for it. Null when there is no computer, or when its name is blank.
     */
    fun identity(desktopName: String?): String? = desktopName?.trim()?.takeIf { it.isNotEmpty() }

    /** The avatar's one letter: the name's first, uppercased, and «?» when there is no name to take it from. */
    fun initial(name: String?): String = name?.trim()?.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
}
