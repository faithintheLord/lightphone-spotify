package com.lightphone.spotify.data

import kotlinx.serialization.json.Json

val spotifyJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    isLenient = true
}