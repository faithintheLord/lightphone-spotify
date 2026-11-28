package com.lightphone.spotify.model

@JvmInline
value class ClientId(val value: String)

@JvmInline
value class RefreshToken(val value: String)

@JvmInline
value class SpotifyUri(val value: String)

data class Pairing(val clientId: ClientId, val refreshToken: RefreshToken)