package com.kenai.android.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.kenai.android.core.SealedTokenStore
import com.kenai.android.core.TokenUnrecoverableException
import java.security.InvalidKeyException
import java.security.KeyStore
import java.security.UnrecoverableKeyException
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The finanzas token at rest (KN-37 S1): AES-GCM with a 256-bit key the Android Keystore generates and never exports, the
 * random IV stored in front of the ciphertext, both in a preference file of this app's own. Nothing of it leaves the
 * phone: `allowBackup="false"` and `res/xml/backup_rules.xml` / `res/xml/data_extraction_rules.xml` exclude every domain.
 *
 * Deliberately thin: the logic a JVM test can run is [SealedTokenStore]; this class is the Keystore and the file, and the
 * Keystore cannot run in a unit test — UNVERIFIED on a device.
 *
 * [open] raises [TokenUnrecoverableException] for the causes that are permanent and only those, so the store wipes the
 * bytes only when nothing could ever open them again (advisory B): a value that is not the base64 this app writes or that
 * has no IV and no ciphertext at all, an authentication tag that does not verify ([AEADBadTagException]: altered bytes, or
 * a key that is not the one that made them), an alias that is absent or whose key is [UnrecoverableKeyException], and a key
 * the Keystore refuses ([InvalidKeyException], which is what a
 * `android.security.keystore.KeyPermanentlyInvalidatedException` is). Everything the Keystore can fail at *this time* —
 * loading it, reading the key — is left to propagate as it is, so the store keeps the bytes and a later read recovers.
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

    override fun open(blob: String): String {
        val raw = raw(blob)
        if (raw.size <= IV_BYTES) throw TokenUnrecoverableException()
        val key = existingKey()
        return try {
            val cipher = Cipher.getInstance(TRANSFORM).apply {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, raw, 0, IV_BYTES))
            }
            String(cipher.doFinal(raw, IV_BYTES, raw.size - IV_BYTES), Charsets.UTF_8)
        } catch (_: AEADBadTagException) {
            throw TokenUnrecoverableException()
        } catch (_: InvalidKeyException) {
            // A key that is gone, invalidated or unusable: those bytes can never be opened with what is there now.
            throw TokenUnrecoverableException()
        }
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
     */
    override fun wipe(): Boolean {
        if (!prefs.edit().remove(PREF).commit()) return false
        return try {
            keystore().deleteEntry(ALIAS)
            true
        } catch (_: Exception) {
            false
        }
    }

    /** The stored value as bytes, or [TokenUnrecoverableException] when it is not what [seal] writes: those bytes never decode. */
    private fun raw(blob: String): ByteArray = try {
        Base64.decode(blob, Base64.NO_WRAP)
    } catch (_: IllegalArgumentException) {
        throw TokenUnrecoverableException()
    }

    /** The key that must have made the stored bytes. Nothing is generated for a read: a new key could not decrypt them. */
    private fun existingKey(): SecretKey = try {
        (keystore().getKey(ALIAS, null) as? SecretKey) ?: throw TokenUnrecoverableException()
    } catch (_: UnrecoverableKeyException) {
        throw TokenUnrecoverableException()
    }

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
