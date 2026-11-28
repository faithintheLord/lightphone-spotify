package com.lightphone.spotify.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewModelScope
import com.lightphone.spotify.RemoteApp
import com.lightphone.spotify.model.SpotifyError
import com.lightphone.spotify.model.UserProfile
import com.lightphone.spotify.ui.spotifyErrorMessage
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SealedLightContext
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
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

data class AccountUiState(
    val profile: UserProfile? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
    val disconnected: Boolean = false,
)

class AccountViewModel(private val lightContext: SealedLightContext) : LightViewModel<Unit>() {
    private val app = RemoteApp.ensureInitialized(lightContext)
    private val _state = MutableStateFlow(AccountUiState())
    val state: StateFlow<AccountUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val profile = app.api.profile()
                withContext(Dispatchers.Main) { _state.update { it.copy(isLoading = false, profile = profile) } }
            } catch (e: SpotifyError) {
                withContext(Dispatchers.Main) { _state.update { it.copy(isLoading = false, error = spotifyErrorMessage(e)) } }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { _state.update { it.copy(isLoading = false, error = spotifyErrorMessage(SpotifyError.Network)) } }
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch(Dispatchers.IO) {
            // Spotify has no token-revoke API; clear local credentials and access cache.
            // User must revoke the app at https://www.spotify.com/account/apps/ for server-side revoke.
            app.auth.clearSession()
            app.pairingStore.clear()
            withContext(Dispatchers.Main) { _state.update { it.copy(disconnected = true) } }
        }
    }
}

class AccountScreen(sealedActivity: SealedLightActivity) : LightScreen<Unit, AccountViewModel>(sealedActivity) {
    override val viewModelClass: Class<AccountViewModel> = AccountViewModel::class.java
    override fun createViewModel(): AccountViewModel = AccountViewModel(lightContext)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val state by viewModel.state.collectAsState()

        LaunchedEffect(state.disconnected) {
            if (state.disconnected) goBack()
        }

        LightTheme(colors = themeColors) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background),
            ) {
                LightTopBar(
                    leftButton = LightBarButton.LightIcon(icon = LightIcons.BACK, onClick = { goBack() }),
                    center = LightTopBarCenter.Text("Account"),
                )
                LightScrollView(Modifier.weight(1f).padding(horizontal = 1f.gridUnitsAsDp())) {
                    when {
                        state.isLoading -> LightText("Loading…", variant = LightTextVariant.Copy)
                        state.error != null -> LightText(state.error!!, variant = LightTextVariant.Copy)
                        state.profile != null -> {
                            LightText(state.profile!!.displayName, variant = LightTextVariant.Heading)
                            LightText("User ID: ${state.profile!!.id}", variant = LightTextVariant.Detail)
                            LightText(
                                "DISCONNECT clears credentials on this phone. Spotify has no revoke API; also remove this app at spotify.com/account/apps to invalidate the grant.",
                                variant = LightTextVariant.Copy,
                                modifier = Modifier.padding(top = 1f.gridUnitsAsDp()),
                            )
                        }
                    }
                }
                LightBottomBar(listOf(LightBarButton.Text("DISCONNECT", onClick = viewModel::disconnect)))
            }
        }
    }
}