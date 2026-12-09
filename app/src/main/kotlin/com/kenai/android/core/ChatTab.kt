package com.kenai.android.core

/** What the always-visible Chat tab shows. */
enum class ChatTabState { NOT_PAIRED, NOT_CONNECTED, CHAT_OFF, NO_MODELS, READY }

/** What the Chat header's one action is (KN-01, DESIGN Q3). */
enum class ChatHeaderAction {
    /** The engine holds conversations: open the list, which is also where one is created and deleted. */
    CONVERSATIONS,
    /** A desktop of 0.1: the 0.1 Clear, which forgets the conversation here and tells it to forget its side. */
    CLEAR,
    /** Nothing to act on. */
    NONE,
}

object ChatHeader {
    /**
     * The header's action, and the rule behind it. An engine with conversations gets the list instead of Clear, because
     * Clear's sentence («your computer forgets it») only stays true while there are no conversations to keep: there the
     * deletion is its own button, asks first and says it is irreversible.
     */
    fun action(hasConversations: Boolean, hasMessages: Boolean): ChatHeaderAction = when {
        hasConversations -> ChatHeaderAction.CONVERSATIONS
        hasMessages -> ChatHeaderAction.CLEAR
        else -> ChatHeaderAction.NONE
    }

    /**
     * The whole header for one state of the tab (KN-20 S1). Every chat screen draws this and nothing else, so the empty one,
     * the ready chat, the cached copy with the engine off and the same one with the engine down cannot drift apart again.
     * The pill is part of the header in every state, as artboards 10-14 draw it — artboard 14 shows it with the engine down —
     * and it never disappears: when the phone holds no model to name (the link went down and took the list with it) it reads
     * «Model: —» and is not tappable, because there is nothing to pick.
     */
    fun plan(state: ChatTabState, hasConversations: Boolean, hasMessages: Boolean): ChatHeaderPlan {
        val action = action(hasConversations, hasMessages)
        return ChatHeaderPlan(
            action = action,
            // The conversation list is the phone's own copy, so it answers even with the engine off or down (KN-01 AC-2).
            actionEnabled = action != ChatHeaderAction.NONE,
            // A constant by rule, not by accident, written as an exhaustive `when` so a new state has to say what it does
            // with the header instead of growing one of its own.
            modelPill = when (state) {
                ChatTabState.NOT_PAIRED, ChatTabState.NOT_CONNECTED, ChatTabState.CHAT_OFF,
                ChatTabState.NO_MODELS, ChatTabState.READY,
                -> true
            },
        )
    }
}

/** What the one header shows in a given state: the action [ChatHeader.action] rules, whether it answers, and the pill. */
data class ChatHeaderPlan(val action: ChatHeaderAction, val actionEnabled: Boolean, val modelPill: Boolean)

/**
 * Whose words the Chat uses when nothing answers (KN-01 AC-2, KN-47 S1-S3). «Tu motor no responde» is true only of the
 * link that carried the engine being down while the phone still holds its conversations to read; with the link up the
 * cause is whichever of chat off or no model allowed [ChatTab.state] names, whatever the cache holds, and a desktop of
 * 0.1, which never sent a list, keeps the words it always had. Exhaustive on purpose, like [ChatHeader.plan]: a new state
 * has to say whose words it uses instead of inheriting the engine's by accident, which is the bug this rule replaces.
 */
object ChatOffline {
    fun saysEngineDown(state: ChatTabState, hasConversations: Boolean): Boolean = when (state) {
        // The one row where a cached list means the engine we had is not answering. Chat off and no model allowed are the
        // computer's own settings and are said with the state's words, not with the engine's.
        ChatTabState.NOT_CONNECTED -> hasConversations
        ChatTabState.NOT_PAIRED, ChatTabState.CHAT_OFF, ChatTabState.NO_MODELS, ChatTabState.READY -> false
    }
}

object ChatTab {
    /**
     * In order of what the user can do about it: no computer paired, the computer not reachable, the computer not offering
     * chat (its switch is off), offering it with no model allowed, or ready.
     */
    fun state(paired: Boolean, connected: Boolean, offered: Boolean, modelCount: Int): ChatTabState = when {
        !paired -> ChatTabState.NOT_PAIRED
        !connected -> ChatTabState.NOT_CONNECTED
        !offered -> ChatTabState.CHAT_OFF
        modelCount <= 0 -> ChatTabState.NO_MODELS
        else -> ChatTabState.READY
    }

    /** Where the empty state's button leads: pairing (Home shows it when nothing is paired) or Settings. Null: no button, the hint is the answer. */
    fun action(state: ChatTabState): Screen? = when (state) {
        ChatTabState.NOT_PAIRED -> Screen.HOME
        ChatTabState.NOT_CONNECTED -> Screen.SETTINGS
        else -> null
    }
}

/**
 * Does the bottom bar fit at a given font size? Each item gets an equal share of the bar; a label needs the advance Roboto
 * actually spends per character plus the item's side padding. Four items (KN-22) leave a third of the room three had, so the
 * estimate is the font's real duty and not a pessimistic one: it still catches "Settings" at 2.0x on a narrow phone, and it
 * lets the four labels of artboard 35 sit on one line at 1.3x on a 360 dp phone. The Compose code also keeps every label on
 * one line.
 */
object BarFit {
    const val BAR_SIDE_MARGIN_DP = 24
    const val BAR_PADDING_DP = 6
    const val ITEM_GAP_DP = 4
    const val ITEM_SIDE_PADDING_DP = 4
    const val LABEL_SP = 12

    /** Roboto's advance per character for these labels: "Settings" is 3.73 em over 8 characters, and the wider ones are rare. */
    private const val EM_PER_CHAR = 0.5

    fun itemWidthDp(screenWidthDp: Int, items: Int): Double =
        (screenWidthDp - 2.0 * BAR_SIDE_MARGIN_DP - 2.0 * BAR_PADDING_DP - ITEM_GAP_DP * (items - 1)) / items

    fun labelWidthDp(label: String, fontScale: Double): Double = label.length * LABEL_SP * fontScale * EM_PER_CHAR + 2.0 * ITEM_SIDE_PADDING_DP

    fun fits(screenWidthDp: Int, labels: List<String>, fontScale: Double): Boolean {
        val w = itemWidthDp(screenWidthDp, labels.size)
        return labels.all { labelWidthDp(it, fontScale) <= w }
    }
}
