package com.lightphone.spotify.model

sealed class SpotifyError(message: String? = null) : Exception(message) {
    data object NotPaired : SpotifyError()
    data object NoActiveDevice : SpotifyError()
    data object PremiumRequired : SpotifyError()
    data class RateLimited(val retryAfterSeconds: Int?) : SpotifyError()
    data object QuotaExceeded : SpotifyError()
    data object Network : SpotifyError()
    data class Unexpected(val status: Int, val body: String?) : SpotifyError()
}