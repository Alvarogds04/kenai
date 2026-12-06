package com.kenai.android.core

import java.util.Locale

/** The four places the bottom bar leads to, in artboard 35's order: Inicio · Agents · Chat · Ajustes (KN-22). */
enum class Tab { HOME, AGENTS, CHAT, SETTINGS }

/**
 * Every screen of the app. Tabs are the roots; the rest are one level down. QUESTION: an agent's question (kenai-0.1 S9,
 * screen 4). HISTORY_DETAIL: one decision of the history, under the list (KN-24 S1).
 */
enum class Screen { HOME, AGENTS, CHAT, SETTINGS, HISTORY, HISTORY_DETAIL, GALLERY, DIAGNOSTICS, LICENCES, SESSION, SCAN, QUESTION }

/**
 * A place opened BELOW Ajustes (KN-37 L17, KN-38 T5/C3): the finanzas entry page — the connect page — or one of the five pages
 * of the read half. It is deliberately NOT a [Screen]: it lives under `Screen.SETTINGS`, so it adds no root, no bar tab, no
 * [Nav.tabOf] arm and no [Nav.back] arm, and every rule about it is the single rule [Nav.placeBelow] enforces — a place means
 * something only while Ajustes is the selected screen.
 *
 * It is not saved either: nothing in [Nav.restore] reads it, so a recreated activity (a rotation, a light/dark switch, the
 * process ended in the background) opens the Ajustes root and never a page the owner did not ask for now. Re-entering a page is
 * a fresh read anyway, because nothing of a figure survives the page (S8, Q8).
 */
sealed interface FinanzasPlace {
    /** The page Ajustes › Finanzas opens first: the fixed address, the three credentials and the connection test (KN-37). */
    data object Connect : FinanzasPlace

    /**
     * One of the five pages of the read half, with the month the owner is on for the two pages that choose one (S11, Q10):
     * [month] is the month `/movimientos` and `/dashboard` carry, it is never `null` on those two — [Nav.finanzasPage] refuses
     * to enter one without a month (F-8/F-12) — and it is always `null` on the other three, because `/plan` is asked without a
     * month (L5) and `/meses`/`/categorias` take none.
     *
     * It is the raw value: a caller holding an activity's state reads it, and the entries that DECIDE are [Nav.finanzasPage] and
     * [Nav.finanzasMonth].
     */
    data class Page(val page: FinanzasPage, val month: FinanzasMonth? = null) : FinanzasPlace
}

/**
 * What Back does while a finanzas place is open ([Nav.finanzasBack]): one level up to the connect page, and from the connect page
 * it closes the place. **Nothing here can leave the app** — only moving between finanzas pages and the Ajustes root — which is
 * the whole point of the type: the activity reads a `null` [FinanzasBack.Stays.place] as «Ajustes stays, the place is closed» and
 * never as «leave the app», while [Nav.back] returning `null` still means exactly that.
 */
sealed interface FinanzasBack {
    /** Ajustes stays on screen, with this place; `null` means the place has just closed and Ajustes is its bare root. */
    data class Stays(val place: FinanzasPlace?) : FinanzasBack

    /** No place is open, so Back is the screen's own business ([Nav.back]) — the only path from here that can leave the app. */
    data object NotAPlace : FinanzasBack
}

/**
 * Where the user is, and how they got there. Pure, so every rule is a unit test:
 * - the bar always has the same four tabs, in the same order: Inicio, Agents, Chat and Settings (Agents says why it is
 *   empty for now instead of hiding, artboard 35);
 * - the bar shows on the four tab roots, and hides on every page below them and while the keyboard is open;
 * - Back goes up one level: a child page returns to its own root, and a tab returns to the tab the user came from
 *   ([trail]), never always Home; on the first tab it is the system's (leave the app).
 */
object Nav {
    /** The screens the bar's four tabs open. */
    private val ROOTS = setOf(Screen.HOME, Screen.AGENTS, Screen.CHAT, Screen.SETTINGS)

    /** How the visited tabs are written down for a recreated activity: by name, in one string. */
    const val TRAIL_SEPARATOR = ","

    /** Home, Agents, Chat and Settings, always: Agents explains itself while the engine sends no list (KN-23). */
    fun tabs(): List<Tab> = listOf(Tab.HOME, Tab.AGENTS, Tab.CHAT, Tab.SETTINGS)

    fun screenOf(tab: Tab): Screen = when (tab) {
        Tab.HOME -> Screen.HOME
        Tab.AGENTS -> Screen.AGENTS
        Tab.CHAT -> Screen.CHAT
        Tab.SETTINGS -> Screen.SETTINGS
    }

