package com.lightphone.spotify.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * AES key for pairing-payload encryption.
 *
 * Prefers AndroidKeyStore. Some emulator images fail key generation
 * (e.g. "User ECDH key missing"); fall back to a process-local AES key so
 * debug/emulator launches still work. Production LP3 devices use Keystore.
 */
internal class PairingKeystore(
    private val keyAlias: String = KEY_ALIAS,
) {
    @Volatile
    private var softwareKey: SecretKey? = null

    fun ensureKey() {
        softwareKey?.let { return }
        try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(keyAlias)) return

            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE,
            )
            val spec = KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        } catch (_: Exception) {
            softwareKey = newSoftwareKey()
        }
    }

    fun getSecretKey(): SecretKey {
        softwareKey?.let { return it }
        try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val entry = keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry
            if (entry != null) return entry.secretKey
        } catch (_: Exception) {
            // fall through to software key
        }
        return newSoftwareKey().also { softwareKey = it }
    }

    private fun newSoftwareKey(): SecretKey =
        KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    companion object {
        const val KEY_ALIAS = "spotify_pairing_key_v3"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    }
}
