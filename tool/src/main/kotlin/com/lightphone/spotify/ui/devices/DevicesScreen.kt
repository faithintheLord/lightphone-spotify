package com.lightphone.spotify.ui.devices

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import com.lightphone.spotify.model.Device
import com.lightphone.spotify.model.SpotifyError
import com.lightphone.spotify.ui.spotifyErrorMessage
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightFullscreenModal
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
import com.thelightphone.sdk.ui.lightClickable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DevicesUiState(
    val devices: List<Device> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val message: String? = null,
)

class DevicesViewModel(lightContext: com.thelightphone.sdk.SealedLightContext) : LightViewModel<Unit>() {
    private val api = RemoteApp.ensureInitialized(lightContext).api
    private val _state = MutableStateFlow(DevicesUiState())
    val state: StateFlow<DevicesUiState> = _state.asStateFlow()

    init { reload() }

    fun reload() {
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val devices = api.devices()
                withContext(Dispatchers.Main) { _state.update { it.copy(isLoading = false, devices = devices) } }
            } catch (e: SpotifyError) {
                withContext(Dispatchers.Main) { _state.update { it.copy(isLoading = false, error = spotifyErrorMessage(e)) } }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { _state.update { it.copy(isLoading = false, error = spotifyErrorMessage(SpotifyError.Network)) } }
            }
        }
    }

    fun select(device: Device) {
        if (device.id.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                api.transfer(device.id)
                withContext(Dispatchers.Main) { _state.update { it.copy(message = "Playback moved to ${device.name}.") } }
            } catch (e: SpotifyError) {
                withContext(Dispatchers.Main) { _state.update { it.copy(message = spotifyErrorMessage(e)) } }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { _state.update { it.copy(message = spotifyErrorMessage(SpotifyError.Network)) } }
            }
        }
    }

    fun dismiss() = _state.update { it.copy(message = null) }
}

class DevicesScreen(sealedActivity: SealedLightActivity) : LightScreen<Unit, DevicesViewModel>(sealedActivity) {
    override val viewModelClass: Class<DevicesViewModel> = DevicesViewModel::class.java
    override fun createViewModel(): DevicesViewModel = DevicesViewModel(lightContext)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val state by viewModel.state.collectAsState()

        LightTheme(colors = themeColors) {
            Box(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LightThemeTokens.colors.background),
                ) {
                    LightTopBar(
                        leftButton = LightBarButton.LightIcon(icon = LightIcons.BACK, onClick = { goBack() }),
                        center = LightTopBarCenter.Text("Devices"),
                    )
                    when {
                        state.isLoading -> LightText("Loading…", variant = LightTextVariant.Copy, modifier = Modifier.padding(1f.gridUnitsAsDp()))
                        state.error != null -> LightText(state.error!!, variant = LightTextVariant.Copy, modifier = Modifier.padding(1f.gridUnitsAsDp()))
                        else -> LightLazyScrollView(
                            modifier = Modifier.fillMaxSize().padding(start = 1f.gridUnitsAsDp()),
                            uniformItemHeightGridUnits = 3f,
                        ) {
                            items(state.devices, key = { it.id + it.name }) { device ->
                                val active = if (device.isActive) " (active)" else ""
                                val vol = device.volumePercent?.let { " $it%" }.orEmpty()
                                LightText(
                                    text = "${device.name}\n${device.type}$active$vol",
                                    variant = LightTextVariant.Detail,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .lightClickable { viewModel.select(device) }
                                        .padding(vertical = 0.5f.gridUnitsAsDp()),
                                )
                            }
                        }
                    }
                }
                state.message?.let { LightFullscreenModal(it, onClose = viewModel::dismiss) }
            }
        }
    }
}