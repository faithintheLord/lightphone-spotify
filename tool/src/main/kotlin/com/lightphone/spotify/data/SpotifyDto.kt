package com.lightphone.spotify.data

import com.lightphone.spotify.model.Album
import com.lightphone.spotify.model.Artist
import com.lightphone.spotify.model.Device
import com.lightphone.spotify.model.Episode
import com.lightphone.spotify.model.NowPlayingItem
import com.lightphone.spotify.model.Playback
import com.lightphone.spotify.model.Playlist
import com.lightphone.spotify.model.Queue
import com.lightphone.spotify.model.RepeatMode
import com.lightphone.spotify.model.SpotifyUri
import com.lightphone.spotify.model.Track
import com.lightphone.spotify.model.UserProfile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PagingDto<T>(val items: List<T> = emptyList(), val total: Int? = null)

@Serializable
data class SimplifiedTrackDto(
    val uri: String,
    val name: String,
    val artists: List<NamedDto> = emptyList(),
    val album: NamedDto? = null,
)

@Serializable
data class TrackDto(
    val uri: String,
    val name: String,
    val artists: List<NamedDto> = emptyList(),
    val album: AlbumRefDto? = null,
    val duration_ms: Long? = null,
)

@Serializable
data class AlbumRefDto(val uri: String? = null, val name: String = "")

@Serializable
data class NamedDto(val uri: String? = null, val name: String)

@Serializable
data class SimplifiedAlbumDto(
    val uri: String,
    val name: String,
    val artists: List<NamedDto> = emptyList(),
)

@Serializable
data class AlbumDto(
    val uri: String,
    val name: String,
    val artists: List<NamedDto> = emptyList(),
    val tracks: PagingDto<SimplifiedTrackDto>? = null,
)

@Serializable
data class SimplifiedArtistDto(val uri: String, val name: String)

@Serializable
data class SimplifiedPlaylistDto(
    val uri: String,
    val name: String,
    val owner: NamedDto? = null,
    val tracks: ItemCountDto? = null,
    val items: ItemCountDto? = null,
)

@Serializable
data class ItemCountDto(val total: Int? = null)

@Serializable
data class PlaylistMetaDto(
    val uri: String,
    val name: String,
    val owner: NamedDto? = null,
)

@Serializable
data class PlaylistItemDto(
    val item: TrackOrEpisodeDto? = null,
    /** Pre–Feb 2026 field name; kept so older fixture payloads still decode. */
    val track: TrackOrEpisodeDto? = null,
) {
    fun content(): TrackOrEpisodeDto? = item ?: track
}

@Serializable
data class TrackOrEpisodeDto(
    val uri: String? = null,
    val name: String? = null,
    val artists: List<NamedDto>? = null,
    val album: AlbumRefDto? = null,
)

@Serializable
data class UserDto(val id: String, @SerialName("display_name") val displayName: String? = null)

@Serializable
data class DeviceDto(
    val id: String? = null,
    val name: String,
    val type: String,
    @SerialName("is_active") val isActive: Boolean = false,
    @SerialName("volume_percent") val volumePercent: Int? = null,
)

@Serializable
data class DevicesResponseDto(val devices: List<DeviceDto> = emptyList())

@Serializable
data class PlayerDto(
    val device: DeviceDto? = null,
    @SerialName("is_playing") val isPlaying: Boolean = false,
  val item: PlayerItemDto? = null,
    @SerialName("progress_ms") val progressMs: Long? = null,
    @SerialName("shuffle_state") val shuffleState: Boolean = false,
    @SerialName("repeat_state") val repeatState: String = "off",
)

@Serializable
data class PlayerItemDto(
    val uri: String? = null,
    val name: String? = null,
    val artists: List<NamedDto>? = null,
    val album: AlbumRefDto? = null,
    @SerialName("duration_ms") val durationMs: Long? = null,
    val show: NamedDto? = null,
    val type: String? = null,
)

@Serializable
data class QueueDto(
    @SerialName("currently_playing") val currentlyPlaying: TrackDto? = null,
    val queue: List<TrackDto> = emptyList(),
)

@Serializable
data class SearchResponseDto(
    val tracks: PagingDto<TrackDto>? = null,
    val artists: PagingDto<SimplifiedArtistDto>? = null,
    val albums: PagingDto<SimplifiedAlbumDto>? = null,
    val playlists: PagingDto<SimplifiedPlaylistDto>? = null,
)

@Serializable
data class SpotifyErrorBodyDto(val error: SpotifyErrorInnerDto? = null)

@Serializable
data class SpotifyErrorInnerDto(
    val status: Int? = null,
    val message: String? = null,
    val reason: String? = null,
)

fun TrackDto.toTrack(): Track = Track(
    uri = SpotifyUri(uri),
    name = name,
    artistNames = artists.joinToString { it.name },
    albumName = album?.name.orEmpty(),
    albumUri = album?.uri?.let { SpotifyUri(it) },
)

fun SimplifiedTrackDto.toTrack(): Track = Track(
    uri = SpotifyUri(uri),
    name = name,
    artistNames = artists.joinToString { it.name },
    albumName = album?.name.orEmpty(),
    albumUri = album?.uri?.let { SpotifyUri(it) },
)

fun SimplifiedAlbumDto.toAlbum(): Album = Album(
    uri = SpotifyUri(uri),
    name = name,
    artistNames = artists.joinToString { it.name },
)

fun SimplifiedArtistDto.toArtist(): Artist = Artist(SpotifyUri(uri), name)

fun SimplifiedPlaylistDto.toPlaylist(): Playlist = Playlist(
    uri = SpotifyUri(uri),
    name = name,
    ownerName = owner?.name.orEmpty(),
    trackCount = items?.total ?: tracks?.total,
)

fun UserDto.toProfile(): UserProfile = UserProfile(id, displayName.orEmpty().ifBlank { id })

fun DeviceDto.toDevice(): Device = Device(
    id = id.orEmpty(),
    name = name,
    type = type,
    isActive = isActive,
    volumePercent = volumePercent,
)

fun PlayerDto.toPlayback(): Playback {
    val item = item ?: return Playback.Idle
    val now = item.toNowPlayingItem() ?: return Playback.Idle
    return Playback.Active(
        item = now,
        device = device?.toDevice(),
        progressMs = progressMs ?: 0L,
        durationMs = item.durationMs ?: 0L,
        isPlaying = isPlaying,
        shuffle = shuffleState,
        repeatMode = when (repeatState) {
            "track" -> RepeatMode.Track
            "context" -> RepeatMode.Context
            else -> RepeatMode.Off
        },
    )
}

fun PlayerItemDto.toNowPlayingItem(): NowPlayingItem? {
    if (type == "episode" || show != null) {
        val epName = name ?: return null
        val uriValue = uri ?: return null
        return NowPlayingItem.Podcast(
            Episode(SpotifyUri(uriValue), epName, show?.name.orEmpty()),
        )
    }
    val uriValue = uri ?: return null
    val trackName = name ?: return null
    return NowPlayingItem.Song(
        Track(
            uri = SpotifyUri(uriValue),
            name = trackName,
            artistNames = artists?.joinToString { it.name }.orEmpty(),
            albumName = album?.name.orEmpty(),
            albumUri = album?.uri?.let { SpotifyUri(it) },
        ),
    )
}

fun QueueDto.toQueue(): Queue = Queue(
    current = currentlyPlaying?.toTrack()?.let { NowPlayingItem.Song(it) },
    upcoming = queue.map { it.toTrack() },
)