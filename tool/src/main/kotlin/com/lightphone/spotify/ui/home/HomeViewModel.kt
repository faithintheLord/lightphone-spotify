package com.lightphone.spotify.ui.home

import androidx.lifecycle.viewModelScope
import com.lightphone.spotify.RemoteApp
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(lightContext: SealedLightContext) : LightViewModel<Unit>() {
    private val app = RemoteApp.ensureInitialized(lightContext)

    val isPaired: StateFlow<Boolean> = app.pairingStore.pairing
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
}