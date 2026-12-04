package com.kenai.android.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.kenai.android.core.SealedTokenStore
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The finanzas credentials at rest (KN-37 S1, WU1d): the Access client id, the Access client secret and the device token,
 * sealed together as ONE value with AES-GCM and a 256-bit key the Android Keystore generates and never exports, the random IV
 * stored in front of the ciphertext, all of it in a preference file of this app's own. Nothing of it leaves the phone:
 * `allowBackup="false"` and `res/xml/backup_rules.xml` / `res/xml/data_extraction_rules.xml` exclude every domain.
 *
 * Deliberately thin: the logic a JVM test can run is [SealedTokenStore]; this class is the Keystore and the file, and the
 * Keystore cannot run in a unit test — UNVERIFIED on a device.
 *
 * A value this class cannot open is never removed here, and no cause is called permanent: [open] answers null where it can
 * tell without asking the Keystore (the blob is not even base64, or has no IV and no ciphertext), and every other failure —
 * loading the Keystore, reading the key, a tag that does not verify, a key the Keystore refuses — is left to propagate so the
 * store reads it as absent and keeps the bytes. On Android 11 a `getKey` answers null when a binder call fails, Keystore2
 * wraps every error that is not `KEY_NOT_FOUND` in `UnrecoverableKeyException`, and a failure during `Cipher.init` arrives as
 * a plain `InvalidKeyException`: none of those can be told apart from a permanent one reliably, so none is classified and
 * nothing is wiped on a read. Only [wipe], which is [SealedTokenStore.delete], removes anything.
 *
 * Every operation of the store holds one lock ([lock]), and it is the same object for the whole process: the alias and the
 * file are, so two first saves cannot generate two keys under one alias and leave ciphertext nobody can open (advisory D).
 * That two threads really interleave on a device is UNVERIFIED: only the JVM can show the store's wait, not the Keystore's.
 */
class KeystoreFinanzasTokenStore(context: Context) : SealedTokenStore() {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** One lock for the whole process, not one per instance: the alias and the preference file are shared. */
    override val lock: Any = LOCK

    override fun seal(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORM).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + ciphertext, Base64.NO_WRAP)
    }

    /**
     * Null when these bytes cannot be opened and nothing had to be asked: they are not the base64 [seal] writes, or they
     * have no IV and no ciphertext. Everything else — the Keystore, the key, the tag — propagates, and the store reads it as
     * absent with the bytes untouched.
     */
    override fun open(blob: String): String? {
        val raw = base64(blob) ?: return null
        if (raw.size <= IV_BYTES) return null
        val key = existingKey() ?: return null
        val cipher = Cipher.getInstance(TRANSFORM).apply {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, raw, 0, IV_BYTES))
        }
        return String(cipher.doFinal(raw, IV_BYTES, raw.size - IV_BYTES), Charsets.UTF_8)
    }

    override fun blob(): String? = prefs.getString(PREF, null)

    /** Puts [previous] back, ignoring `commit()`'s Boolean on purpose: Android's commit edits the process's in-memory preferences BEFORE it tries the disk, so this process reads the previous value again even when the disk still refuses it. */
    override fun restore(previous: String?) {
        if (previous == null) prefs.edit().remove(PREF).commit() else prefs.edit().putString(PREF, previous).commit()
    }

    /**
     * Synchronous and with its own result. `.apply()` would return before the disk answered, so a write that failed would
     * look like a saved token until the next restart; `commit()` answers, and a failed one leaves the previous bytes in
     * place (advisory C).
     */
    override fun write(blob: String): Boolean {
        if (!prefs.edit().putString(PREF, blob).commit()) return false
        return true
    }

    /**
     * The bytes go first (synchronously, with their result), then ONE unconditional `deleteEntry` of the key: true means
     * the stored bytes are gone AND the Keystore accepted the deletion without throwing. What a JVM cannot prove — and this
     * does not claim — is that the alias is really absent: deleting an absent alias is a no-op on Android, and
     * `containsAlias` reports null metadata for a lookup failure as well as for a missing alias, so it gates nothing and
     * proves nothing here. Any failure is reported as false, never logged, never carrying the value.
     *
     * A removal the disk refuses is put back before returning: Android's `commit()` clears the value from this process's
     * memory first and does not restore it when the write fails, so without this a false [delete] would leave the app
     * reading no token while the disk still held one. That second write is best effort, exactly like [restore] in a save.
     */
    override fun wipe(): Boolean {
        val previous = blob()
        if (prefs.edit().remove(PREF).commit()) {
            return try {
                keystore().deleteEntry(ALIAS)
                true
            } catch (_: Exception) {
                false
            }
        }
        restore(previous)
        return false
    }

    /** The stored value as bytes, or null when it is not base64 at all: those bytes never decode. */
    private fun base64(blob: String): ByteArray? = try {
        Base64.decode(blob, Base64.NO_WRAP)
    } catch (_: IllegalArgumentException) {
        null
    }

    /** The key that must have made the stored bytes, or null when the alias has none: nothing is generated for a read, because a new key could not decrypt them. A lookup that fails is left to propagate. */
    private fun existingKey(): SecretKey? = keystore().getKey(ALIAS, null) as? SecretKey

    private fun keystore(): KeyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }

    /** This app's AES key: made on first use, never exportable, never tied to the screen lock (the token is read unattended). */
    private fun key(): SecretKey =
        (keystore().getKey(ALIAS, null) as? SecretKey) ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build(),
            )
        }.generateKey()

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "kenai_finanzas_key"
        const val TRANSFORM = "AES/GCM/NoPadding"
        const val FILE = "kenai_finanzas"
        const val PREF = "token"
        const val IV_BYTES = 12
        const val TAG_BITS = 128

        /** The one lock of the whole process: see [lock]. */
        val LOCK = Any()
    }
}
