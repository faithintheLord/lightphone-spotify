package com.lightphone.spotify.data

import com.lightphone.spotify.model.ClientId
import com.lightphone.spotify.model.Pairing
import com.lightphone.spotify.model.RefreshToken
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class PairingPayloadDto(
    val v: Int,
    val client_id: String,
    val refresh_token: String,
)

fun parsePairingPayload(raw: String): Result<Pairing> = runCatching {
    val dto = Json { ignoreUnknownKeys = true }.decodeFromString<PairingPayloadDto>(raw.trim())
    require(dto.v == 1) { "Unsupported pairing version ${dto.v}" }
    val clientId = dto.client_id.trim()
    require(clientId.matches(Regex("[0-9a-f]{32}"))) { "Invalid client_id" }
    val refresh = dto.refresh_token.trim()
    require(refresh.isNotEmpty()) { "Missing refresh_token" }
    Pairing(ClientId(clientId), RefreshToken(refresh))
}