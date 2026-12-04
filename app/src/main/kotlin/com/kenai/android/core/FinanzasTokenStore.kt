package com.kenai.android.core

/** The one credential this app keeps (KN-37 S1): save it, read it back, ask whether it is there, delete it. */
interface FinanzasTokenStore {
    /**
     * Saves the token. True only when it is now on the disk. A Keystore that could not encrypt it, a write that reported
     * false and a write that threw are all a false, and after one this process [read]s what it read before the save — the
     * token that was there, or none — because the store puts the previous value back; whether the disk really holds those
     * previous bytes instead is something only a device can show, so a caller never shows «conectado» over a token a restart
     * could lose (advisory C).
     */
    fun save(token: FinanzasToken): Boolean

    /**
     * The token, or null when there is none and null when it cannot be opened just now. A read NEVER changes what is
     * stored: a value nothing can open is left exactly as it is and reads as absent, because without its key the
     * ciphertext is only opaque text and a read that removed it would turn every [exists] into a chance to lose the token.
     * The next [save] overwrites it; [delete] is the only call that removes anything.
     */
    fun read(): FinanzasToken?

    /** Irreversible, T2's «desconectar»: true when the stored bytes are gone AND the Keystore accepted the deletion of the key, so the caller can say it could not disconnect and offer a retry. The alias' real absence is not provable from the app: a delete on an absent alias is a no-op, and a lookup cannot tell that apart from a failed one. */
    fun delete(): Boolean

    /** Whether a token is there and can be opened: it is [read], so it changes nothing either. */
    fun exists(): Boolean
}

/**
 * The store's logic, with the cryptography and the private file injected: the phone plugs in the Android Keystore and a
 * private preference file (`app/KeystoreFinanzasTokenStore`), and a JVM test plugs in its own, because the Keystore cannot
 * run off a device.
 *
 * One rule holds on the read path: a read never changes what is stored. A value nothing can open — a tag that does not
 * verify, a blob that is not what this app writes, a key that is gone, a Keystore that failed this time, bytes that are not
 * a token at all — reads as absent and is left exactly as it is. The causes cannot be told apart reliably: on Android 11 a
 * `getKey` answers null when a binder call fails, Keystore2 wraps every error that is not `KEY_NOT_FOUND` in
 * `UnrecoverableKeyException`, and a failure during `Cipher.init` arrives as a plain `InvalidKeyException`. Calling any of
 * those permanent would wipe a good token on a bad day, so none of them is classified, [read] and [exists] retry on their
 * own, the next [save] overwrites what is there, and [delete] is the only call that removes anything.
 *
 * Every operation holds [lock], so two of them never run at once: two first saves cannot generate two keys under one alias,
 * which would leave ciphertext nobody can open. And a failed [save] undoes itself: [restore] puts the displaced value back
 * when the write reports false or throws, because Android's `commit()` edits memory before writing it and does not roll
 * back, so a read would answer the new token — a restart, the old. A [delete] that could not remove the bytes puts them
 * back the same way, so this process keeps reading the token that is still on the disk.
 */
abstract class SealedTokenStore : FinanzasTokenStore {
    /**
     * The one lock of [save], [read] and [delete]. The phone supplies one object for the whole process, because the
     * Keystore alias and the preference file are shared by every instance; a JVM test supplies its own.
     */
    protected abstract val lock: Any

    /** Encrypt [plain] and encode it with the random IV that made it, as one printable value. */
    protected abstract fun seal(plain: String): String

    /**
     * Decrypt a value [seal] produced: null when these bytes cannot be opened — they are not what [seal] writes, the tag
     * does not verify, the key that made them is gone — and a throw when the platform failed at it. [read] treats both the
     * same: absent, and nothing is changed.
     */
    protected abstract fun open(blob: String): String?

    protected abstract fun blob(): String?

    /** Persist [blob]. False when it did not reach the disk, with the bytes that were there before still in it. */
    protected abstract fun write(blob: String): Boolean

    /**
     * Put [previous] back after a failed [write] or a failed removal in [wipe]; null means there was no token, so the entry
     * is removed. Best effort by contract: it reports nothing, logs nothing, carries no value and never throws.
     */
    protected abstract fun restore(previous: String?)

    /** Remove the stored bytes and then the key: true when the bytes are gone AND the keystore accepted the deletion, false when either removal failed. */
    protected abstract fun wipe(): Boolean

    final override fun save(token: FinanzasToken): Boolean = synchronized(lock) {
        val previous = blob()
        val sealed = try {
            seal(token.value())
        } catch (_: Exception) {
            // Could not encrypt it just now: nothing was written, so what was stored before is untouched.
            return@synchronized false
        }
        val written = try {
            write(sealed)
        } catch (_: Exception) {
            // A write that threw is a write that did not happen: undo it exactly like one that answered false.
            false
        }
        if (!written) restore(previous)
        written
    }

    final override fun read(): FinanzasToken? = synchronized(lock) {
        val stored = blob() ?: return@synchronized null
        val plain = (try {
            open(stored)
        } catch (_: Exception) {
            // Any failure, whichever wrapper it arrives in: absent for this read, and not one byte is touched (S1).
            null
        }) ?: return@synchronized null
        // Bytes that decode but are not a token read as absent too — and they are kept like everything else.
        FinanzasToken.parse(plain)
    }

    final override fun delete(): Boolean = synchronized(lock) { wipe() }

    final override fun exists(): Boolean = read() != null
}
