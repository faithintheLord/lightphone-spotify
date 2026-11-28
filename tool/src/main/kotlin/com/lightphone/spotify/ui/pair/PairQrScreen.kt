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
import com.lightphone.spotify.model.SpotifyError
import com.lightphone.spotify.ui.spotifyErrorMessage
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
            LightFullscreenModal(
                message = message,
                onClose = {
                    error = null
                    pending = null
                },
            )
        }

        LaunchedEffect(pending) {
            val raw = pending ?: return@LaunchedEffect
            val parsed = parsePairingPayload(raw)
            parsed.fold(
                onSuccess = { authCode ->
                    try {
                        withContext(Dispatchers.IO) { app.auth.exchangeAuthorizationCode(authCode) }
                        goBack()
                    } catch (e: SpotifyError) {
                        error = spotifyErrorMessage(e)
                        pending = null
                    } catch (_: Exception) {
                        error = spotifyErrorMessage(SpotifyError.Network)
                        pending = null
                    }
                },
                onFailure = {
                    error = it.message ?: "Invalid QR code"
                    pending = null
                },
            )
        }
    }
}
