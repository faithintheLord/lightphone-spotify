package com.lightphone.spotify

import com.lightphone.spotify.model.BrowseRow
import com.lightphone.spotify.model.PlayRequest
import com.lightphone.spotify.model.SpotifyUri
import com.lightphone.spotify.model.Track
import com.lightphone.spotify.ui.playRequestForRow
import kotlin.test.Test
import kotlin.test.assertEquals

class PlaybackActionsTest {
  private val track = Track(
    uri = SpotifyUri("spotify:track:t1"),
    name = "Song",
    artistNames = "Artist",
    albumName = "Album",
    albumUri = SpotifyUri("spotify:album:a1"),
  )

  @Test
  fun prefersCollectionContextOverAlbum() {
    val playlist = SpotifyUri("spotify:playlist:p1")
    val request = playRequestForRow(BrowseRow.TrackRow(track), listUris = null, collectionContext = playlist)
    assertEquals(PlayRequest.Context(playlist, track.uri), request)
  }

  @Test
  fun fallsBackToAlbumWhenNoCollectionContext() {
    val request = playRequestForRow(BrowseRow.TrackRow(track), listUris = null, collectionContext = null)
    assertEquals(PlayRequest.Context(track.albumUri!!, track.uri), request)
  }
}
