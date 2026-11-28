package com.lightphone.spotify.model

sealed interface PlayRequest {
    data class Context(val contextUri: SpotifyUri, val offset: SpotifyUri? = null) : PlayRequest
    data class Tracks(val uris: List<SpotifyUri>, val offset: SpotifyUri? = null) : PlayRequest
}