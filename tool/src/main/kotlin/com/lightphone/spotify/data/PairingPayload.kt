package com.lightphone.spotify.data

import com.lightphone.spotify.model.ClientId
import kotlinx.serialization.Serializable

/**
 * Short-lived OAuth authorization code carried in the pairing QR.
 * The phone exchanges this for a refresh token; the QR never embeds the refresh token.
 */
data class PairingAuthCode(
    val clientId: ClientId,
    val code: String,
    val codeVerifier: String,
    val redirectUri: String,
)

@Serializable
private data class PairingPayloadDto(
    val v: Int,
    val client_id: String,
    val code: String? = null,
    val code_verifier: String? = null,
    val redirect_uri: String? = null,
    val refresh_token: String? = null,
)

fun parsePairingPayload(raw: String): Result<PairingAuthCode> = runCatching {
    val dto = spotifyJson.decodeFromString<PairingPayloadDto>(raw.trim())
    require(dto.v == 2) {
        if (dto.refresh_token != null) {
            "Refresh-token QR codes are no longer accepted. Re-pair from the pairing page."
        } else {
            "Unsupported pairing version ${dto.v}"
        }
    }
    val clientId = dto.client_id.trim().lowercase()
    require(clientId.matches(Regex("[0-9a-f]{32}"))) { "Invalid client_id" }
    val code = dto.code?.trim().orEmpty()
    require(code.isNotEmpty()) { "Missing authorization code" }
    val verifier = dto.code_verifier?.trim().orEmpty()
    require(verifier.isNotEmpty()) { "Missing code_verifier" }
    val redirect = dto.redirect_uri?.trim().orEmpty()
    require(redirect.startsWith("http://") || redirect.startsWith("https://")) { "Invalid redirect_uri" }
    PairingAuthCode(ClientId(clientId), code, verifier, redirect)
}
