package com.lightphone.spotify

import com.lightphone.spotify.data.PairingStore
import com.lightphone.spotify.data.SpotifyApi
import com.lightphone.spotify.data.SpotifyAuth
import com.thelightphone.sdk.SealedLightContext

class RemoteApp private constructor(
    val pairingStore: PairingStore,
    val auth: SpotifyAuth,
    val api: SpotifyApi,
) {
    companion object {
        @Volatile
        private var instance: RemoteApp? = null

        fun get(): RemoteApp = instance ?: error("RemoteApp not initialized")

        fun ensureInitialized(lightContext: SealedLightContext): RemoteApp {
            return instance ?: synchronized(this) {
                instance ?: create(lightContext).also { instance = it }
            }
        }

        private fun create(lightContext: SealedLightContext): RemoteApp {
            val pairingStore = PairingStore(lightContext.dataStore)
            val auth = SpotifyAuth(pairingStore)
            return RemoteApp(pairingStore, auth, SpotifyApi(auth))
        }
    }
}