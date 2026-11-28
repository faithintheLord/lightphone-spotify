package com.lightphone.spotify.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lightphone.spotify.model.ClientId
import com.lightphone.spotify.model.Pairing
import com.lightphone.spotify.model.RefreshToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class PairingStore(
    private val dataStore: DataStore<Preferences>,
) {
    private val cipher = PairingCipher()
    val pairing: Flow<Pairing?> = dataStore.data.map { prefs ->
        val blob = prefs[ENCRYPTED_PAIRING] ?: return@map null
        runCatching {
            val json = cipher.decrypt(blob.decodeHex())
            val dto = jsonCodec.decodeFromString<StoredPairingDto>(json)
            Pairing(ClientId(dto.clientId), RefreshToken(dto.refreshToken))
        }.getOrNull()
    }

    suspend fun save(pairing: Pairing) {
        val json = jsonCodec.encodeToString(
            StoredPairingDto(pairing.clientId.value, pairing.refreshToken.value),
        )
        val blob = cipher.encrypt(json).encodeHex()
        dataStore.edit { it[ENCRYPTED_PAIRING] = blob }
    }

    suspend fun clear() {
        dataStore.edit { it.remove(ENCRYPTED_PAIRING) }
    }

    companion object {
        private val ENCRYPTED_PAIRING = stringPreferencesKey("encrypted_pairing")
        private val jsonCodec = Json { ignoreUnknownKeys = true }

        private fun ByteArray.encodeHex(): String = joinToString("") { "%02x".format(it) }
        private fun String.decodeHex(): ByteArray {
            check(length % 2 == 0)
            return chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        }
    }
}

@kotlinx.serialization.Serializable
private data class StoredPairingDto(val clientId: String, val refreshToken: String)