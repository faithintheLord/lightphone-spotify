package com.lightphone.spotify.ui.queue

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewModelScope
import com.lightphone.spotify.RemoteApp
import com.lightphone.spotify.model.Queue
import com.lightphone.spotify.model.SpotifyError
import com.lightphone.spotify.ui.spotifyErrorMessage
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightLazyScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QueueUiState(val queue: Queue? = null, val isLoading: Boolean = true, val error: String? = null)

class QueueViewModel(lightContext: com.thelightphone.sdk.SealedLightContext) : LightViewModel<Unit>() {
    private val api = RemoteApp.ensureInitialized(lightContext).api
    private val _state = MutableStateFlow(QueueUiState())
    val state: StateFlow<QueueUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val queue = api.queue()
                withContext(Dispatchers.Main) { _state.update { it.copy(isLoading = false, queue = queue) } }
            } catch (e: SpotifyError) {
                withContext(Dispatchers.Main) { _state.update { it.copy(isLoading = false, error = spotifyErrorMessage(e)) } }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { _state.update { it.copy(isLoading = false, error = spotifyErrorMessage(SpotifyError.Network)) } }
            }
        }
    }
}

class QueueScreen(sealedActivity: SealedLightActivity) : LightScreen<Unit, QueueViewModel>(sealedActivity) {
    override val viewModelClass: Class<QueueViewModel> = QueueViewModel::class.java
    override fun createViewModel(): QueueViewModel = QueueViewModel(lightContext)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val state by viewModel.state.collectAsState()

        LightTheme(colors = themeColors) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background),
            ) {
                LightTopBar(
                    leftButton = LightBarButton.LightIcon(icon = LightIcons.BACK, onClick = { goBack() }),
                    center = LightTopBarCenter.Text("Up Next"),
                )
                when {
                    state.isLoading -> LightText("Loading…", variant = LightTextVariant.Copy, modifier = Modifier.padding(1f.gridUnitsAsDp()))
                    state.error != null -> LightText(state.error!!, variant = LightTextVariant.Copy, modifier = Modifier.padding(1f.gridUnitsAsDp()))
                    else -> {
                        val upcoming = state.queue?.upcoming.orEmpty()
                        LightLazyScrollView(
                            modifier = Modifier.fillMaxSize().padding(start = 1f.gridUnitsAsDp()),
                            uniformItemHeightGridUnits = 3f,
                        ) {
                            items(
                                upcoming.size,
                                key = { index -> "$index:${upcoming[index].uri.value}" },
                            ) { index ->
                                val track = upcoming[index]
                                LightText(
                                    text = "${track.name}\n${track.artistNames}",
                                    variant = LightTextVariant.Detail,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 0.5f.gridUnitsAsDp()),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}