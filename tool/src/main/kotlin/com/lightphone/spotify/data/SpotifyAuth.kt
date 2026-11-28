package com.lightphone.spotify.data

import com.lightphone.spotify.model.Pairing
import com.lightphone.spotify.model.RefreshToken
import com.lightphone.spotify.model.SpotifyError
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class SpotifyAuth(
    private val pairingStore: PairingStore,
    private val client: HttpClient = defaultAuthClient(),
) {
    private val mutex = Mutex()
    private var cachedAccessToken: String? = null
    private var expiresAtMs: Long = 0L

    suspend fun requirePairing(): Pairing {
        return pairingStore.pairing.first() ?: throw SpotifyError.NotPaired
    }

    fun clearSession() {
        cachedAccessToken = null
        expiresAtMs = 0L
    }

    suspend fun exchangeAuthorizationCode(payload: PairingAuthCode): Pairing {
        val response = client.post("https://accounts.spotify.com/api/token") {
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("grant_type", "authorization_code")
                        append("code", payload.code)
                        append("redirect_uri", payload.redirectUri)
                        append("client_id", payload.clientId.value)
                        append("code_verifier", payload.codeVerifier)
                    },
                ),
            )
        }
        when (response.status) {
            HttpStatusCode.OK -> {
                val body: TokenResponse = response.body()
                val refresh = body.refreshToken
                    ?: throw SpotifyError.Unexpected(response.status.value, "No refresh_token in token response")
                val pairing = Pairing(payload.clientId, RefreshToken(refresh))
                pairingStore.save(pairing)
                cachedAccessToken = body.accessToken
                expiresAtMs = System.currentTimeMillis() + (body.expiresIn * 1000L)
                return pairing
            }
            else -> {
                val raw = runCatching { response.body<String>() }.getOrDefault("")
                throw SpotifyError.Unexpected(response.status.value, raw.ifBlank { null })
            }
        }
    }

    suspend fun getAccessToken(forceRefresh: Boolean = false): String {
        if (!forceRefresh) {
            val token = cachedAccessToken
            if (token != null && System.currentTimeMillis() < expiresAtMs - 30_000) {
                return token
            }
        }
        return mutex.withLock {
            if (!forceRefresh) {
                val token = cachedAccessToken
                if (token != null && System.currentTimeMillis() < expiresAtMs - 30_000) {
                    return@withLock token
                }
            }
            refreshLocked()
        }
    }

    private suspend fun refreshLocked(): String {
        val pairing = pairingStore.pairing.first() ?: throw SpotifyError.NotPaired
        val response = client.post("https://accounts.spotify.com/api/token") {
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("grant_type", "refresh_token")
                        append("refresh_token", pairing.refreshToken.value)
                        append("client_id", pairing.clientId.value)
                    },
                ),
            )
        }
        when (response.status) {
            HttpStatusCode.OK -> {
                val body: TokenResponse = response.body()
                if (body.refreshToken != null) {
                    pairingStore.save(pairing.copy(refreshToken = RefreshToken(body.refreshToken)))
                }
                cachedAccessToken = body.accessToken
                expiresAtMs = System.currentTimeMillis() + (body.expiresIn * 1000L)
                return body.accessToken
            }
            HttpStatusCode.BadRequest -> {
                val raw = runCatching { response.body<String>() }.getOrDefault("")
                if (raw.contains("invalid_grant")) {
                    pairingStore.clear()
                    clearSession()
                    throw SpotifyError.NotPaired
                }
                throw SpotifyError.Unexpected(response.status.value, raw)
            }
            else -> throw SpotifyError.Unexpected(response.status.value, null)
        }
    }

    companion object {
        private fun defaultAuthClient() = HttpClient(OkHttp) {
            install(ContentNegotiation) { json(spotifyJson) }
        }
    }
}

@Serializable
private data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("expires_in") val expiresIn: Int,
    @SerialName("refresh_token") val refreshToken: String? = null,
)
