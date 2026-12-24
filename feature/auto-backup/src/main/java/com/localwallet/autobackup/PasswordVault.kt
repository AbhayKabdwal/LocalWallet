package com.localwallet.autobackup

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.localwallet.base.legacy.SharedPrefs
import timber.log.Timber
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject

/**
 * Keeps the backup password so scheduled backups can run unattended.
 *
 * It is encrypted with a key that lives in the phone's key storage and can't
 * be copied off it, so the stored value is useless anywhere else.
 */
class PasswordVault @Inject constructor(private val prefs: SharedPrefs) {

    /** False if the phone's key storage isn't working. */
    fun save(password: String): Boolean = try {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, newKey()) }
        val encrypted = cipher.doFinal(password.toByteArray())
        prefs.putString(STORED, listOf(cipher.iv, encrypted).joinToString(":") { it.encoded() })
        true
    } catch (e: GeneralSecurityException) {
        Timber.e(e, "Can't store the backup password")
        false
    }

    fun load(): String? = try {
        val parts = prefs.getString(STORED, null)?.split(":")
        val key = keyStore().getKey(ALIAS, null) as? SecretKey
        if (parts == null || key == null) {
            null
        } else {
            val (iv, encrypted) = parts.map { Base64.decode(it, Base64.NO_WRAP) }
            Cipher.getInstance(TRANSFORMATION)
                .apply { init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv)) }
                .doFinal(encrypted)
                .toString(Charsets.UTF_8)
        }
    } catch (e: GeneralSecurityException) {
        Timber.e(e, "Can't read the backup password")
        null
    }

    fun clear() {
        prefs.remove(STORED)
        try {
            keyStore().deleteEntry(ALIAS)
        } catch (e: GeneralSecurityException) {
            Timber.e(e, "Can't delete the backup key")
        }
    }

    private fun keyStore(): KeyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }

    private fun newKey(): SecretKey = KeyGenerator
        .getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
        .apply {
            init(
                KeyGenParameterSpec.Builder(
                    ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build()
            )
        }
        .generateKey()

    private fun ByteArray.encoded(): String = Base64.encodeToString(this, Base64.NO_WRAP)

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
        const val ALIAS = "auto_backup_password"
        const val STORED = "auto_backup_password"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_BITS = 128
    }
}
