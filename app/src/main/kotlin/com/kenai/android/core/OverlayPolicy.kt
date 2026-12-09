package com.kenai.android.core


/**
 * What the window that is left needs from one place: an early tap is ignored, a permission request is
 * announced loudly or quietly, and why Koda's bubble stays away is named for the log. Nothing here draws.
 */
object OverlayPolicy {
    /**
     * A tap in the first moments is most likely meant for the app underneath (the bubble slides in over it)
     * or lands by accident. Buttons and the body of the bubble ignore it.
     */
    const val TAP_GUARD_MS = 600.0

    fun tapAccepted(shownAtMs: Double, nowMs: Double): Boolean = nowMs - shownAtMs >= TAP_GUARD_MS

    /**
     * How a permission request is announced. Nothing draws the request on screen any more, so nothing asks
     * for QUIET today (the bubble carries a count, never the text): the choice stays with the notification.
     */
    enum class ApprovalAlert { HEADS_UP, QUIET }

    fun approvalAlert(pillShown: Boolean): ApprovalAlert = if (pillShown) ApprovalAlert.QUIET else ApprovalAlert.HEADS_UP

    /** Why Koda's bubble stays away (for the log), or null when it may show. */
    fun blocker(enabled: Boolean, permitted: Boolean, appInForeground: Boolean): String? = when {
        !enabled -> "switch is off"
        !permitted -> "'display over other apps' is not allowed"
        appInForeground -> "the app is on screen"
        else -> null
    }
}

/** Where the user's wish is kept (SharedPreferences in the app, a plain object in tests). */
interface WishStore {
    fun read(): Boolean
    fun write(on: Boolean)
}

/**
 * The switch "Show Kenai over other apps". The wish is saved the moment the user taps, before the
 * system permission screen opens: if Android recreates the activity or the process while the user is
 * in Settings, nothing is lost. The permission is asked live each time, so granting it later from
 * Android's own settings makes the bubble work without another tap.
 */
class OverlayChoice(private val store: WishStore) {
    val wished: Boolean get() = store.read()
    fun choose(on: Boolean) = store.write(on)

    /** What the switch shows, and whether the bubble may exist. */
    fun active(permitted: Boolean): Boolean = wished && permitted
}
