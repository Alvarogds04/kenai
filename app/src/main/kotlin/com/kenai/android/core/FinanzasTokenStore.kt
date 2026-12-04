package com.kenai.android.core

/** The one credential this app keeps (KN-37 S1): save it, read it back, ask whether it is there, delete it. */
interface FinanzasTokenStore {
    /**
     * Saves the token. True only when it is now on the disk: a Keystore that could not encrypt it, or a write that did not
     * persist, is a false and leaves what was stored before as it was — so a caller never shows «conectado» over a token a
     * restart would lose (advisory C).
     */
    fun save(token: FinanzasToken): Boolean

    /**
     * The token, or null when there is none — and null when it cannot be read just now without losing it: a Keystore that
     * failed this time reads as absent and keeps what it has, so a later read recovers the token. Only a value that can
     * never be opened again (see [TokenUnrecoverableException]) is wiped.
     */
    fun read(): FinanzasToken?

    /** Irreversible, T2's «desconectar»: true when the stored bytes are gone AND the Keystore accepted the deletion of the key, so the caller can say it could not disconnect and offer a retry. The alias' real absence is not provable from the app: a delete on an absent alias is a no-op, and a lookup cannot tell that apart from a failed one. */
    fun delete(): Boolean

    /** Whether a token is there and can be read: it is [read], so it never wipes on a failure that may pass. */
    fun exists(): Boolean
}

/**
 * The store's logic, with the cryptography and the private file injected: the phone plugs in the Android Keystore and a
 * private preference file (`app/KeystoreFinanzasTokenStore`), and a JVM test plugs in its own, because the Keystore cannot
 * run off a device.
 *
 * Two rules hold here. A value that can never be opened again — [TokenUnrecoverableException]: the tag failed, the blob is
 * not what this app writes, the key is invalidated or gone — reads as absent and is wiped so it cannot fail twice; any
 * other failure (a Keystore that is unavailable right now) reads as absent and wipes NOTHING, so a later read recovers the
 * token instead of leaving the owner disconnected for good. And every operation holds [lock], so two of them never run at
 * once: two first saves cannot generate two keys under one alias, which would leave ciphertext nobody can open.
 */
abstract class SealedTokenStore : FinanzasTokenStore {
    /**
     * The one lock of [save], [read] and [delete]. The phone supplies one object for the whole process, because the
     * Keystore alias and the preference file are shared by every instance; a JVM test supplies its own.
     */
    protected abstract val lock: Any

    /** Encrypt [plain] and encode it with the random IV that made it, as one printable value. */
    protected abstract fun seal(plain: String): String

    /** Decrypt a value [seal] produced. Throws [TokenUnrecoverableException] when nothing can open it ever again. */
    protected abstract fun open(blob: String): String

    protected abstract fun blob(): String?

    /** Persist [blob]. False when it did not reach the disk, with the bytes that were there before still in it. */
    protected abstract fun write(blob: String): Boolean

    /** Remove the stored bytes and then the key: true when the bytes are gone AND the keystore accepted the deletion, false when either removal failed. */
    protected abstract fun wipe(): Boolean

    final override fun save(token: FinanzasToken): Boolean = synchronized(lock) {
        val sealed = try {
            seal(token.value())
        } catch (_: Exception) {
            // Could not encrypt it just now: nothing was written, so what was stored before is untouched.
            return@synchronized false
        }
        write(sealed)
    }

    final override fun read(): FinanzasToken? = synchronized(lock) {
        val stored = blob() ?: return@synchronized null
        val plain = try {
            open(stored)
        } catch (_: TokenUnrecoverableException) {
            wipe()
            return@synchronized null
        } catch (_: Exception) {
            // A Keystore that failed this time: the bytes stay, and no message and no log of it (S1).
            return@synchronized null
        }
        val token = FinanzasToken.parse(plain)
        if (token == null) wipe()
        token
    }

    final override fun delete(): Boolean = synchronized(lock) { wipe() }

    final override fun exists(): Boolean = read() != null
}
