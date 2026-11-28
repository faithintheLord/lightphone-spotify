package com.lightphone.spotify

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.lightphone.spotify.ui.account.AccountScreen
import com.lightphone.spotify.ui.devices.DevicesScreen
import com.lightphone.spotify.ui.home.HomeContent
import com.lightphone.spotify.ui.home.HomeViewModel
import com.lightphone.spotify.ui.library.LibraryScreen
import com.lightphone.spotify.ui.nowplaying.NowPlayingScreen
import com.lightphone.spotify.ui.pair.PairQrScreen
import com.lightphone.spotify.ui.search.SearchScreen
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController

@InitialScreen
class HomeScreen(sealedActivity: SealedLightActivity) : LightScreen<Unit, HomeViewModel>(sealedActivity) {
    override val viewModelClass: Class<HomeViewModel> = HomeViewModel::class.java
    override fun createViewModel(): HomeViewModel = HomeViewModel(lightContext)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val isPaired by viewModel.isPaired.collectAsState()

        LightTheme(colors = themeColors) {
            HomeContent(
                isPaired = isPaired,
                onScan = { navigateTo(screenFactory = { PairQrScreen(it) }) },
                onNavigate = { route ->
                    when (route) {
                        "now" -> navigateTo(screenFactory = { NowPlayingScreen(it) })
                        "search" -> navigateTo(screenFactory = { SearchScreen(it) })
                        "library" -> navigateTo(screenFactory = { LibraryScreen(it) })
                        "devices" -> navigateTo(screenFactory = { DevicesScreen(it) })
                        "account" -> navigateTo(screenFactory = { AccountScreen(it) })
                    }
                },
            )
        }
    }
}