    /** The tab a screen belongs to, so the bar can highlight it; null for full-screen tasks. */
    fun tabOf(screen: Screen): Tab? = when (screen) {
        Screen.HOME -> Tab.HOME
        Screen.AGENTS -> Tab.AGENTS
        Screen.CHAT -> Tab.CHAT
        Screen.SETTINGS, Screen.HISTORY, Screen.HISTORY_DETAIL, Screen.GALLERY, Screen.DIAGNOSTICS, Screen.LICENCES -> Tab.SETTINGS
        Screen.SESSION, Screen.SCAN, Screen.QUESTION -> null
    }

    /** Is this screen one of the bar's four roots? */
    fun isRoot(screen: Screen): Boolean = screen in ROOTS

    fun barVisible(screen: Screen, keyboardOpen: Boolean): Boolean = !keyboardOpen && screen in ROOTS

    /**
     * The place opened below Ajustes — the connect page KN-37 added or one of its pages (KN-38 T5, KN-37 L17) — or `null` when
     * there is nothing to show: [place] itself on Ajustes, and nothing anywhere else. A page below a tab has no [Screen] of its
     * own, so it means something only while Ajustes is the selected screen: there it hides the bar like any other page below a
     * tab, and anywhere else it is nothing, so a place left open by leaving Ajustes can never hide the bar, eat Back or reopen
     * the page by itself (R2-002, R3-001, R4-003). The activity clears the place from this answer instead of trusting it.
     */
    fun placeBelow(screen: Screen, place: FinanzasPlace?): FinanzasPlace? = if (screen == Screen.SETTINGS) place else null

    /**
     * Ajustes › Finanzas, opened: its first page is the connect page (KN-37). It means something only under Ajustes, which
     * [placeBelow] is the one rule for.
     */
    fun openFinanzas(): FinanzasPlace = FinanzasPlace.Connect

    /**
     * The month a page opens on when the owner has not chosen one, out of the two numbers a calendar gives (KN-38 T5/C3b2b,
     * the decision of 4 Dec — option 1: «the phone's calendar month at the tap»). It is a PURE function of those two numbers,
     * because the clock is the activity's business: no page, host, presenter or read model asks what day it is here.
     *
     * It goes through [FinanzasMonth.parse] like every read call does, so it cannot produce a month the parser would refuse —
     * zero-padded, one to twelve, four digits of year — and month 0, month 13 or year 0 answer `null`, which opens no page at
     * all. The format uses `Locale.ROOT` so the digits are the ASCII ones the contract spells, never the phone
     * locale's: a locale with its own numerals would otherwise build a month the parser (correctly) rejects.
     */
    fun finanzasMonthOf(year: Int, month: Int): FinanzasMonth? =
        FinanzasMonth.parse(String.format(Locale.ROOT, "%04d-%02d", year, month))

    /**
     * Entering one of the five pages from the connect page, or `null` when it cannot be entered: a page that chooses its month
     * is never entered without one (F-8/F-12), because `/movimientos` and `/dashboard` would then ask finanzas about nothing.
     * Every other page carries no month at all, whatever is handed over here — `/plan` is asked without one (L5).
     */
    fun finanzasPage(page: FinanzasPage, month: FinanzasMonth? = null): FinanzasPlace? = when {
        page.choosesTheMonth && month == null -> null
        page.choosesTheMonth -> FinanzasPlace.Page(page, month)
        else -> FinanzasPlace.Page(page)
    }

    /**
     * The month the owner moved to, on the page they are already looking at: only a page that chooses its month takes one, and
     * nothing else changes — the connect page stays the connect page and no place stays nothing. It leaves no month behind it,
     * so Back still goes up to the connect page and never walks back through the months (F-8/F-12: the month is not a path).
     */
    fun finanzasMonth(place: FinanzasPlace?, month: FinanzasMonth): FinanzasPlace? = when (place) {
        null -> null
        FinanzasPlace.Connect -> FinanzasPlace.Connect
        is FinanzasPlace.Page -> if (place.page.choosesTheMonth) FinanzasPlace.Page(place.page, month) else place
    }

    /**
     * Does this place draw the owner's FIGURES, and must the window hide from screenshots for it? EVERY page of the read half
     * draws figures decoded from finanzas — movimientos, meses, categorias, plan and dashboard — so a screenshot, a screen
     * recording or the recents card the system keeps would be a copy of the owner's money. The connect page draws the fixed
     * address and the state of the three credentials and NEVER a figure, so it is not covered: whether those key fields hide is
     * the human's decision (option D of KN-38's Log), not this flag's, and `null` draws nothing at all.
     *
     * A pure function of the place, beside [finanzasPage] and [finanzasMonth], and that is the point: which places draw figures is
     * decided by the same type that decides which places exist, so it is a unit test — page by page, over [FinanzasPage.entries],
     * so a sixth page is covered the day it exists — instead of an inline test in the activity that a whole suite cannot observe.
     * It is also why the two pages it must NOT cover stay covered by a test: widening it to the connect page fails here first.
     */
    fun finanzasFigures(place: FinanzasPlace?): Boolean = place is FinanzasPlace.Page

