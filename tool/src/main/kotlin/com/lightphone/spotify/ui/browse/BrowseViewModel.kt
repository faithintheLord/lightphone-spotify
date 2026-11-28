package com.lightphone.spotify.ui.browse

import androidx.lifecycle.viewModelScope
import com.lightphone.spotify.RemoteApp
import com.lightphone.spotify.model.BrowsePage
import com.lightphone.spotify.model.BrowseRow
import com.lightphone.spotify.model.BrowseSource
import com.lightphone.spotify.model.PlayRequest
import com.lightphone.spotify.model.SpotifyError
import com.lightphone.spotify.ui.browseSourceForRow
import com.lightphone.spotify.ui.playRequestForRow
import com.lightphone.spotify.ui.spotifyErrorMessage
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BrowseUiState(
    val title: String = "",
    val page: BrowsePage? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val actionMessage: String? = null,
)

class BrowseViewModel(
    lightContext: SealedLightContext,
    private val source: BrowseSource,
) : LightViewModel<Unit>() {
    private val api = RemoteApp.ensureInitialized(lightContext).api
    private val _state = MutableStateFlow(BrowseUiState(title = titleFor(source)))
    val state: StateFlow<BrowseUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val page = api.browse(source)
                withContext(Dispatchers.Main) {
                    _state.update {
                        it.copy(isLoading = false, page = page, title = page.title.ifBlank { titleFor(source) })
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: SpotifyError) {
                withContext(Dispatchers.Main) {
                    _state.update { it.copy(isLoading = false, errorMessage = spotifyErrorMessage(e)) }
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    _state.update { it.copy(isLoading = false, errorMessage = spotifyErrorMessage(SpotifyError.Network)) }
                }
            }
        }
    }

    fun playCollection() {
        val uri = _state.value.page?.playContextUri ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runAction { api.play(PlayRequest.Context(uri)) }
        }
    }

    fun onRow(row: BrowseRow) {
        if (browseSourceForRow(row) != null) return
        val page = _state.value.page ?: return
        val trackUris = page.sections.flatMap { s ->
            s.rows.filterIsInstance<BrowseRow.TrackRow>().map { it.track.uri }
        }
        val request = playRequestForRow(row, trackUris, page.playContextUri) ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runAction { api.play(request) }
        }
    }

    fun childSourceForRow(row: BrowseRow): BrowseSource? = browseSourceForRow(row)

    private suspend fun runAction(block: suspend () -> Unit) {
        try {
            block()
            withContext(Dispatchers.Main) {
                _state.update { it.copy(actionMessage = "Sent to Spotify.") }
            }
        } catch (e: SpotifyError) {
            withContext(Dispatchers.Main) {
                _state.update { it.copy(actionMessage = spotifyErrorMessage(e)) }
            }
        } catch (_: Exception) {
            withContext(Dispatchers.Main) {
                _state.update { it.copy(actionMessage = spotifyErrorMessage(SpotifyError.Network)) }
            }
        }
    }

    fun dismissAction() = _state.update { it.copy(actionMessage = null) }

    companion object {
        fun titleFor(source: BrowseSource): String = when (source) {
            is BrowseSource.Album -> source.name
            is BrowseSource.Artist -> source.name
            is BrowseSource.Playlist -> source.name
            is BrowseSource.Search -> "Search"
            BrowseSource.Playlists -> "Playlists"
            BrowseSource.LikedSongs -> "Liked Songs"
            BrowseSource.SavedAlbums -> "Saved Albums"
            BrowseSource.FollowedArtists -> "Artists"
            BrowseSource.RecentlyPlayed -> "Recently Played"
            BrowseSource.TopTracks -> "Top Songs"
            BrowseSource.TopArtists -> "Top Artists"
        }
    }
}