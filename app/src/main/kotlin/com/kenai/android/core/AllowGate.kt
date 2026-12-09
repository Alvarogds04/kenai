package com.kenai.android.core

/**
 * KN-45 (human decision, 8 Dec 2026; L1 «que tampoco me este pidiendo la huella en kenai para cada desicion», «Nunca»): the
 * unlocked phone is the whole gate. Allowing — a Pi permission, an Abitobot's grant — and sending an answer to a question both
 * need the phone unlocked, and that is all they need: no fingerprint, no PIN, no prompt (S1). Deny never waits for anything.
 *
 * S3 is the floor this rule exists for: nothing is approvable from the lock screen. A tap that arrives while the keyguard is up
 * (the shade's «Permitir», the widget, the tile) decides nothing and stays pending, so the caller reads
 * `KeyguardManager.isKeyguardLocked` once, at the moment of the tap, and a phone it cannot ask about counts as locked.
 */
object AllowGate {
    /** Whether a decision may be taken right now. [allow] true = Allow or sending an answer; false = Deny, which is never gated. */
    fun mayDecide(allow: Boolean, keyguardLocked: Boolean): Boolean = !allow || !keyguardLocked
}
