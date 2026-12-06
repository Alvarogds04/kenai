package com.kenai.android.core

/**
 * Which screens hide from screenshots, screen recording and the recent-apps card (FLAG_SECURE): the ones that show the
 * pairing code or link, the chat with the user's AI, a request for permission (its sheet, and Home while it waits, since Home then
 * shows the exact command), a question from an agent (its own screen, kenai-0.1 S9 T15), and the detail of a decision, which shows
 * the request text the phone kept (KN-24 S5). The history list itself draws sentences and no command, so it does not hide.
 * And since KN-38 T5: a finanzas page that draws FIGURES (movimientos, meses, categorias, plan, dashboard) hides like every other
 * screen on which the owner's money is visible — a screenshot of it, or the recents card the system keeps, would be a copy of
 * the figures. The finanzas CONNECT page (KN-37) is not covered by that: it draws the fixed address and the state of the
 * credentials, and whether those key fields hide is the human's decision, so it stays exactly as KN-37 left it.
 * And since KN-43 T4a: the Abitobot approval card hides, and it hides the page under it while the card is open (S3/C3) — the sheet is
 * where a permission on the owner's computer is granted, so a screenshot of it, or the recents card, would be a copy of that grant.
 * Pure, so the list is a unit test; MainActivity sets or clears the flag from it as the screen changes.
 */
object SecureScreens {
    fun needed(
        screen: Screen,
        /** Not paired yet: Home is the pairing screen (link, scan, paste). */
        pairing: Boolean,
        approvalSheetShown: Boolean,
        /** "Pair with this computer?" after a scan or a link. */
        pairConfirmShown: Boolean,
        /** A request waits: Home shows its exact command in the request hero (kenai-0.1 S9, L21 «a»). */
        approvalPending: Boolean,
        /**
         * A finanzas page that draws figures is open under Ajustes (KN-38 T5/C3a). False for the connect page: it shows the
         * address and the state of the credentials, never a figure, and widening this to it is the human's decision, not this
         * flag's (its value is [Nav.placeBelow]'s, so a page left open by leaving Ajustes hides nothing).
         */
        finanzasFigures: Boolean = false,
        /**
         * The Abitobot family's approval card is open (KN-43 T4a/C3, S3). It hides whatever screen it is drawn over, because the
         * card shows the request a bot wants permission for and grants it; false for the bot list and the chat, which show no grant.
         */
        abitobotsApproval: Boolean = false,
    ): Boolean = screen == Screen.CHAT || screen == Screen.SCAN || screen == Screen.QUESTION || screen == Screen.HISTORY_DETAIL ||
        (screen == Screen.HOME && (pairing || approvalPending)) || approvalSheetShown || pairConfirmShown || finanzasFigures ||
        abitobotsApproval
}
