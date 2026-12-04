package com.kenai.android.core

import java.security.MessageDigest

/**
 * A finanzas token (KN-37 S1/S5): the owner's credential to read their own finances. It is a value that must never be
 * readable from a log, a `toString`, an exception message, a crash report, a backup or a screen: [toString] and [masked]
 * give a fixed mask and not one character of the secret, [hashCode] is constant so a hash cannot be read back, and
 * [value] is what the single request builder uses — nothing else calls it.
 */
class FinanzasToken private constructor(
    private val secret: String,
) {
    /** What the app may show once it is saved (T2's «guardado como fnz_••••»): the same mask for every token. */
    val masked: String get() = MASK

    /** The secret, for [FinanzasRequest] only. Never log it, never put it in a URL, a message or a screen. */
    fun value(): String = secret

    override fun toString(): String = MASK

    /** Compares the secrets without stopping at the first difference, so a length cannot be measured from outside. */
    override fun equals(other: Any?): Boolean =
        other is FinanzasToken && MessageDigest.isEqual(secret.toByteArray(Charsets.UTF_8), other.secret.toByteArray(Charsets.UTF_8))

    override fun hashCode(): Int = 0

    companion object {
        /** What finanzas issues: `fnz_` and 43 of `[A-Za-z0-9_-]`, 47 characters (finanzas AS BUILT). */
        const val PATTERN = "^fnz_[A-Za-z0-9_-]{43}$"
        /** The only thing this app ever prints of a token. */
        const val MASK = "fnz_••••"
        private val FORMAT = Regex(PATTERN)

        fun isWellFormed(pasted: String): Boolean = FORMAT.matches(pasted)

        /** The pasted text as a token, or null when it is not one: a value that fails this is never sent anywhere. */
        fun parse(pasted: String): FinanzasToken? = if (isWellFormed(pasted)) FinanzasToken(pasted) else null
    }
}
