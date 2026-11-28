package com.lightphone.spotify.model

data class Track(
    val uri: SpotifyUri,
    val name: String,
    val artistNames: String,
    val albumName: String,
    val albumUri: SpotifyUri?,
)

data class Episode(
    val uri: SpotifyUri,
    val name: String,
    val showName: String,
)

data class Album(
    val uri: SpotifyUri,
    val name: String,
    val artistNames: String,
)

data class Artist(
    val uri: SpotifyUri,
    val name: String,
)

data class Playlist(
    val uri: SpotifyUri,
    val name: String,
    val ownerName: String,
    val trackCount: Int?,
)

data class Device(
    val id: String,
    val name: String,
    val type: String,
    val isActive: Boolean,
    val volumePercent: Int?,
)

data class UserProfile(
    val id: String,
    val displayName: String,
)

sealed interface Playback {
    data object Idle : Playback

    data class Active(
        val item: NowPlayingItem,
        val device: Device?,
        val progressMs: Long,
        val durationMs: Long,
        val isPlaying: Boolean,
        val shuffle: Boolean,
        val repeatMode: RepeatMode,
    ) : Playback
}

sealed interface NowPlayingItem {
    data class Song(val track: Track) : NowPlayingItem
    data class Podcast(val episode: Episode) : NowPlayingItem
}

enum class RepeatMode { Off, Context, Track }

data class Queue(val current: NowPlayingItem?, val upcoming: List<Track>)