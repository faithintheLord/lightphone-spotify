package com.lightphone.spotify.model

sealed interface BrowseRow {
    data class TrackRow(val track: Track) : BrowseRow
    data class AlbumRow(val album: Album) : BrowseRow
    data class ArtistRow(val artist: Artist) : BrowseRow
    data class PlaylistRow(val playlist: Playlist) : BrowseRow
}

data class BrowseSection(
    val heading: String,
    val rows: List<BrowseRow>,
    val note: String? = null,
)

data class BrowsePage(
    val title: String,
    val subtitle: String? = null,
    val playContextUri: SpotifyUri? = null,
    val sections: List<BrowseSection>,
    val truncatedNote: String? = null,
)

sealed interface BrowseSource {
    data class Album(val uri: SpotifyUri, val name: String) : BrowseSource
    data class Playlist(val uri: SpotifyUri, val name: String) : BrowseSource
    data class Artist(val uri: SpotifyUri, val name: String) : BrowseSource
    data object Playlists : BrowseSource
    data object LikedSongs : BrowseSource
    data object SavedAlbums : BrowseSource
    data object FollowedArtists : BrowseSource
    data object RecentlyPlayed : BrowseSource
    data object TopTracks : BrowseSource
    data object TopArtists : BrowseSource
    data class Search(val query: String) : BrowseSource
}

data class SearchResults(
    val query: String,
    val tracks: List<Track>,
    val artists: List<Artist>,
    val albums: List<Album>,
    val playlists: List<Playlist>,
)