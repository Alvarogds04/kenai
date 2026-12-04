package com.kenai.android.core

/**
 * Everything one call to finanzas needs (KN-37 WU1d): the [FinanzasAccess] pair Cloudflare validates in front of the tunnel
 * and the [FinanzasToken] finanzas itself validates. They travel together because the store keeps all three as ONE sealed
 * value, so a save, a rollback and a delete are each atomic. [toString] masks all three and prints no length of them.
 */
class FinanzasCredentials private constructor(
    private val accessValue: FinanzasAccess,
    private val tokenValue: FinanzasToken,
) {
    /** The Access pair, for [FinanzasRequest] and the store only. */
    fun access(): FinanzasAccess = accessValue

    /** The device token, for [FinanzasRequest] and the store only. */
    fun token(): FinanzasToken = tokenValue

    /**
     * The plain text the store seals: [VERSION], then the client id, the client secret and the token, each on its own line.
     * Neither value can hold a line break by construction ([FinanzasAccess.parse], [FinanzasToken.parse]), so the encoding
     * is unambiguous. Only the store's seal call reads this; never log it, never write it anywhere else.
     */
    fun blob(): String = "$VERSION\n${accessValue.clientId()}\n${accessValue.clientSecret()}\n${tokenValue.value()}"

    override fun toString(): String = MASK

    override fun equals(other: Any?): Boolean =
        other is FinanzasCredentials && accessValue == other.accessValue && tokenValue == other.tokenValue

    override fun hashCode(): Int = 0

    companion object {
        /** The only thing this app ever prints of the three credentials. */
        const val MASK = "finanzas ••••"

        /** The marker of the encoding [blob] writes: a value with another one, or none, is not this app's. */
        const val VERSION = "v1"

        fun of(access: FinanzasAccess, token: FinanzasToken): FinanzasCredentials = FinanzasCredentials(access, token)

        /**
         * What [blob] wrote, or null for anything else: a wrong marker, a missing field, an extra line, a value that no
         * longer parses. The store reads a null as absent and keeps the bytes exactly as they are (WU1c), so an old
         * single-token value — sealed before this format existed — reads as absent and the next save overwrites it.
         */
        fun fromBlob(blob: String): FinanzasCredentials? {
            val lines = blob.split('\n')
            if (lines.size != VALUES + 1 || lines[0] != VERSION) return null
            val access = FinanzasAccess.parse(lines[1], lines[2]) ?: return null
            val token = FinanzasToken.parse(lines[3]) ?: return null
            return FinanzasCredentials(access, token)
        }

        /** How many secrets the blob carries after the marker. */
        private const val VALUES = 3
    }
}
