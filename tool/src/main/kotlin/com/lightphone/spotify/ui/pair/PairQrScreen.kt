package com.lightphone.spotify.ui.pair

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.lightphone.spotify.RemoteApp
import com.lightphone.spotify.data.parsePairingPayload
import com.thelightphone.sdk.LightQrCodeScanner
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightFullscreenModal
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PairQrScreen(sealedActivity: SealedLightActivity) : SimpleLightScreen<Unit>(sealedActivity) {
    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        var pending by remember { mutableStateOf<String?>(null) }
        var error by remember { mutableStateOf<String?>(null) }
        val app = remember { RemoteApp.ensureInitialized(lightContext) }

        LightTheme(colors = themeColors) {
            LightQrCodeScanner(
                title = "Scan QR",
                onScanned = { pending = it },
                onBack = { goBack() },
                modifier = Modifier.background(LightThemeTokens.colors.background),
            )
        }
        error?.let { message ->
            LightFullscreenModal(message = message, onClose = { error = null })
        }

        LaunchedEffect(pending) {
            val raw = pending ?: return@LaunchedEffect
            val result = parsePairingPayload(raw)
            result.fold(
                onSuccess = { pairing ->
                    withContext(Dispatchers.IO) { app.pairingStore.save(pairing) }
                    goBack()
                },
                onFailure = { error = it.message ?: "Invalid QR code" },
            )
        }
    }
}