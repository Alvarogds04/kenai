package com.kenai.android.core

/** The four places the bottom bar leads to, in artboard 35's order: Inicio · Agents · Chat · Ajustes (KN-22). */
enum class Tab { HOME, AGENTS, CHAT, SETTINGS }

/**
 * Every screen of the app. Tabs are the roots; the rest are one level down. QUESTION: an agent's question (kenai-0.1 S9,
 * screen 4). HISTORY_DETAIL: one decision of the history, under the list (KN-24 S1).
 */
enum class Screen { HOME, AGENTS, CHAT, SETTINGS, HISTORY, HISTORY_DETAIL, GALLERY, DIAGNOSTICS, LICENCES, SESSION, SCAN, QUESTION }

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
     * Is a page opened BELOW Ajustes showing? [open] is that page's own flag — Ajustes › Finanzas has no [Screen] yet (KN-37
     * T2) — and it means something only while Ajustes is the selected screen: there it hides the bar like any page below a
     * tab, and anywhere else it is nothing, so a flag left raised by leaving Ajustes can never hide the bar, eat Back or
     * reopen the page by itself (R2-002, R3-001, R4-003).
     */
    fun pageBelow(screen: Screen, open: Boolean): Boolean = open && screen == Screen.SETTINGS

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
