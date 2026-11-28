package com.lightphone.spotify.ui

import com.lightphone.spotify.model.BrowseRow
import com.lightphone.spotify.model.BrowseSource
import com.lightphone.spotify.model.PlayRequest
import com.lightphone.spotify.model.SpotifyUri

fun playRequestForRow(
    row: BrowseRow,
    listUris: List<SpotifyUri>?,
    collectionContext: SpotifyUri?,
): PlayRequest? = when (row) {
    is BrowseRow.TrackRow -> {
        collectionContext?.let { ctx ->
            PlayRequest.Context(ctx, row.track.uri)
        } ?: row.track.albumUri?.let { album ->
            PlayRequest.Context(album, row.track.uri)
        } ?: listUris?.let { uris ->
            PlayRequest.Tracks(uris, row.track.uri)
        } ?: PlayRequest.Tracks(listOf(row.track.uri))
    }
    is BrowseRow.AlbumRow -> PlayRequest.Context(row.album.uri)
    is BrowseRow.PlaylistRow -> PlayRequest.Context(row.playlist.uri)
    is BrowseRow.ArtistRow -> null
}

fun browseSourceForRow(row: BrowseRow): BrowseSource? = when (row) {
    is BrowseRow.AlbumRow -> BrowseSource.Album(row.album.uri, row.album.name)
    is BrowseRow.PlaylistRow -> BrowseSource.Playlist(row.playlist.uri, row.playlist.name)
    is BrowseRow.ArtistRow -> BrowseSource.Artist(row.artist.uri, row.artist.name)
    is BrowseRow.TrackRow -> null
}

fun labelForRow(row: BrowseRow): String = when (row) {
    is BrowseRow.TrackRow -> "${row.track.name}\n${row.track.artistNames}"
    is BrowseRow.AlbumRow -> "${row.album.name}\n${row.album.artistNames}"
    is BrowseRow.ArtistRow -> row.artist.name
    is BrowseRow.PlaylistRow -> "${row.playlist.name}\n${row.playlist.ownerName}"
}
