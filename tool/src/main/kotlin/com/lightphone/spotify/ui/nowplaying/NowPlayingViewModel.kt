package com.lightphone.spotify.ui.nowplaying

import android.view.KeyEvent
import androidx.lifecycle.viewModelScope
import com.lightphone.spotify.RemoteApp
import com.lightphone.spotify.model.BrowseSource
import com.lightphone.spotify.model.NowPlayingItem
import com.lightphone.spotify.model.Playback
import com.lightphone.spotify.model.SpotifyError
import com.lightphone.spotify.model.SpotifyUri
import com.lightphone.spotify.ui.spotifyErrorMessage
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class NowPlayingUiState(
    val playback: Playback = Playback.Idle,
    val displayProgressMs: Long = 0L,
    val isLoading: Boolean = true,
    val message: String? = null,
    val liked: Boolean? = null,
)

class NowPlayingViewModel(lightContext: SealedLightContext) : LightViewModel<Unit>() {
    private val api = RemoteApp.ensureInitialized(lightContext).api
    private val _state = MutableStateFlow(NowPlayingUiState())
    val state: StateFlow<NowPlayingUiState> = _state.asStateFlow()
    private var pollJob: Job? = null
    private var tickJob: Job? = null

    init {
        startPolling()
    }

    override fun onCleared() {
        pollJob?.cancel()
        tickJob?.cancel()
        super.onCleared()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode != KeyEvent.KEYCODE_VOLUME_UP && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) return false
        val active = _state.value.playback as? Playback.Active ?: return false
        val deviceVolume = active.device?.volumePercent ?: 50
        val delta = if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) 5 else -5
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { api.volume(deviceVolume + delta) }
        }
        return true
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) { loadPlayback() }
    }

    fun togglePlay() {
        viewModelScope.launch(Dispatchers.IO) {
            runUserAction {
                when (val pb = _state.value.playback) {
                    is Playback.Active -> if (pb.isPlaying) api.pause() else api.resume()
                    Playback.Idle -> { /* nothing playing */ }
                }
            }
        }
    }

    fun next() = transport { api.next() }
    fun previous() = transport { api.previous() }

    fun toggleShuffle() {
        val on = (_state.value.playback as? Playback.Active)?.shuffle ?: false
        transport { api.shuffle(!on) }
    }

    fun cycleRepeat() {
        val mode = (_state.value.playback as? Playback.Active)?.repeatMode ?: return
        val next = when (mode) {
            com.lightphone.spotify.model.RepeatMode.Off -> "context"
            com.lightphone.spotify.model.RepeatMode.Context -> "track"
            com.lightphone.spotify.model.RepeatMode.Track -> "off"
        }
        transport { api.repeat(next) }
    }

    fun albumSource(): BrowseSource? = trackUri()?.let { track ->
        when (val item = (_state.value.playback as? Playback.Active)?.item) {
            is NowPlayingItem.Song -> item.track.albumUri?.let { uri ->
                BrowseSource.Album(uri, item.track.albumName)
            }
            else -> null
        }
    }

    fun artistSource(): BrowseSource? {
        val item = (_state.value.playback as? Playback.Active)?.item as? NowPlayingItem.Song ?: return null
        val name = item.track.artistNames.split(", ").firstOrNull().orEmpty()
        return BrowseSource.Artist(SpotifyUri("spotify:artist:unknown"), name)
    }

    private fun trackUri(): SpotifyUri? = when (val item = (_state.value.playback as? Playback.Active)?.item) {
        is NowPlayingItem.Song -> item.track.uri
        is NowPlayingItem.Podcast -> item.episode.uri
        null -> null
    }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    private fun transport(block: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) { runUserAction(block) }
    }

    private suspend fun runUserAction(block: suspend () -> Unit) {
        try {
            block()
            loadPlayback()
        } catch (e: SpotifyError) {
            withContext(Dispatchers.Main) { _state.update { it.copy(message = spotifyErrorMessage(e)) } }
        } catch (_: Exception) {
            withContext(Dispatchers.Main) { _state.update { it.copy(message = spotifyErrorMessage(SpotifyError.Network)) } }
        }
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                loadPlayback()
                delay(5_000)
            }
        }
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000)
                val active = _state.value.playback as? Playback.Active ?: continue
                if (!active.isPlaying) continue
                _state.update {
                    val next = (it.displayProgressMs + 1_000).coerceAtMost(active.durationMs)
                    it.copy(displayProgressMs = next)
                }
            }
        }
    }

    private suspend fun loadPlayback() {
        try {
            val playback = api.playback()
            withContext(Dispatchers.Main) {
                val progress = (playback as? Playback.Active)?.progressMs ?: 0L
                _state.update { it.copy(playback = playback, displayProgressMs = progress, isLoading = false) }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: SpotifyError) {
            withContext(Dispatchers.Main) {
                _state.update { it.copy(isLoading = false, message = spotifyErrorMessage(e)) }
            }
        } catch (_: Exception) {
            withContext(Dispatchers.Main) {
                _state.update { it.copy(isLoading = false, message = spotifyErrorMessage(SpotifyError.Network)) }
            }
        }
    }
}