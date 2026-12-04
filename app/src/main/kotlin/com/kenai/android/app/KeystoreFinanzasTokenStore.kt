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
 * The finanzas token at rest (KN-37 S1): AES-GCM with a 256-bit key the Android Keystore generates and never exports, the
 * random IV stored in front of the ciphertext, both in a preference file of this app's own. Nothing of it leaves the
 * phone: `allowBackup="false"` and `res/xml/backup_rules.xml` / `res/xml/data_extraction_rules.xml` exclude every domain.
 *
 * Deliberately thin: the logic a JVM test can run is [SealedTokenStore]; this class is the Keystore and the file, and the
 * Keystore cannot run in a unit test — UNVERIFIED on a device.
 */
class KeystoreFinanzasTokenStore(context: Context) : SealedTokenStore() {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun seal(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORM).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + ciphertext, Base64.NO_WRAP)
    }

    override fun open(blob: String): String {
        val raw = Base64.decode(blob, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORM).apply {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, raw, 0, IV_BYTES))
        }
        return String(cipher.doFinal(raw, IV_BYTES, raw.size - IV_BYTES), Charsets.UTF_8)
    }

    override fun blob(): String? = prefs.getString(PREF, null)

    override fun write(blob: String) {
        prefs.edit().putString(PREF, blob).apply()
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
            KeyStore.getInstance(KEYSTORE).apply { load(null) }.deleteEntry(ALIAS)
            true
        } catch (_: Exception) {
            false
        }
    }

    /** This app's AES key: made on first use, never exportable, never tied to the screen lock (the token is read unattended). */
    private fun key(): SecretKey {
        val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build(),
            )
        }.generateKey()
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "kenai_finanzas_key"
        const val TRANSFORM = "AES/GCM/NoPadding"
        const val FILE = "kenai_finanzas"
        const val PREF = "token"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}
