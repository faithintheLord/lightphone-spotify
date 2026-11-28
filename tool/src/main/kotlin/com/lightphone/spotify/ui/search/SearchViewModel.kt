package com.lightphone.spotify.ui.search

import androidx.lifecycle.viewModelScope
import com.lightphone.spotify.RemoteApp
import com.lightphone.spotify.model.SpotifyError
import com.lightphone.spotify.ui.spotifyErrorMessage
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SearchUiState(
    val query: String = "",
    val showEditor: Boolean = false,
    val editorSession: Int = 0,
    val isSearching: Boolean = false,
    val errorMessage: String? = null,
    val navigateQuery: String? = null,
)

class SearchViewModel(lightContext: SealedLightContext) : LightViewModel<String>() {
    private val api = RemoteApp.ensureInitialized(lightContext).api
    private var searchJob: Job? = null
    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    override fun onBackPressed(): Boolean {
        if (!_state.value.showEditor) return false
        cancelEditor()
        return true
    }

    fun openEditor() {
        _state.update { it.copy(showEditor = true, editorSession = it.editorSession + 1) }
    }

    fun cancelEditor() {
        _state.update { it.copy(showEditor = false) }
    }

    fun submitQuery(raw: CharSequence) {
        val query = raw.toString().trim()
        searchJob?.cancel()
        _state.update { it.copy(query = query, showEditor = false, isSearching = query.isNotEmpty(), errorMessage = null) }
        if (query.isEmpty()) return
        searchJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                api.search(query)
                withContext(Dispatchers.Main) {
                    _state.update { it.copy(isSearching = false, navigateQuery = query) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: SpotifyError) {
                withContext(Dispatchers.Main) {
                    _state.update { it.copy(isSearching = false, errorMessage = spotifyErrorMessage(e)) }
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    _state.update { it.copy(isSearching = false, errorMessage = spotifyErrorMessage(SpotifyError.Network)) }
                }
            }
        }
    }

    fun consumeNavigate() = _state.update { it.copy(navigateQuery = null) }
}