package com.kenai.android.core

import java.security.MessageDigest

/**
 * The Cloudflare Access service token that lets this phone reach finanzas through its tunnel at all (KN-37 WU1d): a client
 * id and a client secret the owner pastes in Ajustes, that Cloudflare validates before the request reaches finanzas. Same
 * discipline as [FinanzasToken]: [toString] gives a fixed mask and not one character of either value, [hashCode] is constant
 * so a hash cannot be read back, and [clientId] / [clientSecret] are what the store's seal and [FinanzasRequest] call —
 * nothing else does.
 */
class FinanzasAccess private constructor(
    private val id: String,
    private val secret: String,
) {
    /** The client id, for the sealed blob and [FinanzasRequest] only. Never log it and never show it. */
    fun clientId(): String = id

    /** The client secret, for the sealed blob and [FinanzasRequest] only. Never log it and never show it. */
    fun clientSecret(): String = secret

    override fun toString(): String = MASK

    /** Compares both values without stopping at the first difference, like [FinanzasToken.equals]. */
    override fun equals(other: Any?): Boolean = other is FinanzasAccess && same(id, other.id) && same(secret, other.secret)

    override fun hashCode(): Int = 0

    companion object {
        /** The only thing this app ever prints of an Access value. */
        const val MASK = "access ••••"

        /** The longest value Cloudflare's two fields may hold: past it a paste is not a credential (the human, L13). */
        const val MAX_CHARS = 256

        /**
         * The pair as a value, or null when either half is not acceptable. Nothing else is guessed at: Cloudflare's client
         * ids normally end in `.access` and a new client secret is `cfast_` plus 48 characters while the old ones are 64
         * hex, and either of those may change, so the check is only that a value is non-empty, holds no whitespace of any
         * kind and no line break, is at most [MAX_CHARS] and is printable ASCII (0x21..0x7E).
         */
        fun parse(clientId: String, clientSecret: String): FinanzasAccess? =
            if (acceptable(clientId) && acceptable(clientSecret)) FinanzasAccess(clientId, clientSecret) else null

        private fun acceptable(value: String): Boolean =
            value.isNotEmpty() && value.length <= MAX_CHARS && value.all { it in PRINTABLE }

        private fun same(left: String, right: String): Boolean =
            MessageDigest.isEqual(left.toByteArray(Charsets.UTF_8), right.toByteArray(Charsets.UTF_8))

        /** Printable ASCII, space and every control character excluded: no space, no tab, no line break, nothing else. */
        private val PRINTABLE = 0x21.toChar()..0x7E.toChar()
    }
}
