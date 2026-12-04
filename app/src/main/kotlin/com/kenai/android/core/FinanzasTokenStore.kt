package com.kenai.android.core

/** The one credential this app keeps (KN-37 S1): save it, read it back, ask whether it is there, delete it. */
interface FinanzasTokenStore {
    fun save(token: FinanzasToken)

    /** The token, or null when there is none — or when what was stored cannot be read back (a lost key reads as absent). */
    fun read(): FinanzasToken?

    /** Irreversible, T2's «desconectar»: the stored bytes and the key that opened them. */
    fun delete()

    fun exists(): Boolean
}

/**
 * The store's logic, with the cryptography and the private file injected: the phone plugs in the Android Keystore and a
 * private preference file (`app/KeystoreFinanzasTokenStore`), and a JVM test plugs in its own, because the Keystore cannot
 * run off a device. A value [open] refuses — the key is gone after a restore, the bytes were corrupted — reads as absent,
 * never as the plaintext and never as a crash, and is wiped so it cannot fail twice.
 */
abstract class SealedTokenStore : FinanzasTokenStore {
    /** Encrypt [plain] and encode it with the random IV that made it, as one printable value. */
    protected abstract fun seal(plain: String): String

    /** Decrypt a value [seal] produced. Throws when the key that made it is gone. */
    protected abstract fun open(blob: String): String

    protected abstract fun blob(): String?

    protected abstract fun write(blob: String)

    /** Forget the stored bytes and the key's use: after this nothing can open what was saved before. */
    protected abstract fun wipe()

    override fun save(token: FinanzasToken) = write(seal(token.value()))

    override fun read(): FinanzasToken? {
        val stored = blob() ?: return null
        val plain = try {
            open(stored)
        } catch (_: Exception) {
            wipe()
            return null
        }
        val token = FinanzasToken.parse(plain)
        if (token == null) wipe()
        return token
    }

    override fun delete() = wipe()

    override fun exists(): Boolean = read() != null
}
