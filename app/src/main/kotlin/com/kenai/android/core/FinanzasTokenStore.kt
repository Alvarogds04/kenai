package com.kenai.android.core

/** The one credential this app keeps (KN-37 S1): save it, read it back, ask whether it is there, delete it. */
interface FinanzasTokenStore {
    fun save(token: FinanzasToken)

    /** The token, or null when there is none — or when what was stored cannot be read back (a lost key reads as absent). */
    fun read(): FinanzasToken?

    /** Irreversible, T2's «desconectar»: true when the stored bytes are gone AND the Keystore accepted the deletion of the key, so the caller can say it could not disconnect and offer a retry. The alias' real absence is not provable from the app: a delete on an absent alias is a no-op, and a lookup cannot tell that apart from a failed one. */
    fun delete(): Boolean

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

    /** Remove the stored bytes and then the key: true when the bytes are gone AND the keystore accepted the deletion, false when either removal failed. */
    protected abstract fun wipe(): Boolean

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

    override fun delete(): Boolean = wipe()

    override fun exists(): Boolean = read() != null
}
