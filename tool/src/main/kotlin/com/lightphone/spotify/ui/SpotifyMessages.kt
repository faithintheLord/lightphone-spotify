package com.lightphone.spotify.ui

import com.lightphone.spotify.model.SpotifyError

fun spotifyErrorMessage(error: SpotifyError): String = when (error) {
    SpotifyError.NotPaired -> "Pair on your computer, then scan the QR code."
    SpotifyError.NoActiveDevice -> "Start Spotify on a Connect device, or pick one in Devices."
    SpotifyError.PremiumRequired -> "Playback control needs Spotify Premium."
    is SpotifyError.RateLimited -> error.retryAfterSeconds?.let { "Too many requests. Try again in ${it}s." }
        ?: "Too many requests. Try again shortly."
    SpotifyError.QuotaExceeded -> "Spotify API quota reached. Try again later."
    SpotifyError.Network -> "Network error. Check connection and try again."
    is SpotifyError.Unexpected -> "Spotify error (${error.status})."
}