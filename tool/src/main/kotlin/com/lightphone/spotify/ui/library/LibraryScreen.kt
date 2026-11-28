package com.lightphone.spotify.ui.library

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
import com.lightphone.spotify.model.BrowseSource
import com.lightphone.spotify.ui.browse.BrowseScreen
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
import com.thelightphone.sdk.ui.lightClickable

class LibraryViewModel : LightViewModel<Unit>()

class LibraryScreen(sealedActivity: SealedLightActivity) : LightScreen<Unit, LibraryViewModel>(sealedActivity) {
    override val viewModelClass: Class<LibraryViewModel> = LibraryViewModel::class.java
    override fun createViewModel(): LibraryViewModel = LibraryViewModel()

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val items = listOf(
            "Playlists" to BrowseSource.Playlists,
            "Liked Songs" to BrowseSource.LikedSongs,
            "Albums" to BrowseSource.SavedAlbums,
            "Artists" to BrowseSource.FollowedArtists,
            "Recently Played" to BrowseSource.RecentlyPlayed,
            "Top Songs" to BrowseSource.TopTracks,
            "Top Artists" to BrowseSource.TopArtists,
        )

        LightTheme(colors = themeColors) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background),
            ) {
                LightTopBar(
                    leftButton = LightBarButton.LightIcon(icon = LightIcons.BACK, onClick = { goBack() }),
                    center = LightTopBarCenter.Text("Library"),
                )
                LightLazyScrollView(
                    modifier = Modifier.fillMaxSize().padding(start = 1f.gridUnitsAsDp()),
                    uniformItemHeightGridUnits = 2.5f,
                ) {
                    items(items) { (label, source) ->
                        LightText(
                            text = label,
                            variant = LightTextVariant.Heading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .lightClickable { navigateTo(screenFactory = { BrowseScreen(it, source) }) }
                                .padding(vertical = 0.75f.gridUnitsAsDp()),
                        )
                    }
                }
            }
        }
    }
}