    /**
     * Back while a place is open: a page goes up one level to the connect page, and the connect page closes the place. Nothing
     * of this ever leaves the app (F-8/F-12): the activity only reaches [back] — whose `null` does mean «leave the app» — when no
     * place is open. A page opened from the connect page has exactly that one level of parent; the small rule the document does
     * not spell out.
     */
    fun finanzasBack(place: FinanzasPlace?): FinanzasBack = when (place) {
        null -> FinanzasBack.NotAPlace
        FinanzasPlace.Connect -> FinanzasBack.Stays(null)
        is FinanzasPlace.Page -> FinanzasBack.Stays(FinanzasPlace.Connect)
    }

    /**
     * The bar on the roots, and NOT while a place is open under Ajustes: Ajustes › Finanzas and its pages are pages below a tab,
     * like the history list, so they hide the bar exactly as any other page below a tab does (KN-37 L17). The keyboard still wins.
     */
    fun barVisible(screen: Screen, keyboardOpen: Boolean, place: FinanzasPlace?): Boolean =
        barVisible(screen, keyboardOpen) && place == null

    /**
     * The tabs the user has walked through, oldest first, ending with [tab]: a tab already in the trail drops the ones
     * after it (Back landing there again), and a new one is appended (a tap on the bar).
     */
    fun trail(trail: List<Tab>, tab: Tab): List<Tab> {
        val at = trail.lastIndexOf(tab)
        return if (at >= 0) trail.subList(0, at + 1).toList() else trail + tab
    }

    /** The trail as it is saved with the activity: the tab names, in order. */
    fun trailOf(trail: List<Tab>): String = trail.joinToString(TRAIL_SEPARATOR) { it.name }

    /**
     * The trail a recreated activity comes back with (a rotation, a light/dark switch, a language change): the tabs it
     * knew, in order and without repeats, ending with the tab of [screen]. Nothing usable saved: that tab alone, so
     * Back still has its level to go up.
     */
    fun restoreTrail(saved: String?, screen: Screen): List<Tab> {
        val known = saved.orEmpty().split(TRAIL_SEPARATOR)
            .mapNotNull { name -> Tab.entries.firstOrNull { it.name == name.trim() } }
            .distinct()
        return trail(known, tabOf(screen) ?: Tab.HOME)
    }

    /**
     * Where Back goes from [screen] with this [trail], or null when it should leave the app: a page below a tab returns
     * to its own root, and a tab root to the tab the user came from — never always Home (KN-22 S5). Without a recorded
     * path the user came from Home, which is where the app opens. The history detail goes up to the list, not to Settings
     * (KN-24 S1: the detail belongs to the list, and the list keeps its own way back).
     */
    fun back(screen: Screen, trail: List<Tab> = listOf(Tab.HOME)): Screen? = when {
        isRoot(screen) -> cameFrom(trail, tabOf(screen) ?: Tab.HOME)?.let(::screenOf)
        // A task that takes the whole screen (a session, the camera, an agent's question) is Home's business.
        screen == Screen.SESSION || screen == Screen.SCAN || screen == Screen.QUESTION -> Screen.HOME
        screen == Screen.HISTORY_DETAIL -> Screen.HISTORY
        else -> tabOf(screen)?.let(::screenOf)
    }

    /** The tab the user was in before [tab], from the trail: nothing when the trail starts there. */
    private fun cameFrom(trail: List<Tab>, tab: Tab): Tab? {
        val at = trail.lastIndexOf(tab)
        val before = if (at >= 0) trail.subList(0, at) else trail
        return before.lastOrNull()
    }

    /**
     * The screen a recreated activity reopens (a light/dark switch, a rotation, a language or font change, or the
     * process ended in the background): the one saved by name. Home when nothing valid was saved, or for a session
     * page that lost its session, or for a question that no longer waits ([questionPending]: answered, expired, or the process
     * ended and took it along).
     */
    fun restore(saved: String?, sessionPill: String?, questionPending: Boolean = false): Screen {
        val screen = Screen.entries.firstOrNull { it.name == saved } ?: return Screen.HOME
        return when {
            screen == Screen.SESSION && sessionPill == null -> Screen.HOME
            screen == Screen.QUESTION && !questionPending -> Screen.HOME
            else -> screen
        }
    }

    /**
     * KN-24 S1: a history detail is only reachable while the decision it shows is still in the log — the reason
     * [decisionPresent] is false is a list cleared meanwhile, a row pushed out by newer ones, or a selection that was never
     * saved. Anything but a reachable detail goes back to the list, never to a card of nothing.
     */
    fun detailOrList(screen: Screen, decisionPresent: Boolean): Screen =
        if (screen == Screen.HISTORY_DETAIL && !decisionPresent) Screen.HISTORY else screen
}
